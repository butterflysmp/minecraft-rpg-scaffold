package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * E3 (the seat, 2026-12-07): A CROSSBOW'S MAGAZINE READS NO PLAYER QUIVER STAT. {@link QuiverSize#magazine} takes the
 * authored size and the crossbow's own percent, and nothing else: there is no argument a player's flat stat could reach.
 */
class QuiverSizeMagazineTest {

    @Test
    void everyShippedMagazineIsItsAuthoredSizeWithNoPercent() {
        for (int authored : new int[] {2, 5, 8, 12}) {
            assertEquals(authored, QuiverSize.magazine(authored, QuiverSize.NO_PERCENT), "quiver_size " + authored);
        }
    }

    /** The Boltor stays 8 with leggings III on, while the same leggings take HIS quiver from 24 to 42. */
    @Test
    void theBoltorStaysEightWhileLeggingsThreeTakeHisQuiverToFortyTwo() {
        assertEquals(42, PlayerQuiver.capacity(18, 0));
        assertEquals(8, QuiverSize.magazine(8, QuiverSize.NO_PERCENT));
        assertEquals(26, QuiverSize.resolve(8, 18, 0), "the control: the old resolve would have given the Boltor 26");
    }

    /** Through resolve, so Ben's ".5s round up" and the floor are the same rule: 5 x 1.5 = 7.5 -> 8, and never below 1. */
    @Test
    void itRoundsAndFloorsAsResolveDoes() {
        assertEquals(8, QuiverSize.magazine(5, 50));
        assertEquals(QuiverSize.MIN_CAPACITY, QuiverSize.magazine(2, -100));
    }

    /**
     * M2 (the seat, 2026-12-07; Ben: Extended Mag, "25/50/75%"): the seat's table, EXECUTED, the whole grid. Half-up
     * (Ben's ".5s round up"): 2 x 1.25 = 2.5 -> 3, 2 x 1.75 = 3.5 -> 4, 5 x 1.5 = 7.5 -> 8, 5 x 1.75 = 8.75 -> 9.
     */
    @Test
    void extendedMagsTableOnEveryShippedMagazine() {
        int[][] table = {
                {2, 3, 3, 4},      // Breacher
                {5, 6, 8, 9},      // Crossbow, Dragon's Breath
                {8, 10, 12, 14},   // Boltor
                {12, 15, 18, 21},  // Locust
        };
        double[] levels = {25, 50, 75};
        for (int[] row : table) {
            for (int i = 0; i < levels.length; i++) {
                assertEquals(row[i + 1], QuiverSize.magazine(row[0], levels[i]), row[0] + " at +" + levels[i] + "%");
            }
        }
    }
}
