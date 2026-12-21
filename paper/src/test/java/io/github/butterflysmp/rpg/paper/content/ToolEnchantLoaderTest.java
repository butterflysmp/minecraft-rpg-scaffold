package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE TOOL ENCHANTS' REFUSALS (the seat's brief of 2026-12-17, R3, and its amendment 1, ruling 2). Each is CAUSED: a bad
 * file is authored, the real loader walks it, and the warning is read by its text. No shipped content reaches any of them;
 * only this test exercises those arms.
 */
class ToolEnchantLoaderTest {

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("ToolEnchantLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    /** A loader that knows one weapon (iron_sword, melee) and two tools (iron_pickaxe, shears). */
    private static EnchantRegistry load(Path dir, List<String> warnings) {
        return new EnchantLoader(capturing(warnings), Set.<String>of()::contains,
                id -> id.equals("iron_sword") ? Optional.of(GearClass.MELEE) : Optional.empty(), false)
                .withTools(Set.of("iron_pickaxe", "shears")::contains)
                .loadAll(dir.toFile());
    }

    private static boolean said(List<String> warnings, String text) {
        return warnings.stream().anyMatch(w -> w.contains(text));
    }

    @Test
    void r3WeaponNamesALoadedToolOnlyUnderClassTool(@TempDir Path dir) throws IOException {
        String head = "display_name: \"X\"\nmax_level: 1\neffect: silk_touch\nvalue_by_level: [1]\n";
        Files.writeString(dir.resolve("good.yml"), head + "class: tool\nweapon: [iron_pickaxe]\n");
        Files.writeString(dir.resolve("a_weapon.yml"), head + "class: tool\nweapon: [iron_sword]\n");
        Files.writeString(dir.resolve("unknown.yml"), head + "class: tool\nweapon: [iron_pickaxee]\n");
        Files.writeString(dir.resolve("tool_under_melee.yml"), "display_name: \"X\"\nmax_level: 1\neffect: damage\n"
                + "value_by_level: [5]\nclass: melee\nweapon: [iron_pickaxe]\n");
        Files.writeString(dir.resolve("tool_under_universal.yml"), "display_name: \"X\"\nmax_level: 1\neffect: durability\n"
                + "class: universal\nweapon: iron_pickaxe\n");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, warnings);

        assertEquals(List.of("iron_pickaxe"), r.find("good").orElseThrow(() -> new AssertionError(warnings.toString())).weapons(),
                "the control: a loaded tool under class: tool");
        for (String refused : List.of("a_weapon", "unknown", "tool_under_melee", "tool_under_universal")) {
            assertTrue(r.find(refused).isEmpty(), refused + " loaded: " + warnings);
        }
        assertTrue(said(warnings, "'a_weapon' declares weapon: iron_sword, which is a weapon, and class: tool; a tool"
                + " enchant names tools"), warnings.toString());
        assertTrue(said(warnings, "'unknown' declares weapon: 'iron_pickaxee', which is not a loaded tool"), warnings.toString());
        assertTrue(said(warnings, "'tool_under_melee' declares weapon: iron_pickaxe, which is a tool, and class: melee;"
                + " only class: tool may name a tool"), warnings.toString());
        assertTrue(said(warnings, "'tool_under_universal' declares weapon: iron_pickaxe, which is a tool, and class:"
                + " universal; only class: tool may name a tool"), warnings.toString());
    }

    @Test
    void aLoaderNeverHandedTheToolsRefusesATool(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("s.yml"), "display_name: \"X\"\nmax_level: 1\neffect: silk_touch\nvalue_by_level: [1]\n"
                + "class: tool\nweapon: [iron_pickaxe]\n");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = new EnchantLoader(capturing(warnings), Set.<String>of()::contains, false).loadAll(dir.toFile());
        assertTrue(r.find("s").isEmpty());
        assertTrue(said(warnings, "'s' declares weapon: 'iron_pickaxe', which is not a loaded tool"), warnings.toString());
    }

    @Test
    void theGateAndTheFirstColumnRule(@TempDir Path dir) throws IOException {
        // Silk Touch with no weapon: is refused by the first-column rule BEFORE the gate (the record's order), so the
        // universal gate refusal is read on Efficiency, which names no tool by design.
        Files.writeString(dir.resolve("silk_universal.yml"), "display_name: \"X\"\nmax_level: 1\neffect: silk_touch\n"
                + "value_by_level: [1]\nclass: universal\n");
        Files.writeString(dir.resolve("eff_universal.yml"), "display_name: \"X\"\nmax_level: 1\neffect: efficiency\n"
                + "value_by_level: [1]\nclass: universal\n");
        Files.writeString(dir.resolve("eff_melee.yml"), "display_name: \"X\"\nmax_level: 1\neffect: efficiency\n"
                + "value_by_level: [1]\nclass: melee\n");
        Files.writeString(dir.resolve("fortune_names_none.yml"), "display_name: \"X\"\nmax_level: 1\neffect: fortune\n"
                + "value_by_level: [1]\nclass: tool\n");
        Files.writeString(dir.resolve("eff_ok.yml"), "display_name: \"X\"\nmax_level: 1\neffect: efficiency\n"
                + "value_by_level: [1]\nclass: tool\n");
        // RESTATED 2026-12-21 (Smelting Touch, update 7; Ben: "Also move fortune to common enchant pool"): a Fortune that
        // names no tool was REFUSED by the first-column rule; it is now the shipped shape (a Common enchant, requires:
        // mining_loot), so it LOADS. The first-column rule is read on Smelting Touch instead, which joined it.
        Files.writeString(dir.resolve("smelt_names_none.yml"), "display_name: \"X\"\nmax_level: 1\neffect: smelting_touch\n"
                + "class: tool\n");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, warnings);
        assertTrue(r.find("eff_ok").isPresent(), "the control: " + warnings);
        assertTrue(r.find("fortune_names_none").isPresent(), "a Common Fortune loads since 2026-12-21: " + warnings);
        for (String refused : List.of("silk_universal", "eff_universal", "eff_melee", "smelt_names_none")) {
            assertTrue(r.find(refused).isEmpty(), refused + " loaded: " + warnings);
        }
        assertTrue(said(warnings, "'smelt_names_none' has effect: smelting_touch and names no weapon:; it is a first-column"
                + " tool enchant, so it must name the tools that carry it"), warnings.toString());
        assertTrue(said(warnings, "'silk_universal' has effect: silk_touch and names no weapon:; it is a first-column tool"
                + " enchant, so it must name the tools that carry it"), warnings.toString());
        assertTrue(said(warnings, "'eff_universal' has effect: efficiency and must be class: tool -- it is carried as"
                + " vanilla's own enchantment by a tool of ours, and nothing else carries it (universal would put it in"
                + " every weapon's pool, inert)"), warnings.toString());
        assertTrue(said(warnings, "'eff_melee' has effect: efficiency and must be class: tool -- it is carried as vanilla's"
                + " own enchantment by a tool of ours, and nothing else carries it, was class: melee"), warnings.toString());
    }

    /** Ruling 2: value_by_level is REQUIRED, has max_level entries, and each is 1..vanilla's own maximum. */
    @Test
    void ruling2TheVanillaLevelsAreRequiredSizedAndInVanillasRange(@TempDir Path dir) throws IOException {
        String eff = "display_name: \"X\"\neffect: efficiency\nclass: tool\n";
        Files.writeString(dir.resolve("absent.yml"), eff + "max_level: 1\n");
        Files.writeString(dir.resolve("short.yml"), eff + "max_level: 3\nvalue_by_level: [1, 3]\n");
        Files.writeString(dir.resolve("zero.yml"), eff + "max_level: 2\nvalue_by_level: [0, 3]\n");
        Files.writeString(dir.resolve("eff_six.yml"), eff + "max_level: 3\nvalue_by_level: [1, 3, 6]\n");
        Files.writeString(dir.resolve("eff_five.yml"), eff + "max_level: 3\nvalue_by_level: [1, 3, 5]\n");
        String named = "class: tool\nweapon: [iron_pickaxe]\n";
        Files.writeString(dir.resolve("fortune_four.yml"), "display_name: \"X\"\neffect: fortune\nmax_level: 3\n"
                + "value_by_level: [1, 2, 4]\n" + named);
        Files.writeString(dir.resolve("fortune_three.yml"), "display_name: \"X\"\neffect: fortune\nmax_level: 3\n"
                + "value_by_level: [1, 2, 3]\n" + named);
        Files.writeString(dir.resolve("silk_two.yml"), "display_name: \"X\"\neffect: silk_touch\nmax_level: 1\n"
                + "value_by_level: [2]\n" + named);
        Files.writeString(dir.resolve("silk_one.yml"), "display_name: \"X\"\neffect: silk_touch\nmax_level: 1\n"
                + "value_by_level: [1]\n" + named);
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, warnings);

        for (String control : List.of("eff_five", "fortune_three", "silk_one")) {
            assertTrue(r.find(control).isPresent(), "the control " + control + ": " + warnings);
        }
        for (String refused : List.of("absent", "short", "zero", "eff_six", "fortune_four", "silk_two")) {
            assertTrue(r.find(refused).isEmpty(), refused + " loaded: " + warnings);
        }
        assertTrue(said(warnings, "'absent' has effect: efficiency and so requires value_by_level"), warnings.toString());
        assertTrue(said(warnings, "'short' declares max_level 3 but value_by_level has 2 entries"), warnings.toString());
        assertTrue(said(warnings, "'zero' has effect: efficiency and value_by_level 0 at level 1; each entry is the vanilla"
                + " efficiency level it carries, 1..5"), warnings.toString());
        assertTrue(said(warnings, "'eff_six' has effect: efficiency and value_by_level 6 at level 3; each entry is the"
                + " vanilla efficiency level it carries, 1..5"), warnings.toString());
        assertTrue(said(warnings, "'fortune_four' has effect: fortune and value_by_level 4 at level 3; each entry is the"
                + " vanilla fortune level it carries, 1..3"), warnings.toString());
        assertTrue(said(warnings, "'silk_two' has effect: silk_touch and value_by_level 2 at level 1; each entry is the"
                + " vanilla silk_touch level it carries, 1..1"), warnings.toString());
    }
}
