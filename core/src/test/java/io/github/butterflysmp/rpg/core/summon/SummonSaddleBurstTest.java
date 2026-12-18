package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.BurstStep;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SADDLE'S BURST, DECIDED (the seat's brief "K", K2, K3, K5 and the ruling of K6, 2026-12-17; Ben: "Left click with the
 * Blaze Lantern while riding it shoots it's main fireball attack", and his choice "Its 3-bolt burst"). Every figure here is
 * EXECUTED; none is predicted. The shipped file's schedule is executed through the real loader in paper's
 * {@code SaddleBurstWiringTest}.
 */
class SummonSaddleBurstTest {

    private static final SummonDefinition.Sentry S = SummonSentryTest.sentry();   // shots 3, every 50, gap 4
    private static final UUID HIM = new UUID(11, 1), BODY = new UUID(11, 2), TARGET = new UUID(11, 3);

    private static SummonStore owned() {
        SummonStore store = new SummonStore();
        SummonDefinition def = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(0.5), S);
        store.place(SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 100, "fire"));
        return store;
    }

    /** The goal's own use of the store's clock, as {@code SummonSentryGoal.tick} writes it: read, step, write back on a start. */
    private static BurstStep goalTick(SummonStore store, Optional<SummonSentry.Burst> running, long now) {
        long lastStart = store.lastBurst(BODY);
        BurstStep step = SummonSentry.burst(S, running, lastStart, Optional.of(TARGET), true, now);
        if (step.lastStart() != lastStart) store.burstBegan(BODY, step.lastStart());
        return step;
    }

    // ---- K3: one clock, either kind ----

    @Test
    void k3_aGoalBurst_thenASaddleClickInside50_isRefused_andAllowedAt50() {
        SummonStore store = owned();
        assertEquals(SummonSentry.NEVER, store.lastBurst(BODY), "never burst: the goal may start at once");
        assertEquals(0, store.burstRemaining(BODY, 1000, 50), "and so may the saddle");
        BurstStep first = goalTick(store, Optional.empty(), 1000);
        assertEquals(Optional.of(1), first.fire(), "the goal's burst begins at 1000");
        assertEquals(1000, store.lastBurst(BODY), "and the store holds its start");
        assertEquals(40, store.burstRemaining(BODY, 1010, 50), "a saddle click 10 later: 40 left, refused");
        assertEquals(1, store.burstRemaining(BODY, 1049, 50), "at 49: 1 left");
        assertEquals(0, store.burstRemaining(BODY, 1050, 50), "at 50: allowed");
    }

    @Test
    void k3_aSaddleBurst_thenTheGoalInside50_waits_andStartsAt50() {
        SummonStore store = owned();
        assertTrue(store.burstBegan(BODY, 2000), "the saddle's click begins a burst at 2000");
        for (long now = 2000; now < 2050; now += 2) {   // the goal runs on alternate ticks (addendum 1)
            BurstStep step = goalTick(store, Optional.empty(), now);
            assertEquals(Optional.empty(), step.fire(), "the goal waits out the saddle's burst: " + now);
            assertEquals(2000, store.lastBurst(BODY), "and does not move the clock: " + now);
        }
        BurstStep at50 = goalTick(store, Optional.empty(), 2050);
        assertEquals(Optional.of(1), at50.fire(), "at 50 the goal begins its own");
        assertEquals(2050, store.lastBurst(BODY));
        assertEquals(50, store.burstRemaining(BODY, 2050, 50), "and the saddle now waits on the goal's");
    }

    /** Read item 4: he fired a saddle burst, got off 10 ticks later; the goal's first tick off waits the other 40. */
    @Test
    void k3_afterADismount10TicksOnTheGoalsFirstTickWaitsTheOther40() {
        SummonStore store = owned();
        store.burstBegan(BODY, 3000);
        assertEquals(Optional.empty(), goalTick(store, Optional.empty(), 3010).fire());
        assertEquals(40, store.burstRemaining(BODY, 3010, 50), "40 left on its first tick after the dismount");
        assertEquals(Optional.of(1), goalTick(store, Optional.empty(), 3050).fire(), "its first burst: 3050");
    }

    @Test
    void k3_theClockIsAnOwnedBodysAndGoesWithIt() {
        SummonStore store = owned();
        assertFalse(store.burstBegan(new UUID(11, 9), 10), "an unowned body keeps no clock");
        assertEquals(0, store.burstClocks());
        store.burstBegan(BODY, 10);
        assertEquals(1, store.burstClocks());
        store.remove(BODY);
        assertEquals(0, store.burstClocks(), "gone with the body");
        assertEquals(SummonSentry.NEVER, store.lastBurst(BODY));
    }

    // ---- K2: the schedule and the aim ----

    @Test
    void k2_theSaddlesShotsLeaveAt0_4_8() {
        assertEquals(List.of(0L, 4L, 8L), SummonSentry.saddleShotTicks(S));
        assertEquals(List.of(0L, 7L), SummonSentry.saddleShotTicks(new SummonDefinition.Sentry(2, 50, 7, 20, 12, 24, 1.2, 4,
                1.5, 2.0, 0.6, 16, "t", "v")), "control: the count and the gap are the definition's");
    }

    /**
     * EXECUTED values, never predicted: each taken from jshell (openjdk 26.0.1) on the same expression, 2026-12-17, and
     * asserted to the last bit; this test's run is the second execution.
     */
    @Test
    void k2_hisLookFromYawAndPitch_includingStraightUpAndDown() {
        Vec3 ahead = SummonSentry.look(0, 0);
        assertEquals(-0.0, ahead.x(), 0.0);
        assertEquals(-0.0, ahead.y(), 0.0);
        assertEquals(1.0, ahead.z(), 0.0);
        Vec3 east = SummonSentry.look(-90, 0);
        assertEquals(1.0, east.x(), 0.0);
        assertEquals(6.123233995736766E-17, east.z(), 0.0);
        Vec3 up = SummonSentry.look(37, -90);
        Vec3 down = SummonSentry.look(37, 90);
        for (Vec3 v : List.of(up, down)) {
            assertFalse(Double.isNaN(v.x()) || Double.isNaN(v.y()) || Double.isNaN(v.z()), "never NaN: " + v);
        }
        assertEquals(1.0, up.y(), 0.0, "straight up");
        assertEquals(-1.0, down.y(), 0.0, "straight down");
        assertEquals(-3.685054208909731E-17, up.x(), 0.0);
        assertEquals(4.8902321053241553E-17, up.z(), 0.0);
        assertEquals(up.x(), down.x(), 0.0, "the level part is the same tiny figure either way");
        assertEquals(up.z(), down.z(), 0.0);
        Vec3 half = SummonSentry.look(45, -30);
        assertEquals(-0.6123724356957945, half.x(), 0.0);
        assertEquals(0.49999999999999994, half.y(), 0.0);
        assertEquals(0.6123724356957946, half.z(), 0.0);
    }

    @Test
    void k2_theAimIsTheEyePlusHisLookTimesTheRange() {
        Vec3 from = new Vec3(10, 70, -5);
        Vec3 aim = SummonSentry.saddleAim(from, -90, 0, 24);
        assertEquals(34.0, aim.x(), 0.0);
        assertEquals(70.0, aim.y(), 0.0);
        assertEquals(-4.999999999999998, aim.z(), 0.0);
        Vec3 down = SummonSentry.saddleAim(from, 0, 90, 24);
        assertEquals(10.0, down.x(), 0.0);
        assertEquals(46.0, down.y(), 0.0, "straight down: 24 below the eye");
        assertEquals(-4.999999999999998, down.z(), 0.0);
        assertTrue(down.subtract(from).lengthSquared() > 1e-12, "never the origin, so SummonBolt flies it");
    }

    // ---- K5: the ride a burst began in ----

    @Test
    void k5_theRestOfTheBurstFiresOnlyWhileTheSameRideStands() {
        SummonStore store = owned();
        long serial = store.mounted(BODY, HIM, SummonRide.Input.NONE).orElseThrow();
        assertTrue(SummonRide.rideStands(store.riding(HIM), BODY, serial, true, true), "the same ride: fire");
        assertFalse(SummonRide.rideStands(store.riding(HIM), BODY, serial, false, true), "the body ended");
        assertFalse(SummonRide.rideStands(store.riding(HIM), BODY, serial, true, false), "he is not its passenger");
        assertFalse(SummonRide.rideStands(store.riding(HIM), BODY, serial + 1, true, true), "another ride's serial");
        assertFalse(SummonRide.rideStands(store.riding(HIM), new UUID(11, 8), serial, true, true), "another body");
        store.dismounted(HIM);
        assertFalse(SummonRide.rideStands(store.riding(HIM), BODY, serial, true, true), "he got off: the ride is gone");
        long again = store.mounted(BODY, HIM, SummonRide.Input.NONE).orElseThrow();
        assertFalse(SummonRide.rideStands(store.riding(HIM), BODY, serial, true, true),
                "on again before the next bolt: a new serial, so the old burst's bolts do not fire");
        assertTrue(SummonRide.rideStands(store.riding(HIM), BODY, again, true, true), "control: the new ride stands");
    }

    // ---- K6, the seat's ruling: what a saddle's bolt spares ----

    @Test
    void k6_aSaddlesBoltSparesAPassiveBody_aGoalsDoesNot_andNeitherSparesAHostileOne() {
        UUID cow = new UUID(11, 5), zombie = new UUID(11, 6);
        assertTrue(SummonBite.boltSpares(true, true, cow), "saddle x passive: spared");
        assertFalse(SummonBite.boltSpares(true, false, zombie), "saddle x not passive: hurt");
        assertFalse(SummonBite.boltSpares(false, true, cow), "goal x passive: hurt, as before (its javadoc's OPEN FOR BEN)");
        assertFalse(SummonBite.boltSpares(false, false, zombie), "goal x not passive: hurt");
        assertEquals(SummonBite.spares(true, cow, null), SummonBite.boltSpares(true, true, cow),
                "the saddle's bolt asks the saddle bite's own question (aimed at nothing)");
        assertFalse(SummonBite.spares(true, cow, cow), "control: the bite's aimed arm still lands on its own target");
    }
}
