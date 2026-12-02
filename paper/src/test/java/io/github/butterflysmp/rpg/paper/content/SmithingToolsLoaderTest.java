package io.github.butterflysmp.rpg.paper.content;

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
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3 (the seat's brief of 2026-12-02; Ben: "3. yes"): NETHERITE TOOLS AT THE SMITHING TABLE, by the ONE upgrade mechanism
 * the Netherite Sword uses (RULING: not a second copy). The loader now takes a row whose base and result are both tools
 * as it takes one whose base and result are both weapons; a row mixing the two kinds is refused by name, since its result
 * would be minted from the other kind's item.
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

    /** The shipped file, against the shipped registries: the sword's row first and unchanged, then the four tool rows. */
    @Test
    void theShippedFileDeclaresTheSwordAndTheFourTools() {
        Logger quiet = Logger.getAnonymousLogger();
        quiet.setUseParentHandlers(false);
        WeaponRegistry weapons = new WeaponLoader(quiet).loadAll(content("weapons"));
        ToolRegistry tools = new ToolLoader(quiet).loadAll(content("tools"));
        SmithingUpgrades u = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                name -> true).load(content("smithing.yml"));
        assertEquals(List.of(
                new SmithingUpgrades.Upgrade("diamond_sword", T, I, "netherite_sword"),
                new SmithingUpgrades.Upgrade("diamond_pickaxe", T, I, "netherite_pickaxe"),
                new SmithingUpgrades.Upgrade("diamond_axe", T, I, "netherite_axe"),
                new SmithingUpgrades.Upgrade("diamond_shovel", T, I, "netherite_shovel"),
                new SmithingUpgrades.Upgrade("diamond_hoe", T, I, "netherite_hoe")), u.all());
        assertEquals(List.of("INFO Loaded smithing: 5 upgrades [diamond_sword + " + T + " + " + I + " -> netherite_sword, "
                + "diamond_pickaxe + " + T + " + " + I + " -> netherite_pickaxe, "
                + "diamond_axe + " + T + " + " + I + " -> netherite_axe, "
                + "diamond_shovel + " + T + " + " + I + " -> netherite_shovel, "
                + "diamond_hoe + " + T + " + " + I + " -> netherite_hoe]"), lines, "no Refusing line");
    }

    private SmithingUpgrades load(String yaml) throws IOException {
        Path file = dir.resolve("smithing.yml");
        Files.writeString(file, yaml, StandardCharsets.UTF_8);
        return new SmithingLoader(log, Set.of("diamond_sword", "netherite_sword")::contains,
                Set.of("diamond_pickaxe", "netherite_pickaxe")::contains, Set.of(T, I)::contains).load(file.toFile());
    }

    @Test
    void aRowMixingAWeaponAndAToolIsRefusedByName_andTheRestLoad() throws IOException {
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
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                """);
        assertEquals(List.of(new SmithingUpgrades.Upgrade("diamond_pickaxe", T, I, "netherite_pickaxe")), u.all(), text());
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'diamond_pickaxe' is a tool but result 'netherite_sword'"
                + " is a weapon"), text());
        assertTrue(text().contains("Refusing smithing upgrade 2: base 'diamond_sword' is a weapon but result 'netherite_pickaxe'"
                + " is a tool"), text());
        // Mutation: drop the kind-agreement arm -> rows 1 and 2 load -> reddens.
    }

    @Test
    void aRowNamingNeitherKindIsRefusedNamingBoth() throws IOException {
        SmithingUpgrades u = load("""
                upgrades:
                  - base: diamond_helmet
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_pickaxe
                  - base: diamond_pickaxe
                    template: netherite_upgrade_smithing_template
                    addition: netherite_ingot
                    result: netherite_helmet
                """);
        assertEquals(0, u.size(), text());
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'diamond_helmet' is not a weapon or a tool"), text());
        assertTrue(text().contains("Refusing smithing upgrade 2: result 'netherite_helmet' is not a weapon or a tool"), text());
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
        assertTrue(text().contains("Refusing smithing upgrade 1: base 'diamond_pickaxe' is not a weapon or a tool"), text());
    }
}
