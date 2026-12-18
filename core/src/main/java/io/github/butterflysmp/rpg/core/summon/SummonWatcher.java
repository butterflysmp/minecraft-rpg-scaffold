package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * THE WATCHER, decided purely (the seat's brief R2 and its rulings on R2's STOP, 2026-12-18): the Voidren Eye's kind.
 * Ben: "I also want to bring the Voidren Eye set bonus from the Voidren set into it's own summoner weapon. 1. Not ridable
 * 2. Small about an 8th of a block tall"; asked what it shoots, he chose "Only mobs attacking me (Recommended)". The
 * paper goal only gathers; every rule is here. Its goal runs on EVERY OTHER server tick (READ for the sentry, addendum 1:
 * a Paper goal is ticked only when {@code (tickCount + id) % 2 == 0}), so every rule is TIME-BASED against {@code now}.
 *
 * <p><b>WHOM IT BEAMS ({@link #pick}).</b> A body is ELIGIBLE when it is alive; a summon may harm it
 * ({@code MobHostility.summonHarms}: a mob, never a player or a summon); it is not passive; it is ATTACKING THE DEFENDED
 * ({@link #attacking}): its vanilla target is the owner or an online party member, OR it damaged one of them within
 * {@code damagedWindowTicks} (the seat's ruling 3 on R2's STOP: the wolf's and the golem's defended set and feeds, A6,
 * reused exactly); it is within {@code range} of HIM; and the eye sees it now. Of the eligible, the one CLOSEST TO HIM
 * (ties by id, so the server's scan order never decides). It never picks a mob that has not turned on him or his party,
 * and nothing directs it: the weapon has no left click.
 *
 * <p><b>WHEN IT FIRES ({@link #fires}).</b> One instant beam on the first goal tick that has a pick and is at least
 * {@code beamEveryTicks} after its last beam; before its first beam, at once. No pick, no beam, and the clock does not
 * move.
 *
 * <p><b>THE PUSH ({@link #push}).</b> Added to the struck mob's velocity by the existing knockback route
 * ({@code CombatantHandle.applyKnockback} -> {@code KnockbackPush.added}: it ADDS, and reads no knockback resistance, as
 * every knockback in this project; the seat's ruling 2): {@code pushHorizontal} level, directly AWAY FROM HIM (never from
 * the eye), and {@code pushLift} up. An immovable mob (the dragon, the fight's Dark Mage) gets none.
 *
 * <p><b>WHERE IT SITS ({@link #orbitPoint}).</b> On a circle of {@code orbitRadius} about his feet, {@code orbitHeight}
 * above them, one turn every {@code orbitPeriodTicks}, the angle a function of the server tick alone; steered by velocity
 * as the sentry's hover is ({@link #orbitVelocity}, the sentry's {@link SummonSentry#HOVER_GAIN}); put back on the point
 * beyond {@code teleportBack} of him.
 */
public final class SummonWatcher {

    private SummonWatcher() {}

    /** One body the server read near him, on his thread. {@code inSight}: the eye sees its eye now. */
    public record Candidate(UUID id, MobHostility.Side side, Vec3 position, boolean alive, boolean passive,
                            boolean inSight, boolean targetsDefended, OptionalLong damagedDefendedAt) {}

    /** Why a mob counts as attacking him. */
    public enum Why {
        TARGETING, DAMAGED;

        public String token() { return name().toLowerCase(Locale.ROOT); }
    }

    /** The mob to beam, why it was eligible, and its distance from HIM. */
    public record Pick(UUID id, Why why, double distHim) {}

    /**
     * Whether this body is attacking the defended, and why: TARGETING when its vanilla target is one of them (the present
     * fact, said first), else DAMAGED when it damaged one within the window ({@code now - at <= window}, the guard's own
     * comparison). Empty when neither.
     */
    public static Optional<Why> attacking(SummonDefinition.Watcher def, Candidate c, long now) {
        if (c.targetsDefended()) return Optional.of(Why.TARGETING);
        if (c.damagedDefendedAt().isPresent() && now - c.damagedDefendedAt().getAsLong() <= def.damagedWindowTicks()) {
            return Optional.of(Why.DAMAGED);
        }
        return Optional.empty();
    }

    /** Every rule of ELIGIBLE but the closest; empty when the body may not be beamed now. */
    static Optional<Why> eligible(SummonDefinition.Watcher def, Vec3 him, Candidate c, long now) {
        if (!c.alive()) return Optional.empty();
        if (!MobHostility.summonHarms(c.side(), c.passive()) || c.passive()) return Optional.empty();
        if (distance(him, c.position()) > def.range()) return Optional.empty();
        if (!c.inSight()) return Optional.empty();
        return attacking(def, c, now);
    }

    /** The eligible body closest to HIM, ties by id; empty when there is none. */
    public static Optional<Pick> pick(SummonDefinition.Watcher def, Vec3 him, List<Candidate> candidates, long now) {
        return candidates.stream()
                .filter(c -> eligible(def, him, c, now).isPresent())
                .min(Comparator.<Candidate>comparingDouble(c -> distance(him, c.position())).thenComparing(Candidate::id))
                .map(c -> new Pick(c.id(), eligible(def, him, c, now).orElseThrow(), distance(him, c.position())));
    }

    /** Before its first beam: so long ago that the first may fire at once. */
    public static final long NEVER = Long.MIN_VALUE / 4;

    /** Whether it beams this tick: a pick, and at least {@code beamEveryTicks} since its last beam. */
    public static boolean fires(SummonDefinition.Watcher def, long lastBeam, boolean hasPick, long now) {
        return hasPick && now - lastBeam >= def.beamEveryTicks();
    }

    /**
     * The velocity ADDED to the struck mob: level, away from HIM at {@code pushHorizontal}, and {@code pushLift} up. Empty
     * for an immovable mob. A mob standing exactly over his feet has no "away": it gets the lift alone (CC'S CALL).
     */
    public static Optional<Vec3> push(SummonDefinition.Watcher def, Vec3 him, Vec3 victim, boolean immovable) {
        if (immovable) return Optional.empty();
        double dx = victim.x() - him.x();
        double dz = victim.z() - him.z();
        double flat = Math.hypot(dx, dz);
        if (flat < 1e-9) return Optional.of(new Vec3(0, def.pushLift(), 0));
        return Optional.of(new Vec3(dx / flat * def.pushHorizontal(), def.pushLift(), dz / flat * def.pushHorizontal()));
    }

    /**
     * Where it should be at {@code tick}: angle {@code 2 pi x (tick mod period) / period}, measured from east (+x) toward
     * south (+z), on the circle of {@code orbitRadius} about his feet, {@code orbitHeight} above them.
     */
    public static Vec3 orbitPoint(SummonDefinition.Watcher def, Vec3 him, long tick) {
        double turn = Math.floorMod(tick, (long) def.orbitPeriodTicks()) / (double) def.orbitPeriodTicks();
        double angle = 2 * Math.PI * turn;
        return new Vec3(him.x() + Math.cos(angle) * def.orbitRadius(), him.y() + def.orbitHeight(),
                him.z() + Math.sin(angle) * def.orbitRadius());
    }

    /** The velocity the goal sets: toward the orbit point, {@code min(orbitSpeed, HOVER_GAIN x gap)} (the sentry's easing). */
    public static Vec3 orbitVelocity(SummonDefinition.Watcher def, Vec3 him, Vec3 at, long tick) {
        Vec3 gap = orbitPoint(def, him, tick).subtract(at);
        double len = gap.length();
        if (len < 1e-9) return Vec3.ZERO;
        return gap.scale(Math.min(def.orbitSpeed(), SummonSentry.HOVER_GAIN * len) / len);
    }

    /** Beyond the snap-back of HIM (strictly): put it back on its orbit point. */
    public static boolean teleport(SummonDefinition.Watcher def, Vec3 him, Vec3 at) {
        return distance(him, at) > def.teleportBack();
    }

    // ------------------------------------------------------------------------------------------------ the throw, executed

    /**
     * HOW FAR A PUSH THROWS AN UNRESISTING BODY ON FLAT GROUND, horizontally, in blocks: the kernel the push's numbers were
     * chosen with (the brief's A.7: "about 4 blocks"). It is vanilla's air and ground step as READ (javap, 26.3 jar,
     * {@code LivingEntity.travelInAir}): the friction is picked BEFORE the move from {@code onGround()} (stone 0.6, x 0.91;
     * in the air 1 x 0.91), the body MOVES by its velocity, then {@code vy = (vy - 0.08) x 0.98} and the level velocity x
     * that friction. A body that lands stops falling. It starts on the ground with the push's velocity alone.
     *
     * <p>WHAT IT LEAVES OUT, so it is an ESTIMATE of the game, not a reading: the mob's own walking input (a zombie that is
     * attacking him walks back toward him each tick), its step-up, any block in the way, and vanilla's small-velocity
     * cut-offs other than the 0.003 one modelled. Only a server shows the real throw.
     */
    public static double throwBlocks(double horizontal, double lift) {
        double x = 0;
        double y = 0;
        double vx = horizontal;
        double vy = lift;
        boolean ground = true;
        for (int t = 0; t < 400; t++) {
            double friction = ground ? (double) (0.6f * 0.91f) : (double) 0.91f;
            x += vx;
            y += vy;
            if (y <= 0) {
                y = 0;
                vy = 0;
                ground = true;
            } else {
                ground = false;
            }
            vy = (vy - 0.08) * (double) 0.98f;
            vx *= friction;
            if (Math.abs(vx) < 0.003) vx = 0;
            if (vx == 0 && ground) break;
        }
        return x;
    }

    static double distance(Vec3 a, Vec3 b) {
        return Math.sqrt(a.distanceSquared(b));
    }
}
