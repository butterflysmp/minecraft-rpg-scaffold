package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R6 (the seat's brief of 2026-12-17): vanilla's Silk Touch, Fortune and Efficiency are written onto a tool by ONE call,
 * at the end of {@code ToolItems.applyLore}, after the glint, and the mint, the remint, the upgrade and the in-place
 * refresh all reach {@code applyLore}. Held by a SCAN, because writing an {@code ItemMeta} needs a server. It is
 * UNGUARDABLE, NOT UNGUARDED, that the client then hides vanilla's lines and that a block drops and digs as vanilla's
 * enchantment says: only a boot reads those.
 */
class VanillaToolEnchantWiringSignatureTest {

    private static final Path WEAPON = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon");

    private static List<String> lines(String file) throws IOException {
        return Files.readAllLines(WEAPON.resolve(file), StandardCharsets.UTF_8);
    }

    /** The body of the method whose declaration line contains {@code signature}, to its closing brace at that indent. */
    private static List<String> body(List<String> l, String signature) {
        int start = -1;
        for (int i = 0; i < l.size(); i++) if (l.get(i).contains(signature)) { start = i; break; }
        assertTrue(start >= 0, "not found: " + signature);
        for (int i = start + 1; i < l.size(); i++) if (l.get(i).equals("    }")) return l.subList(start, i + 1);
        throw new AssertionError("no closing brace for " + signature);
    }

    @Test
    void oneCallInApplyLoreAndEveryRenderReachesIt() throws IOException {
        List<String> items = lines("ToolItems.java");
        List<String> apply = body(items, "private static void applyLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters) {");
        assertEquals(1, apply.stream().filter(s -> s.contains("VanillaToolEnchantItems.sync(meta, tool, state, adapters.enchants().all());")).count(),
                "the one call, in applyLore");
        int glint = -1, sync = -1;
        for (int i = 0; i < apply.size(); i++) {
            if (apply.get(i).contains("meta.setEnchantmentGlintOverride(!state.effective().isEmpty());")) glint = i;
            if (apply.get(i).contains("VanillaToolEnchantItems.sync(")) sync = i;
        }
        assertTrue(glint >= 0 && sync > glint, "after the state is read and the glint set: glint " + glint + ", sync " + sync);

        try (Stream<Path> all = Files.walk(Path.of("src", "main", "java"))) {
            long elsewhere = all.filter(p -> p.toString().endsWith(".java")).filter(p -> {
                try {
                    return Files.readString(p, StandardCharsets.UTF_8).contains("VanillaToolEnchantItems.sync(");
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).count();
            assertEquals(1, elsewhere, "no other file writes vanilla's tool enchantments");
        }

        assertTrue(body(items, "public static void refreshLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters) {")
                .stream().anyMatch(s -> s.contains("applyLore(meta, tool, adapters);")), "the in-place refresh renders");
        List<String> remint = body(items, "public static ItemStack remint(ItemStack old, ToolDefinition current, AdapterContext adapters) {");
        int carry = -1, render = -1;
        for (int i = 0; i < remint.size(); i++) {
            if (remint.get(i).contains("GearItems.carryInstanceData(oldMeta, meta,")) carry = i;
            if (remint.get(i).contains("applyLore(meta, current, adapters);")) render = i;
        }
        assertTrue(carry >= 0 && render > carry, "a remint renders AFTER the enchant state is carried: carry " + carry
                + ", render " + render);
        assertTrue(body(items, "public static ItemStack mint(ToolDefinition tool, AdapterContext adapters) {")
                .stream().anyMatch(s -> s.contains("applyLore(meta, tool, adapters);")), "the mint renders");
        assertTrue(body(items, "public static ItemStack upgrade(ItemStack base, ToolDefinition into, AdapterContext adapters) {")
                .stream().anyMatch(s -> s.contains("remint(base, into, adapters);")), "the smithing upgrade remints");
    }
}
