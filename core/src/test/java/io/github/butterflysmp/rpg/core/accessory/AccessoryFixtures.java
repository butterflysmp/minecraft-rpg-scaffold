package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

import java.util.List;
import java.util.Map;

/** Definitions the accessory tests share. Not a test class. */
final class AccessoryFixtures {

    private AccessoryFixtures() {}

    /** An accessory ({@code slot: accessory}). Named {@code universal} until the Artifact rename of 2026-12-20. */
    static AccessoryDefinition accessory(String id, Map<AccessoryStat, Double> modifiers) {
        return new AccessoryDefinition(id, "Test " + id, Rarity.UNCOMMON, "echo_shard",
                AccessorySlotKind.ACCESSORY, null, null, modifiers, List.of());
    }

    static AccessoryDefinition classItem(String id, AccessoryType type, Map<AccessoryStat, Double> modifiers) {
        return new AccessoryDefinition(id, "Test " + id, Rarity.RARE, "shulker_shell",
                AccessorySlotKind.ARTIFACT, type.weaponClass(), type, modifiers, List.of());
    }

    static AccessoryDefinition wardCharm() {
        return accessory("ward_charm", Map.of(AccessoryStat.DEFENSE, 3.0));
    }

    static AccessoryDefinition fletchersQuiver() {
        return classItem("fletchers_quiver", AccessoryType.QUIVER, Map.of(
                AccessoryStat.CLASS_DAMAGE, 3.0,
                AccessoryStat.CRIT_CHANCE, 0.05,
                AccessoryStat.HEALTH_REGEN, -0.04));
    }

    static AccessoryDefinition sagesScroll() {
        return classItem("sages_scroll", AccessoryType.SCROLL, Map.of(
                AccessoryStat.CLASS_DAMAGE, 3.0,
                AccessoryStat.MAX_MANA, 20.0,
                AccessoryStat.CRIT_CHANCE, -0.03));
    }

    /**
     * The Healing Tome as shipped since 2026-12-01 (healing_tome.yml, the seat's T6): no modifiers, no behaviour block, and
     * four enchants in column order, Radiant Pulse ACTIVE at I and three LOCKED.
     */
    static AccessoryDefinition healingTome() {
        return new AccessoryDefinition("healing_tome", "Healing Tome", Rarity.RARE, "book", AccessorySlotKind.ARTIFACT,
                WeaponClass.MAGE, AccessoryType.TOME, Map.of(), List.of(), List.of(
                        new AccessoryEnchant("radiant_pulse", 1), new AccessoryEnchant("pulsar", 0),
                        new AccessoryEnchant("overflow", 0), new AccessoryEnchant("refund", 0)));
    }

    /**
     * The Blink Tome as shipped since 2026-12-01 (blink_tome.yml, the seat's B7): no modifiers, no behaviour block, and three
     * enchants in column order, Blink ACTIVE at I and Mirage and Displacement LOCKED.
     */
    static AccessoryDefinition blinkTome() {
        return new AccessoryDefinition("blink_tome", "Blink Tome", Rarity.RARE, "book", AccessorySlotKind.ARTIFACT,
                WeaponClass.MAGE, AccessoryType.TOME, Map.of(), List.of(), List.of(new AccessoryEnchant("blink", 1),
                        new AccessoryEnchant("mirage", 0), new AccessoryEnchant("blink_range", 0)));
    }

    static WeaponClass ranger() {
        return WeaponClass.RANGER;
    }
}
