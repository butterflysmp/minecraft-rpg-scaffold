package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * T2 OF THE RANGER REWORK (the seat, 2026-12-05): the notices name the store, a Quiver on a bow and a Magazine on a
 * crossbow. Whole sentences, so a partial mutation of either cannot pass.
 */
class StoreNameNoticeTest {

    @Test
    void theEmptyRefusalNamesTheStore() {
        assertEquals("Your quiver is empty -- left-click to reload.", QuiverNotice.emptyText("Quiver"));
        assertEquals("Your magazine is empty -- left-click to reload.", QuiverNotice.emptyText("Magazine"));
    }

    @Test
    void theNoArrowsRefusalNamesTheStore() {
        assertEquals("You have no arrows -- plain Arrows load a quiver.", QuiverNotice.noAmmoText("arrow", "Quiver"));
        assertEquals("You have no arrows -- plain Arrows load a magazine.", QuiverNotice.noAmmoText("arrow", "Magazine"));
        // Another ammunition's sentence names the item, never the store, and is unchanged.
        assertEquals("You have no cobblestone -- Cobblestone loads this weapon.",
                QuiverNotice.noAmmoText("cobblestone", "Magazine"));
    }
}
