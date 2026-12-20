package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaLooting;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LOOTING ON THE ITEM (the seat's brief of 2026-12-20, L3 and L4): the render carries vanilla's looting at the level our
 * state decides. The decision is core's {@code CarriedVanillaLootingTest}; here, the sources this weapon hands it (off
 * the SHIPPED files), and the call site and flag handling, read off the source with comments removed (they need a server).
 */
class VanillaLootingWiringSignatureTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static String code(String file) throws IOException {
        return Files.readString(MAIN.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static int level(WeaponDefinition w, EnchantState state, Collection<EnchantDefinition> all) {
        return CarriedVanillaLooting.level(VanillaLootingItems.sources(w, state, all));
    }

    private static EnchantState looting(int level, boolean active) {
        EnchantState s = EnchantState.empty().addCandidate(0, "looting").withLevel(0, 0, level);
        return active ? s.withActive(0, 0) : s;
    }

    @Test
    void eachWeaponClassCarriesItsActiveLevel() {
        var weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), e -> true, weapons::find, false)
                .loadAll(CONTENT.resolve("enchants").toFile());
        Collection<EnchantDefinition> all = enchants.all();
        for (String id : java.util.List.of("iron_sword", "boltor", "flint_staff", "bone_whistle")) {   // one of each class
            WeaponDefinition w = weapons.find(id).orElseThrow();
            for (int lvl = 1; lvl <= 3; lvl++) assertEquals(lvl, level(w, looting(lvl, true), all), id + " at " + lvl);
            assertEquals(0, level(w, looting(3, false), all), id + ": a Looting not active carries none");
            assertEquals(0, level(w, EnchantState.empty(), all), id + ": no Looting carries none");
        }
    }

    /**
     * A Looting whose class list leaves a class out carries nothing on that class's weapon (reached only through
     * {@code /rpg enchant}, since the roll never offers it there). No shipped file leaves a weapon class out, so this one
     * is authored here; the CONTROL is the same file on a class it names.
     */
    @Test
    void aClassTheListLeavesOutCarriesNone(@org.junit.jupiter.api.io.TempDir Path dir) throws IOException {
        var weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        Files.writeString(dir.resolve("looting.yml"), "display_name: \"Looting\"\nmax_level: 3\neffect: looting\n"
                + "class: [melee, ranger]\nvalue_by_level: [1, 2, 3]\n");
        Collection<EnchantDefinition> all = new EnchantLoader(quiet()).loadAll(dir.toFile()).all();
        assertEquals(1, all.size(), "CONTROL: the authored file loaded");
        assertEquals(0, level(weapons.find("flint_staff").orElseThrow(), looting(3, true), all), "a mage weapon");
        assertEquals(3, level(weapons.find("iron_sword").orElseThrow(), looting(3, true), all), "CONTROL: a melee weapon");
    }

    @Test
    void theRenderCallsItAfterTheLunge() throws IOException {
        String items = code("WeaponItems.java");
        int lunge = items.indexOf("VanillaLungeItems.sync(meta, weapon, state, adapters.enchants().all());");
        int looting = items.indexOf("VanillaLootingItems.sync(meta, weapon, state, adapters.enchants().all());");
        assertTrue(lunge > 0 && looting > lunge, lunge + " " + looting);
        assertEquals(looting, items.lastIndexOf("VanillaLootingItems.sync("), "called once");
    }

    @Test
    void theFlagIsSharedWithTheLunge() throws IOException {
        String sync = code("VanillaLootingItems.java");
        assertTrue(sync.contains("meta.addEnchant(Enchantment.LOOTING, level, true);\n            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);"));
        assertTrue(sync.contains("meta.removeEnchant(Enchantment.LOOTING);\n            if (!meta.hasEnchant(Enchantment.LUNGE)) meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);"));
    }
}
