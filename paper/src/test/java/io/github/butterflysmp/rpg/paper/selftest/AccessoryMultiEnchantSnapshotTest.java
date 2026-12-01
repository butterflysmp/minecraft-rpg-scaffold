package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Gate row 4's witness (the seat's brief of 2026-11-30): a STAGE line's {@code stored=} names EVERY declared enchant of an
 * enchantable accessory with its stored level, in column order, so "both back, levels kept" is read off the server.
 */
class AccessoryMultiEnchantSnapshotTest {

    @Test
    void m7_theStoredNameShowsEveryDeclaredEnchant_andOneEnchantKeepsTheMergedGatesFormat() {
        assertEquals("mana_necklace(mana_bank=3,mana_battery=0)",
                SelfTestSnapshot.enchantedName("mana_necklace", List.of("mana_bank", "mana_battery"), List.of(3, 0)));
        assertEquals("mana_necklace(mana_bank=3)", SelfTestSnapshot.enchantedName("mana_necklace", List.of("mana_bank"), List.of(3)));
        assertEquals("mana_necklace(mana_bank=3)", SelfTestSnapshot.enchantedName("mana_necklace", "mana_bank", 3),
                "the three-argument form the merged gate's unit row pins is unchanged");
        // Mutation: the joiner prints only the first id -> the first row reddens.
    }
}
