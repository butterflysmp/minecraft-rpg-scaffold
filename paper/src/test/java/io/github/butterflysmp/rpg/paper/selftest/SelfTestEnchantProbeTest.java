package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PROBE_ENCHANTS (GATE-third-update, the seat's G11, 2026-12-18): the one read-only probe this gate adds. Its grammar, its
 * line whole, and that the driver only reads (no write call in its body). It runs only inside {@code /rpg selftest}, which
 * {@code SelfTestGuard} refuses off the dev server ({@code SelfTestGuardTest} holds that).
 */
class SelfTestEnchantProbeTest {

    @Test
    void theArgument_heldOrASlotFrom0To40_andNothingElse() {
        assertEquals(Optional.of(SelfTestEnchantProbe.HELD), SelfTestEnchantProbe.parseSlot("held"));
        assertEquals(Optional.of(0), SelfTestEnchantProbe.parseSlot("0"));
        assertEquals(Optional.of(37), SelfTestEnchantProbe.parseSlot(" 37 "));
        assertEquals(Optional.of(40), SelfTestEnchantProbe.parseSlot("40"));
        for (String bad : List.of("", "41", "-1", "99", "held 1", "x", "1.0", "100")) {
            assertEquals(Optional.empty(), SelfTestEnchantProbe.parseSlot(bad), bad);
        }
    }

    @Test
    void theLoaderRefusesABadArgumentByName() {
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.PROBE_ENCHANTS, "held"));
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.PROBE_ENCHANTS, "40"));
        assertEquals(Optional.of("probe_enchants takes held or an inventory slot, 0 to 40, got '41'"),
                SelfTestStaging.refusal(Scenario.Verb.PROBE_ENCHANTS, "41"));
    }

    @Test
    void theLine_whole_enchantmentsSortedByKey() {
        Map<String, Integer> unsorted = new LinkedHashMap<>();
        unsorted.put("unbreaking", 2);
        unsorted.put("efficiency", 3);
        assertEquals("ENCHANTS slot=held:4 item=iron_pickaxe material=IRON_PICKAXE gear=none vanilla=efficiency:3,unbreaking:2"
                        + " damage=100 hide_enchants=false",
                SelfTestEnchantProbe.line("held:4", "iron_pickaxe", "IRON_PICKAXE", "none", unsorted, 100, false));
        assertEquals("ENCHANTS slot=40 item=shield material=SHIELD gear=shield:shield vanilla=none damage=0 hide_enchants=false",
                SelfTestEnchantProbe.line("40", "shield", "SHIELD", "shield:shield", Map.of(), 0, false));
        assertEquals("ENCHANTS slot=held:0 item=iron_pickaxe material=IRON_PICKAXE gear=tool:iron_pickaxe vanilla=silk_touch:1"
                        + " damage=0 hide_enchants=true",
                SelfTestEnchantProbe.line("held:0", "iron_pickaxe", "IRON_PICKAXE", "tool:iron_pickaxe", Map.of("silk_touch", 1),
                        0, true));
    }

    /** READ-ONLY, held by the source: the driver's body calls no setter, no setItem, no editMeta, no add or remove. */
    @Test
    void theDriverOnlyReads() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "selftest",
                "SelfTestDrivers.java"), StandardCharsets.UTF_8).replace("\r", "");
        int from = src.indexOf("    private Optional<String> probeEnchants(Player p, String arg) {");
        assertTrue(from > 0, "the driver is where this test reads it");
        int to = src.indexOf("\n    }\n", from);
        String body = src.substring(from, to);
        assertTrue(body.contains("run.log(SelfTestEnchantProbe.line("), "control: the body read is the driver's");
        for (String write : List.of("setItem", "editMeta", "setItemMeta", "addEnchant", "removeEnchant", "addItemFlags",
                "removeItemFlags", ".set(", ".remove(", "setDamage", "setAmount")) {
            assertFalse(body.contains(write), "the probe writes: " + write);
        }
        assertTrue(src.contains("case PROBE_ENCHANTS -> probeEnchants(p, a);"), "the verb reaches this driver");
    }
}
