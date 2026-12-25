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
        // RESTATED 2026-12-23 (u8/e-bow-refill, B7; Ben: "Bows no longer reload. Left-click does nothing on a bow."): it read
        // "Your quiver is empty -- left-click to reload." The crossbow's sentence is unchanged.
        assertEquals("Your quiver is empty.", QuiverNotice.emptyText("Quiver"));
        assertEquals("Your quiver is empty.", PlumeNotice.QUIVER_EMPTY, "the release and the press say one thing");
        assertEquals("Your magazine is empty -- left-click to reload.", QuiverNotice.emptyText("Magazine"));
    }

    /**
     * THERE IS ONE WAY TO SAY A STORE IS EMPTY (the seat's A2.3, 2026-12-23): one {@code empty} and one {@code emptyText},
     * private ones counted, each taking the store's name last. The form that took none told a "quiver" to left-click.
     */
    @Test
    void anEmptyNoticeCannotBeSentWithoutNamingTheStore() {
        for (String name : java.util.List.of("empty", "emptyText")) {
            var forms = java.util.Arrays.stream(QuiverNotice.class.getDeclaredMethods())
                    .filter(m -> !m.isSynthetic() && m.getName().equals(name)).toList();
            assertEquals(1, forms.size(), forms.toString());
            assertEquals(String.class, forms.getFirst().getParameterTypes()[forms.getFirst().getParameterCount() - 1], name);
        }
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
