package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3 (the seat's brief of 2026-12-02; Ben: "3. yes") and RULING A (its addendum 1): NETHERITE TOOLS AND ARMOR AT THE
 * SMITHING TABLE, by the ONE upgrade mechanism the Netherite Sword uses. A row's base and result must be the same kind, and
 * for armor the same slot, since the result is minted from the base's item; any other row is refused by name.
 */
class SmithingToolsLoaderTest {

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();
    private Logger log;

    private static final String T = "netherite_upgrade_smithing_template";
    private static final String I = "netherite_ingot";

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("SmithingToolsLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private String text() { return String.join("\n", lines); }

    /** The shipped armor registry's slot lookup, as RpgPlugin passes it. */
    static Function<String, Optional<String>> armorSlots(ArmorRegistry armor) {
        return id -> armor.find(id).map(a -> a.slot().name().toLowerCase(Locale.ROOT));
    }

    /** The shipped file, against the shipped registries: the sword's row first and unchanged, then the tools, then armor. */
    @Test
    void theShippedFileDeclaresTheSwordTheFourToolsAndTheFourArmorPieces() {
        Logger quiet = Logger.getAnonymousLogger();
        quiet.setUseParentHandlers(false);
        WeaponRegistry weapons = new WeaponLoader(quiet).loadAll(content("weapons"));
        ToolRegistry tools = new ToolLoader(quiet).loadAll(content("tools"));
        ArmorRegistry armor = new ArmorLoader(quiet).loadAll(content("armor"));
        SmithingUpgrades u = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                armorSlots(armor), name -> true).load(content("smithing.yml"));
        // 2026-12-14: + the spear, second, as smithing.yml lists it (RESTATED: 9 -> 10 rows).
        List<String> results = List.of("sword", "spear", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings",
                "boots");
        List<SmithingUpgrades.Upgrade> expected = new ArrayList<>();
        StringBuilder named = new StringBuilder();
        for (String r : results) {
            expected.add(new SmithingUpgrades.Upgrade("diamond_" + r, T, I, "netherite_" + r));
            if (!named.isEmpty()) named.append(", ");
            named.append("diamond_").append(r).append(" + ").append(T).append(" + ").append(I).append(" -> netherite_").append(r);
        }
        assertEquals(expected, u.all());
        assertEquals(List.of("INFO Loaded smithing: 10 upgrades [" + named + "]"), lines, "no Refusing line");
    }

    private SmithingUpgrades load(String yaml) throws IOException {
        Path file = dir.resolve("smithing.yml");
        Files.writeString(file, yaml, StandardCharsets.UTF_8);
        Map<String, String> slots = Map.of("diamond_helmet", "head", "netherite_helmet", "head",
                "diamond_chestplate", "chest", "netherite_chestplate", "chest");
        return new SmithingLoader(log, Set.of("diamond_sword", "netherite_sword")::contains,
                Set.of("diamond_pickaxe", "netherite_pickaxe")::contains, id -> Optional.ofNullable(slots.get(id)),
                Set.of(T, I)::contains).load(file.toFile());
    }

    @Test
    void aRowMixingKindsOrArmorSlotsIsRefusedByName_andTheRestLoad() throws IOException {
        SmithingUpgrades u = load("""
                upgrades:
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_sword
                  - base: diamond_sword
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                  - base: diamond_helmet
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_chestplate
                  - base: diamond_chestplate
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                  - base: diamond_helmet
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_helmet
                """);
        assertEquals(List.of(new SmithingUpgrades.Upgrade("diamond_pickaxe", T, I, "netherite_pickaxe"),
                new SmithingUpgrades.Upgrade("diamond_helmet", T, I, "netherite_helmet")), u.all(), text());
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'diamond_pickaxe' is a tool but result 'netherite_sword'"
                + " is a weapon"), text());
        assertTrue(text().contains("Refusing smithing upgrade 2: base 'diamond_sword' is a weapon but result 'netherite_pickaxe'"
                + " is a tool"), text());
        assertTrue(text().contains("Refusing smithing upgrade 3: base 'diamond_helmet' is an armor piece (head) but result"
                + " 'netherite_chestplate' is an armor piece (chest)"), text());
        assertTrue(text().contains("Refusing smithing upgrade 4: base 'diamond_chestplate' is an armor piece (chest) but result"
                + " 'netherite_pickaxe' is a tool"), text());
        // Mutation: drop the kind-agreement arm -> rows 1 to 4 load -> reddens.
        // Mutation: an armor piece's kind without its slot -> row 3 loads -> reddens.
    }

    @Test
    void aRowNamingNoKindIsRefusedNamingAllThree() throws IOException {
        SmithingUpgrades u = load("""
                upgrades:
                  - base: shield
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_shield
                """);
        assertEquals(0, u.size(), text());
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'shield' is not a weapon, a tool or an armor piece"), text());
        assertTrue(text().contains("Refusing smithing upgrade 2: result 'netherite_shield' is not a weapon, a tool or an armor"
                + " piece"), text());
    }

    /** The three-argument form (weapons only) refuses a tool row by name rather than loading it as something else. */
    @Test
    void theWeaponsOnlyFormRefusesAToolRow() throws IOException {
        Path file = dir.resolve("smithing.yml");
        Files.writeString(file, """
                upgrades:
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                """, StandardCharsets.UTF_8);
        SmithingUpgrades u = new SmithingLoader(log, Set.of("diamond_sword")::contains, Set.of(T, I)::contains)
                .load(file.toFile());
        assertEquals(0, u.size());
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'diamond_pickaxe' is not a weapon, a tool or an armor piece"),
                text());
    }
}
