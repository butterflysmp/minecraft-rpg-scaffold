package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.Locale;
import java.util.Optional;

/**
 * RIDING A SUMMON, DECIDED (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF", PR 4, 2026-12-08). Pure: the mount verdict
 * (R2), the steering (R6), one tick's velocity (R7), the jump's edge (R9), and why he got off (R11, R12). The paper side
 * ({@code SummonRides}) reads the world and acts on these.
 *
 * <p>The yaw convention is Minecraft's, the same as {@link SummonBite#facing}: yaw 0 faces +z, yaw -90 faces +x. His
 * LEFT at yaw 0 is +x.
 */
public final class SummonRide {

    private SummonRide() {}

    /**
     * K5 (the seat's brief "K", 2026-12-17): DOES THE RIDE A SADDLE BURST BEGAN IN STILL STAND? Each later bolt asks before
     * it leaves. True only while his ride is still the one the click was made in (the same {@code body} and the same
     * {@code serial}: a dismount drops it, a new mount is a new serial), the body is valid, and he is still its passenger.
     * The ride loop ends itself on the same facts (R7).
     */
    public static boolean rideStands(Optional<SummonStore.Riding> now, java.util.UUID body, long serial,
                                     boolean bodyValid, boolean heIsAboard) {
        return now.isPresent() && now.get().body().equals(body) && now.get().serial() == serial && bodyValid
                && heIsAboard;
    }

    /** Ticks in a second: {@code ride.speed} is authored in blocks a second, and a velocity is blocks a tick. */
    public static final double TICKS_PER_SECOND = 20.0;

    /**
     * HIS KEYS, ONE SNAPSHOT (R5): the five the ride reads. Built from the server's {@code PlayerInputEvent} and never
     * changed after; a new snapshot replaces it. Sneak is vanilla's (it dismounts), sprint is ignored (R16).
     */
    public record Input(boolean forward, boolean backward, boolean left, boolean right, boolean jump) {
        /** No key held. */
        public static final Input NONE = new Input(false, false, false, false, false);
    }

    /** The mount's result (R2, R15): mounted, or the FIRST check that refused, in the order checked. */
    public enum Mount {
        MOUNTED("mounted"),
        // H1 (the seat's ruling 7, 2026-12-08): no HAND. A click from another hand asks nothing and writes no line
        // (SummonRides.interact returns before the verdict), so "hand" is not a refusal reason.
        OWNER("owner"),
        HAND_FULL("hand-full"),
        SNEAKING("sneaking"),
        RIDING("riding"),
        OCCUPIED("occupied"),
        DEAD("dead"),
        LEAPING("leaping"),
        /** The server refused the passenger ({@code addPassenger} answered false). Never a verdict; set after it. */
        SERVER("server");

        private final String token;

        Mount(String token) {
            this.token = token;
        }

        /** The trace's {@code result=}: {@code mounted}, or {@code refused:<reason>}. */
        public String result() {
            return this == MOUNTED ? token : "refused:" + token;
        }
    }

    /**
     * What the mount verdict reads, each read on his thread at his click. (A {@code record} is a small immutable class whose
     * constructor and getters Java writes from this list.)
     *
     * @param owner         he owns this summon
     * @param mainHandEmpty nothing is in his main hand
     * @param sneaking      he is holding sneak
     * @param riding        he already rides something
     * @param occupied      the body already carries a passenger
     * @param alive         the body is alive and valid
     * @param leaping       the body is in a leap's flight
     */
    public record Ask(boolean owner, boolean mainHandEmpty, boolean sneaking, boolean riding,
                      boolean occupied, boolean alive, boolean leaping) { }

    /**
     * Why he got off (R11, R12, R15): the trace's {@code reason=}. TELEPORT, MOUNT and BED (summon/a-no-knock-off,
     * 2026-12-15) are set only on a ride that refuses a knock-off: our code ejects him at the server's own event for a
     * teleport, his mounting of another vehicle, or his entering a bed, before the server's own dismount, which then finds
     * him already off. (READ, the reads account R1: cancelled, each of the three would carry on with him still seated.)
     */
    public enum Dismount {
        SNEAK, DEATH, REPLACE, REMOVED, QUIT, OTHER, TELEPORT, MOUNT, BED;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The ride block of {@code def}, or none: a guard (R1) or a sentry (J1, 2026-12-17) may have one. */
    public static Optional<SummonDefinition.Ride> rideOf(SummonDefinition def) {
        return def.ride();
    }

    /**
     * R2, THE MOUNT VERDICT, checked in this order: the ride block (none: EMPTY, and no line is written); he is the
     * owner (H1, 2026-12-08: the hand is asked before this, by paper, and never refuses); his main hand is empty; he is not sneaking; he rides nothing; the body has no passenger;
     * the body is alive; it is not in a leap's flight. The first that fails is the refusal.
     */
    public static Optional<Mount> verdict(Optional<SummonDefinition.Ride> ride, Ask ask) {
        if (ride.isEmpty()) return Optional.empty();
        if (!ask.owner()) return Optional.of(Mount.OWNER);
        if (!ask.mainHandEmpty()) return Optional.of(Mount.HAND_FULL);
        if (ask.sneaking()) return Optional.of(Mount.SNEAKING);
        if (ask.riding()) return Optional.of(Mount.RIDING);
        if (ask.occupied()) return Optional.of(Mount.OCCUPIED);
        if (!ask.alive()) return Optional.of(Mount.DEAD);
        if (ask.leaping()) return Optional.of(Mount.LEAPING);
        return Optional.of(Mount.MOUNTED);
    }

    /**
     * R6, THE STEERING: where his keys send the body, at {@code speedPerSecond}, as a velocity in blocks a tick. With
     * f = forward - backward and s = left - right, the direction is f x his facing + s x his left, horizontal, then
     * normalised, so a diagonal is as fast as a straight line. Opposite keys cancel; no key is zero.
     */
    public static Vec3 steer(double yaw, Input in, double speedPerSecond) {
        int f = (in.forward() ? 1 : 0) - (in.backward() ? 1 : 0);
        int s = (in.left() ? 1 : 0) - (in.right() ? 1 : 0);
        double r = Math.toRadians(yaw);
        Vec3 facing = new Vec3(-Math.sin(r), 0, Math.cos(r));
        Vec3 left = new Vec3(Math.cos(r), 0, Math.sin(r));
        Vec3 dir = facing.scale(f).add(left.scale(s));
        if (dir.lengthSquared() < 1e-12) return Vec3.ZERO;
        return dir.normalize().scale(speedPerSecond / TICKS_PER_SECOND);
    }

    /**
     * R7, ONE TICK OF THE RIDE: the velocity to write, or EMPTY in a leap's flight (the flight holds its own line, and the
     * ride writes nothing but the turn). Never the vertical: {@code currentY} is the body's own and goes back unchanged.
     */
    public static Optional<Vec3> tickVelocity(boolean inFlight, double yaw, Input in, double speedPerSecond,
                                              double currentY) {
        if (inFlight) return Optional.empty();
        Vec3 h = steer(yaw, in, speedPerSecond);
        return Optional.of(new Vec3(h.x(), currentY, h.z()));
    }

    /**
     * J2, ONE FLOWN TICK (the seat's brief "J", 2026-12-17; Ben: "WASD to move around. Hold space to float upwards"): the
     * horizontal is the wolf's {@link #steer}, and the vertical is WRITTEN: {@code +rise} while his jump key is held, else
     * {@code -sink}. The body's own vertical is never passed back, so there is no hover: released, it sinks until the ground
     * stops it.
     */
    public static Vec3 flownVelocity(double yaw, Input in, double speedPerSecond, SummonDefinition.Fly fly) {
        Vec3 h = steer(yaw, in, speedPerSecond);
        return new Vec3(h.x(), in.jump() ? fly.rise() : -fly.sink(), h.z());
    }

    /**
     * J2, THE LOOP'S ONE CALL: EMPTY in a leap's flight (either kind; no sentry has a leap, so it never holds for one); a ride
     * with a {@code fly} block takes {@link #flownVelocity}; one without is exactly {@link #tickVelocity}, the wolf's.
     */
    public static Optional<Vec3> rideVelocity(boolean inFlight, double yaw, Input in, SummonDefinition.Ride ride,
                                              double currentY) {
        if (ride.fly().isEmpty()) return tickVelocity(inFlight, yaw, in, ride.speed(), currentY);
        if (inFlight) return Optional.empty();
        return Optional.of(flownVelocity(yaw, in, ride.speed(), ride.fly().get()));
    }

    /** R9: the jump key went from up to down between two snapshots. Held, it does not leap again. */
    public static boolean jumpPressed(Input before, Input after) {
        return !before.jump() && after.jump();
    }

    /**
     * R12: our removal's cause, as the dismount's reason. A death, a replace and a quit keep their names. Every other cause
     * is listed, with no {@code default} (2026-12-19, the dismiss): a cause added later fails to compile here until it is
     * mapped. A dismiss is {@code removed}, as before it would have been by the default.
     */
    public static Dismount of(SummonRemoval cause) {
        return switch (cause) {
            case DEATH -> Dismount.DEATH;
            case REPLACE -> Dismount.REPLACE;
            case QUIT -> Dismount.QUIT;
            // UNEQUIP (2026-12-19, the Voidren set): removed. No set-kept body is ridden today (a watcher has no ride block).
            case OWNER_DEATH, WORLD_CHANGE, STOP, CLEAR, ORPHAN, BACKSTOP, VOID, KILLED, DISMISS, UNEQUIP -> Dismount.REMOVED;
        };
    }

    /** R11: a dismount no path of ours asked for. Vanilla's Shift ({@code Player.rideTick}) is sneak; anything else, other. */
    public static Dismount vanilla(boolean sneaking) {
        return sneaking ? Dismount.SNEAK : Dismount.OTHER;
    }

    /**
     * WHAT A DISMOUNT IS, AT THE MOMENT OF ITS EVENT (summon/a-no-knock-off, K1 and K6, the seat's brief of 2026-12-15),
     * each value read on his thread inside {@code EntityDismountEvent}, before the server has changed anything.
     *
     * @param canBeKnockedOff the summon's {@code ride.can_be_knocked_off} (true when not authored)
     * @param sneaking        K1 (a): he is holding Shift. (K5: a spear's knock-off while he holds it reads as this, and
     *                        stands: he is leaving anyway.)
     * @param mountGone       K1 (b): the mount is dead, removed or no longer valid, or no longer carries him
     * @param oursEnding      K1 (c): our own ride code is ending the ride, marked by that code before it acts
     * @param riderLeaving    K1 (d): he is dead or his connection is closing. (His leaving the WORLD is a teleport, which
     *                        our code turns into (c) at the teleport's event, before the server's dismount.)
     * @param spectating      K3: he is in spectator mode (READ: the server sets the mode, then dismounts him)
     */
    public record Leave(boolean canBeKnockedOff, boolean sneaking, boolean mountGone, boolean oursEnding,
                        boolean riderLeaving, boolean spectating) { }

    /**
     * K1, THE RULE: true when the dismount is to be CANCELLED. A ride that can be knocked off refuses nothing (today's
     * behaviour). One that cannot allows only his Shift, a mount gone, our own ride-ending, his leaving, and K3's
     * spectator switch; every other dismount (a spear's knock-off, a plugin's or a command's eject, the rest R1 lists) is
     * refused, because none of them can be told apart from a knock-off at the event (R1).
     */
    public static boolean refusesDismount(Leave l) {
        if (l.canBeKnockedOff()) return false;
        return !(l.sneaking() || l.mountGone() || l.oursEnding() || l.riderLeaving() || l.spectating());
    }

    /**
     * S2 (2026-12-08, Soul Bond's {@code requires: ride}): does this weapon cast a summon that can be ridden? True when one of
     * its {@code summon} casts names a summon with a {@code ride} block. Read off the content, as
     * {@link SummonBite#weaponBites} is, so the next rideable summon needs no edit and no list of weapon ids.
     */
    public static boolean weaponRides(java.util.Collection<io.github.butterflysmp.rpg.core.ability.CastSpec> casts,
                                      java.util.function.Function<String, Optional<SummonDefinition>> find) {
        for (io.github.butterflysmp.rpg.core.ability.CastSpec c : casts) {
            if (c instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon s
                    && find.apply(s.summonId()).flatMap(SummonDefinition::ride).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
