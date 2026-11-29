package io.github.butterflysmp.rpg.paper.health;

import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The part of the Soul Bank scan a unit test can reach (S6, 2026-11-28): {@code desiredModifiers} needs a live
 * {@code Player} and is boot-witnessed (GATE-souls). So its keys, and the lines of its body that carry the rulings, read
 * off the source, as {@link RecoveryModifierItemsTest} reads Recovery's. The broken skip is also held by
 * {@code ArmorDurabilityWiringTest}'s scanner list; the merge with the element's base by {@code SoulsWiringSignatureTest}.
 */
class SoulBankModifierItemsTest {

    private static List<String> code(String file) throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "health",
                        file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    /** The key never collides with a fragment slot's (Soul Vessel, U2), a bare slot, or Mana Bank's key. */
    @Test
    void everyKey_isDisjoint() {
        assertFalse(SoulBankModifierItems.SOURCE_PREFIX.isEmpty());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            String key = SoulBankModifierItems.SOURCE_PREFIX + slot.name();
            assertNotEquals(slot.name(), key);
            for (int f = 0; f < io.github.butterflysmp.rpg.core.build.FragmentSlots.COUNT; f++) {
                assertNotEquals(io.github.butterflysmp.rpg.core.build.FragmentSlots.sourceKey(f), key);
            }
            assertNotEquals(ManaBankModifierItems.SOURCE_PREFIX + slot.name(), key);
        }
    }

    /** WORN, not carried: the four armor slots; a broken piece skipped first; by effect; absent, not zeroed; FLAT. */
    @Test
    void itReadsTheWornPiecesOnly_brokenSkipped_byEffect_flat() throws IOException {
        List<String> c = code("SoulBankModifierItems.java");
        assertTrue(c.size() > 20, "control: the file was read, " + c.size() + " code lines");
        int loop = -1;
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains("for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS) {")) loop = i;
        assertTrue(loop > 0 && c.get(loop + 1).contains(
                "if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;"),
                "the four armor slots, a broken piece skipped on the loop's first line");
        assertEquals(0, c.stream().filter(l -> l.contains("EquipmentSlot.values()")).count(), "never every slot");
        assertTrue(c.stream().anyMatch(l -> l.contains("EnchantEffect.MAX_SOULS);")), "bound by effect");
        assertTrue(c.stream().anyMatch(l -> l.contains("if (bonus > 0) desired.put(SOURCE_PREFIX + slot.name(), bonus);")),
                "absent, not zeroed, and the authored value as it stands: no score term");
        assertEquals(0, c.stream().filter(l -> l.contains("GearScore") || l.contains("score")).count(), "flat");
    }

    /** ONE max-souls reconcile, its first argument Soul Bank's map merged with the fragments' MAX_SOULS (U2). */
    @Test
    void theLoopMergesSoulBankWithTheFragments() throws IOException {
        List<String> c = code("PlayerHealthSystem.java");
        assertEquals(1, c.stream().filter(l -> l.contains(
                "AccessoryContributions.merged(SoulBankModifierItems.desiredModifiers(player, keys, enchants),")).count());
        int i = -1;
        for (int n = 0; n < c.size(); n++) if (c.get(n).contains("SoulBankModifierItems.desiredModifiers(")) i = n;
        assertTrue(c.get(i + 1).contains("fromFragments.sources(AccessoryStat.MAX_SOULS)),"),
                "merged into the one call, beside the fragments: " + c.get(i + 1));
        assertEquals(0, c.stream().filter(l -> l.contains("elementBaseSources")).count(), "U2: no element base");
    }
}
