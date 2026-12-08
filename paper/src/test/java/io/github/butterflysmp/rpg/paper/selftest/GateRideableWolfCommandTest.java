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
 * GATE-rideable-wolf (the seat's build brief of 2026-12-08, PR 6): typed ALONE; lint clean; every row self-staged with a
 * cast of its own; SAFETY's shape (every zombie NoAI, the ONE scripted hit lands on his wolf); ONE ask, the last step; the
 * view set one tick before every press; IN A SADDLE NOTHING TELEPORTS HIM; the parse table.
 */
class GateRideableWolfCommandTest {

    static final String GATE = "rideable-wolf";
    static final List<String> ROWS = List.of("RW1", "RW2", "RW3", "RW4", "RW5", "RW6", "RW7");
    /** RW6's one hit: a NoAI zombie's mob_attack on HIS WOLF, by type and within 8 of him (fork 6). */
    static final String WOLF_WOUND = "CMD damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1"
            + " minecraft:mob_attack by @e[tag=k6,limit=1]";
    /** The prelude every row opens with, word for word: the clean, the cast, his return, his block's centre, W. */
    static final List<String> PRELUDE = List.of("CMD rpg playerxp set @s 2 levels", "CLEAR_INVENTORY ", "CLEAR_STATE ",
            "ACCESSORY clear", "CLASS mage", "WAIT 40", "CMD rpg maxsummons reset", "CMD rpg give bone_whistle", "WAIT 2",
            "HOLD bone_whistle", "CMD rpg gearscore set 100", "CMD rpg mana refill", "CMD tp @s ~ ~ ~ -90 0", "WAIT 1", "USE ",
            "WAIT 2", "RETURN ", "WAIT 2", "CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", "WAIT 2",
            "CMD tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~2 ~ ~0 -90 0");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateRideableWolfCommandTest.class.getClassLoader()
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
    void lintClean_everyRowOpensWithThePrelude() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) assertEquals(PRELUDE, steps(r).subList(0, PRELUDE.size()), r + ": the prelude");
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -12 24 12") && setup.stream().anyMatch(s -> s.startsWith("TRACE ")), setup.toString());
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /**
     * SAFETY's shape: no step wounds him; every mob (six zombies, one cow) is NoAI and tagged; the ONE damage command is
     * RW6's, on his wolf; every kill is bounded. One ask, the gate's last step; two tells (RW3's hands off, RW7's hands on).
     */
    @Test
    void safety_noWound_everyZombieNoAI_oneAskAtTheEnd() {
        List<String> all = all();
        int summons = 0;
        for (String c : all) {
            if (c.equals(WOLF_WOUND)) continue;
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s") || c.startsWith("CMD damage "), c);
            if (c.startsWith("CMD summon ")) {
                summons++;
                assertTrue((c.startsWith("CMD summon zombie ") || c.startsWith("CMD summon cow ")) && c.contains("NoAI:1b")
                        && c.contains("\"selftest\"]"), c);
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        assertEquals(7, summons, "a1, a2, w1 (A1's cow), b1, y3, c4, k6");
        assertEquals(1, all.stream().filter(c -> c.startsWith("CMD summon cow ")).count(), "one cow, RW1's");
        assertEquals(1, all.stream().filter(WOLF_WOUND::equals).count());
        List<String> asks = all.stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 1200 Was riding the wolf smooth enough to keep as it is?"), asks);
        assertEquals(asks.getFirst(), steps("RW7").getLast(), "the ask is the gate's last step");
        assertEquals(1, steps("RW3").stream().filter(c -> c.startsWith("TELL ")).count());
        assertEquals(1, steps("RW7").stream().filter(c -> c.startsWith("TELL ")).count());
        assertEquals(2, all.stream().filter(c -> c.startsWith("TELL ")).count());
    }

    /**
     * IN A SADDLE NOTHING TELEPORTS HIM: between a MOUNT and the step that ends the ride (a sneak, RW5's recast, RW6's hit),
     * no tp of him, no aim and no return; his view is set there only by {@code rotate @s -90 0}.
     */
    @Test
    void inASaddle_noTeleport_hisViewByRotateOnly() {
        for (String r : List.of("RW3", "RW4", "RW5", "RW6")) {
            List<String> st = steps(r);
            int mount = st.indexOf("MOUNT bone_whistle");
            assertTrue(mount > 0, r);
            int end = r.equals("RW5") ? st.lastIndexOf("USE ") : r.equals("RW6") ? st.indexOf(WOLF_WOUND)
                    : st.indexOf("SNEAK on");
            assertTrue(end > mount, r);
            for (String s : st.subList(mount + 1, end)) {
                assertFalse(s.startsWith("CMD tp @s") || s.startsWith("AIM") || s.startsWith("RETURN")
                        || s.contains("run tp @s"), r + ": a teleport in the saddle: " + s);
            }
            assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(mount - 2, mount), r + ": faced east, then on");
            assertTrue(st.subList(0, mount).contains("HOLD empty"), r + ": an empty hand at the mount (fork 5)");
        }
        assertFalse(steps("RW1").contains("MOUNT bone_whistle") || steps("RW2").contains("MOUNT bone_whistle"), "alone");
        assertFalse(steps("RW7").contains("MOUNT bone_whistle"), "RW7's mount is his own right click");
    }

    /** The view set one tick before every press and every key change; no probe in a press's own tick. */
    @Test
    void everyPress_viewSetOneTickBefore_andNoProbeInItsTick() {
        for (String r : ROWS) {
            List<String> st = steps(r);
            for (int i = 0; i < st.size(); i++) {
                String s = st.get(i);
                boolean press = s.equals("USE ") || s.equals("RELOAD ") || s.startsWith("RIDE_INPUT ");
                if (!press) continue;
                List<String> before = st.subList(i - 2, i);
                assertTrue(before.equals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"))
                        || before.equals(List.of("CMD rotate @s -90 0", "WAIT 1"))
                        || before.get(1).equals("WAIT 2") && before.get(0).startsWith("AIM "), r + " step " + i + ": " + before);
                if (i + 1 < st.size()) assertFalse(st.get(i + 1).startsWith("PROBE"), r + ": no probe in a press's own tick");
            }
        }
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-rideable-wolf.md"), StandardCharsets.UTF_8)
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
