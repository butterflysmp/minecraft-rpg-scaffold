package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UPDATE 7 (2026-12-21): THE MAGE NEVER LANDS ON THE DRAGON'S PERCH. Ben: "the mage spawned inside of where the dragon
 * perches"; asked how far from the centre he should always land, he chose "At least 16 blocks". The landing is DRAWN
 * over the ring between the least and the greatest distance (uniform over its area), never drawn over the disc and
 * thrown away, so every one of the fight's tries is spent on finding ground.
 */
class MageLandingBandTest {

    /** A {@code Random} whose {@code nextDouble()} answers the queued numbers, in order: the edges of u, exactly. */
    private static final class Queued extends Random {
        private final Deque<Double> next = new ArrayDeque<>();

        Queued(double... values) {
            for (double v : values) next.add(v);
        }

        @Override
        public double nextDouble() {
            return next.removeFirst();
        }
    }

    /**
     * How far the POINT may read from its drawn radius. EXECUTED (the mutation that pinned the radius at 16): the point
     * (16 cos a, 16 sin a) read 15.999999999999998 from C at some angle. The radius itself is held to the band exactly
     * below; the point only to within this, a billionth of a block.
     */
    private static final double POINT_SLACK_BLOCKS = 1e-9;

    @Test
    void everyPointOfTheBandIsAtLeastTheMinimumAndAtMostTheMaximumFromC() {
        Random rng = new Random(42);
        int n = 20_000;
        int innerHalf = 0;
        double least = Double.MAX_VALUE;
        double most = 0.0;
        for (int i = 0; i < n; i++) {
            double[] p = RandomLanding.pick(16.0, 36.0, rng);
            double d = Math.hypot(p[0], p[1]);
            assertTrue(d >= 16.0 - POINT_SLACK_BLOCKS, "at least the minimum: " + d);
            assertTrue(d <= 36.0 + POINT_SLACK_BLOCKS, "at most the maximum: " + d);
            least = Math.min(least, d);
            most = Math.max(most, d);
            // The radius that halves the band's AREA: sqrt((16^2 + 36^2) / 2).
            if (d <= Math.sqrt((16.0 * 16.0 + 36.0 * 36.0) / 2.0)) innerHalf++;
        }
        // Uniform over the AREA: half the points inside the radius that halves it (a radius uniform over 16 to 36 would
        // put about 0.59 there: the area-halving radius is about 27.86, about 11.86 of the band's 20 blocks).
        assertEquals(0.5, innerHalf / (double) n, 0.02);
        assertTrue(least < 16.5 && most > 35.5, "the whole band is reached: " + least + " to " + most);
    }

    /** u = 0 is the inner edge and u just under 1 the outer one; executed, not predicted (see the printed values). */
    @Test
    void theEdgesOfUAreTheEdgesOfTheBand() {
        double justUnder = Math.nextDown(1.0);
        double rIn = RandomLanding.radius(16.0, 36.0, 0.0);
        double rOut = RandomLanding.radius(16.0, 36.0, justUnder);
        System.out.println("MLBAND radius u=0 " + rIn + " u=nextDown(1) " + rOut);
        assertEquals(16.0, rIn, 0.0, "u = 0: exactly the minimum");
        assertTrue(rOut >= 16.0 && rOut <= 36.0, "u just under 1: inside the band, exactly: " + rOut);
        // The radius over a grid of u, the edges included: never outside the band, exactly.
        for (int k = 0; k <= 1_000; k++) {
            double u = k == 1_000 ? justUnder : k / 1_000.0;
            double r = RandomLanding.radius(16.0, 36.0, u);
            assertTrue(r >= 16.0 && r <= 36.0, "u=" + u + " r=" + r);
        }

        double[] inner = RandomLanding.pick(16.0, 36.0, new Queued(0.0, 0.0));
        System.out.println("MLBAND inner " + inner[0] + " " + inner[1]);
        assertEquals(16.0, inner[0], 0.0, "u = 0, angle 0: due east at exactly the minimum");
        assertEquals(0.0, inner[1], 0.0);
        for (double angleU : new double[] {0.0, 0.125, 0.3, 0.5, 0.77, justUnder}) {
            double[] in = RandomLanding.pick(16.0, 36.0, new Queued(0.0, angleU));
            double[] out = RandomLanding.pick(16.0, 36.0, new Queued(justUnder, angleU));
            double dIn = Math.hypot(in[0], in[1]);
            double dOut = Math.hypot(out[0], out[1]);
            System.out.println("MLBAND angleU=" + angleU + " in=" + dIn + " out=" + dOut);
            assertEquals(rIn, dIn, POINT_SLACK_BLOCKS, "u = 0 lands on the inner edge");
            assertEquals(rOut, dOut, POINT_SLACK_BLOCKS, "u just under 1 lands on the outer edge");
        }
    }

    /** A minimum of 0 is today's disc EXACTLY: the same numbers for the same seed as the old one-argument pick. */
    @Test
    void aMinimumOfZeroIsTodaysDiscNumberForNumber() {
        Random a = new Random(7);
        Random b = new Random(7);
        for (int i = 0; i < 1_000; i++) {
            double[] ring = RandomLanding.pick(0.0, 36.0, a);
            // The disc as it was written before this piece (RandomLanding at ef3b9bb9), restated here.
            double r = 36.0 * Math.sqrt(b.nextDouble());
            double t = 2.0 * Math.PI * b.nextDouble();
            assertEquals(r * Math.cos(t), ring[0], 0.0, "draw " + i);
            assertEquals(r * Math.sin(t), ring[1], 0.0, "draw " + i);
        }
        // And the old one-argument pick, kept for the waves' spawn spots, is that same disc.
        Random c = new Random(7);
        Random d = new Random(7);
        for (int i = 0; i < 1_000; i++) {
            double[] old = RandomLanding.pick(36.0, c);
            double[] ring = RandomLanding.pick(0.0, 36.0, d);
            assertEquals(old[0], ring[0], 0.0);
            assertEquals(old[1], ring[1], 0.0);
        }
    }

    /** The choice for min = max: the circle of that radius (allowed). A minimum past the maximum is refused. */
    @Test
    void aMinimumEqualToTheMaximumIsTheCircleAndOnePastItIsRefused() {
        Random rng = new Random(3);
        for (int i = 0; i < 1_000; i++) {
            double[] p = RandomLanding.pick(20.0, 20.0, rng);
            assertEquals(20.0, Math.hypot(p[0], p[1]), 1e-9, "on the circle");
        }
        IllegalArgumentException past = assertThrows(IllegalArgumentException.class,
                () -> RandomLanding.pick(36.5, 36.0, new Random(1)));
        assertTrue(past.getMessage().contains("36.5") && past.getMessage().contains("36.0"), past.getMessage());
        assertThrows(IllegalArgumentException.class, () -> RandomLanding.pick(-1.0, 36.0, new Random(1)));
        assertThrows(IllegalArgumentException.class, () -> RandomLanding.pick(Double.NaN, 36.0, new Random(1)));
    }

    // ---- FightSettings: the number arrives, and is checked, in core ----

    private static FightSettings withMinimum(double min) {
        return new FightSettings(48.0, 12.0, 3.8, 0.6, 1.0, 10, 240L, 40L, 20.0, min);
    }

    @Test
    void theSettingsCarryTheMinimumAndTheBandItLeaves() {
        FightSettings s = withMinimum(16.0);
        assertEquals(16.0, s.minLandingDistanceBlocks(), 0.0);
        assertEquals(36.0, s.maxLandingDistanceBlocks(), 0.0);
        assertEquals(0.0, withMinimum(0.0).minLandingDistanceBlocks(), 0.0, "0 is allowed: today's disc");
    }

    @Test
    void aMinimumThatLeavesNowhereToLandIsRefused() {
        IllegalArgumentException atMax = assertThrows(IllegalArgumentException.class, () -> withMinimum(36.0));
        assertTrue(atMax.getMessage().contains("minLandingDistanceBlocks 36.0")
                && atMax.getMessage().contains("36.0"), atMax.getMessage());
        assertThrows(IllegalArgumentException.class, () -> withMinimum(40.0));
        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class, () -> withMinimum(-0.5));
        assertTrue(negative.getMessage().contains("minLandingDistanceBlocks"), negative.getMessage());
        assertThrows(IllegalArgumentException.class, () -> withMinimum(Double.NaN));
        // Just under the maximum is a band, however thin.
        assertEquals(Math.nextDown(36.0), withMinimum(Math.nextDown(36.0)).minLandingDistanceBlocks(), 0.0);
    }
}
