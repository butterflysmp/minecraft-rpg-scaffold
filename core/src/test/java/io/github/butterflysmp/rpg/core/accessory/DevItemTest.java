package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE DEV MARK, D1 and D4 (the seat's brief of 2026-11-30; Ben: "First I'd like to mark the following accessories as dev
 * items and slated for deletion"). The mark is a declared fact on the definition, never a list of ids in code; and the
 * one tooltip line it adds is core's text.
 */
class DevItemTest {

    private static AccessoryDefinition charm(boolean devItem) {
        return new AccessoryDefinition("x", "X", Rarity.UNCOMMON, "echo_shard", AccessorySlotKind.UNIVERSAL, null, null,
                Map.of(AccessoryStat.DEFENSE, 3.0), List.of(), null, List.of(), devItem);
    }

    /** D1: declared, and carried as declared. Every constructor that predates the mark builds a definition WITHOUT it. */
    @Test
    void theMarkIsCarriedAsDeclared_andEveryOlderConstructorLeavesItOff() {
        assertTrue(charm(true).devItem(), "declared true, carried true");
        assertFalse(charm(false).devItem(), "declared false, carried false");
        assertFalse(AccessoryFixtures.wardCharm().devItem(), "the nine-argument form: not a dev item");
        assertFalse(AccessoryFixtures.healingTome().devItem(), "the ten-argument form: not a dev item");
        assertFalse(new AccessoryDefinition("x", "X", Rarity.UNCOMMON, "echo_shard", AccessorySlotKind.UNIVERSAL, null,
                null, Map.of(AccessoryStat.DEFENSE, 3.0), List.of(), null, List.of()).devItem(),
                "the eleven-argument form: not a dev item");
    }

    /** D1: the mark changes nothing else about the definition (D4: "Nothing else about the six changes"). */
    @Test
    void theMarkIsTheOnlyDifference() {
        AccessoryDefinition marked = charm(true);
        AccessoryDefinition plain = charm(false);
        assertEquals(plain.modifiers(), marked.modifiers());
        assertEquals(plain.slot(), marked.slot());
        assertEquals(plain.rarity(), marked.rarity());
        assertEquals(plain.flavor(), marked.flavor());
    }

    /** D4, SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN: the line's text, pinned so a rewording is a decision. */
    @Test
    void theTooltipLineIsDevItem() {
        assertEquals("Dev item", AccessoryLoreLines.DEV_ITEM_LINE);
    }
}
