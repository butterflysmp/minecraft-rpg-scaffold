package io.github.butterflysmp.rpg.paper.selftest;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SEAT'S U1 (amendment 3 to the Strength brief, 2026-12-09): VIEW_UNSET's ONE NAMED EXCEPTION. An {@code attack}
 * that follows a LIFT (a {@code tp @s ~ ~<up> ~ <yaw> <pitch>}: it raises him and sets his yaw) may follow it by up to
 * {@link ScenarioLint#LIFT_ATTACK_WINDOW_TICKS} ticks, so a driven falling hit can land mid-fall (the READ:
 * {@code docs/accounts/strength-reads.md}, T1). Nothing else about the rule moves: every other late turn is still a
 * finding, and so is any act but an attack after a lift.
 */
class LiftAttackLintTest {

    private static List<ScenarioLint.Rule> rules(String yaml) throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(yaml);
        List<String> refusals = new ArrayList<>();
        List<Scenario> scenarios = ScenarioLoader.parse("g", file, refusals);
        assertEquals(List.of(), refusals);
        return ScenarioLint.lint("g", scenarios).stream().map(ScenarioLint.Finding::rule)
                .filter(r -> r == ScenarioLint.Rule.VIEW_UNSET).toList();
    }

    private static final String SETUP = "setup:\n  - pad: \"\"\n";

    private static String row(String turn, long wait, String act) {
        return SETUP + "R:\n  - cmd: \"" + turn + "\"\n  - wait: " + wait + "\n  - " + act + "\n";
    }

    @Test
    void theWindowIsFiveTicks_andTheRulesOwnIsStillTwo() {
        assertEquals(5, ScenarioLint.LIFT_ATTACK_WINDOW_TICKS);
        assertEquals(2, ScenarioLint.VIEW_WINDOW_TICKS);
    }

    @Test
    void anAttackUpToFiveTicksAfterALift_isClean() throws InvalidConfigurationException {
        for (long w = 1; w <= 5; w++) {
            assertEquals(List.of(), rules(row("tp @s ~ ~3 ~ -90 0", w, "attack: j2")), "wait " + w);
        }
        assertEquals(List.of(), rules(row("tp @s ~ ~2 ~ 90 10", 5, "attack: j2")), "any lift, any yaw and pitch");
    }

    @Test
    void anAttackSixTicksAfterALift_isAFinding() throws InvalidConfigurationException {
        assertEquals(List.of(ScenarioLint.Rule.VIEW_UNSET), rules(row("tp @s ~ ~3 ~ -90 0", 6, "attack: j2")));
    }

    /** The exception admits no other late turn: each of these is the rule's own two ticks, as before U1. */
    @Test
    void noOtherLateTurnIsAdmitted() throws InvalidConfigurationException {
        List<ScenarioLint.Rule> finding = List.of(ScenarioLint.Rule.VIEW_UNSET);
        // A tp that does not raise him: level, lowered, absolute, or moved sideways as well.
        assertEquals(finding, rules(row("tp @s ~ ~ ~ -90 0", 5, "attack: j2")), "level");
        assertEquals(finding, rules(row("tp @s ~ ~0 ~ -90 0", 5, "attack: j2")), "a zero lift");
        assertEquals(finding, rules(row("tp @s ~ ~-3 ~ -90 0", 5, "attack: j2")), "lowered");
        assertEquals(finding, rules(row("tp @s 0 70 0 -90 0", 5, "attack: j2")), "absolute");
        assertEquals(finding, rules(row("tp @s ~1 ~3 ~ -90 0", 5, "attack: j2")), "moved sideways");
        // A lift that keeps his yaw (a relative rotation) does not set it.
        assertEquals(finding, rules(row("tp @s ~ ~3 ~ ~ ~", 5, "attack: j2")), "yaw kept");
        // The other turns: aim, the centring tp under execute, rotate.
        assertEquals(finding, rules(row("execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", 5, "attack: j2")));
        assertEquals(finding, rules(SETUP + "R:\n  - aim: j2\n  - wait: 5\n  - attack: j2\n"), "aim");
        // Any act but an attack after a lift: a use, a swing, a look-reading command.
        assertEquals(finding, rules(row("tp @s ~ ~3 ~ -90 0", 5, "use: \"\"")), "use");
        assertEquals(finding, rules(row("tp @s ~ ~3 ~ -90 0", 5, "swing: \"\"")), "swing");
        assertEquals(finding, rules(row("tp @s ~ ~3 ~ -90 0", 5, "cmd: \"rpg mobdamage 20\"")), "a look-reading command");
        // A lift followed by another turn: the window is the later turn's, two ticks.
        assertEquals(finding, rules(SETUP + "R:\n  - cmd: \"tp @s ~ ~3 ~ -90 0\"\n  - cmd: \"tp @s ~ ~ ~ -90 0\"\n"
                + "  - wait: 5\n  - attack: j2\n"), "a later level turn");
    }

    @Test
    void whatIsALift() {
        assertTrue(ScenarioLint.isLift("tp @s ~ ~3 ~ -90 0"));
        assertTrue(ScenarioLint.isLift("tp @s ~ ~0.5 ~ 0 0"));
        assertFalse(ScenarioLint.isLift("tp @s ~ ~ ~ -90 0"));
        assertFalse(ScenarioLint.isLift("tp @s ~ ~-3 ~ -90 0"));
        assertFalse(ScenarioLint.isLift("tp @s ~ ~3 ~ ~ 0"));
        assertFalse(ScenarioLint.isLift("tp @s ~ ~3 ~"));
        assertFalse(ScenarioLint.isLift("tp @e ~ ~3 ~ -90 0"));
        assertFalse(ScenarioLint.isLift("execute as @s run tp @s ~ ~3 ~ -90 0"));
    }
}
