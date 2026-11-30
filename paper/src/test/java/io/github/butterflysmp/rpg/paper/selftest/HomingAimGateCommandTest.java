package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-homing-aim (the seat's brief of 2026-11-29, H1 to H3): typed ALONE, its setup then five rows, none chained; lint
 * clean; the setup is GATE-revenant-repeater's step for step; ONE ask (HA5's, 3600, the seat's words); no wound, no
 * spawn, every mob a frozen NoAI body it summons (six zombies, one of them a baby, and one cow); every kill a bounded
 * form; every Repeater row ends with his souls set to 0; HA5's four presses 20 apart, each after its view; and every
 * distinct command in the gate file's PARSE CHECK table, in W3's verbatim console form.
 */
class HomingAimGateCommandTest {

    static final String GATE = "homing-aim";
    static final List<String> ROWS = List.of("HA1", "HA2", "HA3", "HA4", "HA5");
    static final List<String> REPEATER_ROWS = List.of("HA1", "HA3", "HA4", "HA5");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> HomingAimGateCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static Scenario row(String gate, String name) {
        return loaded().gates().get(gate).stream().filter(s -> s.row().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(gate + "#" + name));
    }

    private static List<String> steps(Scenario s) {
        return s.steps().stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    private static List<Scenario.Step> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).toList();
    }

    @Test
    void typedAlone_itsSetupThenFiveRows_noneChained() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        for (String r : ROWS) {
            List<String> st = steps(row(GATE, r));
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r + " chains on no row (SELF_STAGED)");
            assertTrue(st.contains("CMD rpg critchance -1"), r + " stages crit away");
            assertTrue(st.contains(r.equals("HA2") ? "CLASS mage" : "CLASS ranger"), r + " stages his class");
            assertTrue(st.contains("CMD rpg gearscore set 100"), r + " stages the score");
        }
    }

    /** Lint clean, every rule; the setup is GATE-revenant-repeater's, step for step (its preflight included). */
    @Test
    void lintClean_andTheSetupIsTheRepeatersGates() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.KILL_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.SWING_READ_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream()
                .map(ScenarioLint.Finding::line).toList());
        assertEquals(steps(row("revenant-repeater", Scenario.SETUP)), steps(row(GATE, Scenario.SETUP)));
        assertEquals("PREFLIGHT -2 -12 40 12", steps(row(GATE, Scenario.SETUP)).get(1));
    }

    /** SAFETY's shape: no wound, no spawn; seven summons, all NoAI and tagged: five adult zombies, one baby, one cow. */
    @Test
    void oneAsk_noWound_everyMobFrozen() {
        List<Scenario.Step> all = all();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        List<String> summons = all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && st.arg().trim().startsWith("summon "))
                .map(Scenario.Step::arg).toList();
        assertEquals(7, summons.size(), summons.toString());
        assertEquals(1, summons.stream().filter(s -> s.startsWith("summon cow ")).count());
        assertEquals(1, summons.stream().filter(s -> s.contains("IsBaby:1b")).count(), "HA3's baby");
        assertEquals(5, summons.stream().filter(s -> s.contains("IsBaby:0b")).count());
        summons.forEach(s -> assertTrue((s.startsWith("summon zombie ") || s.startsWith("summon cow ")) && s.contains("{NoAI:1b,")
                && s.contains("\"selftest\"]"), s));
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(List.of("1 3600 Did the wisps fly into the zombie's body instead of its feet?"), asks);
        assertEquals(Scenario.Verb.ASK, row(GATE, "HA5").steps().getLast().verb(), "HA5's, last");
    }

    /** Every kill is the tagged form or a setup sweep. */
    @Test
    void everyKillIsAKnownBoundedForm() {
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD || !st.arg().contains("kill @e[")) continue;
                String a = st.arg().trim();
                assertTrue(a.equals("kill @e[tag=selftest,distance=..64]")
                        || (s.row().equals(Scenario.SETUP) && a.matches("kill @e\\[type=minecraft:[a-z]+,distance=\\.\\.64,tag=!selftest]")),
                        s.row() + ": " + a);
            }
        }
    }

    /**
     * The seat's souls rule (2026-11-29, after RR's unpredicted clamps): every Repeater row ends by setting his souls to 0
     * and reading them, so the next row's clear clamps nothing. Soul Bank III is worn before its first souls set.
     */
    @Test
    void everyRepeaterRowEndsWithItsSoulsAtZero() {
        for (String r : REPEATER_ROWS) {
            List<String> st = steps(row(GATE, r));
            int worn = st.indexOf("CMD item replace entity @s armor.chest from entity @s weapon.mainhand");
            int firstSet = st.stream().filter(x -> x.startsWith("CMD rpg souls set ")).findFirst().map(st::indexOf).orElse(-1);
            assertTrue(worn > 0 && firstSet > worn, r + ": Soul Bank III worn before the first souls set");
            int end = r.equals("HA5") ? st.size() - 1 : st.size();   // HA5's ask comes after
            assertEquals(List.of("CMD rpg souls set 0", "CMD rpg souls"), st.subList(end - 2, end), r + " ends at 0 souls");
        }
        assertTrue(steps(row(GATE, "HA2")).stream().noneMatch(x -> x.startsWith("CMD rpg souls")), "HA2 spends mana, not souls");
    }

    /** HA5: four driven presses 20 ticks apart (the cooldown is 16, so each fires), each a tick after its view is set. */
    @Test
    void ha5PressesFourTimesTwentyApart_eachAfterItsView() {
        List<Scenario.Step> st = row(GATE, "HA5").steps();
        assertTrue(st.stream().noneMatch(s -> s.verb() == Scenario.Verb.TELL || s.verb() == Scenario.Verb.HOLD_ONLY),
                "nothing asked of his hands");
        List<Long> presses = new ArrayList<>();
        long t = 0;
        Long first = null;
        for (int i = 0; i < st.size(); i++) {
            Scenario.Step s = st.get(i);
            if (s.verb() == Scenario.Verb.WAIT) t += Long.parseLong(s.arg().trim());
            if (s.verb() == Scenario.Verb.USE) {
                if (first == null) first = t;
                presses.add(t - first);
                assertEquals("CMD tp @s ~ ~ ~ -90 0", st.get(i - 2).verb() + " " + st.get(i - 2).arg(), "the view before press " + presses.size());
                assertEquals("WAIT 1", st.get(i - 1).verb() + " " + st.get(i - 1).arg(), "one tick before press " + presses.size());
            }
        }
        assertEquals(List.of(0L, 20L, 40L, 60L), presses);
    }

    /** W3: every distinct command the gate sends is in GATE-homing-aim.md's PARSE CHECK table, verbatim. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-homing-aim.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        List<String> missing = sent.stream().filter(c -> !table.contains("`" + c + "`")).toList();
        assertEquals(List.of(), missing, "every distinct command, verbatim in backticks");
        List<String> notVerbatim = sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList();
        assertEquals(List.of(), notVerbatim, "each vanilla command's console line is the command itself, under the guard");
        assertTrue(sent.size() >= 30, "control: the gate's commands were collected, " + sent.size());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
