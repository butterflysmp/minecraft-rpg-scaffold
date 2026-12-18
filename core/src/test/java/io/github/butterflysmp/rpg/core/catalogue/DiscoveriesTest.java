package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** K3, THE DISCOVERY RULE (the seat's brief, 2026-12-03). Each test names the rule it holds. */
class DiscoveriesTest {

    private static final Set<String> LISTED = Set.of("boltor", "iron_sword");

    /** A listed id he has not discovered is discovered. */
    @Test
    void aListedIdNotYetDiscovered_isDiscovered() {
        assertEquals(Optional.of("boltor"), Discoveries.newlyDiscovered(Optional.of("boltor"), LISTED, Set.of()));
    }

    /** CT3's "a second copy writes no second line": an id already discovered discovers nothing. */
    @Test
    void aSecondCopy_discoversNothing() {
        assertEquals(Optional.empty(), Discoveries.newlyDiscovered(Optional.of("boltor"), LISTED, Set.of("boltor")));
    }

    /** An unminted vanilla item (no id), a dev item and an unknown id (neither is listed) discover nothing. */
    @Test
    void noIdADevItemAndAnUnknownId_discoverNothing() {
        assertEquals(Optional.empty(), Discoveries.newlyDiscovered(Optional.empty(), LISTED, Set.of()), "no id");
        assertEquals(Optional.empty(), Discoveries.newlyDiscovered(Optional.of("keen_charm"), LISTED, Set.of()),
                "a dev item is never listed");
        assertEquals(Optional.empty(), Discoveries.newlyDiscovered(Optional.of("no_such_gear"), LISTED, Set.of()),
                "an id no registry knows is not listed");
    }

    /** The count is of the entries SHOWN, so a filter narrows both halves of "Discovered x / y". */
    @Test
    void theCount_isOfTheEntriesShown() {
        List<CatalogueEntry> shown = CatalogueListing.of(List.of(
                CatalogueListingTest.weapon("boltor", "Boltor", Rarity.RARE, WeaponClass.RANGER, "kinetic"),
                CatalogueListingTest.weapon("iron_sword", "Iron Sword", Rarity.COMMON, WeaponClass.MELEE, "kinetic")));
        assertEquals(1, Discoveries.discoveredAmong(shown, Set.of("boltor", "not_shown")));
        assertEquals(0, Discoveries.discoveredAmong(shown, Set.of()));
    }

    /**
     * H2 (Ben, 2026-12-17: "all common, uncommon, and rare items come prediscovered in the catalogue"): the rule for each
     * of the six rarities, one by one.
     */
    @Test
    void commonUncommonAndRare_arePreDiscovered_epicAndAboveAreNot() {
        assertTrue(Discoveries.isPreDiscovered(Rarity.COMMON), "COMMON");
        assertTrue(Discoveries.isPreDiscovered(Rarity.UNCOMMON), "UNCOMMON");
        assertTrue(Discoveries.isPreDiscovered(Rarity.RARE), "RARE");
        assertFalse(Discoveries.isPreDiscovered(Rarity.EPIC), "EPIC");
        assertFalse(Discoveries.isPreDiscovered(Rarity.LEGENDARY), "LEGENDARY");
        assertFalse(Discoveries.isPreDiscovered(Rarity.EXOTIC), "EXOTIC");
    }

    /** The prediscovered ids of a listing: one entry at each rarity, so each of the six is either in or out. */
    @Test
    void thePreDiscoveredIds_ofAListing() {
        List<CatalogueEntry> listing = CatalogueListing.of(List.of(
                CatalogueListingTest.weapon("c", "C", Rarity.COMMON, WeaponClass.MELEE, "kinetic"),
                CatalogueListingTest.weapon("u", "U", Rarity.UNCOMMON, WeaponClass.MELEE, "kinetic"),
                CatalogueListingTest.weapon("r", "R", Rarity.RARE, WeaponClass.RANGER, "kinetic"),
                CatalogueListingTest.weapon("e", "E", Rarity.EPIC, WeaponClass.MAGE, "kinetic"),
                CatalogueListingTest.weapon("l", "L", Rarity.LEGENDARY, WeaponClass.MAGE, "kinetic"),
                CatalogueListingTest.weapon("x", "X", Rarity.EXOTIC, WeaponClass.SUMMONER, "kinetic")));
        assertEquals(6, listing.size(), "the fixture lists all six");
        assertEquals(Set.of("c", "u", "r"), Discoveries.preDiscovered(listing));
        assertEquals(Set.of(), Discoveries.preDiscovered(List.of()));
    }
}
