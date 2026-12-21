package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.butterflysmp.rpg.core.catalogue.CatalogueListingTest.armor;
import static io.github.butterflysmp.rpg.core.catalogue.CatalogueListingTest.classAccessory;
import static io.github.butterflysmp.rpg.core.catalogue.CatalogueListingTest.tool;
import static io.github.butterflysmp.rpg.core.catalogue.CatalogueListingTest.accessory;
import static io.github.butterflysmp.rpg.core.catalogue.CatalogueListingTest.weapon;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** K2, THE FOUR FILTERS (the seat's brief, 2026-12-03; Ben: "Yes i want filters"). Each test names the rule it holds. */
class CatalogueFilterTest {

    /** A listing with every kind, so each filter has something to keep and something to drop. */
    private static final List<CatalogueEntry> LISTING = CatalogueListing.of(List.of(
            weapon("sword", "Sword", Rarity.COMMON, WeaponClass.MELEE, "kinetic"),
            weapon("staff", "Staff", Rarity.RARE, WeaponClass.MAGE, "fire"),
            weapon("bow", "Bow", Rarity.RARE, WeaponClass.RANGER, "kinetic"),
            armor("helmet", "Helmet", Rarity.COMMON),
            tool("pick", "Pick", Rarity.RARE),
            classAccessory("tome", "Tome", AccessoryType.TOME),
            accessory("charm", "Charm", Rarity.COMMON, false)));

    private static List<String> ids(CatalogueFilter filter) {
        return filter.apply(LISTING).stream().map(CatalogueEntry::id).toList();
    }

    /** All on every filter passes everything, in the listing's order. */
    @Test
    void allOnEveryFilter_passesEverything() {
        assertEquals(LISTING, CatalogueFilter.ALL.apply(LISTING));
    }

    /** Each filter narrows by its own field. */
    @Test
    void eachFilterNarrowsByItsOwnField() {
        assertEquals(List.of("sword"), ids(CatalogueFilter.ALL.withCategory(Optional.of(CatalogueCategory.MELEE))));
        assertEquals(List.of("bow", "staff", "tome", "pick"), ids(CatalogueFilter.ALL.withRarity(Optional.of(Rarity.RARE))));
        assertEquals(List.of("staff", "tome"), ids(CatalogueFilter.ALL.withGearClass(Optional.of(WeaponClass.MAGE))));
        assertEquals(List.of("sword", "bow"), ids(CatalogueFilter.ALL.withElement(Optional.of("kinetic"))));
    }

    /** The four combine by AND: rare AND kinetic is the bow alone, though each alone keeps more. */
    @Test
    void theFourCombineByAnd() {
        assertEquals(List.of("bow"), ids(CatalogueFilter.ALL.withRarity(Optional.of(Rarity.RARE))
                .withElement(Optional.of("kinetic"))));
        assertEquals(List.of(), ids(CatalogueFilter.ALL.withCategory(Optional.of(CatalogueCategory.TOOL))
                .withGearClass(Optional.of(WeaponClass.MELEE))));
    }

    /**
     * An entry that declares no class matches only All on the class filter, and the same for element: the helmet, the
     * pick and the charm (an accessory) never pass a class filter; the tome passes Mage but no element.
     */
    @Test
    void anEntryThatDeclaresNone_matchesOnlyAll() {
        for (WeaponClass c : WeaponClass.values()) {
            List<String> kept = ids(CatalogueFilter.ALL.withGearClass(Optional.of(c)));
            assertEquals(false, kept.contains("helmet") || kept.contains("pick") || kept.contains("charm"),
                    "no class declared, so not " + c);
        }
        for (String e : List.of("kinetic", "fire")) {
            List<String> kept = ids(CatalogueFilter.ALL.withElement(Optional.of(e)));
            assertEquals(false, kept.contains("tome") || kept.contains("helmet"), "no element declared, so not " + e);
        }
    }

    // --- the choices each button steps through ---------------------------------------------------------------------

    /** Category: All and the seven; rarity: All and every rarity, lowest first; class: All and the four. */
    @Test
    void theChoices_allFirst_thenWhatTheGameDeclares() {
        assertEquals(8, CatalogueFilter.categoryChoices().size());
        assertEquals(Optional.empty(), CatalogueFilter.categoryChoices().get(0));
        assertEquals(Optional.of(CatalogueCategory.ARMOR), CatalogueFilter.categoryChoices().get(1));

        assertEquals(1 + Rarity.values().length, CatalogueFilter.rarityChoices().size());
        assertEquals(Optional.of(Rarity.COMMON), CatalogueFilter.rarityChoices().get(1));
        assertEquals(Optional.of(Rarity.values()[Rarity.values().length - 1]),
                CatalogueFilter.rarityChoices().get(Rarity.values().length));

        assertEquals(List.of(Optional.empty(), Optional.of(WeaponClass.MELEE), Optional.of(WeaponClass.RANGER),
                Optional.of(WeaponClass.MAGE), Optional.of(WeaponClass.SUMMONER)), CatalogueFilter.classChoices());

        assertEquals(List.of(Optional.empty(), Optional.of("fire"), Optional.of("water")),
                CatalogueFilter.elementChoices(List.of("fire", "water")));
    }

    /** Left click is next and right click previous, wrapping at both ends; an unknown current starts from All. */
    @Test
    void stepping_wrapsAtBothEnds_andAnUnknownValueStartsFromAll() {
        List<Optional<String>> choices = CatalogueFilter.elementChoices(List.of("fire", "water"));
        assertEquals(Optional.of("fire"), CatalogueFilter.step(choices, Optional.empty(), +1), "All, next: fire");
        assertEquals(Optional.of("water"), CatalogueFilter.step(choices, Optional.empty(), -1), "All, previous: wraps to water");
        assertEquals(Optional.empty(), CatalogueFilter.step(choices, Optional.of("water"), +1), "water, next: wraps to All");
        assertEquals(Optional.of("fire"), CatalogueFilter.step(choices, Optional.of("water"), -1), "water, previous: fire");
        assertEquals(Optional.of("fire"), CatalogueFilter.step(choices, Optional.of("gone"), +1), "unknown starts from All");
    }

    /** A step forward then back returns the filter to what it was (CT4's "stepping back restores it"). */
    @Test
    void aStepForwardThenBack_restoresTheList() {
        List<Optional<CatalogueCategory>> choices = CatalogueFilter.categoryChoices();
        Optional<CatalogueCategory> forward = CatalogueFilter.step(choices, Optional.empty(), +1);
        Optional<CatalogueCategory> back = CatalogueFilter.step(choices, forward, -1);
        assertEquals(Optional.empty(), back);
        assertEquals(LISTING, CatalogueFilter.ALL.withCategory(back).apply(LISTING));
    }
}
