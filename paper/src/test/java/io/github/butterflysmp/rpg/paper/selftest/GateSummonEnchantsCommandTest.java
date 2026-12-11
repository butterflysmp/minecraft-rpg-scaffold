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
 * GATE-summon-enchants (the seat's brief of 2026-12-08, PR d): typed ALONE; lint clean; every whistle row opens with
 * GATE-rideable-wolf-R's PRELUDE, word for word, with its enchants inserted between {@code rpg mana refill} and
 * {@code return} (they are captured at the cast); SAFETY's shape (three hits aimed at him, each a NoAI zombie's scripted
 * melee; every other hit names the wolf by type; every mob NoAI); NO ask; the view set one tick before every press; IN A
 * SADDLE NOTHING TELEPORTS HIM; the parse table.
 */
class GateSummonEnchantsCommandTest {

    static final String GATE = "summon-enchants";
    static final List<String> ROWS = List.of("SE1", "SE2", "SE3", "SE4", "SE5");
    static final List<String> WHISTLE_ROWS = List.of("SE1", "SE3", "SE4", "SE5");
    static final String TELL = "The next two rows ride your wolf for you: keep your hands off your mouse and keys until the"
            + " test ends.";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateSummonEnchantsCommandTest.class.getClassLoader()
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

    /**
     * The prelude, GATE-rideable-wolf-R's OWN list, with only the row's {@code rpg enchant} lines inserted, all of them
     * after {@code rpg mana refill} and before {@code return}, so before the cast. Its first probe is the row's first.
     */
    @Test
    void lintClean_everyWhistleRowOpensWithThePrelude_theEnchantsBeforeTheCast() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> prelude = GateRideableWolfRCommandTest.PRELUDE;
        for (String r : WHISTLE_ROWS) {
            List<String> st = steps(r);
            int probe = st.indexOf("PROBE_RIDE bone_whistle");
            assertEquals(prelude, st.subList(0, probe + 1).stream().filter(s -> !s.startsWith("CMD rpg enchant ")).toList(),
                    r + ": the prelude");
            assertFalse(st.subList(0, probe).stream().anyMatch(s -> s.startsWith("PROBE")), r);
            int refill = st.indexOf("CMD rpg mana refill");
            int ret = st.indexOf("RETURN ");
            List<String> enchants = st.stream().filter(s -> s.startsWith("CMD rpg enchant ")).toList();
            assertEquals(enchants, st.subList(refill + 1, ret), r + ": the enchants, between the refill and the return");
            assertEquals("CMD rpg enchant clear", enchants.getFirst(), r);
            assertEquals("CMD rpg enchant show", enchants.getLast(), r);
            assertTrue(ret < st.indexOf("USE "), r + ": before the cast");
        }
        assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 empower", "CMD rpg enchant level 0 0 3",
                "CMD rpg enchant active 0 0", "CMD rpg enchant candidate 1 thick_skin", "CMD rpg enchant level 1 0 3",
                "CMD rpg enchant active 1 0", "CMD rpg enchant show"), enchants("SE1"));
        assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 empower", "CMD rpg enchant level 0 0 3",
                "CMD rpg enchant active 0 0", "CMD rpg enchant show"), enchants("SE2"));
        for (String r : List.of("SE3", "SE4")) {
            assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 soul_bond",
                    "CMD rpg enchant level 0 0 3", "CMD rpg enchant active 0 0", "CMD rpg enchant show"), enchants(r), r);
        }
        assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 soul_bond", "CMD rpg enchant level 0 0 1",
                "CMD rpg enchant active 0 0", "CMD rpg enchant show"), enchants("SE5"));
        List<String> se2 = steps("SE2");
        assertTrue(se2.indexOf("HOLD blaze_lantern") < se2.indexOf("CMD rpg enchant clear")
                && se2.indexOf("RETURN ") < se2.indexOf("USE "), "SE2: the lantern enchanted, then cast");
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -12 24 12") && setup.contains("TRACE true"), setup.toString());
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    private static List<String> enchants(String row) {
        return steps(row).stream().filter(s -> s.startsWith("CMD rpg enchant ")).toList();
    }

    /**
     * SAFETY's shape: no {@code rpg damage}, no {@code kill @s}; every {@code damage} is a NoAI zombie's scripted melee,
     * on HIM ({@code @s}) three times, else on the wolf named by type; every mob is a NoAI tagged zombie; every kill
     * bounded. No ask; one tell.
     */
    @Test
    void safety_threeHitsAtHim_theRestAtTheWolf_everyMobNoAI_noAsk() {
        List<String> all = all();
        int summons = 0;
        List<String> atHim = new ArrayList<>();
        int atWolf = 0;
        for (String c : all) {
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s"), c);
            if (c.startsWith("CMD damage ")) {
                assertTrue(c.matches("CMD damage (@s|@e\\[type=minecraft:wolf,distance=\\.\\.8,limit=1,sort=nearest]) [0-9.]+"
                        + " minecraft:mob_attack by @e\\[tag=[a-z0-9]+,limit=1]"), c);
                if (c.startsWith("CMD damage @s ")) atHim.add(c);
                else atWolf++;
            }
            if (c.startsWith("CMD summon ")) {
                summons++;
                assertTrue(c.startsWith("CMD summon zombie ") && c.contains("NoAI:1b") && c.contains("\"selftest\"]"), c);
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        assertEquals(List.of("CMD damage @s 0.2 minecraft:mob_attack by @e[tag=q3,limit=1]",
                "CMD damage @s 0.2 minecraft:mob_attack by @e[tag=q4,limit=1]",
                "CMD damage @s 0.2 minecraft:mob_attack by @e[tag=q5,limit=1]"), atHim);
        assertEquals(2, atWolf, "SE3's p3 and SE5's p5");
        assertEquals(6, summons, "s1a, p3, q3, q4, p5, q5");
        assertEquals(0, all.stream().filter(c -> c.startsWith("ASK ")).count());
        assertEquals(List.of("TELL " + TELL), all.stream().filter(c -> c.startsWith("TELL ")).toList());
        assertTrue(steps("SE4").contains("TELL " + TELL));
    }

    /** IN A SADDLE NOTHING TELEPORTS HIM: from the MOUNT to the Shift (SE4) or the row's end (SE5). */
    @Test
    void inASaddle_noTeleport() {
        for (String r : List.of("SE4", "SE5")) {
            List<String> st = steps(r);
            int mount = st.indexOf("MOUNT bone_whistle");
            assertTrue(mount > 0, r);
            int end = r.equals("SE4") ? st.indexOf("SNEAK on") : st.size();
            assertTrue(end > mount, r);
            for (String s : st.subList(mount + 1, end)) {
                assertFalse(s.startsWith("CMD tp @s") || s.startsWith("AIM") || s.startsWith("RETURN")
                        || s.contains("run tp @s"), r + ": a teleport in the saddle: " + s);
            }
            assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(mount - 2, mount), r + ": faced east, then on");
            assertTrue(st.subList(0, mount).contains("HOLD empty"), r + ": an empty hand at the mount");
            assertTrue(st.subList(mount, end).stream().anyMatch(s -> s.startsWith("CMD damage @s ")), r + ": his hit, seated");
        }
        for (String r : List.of("SE1", "SE2", "SE3")) assertFalse(steps(r).contains("MOUNT bone_whistle"), r);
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
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-summon-enchants.md"), StandardCharsets.UTF_8)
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
