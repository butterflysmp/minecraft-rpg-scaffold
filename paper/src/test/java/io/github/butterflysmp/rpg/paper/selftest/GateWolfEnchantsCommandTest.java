package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-wolf-enchants (the seat's brief of 2026-12-10, PART D): typed ALONE; lint clean; every whistle row opens with
 * GATE-rideable-wolf-R's PRELUDE word for word (the SE rows with their enchants between the refill and the return); G1's
 * shape (every staged body placed by its own line one tick after its summon, and read by {@code probe_at} after it); G2's
 * document (every VOID clause names the bound number it protects; {@code him=} and {@code body_yaw=} only REPORTED); G5's
 * list (every restated clause names its source); SAFETY's shape; ONE ask, the last step; the view set one tick before every
 * press; IN A SADDLE NOTHING TELEPORTS HIM; the parse table.
 */
class GateWolfEnchantsCommandTest {

    static final String GATE = "wolf-enchants";
    static final List<String> ROWS = List.of("RW1R2", "RW2R2", "RW4R2", "RW5R2", "SE1", "SE2", "SE3", "SE4", "SE5", "RW7R2");
    /** Every row that casts the whistle opens with the prelude; SE2 casts the lantern and has none. */
    static final List<String> WHISTLE_ROWS = ROWS.stream().filter(r -> !r.equals("SE2")).toList();
    static final String ASK = "ASK 1 1200 After a bite, did the Bone Whistle in your hotbar show the cooldown sweep?";
    static final String TELL = "The next two rows ride your wolf for you: keep your hands off your mouse and keys until I ask"
            + " you to ride it yourself.";
    /** G1's ONE form, the brief's: {@code execute align xz positioned ~<dx+0.5> ~ ~<dz+0.5> run tp @e[tag=<t>,...] ~ ~ ~ 90 0}. */
    static final Pattern PLACING = Pattern.compile("^CMD execute align xz positioned ~(-?[0-9.]+) ~ ~(-?[0-9.]+) run tp "
            + "@e\\[tag=([a-z0-9]+),distance=\\.\\.16,limit=1] ~ ~ ~ 90 0$");
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-wolf-enchants.md");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateWolfEnchantsCommandTest.class.getClassLoader()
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

    /** The tag of each {@code summon} in the row, in order, with its step index. */
    static Map<String, Integer> summons(String row) {
        Map<String, Integer> out = new LinkedHashMap<>();
        List<String> st = steps(row);
        for (int i = 0; i < st.size(); i++) {
            if (!st.get(i).startsWith("CMD summon ")) continue;
            List<String> tags = ScenarioLint.summon(st.get(i).substring(4)).orElseThrow().tags();
            out.put(tags.stream().filter(t -> !t.equals("selftest")).findFirst().orElseThrow(), i);
        }
        return out;
    }

    /** The step index of each G1 placing line in the row, by its tag. */
    static Map<String, Integer> placings(String row) {
        Map<String, Integer> out = new LinkedHashMap<>();
        List<String> st = steps(row);
        for (int i = 0; i < st.size(); i++) {
            Matcher m = PLACING.matcher(st.get(i));
            if (m.matches()) assertNull(out.put(m.group(3), i), row + ": one placing line per body, " + m.group(3));
        }
        return out;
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

    /** GATE-rideable-wolf-R's OWN prelude list; the SE rows insert only their enchants, between the refill and the return. */
    @Test
    void lintClean_everyWhistleRowOpensWithThePrelude_andItsProbeIsTheFirst() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> prelude = GateRideableWolfRCommandTest.PRELUDE;
        for (String r : WHISTLE_ROWS) {
            List<String> st = steps(r);
            int probe = st.indexOf("PROBE_RIDE bone_whistle");
            assertEquals(prelude, st.subList(0, probe + 1).stream().filter(s -> !s.startsWith("CMD rpg enchant ")).toList(),
                    r + ": the prelude");
            assertFalse(st.subList(0, probe).stream().anyMatch(s -> s.startsWith("PROBE")), r + ": its probe is the first");
            List<String> enchants = st.stream().filter(s -> s.startsWith("CMD rpg enchant ")).toList();
            assertEquals(enchants, st.subList(st.indexOf("CMD rpg mana refill") + 1, st.indexOf("RETURN ")), r);
            assertEquals(r.startsWith("SE"), !enchants.isEmpty(), r + ": only the SE rows enchant");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -12 24 12") && setup.contains("TRACE true"), setup.toString());
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /**
     * G1, ITS SHAPE: every body a row summons has exactly one placing line in the brief's form, ONE tick after its summon,
     * and a {@code probe_at} of its tag after the placing and before the row's first act on it (an order, a press, a mount,
     * a hit). A body with no placing line is red. The level distances are executed in the Numbers test.
     */
    @Test
    void g1_everyStagedBodyIsPlacedOneTickAfterItsSummon_andProbedAfter() {
        int bodies = 0;
        for (String r : ROWS) {
            List<String> st = steps(r);
            Map<String, Integer> summoned = summons(r);
            Map<String, Integer> placed = placings(r);
            assertEquals(summoned.keySet(), placed.keySet(), r + ": every body summoned is placed, and only those");
            for (var e : summoned.entrySet()) {
                bodies++;
                int place = placed.get(e.getKey());
                assertTrue(place > e.getValue(), r + " " + e.getKey());
                assertEquals(1, BlazeLanternGateArithmeticTest.ticksBetween(st, e.getValue(), place),
                        r + " " + e.getKey() + ": placed one tick after its summon");
                int probe = st.indexOf("PROBE_AT " + e.getKey());
                assertTrue(probe > place, r + " " + e.getKey() + ": probed AFTER the placing");
                assertTrue(BlazeLanternGateArithmeticTest.ticksBetween(st, place, probe) >= 1, r + " " + e.getKey());
                for (int i = place + 1; i < probe; i++) {
                    String s = st.get(i);
                    assertFalse(s.startsWith("AIM") || s.equals("RELOAD ") || s.startsWith("MOUNT") || s.startsWith("CMD damage"),
                            r + " " + e.getKey() + ": acted on before its probe: " + s);
                }
            }
        }
        assertEquals(14, bodies, "a1 a2 w1 t1, b1, c4, s1a, p3 q3, q4, p5 q5, r7z r7t");
    }

    /** Where the gate as approved ends: what is appended after a boot (readings, rulings) begins with this heading. */
    static final String READINGS_HEADING = "## THE BOOT'S READINGS";

    /**
     * THE GATE AS APPROVED (the seat's F1, 2026-12-10): the document from its first line to the line before the first line
     * that begins {@link #READINGS_HEADING}; with no such line, the whole document. What is appended below it is a reading
     * or a ruling, never a prediction, so G2 does not read it.
     */
    static String asApproved(String md) {
        List<String> lines = md.lines().toList();
        int cut = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(READINGS_HEADING)) {
                cut = i;
                break;
            }
        }
        return String.join("\n", lines.subList(0, cut));
    }

    /** G2's two checks over one part of a document: how many VOID lines it read, and every line either check finds red. */
    record G2(int voids, List<String> bad) {
    }

    static G2 g2(String part) {
        int voids = 0;
        List<String> bad = new ArrayList<>();
        for (String line : part.split("\n")) {
            if (line.contains("VOID")) {
                voids++;
                if (!line.matches(".*protects `[^`]+`.*")) bad.add(line);
            }
            if ((line.contains("`him=") || line.contains("`body_yaw=")) && !line.contains("REPORTED")) bad.add(line);
        }
        return new G2(voids, bad);
    }

    /**
     * G2: every VOID clause in THE GATE AS APPROVED ({@link #asApproved}) names the bound number it protects, as
     * {@code protects `<name>`}. A VOID clause that names none is red. {@code him=} and {@code body_yaw=} are REPORTED
     * wherever they are named, never bound. Until 2026-12-10 it read the whole document, and the boot's readings (appended
     * below the heading) turned it red on {@code cbcab4e2}.
     */
    @Test
    void g2_everyVoidClauseNamesTheBoundNumberItProtects_himAndYawOnlyReported() throws IOException {
        String md = asApproved(doc());
        G2 r = g2(md);
        assertEquals(List.of(), r.bad());
        assertTrue(r.voids() >= ROWS.size(), "control: each row carries a VOID clause, " + r.voids());
        assertTrue(md.contains("BOUND: `body_at=<X+2>.500 201.000 <Z>.500`"), "the prelude's one bound number, verbatim");
    }

    /**
     * F2, THE CUT IS NOT BLIND: a VOID line that names no {@code protects}, and a {@code him=} line not REPORTED, are red
     * ABOVE the readings heading and not below it; a document with no heading is read whole; and the real document is
     * cut where its readings begin (read whole, G2 is red on the readings' lines, as CI was on {@code cbcab4e2}).
     */
    @Test
    void g2_readsTheGateAsApproved_aLineAboveTheReadingsHeadingIsRed_belowItIsNot() throws IOException {
        String head = "# GATE\n- VOID clauses: the body moved, protects `body_at`.\n";
        String voidLine = "- VOID clauses: not met.";
        String himLine = "- `him=106.5 201.0 -3.5`, bound.";
        String readings = READINGS_HEADING + " (CC, a date)\n";

        G2 above = g2(asApproved(head + voidLine + "\n" + himLine + "\n" + readings + "a reading\n"));
        assertEquals(List.of(voidLine, himLine), above.bad(), "above the heading: G2a and G2b both red");
        assertEquals(2, above.voids());

        G2 below = g2(asApproved(head + readings + voidLine + "\n" + himLine + "\n"));
        assertEquals(List.of(), below.bad(), "below the heading: not read");
        assertEquals(1, below.voids(), "control: the part above it was read");

        String noHeading = head + voidLine + "\n";
        assertEquals(noHeading.strip(), asApproved(noHeading), "no heading: the whole document");

        String md = doc();
        String part = asApproved(md);
        assertTrue(part.length() < md.length() && md.substring(part.length()).strip().startsWith(READINGS_HEADING),
                "the real document is cut at its readings heading");
        assertFalse(g2(md).bad().isEmpty(), "control: read whole, the readings' lines are red");
    }

    /**
     * G5: the document lists every restated clause, old and new, each with its source (an executed test named in
     * backticks, or a READ). A restatement with no source is red.
     */
    @Test
    void g5_everyRestatedClauseNamesItsSource() throws IOException {
        String md = doc();
        int from = md.indexOf("<!-- RESTATED-BEGIN -->");
        int to = md.indexOf("<!-- RESTATED-END -->");
        assertTrue(from > 0 && to > from);
        List<String> rows = md.substring(from, to).lines().filter(l -> l.startsWith("| ") && !l.startsWith("| row ")
                && !l.startsWith("|---")).toList();
        assertTrue(rows.size() >= 8, "control: the list is read, " + rows.size());
        for (String l : rows) {
            String[] c = l.split("\\|");
            assertEquals(5, c.length, "four cells, no bar inside one: " + l);
            assertTrue(ROWS.contains(c[1].trim()) || c[1].trim().equals("every row"), l);
            assertFalse(c[2].isBlank() || c[3].isBlank(), "old and new: " + l);
            assertTrue(c[4].matches(".*(test `[A-Za-z0-9_#]+`|READ).*"), "its source: " + l);
        }
    }

    /**
     * SAFETY's shape: no {@code rpg damage}, no {@code kill @s}; every {@code damage} is a NoAI zombie's scripted melee, at
     * HIM three times (q3, q4, q5), else at the wolf by type (p3, p5); every mob NoAI and tagged; every kill bounded. One
     * ask, the gate's last step; two tells and his own-hands tell.
     */
    @Test
    void safety_threeHitsAtHim_everyMobNoAI_oneAskAtTheEnd() {
        List<String> all = all();
        List<String> atHim = new ArrayList<>();
        int atWolf = 0;
        int summons = 0;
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
                assertTrue((c.startsWith("CMD summon zombie ") || c.startsWith("CMD summon cow ")
                        || c.startsWith("CMD summon wither_skeleton ")) && c.contains("NoAI:1b") && c.contains("\"selftest\"]"), c);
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
        assertEquals(14, summons);
        assertEquals(List.of(ASK), all.stream().filter(c -> c.startsWith("ASK ")).toList());
        assertEquals(ASK, steps("RW7R2").getLast(), "THE ONE ASK is the gate's last step");
        assertEquals(List.of("TELL " + TELL, "TELL " + TELL), all.stream().filter(c -> c.startsWith("TELL The next")).toList());
        assertTrue(steps("RW4R2").contains("TELL " + TELL) && steps("SE4").contains("TELL " + TELL));
        assertEquals(3, all.stream().filter(c -> c.startsWith("TELL ")).count());
    }

    /** IN A SADDLE NOTHING TELEPORTS HIM: from the MOUNT to the step that ends the ride. */
    @Test
    void inASaddle_noTeleport_hisViewByRotateOnly() {
        for (String r : List.of("RW4R2", "RW5R2", "SE4", "SE5")) {
            List<String> st = steps(r);
            int mount = st.indexOf("MOUNT bone_whistle");
            assertTrue(mount > 0, r);
            int end = switch (r) {
                case "RW5R2" -> st.lastIndexOf("USE ");
                case "SE5" -> st.size();
                default -> st.indexOf("SNEAK on");
            };
            assertTrue(end > mount, r);
            for (String s : st.subList(mount + 1, end)) {
                assertFalse(s.startsWith("CMD tp @s") || s.startsWith("AIM") || s.startsWith("RETURN")
                        || s.contains("run tp @s"), r + ": a teleport in the saddle: " + s);
            }
            assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(mount - 2, mount), r + ": faced east, then on");
            assertTrue(st.subList(0, mount).contains("HOLD empty"), r + ": an empty hand at the mount");
        }
        for (String r : List.of("RW1R2", "RW2R2", "SE1", "SE2", "SE3", "RW7R2")) assertFalse(steps(r).contains("MOUNT bone_whistle"), r);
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
