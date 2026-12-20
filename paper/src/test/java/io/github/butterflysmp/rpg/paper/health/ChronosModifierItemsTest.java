package io.github.butterflysmp.rpg.paper.health;

import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The part of the Chronos scan a unit test can reach (T2, 2026-11-28): {@code desiredModifiers} needs a live
 * {@code Player} and is boot-witnessed (GATE-recovery-chronos CH2 to CH8). So its slots and the lines of its body that
 * carry the rulings, read off the source, and its ONE reconcile in the loop.
 */
class ChronosModifierItemsTest {

    private static List<String> code(String... path) throws IOException {
        return Files.readAllLines(Path.of("src/main/java/io/github/butterflysmp/rpg/paper", path), StandardCharsets.UTF_8)
                .stream().filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList();
    }

    @Test
    void theChestOnly_brokenSkippedFirst_byEffect() throws IOException {
        assertEquals(List.of(EquipmentSlot.CHEST), ChronosModifierItems.SLOTS, "CC'S CALL: the chest slot only");
        List<String> c = code("health", "ChronosModifierItems.java");
        assertTrue(c.size() > 20, "control: the file was read");
        int loop = -1;
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains("for (EquipmentSlot slot : SLOTS) {")) loop = i;
        assertTrue(loop > 0 && c.get(loop + 1).contains(
                        "if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;"),
                "D3': a broken chestplate gives nothing, the loop's first line");
        assertTrue(c.stream().anyMatch(l -> l.contains("EnchantEffect.COOLDOWN_REDUCTION);")), "bound by effect");
        assertTrue(c.stream().anyMatch(l -> l.contains("if (percent > 0) desired.put(SOURCE_PREFIX + slot.name(), percent);")),
                "absent, not zeroed");
        assertEquals(0, c.stream().filter(l -> l.contains("EquipmentSlot.values()") || l.contains("ARMOR_SLOTS")).count(),
                "never every slot, never the four");
    }

    /** T2: ONE reconcile, in the loop, fed by the scan, read once a pass. */
    @Test
    void oneReconcileInTheLoop() throws IOException {
        List<String> c = code("health", "PlayerHealthSystem.java");
        assertEquals(1, c.stream().filter(l -> l.contains(
                "stats.reconcileCooldownReductionModifiers(id, ChronosModifierItems.desiredModifiers(player, keys, enchants));"))
                .count());
        assertEquals(1, c.stream().filter(l -> l.contains("ChronosModifierItems.desiredModifiers(")).count());
    }

    /** T4: the stone names the kind by the SLOT; /rpg cast by the slot the id is equipped in, else OTHER. Never by id. */
    @Test
    void theKindIsTheSlots() throws IOException {
        List<String> stone = code("build", "StoneCaster.java");
        // RESTATED 2026-12-20 (Shatter Step, update 6 piece two): the stone now names the slot's kind TWICE, for the ordinary
        // cast and for Second Step's repeat recast (AbilityService.recastRepeat); before it, once. A source pin: it cannot see
        // a guard placed in front of either call.
        assertEquals(2, stone.stream().filter(l -> l.contains(
                "io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ofSlot(slot)")).count());
        List<String> cmd = code("command", "RpgCommand.java");
        assertEquals(1, cmd.stream().filter(l -> l.contains(".flatMap(loadout -> loadout.slotOf(abilityId))")).count());
        assertEquals(1, cmd.stream().filter(l -> l.contains(
                ".orElse(io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.OTHER));")).count());
    }

    /** T3: the percent is frozen on the snapshot, at the press, from the stat. */
    @Test
    void theSnapshotCarriesTheStat() throws IOException {
        List<String> c = code("adapter", "BukkitCombatant.java");
        assertEquals(1, c.stream().filter(l -> l.contains("stats.cooldownReductionValue(entity.getUniqueId()),")).count());
    }
}
