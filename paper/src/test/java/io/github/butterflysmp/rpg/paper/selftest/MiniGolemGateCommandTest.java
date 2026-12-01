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
 * GATE-mini-golem (the seat's brief of 2026-12-01): typed ALONE; lint clean; every row self-staged; SAFETY 0.000's shape
 * (every mob NoAI but a threat that must target him, which is unarmed and still; no wound); ONE ask, at the end; the view
 * set one tick before every press and no read in a press's own tick; a threat targeted in its own summon's tick; the
 * parse table.
 */
class MiniGolemGateCommandTest {

    static final String GATE = "mini-golem";
    static final List<String> ROWS = List.of("TB3RR", "BL2R", "BL3RA", "BL3RB", "BW1", "MG1", "MG2", "MG4", "MG5", "MG6",
            "MG8", "MG7");
    static final List<String> GOLEM_ROWS = List.of("MG1", "MG4", "MG5", "MG6", "MG8", "MG7");
    static final List<String> PRESS_ROWS = List.of("BL2R", "BL3RA", "BL3RB", "BW1", "MG1", "MG4", "MG5", "MG6", "MG8", "MG7");
    static final String AI_THREAT_TAIL = ",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:200.0},"
            + "{id:\"minecraft:attack_damage\",base:0.0},{id:\"minecraft:movement_speed\",base:0.0}],Health:200.0f}";
    static final String AI_TRIGGER_TAIL = ",\"selftest\"],attributes:[{id:\"minecraft:attack_damage\",base:0.0},"
            + "{id:\"minecraft:movement_speed\",base:0.0}]}";

    /** MG8's one hit: a NoAI zombie's mob_attack on HIS GOLEM, by type and within 8 of him (ruling D). */
    static final String GOLEM_WOUND = "CMD damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1"
            + " minecraft:mob_attack by @e[tag=k8,limit=1]";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> MiniGolemGateCommandTest.class.getClassLoader()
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
            assertTrue(st.contains("CLASS mage"), r + ": a mage (no player can choose the summoner class)");
            assertTrue(st.getFirst().startsWith("CMD rpg playerxp set @s "), r + ": his level, staged first");
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r);
        }
        for (String r : GOLEM_ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CMD rpg maxsummons reset"), r + ": max summons 1, staged");
            assertTrue(st.contains("CMD rpg give mini_golem_seeds") && st.contains("CMD rpg gearscore set 120"), r);
            assertTrue(st.indexOf("CMD rpg gearscore set 120") < st.indexOf("USE "), r + ": scored before the cast");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /**
     * SAFETY 0.000's shape: no wound; every mob NoAI, but a THREAT that must target him (MG4, MG5) or a blink trigger
     * (TB3RR), which keeps its AI unarmed and still; every one targeted in its own summon's tick; every kill tagged.
     */
    @Test
    void safety_noWound_everyMobNoAIOrUnarmedAndStill_oneAskAtTheEnd() {
        List<String> all = all();
        for (int i = 0; i < all.size(); i++) {
            String c = all.get(i);
            // MG8 (ruling D): the ONE damage command, and its target is his golem by type, never him.
            if (c.equals(GOLEM_WOUND)) continue;
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s") || c.startsWith("CMD damage "), c);
            if (c.startsWith("CMD summon ")) {
                assertTrue(c.contains("\"selftest\"]"), c);
                if (!c.contains("NoAI:1b")) {
                    assertTrue(c.endsWith(AI_THREAT_TAIL) || c.endsWith(AI_TRIGGER_TAIL), "unarmed and still: " + c);
                    String tag = c.replaceAll(".*Tags:\\[\"([a-z0-9]+)\".*", "$1");
                    assertEquals("MOB_TARGET " + tag, all.get(i + 1), "targeted in its own summon's tick: " + c);
                }
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        List<String> asks = all.stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 1200 Did a small Iron Golem stand between you and a zombie, then run in and knock one into"
                + " the air?"), asks);
        assertEquals(asks.getFirst(), steps("MG7").getLast(), "the ask is the gate's last step");
        assertEquals(1, all.stream().filter(c -> c.startsWith("TELL ")).count(), "one tell, before the first golem fights");
        assertTrue(steps("MG4").indexOf(all.stream().filter(c -> c.startsWith("TELL ")).findFirst().orElseThrow())
                < steps("MG4").indexOf("USE "));
        assertTrue(steps("TB3RR").stream().noneMatch(s -> s.startsWith("ASK ")), "TB3RR: no ask in this row");
    }

    /** The view set one tick before every press; no probe in a press's own tick; mana read outside it (K1). */
    @Test
    void everyPress_viewSetOneTickBefore_andNoReadInItsTick() {
        for (String r : PRESS_ROWS) {
            List<String> st = steps(r);
            for (int i = 0; i < st.size(); i++) {
                if (!st.get(i).equals("USE ") && !st.get(i).equals("RELOAD ")) continue;
                if (st.get(i).equals("USE ")) {
                    assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(i - 2, i), r + " step " + i);
                } else {
                    assertEquals(List.of("AIM m7", "WAIT 2"), st.subList(i - 2, i), r + ": his left click, turned first");
                }
                if (i + 1 < st.size()) assertFalse(st.get(i + 1).startsWith("PROBE"), r + ": no probe in a press's own tick");
                if (st.get(i - 3).equals("PROBE_MANA ")) {
                    assertEquals(List.of("WAIT 1", "PROBE_MANA "), st.subList(i + 1, i + 3), r + ": the read a tick after");
                }
            }
        }
        assertEquals(2, steps("BW1").stream().filter(s -> s.equals("USE ")).count());
        assertEquals(2, steps("MG1").stream().filter(s -> s.equals("USE ")).count());
        assertEquals(1, steps("MG7").stream().filter(s -> s.equals("RELOAD ")).count(), "MG7: one left click");
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-mini-golem.md"), StandardCharsets.UTF_8)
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
    }

    /** Ours: {@code rpg …}, and the two player commands that open our screens ({@code enchanting}, {@code recipes}). */
    static boolean isOurs(String c) {
        return c.startsWith("rpg ") || c.equals("enchanting") || c.equals("recipes");
    }

    static TreeSet<String> sentCommands() {
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        return sent;
    }
}
