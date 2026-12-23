package io.github.butterflysmp.rpg.paper.content;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W1 (2026-11-23): a weapon-specific enchant's {@code weapon:} must name a LOADED weapon, so {@code RpgPlugin} loads the
 * weapons BEFORE the enchants and hands the loader the registry's lookup. Read off the source, because the enable cannot
 * run in a unit test: with the order reversed, {@code weapons} is still null when the lookup is first called, and the
 * first file declaring {@code weapon:} would throw inside the loader's catch, be skipped, and warn, on every boot.
 */
class EnchantLoadOrderTest {

    @Test
    void theWeaponsLoadBeforeTheEnchantsAndTheLoaderAsksTheWeaponRegistry() throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        // RESTATED 2026-12-21 (the Summoner lore piece): the resolving form; was "this.weapons = new WeaponLoader(getLogger(),
        // id -> summonDefs.find(id).isPresent())" (X10).
        int weapons = src.indexOf("this.weapons = WeaponLoader.resolving(getLogger(), id -> summonDefs.find(id))");
        int enchants = src.indexOf("this.enchants = EnchantLoader.withWeapons(getLogger()");
        assertTrue(weapons > 0, "the weapon load is not found");
        assertTrue(enchants > 0, "the enchant load is not found");
        assertTrue(weapons < enchants, "the weapons must load first: " + weapons + " / " + enchants);
        assertEquals(1, count(src, "EnchantLoader.withWeapons("), "exactly one enchant load in the enable");
        assertEquals(0, count(src, "new EnchantLoader("), "and no loader that cannot see the weapons (D1)");
        assertTrue(src.contains("EnchantLoader.withWeapons(getLogger(), id -> elements.find(id).isPresent(), weapons::find, devServer)"),
                "the loader is handed the weapon registry itself (D1)");
    }

    /**
     * R3 (the seat's brief of 2026-12-17): a first-column TOOL enchant names loaded tools, so the TOOLS load before the
     * enchants too, and the loader is handed them. With the order reversed, {@code tools} is null at the first tool id and
     * Silk Touch and Fortune are skipped with a warning on every boot.
     */
    @Test
    void theToolsLoadBeforeTheEnchantsAndTheLoaderAsksTheToolRegistry() throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        int tools = src.indexOf("this.tools = new ToolLoader(getLogger()).loadAll(new File(contentDir, \"tools\"));");
        int enchants = src.indexOf("this.enchants = EnchantLoader.withWeapons(getLogger()");
        assertTrue(tools > 0, "the tool load is not found");
        assertTrue(tools < enchants, "the tools must load first: " + tools + " / " + enchants);
        assertEquals(1, count(src, "this.tools = new ToolLoader("), "exactly one tool load in the enable");
        assertTrue(src.contains("devServer)\n                .withTools(id -> tools.find(id).isPresent())\n"
                + "                .loadAll(new File(contentDir, \"enchants\"));"), "the loader is handed the tool registry");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + 1)) n++;
        return n;
    }
}
