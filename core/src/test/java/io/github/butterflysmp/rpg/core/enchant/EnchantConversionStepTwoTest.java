package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Gear;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Removed;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 2 (update 6, Ben, 2026-12-20: "Make every weapon and armor item that uses durability
 * unbreakable. This does not include tools and the elytra"; "Remove unbreaking from the pool of common enchants for non
 * tools"; "Give the XP back (Recommended)"; on held Revenant Repeaters and Soul Knives gaining Soul Siphon, "Yes, add it
 * (Recommended)").
 *
 * <p>On UNBREAKABLE gear (a weapon, a shield, an armour piece worn by hits): every Unbreaking candidate is removed and
 * refunded at list price, each replaced by ONE fresh draw from its column's pool, locked, never one the column already offers
 * (SEAT PLACEHOLDER 2026-12-20), or left out when nothing is left; and an empty Elemental column whose pool offers Soul
 * Siphon gains it, locked. A tool and the elytra are only stamped.
 */
class EnchantConversionStepTwoTest {

    private static EnchantSlot slot(EnchantCandidate... c) {
        return new EnchantSlot(List.of(c), EnchantSlot.NONE);
    }

    private static EnchantSlot active(int index, EnchantCandidate... c) {
        return new EnchantSlot(List.of(c), index);
    }

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    /** A sword's columns' pools: column 0 its own, column 1 none (no element), columns 2 and 3 the common pool. */
    private static final Map<Integer, List<String>> SWORD_POOLS = Map.of(
            0, List.of("sweeping_edge"), 1, List.of(),
            2, List.of("sharpness", "looting", "critical"), 3, List.of("sharpness", "looting", "critical"));

    /** A Soul Knife's: column 1 offers Soul Siphon (its element is undead). */
    private static final Map<Integer, List<String>> KNIFE_POOLS = Map.of(
            0, List.of(), 1, List.of(EnchantConversion.SOUL_SIPHON),
            2, List.of("sharpness", "looting"), 3, List.of("sharpness", "looting"));

    private static Gear unbreakable(Map<Integer, List<String>> pools, double... draws) {
        AtomicInteger next = new AtomicInteger();
        return new Gear(false, true, column -> pools.getOrDefault(column, List.of()),
                () -> draws[Math.min(next.getAndIncrement(), draws.length - 1)]);
    }

    /** A sword rolled before update 6: Sharpness II active and Unbreaking III in column 2, Unbreaking locked in 3. */
    private static final EnchantState OLD_SWORD = new EnchantState(List.of(
            slot(c("sweeping_edge", 0)), EnchantSlot.empty(),
            active(0, c("sharpness", 2), c("unbreaking", 3)), slot(c("unbreaking", 0), c("looting", 1))));

    @Test
    void unbreakingIsRemovedRefundedAndReplacedByOneFreshDrawNeverOneTheColumnOffers() {
        // Column 2 offers sharpness: its pool less sharpness is [looting, critical]; draw 0.0 -> looting.
        // Column 3 offers looting: its pool less looting is [sharpness, critical]; draw 0.99 -> critical.
        Result r = EnchantConversion.convert(1, OLD_SWORD, unbreakable(SWORD_POOLS, 0.0, 0.99), () -> {
            throw new AssertionError("step 2 never rolls a whole item");
        });
        assertEquals(1, r.fromStep());
        // RESTATED 2026-12-21 (Fragmentation, update 7): 2 -> 3. Step 3 joined the ladder; a sword's Unique pool has no
        // Fragmentation, so step 3 only stamps it and every column below is step 2's alone.
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(List.of(new Removed(2, "unbreaking", 3), new Removed(3, "unbreaking", 0)), r.removed());
        assertEquals(4182, r.refundPoints(), "Unbreaking III: 352 + 910 + 2920; the locked one adds nothing");
        assertEquals(active(0, c("sharpness", 2), c("looting", 0)), r.state().slots().get(2),
                "Sharpness II kept with its level and still active; the replacement is locked, in Unbreaking's place");
        assertEquals(slot(c("critical", 0), c("looting", 1)), r.state().slots().get(3), "Looting I kept with its level");
        assertEquals(OLD_SWORD.slots().get(0), r.state().slots().get(0), "column 0 untouched");
        assertEquals(OLD_SWORD.slots().get(1), r.state().slots().get(1), "column 1 untouched: a sword's pool has no Siphon");
        assertTrue(r.changed());
        assertTrue(r.logged());
        // Mutations: replace with a candidate the column already offers -> the column-2 assertion reddens (a duplicate
        // throws in EnchantSlot); drop the refund (level 0 recorded) -> 4182 reddens.
    }

    @Test
    void anActiveUnbreakingLeavesNothingActiveInItsColumn() {
        EnchantState s = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                active(1, c("sharpness", 0), c("unbreaking", 2)), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(1, s, unbreakable(SWORD_POOLS, 0.0), () -> null);
        assertEquals(slot(c("sharpness", 0), c("looting", 0)), r.state().slots().get(2), "nothing active: it was Unbreaking");
        assertEquals(1262, r.refundPoints(), "352 + 910");
    }

    @Test
    void whenThePoolHasNothingLeftThePlaceStaysEmpty_andTheActiveIndexFollows() {
        Map<Integer, List<String>> tight = Map.of(2, List.of("sharpness", "looting"));
        EnchantState s = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                active(2, c("unbreaking", 1), c("sharpness", 0), c("looting", 3)), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(1, s, unbreakable(tight, 0.0), () -> null);
        assertEquals(active(1, c("sharpness", 0), c("looting", 3)), r.state().slots().get(2),
                "Unbreaking gone, nothing in its place, Looting III still the active one");
        assertEquals(352, r.refundPoints());
        // Mutation: forget to move the active index down -> Looting's index points past the end -> reddens.
    }

    @Test
    void unbreakingIsNeverDrawnBackEvenIfAPoolOffersIt() {
        Map<Integer, List<String>> stale = Map.of(2, List.of(Unbreaking.ID));
        EnchantState s = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                slot(c("unbreaking", 0)), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(1, s, unbreakable(stale, 0.0), () -> null);
        assertEquals(EnchantSlot.empty(), r.state().slots().get(2));
    }

    @Test
    void aSoulKnifeWithAnEmptyElementalColumnGainsSoulSiphonLocked_oneThatOffersItIsUnchanged() {
        EnchantState knife = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                active(0, c("sharpness", 1)), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(1, knife, unbreakable(KNIFE_POOLS, 0.0), () -> null);
        assertEquals(slot(c(EnchantConversion.SOUL_SIPHON, 0)), r.state().slots().get(1), "Soul Siphon, locked");
        assertEquals(List.of(), r.removed());
        assertEquals(0, r.refundPoints());
        assertTrue(r.changed(), "a change he can see");
        assertEquals(knife.slots().get(2), r.state().slots().get(2), "everything else kept");

        EnchantState already = new EnchantState(List.of(EnchantSlot.empty(), active(0, c(EnchantConversion.SOUL_SIPHON, 2)),
                active(0, c("sharpness", 1)), EnchantSlot.empty()));
        Result same = EnchantConversion.convert(1, already, unbreakable(KNIFE_POOLS, 0.0), () -> null);
        assertEquals(already, same.state(), "Soul Siphon II active: unchanged");
        assertFalse(same.changed());
        assertFalse(same.logged());
        // Mutation: add Siphon to any Elemental column (drop the empty check) -> the second half throws or reddens.
    }

    @Test
    void aSwordsEmptyElementalColumnStaysEmpty() {
        EnchantState s = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                slot(c("sharpness", 0)), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(1, s, unbreakable(SWORD_POOLS, 0.0), () -> null);
        assertSame(s.slots().get(1), r.state().slots().get(1));
        assertFalse(r.changed(), "nothing to change: stamped and nothing said");
        assertFalse(r.logged());
    }

    @Test
    void aToolOrTheElytraIsOnlyStamped() {
        EnchantState pick = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                active(0, c("unbreaking", 3)), slot(c("fortune", 0))));
        AtomicInteger draws = new AtomicInteger();
        Result r = EnchantConversion.convert(1, pick, new Gear(false, false, column -> List.of("efficiency"),
                () -> { draws.incrementAndGet(); return 0.0; }), () -> null);
        assertSame(pick, r.state(), "Unbreaking III stays on a tool");
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep(), "stamped");   // RESTATED 2026-12-21 (Fragmentation, update 7): 2 -> 3, CURRENT_STEP being 3   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(0, r.refundPoints());
        assertEquals(0, draws.get(), "never drew");
        // Mutation: step 2 ignores Gear.unbreakable -> reddens here.
    }

    @Test
    void convertingTwiceEqualsConvertingOnce_theSecondPaysNothing() {
        Result first = EnchantConversion.convert(1, OLD_SWORD, unbreakable(SWORD_POOLS, 0.0, 0.99), () -> null);
        Result second = EnchantConversion.convert(first.toStep(), first.state(), unbreakable(SWORD_POOLS, 0.5), () -> null);
        assertSame(first.state(), second.state());
        assertEquals(0, second.refundPoints());
        assertEquals(List.of(), second.removed());
        assertFalse(EnchantConversion.due(first.toStep(), true, true, true));
        // And step 2 on its own output changes nothing either: idempotent, not only stamp-guarded.
        Result again = EnchantConversion.convert(1, first.state(), unbreakable(SWORD_POOLS, 0.5), () -> null);
        assertEquals(first.state(), again.state());
        assertFalse(again.changed());
    }

    /** An armour piece from step 0: step 1 rerolls columns 0 and 1, then step 2 takes Unbreaking from 2 and 3. */
    @Test
    void anArmourPieceFromStepZeroTakesBothSteps_andOneRefund() {
        EnchantState chest = new EnchantState(List.of(active(0, c("chronos", 3)), EnchantSlot.empty(),
                active(0, c("unbreaking", 1)), slot(c("protection", 0))));
        EnchantState fresh = new EnchantState(List.of(slot(c("growth", 0)), slot(c("recovery", 0)),
                EnchantSlot.empty(), EnchantSlot.empty()));
        Map<Integer, List<String>> armour = Map.of(2, List.of("protection", "growth"), 3, List.of("protection", "growth"));
        AtomicInteger next = new AtomicInteger();
        Gear gear = new Gear(true, true, column -> armour.getOrDefault(column, List.of()),
                () -> { next.incrementAndGet(); return 0.0; });
        Result r = EnchantConversion.convert(0, chest, gear, () -> fresh);
        assertEquals(0, r.fromStep());
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-21 (Fragmentation, update 7): 2 -> 3; step 3 leaves armour alone   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(List.of(new Removed(0, "chronos", 3), new Removed(2, "unbreaking", 1)), r.removed());
        assertEquals(4182 + 352, r.refundPoints(), "one refund for both steps");
        assertEquals(slot(c("protection", 0)), r.state().slots().get(2), "Protection, the pool's first not already there");
        assertEquals(slot(c("protection", 0)), r.state().slots().get(3), "untouched");
        assertEquals(1, next.get(), "one draw: one Unbreaking replaced");
    }

    @Test
    void theLogLineOfAStepTwoConversion() {
        Result r = EnchantConversion.convert(1, OLD_SWORD, unbreakable(SWORD_POOLS, 0.0, 0.99), () -> null);
        // RESTATED 2026-12-21 (Smelting Touch, update 7): ->3 -> ->4 below, CURRENT_STEP being 4.
        // RESTATED 2026-12-21 (Fragmentation, update 7): step=1->2 -> step=1->3, CURRENT_STEP being 3.
        // RESTATED 2026-12-22 (Fireball, update 7): ->4 -> ->5, CURRENT_STEP being 5.
        // RESTATED 2026-12-22 (Rapid Growth, update 7): ->5 -> ->6, CURRENT_STEP being 6.
        assertEquals("ENCHANT-CONVERT player=Ben item=iron_sword step=1->6 removed=[unbreaking=3@col2, unbreaking=0@col3]"
                + " refunded=4182", EnchantConversion.logLine("Ben", "iron_sword", r));
    }
}
