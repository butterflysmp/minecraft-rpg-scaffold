package io.github.butterflysmp.rpg.core.anvil;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ANVIL'S REPAIR, EXECUTED (Ben, 2026-12-19: "Yes, add repair"). The whole grid for the six rarity maxima, every
 * refusal by its NAMED arm, and the confirm's reconcile.
 */
class AnvilRepairTest {

    /**
     * The six rarity maxima of {@code content/durability.yml} at f4cf2929 (Ben, 2026-12-19, Common 596 to Exotic 5680).
     * {@code RepairContentTest} in paper asserts these equal the shipped table, so a change there reddens here's twin.
     */
    static final int[] RARITY_MAXIMA = {596, 988, 1365, 2051, 3862, 5680};

    private static final List<String> IRON = List.of("iron_ingot");

    private static RepairSide worn(int maximum, int damage) {
        return new RepairSide.Durable(maximum, damage, IRON);
    }

    private static RepairStack iron(int count) {
        return count == 0 ? RepairStack.EMPTY : new RepairStack.Held("iron_ingot", count);
    }

    // ------------------------------------------------------------------ the two figures

    /** A quarter rounded UP, on each rarity maximum and on the small ones where rounding shows. */
    @Test
    void oneMaterialRestoresAQuarterRoundedUp() {
        assertEquals(149, AnvilRepair.perMaterial(596));     // 596 / 4 = 149 exactly
        assertEquals(247, AnvilRepair.perMaterial(988));     // 988 / 4 = 247 exactly
        assertEquals(342, AnvilRepair.perMaterial(1365));    // 341.25 -> 342 (down would be 341)
        assertEquals(513, AnvilRepair.perMaterial(2051));    // 512.75 -> 513 (down would be 512)
        assertEquals(966, AnvilRepair.perMaterial(3862));    // 965.5  -> 966 (down would be 965)
        assertEquals(1420, AnvilRepair.perMaterial(5680));   // 5680 / 4 = 1420 exactly
        assertEquals(1, AnvilRepair.perMaterial(1));
        assertEquals(1, AnvilRepair.perMaterial(4));
        assertEquals(2, AnvilRepair.perMaterial(5));
        assertEquals(536870912, AnvilRepair.perMaterial(Integer.MAX_VALUE), "no overflow at the top of the range");
        assertThrows(IllegalArgumentException.class, () -> AnvilRepair.perMaterial(0));
    }

    /**
     * THE WHOLE GRID: each rarity maximum, every damage 0 to max - 1, every count 0 to 5. The count used is checked
     * against a brute-force walk (add one material at a time until the damage is gone or the stack is), not against the
     * division the code uses.
     */
    @Test
    void theWholeGrid_sixMaxima_everyDamage_countsZeroToFive() {
        long cells = 0;
        long ready = 0;
        for (int max : RARITY_MAXIMA) {
            int per = AnvilRepair.perMaterial(max);
            for (int damage = 0; damage < max; damage++) {
                int fewest = AnvilRepair.fewestToFill(damage, max);
                assertTrue(fewest <= 4, "four always suffice: " + damage + "/" + max);
                for (int count = 0; count <= 5; count++) {
                    String at = "damage " + damage + "/" + max + ", count " + count;
                    RepairVerdict v = AnvilRepair.evaluate(worn(max, damage), iron(count));
                    cells++;
                    if (count == 0) {
                        assertInstanceOf(RepairVerdict.SlotEmpty.class, v, at);
                        continue;
                    }
                    if (damage == 0) {
                        assertInstanceOf(RepairVerdict.NothingToRepair.class, v, at);
                        continue;
                    }
                    RepairVerdict.Ready r = assertInstanceOf(RepairVerdict.Ready.class, v, at);
                    ready++;
                    // The brute force: one at a time, from the damage now.
                    int walkUsed = 0;
                    int walkDamage = damage;
                    while (walkDamage > 0 && walkUsed < count) {
                        walkDamage = Math.max(0, walkDamage - per);
                        walkUsed++;
                    }
                    assertEquals(walkUsed, r.used(), "the fewest, never more than the slot holds: " + at);
                    assertEquals(walkDamage, r.damageAfter(), at);
                    assertTrue(r.damageAfter() >= 0, "never negative: " + at);
                    assertTrue(r.damageAfter() < damage, "always lower than it was: " + at);
                    assertEquals(count >= fewest, r.damageAfter() == 0, "0 exactly when the count suffices: " + at);
                    assertTrue(r.used() >= 1 && r.used() <= count, at);
                    assertEquals(max, r.maximum(), at);
                    assertEquals(damage, r.damageBefore(), at);
                    assertEquals("iron_ingot", r.material(), at);
                    if (r.damageAfter() == 0) {
                        assertTrue((long) (r.used() - 1) * per < damage, "one fewer would not have filled it: " + at);
                    }
                }
            }
        }
        System.out.println("REPAIR GRID cells=" + cells + " ready=" + ready + " maxima=" + RARITY_MAXIMA.length);
        long expectedCells = 0;
        for (int max : RARITY_MAXIMA) expectedCells += 6L * max;
        assertEquals(expectedCells, cells, "CONTROL: every cell visited");
    }

    /** A broken item (damage max - 1) is repaired like any other, and four of its material fill it. */
    @Test
    void aBrokenItemIsRepairedLikeAnyOther() {
        for (int max : RARITY_MAXIMA) {
            RepairVerdict.Ready r = assertInstanceOf(RepairVerdict.Ready.class,
                    AnvilRepair.evaluate(worn(max, max - 1), iron(64)));
            assertEquals(4, r.used(), max + ": a broken item takes four");
            assertEquals(0, r.damageAfter(), max);
        }
        // 1365 broken is 1364; three quarters (3 x 342 = 1026) leave 338.
        RepairVerdict.Ready three = assertInstanceOf(RepairVerdict.Ready.class,
                AnvilRepair.evaluate(worn(1365, 1364), iron(3)));
        assertEquals(3, three.used());
        assertEquals(338, three.damageAfter(), "a stack that cannot reach 0 still repairs, with all of it");
    }

    // ------------------------------------------------------------------ the refusals, by NAMED arm

    @Test
    void eachRefusalIsItsOwnArm_inTheStatedOrder() {
        RepairSide notDurable = RepairSide.NOT_DURABLE;
        RepairSide unworn = worn(596, 0);
        RepairSide worn = worn(596, 300);
        RepairStack gold = new RepairStack.Held("gold_ingot", 3);

        // 1. empty wins over everything.
        assertInstanceOf(RepairVerdict.SlotEmpty.class, AnvilRepair.evaluate(RepairSide.EMPTY, iron(3)));
        assertInstanceOf(RepairVerdict.SlotEmpty.class, AnvilRepair.evaluate(notDurable, RepairStack.EMPTY));
        assertInstanceOf(RepairVerdict.SlotEmpty.class, AnvilRepair.evaluate(worn, RepairStack.EMPTY));
        // 2. not durable, whatever is in the middle.
        assertInstanceOf(RepairVerdict.NotDurable.class, AnvilRepair.evaluate(notDurable, iron(3)));
        assertInstanceOf(RepairVerdict.NotDurable.class, AnvilRepair.evaluate(notDurable, gold));
        // 3. an unworn item, even with the wrong material.
        assertInstanceOf(RepairVerdict.NothingToRepair.class, AnvilRepair.evaluate(unworn, iron(3)));
        assertInstanceOf(RepairVerdict.NothingToRepair.class, AnvilRepair.evaluate(unworn, gold));
        // 4. the wrong material, carrying the right ones.
        RepairVerdict.WrongMaterial wrong = assertInstanceOf(RepairVerdict.WrongMaterial.class,
                AnvilRepair.evaluate(worn, gold));
        assertEquals(IRON, wrong.repairedWith());
        // and the right one is READY.
        assertInstanceOf(RepairVerdict.Ready.class, AnvilRepair.evaluate(worn, iron(1)));
    }

    /** An item no row names: every material is the wrong one, and the remedy says nothing repairs it. */
    @Test
    void anItemNoRowNamesIsRepairedByNothing() {
        RepairVerdict.WrongMaterial wrong = assertInstanceOf(RepairVerdict.WrongMaterial.class,
                AnvilRepair.evaluate(new RepairSide.Durable(596, 10, List.of()), iron(5)));
        assertEquals("Nothing repairs this item here.", wrong.remedy());
    }

    /** Every sentence, word for word (each a SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN). */
    @Test
    void everySentenceWordForWord() {
        assertEquals("Uses 2 x iron ingot. Durability after: 596/596.",
                new RepairVerdict.Ready(596, 200, "iron_ingot", 2, 0).sentence());
        assertEquals("Uses 3 x iron ingot. Durability after: 1027/1365.",
                new RepairVerdict.Ready(1365, 1364, "iron_ingot", 3, 338).sentence());
        assertEquals("Place the item to repair on the left.", new RepairVerdict.SlotEmpty().sentence());
        assertEquals("This item has no durability to repair.", new RepairVerdict.NotDurable().sentence());
        assertEquals("This item is not worn. There is nothing to repair.", new RepairVerdict.NothingToRepair().sentence());
        assertEquals("That does not repair this item.", new RepairVerdict.WrongMaterial(IRON).sentence());
        assertEquals("It is repaired with iron ingot.", new RepairVerdict.WrongMaterial(IRON).remedy());
        assertEquals("It is repaired with cobblestone, blackstone or cobbled deepslate.",
                new RepairVerdict.WrongMaterial(List.of("cobblestone", "blackstone", "cobbled_deepslate")).remedy());
        assertEquals("It is repaired with string or iron ingot.",
                new RepairVerdict.WrongMaterial(List.of("string", "iron_ingot")).remedy());
        assertEquals(Optional.of("The repair changed. Check it and try again."),
                AnvilRepair.reconcile(new RepairVerdict.SlotEmpty(), new RepairVerdict.NotDurable()));
    }

    // ------------------------------------------------------------------ the confirm's reconcile

    @Test
    void theReconcileIsSilentOnlyWhenWhatWasShownIsWhatIsTrue() {
        RepairVerdict shown = AnvilRepair.evaluate(worn(596, 300), iron(5));
        assertEquals(Optional.empty(), AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(596, 300), iron(5))));
        // A stack topped up or taken from changes nothing the confirm does when the fewest are still present...
        assertEquals(Optional.empty(), AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(596, 300), iron(3))));
        // ...and everything else that moves the result speaks.
        assertTrue(AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(596, 300), iron(1))).isPresent(), "fewer");
        assertTrue(AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(596, 301), iron(5))).isPresent(), "damage");
        assertTrue(AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(988, 300), iron(5))).isPresent(), "maximum");
        assertTrue(AnvilRepair.reconcile(shown, AnvilRepair.evaluate(
                new RepairSide.Durable(596, 300, List.of("iron_ingot", "gold_ingot")),
                new RepairStack.Held("gold_ingot", 5))).isPresent(), "material");
        assertTrue(AnvilRepair.reconcile(shown, AnvilRepair.evaluate(worn(596, 0), iron(5))).isPresent(), "repaired");
        assertTrue(AnvilRepair.reconcile(shown, null).isPresent(), "the middle no longer holds a material");
        assertTrue(AnvilRepair.reconcile(null, shown).isPresent(), "nothing was shown");
    }

    @Test
    void onlyReadyIsActionable() {
        assertTrue(AnvilRepair.actionable(new RepairVerdict.Ready(596, 1, "iron_ingot", 1, 0)));
        assertFalse(AnvilRepair.actionable(new RepairVerdict.SlotEmpty()));
        assertFalse(AnvilRepair.actionable(new RepairVerdict.NotDurable()));
        assertFalse(AnvilRepair.actionable(new RepairVerdict.NothingToRepair()));
        assertFalse(AnvilRepair.actionable(new RepairVerdict.WrongMaterial(IRON)));
        assertFalse(AnvilRepair.actionable(null));
    }

    @Test
    void theInputsRefuseStatesThatCannotBe() {
        assertThrows(IllegalArgumentException.class, () -> AnvilRepair.evaluate(null, iron(1)));
        assertThrows(IllegalArgumentException.class, () -> AnvilRepair.evaluate(worn(596, 1), null));
        assertThrows(IllegalArgumentException.class, () -> new RepairSide.Durable(596, 596, IRON));
        assertThrows(IllegalArgumentException.class, () -> new RepairSide.Durable(596, -1, IRON));
        assertThrows(IllegalArgumentException.class, () -> new RepairSide.Durable(0, 0, IRON));
        assertThrows(IllegalArgumentException.class, () -> new RepairStack.Held("iron_ingot", 0));
    }
}
