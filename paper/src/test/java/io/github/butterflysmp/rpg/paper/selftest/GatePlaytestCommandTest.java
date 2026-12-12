package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-playtest (the seat's brief, Playtest part 2, 2026-12-11): typed ALONE; lint clean; MW1's one body keeps its AI with
 * attack_damage 0 and movement_speed 0 and is placed by G1 one tick after its summon and read by {@code probe_at} after
 * it; an Iron Sword; nothing aims at him and there is no ask; the parse table carries every command the gate sends.
 */
class GatePlaytestCommandTest {

    static final String GATE = "playtest";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-playtest.md");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GatePlaytestCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    static List<String> steps(String row) {
        return loaded().gates().get(GATE).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps()
                .stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    static List<String> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).map(st -> st.verb() + " " + st.arg())
                .toList();
    }

    static String doc() throws IOException {
        return Files.readString(DOC, StandardCharsets.UTF_8).replace("\r", "");
    }

    @Test
    void typedAlone_setupThenMW1() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> queue = SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList();
        assertEquals(List.of(GATE + "#setup", GATE + "#MW1"), queue);
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
    }

    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
    }

    /** The pad rule for a body that must move, and G1: placed one tick after its summon, probed after the placing. */
    @Test
    void mw1_oneBodyKeepsItsAi_harmless_placedByG1_probedAfter() {
        List<String> st = steps("MW1");
        List<Integer> summons = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("CMD summon ")) summons.add(i);
        assertEquals(1, summons.size(), "one body");
        String summon = st.get(summons.getFirst());
        assertFalse(summon.contains("NoAI"), "it keeps its AI: a NoAI mob never moves under a push");
        assertTrue(summon.contains("{id:\"minecraft:attack_damage\",base:0.0}"), summon);
        assertTrue(summon.contains("{id:\"minecraft:movement_speed\",base:0.0}"), summon);
        assertTrue(summon.contains("Tags:[\"m1\",\"selftest\"]"), summon);
        int s = summons.getFirst();
        assertEquals("WAIT 1", st.get(s + 1));
        assertEquals("CMD execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0",
                st.get(s + 2));
        int firstProbeAt = st.indexOf("PROBE_AT m1");
        assertTrue(firstProbeAt > s + 2 && firstProbeAt < st.indexOf("ATTACK m1"), "probed after the placing, before the hit");
        assertTrue(st.contains("HOLD iron_sword") && st.indexOf("HOLD iron_sword") < st.indexOf("ATTACK m1"));
        assertEquals(3, st.stream().filter("ATTACK m1"::equals).count());
    }

    /** Every attack is preceded by its turn ONE tick before (the press rule), and no probe shares an attack's tick. */
    @Test
    void mw1_everyAttackAfterItsTurn_oneTickBefore() {
        List<String> st = steps("MW1");
        for (int i = 0; i < st.size(); i++) {
            if (!st.get(i).equals("ATTACK m1")) continue;
            assertEquals("WAIT 1", st.get(i - 1), "attack " + i);
            assertEquals("AIM m1", st.get(i - 2), "attack " + i);
            assertTrue(st.get(i + 1).startsWith("WAIT "), "nothing in the attack's own tick after it");
        }
    }

    /** Nothing aims a hit at him, and there is no ask. */
    @Test
    void safety_nothingAimsAtHim_noAsk() {
        for (String s : all()) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            assertFalse(s.startsWith("ASK"), s);
        }
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = doc();
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from);
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find());
        assertEquals(Integer.parseInt(m.group(1)), sent.size());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList());
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg "))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
