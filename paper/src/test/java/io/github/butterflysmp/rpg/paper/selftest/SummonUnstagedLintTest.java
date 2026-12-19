package io.github.butterflysmp.rpg.paper.selftest;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * X1 AND THE VOIDREN EYE (the seat's amendment 1 to brief R2, 2026-12-18). {@code type=minecraft:guardian} joined
 * {@code ScenarioLint.SUMMON_SELECTORS}, so a frozen setup's sweep of vanilla guardians now reads, to the lint, as a read
 * of a summon. EXECUTED: at the base {@code 33d56347} the lint found 0 SUMMON_UNSTAGED findings over all 99 shipped gates;
 * with the selector, exactly five, one per gate, each that gate's setup sweep. Those gates are named
 * ({@code SUMMON_RULE_PREDATES}), not edited, and the rule is not relaxed.
 */
class SummonUnstagedLintTest {

    private static final String SWEEP = "'kill @e[type=minecraft:guardian,distance=..64,tag=!selftest]': reads a summon with"
            + " no cast of its own earlier in the row (clear_state, then use)";

    /**
     * (a) each named gate earns the finding ONLY on its setup's guardian sweep; (b) no other shipped gate earns any
     * SUMMON_UNSTAGED finding at all (so none because of the guardian selector); and the lint reports none.
     */
    @Test
    void theRuleFlagsExactlyTheNamedGates_eachOnlyOnItsSetupsGuardianSweep() {
        ScenarioLoader.Loaded loaded = ScenarioLoader.load(path -> SummonUnstagedLintTest.class.getClassLoader().getResourceAsStream(path));
        assertEquals(List.of(), loaded.refusals());
        TreeSet<String> flagged = new TreeSet<>();
        List<String> reported = new ArrayList<>();
        int gates = 0;
        for (var gate : loaded.gates().entrySet()) {
            gates++;
            List<ScenarioLint.Finding> raw = ScenarioLint.summonUnstagedIgnoringPredates(gate.getKey(), gate.getValue());
            if (ScenarioLint.SUMMON_RULE_PREDATES.contains(gate.getKey())) {
                assertEquals(1, raw.size(), gate.getKey() + ": one finding: " + raw);
                assertEquals(Scenario.SETUP, raw.getFirst().row(), gate.getKey() + ": in its setup");
                assertEquals(SWEEP, raw.getFirst().detail(), gate.getKey() + ": its guardian sweep, and nothing else");
                flagged.add(gate.getKey());
            } else {
                for (ScenarioLint.Finding f : raw) flagged.add(gate.getKey() + " (NEW: " + f.detail() + ")");
            }
            for (ScenarioLint.Finding f : ScenarioLint.lint(gate.getKey(), gate.getValue())) {
                if (f.rule() == ScenarioLint.Rule.SUMMON_UNSTAGED) reported.add(f.gate() + ": " + f.detail());
            }
        }
        assertTrue(gates >= 60, "control: the shipped gates were walked, " + gates);
        assertEquals(5, ScenarioLint.SUMMON_RULE_PREDATES.size(), "the count, pinned (read by this scan, 2026-12-18)");
        assertEquals(new TreeSet<>(ScenarioLint.SUMMON_RULE_PREDATES), flagged,
                "every named gate breaks it, and no other gate does");
        assertEquals(List.of(), reported, "the lint reports SUMMON_UNSTAGED for no shipped gate, as at the base");
    }

    /** CONTROL: the rule still fires on the same sweep in a gate that is not named, and a row's own cast still clears it. */
    @Test
    void theSameSweepInAnUnnamedGate_isAFinding() throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString("setup:\n  - pad: \"\"\n  - cmd: \"kill @e[type=minecraft:guardian,distance=..64,tag=!selftest]\"\n"
                + "R:\n  - clear_state: \"\"\n  - use: right_click\n  - cmd: \"tp @e[type=minecraft:guardian,limit=1] ~ ~ ~\"\n");
        List<String> refusals = new ArrayList<>();
        List<Scenario> scenarios = ScenarioLoader.parse("g", file, refusals);
        assertEquals(List.of(), refusals);
        List<ScenarioLint.Finding> found = ScenarioLint.lint("g", scenarios).stream()
                .filter(f -> f.rule() == ScenarioLint.Rule.SUMMON_UNSTAGED).toList();
        assertEquals(1, found.size(), "the setup's sweep only: " + found);
        assertEquals(Scenario.SETUP, found.getFirst().row());
    }
}
