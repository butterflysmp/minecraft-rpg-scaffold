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
 * GATE-rideable-wolf-R (the seat's fix-round brief of 2026-12-08 and its amendment 2): typed ALONE; lint clean; every row
 * opens with the PRELUDE (the wolf moved off him before he is centred, then the first probe); SAFETY's shape (no damage
 * command at all, every mob NoAI); ONE ask, the last step; the view set one tick before every press; IN A SADDLE NOTHING
 * TELEPORTS HIM; the parse table.
 */
class GateRideableWolfRCommandTest {

    static final String GATE = "rideable-wolf-r";
    static final List<String> ROWS = List.of("RW1R", "RW2R", "RW4R", "RW5R", "RW7R");
    /** The prelude every row opens with, word for word: the clean, the cast, the wolf moved OFF him, then he is centred. */
    static final List<String> PRELUDE = List.of("CMD rpg playerxp set @s 2 levels", "CLEAR_INVENTORY ", "CLEAR_STATE ",
            "ACCESSORY clear", "CLASS mage", "WAIT 40", "CMD rpg maxsummons reset", "CMD rpg give bone_whistle", "WAIT 2",
            "HOLD bone_whistle", "CMD rpg gearscore set 100", "CMD rpg mana refill", "RETURN ", "WAIT 2",
            "CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", "WAIT 1", "CMD tp @s ~ ~ ~ -90 0", "WAIT 1",
            "USE ", "WAIT 1",
            "CMD execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0",
            "WAIT 5", "CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", "WAIT 5",
            "PROBE_RIDE bone_whistle");
    static final String ASK = "ASK 1 1200 After a bite, did the Bone Whistle in your hotbar show the cooldown sweep?";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateRideableWolfRCommandTest.class.getClassLoader()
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

    /** The prelude, and its first probe is the row's FIRST probe of any kind (a row whose first probe differs is VOID). */
    @Test
    void lintClean_everyRowOpensWithThePrelude_andItsProbeIsTheFirst() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) {
            assertEquals(PRELUDE, steps(r).subList(0, PRELUDE.size()), r + ": the prelude");
            assertFalse(steps(r).subList(0, PRELUDE.size() - 1).stream().anyMatch(s -> s.startsWith("PROBE")), r);
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -12 24 12") && setup.contains("TRACE true"), setup.toString());
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /**
     * SAFETY's shape: NO damage command at all, nothing kills him; every mob (five zombies, one cow, two wither
     * skeletons at the Knell's scale) is NoAI and tagged; every kill is bounded. One ask, the gate's last step; two tells.
     */
    @Test
    void safety_noDamageAtAll_everyMobNoAI_oneAskAtTheEnd() {
        List<String> all = all();
        int summons = 0;
        for (String c : all) {
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s") || c.startsWith("CMD damage "), c);
            if (c.startsWith("CMD summon ")) {
                summons++;
                assertTrue((c.startsWith("CMD summon zombie ") || c.startsWith("CMD summon cow ")
                        || c.startsWith("CMD summon wither_skeleton ")) && c.contains("NoAI:1b") && c.contains("\"selftest\"]"), c);
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        assertEquals(8, summons, "a1, a2, w1, t1 (RW1R), b1, c4, r7z, r7t");
        assertEquals(2, all.stream().filter(c -> c.startsWith("CMD summon wither_skeleton ")).count(), "t1 and r7t");
        assertTrue(all.stream().filter(c -> c.startsWith("CMD summon wither_skeleton "))
                .allMatch(c -> c.contains("{id:\"minecraft:scale\",base:1.6}")), "both at the Knell's scale");
        List<String> asks = all.stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of(ASK), asks);
        assertEquals(ASK, steps("RW7R").getLast(), "the ask is the gate's last step");
        assertEquals(1, steps("RW4R").stream().filter(c -> c.startsWith("TELL ")).count());
        assertEquals(1, steps("RW7R").stream().filter(c -> c.startsWith("TELL ")).count());
        assertEquals(2, all.stream().filter(c -> c.startsWith("TELL ")).count());
        assertTrue(steps("RW7R").contains("TELL Ride it yourself. Right-click your wolf with an empty hand. Ride with W A S D."
                + " Switch to the Bone Whistle, left-click, and watch the whistle in your hotbar. Press Space. Then press"
                + " Shift to get off before the time ends."), "the brief's SEAT PLACEHOLDER wording, verbatim");
    }

    /** IN A SADDLE NOTHING TELEPORTS HIM: between the MOUNT and the step that ends the ride, no tp of him, no aim, no return. */
    @Test
    void inASaddle_noTeleport_hisViewByRotateOnly() {
        for (String r : List.of("RW4R", "RW5R")) {
            List<String> st = steps(r);
            int mount = st.indexOf("MOUNT bone_whistle");
            assertTrue(mount > 0, r);
            int end = r.equals("RW5R") ? st.lastIndexOf("USE ") : st.indexOf("SNEAK on");
            assertTrue(end > mount, r);
            for (String s : st.subList(mount + 1, end)) {
                assertFalse(s.startsWith("CMD tp @s") || s.startsWith("AIM") || s.startsWith("RETURN")
                        || s.contains("run tp @s"), r + ": a teleport in the saddle: " + s);
            }
            assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(mount - 2, mount), r + ": faced east, then on");
            assertTrue(st.subList(0, mount).contains("HOLD empty"), r + ": an empty hand at the mount");
        }
        for (String r : List.of("RW1R", "RW2R", "RW7R")) assertFalse(steps(r).contains("MOUNT bone_whistle"), r);
    }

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
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-rideable-wolf-R.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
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
