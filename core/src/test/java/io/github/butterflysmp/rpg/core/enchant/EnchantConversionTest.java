package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Removed;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 1 (Ben, 2026-12-20: "Armor's First and Second column become common enchants as well. Affected
 * columns should reroll"; "Give the XP back (Recommended)"). The seat's mechanism ruling: a numbered step, stamped on the
 * item; converting twice equals converting once; a new item is never converted; non-armour passes step 1 unchanged.
 */
class EnchantConversionTest {

    private static EnchantSlot slot(EnchantCandidate... c) {
        return new EnchantSlot(List.of(c), EnchantSlot.NONE);
    }

    private static EnchantSlot active(int index, EnchantCandidate... c) {
        return new EnchantSlot(List.of(c), index);
    }

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    /** A chestplate as shipped before this piece: Chronos III active in column 0, column 1 empty, Protection II in 2. */
    private static final EnchantState CHRONOS_CHEST = new EnchantState(List.of(
            active(0, c("chronos", 3)), EnchantSlot.empty(),
            active(0, c("protection", 2), c("growth", 0)), slot(c("unbreaking", 0))));

    /** The fresh roll a test hands in: every column locked candidates, nothing active. */
    private static final EnchantState FRESH = new EnchantState(List.of(
            slot(c("growth", 0), c("recovery", 0)), slot(c("mana_bank", 0)),
            slot(c("soul_bank", 0)), slot(c("protection", 0))));

    private static Supplier<EnchantState> counting(AtomicInteger calls) {
        return () -> {
            calls.incrementAndGet();
            return FRESH;
        };
    }

    @Test
    void stepOneRerollsAnArmourPiecesFirstTwoColumnsAndLeavesTheOtherTwo() {
        Result r = EnchantConversion.convert(0, CHRONOS_CHEST, true, () -> FRESH);
        assertEquals(0, r.fromStep());
        // RESTATED 2026-12-20 (unbreakable gear, update 6): 1 -> 2. Step 2 joined the ladder; an armour piece passed through
        // this boolean form is one step 2 leaves alone, so the columns below are step 1's alone.
        // RESTATED 2026-12-21 (Fragmentation, update 7): 2 -> 3. Step 3 leaves it alone too (this form has no pools).
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(FRESH.slots().get(0), r.state().slots().get(0), "column 0 is the fresh roll's");
        assertEquals(FRESH.slots().get(1), r.state().slots().get(1), "column 1 is the fresh roll's");
        assertEquals(CHRONOS_CHEST.slots().get(2), r.state().slots().get(2), "column 2 untouched, Protection II active");
        assertEquals(CHRONOS_CHEST.slots().get(3), r.state().slots().get(3), "column 3 untouched");
        assertEquals(List.of(new Removed(0, "chronos", 3)), r.removed());
        assertEquals(4182, r.refundPoints(), "Chronos III: 352 + 910 + 2920, full list price");
        // Mutation: take STEP_ONE_COLUMNS to 3 -> column 2 is the fresh roll's -> reddens.
    }

    @Test
    void theRefundArithmeticForNoneOneTwoAndThreeLevels() {
        assertEquals(0, EnchantConversion.refundFor(List.of()), "nothing removed");
        assertEquals(0, EnchantConversion.refundFor(List.of(new Removed(0, "x", 0))), "a locked candidate");
        assertEquals(352, EnchantConversion.refundFor(List.of(new Removed(0, "x", 1))));
        assertEquals(1262, EnchantConversion.refundFor(List.of(new Removed(0, "x", 2))), "352 + 910");
        assertEquals(4182, EnchantConversion.refundFor(List.of(new Removed(0, "x", 3))), "352 + 910 + 2920");
        assertEquals(4182 + 1262 + 352, EnchantConversion.refundFor(List.of(new Removed(0, "a", 3), new Removed(0, "b", 2),
                new Removed(1, "c", 1), new Removed(1, "d", 0))), "every candidate's levels, summed");
        // The rungs are the list prices themselves, never the 35% the grindstone gives.
        assertEquals(EnchantCost.xpPoints(1, 0) + EnchantCost.xpPoints(2, 0) + EnchantCost.xpPoints(3, 0),
                EnchantConversion.refundFor(List.of(new Removed(0, "x", 3))));
    }

    @Test
    void everyUnlockedCandidateInTheTwoColumnsIsRefundedNotOnlyTheActiveOne() {
        EnchantState s = new EnchantState(List.of(
                active(1, c("visor", 1), c("chronos", 2)), slot(c("odd", 1)),
                slot(c("protection", 3)), slot()));
        Result r = EnchantConversion.convert(0, s, true, () -> FRESH);
        assertEquals(List.of(new Removed(0, "visor", 1), new Removed(0, "chronos", 2), new Removed(1, "odd", 1)), r.removed());
        assertEquals(352 + 1262 + 352, r.refundPoints(), "column 2's Protection III is not removed and refunds nothing");
    }

    @Test
    void convertingTwiceEqualsConvertingOnce_andTheSecondPaysNothing() {
        AtomicInteger calls = new AtomicInteger();
        Result first = EnchantConversion.convert(0, CHRONOS_CHEST, true, counting(calls));
        Result second = EnchantConversion.convert(first.toStep(), first.state(), true, counting(calls));
        assertSame(first.state(), second.state(), "the stamped item is handed back as it is");
        assertEquals(List.of(), second.removed());
        assertEquals(0, second.refundPoints(), "the stamp is what makes the refund once");
        assertEquals(1, calls.get(), "the second never rolls");
        assertFalse(EnchantConversion.due(first.toStep(), true, true, true), "and is not due");
        // Mutation: due() ignores the stamp -> the last assertion reddens.
    }

    @Test
    void aNewItemIsNeverConverted() {
        AtomicInteger calls = new AtomicInteger();
        Result r = EnchantConversion.convert(EnchantConversion.CURRENT_STEP, CHRONOS_CHEST, true, counting(calls));
        assertSame(CHRONOS_CHEST, r.state());
        assertEquals(0, r.refundPoints());
        assertEquals(0, calls.get());
        assertFalse(EnchantConversion.due(EnchantConversion.CURRENT_STEP, true, true, true));
        // A later build's stamp is above ours: left alone too.
        assertFalse(EnchantConversion.due(EnchantConversion.CURRENT_STEP + 1, true, true, true));
        assertSame(CHRONOS_CHEST, EnchantConversion.convert(EnchantConversion.CURRENT_STEP + 1, CHRONOS_CHEST, true,
                counting(calls)).state());
    }

    @Test
    void aWeaponToolShieldOrAccessoryPassesStepOneUnchangedButIsBroughtToTheCurrentStep() {
        AtomicInteger calls = new AtomicInteger();
        Result r = EnchantConversion.convert(0, CHRONOS_CHEST, false, counting(calls));
        assertSame(CHRONOS_CHEST, r.state(), "unchanged");
        assertEquals(List.of(), r.removed());
        assertEquals(0, r.refundPoints());
        assertEquals(EnchantConversion.CURRENT_STEP, r.toStep(), "stamped");
        assertEquals(0, calls.get(), "never rolled");
        assertTrue(EnchantConversion.due(0, true, true, true), "it was due: the stamp is written for it too");
    }

    @Test
    void theNoPlayerCaseIsNeverDue_norAnUnrolledItem_norABlobOfAnotherVersion() {
        assertTrue(EnchantConversion.due(0, true, true, true), "the control: an unstamped rolled readable held item");
        assertFalse(EnchantConversion.due(0, true, true, false), "no player to refund: left unconverted and unstamped");
        assertFalse(EnchantConversion.due(0, false, true, true), "never rolled: no columns to convert");
        assertFalse(EnchantConversion.due(0, true, false, true), "a blob this build cannot read is carried raw");
        // Mutation: drop holderKnown from due() -> the second assertion reddens.
    }

    @Test
    void aStateWithFewerThanTwoColumnsGainsThem() {
        Result r = EnchantConversion.convert(0, EnchantState.empty(), true, () -> FRESH);
        assertEquals(List.of(FRESH.slots().get(0), FRESH.slots().get(1)), r.state().slots());
        assertEquals(0, r.refundPoints());
    }

    @Test
    void theChatAndLogLines() {
        Result r = EnchantConversion.convert(0, CHRONOS_CHEST, true, () -> FRESH);
        assertEquals("Enchants changed on your Iron Chestplate. Refunded 4182 XP.",
                EnchantConversion.chatLine("Iron Chestplate", r.refundPoints()));
        // RESTATED 2026-12-20 (unbreakable gear, update 6): step=0->1 -> step=0->2 in both lines, CURRENT_STEP being 2.
        // RESTATED 2026-12-21 (Smelting Touch, update 7): ->3 -> ->4 below, CURRENT_STEP being 4.
        // RESTATED 2026-12-21 (Fragmentation, update 7): step=0->2 -> step=0->3 in both lines, CURRENT_STEP being 3.
        // RESTATED 2026-12-22 (Fireball, update 7): ->4 -> ->5, CURRENT_STEP being 5.
        // RESTATED 2026-12-22 (Rapid Growth, update 7): ->5 -> ->6, CURRENT_STEP being 6.
        assertEquals("ENCHANT-CONVERT player=Ben item=iron_chestplate step=0->6 removed=[chronos=3@col0] refunded=4182",
                EnchantConversion.logLine("Ben", "iron_chestplate", r));
        Result none = EnchantConversion.convert(0, CHRONOS_CHEST, false, () -> FRESH);
        // RESTATED 2026-12-22 (Fireball, update 7): ->4 -> ->5, CURRENT_STEP being 5.
        // RESTATED 2026-12-22 (Rapid Growth, update 7): ->5 -> ->6, CURRENT_STEP being 6.
        assertEquals("ENCHANT-CONVERT player=Ben item=iron_sword step=0->6 removed=[] refunded=0",
                EnchantConversion.logLine("Ben", "iron_sword", none));
    }

    /**
     * AMENDMENT 1, A3 AND A4 (the seat, 2026-12-20): a conversion that changed only the stamp is NOT a change the player
     * can see: it voids no click and logs nothing. One that changed the columns, or refunded, is and does.
     */
    @Test
    void aStampOnlyConversionIsUnchangedAndUnlogged_aRerollIsChangedAndLogged() {
        Result stampOnly = EnchantConversion.convert(0, CHRONOS_CHEST, false, () -> FRESH);
        assertFalse(stampOnly.changed(), "a weapon, tool, shield or accessory: stamp only");
        assertFalse(stampOnly.logged(), "and nothing is logged");

        Result reroll = EnchantConversion.convert(0, CHRONOS_CHEST, true, () -> FRESH);
        assertTrue(reroll.changed());
        assertTrue(reroll.logged());

        // A helmet whose first two columns were empty: nothing removed, nothing refunded, but new columns he can see.
        EnchantState helmet = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                slot(c("protection", 0)), slot(c("growth", 0))));
        Result filled = EnchantConversion.convert(0, helmet, true, () -> FRESH);
        assertEquals(List.of(), filled.removed());
        assertEquals(0, filled.refundPoints());
        assertTrue(filled.changed(), "the columns changed, so the click is void");
        assertTrue(filled.logged(), "and it is logged");

        // An armour piece whose fresh roll equals what it holds: nothing he can see changed.
        Result same = EnchantConversion.convert(0, FRESH, true, () -> FRESH);
        assertFalse(same.changed());
        assertFalse(same.logged());

        assertFalse(EnchantConversion.convert(1, CHRONOS_CHEST, true, () -> FRESH).changed(), "already current");
        // Mutations: changed always true -> the first assertion reddens; logged() ignores changed -> "filled" reddens.
    }

    @Test
    void theCodecSaysWhichBlobsItReads() {
        assertTrue(EnchantCodec.readable("v1;chronos=3:0"));
        assertTrue(EnchantCodec.readable(EnchantCodec.encode(EnchantState.empty())));
        assertFalse(EnchantCodec.readable(null));
        assertFalse(EnchantCodec.readable(""));
        assertFalse(EnchantCodec.readable("v2;chronos=3:0"));
    }
}
