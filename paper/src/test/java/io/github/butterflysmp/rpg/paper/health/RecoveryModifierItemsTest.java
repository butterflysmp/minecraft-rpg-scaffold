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
 * The part of the Recovery scan a unit test can reach (R2, 2026-11-28): {@code desiredModifiers} needs a live
 * {@code Player} and is boot-witnessed (GATE-recovery-chronos RC2 to RC6). So its keys, and the lines of its body that carry
 * the rulings, read off the source, as {@link ManaBatteryModifierItemsTest} reads Mana Battery's.
 *
 * <p>The prefix guards a LIVE collision: the {@code health_regen_boost_TEMP} fixture feeds the same target, and the two
 * maps are merged into one reconcile, so equal keys would keep only one.
 */
class RecoveryModifierItemsTest {

    private static List<String> code() throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "health",
                        "RecoveryModifierItems.java"), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    @Test
    void everyKey_isDisjointFromTheFixturesAndFromABareSlot() {
        assertFalse(RecoveryModifierItems.SOURCE_PREFIX.isEmpty());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            String key = RecoveryModifierItems.SOURCE_PREFIX + slot.name();
            assertNotEquals(slot.name(), key);
            assertNotEquals(HealthRegenModifierItems.SOURCE_PREFIX + slot.name(), key, "the TEMP fixture shares the target");
            assertNotEquals(ManaBatteryModifierItems.SOURCE_PREFIX + slot.name(), key);
        }
        // Mutation: SOURCE_PREFIX = HealthRegenModifierItems.SOURCE_PREFIX -> reddens.
    }

    /** WORN, not carried: the four armor slots, never every slot; by effect; gated on boosts; the leather set's conversion. */
    @Test
    void itReadsTheWornPiecesOnly_byEffect_gatedOnBoosts_throughTheOneConversion() throws IOException {
        List<String> c = code();
        assertTrue(c.size() > 20, "control: the file was read, " + c.size() + " code lines");
        assertEquals(1, c.stream().filter(l -> l.contains("for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS) {"))
                .count(), "the four armor slots: a piece in his inventory or hand is never read");
        assertEquals(0, c.stream().filter(l -> l.contains("EquipmentSlot.values()")).count(), "never every slot");
        assertTrue(c.stream().anyMatch(l -> l.contains("EnchantEffect.HEALTH_REGEN);")), "bound by effect");
        assertTrue(c.stream().anyMatch(l -> l.contains("if (HealthRegen.boosts(contribution)) {")), "absent, not zeroed");
        // R3: authored per FIVE SECONDS, converted by the leather set's own conversion BEFORE the one seam a health-regen
        // bonus becomes a modifier. G3 (the seat, 2026-11-30): that expression now lives in the ONE function armor and the
        // accessory share (WearerStatEnchants), and this scan writes what it returns; ClumpOfGoldPaperTest.g3_* executes it.
        assertTrue(c.stream().anyMatch(l -> l.contains("desired.put(SOURCE_PREFIX + slot.name(), contribution);")),
                "the shared function's value, written as is");
        String shared = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/weapon/WearerStatEnchants.java"));
        assertTrue(shared.contains("HealthRegen.perSecondFromPerFiveSeconds(bonus))"), "the one conversion, then the one seam");
    }
}
