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
 * GATE-blaze-lantern (the seat's brief of 2026-12-01 and its addenda): typed after tomes-2 in one command; lint clean;
 * every row self-staged; SAFETY 0.000's shape (every mob NoAI, no wound); ONE ask, at the end; the view set one tick
 * before every press and no read in a press's own tick; BL2's waits clear each cooldown it must; the parse table.
 */
class BlazeLanternGateCommandTest {

    static final String GATE = "blaze-lantern";
    static final List<String> ROWS = List.of("CU1", "BL1", "BL2", "BL3", "BL4", "BL5", "BL6", "BL7", "BL8", "BL9");
    static final List<String> BLAZE_ROWS = List.of("BL1", "BL2", "BL3", "BL4", "BL5", "BL6", "BL7", "BL8");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> BlazeLanternGateCommandTest.class.getClassLoader()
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
    void typedAfterTomes2_inOneCommand_tomes2Untouched() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse("tomes-2+" + GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> queue = SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList();
        List<String> expected = new ArrayList<>(List.of("tomes-2#setup", "tomes-2#TB3R", "tomes-2#TH6cR", "tomes-2#TB5R",
                GATE + "#setup"));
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
            assertTrue(st.contains("CMD rpg playerxp set @s 2 levels"), r);
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r);
        }
        for (String r : BLAZE_ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CMD rpg maxsummons reset"), r + ": max summons 1, staged");
            assertTrue(st.contains("CMD rpg give blaze_lantern") && st.contains("CMD rpg gearscore set 120"), r);
            assertTrue(st.indexOf("CMD rpg gearscore set 120") < st.indexOf("USE "), r + ": scored before the cast");
            assertTrue(st.stream().filter(s -> s.startsWith("PROBE_ENTITIES ")).allMatch(s -> s.equals("PROBE_ENTITIES small_fireball 48")),
                    r + ": BL9's sample");
            assertTrue(st.contains("PROBE_ENTITIES small_fireball 48"), r + ": BL9's sample in every Blaze row");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /** SAFETY 0.000's shape: no wound; every mob summoned NoAI and tagged selftest; every kill tagged or a bounded volume. */
    @Test
    void safety_noWound_everyMobNoAI_oneAskAtTheEnd() {
        for (String c : all()) {
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s") || c.startsWith("CMD damage "), c);
            if (c.startsWith("CMD summon ")) {
                assertTrue(c.contains("NoAI:1b") && c.contains("\"selftest\"]"), c);
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]")
                        || c.equals("CMD execute positioned ~-8 ~-1 ~-8 run kill @e[type=minecraft:wolf,dx=16,dy=4,dz=16]"), c);
            }
        }
        List<String> asks = all().stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 1200 Did a small Blaze stay beside you and fire three bolts at a time?"), asks);
        assertEquals(asks.getFirst(), steps("BL9").getLast(), "the ask is the gate's last step");
        assertEquals(1, all().stream().filter(c -> c.startsWith("TELL ")).count(), "one tell, before the first bursts");
        assertTrue(steps("BL3").indexOf(all().stream().filter(c -> c.startsWith("TELL ")).findFirst().orElseThrow())
                < steps("BL3").indexOf("USE "));
    }

    /** The view set one tick before every press; mana read outside the press's tick, before and one after (K1). */
    @Test
    void everyPress_viewSetOneTickBefore_andTheManaReadsOutsideItsTick() {
        for (String r : BLAZE_ROWS) {
            List<String> st = steps(r);
            for (int i = 0; i < st.size(); i++) {
                if (!st.get(i).equals("USE ") && !st.get(i).equals("RELOAD ")) continue;
                if (st.get(i).equals("USE ")) {
                    assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(i - 2, i), r + " step " + i);
                } else {
                    assertEquals(List.of("AIM b6f", "WAIT 2"), st.subList(i - 2, i), r + ": his left click, turned first");
                }
                if (i + 1 < st.size()) assertFalse(st.get(i + 1).startsWith("PROBE"), r + ": no probe in a press's own tick");
                if (st.get(i - 3).equals("PROBE_MANA ")) {
                    assertEquals(List.of("WAIT 1", "PROBE_MANA "), st.subList(i + 1, i + 3), r + ": the read a tick after");
                }
            }
        }
        assertEquals(5, steps("BL2").stream().filter(s -> s.equals("USE ")).count(), "BL2: whistle, refused, cast, refused, replace");
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-blaze-lantern.md"), StandardCharsets.UTF_8)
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
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg "))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    static TreeSet<String> sentCommands() {
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        return sent;
    }
}
