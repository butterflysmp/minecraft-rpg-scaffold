package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-souls-2 (the seat's G1 to G3, 2026-11-29): typed ALONE; SO1R to SO8R are GATE-souls's SO1 to SO8 step for step but
 * for the ten drop kills; RC1R and CH1R are GATE-recovery-chronos's RC1 and CH1 step for step; ONE ask; no wound; and
 * every distinct command the gate sends is in the gate file's PARSE CHECK table, the console check's list (G3).
 */
class SoulsTwoGateCommandTest {

    static final String GATE = "souls-2";

    /** The one substitution G2 rules: the selector form that cannot parse, to the form READ to parse and bound. */
    static final Map<String, String> KILLS = Map.of(
            "kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]",
            "execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]",
            "kill @e[type=minecraft:experience_orb,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]",
            "execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> SoulsTwoGateCommandTest.class.getClassLoader().getResourceAsStream(path));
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

    @Test
    void typedAlone_itsSetupThenTenRows() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> expected = new ArrayList<>(List.of("souls-2#setup"));
        for (String r : List.of("SO1R", "SO2R", "SO3R", "SO4R", "SO5R", "SO6R", "SO7R", "SO8R", "RC1R", "CH1R")) {
            expected.add("souls-2#" + r);
        }
        assertEquals(expected, SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
    }

    /** Lint clean (VIEW_UNSET and UNBOUNDED_KILL included); its setup is GATE-souls's, step for step. */
    @Test
    void lintClean_andTheSetupIsGateSouls() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.KILL_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line).toList());
        assertEquals(steps(row("souls", Scenario.SETUP)), steps(row(GATE, Scenario.SETUP)));
    }

    /** G1: each SOnR is SOn step for step with ONLY the drop kills changed (ten in all); RC1R and CH1R are RC1 and CH1 exactly. */
    @Test
    void theRowsAreTheFrozenRowsStepForStep() {
        int changed = 0;
        for (int n = 1; n <= 8; n++) {
            List<String> old = steps(row("souls", "SO" + n));
            List<String> now = steps(row(GATE, "SO" + n + "R"));
            assertEquals(old.size(), now.size(), "SO" + n);
            for (int i = 0; i < old.size(); i++) {
                String o = old.get(i);
                String arg = o.substring(o.indexOf(' ') + 1);
                if (KILLS.containsKey(arg)) {
                    assertEquals("CMD " + KILLS.get(arg), now.get(i), "SO" + n + " step " + i);
                    changed++;
                } else {
                    assertEquals(o, now.get(i), "SO" + n + " step " + i);
                }
            }
        }
        assertEquals(10, changed, "the ten drop kills, and nothing else");
        assertEquals(steps(row("recovery-chronos", "RC1")), steps(row(GATE, "RC1R")));
        assertEquals(steps(row("recovery-chronos", "CH1")), steps(row(GATE, "CH1R")));
    }

    /** SAFETY's shape: no wound, no spawn; six NoAI zombies; ONE ask, SO3R's, 3600 ticks, the frozen wording. */
    @Test
    void oneAsk_noWound_everyMobFrozen() {
        List<Scenario.Step> all = loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).toList();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        List<String> summons = all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && st.arg().trim().startsWith("summon "))
                .map(Scenario.Step::arg).toList();
        assertEquals(6, summons.size());
        summons.forEach(s -> assertTrue(s.startsWith("summon zombie ~2 ~ ~0 {NoAI:1b,"), s));
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(List.of(row("souls", "SO3").steps().stream().filter(st -> st.verb() == Scenario.Verb.ASK).findFirst()
                .orElseThrow().arg()), asks);
        assertTrue(asks.getFirst().startsWith("1 3600 "));
    }

    /** Every kill the gate sends is one of four known forms; none is a selector with x=, y= or z=. */
    @Test
    void everyKillIsAKnownBoundedForm() {
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD || !st.arg().contains("kill @e[")) continue;
                String a = st.arg().trim();
                boolean known = KILLS.containsValue(a) || a.equals("kill @e[tag=selftest,distance=..64]")
                        || a.matches("kill @e\\[type=minecraft:[a-z]+,distance=\\.\\.64,tag=!selftest]");
                assertTrue(known, s.row() + ": " + a);
                assertFalse(a.matches(".*[\\[,][xyz]=.*"), s.row() + ": a selector position takes no ~ (READ: readDouble)");
            }
        }
    }

    /**
     * G3: THE CONSOLE PARSE CHECK'S LIST IS THE GATE'S OWN. Every distinct command the gate sends appears, verbatim, in
     * GATE-souls-2.md's PARSE CHECK table (between its two markers), and the table holds the pre-fix control form.
     */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-souls-2.md"), StandardCharsets.UTF_8).replace("\r", "");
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
        assertTrue(sent.size() >= 40, "control: the gate's commands were collected, " + sent.size());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
