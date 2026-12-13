package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold), the core half (the seat's G1, G3, G4, 2026-11-30). */
class ClumpOfGoldCoreTest {

    private static final List<AccessoryEnchant> CLUMP = List.of(new AccessoryEnchant("one_of_us", 1),
            new AccessoryEnchant("growth", 0), new AccessoryEnchant("recovery", 0));

    @Test
    void g1_exactlyOneOfUsIsAnAccessoryBehaviour_aDeclaredPropertyOfTheEffect() {
        EnumSet<EnchantEffect> behaviours = EnumSet.noneOf(EnchantEffect.class);
        for (EnchantEffect e : EnchantEffect.values()) if (e.accessoryBehaviour()) behaviours.add(e);
        // 2026-12-01 (the seat's T1 and T2): the Healing Tome's four join One of Us, Radiant Pulse and its three modifiers.
        assertEquals(EnumSet.of(EnchantEffect.ONE_OF_US, EnchantEffect.RADIANT_PULSE, EnchantEffect.PULSAR,
                EnchantEffect.OVERFLOW, EnchantEffect.REFUND, EnchantEffect.BLINK, EnchantEffect.MIRAGE, EnchantEffect.BLINK_RANGE),
                behaviours, "and (B1) Blink and its two modifiers");
        assertNull(EnchantEffect.ONE_OF_US.wearerStat(), "a behaviour, not a stat");
        assertTrue(EnchantEffect.ONE_OF_US.onAccessory());
        assertFalse(EnchantEffect.DEFENSE.onAccessory(), "control: a non-stat, non-behaviour effect stays refused");
        // Mutation: ONE_OF_US declared with accessoryBehaviour false -> reddens.
    }

    @Test
    void g3_growthAndRecoveryAreWearerStats() {
        assertSame(AccessoryStat.MAX_HEALTH, EnchantEffect.MAX_HEALTH.wearerStat());
        assertSame(AccessoryStat.HEALTH_REGEN, EnchantEffect.HEALTH_REGEN.wearerStat());
    }

    @Test
    void g4_theClumpsShape_rawGold_universal_threeColumns_onlyTheFirstStarts() {
        AccessoryDefinition c = new AccessoryDefinition("clump_of_gold", "Clump of Gold", Rarity.COMMON, "raw_gold",
                AccessorySlotKind.UNIVERSAL, null, null, Map.of(), List.of(), CLUMP);
        assertEquals("raw_gold", c.material());
        EnchantState minted = GuaranteedEnchant.minted(c.enchants());
        assertEquals(1, minted.activeLevel("one_of_us"));
        assertEquals(0, minted.activeLevel("growth"));
        assertEquals(0, minted.activeLevel("recovery"));
        assertEquals(3, minted.slots().size(), "three columns");
    }
}
