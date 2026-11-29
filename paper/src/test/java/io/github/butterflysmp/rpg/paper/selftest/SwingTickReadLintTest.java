package io.github.butterflysmp.rpg.paper.selftest;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * K1 (the seat, 2026-11-29): A PROBE IN A SWING'S OWN TICK IS HOLLOW. READ on the boot of {@code 1f93b036}: a swing's cast
 * lands one tick after the press ({@code DRIVE swing} and both {@code MANA} lines at T, {@code COOLDOWN start} at T + 1),
 * where a right-click's lands in the press's tick. So a resource reading ({@code probe_mana}, or {@code rpg souls}) that
 * follows a {@code swing} with no {@code wait:} of at least 1 between reads BEFORE the cost, and is a finding
 * ({@code ScenarioLint.Rule.READ_IN_SWING_TICK}). The frozen gates it flags are named, not edited.
 */
class SwingTickReadLintTest {

    private static List<ScenarioLint.Rule> rules(String yaml) throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(yaml);
        List<String> refusals = new ArrayList<>();
        List<Scenario> scenarios = ScenarioLoader.parse("g", file, refusals);
        assertEquals(List.of(), refusals);
        return ScenarioLint.lint("g", scenarios).stream().map(ScenarioLint.Finding::rule)
                .filter(r -> r == ScenarioLint.Rule.READ_IN_SWING_TICK).toList();
    }

    private static final String SETUP = "setup:\n  - pad: \"\"\n";
    private static final String TURN = "  - cmd: \"tp @s ~ ~ ~ -90 0\"\n  - wait: 1\n";

    /** The scan over every shipped gate: exactly the named gates break it, and the count is pinned. */
    @Test
    void theRuleFlagsExactlyTheGatesNamedAsPredatingIt() {
        ScenarioLoader.Loaded loaded = ScenarioLoader.load(path -> SwingTickReadLintTest.class.getClassLoader().getResourceAsStream(path));
        assertEquals(List.of(), loaded.refusals());
        TreeSet<String> flagged = new TreeSet<>();
        int gates = 0;
        for (var gate : loaded.gates().entrySet()) {
            gates++;
            if (ScenarioLint.SWING_READ_RULE_PREDATES.contains(gate.getKey())) {
                List<ScenarioLint.Finding> raw = new ArrayList<>();
                ScenarioLint.swingTickReadsIgnoringPredates(gate.getKey(), gate.getValue(), raw);
                if (!raw.isEmpty()) flagged.add(gate.getKey());
                continue;
            }
            for (ScenarioLint.Finding f : ScenarioLint.lint(gate.getKey(), gate.getValue())) {
                if (f.rule() == ScenarioLint.Rule.READ_IN_SWING_TICK) flagged.add(f.gate() + " (NEW)");
            }
        }
        assertEquals(true, gates >= 60, "control: the shipped gates were walked, " + gates);
        assertEquals(1, ScenarioLint.SWING_READ_RULE_PREDATES.size(), "the count, pinned (read by this scan, 2026-11-29)");
        assertEquals(new TreeSet<>(ScenarioLint.SWING_READ_RULE_PREDATES), flagged,
                "every named gate breaks it, and no other gate does");
    }

    /** UM4's own shape, the instance: a probe_mana in the swing's tick, and the same with rpg souls. */
    @Test
    void aResourceReadingInTheSwingsOwnTick_isAFinding() throws InvalidConfigurationException {
        assertEquals(List.of(ScenarioLint.Rule.READ_IN_SWING_TICK),
                rules(SETUP + "R:\n" + TURN + "  - probe_mana: \"\"\n  - swing: \"\"\n  - probe_mana: \"\"\n  - wait: 5\n"));
        assertEquals(List.of(ScenarioLint.Rule.READ_IN_SWING_TICK),
                rules(SETUP + "R:\n" + TURN + "  - swing: \"\"\n  - cmd: \"rpg souls\"\n"));
        // A wait of 0 is no tick: the reading is still in the swing's tick.
        assertEquals(List.of(ScenarioLint.Rule.READ_IN_SWING_TICK),
                rules(SETUP + "R:\n" + TURN + "  - swing: \"\"\n  - wait: 0\n  - probe_mana: \"\"\n"));
    }

    /** A wait of 1 or more after the swing is clean; a reading BEFORE the swing is not this rule's; a right-click is not. */
    @Test
    void aReadingAtLeastOneTickAfterTheSwing_orBeforeIt_orAfterAUse_isClean() throws InvalidConfigurationException {
        assertEquals(List.of(), rules(SETUP + "R:\n" + TURN + "  - probe_mana: \"\"\n  - swing: \"\"\n  - wait: 1\n  - probe_mana: \"\"\n"));
        assertEquals(List.of(), rules(SETUP + "R:\n" + TURN + "  - swing: \"\"\n  - wait: 2\n  - cmd: \"rpg souls\"\n"));
        assertEquals(List.of(), rules(SETUP + "R:\n" + TURN + "  - probe_mana: \"\"\n  - use: right_click\n  - probe_mana: \"\"\n"),
                "CONTROL: a right-click's cast lands in the press's tick (UM3, read), so its same-tick probe is exact");
        assertEquals(List.of(), rules(SETUP + "R:\n" + TURN + "  - swing: \"\"\n  - cmd: \"rpg souls set 5\"\n"),
                "CONTROL: a write is not a reading");
    }
}
