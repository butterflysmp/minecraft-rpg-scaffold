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
}
