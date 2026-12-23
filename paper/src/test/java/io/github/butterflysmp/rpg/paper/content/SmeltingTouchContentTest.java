package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.SmeltingTouch;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
 * SMELTING TOUCH AS SHIPPED (the seat's brief of 2026-12-21, T1 and B1), loaded as the server loads it (tools and weapons
 * first). Its list is held against {@link ToolKind}: exactly the seven pickaxes. It shares the Unique column with Silk Touch
 * on every pickaxe, so a later move of either reds {@link #itSharesTheUniqueColumnWithSilkTouchOnEveryPickaxe}.
 */
class SmeltingTouchContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("SmeltingTouchContentTest-" + System.nanoTime());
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
    void itLoadsAsTheBriefSaysWithNoWarning() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = shipped(warnings).find(SmeltingTouch.ID).orElseThrow(() -> new AssertionError(warnings.toString()));
        assertTrue(warnings.stream().noneMatch(w -> w.contains("Skipping malformed") || w.contains("were skipped")),
                warnings.toString());
        assertEquals("Smelting Touch", d.displayName(), "Ben's name");
        assertEquals(EnchantEffect.SMELTING_TOUCH, d.effect());
        assertEquals(GearClass.TOOL, d.gearClass());
        assertEquals(1, d.maxLevel(), "SEAT PLACEHOLDER 2026-12-21: one level");
        assertTrue(d.valueByLevel().isEmpty(), "no curve");
        assertEquals("blast_furnace", d.icon(), "SEAT PLACEHOLDER 2026-12-21");
        assertTrue(d.isWeaponSpecific(), "the Unique column");
        assertFalse(d.guaranteed());
        assertEquals(EnchantRoll.Requires.NONE, d.requires());
        assertTrue(d.abilityDescription().isEmpty());
    }

    /** T1: bound to the seven pickaxes only, derived from ToolKind and pinned by id. Never an axe, shovel, hoe or shears. */
    @Test
    void itNamesExactlyTheSevenPickaxes() {
        Set<String> pickaxes = new TreeSet<>();
        for (ToolDefinition t : tools().all()) if (t.kind() == ToolKind.PICKAXE) pickaxes.add(t.id());
        assertEquals(Set.of("wooden_pickaxe", "stone_pickaxe", "copper_pickaxe", "iron_pickaxe", "golden_pickaxe",
                "diamond_pickaxe", "netherite_pickaxe"), pickaxes);
        EnchantDefinition d = shipped(new ArrayList<>()).find(SmeltingTouch.ID).orElseThrow();
        assertEquals(pickaxes, new TreeSet<>(d.weapons()));
        assertEquals(7, d.weapons().size(), "none twice");
    }

    /**
     * T2: Silk Touch and Smelting Touch share the Unique column (index 0) of every pickaxe, so the table's one-active-per-column
     * rule keeps them from being active together. Fortune is in neither's column: it rolls in the Common ones.
     */
    @Test
    void itSharesTheUniqueColumnWithSilkTouchOnEveryPickaxe() {
        EnchantRegistry r = shipped(new ArrayList<>());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(r.all());
        int pickaxes = 0;
        for (ToolDefinition t : tools().all()) {
            EnchantRoll.Has has = EnchantRollItems.has(t, id -> false, true);
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                List<String> pool = EnchantRoll.poolForSlot(slot, t.id(), t.gearElement(), has, GearClass.TOOL, roster)
                        .stream().map(EnchantRoll.Rollable::enchantId).toList();
                boolean pick = t.kind() == ToolKind.PICKAXE;
                assertEquals(pick && slot == EnchantRoll.WEAPON_SLOT, pool.contains(SmeltingTouch.ID), t.id() + " slot " + slot);
                if (pick && slot == EnchantRoll.WEAPON_SLOT) {
                    assertTrue(pool.contains("silk_touch"), t.id() + ": Silk Touch in the same column");
                    assertFalse(pool.contains("fortune"), t.id() + ": Fortune is not in the Unique column");
                }
            }
            if (t.kind() == ToolKind.PICKAXE) pickaxes++;
        }
        assertEquals(7, pickaxes, "control: the walk saw the seven");
        assertEquals(EnchantRoll.Kind.WEAPON, EnchantRoll.kindOf(EnchantRoll.WEAPON_SLOT, GearClass.TOOL));
    }

    /** B1: the line a player reads, from the house effect-line code: Ben's own words rearranged (SEAT PLACEHOLDER 2026-12-21). */
    @Test
    void theEffectLineIsBensWords() {
        EnchantDefinition d = shipped(new ArrayList<>()).find(SmeltingTouch.ID).orElseThrow();
        String line = EnchantEffectLine.bare(d, 1, GearClass.TOOL);
        System.out.println("TOOL ENCHANT LINE smelting_touch 1: " + line);
        assertEquals("Blocks mined come out in their smelted form", line);
    }

    /** No flavor: line (FLAIR LINES ARE BEN'S ALONE), and the file says SEAT PLACEHOLDER beside each unruled value. */
    @Test
    void theFileHasNoFlavorLineAndMarksItsPlaceholders() throws IOException {
        String text = Files.readString(CONTENT.resolve("enchants").resolve("smelting_touch.yml"), StandardCharsets.UTF_8);
        assertFalse(text.contains("flavor:"), "no flavor key");
        assertTrue(text.contains("icon: blast_furnace                    # SEAT PLACEHOLDER 2026-12-21"));
        assertTrue(text.contains("max_level: 1                           # SEAT PLACEHOLDER 2026-12-21"));
    }
}
