package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * J1 AND J2 (the seat's brief "J", 2026-12-17; Ben: "It's time to make the Blaze Lantern a ridable summon", "WASD to move
 * around. Hold space to float upwards"). A ride with a {@code fly} block: its numbers' checks, the flown tick's velocity, and
 * the choice between the flown arithmetic and the wolf's, with the wolf's pinned unchanged.
 *
 * <p>The horizontal figures are the wolf's steering ({@code SummonRideTest} executed it); 1e-12 is that test's tolerance, for
 * the sin and cos of a whole degree. The vertical is the authored number copied, never computed, so it is compared exactly.
 */
class SummonRideFlyTest {

    /** The blaze's numbers as the brief gives them (J4): rise 0.11, sink 0.19, SEAT PLACEHOLDERS 2026-12-17. */
    static final SummonDefinition.Fly FLY = new SummonDefinition.Fly(0.11, 0.19);
    static final SummonDefinition.Ride FLOWN = new SummonDefinition.Ride(7.0, 1.0, 60, false, Optional.of(FLY));
    static final SummonDefinition.Ride WALKED = new SummonDefinition.Ride(7.0, 1.0, 60, false);

    private static SummonRide.Input keys(boolean f, boolean b, boolean l, boolean r, boolean jump) {
        return new SummonRide.Input(f, b, l, r, jump);
    }

    // ---- J2: the flown tick ----

    @Test
    void j2_spaceHeldRisesByRise_releasedSinksBySink_andTheHorizontalIsTheWolfs() {
        Vec3 upFwd = SummonRide.flownVelocity(-90, keys(true, false, false, false, true), 7.0, FLY);
        assertEquals(0.35, upFwd.x(), 1e-12, "forward at yaw -90 is +x 0.35, the wolf's steering");
        assertEquals(0.0, upFwd.z(), 1e-12);
        assertEquals(0.11, upFwd.y(), 0.0, "Space held: +rise");

        Vec3 downFwd = SummonRide.flownVelocity(-90, keys(true, false, false, false, false), 7.0, FLY);
        assertEquals(0.35, downFwd.x(), 1e-12);
        assertEquals(-0.19, downFwd.y(), 0.0, "Space up: -sink");

        assertEquals(new Vec3(0, 0.11, 0), SummonRide.flownVelocity(37, keys(false, false, false, false, true), 7.0, FLY),
                "Space alone: straight up, no horizontal");
        assertEquals(new Vec3(0, -0.19, 0), SummonRide.flownVelocity(37, SummonRide.Input.NONE, 7.0, FLY),
                "no key: straight down; there is no hover");
    }

    @Test
    void j2_eachOfHisFourKeys_andTheDiagonalIsNormalisedAsTheWolfs() {
        for (boolean jump : new boolean[] {true, false}) {
            double y = jump ? 0.11 : -0.19;
            Vec3 fwd = SummonRide.flownVelocity(0, keys(true, false, false, false, jump), 7.0, FLY);
            assertEquals(0.0, fwd.x(), 1e-12);
            assertEquals(0.35, fwd.z(), 1e-12, "yaw 0 forward is +z");
            Vec3 back = SummonRide.flownVelocity(0, keys(false, true, false, false, jump), 7.0, FLY);
            assertEquals(-0.35, back.z(), 1e-12, "back is -z");
            Vec3 left = SummonRide.flownVelocity(0, keys(false, false, true, false, jump), 7.0, FLY);
            assertEquals(0.35, left.x(), 1e-12, "yaw 0 left is +x");
            Vec3 right = SummonRide.flownVelocity(0, keys(false, false, false, true, jump), 7.0, FLY);
            assertEquals(-0.35, right.x(), 1e-12, "right is -x");
            Vec3 diag = SummonRide.flownVelocity(0, keys(true, false, true, false, jump), 7.0, FLY);
            assertEquals(0.35, Math.hypot(diag.x(), diag.z()), 1e-12, "a diagonal has the same horizontal length");
            assertTrue(diag.x() > 0 && diag.z() > 0);
            for (Vec3 v : new Vec3[] {fwd, back, left, right, diag}) assertEquals(y, v.y(), 0.0, "jump=" + jump);
            Vec3 steer = SummonRide.steer(0, keys(true, false, true, false, jump), 7.0);
            assertEquals(steer.x(), diag.x(), 0.0, "the horizontal IS the wolf's steer, not a copy of it");
            assertEquals(steer.z(), diag.z(), 0.0);
        }
    }

    // ---- J2: the loop's choice, and the wolf's pinned ----

    @Test
    void j2_aRideWithFlyTakesTheFlownArithmetic_andNeverPassesTheBodysOwnVerticalBack() {
        Vec3 v = SummonRide.rideVelocity(false, -90, keys(true, false, false, false, true), FLOWN, -0.5).orElseThrow();
        assertEquals(new Vec3(v.x(), 0.11, v.z()), v, "the body's own -0.5 is not passed back");
        assertEquals(SummonRide.flownVelocity(-90, keys(true, false, false, false, true), 7.0, FLY), v);
        assertEquals(-0.19, SummonRide.rideVelocity(false, 0, SummonRide.Input.NONE, FLOWN, 0.3).orElseThrow().y(), 0.0,
                "a rising body with Space up is written -sink, whatever it was doing");
    }

    @Test
    void j2_aRideWithoutFlyIsTheWolfsTickVelocity_exactly_overAGrid() {
        double[] yaws = {0, -90, 37, 180, -135.5};
        double[] ys = {-0.0784, 0.0, 0.3, -1.25};
        int n = 0;
        for (double yaw : yaws) {
            for (int mask = 0; mask < 32; mask++) {
                SummonRide.Input in = keys((mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0,
                        (mask & 16) != 0);
                for (double y : ys) {
                    for (boolean inFlight : new boolean[] {false, true}) {
                        assertEquals(SummonRide.tickVelocity(inFlight, yaw, in, 7.0, y),
                                SummonRide.rideVelocity(inFlight, yaw, in, WALKED, y),
                                "yaw=" + yaw + " keys=" + in + " y=" + y + " inFlight=" + inFlight);
                        n++;
                    }
                }
            }
        }
        assertEquals(5 * 32 * 4 * 2, n, "control: the whole grid ran");
    }

    @Test
    void j2_inALeapsFlightTheFlownRideWritesNothingEither() {
        assertEquals(Optional.empty(), SummonRide.rideVelocity(true, 0, SummonRide.Input.NONE, FLOWN, 0.0),
                "the flight check is the ride's, either kind (no sentry has a leap, so it never holds for one)");
    }

    // ---- J1: the numbers' checks ----

    @Test
    void j1_riseAndSinkMustEachBeMoreThanZero() {
        assertEquals("ride.fly.rise must be more than 0, was 0.0", message(() -> new SummonDefinition.Fly(0, 0.19)));
        assertEquals("ride.fly.rise must be more than 0, was -0.1", message(() -> new SummonDefinition.Fly(-0.1, 0.19)));
        assertEquals("ride.fly.sink must be more than 0, was 0.0", message(() -> new SummonDefinition.Fly(0.11, 0)));
        assertEquals("ride.fly.sink must be more than 0, was -0.19", message(() -> new SummonDefinition.Fly(0.11, -0.19)));
        assertEquals("ride.fly.rise must be more than 0, was NaN", message(() -> new SummonDefinition.Fly(Double.NaN, 1)));
        new SummonDefinition.Fly(0.001, 0.001);   // control: small positive values load
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Ride(7, 1, 60, false, null),
                "fly is present or empty, never null");
    }

    @Test
    void j1_aRideWithoutFlyIsTheOldRide_soTheWolfsEqualsAreUnchanged() {
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, false, Optional.empty()), WALKED);
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, true, Optional.empty()), new SummonDefinition.Ride(7.0, 1.0, 60));
        assertEquals(Optional.empty(), WALKED.fly());
    }

    @Test
    void j1_aSentryMayDeclareARide_whichMustFly_andAGuardsRideMustNot() {
        SummonDefinition blaze = sentry(Optional.of(FLOWN));
        assertEquals(Optional.of(FLOWN), blaze.ride(), "a sentry's ride answers");
        assertEquals(Optional.of(FLOWN), SummonRide.rideOf(blaze));
        assertEquals(Optional.empty(), sentry(Optional.empty()).ride(), "a sentry with none: none");
        assertEquals("summon 'b' ride has no fly block: a sentry's ride flies (ride.fly: rise, sink)",
                message(() -> sentry(Optional.of(WALKED))));
        assertEquals("summon 'w' ride declares a fly block, which only a sentry's ride has; this summon is a guard",
                message(() -> new SummonDefinition("w", "wolf", "n", 160, 23, OptionalDouble.empty(),
                        new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(),
                                Optional.of(FLOWN)))));
        new SummonDefinition("w", "wolf", "n", 160, 23, OptionalDouble.empty(),   // control: the guard's walked ride loads
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.of(WALKED)));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5,
                2.0, 0.6, 16, "t", "v", null), "a sentry's ride is present or empty, never null");
        assertEquals(Optional.empty(), new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2.0, 0.6, 16,
                "t", "v").ride(), "the fourteen-number sentry has no ride");
    }

    private static SummonDefinition sentry(Optional<SummonDefinition.Ride> ride) {
        return new SummonDefinition("b", "blaze", "n", 160, 30, OptionalDouble.of(0.5),
                new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2.0, 0.6, 16, "t", "v", ride));
    }

    private static String message(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }
}
