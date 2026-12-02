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
 * GATE-parties (the seat's brief of 2026-12-02): typed ALONE; lint clean; every row self-staged; SAFETY 15.000's shape (one
 * wound, rpg damage 15 in PT3; one damage command, on his wolf; every mob NoAI); ONE ask, at the end of PT3; a row that
 * leaves him in a party ends by taking him out; the parse table.
 */
class PartiesGateCommandTest {

    static final String GATE = "parties";
    static final List<String> ROWS = List.of("SB1", "SB2", "PT1", "PT2", "TL1AR", "PT3");

    static final String WOLF_WOUND = "CMD damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1"
            + " minecraft:mob_attack by @e[tag=tw,limit=1]";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> PartiesGateCommandTest.class.getClassLoader()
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
        return c.startsWith("rpg ") || c.equals("recipes") || c.equals("party") || c.startsWith("party ");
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

    @Test
    void lintClean_everyRowSelfStaged() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "), r);
            assertTrue(st.stream().anyMatch(x -> x.startsWith("CMD rpg playerxp set @s ")), r + ": his level, staged");
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r);
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
        assertTrue(setup.contains("CMD party leave"), "the setup starts him in no party");
    }

    /** SAFETY 15.000's shape: one rpg damage (15, PT3); one damage command, on his wolf; every mob NoAI and tagged. */
    @Test
    void safety_oneWound_everyMobNoAI() {
        List<String> all = all();
        assertEquals(List.of("CMD rpg damage 15"), all.stream().filter(c -> c.startsWith("CMD rpg damage")).toList());
        assertEquals(List.of(WOLF_WOUND), all.stream().filter(c -> c.startsWith("CMD damage ")).toList());
        assertTrue(all.stream().noneMatch(c -> c.startsWith("CMD kill @s")));
        for (String c : all) {
            if (c.startsWith("CMD summon ")) assertTrue(c.contains("NoAI:1b") && c.contains("\"selftest\"]"), c);
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        assertEquals(2, all.stream().filter(c -> c.startsWith("CMD summon ")).count(), "PT3's pz and tw alone");
    }

    /** ONE ask, the brief's words, at the end of PT3 (the last row), while he is in a party of one; no tell. */
    @Test
    void theOneAsk_atTheEnd() {
        List<String> asks = all().stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 3600 Is there a sidebar on the right with your level, gear score, XP and a Party list"
                + " with your name?"), asks);
        assertEquals("PT3", ROWS.getLast());
        List<String> pt3 = steps("PT3");
        int ask = pt3.indexOf(asks.getFirst());
        assertTrue(pt3.indexOf("CMD party create") < ask && ask < pt3.lastIndexOf("CMD party leave"));
        assertTrue(all().stream().noneMatch(c -> c.startsWith("TELL ")));
    }

    /** A row that leaves him in a party ends by taking him out: after each row's last create, a leave or a disband. */
    @Test
    void noRowLeavesHimInAParty() {
        for (String r : ROWS) {
            List<String> st = steps(r);
            int create = st.lastIndexOf("CMD party create");
            if (create < 0) continue;
            int out = Math.max(st.lastIndexOf("CMD party leave"), st.lastIndexOf("CMD party disband"));
            assertTrue(out > create, r + ": out after the last create");
        }
    }

    /** The backstop: the run's restore ends any party a row left him in, and names it on RESTORED (party=). */
    @Test
    void noPartyOutlivesARun_theRestoreSaysSo() throws IOException {
        List<String> run = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "selftest", "SelfTestRun.java"), StandardCharsets.UTF_8);
        assertTrue(run.stream().map(String::trim)
                .anyMatch(l -> l.equals("restored += \" party=\" + service.leaveParty(player.getUniqueId());")));
        List<String> plugin = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "RpgPlugin.java"), StandardCharsets.UTF_8);
        assertTrue(plugin.stream().map(String::trim).anyMatch(l -> l.equals("selfTest.bindLeaveParty(id -> parties.book().leave(id).outcome()")));
        assertTrue(plugin.stream().map(String::trim).anyMatch(l -> l.equals("selfTest.bindSidebar(sidebar::lastSent);")));
    }

    /** Every sidebar reading is the new verb, after at least one wait since the change it reads (no read in its tick). */
    @Test
    void everySidebarRead_waitsAfterTheStepBefore() {
        for (String r : ROWS) {
            List<String> st = steps(r);
            for (int i = 0; i < st.size(); i++) {
                if (st.get(i).equals("PROBE_SIDEBAR ")) assertTrue(st.get(i - 1).startsWith("WAIT "), r + " step " + i);
            }
        }
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-parties.md"), StandardCharsets.UTF_8)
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
