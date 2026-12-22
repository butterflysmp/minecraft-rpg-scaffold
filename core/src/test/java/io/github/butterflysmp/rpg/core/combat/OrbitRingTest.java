package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INFERNO'S GEOMETRY (the seat's I5 and I6, 2026-12-22), executed. The spec is Inferno's own numbers: 8 bodies, 6 to 2
 * blocks over 200 ticks, a turn every 30, a damage tick every 20, the bodies 1.2 above his feet.
 */
class OrbitRingTest {

    static final CastSpec.Orbit INFERNO = new CastSpec.Orbit(8, 6.0, 2.0, 200, 30, 20, 1.2, "magma_block", 0.4,
            "trail", "flash", 4, "red");

    private static final double EPS = 1e-9;

    /** I5: r(t) = 6 - (6 - 2) x t / 200, steady: executed at every tick, and its two ends and middle stated. */
    @Test
    void theRadiusRunsSteadilyFromSixToTwoOverTheTwoHundredTicks() {
        for (int t = 0; t <= 200; t++) {
            assertEquals(6 - (6 - 2) * t / 200.0, OrbitRing.radiusAt(t, INFERNO), EPS, "t=" + t);
        }
        assertEquals(6.0, OrbitRing.radiusAt(0, INFERNO), EPS);
        assertEquals(4.0, OrbitRing.radiusAt(100, INFERNO), EPS);
        assertEquals(2.0, OrbitRing.radiusAt(200, INFERNO), EPS);
        assertEquals(5.6, OrbitRing.radiusAt(20, INFERNO), EPS);
    }

    /**
     * I5: body i of 8 at angle 2 pi (i / 8 + t / 30), on a level circle of r(t) about his feet, 1.2 up. Positions executed
     * at several ticks and compared with the formula; and a few stated: at t = 0 body 0 due east at 6 and body 2 due south
     * (+z); at t = 15 (half a turn) body 0 due west at 5.7; at t = 30 (one turn) body 0 due east again at 5.4.
     */
    @Test
    void eachBodySitsAtItsAngleOnTheCircleAboutHisFeet() {
        Vec3 feet = new Vec3(10, 64, -3);
        for (int t : new int[] {0, 1, 7, 15, 30, 99, 150, 200}) {
            List<Vec3> at = OrbitRing.positions(feet, t, INFERNO);
            assertEquals(8, at.size(), "t=" + t);
            double r = 6 - 4 * t / 200.0;
            for (int i = 0; i < 8; i++) {
                double a = 2 * Math.PI * (i / 8.0 + t / 30.0);
                assertEquals(10 + r * Math.cos(a), at.get(i).x(), EPS, "x t=" + t + " i=" + i);
                assertEquals(64 + 1.2, at.get(i).y(), EPS, "y t=" + t + " i=" + i);
                assertEquals(-3 + r * Math.sin(a), at.get(i).z(), EPS, "z t=" + t + " i=" + i);
                assertEquals(r, Math.hypot(at.get(i).x() - 10, at.get(i).z() + 3), EPS, "on the circle t=" + t);
            }
        }
        List<Vec3> t0 = OrbitRing.positions(feet, 0, INFERNO);
        assertEquals(16.0, t0.get(0).x(), EPS);
        assertEquals(-3.0, t0.get(0).z(), EPS);
        assertEquals(10.0, t0.get(2).x(), EPS);
        assertEquals(3.0, t0.get(2).z(), EPS, "body 2 a quarter round, toward +z: clockwise seen from above");
        assertEquals(10 - 5.7, OrbitRing.positions(feet, 15, INFERNO).get(0).x(), EPS);
        assertEquals(10 + 5.4, OrbitRing.positions(feet, 30, INFERNO).get(0).x(), EPS);
        assertEquals(-3.0, OrbitRing.positions(feet, 30, INFERNO).get(0).z(), EPS);
    }

    /** One turn per 30 ticks: the angle grows by 2 pi / 30 a tick, and the bodies stay 45 degrees apart. */
    @Test
    void theRingTurnsOnceEveryThirtyTicksAndItsBodiesStayAnEighthApart() {
        for (int t = 0; t < 60; t++) {
            assertEquals(2 * Math.PI / 30, OrbitRing.angle(0, t + 1, INFERNO) - OrbitRing.angle(0, t, INFERNO), EPS);
            for (int i = 1; i < 8; i++) {
                assertEquals(2 * Math.PI / 8, OrbitRing.angle(i, t, INFERNO) - OrbitRing.angle(i - 1, t, INFERNO), EPS);
            }
        }
        var reverse = new CastSpec.Orbit(8, 6.0, 2.0, 200, -30, 20, 1.2, "magma_block", 0.4, null, null, 0, "red");
        assertEquals(-2 * Math.PI / 30, OrbitRing.angle(0, 1, reverse) - OrbitRing.angle(0, 0, reverse), EPS,
                "a negative turn_ticks turns the other way");
    }

    /** I6: ten damage ticks, at 20, 40, ..., 200; none at the cast. */
    @Test
    void theDamageTicksAreTheTenEveryTwentyFromTwentyToTwoHundred() {
        assertEquals(List.of(20, 40, 60, 80, 100, 120, 140, 160, 180, 200), OrbitRing.damageTicks(INFERNO));
        List<Integer> seen = new ArrayList<>();
        for (int t = -5; t <= 260; t++) if (OrbitRing.isDamageTick(t, INFERNO)) seen.add(t);
        assertEquals(OrbitRing.damageTicks(INFERNO), seen);
        assertFalse(OrbitRing.isDamageTick(0, INFERNO), "not at the cast");
        assertFalse(OrbitRing.isDamageTick(220, INFERNO), "not past the end");
    }

    /** I6: inside is the disc, its edge included (Smolder's `d <= radius`). */
    @Test
    void insideIsTheDiscItsEdgeIncluded() {
        assertTrue(OrbitRing.inside(0.0, 2.0));
        assertTrue(OrbitRing.inside(2.0, 2.0), "on the edge");
        assertFalse(OrbitRing.inside(2.0001, 2.0));
        assertFalse(OrbitRing.inside(Double.NaN, 2.0));
    }

    /** I7: the flash every 4 ticks from the cast (the Phalanx's every_ticks: 4). */
    @Test
    void theFlashIsEveryFourTicks() {
        List<Integer> flashes = new ArrayList<>();
        for (int t = 0; t <= 12; t++) if (OrbitRing.flashes(t, INFERNO)) flashes.add(t);
        assertEquals(List.of(0, 4, 8, 12), flashes);
        var none = new CastSpec.Orbit(8, 6.0, 2.0, 200, 30, 20, 1.2, "magma_block", 0.4, "trail", null, 0, "red");
        assertFalse(OrbitRing.flashes(0, none), "no flash visual, no flash");
    }

    /** I8: "Inferno   10.0s", counting down in tenths as Solar Divergence's does (rounded up), and the fill running down. */
    @Test
    void theBarReadsTheNameAndTheSecondsLeftInTenths() {
        assertEquals("Inferno   10.0s", OrbitRing.barText("Inferno", 200));
        assertEquals("Inferno   9.9s", OrbitRing.barText("Inferno", 198));
        assertEquals("Inferno   9.9s", OrbitRing.barText("Inferno", 197));
        assertEquals("Inferno   0.1s", OrbitRing.barText("Inferno", 1));
        assertEquals("Inferno   0.0s", OrbitRing.barText("Inferno", 0));
        assertEquals(1.0f, OrbitRing.barProgress(200, 200));
        assertEquals(0.5f, OrbitRing.barProgress(100, 200));
        assertEquals(0.0f, OrbitRing.barProgress(0, 200));
    }
}
