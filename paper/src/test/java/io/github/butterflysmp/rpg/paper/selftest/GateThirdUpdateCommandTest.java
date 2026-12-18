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
 * GATE-third-update (the seat's brief "G3", 2026-12-18): typed ALONE; the shipped scenario loads with every step parsed and
 * its file found by the loader's exact name; lint clean; every row stages itself; no step aims a hit at him; every dismount
 * is read on the ground first; ONE ask, the seat's example's words, in its own last row; the parse table carries every
 * command the gate sends.
 */
class GateThirdUpdateCommandTest {

    static final String GATE = "third-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-third-update.md");
    static final List<String> ROWS = List.of("AR1", "AR2", "AR3", "AR4", "TE1", "TE2", "TE3", "HR1", "BZ1", "BW1", "ASK1");

    /** G7: the seat's example, word for word, then the answer's form as GATE-solar-divergence's ask gives it. */
    static final String ASK = "Did you hear a growl when the wolf jumped, and a different, snapping sound when it bit? Answer: yes,"
            + " or no.";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateThirdUpdateCommandTest.class.getClassLoader()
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

    private static List<String> queue(String typed) {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(typed, l.gates());
        assertNull(parsed.refusal(), typed);
        var q = SelfTestGateList.queue(parsed, l.gates());
        assertNull(SelfTestGateList.padRefusal(q), typed);
        return q.stream().map(s -> s.gate() + "#" + s.row()).toList();
    }

    /** READ AND REPORT 4: the name Ben types finds the file in the loader's own case, and every step parsed (no refusal). */
    @Test
    void typedAlone_setupThenTheElevenRows_theFileFoundInTheLoadersCase() {
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateThirdUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-third-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        int steps = loaded().gates().get(GATE).stream().mapToInt(s -> s.steps().size()).sum();
        assertEquals(steps, all().size());
        assertTrue(steps > 300, "control: the steps were read, not an empty file (" + steps + ")");
    }

    /** Lint clean, every rule; the setup is the pad, the whole interior preflighted, night, clear, normal, traced. */
    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced_wornSlotsEmptied() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
    }

    /** Every row but the ask: back to the stand, the inventory and his state cleared, his accessories cleared, first. */
    @Test
    void everyRowStagesItself_fromAClearedCooldown() {
        for (String row : ROWS) {
            if (row.equals("ASK1")) continue;
            assertEquals(List.of("RETURN ", "WAIT 2", "CLEAR_INVENTORY ", "CLEAR_STATE ", "ACCESSORY clear"), steps(row).subList(0, 5),
                    row);
        }
        assertTrue(all().stream().noneMatch(s -> s.contains("playerxp")), "his level is READ (50), never staged");
    }

    /** G3: nothing aimed at him. No damage command, no kill of him, no hostile with AI. */
    @Test
    void safety_nothingIsAimedAtHim_everyMobIsNoAi() {
        for (String s : all()) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            if (s.startsWith("CMD summon ") && !s.startsWith("CMD summon marker ")) assertTrue(s.contains("NoAI:1b"), s);
        }
        assertEquals(2, all().stream().filter(s -> s.startsWith("CMD summon ") && !s.startsWith("CMD summon marker ")).count(),
                "z1 and c1, BZ1's");
        assertEquals(List.of("CMD summon marker ~ ~ ~ {NoAI:1b,Tags:[\"h1\",\"selftest\"]}"),
                all().stream().filter(s -> s.startsWith("CMD summon marker ")).toList(), "HR1's anchor, a marker (no AI, no body)");
    }

    /**
     * A3: a {@code probe_ride} precedes every {@code sneak: on}, AND NO MORE THAN THAT. The probe is a READING: it returns
     * at once and waits for nothing, so the dismount follows a FIXED wait whatever it reads (the waits against the sink are
     * executed in {@code GateThirdUpdateNumbersTest.a3_eachDismountsFixedWait_againstTheSink}). No step teleports him once
     * mounted.
     */
    @Test
    void aProbeRidePrecedesEverySneak_andNoTeleportInASaddle() {
        for (String row : List.of("HR1", "BZ1", "BW1")) {
            List<String> st = steps(row);
            int on = st.indexOf("SNEAK on");
            assertEquals(1, st.stream().filter("SNEAK on"::equals).count(), row);
            assertTrue(st.get(on - 1).startsWith("PROBE_RIDE "), row + ": read just before the dismount");
            int mount = st.indexOf(st.stream().filter(s -> s.startsWith("MOUNT ")).findFirst().orElseThrow());
            for (String s : st.subList(mount, on)) {
                assertFalse(s.startsWith("AIM ") || s.startsWith("RETURN") || s.matches("CMD (execute .* run )?tp @s .*"),
                        row + ": a teleport in the saddle: " + s);
            }
        }
    }

    /** HR1: the ceiling saved before it is placed (the restore puts the air back), and read after. */
    @Test
    void hr1_theCeilingIsSavedPlacedAndRead() {
        List<String> st = steps("HR1");
        int save = st.indexOf("SAVE_BLOCKS 1 3 -1 3 3 1");
        int fill = st.indexOf("CMD fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:stone");
        int read = st.indexOf("PROBE_BLOCKS STONE 1 3 -1 3 3 1");
        assertTrue(save >= 0 && save < fill && fill < read, st.toString());
        assertTrue(read < st.indexOf("USE "), "the ceiling stands before the blaze is cast");
        assertTrue(st.indexOf("CMD summon marker ~ ~ ~ {NoAI:1b,Tags:[\"h1\",\"selftest\"]}") < st.indexOf(st.stream()
                .filter(s -> s.startsWith("MOUNT ")).findFirst().orElseThrow()), "the anchor is left at F before the mount");
    }

    /**
     * A2: after the release and its ground read, BEFORE the dismount, the nine blocks go back to air by a command anchored
     * on the marker h1 (never on him: no {@code @s}, no position of his), and are READ as air before the sneak.
     */
    @Test
    void hr1_theCeilingIsAirBeforeTheDismount_anchoredOnTheMarker() {
        List<String> st = steps("HR1");
        String air = "CMD execute at @e[type=minecraft:marker,tag=h1,distance=..16,limit=1] run fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:air";
        int release = st.indexOf("RIDE_INPUT 0 0 0 0 0");
        int fill = st.indexOf(air);
        int read = st.indexOf("PROBE_BLOCKS AIR -1 2 -1 1 4 1");
        int sneak = st.indexOf("SNEAK on");
        assertTrue(release < fill && fill < read && read < sneak, st.toString());
        assertTrue(st.subList(release, fill).contains("PROBE_RIDE blaze_lantern"), "the ground read comes first");
        assertFalse(air.contains("@s"), air);
        assertEquals("CMD kill @e[tag=h1,distance=..48]", st.get(st.size() - 1), "the marker leaves with the row");
    }

    /**
     * A8: BZ1g's control. After BZ1j's window (its last read of z1), dismounted, one driven click at z1 with the lantern,
     * then a SUMMONPROBE one tick later: the order the saddle never stores, stored here.
     */
    @Test
    void bz1_theOrderControlComesAfterTheGoalsWindow() {
        List<String> st = steps("BZ1");
        int sneak = st.indexOf("SNEAK on");
        int j = st.lastIndexOf("PROBE z1 16");
        assertTrue(sneak < j, "BZ1j's window ends after the dismount");
        assertEquals(List.of("CMD rotate @s -90 0", "WAIT 1", "RELOAD ", "WAIT 1", "PROBE_SUMMON 16"), st.subList(j + 1, j + 6));
    }

    /** ONE ask, in ASK1, the last row, the seat's words; the bite and the jump it asks about are BW1's, just before. */
    @Test
    void oneAsk_last_theSeatsWords() {
        assertEquals(1, all().stream().filter(s -> s.startsWith("ASK ")).count());
        assertEquals(List.of("ASK 1 " + SelfTestAsk.DO_FIRST_TICKS + " words " + ASK), steps("ASK1"));
        assertEquals("ASK1", loaded().gates().get(GATE).getLast().row());
        List<String> bw = steps("BW1");
        assertTrue(bw.contains("RIDE_INPUT 0 0 0 0 1") && bw.contains("RELOAD "), "a driven jump and a driven bite");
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
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
