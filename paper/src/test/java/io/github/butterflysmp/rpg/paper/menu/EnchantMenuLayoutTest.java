package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The enchant table's geometry, in the two-second loop.
 *
 * <p>Every index is asserted as a LITERAL, not by re-deriving the formula the class uses: a test that recomputes the
 * arithmetic it checks cannot fail. The literals are the design decision; the formula is only how it is reached.
 *
 * <p><b>REWRITTEN 2026-11-23 for Ben's layout</b> (the seat's amendment): the info item at the top right (8), the
 * bookshelf left of it (7), the input where the info item was (4), the columns 2, 4, 6 and 8. In 1-based prose,
 * {@code index = (row-1)*9 + (col-1)}. The Back and Close rows are kept as they were.
 *
 * <p><b>AND AGAIN 2026-12-19, Ben's:</b> <i>"Moving the maxium enchants per column from 4 to 3"</i>, <i>"Shifting the
 * enchants down one slot (rows 3 4 and 5 slots 2 4 6 and 8)"</i>, and a dye above each column: yellow "Unique Enchants",
 * blue "Elemental Enchants", white "Common Enchants" (twice: he chose white for the fourth).
 */
class EnchantMenuLayoutTest {

    /** Every candidate cell, as Ben's 2026-12-19 rows put them: prose rows 3, 4 and 5. */
    @Test
    void theFourColumnsSitAtTheDesignedSlots() {
        int[][] expected = {
                {19, 28, 37},   // slot 0, the weapon slot (Ben's "Unique Enchants"): column 2
                {21, 30, 39},   // slot 1 (Ben's "Elemental Enchants"): column 4
                {23, 32, 41},   // slot 2: column 6
                {25, 34, 43},   // slot 3: column 8
        };
        for (int slot = 0; slot < 4; slot++) {
            for (int c = 0; c < 3; c++) {
                assertEquals(expected[slot][c], EnchantMenuLayout.rawSlotFor(slot, c), "slot " + slot + " candidate " + c);
            }
        }
        // The lowest rank stays clear of the chrome row (45-53).
        assertTrue(EnchantMenuLayout.rawSlotFor(3, 2) < 45);
    }

    @Test
    void theFixtureSlotsAreWhereTheLayoutSaysTheyAre() {
        assertEquals(8, EnchantMenuLayout.INFO_SLOT, "Ben: the info item in the top right corner (row 1, column 9)");
        assertEquals(7, EnchantMenuLayout.BOOKSHELF_SLOT, "Ben: the bookshelf to the left of it (row 1, column 8)");
        assertEquals(4, EnchantMenuLayout.INPUT_SLOT, "Ben: the input where the info item was (row 1, column 5)");
        assertEquals(48, EnchantMenuLayout.BACK_SLOT, "Back does not move");
        assertEquals(49, EnchantMenuLayout.CLOSE_SLOT, "Close does not move");
        assertEquals(54, EnchantMenuLayout.SIZE);
        assertEquals(4, EnchantMenuLayout.SLOTS);
        assertEquals(3, EnchantMenuLayout.CANDIDATES, "Ben, 2026-12-19: three a column");
    }

    // ---- the headers (Ben, 2026-12-19) ----------------------------------------------------------------------------

    /** The four header slots are EXACTLY 10, 12, 14 and 16: prose row 2, above each column. */
    @Test
    void theHeadersSitOnRowTwoAboveEachColumn() {
        assertEquals(List.of(10, 12, 14, 16), List.of(EnchantMenuLayout.headerSlotFor(0), EnchantMenuLayout.headerSlotFor(1),
                EnchantMenuLayout.headerSlotFor(2), EnchantMenuLayout.headerSlotFor(3)));
        for (int slot = 0; slot < 4; slot++) {
            assertEquals(EnchantMenuLayout.headerSlotFor(slot), EnchantMenuLayout.headerFor(slot, null).rawSlot());
            assertEquals(EnchantMenuLayout.headerSlotFor(slot) + 9, EnchantMenuLayout.rawSlotFor(slot, 0),
                    "the header is directly above its column's first cell");
        }
        assertThrows(IllegalArgumentException.class, () -> EnchantMenuLayout.headerSlotFor(4));
        assertThrows(IllegalArgumentException.class, () -> EnchantMenuLayout.headerSlotFor(-1));
    }

    /** A header is never a cell: a click on one resolves to nothing, so the screen does nothing with it. */
    @Test
    void aHeaderIsNeverACandidateCell() {
        for (int slot = 0; slot < 4; slot++) {
            assertEquals(Optional.empty(), EnchantMenuLayout.cellAt(EnchantMenuLayout.headerSlotFor(slot)), "header " + slot);
        }
        for (int raw = 9; raw <= 17; raw++) assertTrue(EnchantMenuLayout.cellAt(raw).isEmpty(), "row 2, raw " + raw);
    }

    /** Ben's dyes and names, exactly; the column-to-colour mapping in its one place. */
    @Test
    void bensDyesAndNames() {
        record Want(String material, String name, NamedTextColor color) {}
        List<Want> want = List.of(
                new Want("YELLOW_DYE", "Unique Enchants", NamedTextColor.YELLOW),
                new Want("BLUE_DYE", "Elemental Enchants", NamedTextColor.BLUE),
                new Want("WHITE_DYE", "Common Enchants", NamedTextColor.WHITE),
                new Want("WHITE_DYE", "Common Enchants", NamedTextColor.WHITE));
        for (int slot = 0; slot < 4; slot++) {
            EnchantMenuLayout.Header h = EnchantMenuLayout.headerFor(slot, null);
            assertEquals(want.get(slot).material(), h.dye().material(), "slot " + slot);
            assertEquals(want.get(slot).name(), h.name(), "slot " + slot);
            assertEquals(want.get(slot).color(), h.dye().color(), "slot " + slot);
            assertEquals(h.dye(), EnchantMenuLayout.columnDye(slot, null), "one mapping: the header's dye IS the column's");
        }
        // EnchantMenu resolves each name with Material.valueOf: every one must BE a material, or the screen throws.
        assertEquals(org.bukkit.Material.YELLOW_DYE, org.bukkit.Material.valueOf(EnchantMenuLayout.ColumnDye.YELLOW.material()));
        assertEquals(org.bukkit.Material.BLUE_DYE, org.bukkit.Material.valueOf(EnchantMenuLayout.ColumnDye.BLUE.material()));
        assertEquals(org.bukkit.Material.WHITE_DYE, org.bukkit.Material.valueOf(EnchantMenuLayout.ColumnDye.WHITE.material()));
    }

    /**
     * ACCESSORIES: "Unique and three common" (Ben, 2026-12-19). In the input, index 0 is the yellow "Unique Enchants" and
     * 1 to 3 the white "Common Enchants" (no blue on an accessory); every other gear kind (and none) keeps the kinds' dyes.
     * The header's column line on an accessory is a SEAT PLACEHOLDER 2026-12-19, with the shared last line kept.
     */
    @Test
    void anAccessoryIsUniqueAndThreeCommon() {
        String last = "One enchant in each column can be equipped.";
        List<String> names = List.of("Unique Enchants", "Common Enchants", "Common Enchants", "Common Enchants");
        List<EnchantMenuLayout.ColumnDye> dyes = List.of(EnchantMenuLayout.ColumnDye.YELLOW, EnchantMenuLayout.ColumnDye.WHITE,
                EnchantMenuLayout.ColumnDye.WHITE, EnchantMenuLayout.ColumnDye.WHITE);
        for (int slot = 0; slot < 4; slot++) {
            EnchantMenuLayout.Header h = EnchantMenuLayout.headerFor(slot, GearClass.ACCESSORY);
            assertEquals(names.get(slot), h.name(), "accessory slot " + slot);
            assertEquals(dyes.get(slot), h.dye(), "accessory slot " + slot);
            assertEquals(dyes.get(slot), EnchantMenuLayout.columnDye(slot, GearClass.ACCESSORY), "the one mapping, slot " + slot);
            assertEquals(List.of("Built into this accessory.", last), h.lore(), "accessory slot " + slot);
            assertEquals(EnchantMenuLayout.headerSlotFor(slot), h.rawSlot());
        }
        List<EnchantMenuLayout.ColumnDye> kinds = List.of(EnchantMenuLayout.ColumnDye.YELLOW, EnchantMenuLayout.ColumnDye.BLUE,
                EnchantMenuLayout.ColumnDye.WHITE, EnchantMenuLayout.ColumnDye.WHITE);
        for (GearClass other : GearClass.values()) {
            if (other == GearClass.ACCESSORY) continue;
            for (int slot = 0; slot < 4; slot++) {
                assertEquals(kinds.get(slot), EnchantMenuLayout.columnDye(slot, other), other + " slot " + slot);
            }
        }
    }

    /** The header lore: SEAT PLACEHOLDERS 2026-12-19, word for word, so a change to one is a visible diff here. */
    @Test
    void theHeaderLoreIsTheSeatsPlaceholders() {
        String last = "One enchant in each column can be equipped.";
        assertEquals(List.of("Enchants only this item can roll.", last), EnchantMenuLayout.headerFor(0, null).lore());
        assertEquals(List.of("Enchants only this item can roll.", last), EnchantMenuLayout.headerFor(0, GearClass.MELEE).lore());
        assertEquals(List.of("Enchants only this armor slot can roll.", last),
                EnchantMenuLayout.headerFor(0, GearClass.ARMOR).lore());
        for (GearClass kind : new GearClass[] {null, GearClass.ARMOR, GearClass.MAGE}) {
            assertEquals(List.of("Enchants tied to this item's element.", last), EnchantMenuLayout.headerFor(1, kind).lore());
            assertEquals(List.of("Enchants any gear of this class can roll.", last), EnchantMenuLayout.headerFor(2, kind).lore());
            assertEquals(List.of("Enchants any gear of this class can roll.", last), EnchantMenuLayout.headerFor(3, kind).lore());
        }
    }

    // ---- the empty markers --------------------------------------------------------------------------------------

    /**
     * W3 (2026-11-23): the two columns that can be empty each have their marker; a normal column has none. RENAMED
     * 2026-12-19 to Ben's column names (SEAT PLACEHOLDERS): "No unique enchant" over his "Unique Enchants", "No elemental
     * enchant" over his "Elemental Enchants". Each sits in its column's first cell, prose row 3.
     */
    @Test
    void theWeaponAndUniqueColumnsHaveEmptyMarkersAndTheNormalOnesDoNot() {
        assertEquals(Optional.of(new EnchantMenuLayout.EmptyMarker("No unique enchant", "Nothing is tied to this weapon yet.")),
                EnchantMenuLayout.emptyMarkerFor(0));
        assertEquals(Optional.of(new EnchantMenuLayout.EmptyMarker("No elemental enchant",
                "Nothing is tied to this item's element yet.")), EnchantMenuLayout.emptyMarkerFor(1));
        assertEquals(Optional.empty(), EnchantMenuLayout.emptyMarkerFor(2));
        assertEquals(Optional.empty(), EnchantMenuLayout.emptyMarkerFor(3));
        assertEquals(19, EnchantMenuLayout.rawSlotFor(0, 0), "column 2's first cell, under its header");
        assertEquals(21, EnchantMenuLayout.rawSlotFor(1, 0), "column 4's first cell, under its header");
    }

    /** An ARMOR piece's empty index 0 keeps its piece-specific lore line under the new name; every other kind the weapon's. */
    @Test
    void armorsEmptySlotZeroReadsPieceAndEveryOtherKindKeepsTheWeaponsWords() {
        assertEquals(Optional.of(new EnchantMenuLayout.EmptyMarker("No unique enchant", "Nothing is tied to this armor slot yet.")),
                EnchantMenuLayout.emptyMarkerFor(0, GearClass.ARMOR));
        for (GearClass kind : GearClass.values()) {
            if (kind == GearClass.ARMOR) continue;
            assertEquals(EnchantMenuLayout.emptyMarkerFor(0), EnchantMenuLayout.emptyMarkerFor(0, kind), kind.name());
        }
        assertEquals(EnchantMenuLayout.emptyMarkerFor(1), EnchantMenuLayout.emptyMarkerFor(1, GearClass.ARMOR),
                "elemental: same words");
    }

    // ---- no raw slot is two things --------------------------------------------------------------------------------

    /** Twelve cells, four headers and five fixtures: twenty-one distinct indices, none of them two things. */
    @Test
    void noTwoThingsShareAnIndex() {
        Set<Integer> seen = new HashSet<>();
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS; slot++) {
            for (int c = 0; c < EnchantMenuLayout.CANDIDATES; c++) {
                assertTrue(seen.add(EnchantMenuLayout.rawSlotFor(slot, c)), "cell (" + slot + "," + c + ") collides");
            }
        }
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS; slot++) {
            assertTrue(seen.add(EnchantMenuLayout.headerSlotFor(slot)), "header " + slot + " collides");
        }
        for (int fixture : List.of(EnchantMenuLayout.INFO_SLOT, EnchantMenuLayout.BOOKSHELF_SLOT, EnchantMenuLayout.INPUT_SLOT,
                EnchantMenuLayout.BACK_SLOT, EnchantMenuLayout.CLOSE_SLOT)) {
            assertTrue(seen.add(fixture), "fixture " + fixture + " collides");
        }
        assertEquals(21, seen.size());
    }

    @Test
    void everyCellRoundTripsThroughItsRawSlot() {
        int cells = 0;
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS; slot++) {
            for (int c = 0; c < EnchantMenuLayout.CANDIDATES; c++) {
                assertEquals(Optional.of(new EnchantMenuLayout.Cell(slot, c)),
                        EnchantMenuLayout.cellAt(EnchantMenuLayout.rawSlotFor(slot, c)));
                cells++;
            }
        }
        assertEquals(12, cells);
    }

    /** The other direction, over all 54 indices: exactly the TWELVE cells are cells, and each maps back to itself. */
    @Test
    void everyRawSlotRoundTripsBackToItself_theOtherDirection() {
        int cells = 0;
        for (int raw = 0; raw < EnchantMenuLayout.SIZE; raw++) {
            Optional<EnchantMenuLayout.Cell> cell = EnchantMenuLayout.cellAt(raw);
            if (cell.isPresent()) {
                cells++;
                assertEquals(raw, EnchantMenuLayout.rawSlotFor(cell.get().slot(), cell.get().candidate()));
            }
        }
        assertEquals(12, cells, "exactly twelve indices address a candidate cell");
    }

    @Test
    void chromeFillerAndGapsAddressNoCell() {
        for (int fixture : List.of(EnchantMenuLayout.INFO_SLOT, EnchantMenuLayout.BOOKSHELF_SLOT, EnchantMenuLayout.INPUT_SLOT,
                EnchantMenuLayout.BACK_SLOT, EnchantMenuLayout.CLOSE_SLOT)) {
            assertTrue(EnchantMenuLayout.cellAt(fixture).isEmpty(), "fixture " + fixture);
        }
        assertTrue(EnchantMenuLayout.cellAt(20).isEmpty(), "the gap between columns 2 and 4");
        assertTrue(EnchantMenuLayout.cellAt(18).isEmpty(), "column 1 of a candidate row");
        assertTrue(EnchantMenuLayout.cellAt(26).isEmpty(), "column 9 of a candidate row");
        assertTrue(EnchantMenuLayout.cellAt(46).isEmpty(), "row 6 is below the band");
        assertTrue(EnchantMenuLayout.cellAt(-1).isEmpty());
        assertTrue(EnchantMenuLayout.cellAt(EnchantMenuLayout.SIZE).isEmpty());
    }

    @Test
    void aCellOutsideTheBoundIsRefusedRatherThanWrappingOntoAnotherRow() {
        assertThrows(IllegalArgumentException.class, () -> EnchantMenuLayout.rawSlotFor(4, 0));
        assertThrows(IllegalArgumentException.class, () -> EnchantMenuLayout.rawSlotFor(0, 3));
        assertThrows(IllegalArgumentException.class, () -> EnchantMenuLayout.rawSlotFor(-1, 0));
    }

    @Test
    void backIsTheSAMESlotOnEVERYScreenThatHasOne() {
        assertEquals(SettingsMenuLayout.BACK_SLOT, EnchantMenuLayout.BACK_SLOT, "the enchant table agrees with settings");
        assertEquals(RecipeBrowserLayout.BACK_SLOT, EnchantMenuLayout.BACK_SLOT, "and with the recipe browser");
        assertEquals(CraftingMenuLayout.BACK_SLOT, EnchantMenuLayout.BACK_SLOT, "and with crafting");
        assertEquals(EnchantMenuLayout.CLOSE_SLOT - 1, EnchantMenuLayout.BACK_SLOT);
    }

    @Test
    void closeIsTheSAMESlotOnEVERYScreen_andThatIsTheWholeReasonItMoved() {
        assertEquals(CraftingMenuLayout.CLOSE_SLOT, EnchantMenuLayout.CLOSE_SLOT, "the enchant table agrees with crafting");
        assertEquals(NexusMenuLayout.CLOSE_SLOT, EnchantMenuLayout.CLOSE_SLOT, "and with the hub");
        assertEquals(SettingsMenuLayout.CLOSE_SLOT, EnchantMenuLayout.CLOSE_SLOT, "and with settings");
    }

    // ---- overflow -------------------------------------------------------------------------------------------------

    /** Every candidate of a 4 x 3 state has a cell, so it FITS. */
    @Test
    void aFourByThreeStateFits() {
        EnchantState full = full();
        assertEquals(4, full.slots().size());
        assertTrue(EnchantMenuLayout.overflow(full).isEmpty(), "exactly 4x3 must FIT");
        for (int slot = 0; slot < 4; slot++) {
            for (int c = 0; c < full.slots().get(slot).candidates().size(); c++) {
                EnchantMenuLayout.rawSlotFor(slot, c);   // throws if any candidate has no cell
            }
        }
        // Mutation: ">" to ">=" in overflow -> a full, legal item is refused at the door -> reddens.
    }

    @Test
    void aFifthSlotIsReportedRatherThanTruncated() {
        Optional<String> problem = EnchantMenuLayout.overflow(full().addCandidate(4, "sharpness"));
        assertTrue(problem.isPresent(), "a 5th slot must be REFUSED, never silently hidden");
        assertTrue(problem.get().contains("5"), "the refusal must name the count: " + problem.get());
    }

    /**
     * THE CANDIDATE ARM IS A GUARD NOTHING SHIPPED REACHES (2026-12-19): the codec caps every stored slot at three. So the
     * state is BUILT here, directly, with four in slot 0, and the arm still refuses it by slot and count.
     */
    @Test
    void aFourthCandidateInOneSlotIsReportedAndNamesTheSlot() {
        EnchantState tooMany = EnchantState.empty()
                .addCandidate(0, "sharpness").addCandidate(0, "unbreaking")
                .addCandidate(0, "power").addCandidate(0, "attunement");
        Optional<String> problem = EnchantMenuLayout.overflow(tooMany);
        assertTrue(problem.isPresent());
        assertEquals("enchant slot 1 offers 4 candidates and the table shows 3", problem.get());
        // And the same four, stored and read back, never reach it: the codec cut the fourth.
        EnchantState read = EnchantCodec.decode(EnchantCodec.encode(tooMany));
        assertEquals(3, read.slots().get(0).candidates().size());
        assertTrue(EnchantMenuLayout.overflow(read).isEmpty());
    }

    /** One number, read by the table from the roll, so they cannot drift (Ben, 2026-12-19: three). */
    @Test
    void whatTheRollProducesIsWhatTheTableCanShow() {
        assertEquals(EnchantMenuLayout.SLOTS, EnchantRoll.SLOTS, "the roll makes more slots than the table shows");
        assertEquals(EnchantMenuLayout.CANDIDATES, EnchantRoll.MAX_CANDIDATES,
                "the roll can fill a slot fuller than the table shows");
        assertEquals(3, EnchantRoll.MAX_CANDIDATES);
    }

    /**
     * V4: AN ITEM ROLLED UNDER THE OLD THREE-SLOT SHAPE fits the new table: three slots of up to three candidates, and
     * every candidate it carries has a cell (slot 0's NORMAL candidates show in column 2; slot 3's column stays filler).
     */
    @Test
    void anOldThreeSlotItemFitsAndEveryCandidateHasACell() {
        EnchantState old = EnchantCodec.decode("v1;sharpness=2,unbreaking=0,power=0:0;unbreaking=1:-1;sharpness=0,unbreaking=3:1");
        assertEquals(3, old.slots().size());
        assertTrue(EnchantMenuLayout.overflow(old).isEmpty());
        assertEquals(19, EnchantMenuLayout.rawSlotFor(0, 0), "its slot 0 renders in column 2");
        for (int slot = 0; slot < old.slots().size(); slot++) {
            for (int c = 0; c < old.slots().get(slot).candidates().size(); c++) EnchantMenuLayout.rawSlotFor(slot, c);
        }
    }

    /** Exactly what the table can show: four slots, three candidates each. */
    private static EnchantState full() {
        EnchantState s = EnchantState.empty();
        for (int slot = 0; slot < 4; slot++) {
            for (String id : List.of("sharpness", "unbreaking", "power")) s = s.addCandidate(slot, id);
        }
        return s;
    }
}
