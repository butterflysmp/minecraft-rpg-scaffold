package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Gear;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Removed;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 4 (update 7; the seat's brief of 2026-12-21, T4 and F2). Ben, of Fortune on tools already
 * held: "Move it, keep its level (Recommended)", whose option read "Fortune moves to the tool's first Common column that
 * has room and keeps its level. If both Common columns are full, it is removed and the XP spent on it is given back."; and
 * of pickaxes already held: "Yes, add it (Recommended)", "At the player's next login every pickaxe they hold gets Smelting
 * Touch, locked, to unlock with XP."
 *
 * <p>ONE step, in this ORDER: Fortune leaves the Unique column (index 0) FIRST, then Smelting Touch is appended there.
 */
class EnchantConversionStepFourTest {

    private static final String FORTUNE = EnchantConversion.FORTUNE;
    private static final String SMELT = EnchantConversion.SMELTING_TOUCH;

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    private static final List<String> COMMON = List.of("efficiency", "mending", "unbreaking", FORTUNE);

    /** An iron pickaxe's pools under the rules NOW: Silk Touch and Smelting Touch in column 0, Fortune in the Common two. */
    private static final Map<Integer, List<String>> PICKAXE = Map.of(
            0, List.of("silk_touch", SMELT), 1, List.of(), 2, COMMON, 3, COMMON);

    /** An iron axe's: Silk Touch alone in column 0 (Smelting Touch is the pickaxes' only). */
    private static final Map<Integer, List<String>> AXE = Map.of(0, List.of("silk_touch"), 1, List.of(), 2, COMMON, 3, COMMON);

    private static Gear gear(Map<Integer, List<String>> pools) {
        return new Gear(false, false, column -> pools.getOrDefault(column, List.of()), () -> {
            throw new AssertionError("step 4 draws nothing");
        });
    }

    private static Result convert(EnchantState state, Map<Integer, List<String>> pools) {
        return EnchantConversion.convert(3, state, gear(pools), () -> {
            throw new AssertionError("step 4 never rolls a whole item");
        });
    }

    private static EnchantState state(EnchantSlot... slots) {
        return new EnchantState(List.of(slots));
    }

    /** A pickaxe rolled before update 7: Fortune II bought and active in column 0 beside Silk Touch. */
    private static EnchantSlot unique(int active) {
        return new EnchantSlot(List.of(c("silk_touch", 0), c(FORTUNE, 2)), active);
    }

    @Test
    void roomInTheLeftFortuneMovesThereKeepingItsLevelAndArrivesActiveWhenTheColumnHadNone() {
        EnchantSlot left = new EnchantSlot(List.of(c("efficiency", 1), c("mending", 0)), EnchantSlot.NONE);
        EnchantSlot right = new EnchantSlot(List.of(c("unbreaking", 0)), EnchantSlot.NONE);
        Result r = convert(state(unique(1), EnchantSlot.empty(), left, right), PICKAXE);
        assertEquals(3, r.fromStep());
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 0), c(SMELT, 0)), EnchantSlot.NONE), r.state().slots().get(0),
                "Fortune out FIRST, then Smelting Touch locked after what is left");
        assertEquals(new EnchantSlot(List.of(c("efficiency", 1), c("mending", 0), c(FORTUNE, 2)), 2), r.state().slots().get(2),
                "Fortune II at the end of the LEFT Common column, active: it was, and the column had none");
        assertEquals(right, r.state().slots().get(3), "the right one untouched");
        assertTrue(r.removed().isEmpty(), "a move is not a removal");
        assertEquals(0, r.refundPoints());
        assertTrue(r.changed());
        assertEquals(2, r.state().activeLevel(FORTUNE));
    }

    /** SEAT PLACEHOLDER 2026-12-21: a column that already has an active enchant keeps it; Fortune arrives unlocked, not active. */
    @Test
    void anActiveFortuneArrivingInAColumnWithAnActiveEnchantArrivesNotActive() {
        EnchantSlot left = new EnchantSlot(List.of(c("efficiency", 3)), 0);
        Result r = convert(state(unique(1), EnchantSlot.empty(), left, EnchantSlot.empty()), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("efficiency", 3), c(FORTUNE, 2)), 0), r.state().slots().get(2));
        assertEquals(0, r.state().activeLevel(FORTUNE), "unlocked at II, not active");
        assertEquals(3, r.state().activeLevel("efficiency"), "the column's active one kept");
    }

    @Test
    void anInactiveFortuneArrivesInactiveEvenInAColumnWithNoActive() {
        Result r = convert(state(unique(EnchantSlot.NONE), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 2)), EnchantSlot.NONE), r.state().slots().get(2));
    }

    @Test
    void roomOnlyInTheRightFortuneGoesRight() {
        EnchantSlot full = new EnchantSlot(List.of(c("efficiency", 0), c("mending", 0), c("unbreaking", 0)), EnchantSlot.NONE);
        EnchantSlot right = new EnchantSlot(List.of(c("efficiency", 2)), EnchantSlot.NONE);
        Result r = convert(state(unique(1), EnchantSlot.empty(), full, right), PICKAXE);
        assertEquals(full, r.state().slots().get(2));
        assertEquals(new EnchantSlot(List.of(c("efficiency", 2), c(FORTUNE, 2)), 1), r.state().slots().get(3));
        assertEquals(0, r.refundPoints());
    }

    @Test
    void noRoomFortuneIsRemovedAndItsXpGivenBack() {
        EnchantSlot full = new EnchantSlot(List.of(c("efficiency", 0), c("mending", 0), c("unbreaking", 0)), EnchantSlot.NONE);
        Result r = convert(state(unique(1), EnchantSlot.empty(), full, full), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 0), c(SMELT, 0)), EnchantSlot.NONE), r.state().slots().get(0));
        assertEquals(full, r.state().slots().get(2));
        assertEquals(full, r.state().slots().get(3));
        assertEquals(List.of(new Removed(0, FORTUNE, 2)), r.removed());
        assertEquals(352 + 910, r.refundPoints(), "Fortune II at list price: rung 1 (352) and rung 2 (910)");
        assertEquals(EnchantCost.xpPoints(1, 0) + EnchantCost.xpPoints(2, 0), r.refundPoints());
        assertEquals(0, r.state().activeLevel(FORTUNE));
    }

    @Test
    void aToolWithNoFortuneIsUntouchedAndAnAxeGainsNoSmeltingTouch() {
        EnchantState axe = state(new EnchantSlot(List.of(c("silk_touch", 1)), 0), EnchantSlot.empty(),
                new EnchantSlot(List.of(c("efficiency", 2)), 0), EnchantSlot.empty());
        Result r = convert(axe, AXE);
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(axe, r.state());
        assertFalse(r.changed());
        assertFalse(r.logged());
    }

    @Test
    void anAxesFortuneMovesTooButNoSmeltingTouchArrives() {
        Result r = convert(state(unique(1), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), AXE);
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 0)), EnchantSlot.NONE), r.state().slots().get(0));
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 2)), 0), r.state().slots().get(2));
    }

    @Test
    void aPickaxeWithNoFortuneGainsSmeltingTouchOnly() {
        EnchantState pick = state(new EnchantSlot(List.of(c("silk_touch", 1)), 0), EnchantSlot.empty(),
                EnchantSlot.empty(), EnchantSlot.empty());
        Result r = convert(pick, PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 1), c(SMELT, 0)), 0), r.state().slots().get(0),
                "Silk Touch kept active; Smelting Touch locked after it");
        assertTrue(r.removed().isEmpty());
        assertTrue(r.changed());
    }

    /** The column's active one shifts with the removal: Silk Touch active AFTER Fortune stays the active one. */
    @Test
    void theActiveIndexFollowsTheCandidateWhenFortuneLeavesFromBeforeIt() {
        EnchantSlot col = new EnchantSlot(List.of(c(FORTUNE, 1), c("silk_touch", 1)), 1);
        Result r = convert(state(col, EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 1), c(SMELT, 0)), 0), r.state().slots().get(0));
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 1)), EnchantSlot.NONE), r.state().slots().get(2), "was not active");
    }

    /**
     * THE ORDER, pinned: a Unique column holding THREE (CAUSED: Silk Touch, Fortune and a third; no shipped pickaxe can
     * offer three) has room for Smelting Touch ONLY because Fortune leaves first. Appended first, it would be refused.
     */
    @Test
    void fortuneLeavesBeforeSmeltingTouchArrives() {
        EnchantSlot col = new EnchantSlot(List.of(c("silk_touch", 0), c(FORTUNE, 1), c("other", 0)), EnchantSlot.NONE);
        Map<Integer, List<String>> pools = Map.of(0, List.of("silk_touch", SMELT, "other"), 1, List.of(), 2, COMMON, 3, COMMON);
        Result r = convert(state(col, EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), pools);
        assertEquals(List.of(c("silk_touch", 0), c("other", 0), c(SMELT, 0)), r.state().slots().get(0).candidates());
    }

    @Test
    void convertedTwiceUnchangedTheSecondTime() {
        Result first = convert(state(unique(1), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), PICKAXE);
        Result second = EnchantConversion.convert(first.toStep(), first.state(), gear(PICKAXE), () -> null);
        assertSame(first.state(), second.state());
        assertFalse(second.changed());
    }

    /** THE CARRY FOLLOWS THE MOVE: vanilla's Fortune level is decided from the new state, by the shipped [1, 2, 3]. */
    @Test
    void theVanillaFortuneCarryMatchesTheNewState() {
        List<Integer> fortune = List.of(1, 2, 3);
        Result active = convert(state(unique(1), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()), PICKAXE);
        Result inactive = convert(state(unique(1), EnchantSlot.empty(),
                new EnchantSlot(List.of(c("efficiency", 1)), 0), EnchantSlot.empty()), PICKAXE);
        assertEquals(2, CarriedVanillaToolEnchants.level(CarriedVanillaToolEnchants.Carried.FORTUNE, List.of(
                new CarriedVanillaToolEnchants.Source(active.state().activeLevel(FORTUNE), true, fortune))));
        assertEquals(0, CarriedVanillaToolEnchants.level(CarriedVanillaToolEnchants.Carried.FORTUNE, List.of(
                new CarriedVanillaToolEnchants.Source(inactive.state().activeLevel(FORTUNE), true, fortune))));
    }

    // --- C3, the seat's review of #657 (2026-12-21): the rows the first pass lacked -------------------------------------

    /** C3a: a LOCKED (level 0) Fortune with no room in either Common column is removed, with a Removed of level 0: refund 0. */
    @Test
    void aLockedFortuneWithNoRoomIsRemovedAndRefundsNothing() {
        EnchantSlot full = new EnchantSlot(List.of(c("efficiency", 0), c("mending", 0), c("unbreaking", 0)), EnchantSlot.NONE);
        EnchantSlot col = new EnchantSlot(List.of(c("silk_touch", 1), c(FORTUNE, 0)), 0);
        Result r = convert(state(col, EnchantSlot.empty(), full, full), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 1), c(SMELT, 0)), 0), r.state().slots().get(0));
        assertEquals(List.of(new Removed(0, FORTUNE, 0)), r.removed(), "removed, at the level it had: 0");
        assertEquals(0, r.refundPoints(), "nothing was bought, so nothing is given back");
        assertEquals(full, r.state().slots().get(2));
        assertEquals(full, r.state().slots().get(3));
    }

    /**
     * C3b (CC'S CALL 2026-12-21, now pinned): a Common column that already holds Fortune is passed over even when it has
     * room. When it is the ONLY column with room, the Unique column's Fortune has nowhere to go: it is REMOVED and its XP
     * given back, and the Common column's own Fortune is left exactly as it was (CAUSED: no shipped roll put Fortune in a
     * Common column before this step; only {@code /rpg enchant} could).
     */
    @Test
    void aCommonColumnAlreadyHoldingFortuneIsPassedOverAndWithNoOtherRoomTheUniqueOneIsRefunded() {
        EnchantSlot leftHasFortune = new EnchantSlot(List.of(c(FORTUNE, 1)), 0);
        EnchantSlot full = new EnchantSlot(List.of(c("efficiency", 0), c("mending", 0), c("unbreaking", 0)), EnchantSlot.NONE);
        Result r = convert(state(unique(1), EnchantSlot.empty(), leftHasFortune, full), PICKAXE);
        assertEquals(leftHasFortune, r.state().slots().get(2), "the Common column's own Fortune I untouched, not doubled");
        assertEquals(full, r.state().slots().get(3));
        assertEquals(List.of(new Removed(0, FORTUNE, 2)), r.removed(), "the Unique column's Fortune II is removed");
        assertEquals(352 + 910, r.refundPoints());
        assertEquals(1, r.state().activeLevel(FORTUNE), "the one left is the Common column's");
        // And with room on the RIGHT, it goes right, passing over the left that holds one.
        Result right = convert(state(unique(1), EnchantSlot.empty(), leftHasFortune, EnchantSlot.empty()), PICKAXE);
        assertEquals(leftHasFortune, right.state().slots().get(2));
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 2)), 0), right.state().slots().get(3));
        assertTrue(right.removed().isEmpty());
    }

    /**
     * C3c: an item stamped 2 goes through steps 3 and 4 IN ORDER and ends stamped 4. CAUSED pools: a Unique column that may
     * offer Fragmentation AND Smelting Touch, so the order shows: step 3 appends Fragmentation after Fortune; step 4 takes
     * Fortune out and appends Smelting Touch last. In the other order Smelting Touch would stand before Fragmentation.
     */
    @Test
    void anItemStampedTwoGoesThroughStepThreeThenStepFourAndEndsAtFour() {
        Map<Integer, List<String>> pools = Map.of(0, List.of("silk_touch", EnchantConversion.FRAGMENTATION, SMELT),
                1, List.of(), 2, COMMON, 3, COMMON);
        Result r = EnchantConversion.convert(2, state(unique(1), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()),
                gear(pools), () -> {
                    throw new AssertionError("neither step rolls a whole item");
                });
        assertEquals(2, r.fromStep());
        assertEquals(6, r.toStep(), "stamped 4");   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(List.of(c("silk_touch", 0), c(EnchantConversion.FRAGMENTATION, 0), c(SMELT, 0)),
                r.state().slots().get(0).candidates(), "step 3's Fragmentation, then step 4's Smelting Touch");
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 2)), 0), r.state().slots().get(2));
        // A real pickaxe stamped 2 (no Fragmentation in its pool): step 3 leaves it, step 4 converts it, stamped 4.
        Result pick = EnchantConversion.convert(2, state(unique(1), EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()),
                gear(PICKAXE), () -> null);
        assertEquals(6, pick.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 0), c(SMELT, 0)), EnchantSlot.NONE), pick.state().slots().get(0));
    }

    /**
     * C3d: a state with FEWER than four slots. With only the Unique column, the missing columns up to the left Common one are
     * made empty and Fortune lands there; a state with no slots at all is returned as it is.
     */
    @Test
    void aStateWithFewerThanFourSlots() {
        Result one = convert(state(unique(1)), PICKAXE);
        assertEquals(3, one.state().slots().size(), "columns 1 and 2 made, empty but for the move");
        assertEquals(new EnchantSlot(List.of(c("silk_touch", 0), c(SMELT, 0)), EnchantSlot.NONE), one.state().slots().get(0));
        assertEquals(EnchantSlot.empty(), one.state().slots().get(1));
        assertEquals(new EnchantSlot(List.of(c(FORTUNE, 2)), 0), one.state().slots().get(2));
        assertTrue(one.removed().isEmpty());
        EnchantState none = state();
        Result empty = convert(none, PICKAXE);
        assertSame(none, empty.state(), "nothing to convert");
        assertFalse(empty.changed());
        assertEquals(6, empty.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
    }

    /**
     * C3e: an ACTIVE Fortune; the left Common column holds an ACTIVE enchant and has room; the right Common column is empty.
     * It lands in the LEFT column (left first, as worded), INACTIVE (the column's active one is kept: SEAT PLACEHOLDER
     * 2026-12-21, pinned as worded), at its level, and nothing is refunded. The empty right column stays empty.
     */
    @Test
    void anActiveFortuneGoesLeftInactiveEvenWhenTheRightIsEmpty() {
        EnchantSlot left = new EnchantSlot(List.of(c("efficiency", 2), c("mending", 0)), 0);
        Result r = convert(state(unique(1), EnchantSlot.empty(), left, EnchantSlot.empty()), PICKAXE);
        assertEquals(new EnchantSlot(List.of(c("efficiency", 2), c("mending", 0), c(FORTUNE, 2)), 0), r.state().slots().get(2),
                "left, after what it holds, at level II, not active");
        assertEquals(EnchantSlot.empty(), r.state().slots().get(3), "the empty right column is not used");
        assertTrue(r.removed().isEmpty());
        assertEquals(0, r.refundPoints());
        assertEquals(0, r.state().activeLevel(FORTUNE));
        assertEquals(2, r.state().activeLevel("efficiency"));
    }

    /** A weapon (no Fortune, no Smelting Touch in its pools) passes step 4 untouched. */
    @Test
    void aWeaponIsUntouched() {
        EnchantState staff = state(new EnchantSlot(List.of(c("sharp_crystals", 2), c("fragmentation", 0)), 0),
                EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty());
        Map<Integer, List<String>> pools = Map.of(0, List.of("fragmentation", "sharp_crystals"));
        Result r = convert(staff, pools);
        assertEquals(staff, r.state());
        assertFalse(r.changed());
    }

    @Test
    void theCurrentStepIsFour() {
        assertEquals(6, EnchantConversion.CURRENT_STEP);   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals("fortune", EnchantConversion.FORTUNE);
        assertEquals("smelting_touch", EnchantConversion.SMELTING_TOUCH);
        assertEquals(SmeltingTouch.ID, EnchantConversion.SMELTING_TOUCH);
    }
}
