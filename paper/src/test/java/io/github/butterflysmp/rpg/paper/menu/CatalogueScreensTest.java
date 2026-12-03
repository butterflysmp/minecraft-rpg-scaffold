package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueCategory;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueFilter;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K4, THE CATALOGUE'S SCREENS, the parts that need no server: where things sit, what the buttons say, and what a click
 * on a filter does. Each test names its rule.
 */
class CatalogueScreensTest {

    /** The list: 45 entries a page above a footer of nine controls, none of them filler, all distinct. */
    @Test
    void theList_45EntriesAboveNineControls() {
        assertEquals(54, CatalogueLayout.SIZE);
        assertEquals(45, CatalogueLayout.ENTRIES_PER_PAGE);
        assertEquals(9, CatalogueLayout.FOOTER.size(), "nine distinct footer controls");
        for (int slot : CatalogueLayout.FOOTER) {
            assertTrue(slot >= CatalogueLayout.FOOTER_START && slot < CatalogueLayout.SIZE, slot + " is in the footer");
            assertTrue(CatalogueLayout.entryIndexOf(slot).isEmpty(), slot + " is not an entry");
        }
        assertEquals(0, CatalogueLayout.entryIndexOf(0).getAsInt());
        assertEquals(44, CatalogueLayout.entryIndexOf(44).getAsInt());
    }

    /** The four filter buttons are exactly the four filter slots. */
    @Test
    void theFourFilterButtons() {
        Set<Integer> filters = new HashSet<>();
        for (int slot = 0; slot < CatalogueLayout.SIZE; slot++) if (CatalogueMenu.isFilterSlot(slot)) filters.add(slot);
        assertEquals(Set.of(CatalogueLayout.CATEGORY_SLOT, CatalogueLayout.RARITY_SLOT, CatalogueLayout.CLASS_SLOT,
                CatalogueLayout.ELEMENT_SLOT), filters);
    }

    /** The detail: preview, how to get it, Back and Close, in four different cells of 27. */
    @Test
    void theDetail_fourDistinctCells() {
        assertEquals(27, CatalogueLayout.DETAIL_SIZE);
        assertEquals(4, Set.of(CatalogueLayout.DETAIL_PREVIEW_SLOT, CatalogueLayout.DETAIL_HOW_SLOT,
                CatalogueLayout.DETAIL_BACK_SLOT, CatalogueLayout.DETAIL_CLOSE_SLOT).size());
    }

    /** Each button shows its current value; All when it filters nothing. The class words are the brief's. */
    @Test
    void eachButtonShowsItsCurrentValue() {
        assertEquals("Category: All", CatalogueMenu.categoryLabel(Optional.empty()));
        assertEquals("Category: Summon", CatalogueMenu.categoryLabel(Optional.of(CatalogueCategory.SUMMON)));
        assertEquals("Rarity: All", CatalogueMenu.rarityLabel(Optional.empty()));
        assertEquals("Rarity: Legendary", CatalogueMenu.rarityLabel(Optional.of(Rarity.LEGENDARY)));
        assertEquals(List.of("Class: All", "Class: Melee", "Class: Ranger", "Class: Mage", "Class: Summoner"),
                CatalogueFilter.classChoices().stream().map(CatalogueMenu::classLabel).toList());
        assertEquals("Discovered 3 / 93", CatalogueMenu.countText(3, 93));
    }

    /** Left click steps a button to its next value, right click to its previous; the other three are untouched. */
    @Test
    void leftClickIsNext_rightClickIsPrevious_andOnlyThatButtonMoves() {
        CatalogueFilter next = CatalogueMenu.stepped(CatalogueFilter.ALL, CatalogueLayout.CLASS_SLOT, +1, List.of("fire"));
        assertEquals(Optional.of(WeaponClass.MELEE), next.gearClass());
        assertEquals(CatalogueFilter.ALL.withGearClass(Optional.of(WeaponClass.MELEE)), next, "only Class moved");

        CatalogueFilter prev = CatalogueMenu.stepped(CatalogueFilter.ALL, CatalogueLayout.ELEMENT_SLOT, -1,
                List.of("fire", "water"));
        assertEquals(Optional.of("water"), prev.element(), "All, previous: wraps to the last element");

        CatalogueFilter rarity = CatalogueMenu.stepped(CatalogueFilter.ALL, CatalogueLayout.RARITY_SLOT, +1, List.of());
        assertEquals(Optional.of(Rarity.COMMON), rarity.rarity());

        assertEquals(CatalogueFilter.ALL, CatalogueMenu.stepped(CatalogueFilter.ALL, CatalogueLayout.COUNT_SLOT, +1,
                List.of()), "the count is not a filter");
        assertFalse(CatalogueMenu.isFilterSlot(CatalogueLayout.COUNT_SLOT));
    }

    /** Left click (and shift-left) is next, right click (and shift-right) previous; a number key does nothing. */
    @Test
    void aLeftClickIsNext_aRightClickPrevious() {
        assertEquals(+1, CatalogueMenu.stepsFor(org.bukkit.event.inventory.ClickType.LEFT));
        assertEquals(+1, CatalogueMenu.stepsFor(org.bukkit.event.inventory.ClickType.SHIFT_LEFT));
        assertEquals(-1, CatalogueMenu.stepsFor(org.bukkit.event.inventory.ClickType.RIGHT));
        assertEquals(-1, CatalogueMenu.stepsFor(org.bukkit.event.inventory.ClickType.SHIFT_RIGHT));
        assertEquals(0, CatalogueMenu.stepsFor(org.bukkit.event.inventory.ClickType.NUMBER_KEY));
    }

    /** The smithing detail names a material as the Recipe Book does, and an unknown token as itself. */
    @Test
    void aSmithingInputIsNamedAsTheRecipeBookNamesIt() {
        assertEquals("Netherite Ingot", CatalogueDetailMenu.materialLabel("netherite_ingot"));
        assertEquals("Netherite Upgrade Smithing Template",
                CatalogueDetailMenu.materialLabel("netherite_upgrade_smithing_template"));
        assertEquals("not_a_material_xyz", CatalogueDetailMenu.materialLabel("not_a_material_xyz"));
    }
}
