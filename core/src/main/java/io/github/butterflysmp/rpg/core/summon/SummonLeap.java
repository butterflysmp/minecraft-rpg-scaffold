package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobPounce;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * A SUMMON'S LEAP, its pure rules (the seat's L2, L4, L5, 2026-12-08; Ben: "Jump: Leaps forward several blocks (This
 * should jump about 6-8 blocks forward.)" and "I want the wolf while autonomous to actually use the jump move to close the
 * distance on targets"). Paper flies it ({@code SummonLeaps}); this decides and computes.
 *
 * <p><b>THE FLIGHT IS HELD</b> (the seat's fork 17 (a)): at the launch the velocity is the line x the held speed plus
 * {@code launch_up} upward; every later tick the HORIZONTAL part is set again and the vertical is never written, so
 * gravity and drag shape the arc exactly as vanilla's, and the horizontal distance after n ticks is n x the speed. Its
 * length in ticks is the Skreel's rule ({@link MobPounce#flightTicks}), REUSED: the first falling tick at or below the
 * launch height, on level ground.
 */
public final class SummonLeap {

    private SummonLeap() {}

    /**
     * BLOCKS PER TICK PER TICK: vanilla's gravity, the fallback paper uses when a body carries no {@code GRAVITY}
     * attribute (the Skreel's {@code MobPouncer} does the same, {@code g == null ? 0.08}). Paper flies a leap with the
     * wolf's own attribute value read at the launch.
     */
    public static final double VANILLA_GRAVITY = 0.08;

    /** TICKS: the most a flight's length is searched for. CC'S CALL: far above any authored arc (0.5 lands at 14). */
    public static final int MAX_FLIGHT_TICKS = 60;

    /** How a flight ends (L3): it came down on a tick after its launch; its ticks ran out; the body went. */
    public enum End {
        LANDED, TIME, REMOVED;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Why a launch is refused (L4), first failure first. */
    public enum Refusal {
        FLYING, COOLDOWN, AIRBORNE;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** L2: the flight's ticks for this leap's launch, on level ground, under {@code gravity}. */
    public static int flightTicks(SummonDefinition.Leap leap, double gravity) {
        return MobPounce.flightTicks(leap.launchUp(), gravity, 0.0, MAX_FLIGHT_TICKS);
    }

    /** L2: BLOCKS PER TICK, the held horizontal speed that covers {@code travel} in {@code ticks}. */
    public static double heldSpeed(double travel, int ticks) {
        return travel / ticks;
    }

    /**
     * BLOCKS: the top of the arc above the launch, the sum of the rising speeds (v(i+1) = (v(i) - gravity) x the air
     * drag, the same sequence {@link MobPounce#flightTicks} walks). For the gate's SAFETY term.
     */
    public static double apex(double launchUp, double gravity) {
        double v = launchUp;
        double y = 0;
        while (v > 0) {
            y += v;
            v = (v - gravity) * MobPounce.AIR_DRAG;
        }
        return y;
    }

    /**
     * HEALTH POINTS: what a fall of {@code fallBlocks} deals before armour, vanilla's rule as the reads account records it
     * ({@code floor(fall + 1e-6 - 3)}, never below 0). A level leap's fall is its apex.
     */
    public static int fallDamage(double fallBlocks) {
        return (int) Math.max(0, Math.floor(fallBlocks + 1e-6 - 3));
    }

    /** The velocity at the launch: {@code speed} along the yaw's level facing, and {@code up} upward. */
    public static Vec3 launchVelocity(double yaw, double speed, double up) {
        Vec3 f = SummonBite.facing(yaw).scale(speed);
        return new Vec3(f.x(), up, f.z());
    }

    /** Every tick after the launch: the horizontal held, the vertical whatever the body's is now (never written). */
    public static Vec3 heldVelocity(double yaw, double speed, double currentY) {
        Vec3 f = SummonBite.facing(yaw).scale(speed);
        return new Vec3(f.x(), currentY, f.z());
    }

    /**
     * L3: does the flight end on its {@code n}th tick after the launch (n = 1 is the first tick after it)? LANDED when the
     * body is on the ground (never on the launch tick itself, which is n = 0); else TIME once {@code n >= ticks}. A body
     * that went is REMOVED, judged by paper's loop before this.
     */
    public static Optional<End> end(int n, int ticks, boolean onGround) {
        if (n >= 1 && onGround) return Optional.of(End.LANDED);
        if (n >= ticks) return Optional.of(End.TIME);
        return Optional.empty();
    }

    /**
     * L4: may it launch now? Refused while a flight is running, then while its ONE leap clock is not ready, then when it
     * is not on the ground. Empty when it may.
     */
    public static Optional<Refusal> mayLaunch(boolean onGround, long leapRemaining, boolean flying) {
        if (flying) return Optional.of(Refusal.FLYING);
        if (leapRemaining > 0) return Optional.of(Refusal.COOLDOWN);
        if (!onGround) return Optional.of(Refusal.AIRBORNE);
        return Optional.empty();
    }

    /**
     * L5, ON ITS OWN: the travel of a leap at its held target, or none. It leaps when it is NOT ridden, the target's
     * horizontal distance {@code d} (feet to feet) is in [{@code auto_min}, {@code auto_max}], the target's feet are within
     * {@code auto_max_rise} above or below its own ({@code rise} is target minus wolf), and the block line of sight is
     * clear (asked LAST, so the world is read only for a target already in the band). The travel is {@code d - auto_land_short}, so it comes down short of the target. Whether it may launch at all
     * is {@link #mayLaunch}, asked after this.
     */
    public static OptionalDouble autoTravel(SummonDefinition.Leap leap, boolean ridden, double d, double rise,
                                            java.util.function.BooleanSupplier sightClear) {
        if (ridden) return OptionalDouble.empty();
        if (d < leap.autoMin() || d > leap.autoMax()) return OptionalDouble.empty();
        if (Math.abs(rise) > leap.autoMaxRise()) return OptionalDouble.empty();
        if (!sightClear.getAsBoolean()) return OptionalDouble.empty();   // last: the only world call
        return OptionalDouble.of(d - leap.autoLandShort());
    }
}
