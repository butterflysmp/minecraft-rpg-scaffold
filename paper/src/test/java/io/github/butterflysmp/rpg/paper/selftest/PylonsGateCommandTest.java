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
 * GATE-pylons' SHAPE, held on the scenario file: typed alone, every row self-staged (no pylon of his at its start) and
 * lint-clean, SAFETY's one wound, the one ask at the end beside his pylon, every travel by the screen's click, RF1's
 * order, and every command in the gate's parse table. Each test names its rule.
 */
class PylonsGateCommandTest {

    static final String GATE = "pylons";
    static final List<String> ROWS = List.of("PY1", "PY2", "PY3", "PY4", "PY5", "RF1", "PY6");
    static final String ASK = "ASK 1 3600 Does the pylon look like a small glowing portal?";
    static final String PYLON = "CLICK BaronVonYeetus's Pylon";
    static final String RIFT = "CLICK BaronVonYeetus's Rift";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> PylonsGateCommandTest.class.getClassLoader()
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

    static boolean isOurs(String c) {
        return c.startsWith("rpg ") || c.equals("rifts") || c.startsWith("pylon ") || c.startsWith("party ");
    }

    @Test
    void typedAlone_theRowsInOrder() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> queue = SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList();
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue);
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
    }

    /** Lint-clean; every row stages itself and starts with no pylon of his, at F facing east, level 1. */
    @Test
    void lintClean_everyRowSelfStaged() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "), r);
            assertTrue(st.contains("CMD rpg playerxp set @s 1 levels"), r);
            int remove = st.indexOf("CMD pylon remove");
            int face = st.indexOf("CMD tp @s ~ ~ ~ -90 0");
            int firstPlace = Math.max(st.indexOf("CMD pylon place"), st.indexOf("CMD rpg fight rift nodragon"));
            assertTrue(remove >= 0 && face > remove && firstPlace > face, r + ": no pylon of his, facing east, then staged");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        assertTrue(setup.stream().anyMatch(s -> s.startsWith("TRACE ")),
                "WAYPOINT, CHANNEL and MARKER lines are written only while tracing");
        assertTrue(setup.contains("CMD pylon remove") && setup.contains("CMD rpg fight rift remove"));
    }

    /** SAFETY: ONE wound, PY3's rpg damage 15; no other damage command, no mob; every kill bounded. */
    @Test
    void safety_theOneWound_inPy3() {
        List<String> all = all();
        assertEquals(List.of("CMD rpg damage 15"), all.stream().filter(c -> c.startsWith("CMD rpg damage")).toList());
        assertTrue(steps("PY3").contains("CMD rpg damage 15"));
        assertTrue(all.stream().noneMatch(c -> c.startsWith("CMD damage ") || c.startsWith("CMD summon ")
                || c.startsWith("SPAWN") || c.startsWith("CMD kill @s") || c.contains("rpg fight land")
                || c.contains("rpg fight enter") || c.equals("CMD rpg fight rift")));
        for (String c : all) {
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=selftest,distance=\\.\\.64]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
    }

    /** ONE ask, the brief's words, at the end of PY6 (the last row), after the probe that reads the one marker. */
    @Test
    void theOneAsk_atTheEnd_besideHisPylon() {
        assertEquals(List.of(ASK), all().stream().filter(c -> c.startsWith("ASK ")).toList());
        assertEquals("PY6", ROWS.getLast());
        List<String> py6 = steps("PY6");
        int ask = py6.indexOf(ASK);
        assertEquals(py6.size() - 1, ask, "the last step of the run");
        assertTrue(py6.indexOf("CMD tp @s ~-3 ~ ~ -90 0") < ask && py6.lastIndexOf("CMD pylon place") < ask);
        assertTrue(all().stream().noneMatch(c -> c.startsWith("TELL ")));
    }

    /** Every travel starts from the screen's own click (the shipped path), never a command. */
    @Test
    void everyTravelIsTheScreensClick() {
        for (String r : List.of("PY2", "PY3", "PY4")) {
            List<String> st = steps(r);
            int open = st.indexOf("CMD rifts");
            int click = st.indexOf(PYLON);
            assertTrue(open >= 0 && click > open, r);
        }
        assertEquals(2, steps("PY3").stream().filter(PYLON::equals).count(), "two channels in PY3");
        assertTrue(steps("PY4").indexOf("CMD rpg waypoint uses pylon 1") < steps("PY4").indexOf(PYLON));
    }

    /** RF1's order: opened without the dragon, read with no instance, entered by the click, read, refused, left, read. */
    @Test
    void rf1_inTheRulingsOrder() {
        List<String> rf = steps("RF1");
        int open = rf.indexOf("CMD rpg fight rift nodragon");
        int noFight = rf.indexOf("CMD rpg fight probe");
        int listed = rf.indexOf("DUMP menu");
        int click = rf.indexOf(RIFT);
        int second = rf.lastIndexOf("CMD rpg fight rift nodragon");
        int leave = rf.indexOf("CMD rpg fight leave");
        int gone = rf.lastIndexOf("DUMP menu");
        assertTrue(open >= 0 && noFight > open && listed > noFight && click > listed && second > click
                && leave > second && gone > leave, String.valueOf(rf));
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-pylons.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from);
        String table = md.substring(from, to);
        TreeSet<String> sent = sentCommands();
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find());
        assertEquals(Integer.parseInt(m.group(1)), sent.size());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList());
        assertEquals(List.of(), sent.stream().filter(c -> !isOurs(c))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
        assertFalse(md.contains("nothing else writes"), "the withdrawn blanket clause (GATE-tools ruling 1)");
    }

    static TreeSet<String> sentCommands() {
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        return sent;
    }
}
