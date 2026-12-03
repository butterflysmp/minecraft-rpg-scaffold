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
 * GATE-catalogue's SHAPE, held on the scenario file: typed alone, every row self-staged and lint-clean, nothing wounds
 * him, the one ask at the end, each row's discoveries staged, CT3's discovery by the shipped path, and every command in
 * the gate's parse table. Each test names its rule.
 */
class CatalogueGateCommandTest {

    static final String GATE = "catalogue";
    static final List<String> ROWS = List.of("SB2R", "CT1", "CT2", "CT4", "CT5", "CT3");
    static final String ASK = "ASK 1 3600 Did the Catalogue show ??? for things you have not found, and the real item once"
            + " you had it?";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> CatalogueGateCommandTest.class.getClassLoader()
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
        return c.startsWith("rpg ") || c.equals("catalogue") || c.equals("menu") || c.equals("party") || c.startsWith("party ");
    }

    /** Typed alone: the setup, then the six rows in order; the pad is the setup's. */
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

    /** Lint-clean, and every row stages itself: inventory, state, accessories, his level. */
    @Test
    void lintClean_everyRowSelfStaged() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "), r);
            assertTrue(st.contains("CMD rpg playerxp set @s 1 levels"), r + ": level 1, staged");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        // The verb, not its argument: YAML reads `on` as a boolean, and SelfTestDrivers' TRACE arm ignores the argument.
        assertTrue(setup.stream().anyMatch(s -> s.startsWith("TRACE ")),
                "the sidebar's SIDEBAR sent line, SB2R's tick, is written only while tracing");
    }

    /** SAFETY 0.000: no rpg damage, no damage command, no mob summoned; every kill bounded. */
    @Test
    void safety_nothingWoundsHim_noMob() {
        List<String> all = all();
        assertTrue(all.stream().noneMatch(c -> c.startsWith("CMD rpg damage") || c.startsWith("CMD damage ")
                || c.startsWith("CMD summon ") || c.startsWith("SPAWN") || c.startsWith("CMD kill @s")));
        for (String c : all) {
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=selftest,distance=\\.\\.64]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
    }

    /** ONE ask, the brief's words, in CT3 (the last row), after the list is read with the item found; no tell. */
    @Test
    void theOneAsk_atTheEnd_withTheListOpen() {
        assertEquals(List.of(ASK), all().stream().filter(c -> c.startsWith("ASK ")).toList());
        assertEquals("CT3", ROWS.getLast());
        List<String> ct3 = steps("CT3");
        int ask = ct3.indexOf(ASK);
        assertEquals("DUMP menu", ct3.get(ask - 1), "the ask follows the list's last read, with the screen still open");
        assertTrue(ct3.lastIndexOf("CMD rpg give iron_helmet") < ask);
        assertTrue(all().stream().noneMatch(c -> c.startsWith("TELL ")));
    }

    /**
     * His real Catalogue is not the row's: every row that reads the list stages its discoveries first (clear, then add);
     * CT3's discovery is by the shipped path (rpg give into his inventory), never by the staging command.
     */
    @Test
    void eachRowStagesItsDiscoveries_andCt3DiscoversByTheShippedPath() {
        for (String r : List.of("CT2", "CT4", "CT5", "CT3")) {
            List<String> st = steps(r);
            int clear = st.indexOf("CMD rpg catalogue clear");
            int open = st.indexOf("CMD catalogue");
            assertTrue(clear >= 0 && clear < open, r + ": cleared before the list opens");
        }
        List<String> ct3 = steps("CT3");
        assertTrue(ct3.stream().noneMatch(c -> c.startsWith("CMD rpg catalogue add")), "CT3 discovers by holding");
        assertEquals(2, ct3.stream().filter(c -> c.equals("CMD rpg give iron_helmet")).count(), "two copies");
    }

    /** CT4 steps the Category button with a LEFT click and back with a RIGHT click, the new verb. */
    @Test
    void ct4_leftThenRight() {
        List<String> ct4 = steps("CT4");
        int left = ct4.indexOf("CLICK Category:");
        int right = ct4.indexOf("CLICK_RIGHT Category:");
        assertTrue(left >= 0 && right > left);
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-catalogue.md"), StandardCharsets.UTF_8)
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
