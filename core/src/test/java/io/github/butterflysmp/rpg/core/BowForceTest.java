package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.combat.BowForce;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * T4 OF THE RANGER REWORK (the seat, 2026-12-05): the force at h = 0, the threshold, N/2, N and 2N for N = 12, 16 and
 * 20. Every figure below was EXECUTED (jshell, the same float arithmetic) before it was written here, and is asserted
 * exactly: a float is a float.
 */
class BowForceTest {

    /** A literal transcription of {@code BowItem.getPowerForTime(int)} (READ, javap, 26.3), used only as the oracle. */
    private static float vanilla(int ticks) {
        float f = (float) ticks / 20.0f;
        f = (f * f + f * 2.0f) / 3.0f;
        if (f > 1.0f) f = 1.0f;
        return f;
    }

    @Test
    void theGrid() {
        // N = 12: threshold 2 ticks.
        assertEquals(0.0f, BowForce.force(0, 12));
        assertEquals(0.05787037f, BowForce.force(1, 12));
        assertEquals(0.12037036f, BowForce.force(2, 12));
        assertEquals(0.41666666f, BowForce.force(6, 12));
        assertEquals(1.0f, BowForce.force(12, 12));
        assertEquals(1.0f, BowForce.force(24, 12));
        // N = 16: threshold 3 ticks.
        assertEquals(0.0f, BowForce.force(0, 16));
        assertEquals(0.088541664f, BowForce.force(2, 16));
        assertEquals(0.13671875f, BowForce.force(3, 16));
        assertEquals(0.41666666f, BowForce.force(8, 16));
        assertEquals(1.0f, BowForce.force(16, 16));
        assertEquals(1.0f, BowForce.force(32, 16));
        // N = 20: threshold 3 ticks, vanilla's own.
        assertEquals(0.0f, BowForce.force(0, 20));
        assertEquals(0.07f, BowForce.force(2, 20));
        assertEquals(0.10750001f, BowForce.force(3, 20));
        assertEquals(0.41666666f, BowForce.force(10, 20));
        assertEquals(1.0f, BowForce.force(20, 20));
        assertEquals(1.0f, BowForce.force(40, 20));
    }

    @Test
    void theThresholdIsVanillasPointOne() {
        assertEquals(2, BowForce.thresholdTicks(12));
        assertEquals(3, BowForce.thresholdTicks(16));
        assertEquals(3, BowForce.thresholdTicks(20));
        assertFalse(BowForce.fires(BowForce.force(1, 12)));
        assertTrue(BowForce.fires(BowForce.force(2, 12)));
        assertFalse(BowForce.fires(BowForce.force(2, 16)));
        assertTrue(BowForce.fires(BowForce.force(3, 16)));
        assertFalse(BowForce.fires(BowForce.force(2, 20)));
        assertTrue(BowForce.fires(BowForce.force(3, 20)));
        assertFalse(BowForce.fires(0.0f), "a hold of nothing fires nothing");
    }

    @Test
    void atTwentyTicksItIsVanillasCurveBitForBit() {
        for (int h = 0; h <= 60; h++) {
            assertEquals(vanilla(h), BowForce.force(h, 20), "h = " + h);
        }
    }

    @Test
    void aFasterBowReachesFullForceSooner() {
        // The same fraction of each bow's own draw is the same force (h x 20 / N).
        assertEquals(BowForce.force(10, 20), BowForce.force(6, 12));
        assertEquals(BowForce.force(15, 20), BowForce.force(12, 16));
        assertTrue(BowForce.force(11, 12) < 1.0f && BowForce.force(12, 12) == 1.0f, "full at N, not before");
    }

    @Test
    void aBowMustHaveADraw() {
        assertThrows(IllegalArgumentException.class, () -> BowForce.force(10, 0));
    }
}
