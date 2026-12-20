package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SADDLE'S BURST, DECIDED (the seat's brief "K", K2, K3, K5 and the ruling of K6, 2026-12-17; Ben: "Left click with the
 * Blaze Lantern while riding it shoots it's main fireball attack", and his choice "Its 3-bolt burst"). Every figure here is
 * EXECUTED; none is predicted.
 *
 * <p>2026-12-19 (the seat's brief for the Blaze Lantern's polish, B4 and B5; Ben: "1. While riding the Blaze Lantern, it's
 * main 3 round burst attack auto fires. 2. Replacing it on the left click is a new attack, shoots a big fire ball"): THE
 * SADDLE BURST IS GONE, and with it the code five tests here pinned. DELETED: K3's three tests of the goal and the saddle
 * sharing one clock ({@code SummonStore.burstRemaining}, removed: only the goal starts a burst now), K2's schedule test
 * ({@code SummonSentry.saddleShotTicks}, removed) and K5's test ({@code SummonRide.rideStands}, removed). KEPT: the burst
 * clock's ownership (the goal still writes it), his look and the aim (they aim the fireball now), and K6's sparing rule
 * (the fireball's burst spares by it). The fireball's own tests are {@code SummonFireballTest}.
 */
class SummonSaddleBurstTest {

    private static final SummonDefinition.Sentry S = SummonSentryTest.sentry();   // shots 3, every 50, gap 4
    private static final UUID HIM = new UUID(11, 1), BODY = new UUID(11, 2);

    private static SummonStore owned() {
        SummonStore store = new SummonStore();
        SummonDefinition def = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(0.5), S);
        store.place(SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 100, "fire"));
        return store;
    }

    // ---- K3: the clock ----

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

    // ---- K2: the aim ----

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
        assertTrue(down.subtract(from).lengthSquared() > 1e-12, "never the origin, so the flight flies it");
    }

    // ---- K6, the seat's ruling: what a saddle's bolt spared, and the fireball's burst spares ----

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
