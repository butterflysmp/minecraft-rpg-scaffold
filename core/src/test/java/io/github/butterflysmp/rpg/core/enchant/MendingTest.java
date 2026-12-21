package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.weapon.Durability;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MENDING (the seat's brief of 2026-12-20, update 6, E2 and E3). Ben: "Three levels, 2/3/4 durability per xp point picked up.
 * xp Picked up DOES NOT go to your XP resource but DOES count toward your player level"; the rest "goes to you as normal".
 */
class MendingTest {

    // ---- E2: one item ----

    @Test
    void nothingMissingUsesNothing_andEveryPointIsLeft() {
        assertEquals(new Mending.Repair(0, 0, 7), Mending.repair(7, 0, 4));
        assertEquals(new Mending.Repair(0, 0, 7), Mending.repair(7, -3, 4), "a negative missing is nothing missing");
    }

    @Test
    void oneMissingAtRateFourUsesOnePoint() {
        assertEquals(new Mending.Repair(1, 1, 6), Mending.repair(7, 1, 4));
    }

    @Test
    void theFewestPointsThatRestoreTheMissing_ceilOfMissingOverRate() {
        // 10 missing at 4 per point: ceil(10 / 4) = 3 points, restoring min(10, 12) = 10.
        assertEquals(new Mending.Repair(3, 10, 7), Mending.repair(10, 10, 4));
        // 9 missing at 3: exactly 3 points, 9 restored.
        assertEquals(new Mending.Repair(3, 9, 2), Mending.repair(5, 9, 3));
        // 5 missing at 2: ceil(2.5) = 3 points, restoring min(5, 6) = 5, never 6.
        assertEquals(new Mending.Repair(3, 5, 0), Mending.repair(3, 5, 2));
    }

    @Test
    void aPickupSmallerThanTheNeedUsesAllOfIt() {
        // 595 missing (a Common tool at its floor) at 2 per point: 7 points restore 14, none left.
        assertEquals(new Mending.Repair(7, 14, 0), Mending.repair(7, 595, 2));
        assertEquals(new Mending.Repair(1, 4, 0), Mending.repair(1, 595, 4));
    }

    @Test
    void noRateOrNoPickupMendsNothing() {
        assertEquals(new Mending.Repair(0, 0, 7), Mending.repair(7, 100, 0), "no active Mending");
        assertEquals(new Mending.Repair(0, 0, 0), Mending.repair(0, 100, 4), "no points");
        assertEquals(new Mending.Repair(0, 0, -2), Mending.repair(-2, 100, 4), "a negative amount passes through untouched");
    }

    @Test
    void wholeNumbersOnly_andNoOverflowAtTheExtremes() {
        Mending.Repair r = Mending.repair(Integer.MAX_VALUE, Integer.MAX_VALUE, 4);
        // ceil(MAX / 4) = 536870912 points; restored is the whole missing, never more.
        assertEquals(536_870_912, r.used());
        assertEquals(Integer.MAX_VALUE, r.restored());
        assertEquals(Integer.MAX_VALUE - 536_870_912, r.left());
    }

    @Test
    void theWholeGridOfSmallCases_usedRestoredAndLeftAgreeWithTheRule() {
        for (int rate = 1; rate <= 4; rate++) {
            for (int missing = 0; missing <= 30; missing++) {
                for (int picked = 0; picked <= 30; picked++) {
                    Mending.Repair r = Mending.repair(picked, missing, rate);
                    int need = (missing + rate - 1) / rate;
                    assertEquals(Math.min(picked, need), r.used(), "used " + picked + "/" + missing + "/" + rate);
                    assertEquals(Math.min(missing, r.used() * rate), r.restored(), "restored " + picked + "/" + missing + "/" + rate);
                    assertEquals(picked - r.used(), r.left(), "left " + picked + "/" + missing + "/" + rate);
                }
            }
        }
    }

    // ---- the levels: value_by_level is the rate ----

    @Test
    void theRateIsTheLevelsValue_noneBelowLevelOne() {
        List<Integer> shipped = List.of(2, 3, 4);
        assertEquals(0, Mending.perPointAt(shipped, 0));
        assertEquals(2, Mending.perPointAt(shipped, 1));
        assertEquals(3, Mending.perPointAt(shipped, 2));
        assertEquals(4, Mending.perPointAt(shipped, 3));
        assertEquals(4, Mending.perPointAt(shipped, 9), "a level above the list reads its last entry (EnchantCurve)");
        assertEquals(0, Mending.perPointAt(List.of(), 2));
    }

    // ---- E3: several items, in order ----

    @Test
    void theFirstDamagedItemTakesTheWholePickup_theRestGoesOnInOrder() {
        // main hand 5 missing at 2, off hand 8 missing at 4, elytra 100 missing at 3; 10 points.
        Mending.Split s = Mending.split(10, List.of(new Mending.Target(5, 2), new Mending.Target(8, 4),
                new Mending.Target(100, 3)));
        assertEquals(new Mending.Repair(3, 5, 7), s.repairs().get(0));   // ceil(5/2) = 3
        assertEquals(new Mending.Repair(2, 8, 5), s.repairs().get(1));   // ceil(8/4) = 2
        assertEquals(new Mending.Repair(5, 15, 0), s.repairs().get(2));  // all 5 left, 15 of 100
        assertEquals(0, s.left());
        assertEquals(10, s.used());
    }

    @Test
    void anUndamagedOrUnenchantedItemIsSkipped_andWhatNoneNeedsReachesThePlayer() {
        Mending.Split s = Mending.split(10, List.of(new Mending.Target(0, 4), new Mending.Target(50, 0),
                new Mending.Target(3, 3)));
        assertEquals(new Mending.Repair(0, 0, 10), s.repairs().get(0));
        assertEquals(new Mending.Repair(0, 0, 10), s.repairs().get(1));
        assertEquals(new Mending.Repair(1, 3, 9), s.repairs().get(2));
        assertEquals(9, s.left());
        assertEquals(1, s.used());
    }

    @Test
    void noTargetsLeavesEveryPoint() {
        Mending.Split s = Mending.split(6, List.of());
        assertEquals(6, s.left());
        assertEquals(0, s.used());
        assertTrue(s.repairs().isEmpty());
    }

    @Test
    void theOrderDecidesWhoIsRepaired() {
        // Same two items, swapped: 2 points, both damaged. The first in the order takes both points.
        Mending.Split mainFirst = Mending.split(2, List.of(new Mending.Target(10, 2), new Mending.Target(10, 2)));
        assertEquals(4, mainFirst.repairs().get(0).restored());
        assertEquals(0, mainFirst.repairs().get(1).restored());
    }

    // ---- E6: a stopped tool is mended, and works again above the floor ----

    @Test
    void aToolAtItsFloorIsMendedAndIsNoLongerBroken() {
        int max = 596;                       // a Common tool (content/durability.yml)
        int damage = max - Durability.MIN_USES;   // the floor: 595 damage, one use left, stopped
        assertTrue(Durability.isBroken(damage, max), "CONTROL: at the floor it is stopped");
        Mending.Repair r = Mending.repair(1, damage, 2);
        int after = Durability.repair(damage, r.restored());
        assertEquals(593, after);
        assertFalse(Durability.isBroken(after, max), "one point at level I lifts it above the floor");
        // The elytra (Rare, 1365) the same: the normal game glides it while damage < max - 1 (ItemStack.nextDamageWillBreak).
        int elytra = 1365;
        int stopped = elytra - Durability.MIN_USES;
        assertTrue(Durability.isBroken(stopped, elytra));
        assertFalse(Durability.isBroken(Durability.repair(stopped, Mending.repair(1, stopped, 4).restored()), elytra));
    }
}
