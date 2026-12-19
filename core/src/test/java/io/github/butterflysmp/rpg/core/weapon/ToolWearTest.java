package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OUR TOOLS NEVER BREAK (Ben's bug, 2026-12-18: "Bug, tools can fully break, tested on Iron Pickaxe"), decided purely. The
 * paper side ({@code ToolDurability}) feeds it vanilla's own wear amount off {@code PlayerItemDamageEvent} and the tool's
 * damage, and refuses a broken tool's uses on its answer.
 *
 * <p>Staged on an iron pickaxe's maximum, 250 (READ: {@code docs/accounts/playtest-reads.md}'s tool row), so the floor is
 * 249. The current damages and amounts are chosen so no two read values collide.
 */
class ToolWearTest {

    private static final int MAX = 250;
    private static final int FLOOR = MAX - Durability.MIN_USES;   // 249

    @Test
    void aWearFarFromTheFloorLandsUntouched() {
        assertEquals(1, ToolWear.landed(true, 100, 1, MAX));
        assertEquals(2, ToolWear.landed(true, 100, 2, MAX));
        assertEquals(7, ToolWear.landed(true, 0, 7, MAX));
    }

    @Test
    void aWearThatWouldPassTheFloorIsCutToLandExactlyOnIt() {
        assertEquals(2, ToolWear.landed(true, 247, 5, MAX), "247 + 2 = 249, never 252");
        assertEquals(1, ToolWear.landed(true, 248, 2, MAX), "a hit's 2 from one use short lands as 1");
        assertEquals(1, ToolWear.landed(true, 248, 1, MAX), "the last use lands, onto the floor");
        // Mutation: the floor removed (landed returns amount) -> 5, 2, 1 -> the first two redden.
    }

    @Test
    void aToolAtTheFloorTakesNoMoreWear() {
        assertEquals(0, ToolWear.landed(true, FLOOR, 1, MAX));
        assertEquals(0, ToolWear.landed(true, FLOOR, 2, MAX));
        assertEquals(0, ToolWear.landed(true, FLOOR, Integer.MAX_VALUE, MAX), "no overflow into a repair");
    }

    @Test
    void aVanillaToolThatIsNotOursIsNotFloored() {
        assertEquals(1, ToolWear.landed(false, FLOOR, 1, MAX), "vanilla's break is vanilla's");
        assertEquals(5, ToolWear.landed(false, 247, 5, MAX));
        // Mutation: the ours check removed -> 0 and 2 -> reddens.
    }

    @Test
    void anAmountThatIsNotAWearAndAMaterialWithNoDurabilityAreLeftAlone() {
        assertEquals(0, ToolWear.landed(true, 10, 0, MAX));
        assertEquals(-3, ToolWear.landed(true, 10, -3, MAX), "another plugin's negative is not ours to rewrite");
        assertEquals(4, ToolWear.landed(true, 0, 4, 0), "no durability, nothing to floor");
    }

    /** The whole grid, because an off-by-one lands in one cell: every damage below the floor, amounts 1 to 5. */
    @Test
    void everyCellLandsOnOrBelowTheFloorAndOnlyTheOvershootIsCut() {
        for (int current = 0; current <= FLOOR; current++) {
            for (int amount = 1; amount <= 5; amount++) {
                int landed = ToolWear.landed(true, current, amount, MAX);
                assertEquals(Math.min(amount, FLOOR - current), landed, "current=" + current + " amount=" + amount);
                assertTrue(current + landed <= FLOOR, "never destroyed: current=" + current + " amount=" + amount);
            }
        }
    }

    @Test
    void theCrossingIsTheWearThatLandsOnTheFloorAndOnlyThatOne() {
        assertTrue(ToolWear.crossesIntoBroken(248, 1, MAX));
        assertTrue(ToolWear.crossesIntoBroken(247, 2, MAX));
        assertFalse(ToolWear.crossesIntoBroken(247, 1, MAX), "one use left: not yet broken");
        assertFalse(ToolWear.crossesIntoBroken(FLOOR, 0, MAX), "already broken: no second notice");
        assertFalse(ToolWear.crossesIntoBroken(0, 3, 0), "no durability: never broken");
    }

    @Test
    void aBrokenToolOfOursIsRefusedAndNothingElseIs() {
        assertTrue(ToolWear.refusesUse(true, false, FLOOR, MAX), "ours, at the floor: refused");
        // Mutation: the broken test dropped (a broken tool still breaks a block) -> false -> reddens.
        assertFalse(ToolWear.refusesUse(true, false, FLOOR - 1, MAX), "one use left: it still works");
        assertFalse(ToolWear.refusesUse(true, false, 0, MAX), "unworn: it works");
        // Mutation: refused whatever its wear (an unbroken tool refused) -> true -> reddens.
        assertFalse(ToolWear.refusesUse(false, false, FLOOR, MAX), "a vanilla tool is not ours to refuse");
        assertFalse(ToolWear.refusesUse(true, true, FLOOR, MAX), "creative wears nothing, so it is not refused");
        assertFalse(ToolWear.refusesUse(true, false, 0, 0), "no durability: never broken");
    }
}
