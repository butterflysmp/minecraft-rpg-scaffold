package io.github.butterflysmp.rpg.paper.selftest;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R2's lint (the seat, 2026-12-01): a {@code click:} label that is a PREFIX of the name of an item the row itself put in
 * the open menu ({@code shift_click: "bottom <id>"}, until a {@code close:}) can match that item before the cell it means:
 * GATE-tomes TB3's {@code click: "Blink"} against its own {@code "Blink Tome"}. Known statically only where the item's name
 * is: its content file's {@code display_name} (weapons, accessories); an id with no such file is NOT judged, and is named.
 */
class ClickLabelLintTest {

    /** The item's plain name from its content file, or empty when no weapon or accessory file declares it. */
    static Optional<String> shippedName(String id) {
        for (String dir : List.of("weapons", "accessories")) {
            File f = new File("src/main/resources/content/" + dir + "/" + id + ".yml");
            if (!f.isFile()) continue;
            String raw = YamlConfiguration.loadConfiguration(f).getString("display_name");
            if (raw != null) return Optional.of(raw.replaceAll("<[^>]+>", ""));
        }
        return Optional.empty();
    }

    private static List<Scenario> rows(Map<String, List<Scenario.Step>> rows) {
        List<Scenario> out = new ArrayList<>();
        rows.forEach((row, steps) -> out.add(new Scenario("g", row, steps)));
        return out;
    }

    private static Scenario.Step st(Scenario.Verb v, String a) {
        return new Scenario.Step(v, a);
    }

    /** The planted controls: TB3's shape is flagged; the whole cell text is not; a close forgets the item. */
    @Test
    void theControls() {
        Function<String, Optional<String>> names = id -> id.equals("blink_tome") ? Optional.of("Blink Tome") : Optional.empty();
        List<String> flagged = ScenarioLint.clickLabels("g", rows(Map.of(
                "A", List.of(st(Scenario.Verb.SHIFT_CLICK, "bottom blink_tome"), st(Scenario.Verb.CLICK, "Blink")),
                "B", List.of(st(Scenario.Verb.SHIFT_CLICK, "bottom blink_tome"), st(Scenario.Verb.CLICK, "Blink I")),
                "C", List.of(st(Scenario.Verb.SHIFT_CLICK, "bottom blink_tome"), st(Scenario.Verb.CLOSE, ""),
                        st(Scenario.Verb.CLICK, "Blink")))), names).stream().map(ScenarioLint.Finding::line).toList();
        assertEquals(List.of("LINT g#A CLICK_LABEL_PREFIX click \"Blink\" is a prefix of \"Blink Tome\", which the row put in "
                + "the menu (shift_click bottom blink_tome)"), flagged);
    }

    /**
     * Every shipped gate, with the shipped content's names. The flagged list is the OWED record: frozen gates, not edited.
     * The control: GATE-tomes TB3 is in it. tomes-2 is not.
     */
    @Test
    void everyShippedGate_theFlaggedAreOwed() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> ClickLabelLintTest.class.getClassLoader().getResourceAsStream(path));
        List<String> flagged = new ArrayList<>();
        TreeSet<String> unjudged = new TreeSet<>();
        for (var gate : l.gates().entrySet()) {
            for (Scenario s : gate.getValue()) {
                for (Scenario.Step step : s.steps()) {
                    if (step.verb() == Scenario.Verb.SHIFT_CLICK && step.arg().startsWith("bottom ")) {
                        String id = step.arg().substring(7).trim();
                        if (shippedName(id).isEmpty()) unjudged.add(id);
                    }
                }
            }
            ScenarioLint.clickLabels(gate.getKey(), gate.getValue(), ClickLabelLintTest::shippedName)
                    .forEach(f -> flagged.add(f.line()));
        }
        assertTrue(flagged.stream().anyMatch(f -> f.startsWith("LINT tomes#TB3 CLICK_LABEL_PREFIX click \"Blink\"")),
                "control: TB3's defect is found");
        assertTrue(flagged.stream().noneMatch(f -> f.startsWith("LINT tomes-2#")), "tomes-2 is clean");
        assertEquals(OWED, flagged, "the frozen gates the lint flags, owed and not edited");
        assertEquals(UNJUDGED, List.copyOf(unjudged), "the ids whose names no weapon or accessory file declares: not judged");
    }

    static final List<String> OWED = List.of(
            "LINT tomes#TB3 CLICK_LABEL_PREFIX click \"Blink\" is a prefix of \"Blink Tome\", which the row put in the menu (shift_click bottom blink_tome)",
            "LINT tomes#TB3 CLICK_LABEL_PREFIX click \"Blink\" is a prefix of \"Blink Tome\", which the row put in the menu (shift_click bottom blink_tome)");
    static final List<String> UNJUDGED = List.of("diamond_helmet", "elytra", "iron_chestplate", "iron_helmet");   // armour pieces: their names live in the armour files. RESTATED 2026-12-20 (GATE-sixth-update EN2 shift-clicks iron_chestplate). RESTATED 2026-12-20 (GATE-fifth-update DF4 and EL3 shift-click diamond_helmet and elytra; "iron_helmet" was this line's value)
}
