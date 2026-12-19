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

    /** Rolls handed out in order, counted, so a test can say how many were drawn. */
    private static final class Rolls implements java.util.function.DoubleSupplier {
        private final double[] values;
        int drawn;

        Rolls(double... values) {
            this.values = values;
        }

        @Override
        public double getAsDouble() {
            return values[drawn++];
        }
    }

    // T1 (amendment 1, 2026-12-18): OUR UNBREAKING ON A TOOL. Unbreaking III consumes on a roll below 0.25
    // (Unbreaking.consumeChance(3) = 1/4): 0.0 consumes, 0.9 spares.

    @Test
    void levelZeroPassesVanillasAmountThroughUntouched() {
        Rolls rolls = new Rolls();
        assertEquals(2, ToolWear.wearToLand(true, 100, 2, MAX, 0, rolls), "today's amount, byte for byte");
        assertEquals(0, rolls.drawn, "level 0 draws nothing");
    }

    @Test
    void aRollThatSparesSparesExactlyThatPointAndEveryPointRollsOnce() {
        Rolls rolls = new Rolls(0.0, 0.9, 0.0);
        assertEquals(2, ToolWear.wearToLand(true, 100, 3, MAX, 3, rolls), "three points, the middle one spared");
        assertEquals(3, rolls.drawn, "one roll per point");
        Rolls none = new Rolls(0.9, 0.9);
        assertEquals(0, ToolWear.wearToLand(true, 100, 2, MAX, 3, none), "every point spared: nothing lands");
        // Mutation: Unbreaking ignored for a tool -> 3 and 2 -> reddens.
    }

    @Test
    void unbreakingRollsBeforeTheFloorIsApplied() {
        // 248 is one use short. Three points, the first spared and the next two consumed: 2 reach the floor, which cuts them
        // to 1. Floored FIRST instead, only one point would be left to roll, it would draw the 0.9 and be spared: 0.
        Rolls rolls = new Rolls(0.9, 0.0, 0.0);
        assertEquals(1, ToolWear.wearToLand(true, 248, 3, MAX, 3, rolls));
        // Mutation: the floor applied before Unbreaking -> 0 -> reddens.
    }

    @Test
    void unbreakingNeverTouchesAVanillaToolOrANonWear() {
        Rolls rolls = new Rolls();
        assertEquals(5, ToolWear.wearToLand(false, 247, 5, MAX, 3, rolls), "not ours: vanilla's amount, unrolled");
        assertEquals(-3, ToolWear.wearToLand(true, 10, -3, MAX, 3, rolls));
        assertEquals(4, ToolWear.wearToLand(true, 0, 4, 0, 3, rolls), "no durability");
        assertEquals(0, rolls.drawn);
    }

    // N1 (amendment 2, 2026-12-18): THE WHOLE DECISION FOR ONE WEAR EVENT, EXECUTED. The notice follows the wear that
    // crosses, whatever happened to the amount.

    private static ToolWear.Decision leave(boolean notify) {
        return new ToolWear.Decision(ToolWear.Action.LEAVE, 0, notify);
    }

    @Test
    void theOrdinaryCrossingIsLeftAloneAndNotified() {
        // 248 of 250 mining one block: vanilla's 1 lands whole, onto the floor. The review's case.
        assertEquals(leave(true), ToolWear.decide(true, 248, 1, MAX, 0, new Rolls()));
        // Mutation: the notice asked only when the amount was cut -> leave(false) -> reddens.
    }

    @Test
    void aWearShortOfTheFloorIsLeftAloneAndSilent() {
        assertEquals(leave(false), ToolWear.decide(true, 247, 1, MAX, 0, new Rolls()));
    }

    @Test
    void aWearThatOvershootsIsSetToLandOnTheFloorAndNotified() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.SET, 2, true), ToolWear.decide(true, 247, 5, MAX, 0, new Rolls()));
    }

    @Test
    void aWearAtTheFloorIsCancelledAndSilent() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false), ToolWear.decide(true, FLOOR, 1, MAX, 0, new Rolls()));
    }

    @Test
    void unbreakingSparingEveryPointCancelsSilently() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false),
                ToolWear.decide(true, 100, 2, MAX, 3, new Rolls(0.9, 0.9)));
    }

    @Test
    void unbreakingSparingSomeWithTheRestReachingTheFloorNotifies() {
        // 247, three points: the first spared, the next two consumed, landing exactly on 249: vanilla's 3 is set to 2.
        assertEquals(new ToolWear.Decision(ToolWear.Action.SET, 2, true),
                ToolWear.decide(true, 247, 3, MAX, 3, new Rolls(0.9, 0.0, 0.0)));
    }

    @Test
    void aVanillaToolAndAMaterialWithNoDurabilityAreLeftAloneAndNeverNotified() {
        assertEquals(leave(false), ToolWear.decide(false, 248, 1, MAX, 3, new Rolls()), "not ours, even crossing");
        assertEquals(leave(false), ToolWear.decide(false, FLOOR, 1, MAX, 0, new Rolls()), "not ours, at the floor");
        assertEquals(leave(false), ToolWear.decide(true, 0, 4, 0, 3, new Rolls()), "no durability");
        assertEquals(leave(false), ToolWear.decide(true, 10, 0, MAX, 0, new Rolls()), "not a wear");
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
