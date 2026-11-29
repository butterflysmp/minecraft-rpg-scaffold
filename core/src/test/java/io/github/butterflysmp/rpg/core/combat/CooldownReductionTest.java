package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ONE SEAM (the seat's T3, 2026-11-28; Ben: "Decreases weapon and ability cooldowns by 10/20/30% (This does not
 * include ultimate abilities)"), as a table. {@code ticks = round-half-up(base x (1 - percent / 100))}, never below
 * {@link CooldownReduction#FLOOR_TICKS} and never above the base; the percent clamped to 0..90 where it is read.
 */
class CooldownReductionTest {

    /** T3's table: every shipped base a reduced cooldown can meet, at 0 / I / II / III; and the clamp and floor cases. */
    @Test
    void theTable() {
        int[][] rows = {
                // base, percent, expected
                {140, 0, 140}, {140, 10, 126}, {140, 20, 112}, {140, 30, 98},     // Blast Fungus (CH2, CH3)
                {80, 30, 56},                                                      // T5: (140 - 60) x 0.7
                {100, 10, 90}, {100, 20, 80}, {100, 30, 70},                       // Solar Lance (CH5)
                {16, 10, 14}, {16, 20, 13}, {16, 30, 11},                          // the Boltor: 14.4, 12.8, 11.2
                {12, 10, 11}, {12, 20, 10}, {12, 30, 8},                           // 10.8, 9.6, 8.4
                {8, 10, 7}, {8, 20, 6}, {8, 30, 6},                                // 7.2, 6.4, 5.6
                {5, 10, 5}, {5, 30, 4},                                            // 4.5 -> 5 (HALF UP); 3.5 -> 4
                {15, 10, 14}, {15, 30, 11},                                        // 13.5 -> 14 (HALF UP); 10.5 -> 11
                {6, 30, 4},                                                        // 4.2 -> 4
                {6, 90, 4},                                                        // 0.6, floored at 4
                {4, 30, 4}, {3, 30, 3}, {0, 30, 0},                                // never above the base
                {100, 95, 10}, {100, 200, 10},                                     // the clamp: 90 at most
                {100, -10, 100},                                                   // and 0 at least: never lengthens
                {6000, 30, 4200},                                                  // what Smolder WOULD be (it is not reduced)
        };
        List<String> wrong = new ArrayList<>();
        for (int[] r : rows) {
            int got = CooldownReduction.reduce(r[0], r[1]);
            if (got != r[2]) wrong.add("base " + r[0] + " at " + r[1] + "%: expected " + r[2] + ", got " + got);
        }
        assertEquals(List.of(), wrong);
    }

    /** Round HALF UP, not half-even: 4.5 -> 5 and 13.5 -> 14 (Math.rint would give 4 and 14; Math.round agrees here). */
    @Test
    void halfUp() {
        assertEquals(5, CooldownReduction.reduce(5, 10));    // 4.5
        assertEquals(3, CooldownReduction.reduce(3, 10));    // 2.7 -> 3, and never above the base (3)
        assertEquals(11, CooldownReduction.reduce(25, 58));  // 25 x 0.42 = 10.5 -> 11 (half-even would give 10)
    }

    /** The clamp, where the stat is READ: 0..90. */
    @Test
    void theClamp() {
        assertEquals(0.0, CooldownReduction.clamp(-5), 0.0);
        assertEquals(0.0, CooldownReduction.clamp(Double.NaN), 0.0);
        assertEquals(30.0, CooldownReduction.clamp(30), 0.0);
        assertEquals(90.0, CooldownReduction.clamp(120), 0.0);
        assertEquals(90, CooldownReduction.MAX_PERCENT);
        assertEquals(4, CooldownReduction.FLOOR_TICKS);
    }

    /** T4: which kinds it reduces. Weapon and active, by Ben's words; ultimate never; accessory SEAT PLACEHOLDER (no); other no. */
    @Test
    void whatItReduces() {
        assertTrue(CooldownReduction.Kind.WEAPON.reduced());
        assertTrue(CooldownReduction.Kind.ACTIVE.reduced());
        assertFalse(CooldownReduction.Kind.ULTIMATE.reduced(), "BEN: (This does not include ultimate abilities)");
        assertFalse(CooldownReduction.Kind.ACCESSORY.reduced(), "SEAT PLACEHOLDER 2026-11-28, OPEN FOR BEN");
        assertFalse(CooldownReduction.Kind.OTHER.reduced());
    }

    /** T3/T8: a start records the base, the percent APPLIED (0 for a kind it does not reduce), the ticks and the kind. */
    @Test
    void aStart_recordsWhatWasApplied() {
        assertEquals(new CooldownReduction.Start(140, 30, 98, CooldownReduction.Kind.WEAPON),
                CooldownReduction.start(140, 30, CooldownReduction.Kind.WEAPON));
        assertEquals(new CooldownReduction.Start(6000, 0, 6000, CooldownReduction.Kind.ULTIMATE),
                CooldownReduction.start(6000, 30, CooldownReduction.Kind.ULTIMATE), "CH6: reduction=0 ticks=6000");
        assertEquals(new CooldownReduction.Start(1200, 0, 1200, CooldownReduction.Kind.ACCESSORY),
                CooldownReduction.start(1200, 30, CooldownReduction.Kind.ACCESSORY));
        assertEquals(new CooldownReduction.Start(100, 90, 10, CooldownReduction.Kind.ACTIVE),
                CooldownReduction.start(100, 150, CooldownReduction.Kind.ACTIVE), "the clamp is in the record too");
    }

    /** T8: the trace line, whole. */
    @Test
    void theTraceLine() {
        assertEquals("COOLDOWN start player=Ben key=blast_fungus/right_click base=140 reduction=30 ticks=98 kind=weapon tick=1200",
                CooldownReduction.start(140, 30, CooldownReduction.Kind.WEAPON).line("Ben", "blast_fungus/right_click", 1200));
    }
}
