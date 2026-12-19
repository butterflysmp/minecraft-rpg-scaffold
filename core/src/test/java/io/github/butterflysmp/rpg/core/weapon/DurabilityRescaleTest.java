package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SAME SHARE OF THE BAR (Ben, 2026-12-19: "Keep the same share of the bar"): {@link Durability#rescale}, executed over
 * the WHOLE grid, never samples. Every old maximum is a vanilla maximum a shipped durable material has today (vanilla
 * 26.3's max_damage, the figures {@code ShippedDurability} measured, plus the slingshots' authored 384), every new maximum
 * is one of Ben's six, and every old damage from 0 to the old maximum is asked.
 */
class DurabilityRescaleTest {

    /** Every non-zero max_damage in {@code ShippedDurability}'s table (vanilla 26.3), distinct; 384 is also the slingshots'. */
    static final int[] OLD_MAXIMA = {
            32, 55, 59, 65, 75, 77, 80, 91, 105, 112, 121, 131, 143, 165, 176, 190, 195, 225, 238, 240, 250, 336, 363, 384,
            407, 429, 465, 481, 495, 528, 555, 592, 1561, 2031};

    /** Ben's six, 2026-12-19, as he typed them: Common 596 to Exotic 5680. */
    static final int[] BENS_SIX = {596, 988, 1365, 2051, 3862, 5680};

    @Test
    void theWholeGrid_boundsMonotonicZeroBrokenAndNotBroken() {
        long cells = 0;
        for (int oldMax : OLD_MAXIMA) {
            for (int newMax : BENS_SIX) {
                int previous = -1;
                for (int d = 0; d <= oldMax; d++) {
                    int r = Durability.rescale(d, oldMax, newMax);
                    String at = "rescale(" + d + ", " + oldMax + ", " + newMax + ") = " + r;
                    assertTrue(r >= 0 && r <= newMax - 1, "between 0 and newMax - 1: " + at);
                    assertTrue(r >= previous, "never decreases as the damage rises: " + at + ", previous " + previous);
                    if (d == 0) assertEquals(0, r, "0 gives 0: " + at);
                    if (Durability.isBroken(d, oldMax)) {
                        assertEquals(newMax - 1, r, "broken stays broken: " + at);
                    } else {
                        assertTrue(r <= newMax - 2, "not broken never arrives broken: " + at);
                        assertTrue(!Durability.isBroken(r, newMax), at);
                    }
                    previous = r;
                    cells++;
                }
            }
        }
        System.out.println("RESCALE GRID cells=" + cells + " old maxima=" + OLD_MAXIMA.length + " new maxima=" + BENS_SIX.length);
    }

    @Test
    void equalMaximaAreTheIdentityOnEveryLegalDamage() {
        for (int[] set : new int[][] {BENS_SIX, OLD_MAXIMA}) {
            for (int max : set) {
                for (int d = 0; d <= max - 1; d++) {
                    assertEquals(d, Durability.rescale(d, max, max), "rescale(" + d + ", " + max + ", " + max + ")");
                }
                assertEquals(max - 1, Durability.rescale(max + 50, max, max), "an over-maximum damage is clamped, as before");
                assertEquals(0, Durability.rescale(-5, max, max), "a negative damage is clamped, as before");
            }
        }
    }

    /**
     * F's D: after the first re-mint carries an item onto its rarity's maximum, every later re-mint is the identity on its
     * wear. Executed for every old maximum, every one of the six, every damage: three re-mints in a row.
     */
    @Test
    void afterTheFirstRemint_everyLaterRemintIsTheIdentity() {
        for (int oldMax : OLD_MAXIMA) {
            for (int newMax : BENS_SIX) {
                for (int d = 0; d <= oldMax; d++) {
                    int first = Durability.rescale(d, oldMax, newMax);
                    int second = Durability.rescale(first, newMax, newMax);
                    int third = Durability.rescale(second, newMax, newMax);
                    assertEquals(first, second, "the second re-mint, from " + d + "/" + oldMax);
                    assertEquals(first, third, "the third re-mint, from " + d + "/" + oldMax);
                }
            }
        }
    }

    @Test
    void noDurabilityOnEitherSideIsZero() {
        assertEquals(0, Durability.rescale(100, 250, 0), "the fresh item has none");
        assertEquals(0, Durability.rescale(100, 250, -1), "the fresh item has none");
        assertEquals(0, Durability.rescale(0, 0, 596), "a stick slingshot minted before its durability arrives unworn");
        assertEquals(0, Durability.rescale(37, 0, 596), "whatever damage the old stick carried, it had no maximum");
    }

    /** The examples the PR body quotes, executed and printed. */
    @Test
    void theQuotedExamples() {
        int[][] rows = {
                {1000, 1561, 988},   // a diamond sword, 1000 used of 1561, at 988 (uncommon)
                {780, 1561, 988},    // a diamond sword, 780 used of 1561, at 988
                {125, 250, 596},     // an iron sword, 125 used of 250, at 596 (common)
                {383, 384, 596},     // a bow (or a slingshot), 383 used of 384: broken, at 596
                {382, 384, 596},     // a bow, 382 used of 384: one use left, at 596
        };
        int[] expected = {633, 494, 298, 595, 593};
        for (int i = 0; i < rows.length; i++) {
            int r = Durability.rescale(rows[i][0], rows[i][1], rows[i][2]);
            System.out.println("RESCALE EXAMPLE " + rows[i][0] + "/" + rows[i][1] + " -> " + r + "/" + rows[i][2]
                    + " (" + (rows[i][2] - r) + " uses left)");
            assertEquals(expected[i], r, rows[i][0] + "/" + rows[i][1] + " at " + rows[i][2]);
        }
    }

    /** Half up, at an exact half and either side of it, on fixtures far from the broken floor. */
    @Test
    void roundsHalfUp() {
        assertEquals(3, Durability.rescale(1, 4, 10), "1 of 4 at 10: 2.5 -> 3");
        assertEquals(2, Durability.rescale(3, 20, 10), "3 of 20 at 10: 1.5 -> 2");
        assertEquals(1, Durability.rescale(1, 8, 10), "1 of 8 at 10: 1.25 -> 1");
        assertEquals(2, Durability.rescale(4, 20, 10), "4 of 20 at 10: 2.0 -> 2");
        assertEquals(2, Durability.rescale(7, 40, 10), "7 of 40 at 10: 1.75 -> 2");
    }
}
