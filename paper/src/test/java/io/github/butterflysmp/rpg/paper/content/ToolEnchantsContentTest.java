package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SILK TOUCH, FORTUNE AND EFFICIENCY (the seat's brief of 2026-12-17, R2, R4, R6, and its amendment 1), on the SHIPPED
 * content, loaded as the server loads it (tools and weapons first, the loader handed both). R4's lists are held against
 * {@link ToolKind}, so the next tool cannot be forgotten silently: every digging tool is named by both first-column
 * enchants, shears by neither, and nothing that is not a tool by either.
 */
class ToolEnchantsContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("ToolEnchantsContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private static ToolRegistry tools() {
        return new ToolLoader(capturing(new ArrayList<>())).loadAll(CONTENT.resolve("tools").toFile());
    }

    /** The shipped roster as the server loads it; the warnings it printed go into {@code warnings}. */
    private static EnchantRegistry shipped(List<String> warnings) {
        ToolRegistry tools = tools();
        io.github.butterflysmp.rpg.core.weapon.WeaponRegistry weapons = new WeaponLoader(capturing(new ArrayList<>()))
                .loadAll(CONTENT.resolve("weapons").toFile());
        return EnchantLoader.withWeapons(capturing(warnings),
                        Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains, weapons::find, false)
                .withTools(id -> tools.find(id).isPresent())
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    @Test
    void theThreeLoadAsTheBriefSaysWithNoWarning() {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = shipped(warnings);
        assertTrue(warnings.stream().noneMatch(w -> w.contains("Skipping malformed") || w.contains("were skipped")),
                warnings.toString());

        EnchantDefinition silk = r.find("silk_touch").orElseThrow();
        assertEquals("Silk Touch", silk.displayName());
        assertEquals(EnchantEffect.SILK_TOUCH, silk.effect());
        assertEquals(GearClass.TOOL, silk.gearClass());
        assertEquals(1, silk.maxLevel());
        assertTrue(silk.isWeaponSpecific(), "first column");

        EnchantDefinition fortune = r.find("fortune").orElseThrow();
        assertEquals("Fortune", fortune.displayName());
        assertEquals(EnchantEffect.FORTUNE, fortune.effect());
        assertEquals(GearClass.TOOL, fortune.gearClass());
        assertEquals(3, fortune.maxLevel());
        // RESTATED 2026-12-21 (Smelting Touch, update 7; Ben: "Also move fortune to common enchant pool"): Fortune was a
        // first-column enchant; it is now a Common one, restricted to the digging tools by requires: mining_loot.
        assertFalse(fortune.isWeaponSpecific(), "a Common-column enchant since 2026-12-21");
        assertFalse(fortune.isUnique());
        assertEquals(EnchantRoll.Requires.MINING_LOOT, fortune.requires());

        EnchantDefinition efficiency = r.find("efficiency").orElseThrow();
        assertEquals("Efficiency", efficiency.displayName());
        assertEquals(EnchantEffect.EFFICIENCY, efficiency.effect());
        assertEquals(GearClass.TOOL, efficiency.gearClass());
        assertEquals(3, efficiency.maxLevel(), "the seat's amendment 1: our cap stays 3");
        assertFalse(efficiency.isWeaponSpecific(), "a normal-column enchant");
        assertFalse(efficiency.isUnique());

        for (EnchantDefinition d : List.of(silk, fortune, efficiency)) {
            assertTrue(d.abilityDescription().isEmpty(), d.id() + ": no authored prose");
        }
    }

    @Test
    void r4TheFirstColumnNamesEveryDiggingToolAndNoShearsAndNothingElse() {
        ToolRegistry tools = tools();
        Set<String> digging = new TreeSet<>();
        Set<String> notDigging = new TreeSet<>();
        for (ToolDefinition t : tools.all()) (t.kind() == ToolKind.SHEARS ? notDigging : digging).add(t.id());
        assertEquals(28, digging.size(), "four digging kinds x seven tiers (ls content/tools: 29 entries, one shears)");
        assertEquals(Set.of("shears"), notDigging);

        EnchantRegistry r = shipped(new ArrayList<>());
        // RESTATED 2026-12-21 (Smelting Touch, update 7): this looped over silk_touch AND fortune. Fortune now names no tool
        // (a Common enchant); its tools are DERIVED from requires: mining_loot below, and equal the same 28 by id.
        for (String id : List.of("silk_touch")) {
            EnchantDefinition d = r.find(id).orElseThrow();
            assertEquals(digging, new TreeSet<>(d.weapons()), id + " names exactly the digging tools");
            assertEquals(d.weapons().size(), new TreeSet<>(d.weapons()).size(), id + " names none twice");
        }
        EnchantDefinition fortune = r.find("fortune").orElseThrow();
        assertTrue(fortune.weapons().isEmpty(), "fortune names none since 2026-12-21");
        Set<String> fortuneTools = new TreeSet<>();
        for (ToolDefinition t : tools.all()) {
            if (fortune.requires().metBy(EnchantRoll.Has.ofTool(t.kind(), true))) fortuneTools.add(t.id());
        }
        assertEquals(digging, fortuneTools, "fortune's tools, derived from mining_loot, are the digging tools");
        assertEquals(Set.of(
                "wooden_pickaxe", "stone_pickaxe", "copper_pickaxe", "iron_pickaxe", "golden_pickaxe", "diamond_pickaxe", "netherite_pickaxe",
                "wooden_axe", "stone_axe", "copper_axe", "iron_axe", "golden_axe", "diamond_axe", "netherite_axe",
                "wooden_shovel", "stone_shovel", "copper_shovel", "iron_shovel", "golden_shovel", "diamond_shovel", "netherite_shovel",
                "wooden_hoe", "stone_hoe", "copper_hoe", "iron_hoe", "golden_hoe", "diamond_hoe", "netherite_hoe"), fortuneTools,
                "PINNED ONCE: the 28 tools fortune.yml's weapon: list named until 2026-12-21, by id");
        assertTrue(r.find("efficiency").orElseThrow().weapons().isEmpty(), "efficiency names none: every tool");
    }

    @Test
    void thePoolsATreeOfToolsRolls() {
        EnchantRegistry r = shipped(new ArrayList<>());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(r.all());
        for (ToolDefinition t : tools().all()) {
            // RESTATED 2026-12-21 (Smelting Touch, update 7): the Has is the one the server builds for a durable tool
            // (EnchantRollItems.has -> EnchantRoll.Has.ofTool), since mining_loot decides Fortune's Common pool.
            EnchantRoll.Has durable = EnchantRollItems.has(t, id -> false, true);
            List<String> first = EnchantRoll.weaponPoolFor(t.id(), durable, GearClass.TOOL, roster).stream()
                    .map(EnchantRoll.Rollable::enchantId).sorted().toList();
            List<String> normal = EnchantRoll.normalPoolFor(durable, GearClass.TOOL, roster).stream()
                    .map(EnchantRoll.Rollable::enchantId).sorted().toList();
            // RESTATED 2026-12-21 (Smelting Touch, update 7): the first column was [fortune, silk_touch] on every digging tool.
            // Fortune left it; Smelting Touch joined it on the seven pickaxes.
            List<String> expectedFirst = t.kind() == ToolKind.SHEARS ? List.of()
                    : t.kind() == ToolKind.PICKAXE ? List.of("silk_touch", "smelting_touch") : List.of("silk_touch");
            assertEquals(expectedFirst, first, t.id());
            // RESTATED 2026-12-21 (Smelting Touch, update 7): + fortune on every digging tool, never on shears.
            assertEquals(t.kind() == ToolKind.SHEARS ? List.of("efficiency", "mending", "unbreaking")
                    : List.of("efficiency", "fortune", "mending", "unbreaking"), normal, t.id());   // 2026-12-20 (Mending, update 6): + mending, every tool
        }
        // And on no weapon: a sword's pools hold none of the three.
        for (String pool : List.of("iron_sword")) {
            List<String> all = new ArrayList<>();
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                EnchantRoll.poolForSlot(slot, pool, java.util.Optional.empty(), EnchantRoll.Has.EVERY, GearClass.MELEE, roster)
                        .forEach(x -> all.add(x.enchantId()));
            }
            assertFalse(all.contains("silk_touch") || all.contains("fortune") || all.contains("efficiency"), all.toString());
        }
    }

    /** Ruling 2's grid on the SHIPPED lists: every authored cell is what the item carries, and nothing on another tool. */
    @Test
    void everyAuthoredCellIsTheVanillaLevelCarried() {
        EnchantRegistry r = shipped(new ArrayList<>());
        for (String id : List.of("silk_touch", "fortune", "efficiency")) {
            EnchantDefinition d = r.find(id).orElseThrow();
            CarriedVanillaToolEnchants.Carried kind = CarriedVanillaToolEnchants.Carried.of(d.effect()).orElseThrow();
            assertEquals(d.maxLevel(), d.valueByLevel().size(), id);
            for (int level = 1; level <= d.maxLevel(); level++) {
                int authored = d.valueByLevel().get(level - 1);
                assertTrue(authored >= 1 && authored <= kind.vanillaMaxLevel(), id + " at " + level + ": " + authored);
                // RESTATED 2026-12-21 (Smelting Touch, update 7): the carry now asks requires: as the roll does (F1b), on the
                // tool's own quantities; it asked the weapon: list alone.
                assertEquals(authored, CarriedVanillaToolEnchants.level(kind, List.of(new CarriedVanillaToolEnchants.Source(
                        level, CarriedVanillaToolEnchants.appliesTo(d.weapons(), d.requires(),
                                EnchantRoll.Has.ofTool(ToolKind.PICKAXE, true), "iron_pickaxe"), d.valueByLevel()))), id + " " + level);
                boolean onShears = CarriedVanillaToolEnchants.appliesTo(d.weapons(), d.requires(),
                        EnchantRoll.Has.ofTool(ToolKind.SHEARS, true), "shears");
                assertEquals(onShears ? authored : 0, CarriedVanillaToolEnchants.level(kind, List.of(
                        new CarriedVanillaToolEnchants.Source(level, onShears, d.valueByLevel()))), id + " on shears " + level);
                assertEquals(d.effect() == EnchantEffect.EFFICIENCY, onShears, id + ": only efficiency reaches shears");
            }
        }
    }

    /** The effect line each level reads on the table and the tooltip (printed for the PR body; asserted whole). */
    @Test
    void theEffectLineEachLevelReads() {
        EnchantRegistry r = shipped(new ArrayList<>());
        List<String> lines = new ArrayList<>();
        for (String id : List.of("silk_touch", "fortune", "efficiency")) {
            EnchantDefinition d = r.find(id).orElseThrow();
            for (int level = 1; level <= d.maxLevel(); level++) {
                lines.add(id + " " + level + ": " + EnchantEffectLine.bare(d, level, GearClass.TOOL));
            }
        }
        lines.forEach(s -> System.out.println("TOOL ENCHANT LINE " + s));
        assertEquals(List.of(
                "silk_touch 1: a block you mine drops itself, as vanilla's Silk Touch",
                "fortune 1: more drops from ores and some other blocks, as vanilla's Fortune I",
                "fortune 2: more drops from ores and some other blocks, as vanilla's Fortune II",
                "fortune 3: more drops from ores and some other blocks, as vanilla's Fortune III",
                "efficiency 1: digs faster with the right tool, as vanilla's Efficiency I",
                "efficiency 2: digs faster with the right tool, as vanilla's Efficiency III",
                "efficiency 3: digs faster with the right tool, as vanilla's Efficiency V"), lines);
    }
}
