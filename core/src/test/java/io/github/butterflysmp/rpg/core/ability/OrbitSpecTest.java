package io.github.butterflysmp.rpg.core.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RING'S REFUSALS (Inferno, I4): every bad value a file could author, caused, and the message read by its name. No
 * bundled content reaches any of them.
 */
class OrbitSpecTest {

    private static CastSpec.Orbit orbit(int count, double start, double end, int duration, int turn, int interval,
                                        String block, double size, String flash, int flashEvery, String bar) {
        return new CastSpec.Orbit(count, start, end, duration, turn, interval, 1.2, block, size, "trail", flash,
                flashEvery, bar);
    }

    private static String refusal(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    @Test
    void aGoodRingLoadsAndABlankVisualIsNone() {
        var ok = new CastSpec.Orbit(8, 6.0, 2.0, 200, 30, 20, 1.2, "magma_block", 0.4, " ", "", 0, "red");
        assertNull(ok.trail());
        assertNull(ok.flash());
        assertEquals(8, ok.count());
    }

    @Test
    void everyBadValueIsRefusedByName() {
        assertTrue(refusal(() -> orbit(0, 6, 2, 200, 30, 20, "magma_block", 0.4, "f", 4, "red")).contains("count"));
        assertTrue(refusal(() -> orbit(8, 0, 0, 200, 30, 20, "magma_block", 0.4, "f", 4, "red")).contains("start_radius"));
        assertTrue(refusal(() -> orbit(8, 6, -1, 200, 30, 20, "magma_block", 0.4, "f", 4, "red")).contains("end_radius"));
        assertTrue(refusal(() -> orbit(8, 2, 6, 200, 30, 20, "magma_block", 0.4, "f", 4, "red"))
                .contains("must not be above its start_radius"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 0, 30, 20, "magma_block", 0.4, "f", 4, "red")).contains("duration_ticks"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 0, 20, "magma_block", 0.4, "f", 4, "red")).contains("turn_ticks"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 30, 0, "magma_block", 0.4, "f", 4, "red")).contains("interval_ticks"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 30, 20, " ", 0.4, "f", 4, "red")).contains("block"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 30, 20, "magma_block", 0, "f", 4, "red")).contains("size"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 30, 20, "magma_block", 0.4, "f", 0, "red")).contains("flash_every_ticks"));
        assertTrue(refusal(() -> orbit(8, 6, 2, 200, 30, 20, "magma_block", 0.4, "f", 4, "")).contains("bar_color"));
        assertTrue(refusal(() -> new CastSpec.Orbit(8, 6, 2, 200, 30, 20, Double.NaN, "magma_block", 0.4, null, null, 0,
                "red")).contains("height_blocks"));
    }

    @Test
    void anEqualStartAndEndIsALevelRing() {
        assertEquals(3.0, orbit(8, 3, 3, 200, 30, 20, "magma_block", 0.4, null, 0, "red").endRadius());
    }
}
