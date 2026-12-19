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
 * GATE-fourth-update (the seat's brief "G4" and its amendment 1, 2026-12-19): typed ALONE; the shipped scenario loads with
 * every step parsed and its file found by the loader's exact name; lint clean; every row stages itself; nothing is aimed
 * at him and every mob but VE2's is NoAI; the two drivers of amendment 1 are used by the rows it names and by no other;
 * the dismount is read on the ground first; NO ask (HS1 is UNREAD); the parse table carries every command the gate sends.
 */
class GateFourthUpdateCommandTest {

    static final String GATE = "fourth-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-fourth-update.md");
    static final List<String> ROWS = List.of("DU1", "DU2", "DU3", "WG1", "WG2", "WG3", "WG4", "TL1", "TL2", "TL3", "AR1",
            "AR2", "AR3", "AR4", "AR5", "EN1", "EN2", "EN3", "EN4", "EN5", "EN7", "EN8", "EN9", "FK1", "FK2", "SW1", "SW2",
            "RF1", "WV1", "WV2", "WV3", "VE1", "VE2", "VE3", "SP1", "SP2", "HS2");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateFourthUpdateCommandTest.class.getClassLoader()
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

    /** The name Ben types finds the file in the loader's own case, and every step parsed (no refusal). */
    @Test
    void typedAlone_setupThenTheThirtySevenRows_theFileFoundInTheLoadersCase() {
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateFourthUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-fourth-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        int steps = loaded().gates().get(GATE).stream().mapToInt(s -> s.steps().size()).sum();
        assertEquals(steps, all().size());
        assertTrue(steps > 800, "control: the steps were read, not an empty file (" + steps + ")");
    }

    /** Lint clean, every rule; the setup is the pad, the whole interior preflighted, night, clear, normal, traced, level 13. */
    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced_wornSlotsEmptied_level13() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
        assertTrue(setup.contains("CMD gamerule fall_damage true"), "amendment 2, A6: SW1 and RF1 need fall damage on (26.3's rule name, READ, javap GameRules)");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
        int level = setup.indexOf("CMD rpg playerxp set @s 13 levels");
        assertTrue(level > 0 && setup.get(level + 1).equals("WAIT 40"), "/anvil needs 7 and /enchanting 10: staged, read 40 later");
    }

    /** Every row: back to the stand, the inventory and his state cleared (every cooldown), his accessories cleared, first. */
    @Test
    void everyRowStagesItself_fromAClearedCooldown() {
        for (String row : ROWS) {
            List<String> st = steps(row);
            assertEquals("RETURN ", st.get(0), row);
            assertTrue(st.get(1).startsWith("WAIT "), row);
            assertEquals(List.of("CLEAR_INVENTORY ", "CLEAR_STATE ", "ACCESSORY clear"), st.subList(2, 5), row);
        }
        assertEquals(List.of("WAIT 40"), List.of(steps("TL2").get(1)), "TL2 waits out the tool notice's 40-tick throttle");
    }

    /** G2: nothing aimed at him; every summoned mob NoAI but VE2's e2, which keeps its AI with attack 0 and speed 0. */
    @Test
    void safety_nothingIsAimedAtHim_everyMobNoAiButE2_noLavaFireOrWater() {
        for (String s : all()) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("minecraft:water"), s);
            if (s.startsWith("CMD summon ") && !s.contains("\"e2\"")) assertTrue(s.contains("NoAI:1b"), s);
        }
        List<String> e2 = all().stream().filter(s -> s.startsWith("CMD summon ") && s.contains("\"e2\"")).toList();
        assertEquals(1, e2.size());
        assertTrue(e2.getFirst().contains("{id:\"minecraft:attack_damage\",base:0.0}")
                && e2.getFirst().contains("{id:\"minecraft:movement_speed\",base:0.0}"), e2.getFirst());
        assertTrue(all().stream().filter(s -> s.startsWith("SPAWN ")).allMatch(s -> s.contains(" frozen ")),
                "every spawn step is frozen");
    }

    /**
     * Amendment 1, A2: D1 ({@code break_block}) is used by WG2 and TL1 to TL3, D2 ({@code shift_click_material}) by AR1
     * to AR4, and by no other row. Every broken block is saved and placed by the row first.
     */
    @Test
    void theTwoDrivers_usedByTheRowsTheAmendmentNames_andNoOther() {
        for (String row : ROWS) {
            boolean breaks = steps(row).stream().anyMatch(s -> s.startsWith("BREAK_BLOCK "));
            boolean moves = steps(row).stream().anyMatch(s -> s.startsWith("SHIFT_CLICK_MATERIAL "));
            assertEquals(List.of("WG2", "TL1", "TL2", "TL3").contains(row), breaks, row);
            assertEquals(List.of("AR1", "AR2", "AR3", "AR4").contains(row), moves, row);
            if (breaks) {
                List<String> st = steps(row);
                int save = st.indexOf("SAVE_BLOCKS 2 0 0 2 0 0");
                int place = st.indexOf("CMD setblock ~2 ~ ~0 minecraft:stone");
                int brk = st.indexOf("BREAK_BLOCK 2 0 0");
                assertTrue(save >= 0 && save < place && place < brk, row + ": saved, placed, then broken");
            }
        }
        List<String> ar1 = steps("AR1");
        assertTrue(ar1.indexOf("SHIFT_CLICK bottom iron_sword") < ar1.indexOf("SHIFT_CLICK_MATERIAL iron_ingot"),
                "the worn item in the left slot FIRST");
        List<String> ar3 = steps("AR3");
        assertTrue(ar3.indexOf("SHIFT_CLICK_MATERIAL iron_ingot") < ar3.indexOf("SHIFT_CLICK bottom iron_sword"),
                "AR3a: the material with the left slot empty (the free clause)");
    }

    /** RF1: the step is saved before it is placed; no step teleports him once mounted; the dismount is read first. */
    @Test
    void rf1_theStepSavedFirst_noTeleportInTheSaddle_aProbeRideBeforeTheSneak() {
        List<String> st = steps("RF1");
        int save = st.indexOf("SAVE_BLOCKS 2 0 -1 5 3 1");
        int fill = st.indexOf("CMD fill ~2 ~ ~-1 ~5 ~3 ~1 minecraft:stone");
        assertTrue(save >= 0 && save < fill, st.toString());
        assertTrue(st.indexOf("CMD rpg playerxp set @s 1 levels") < st.indexOf("MOUNT bone_whistle"), "his maximum pinned first");
        int mount = st.indexOf("MOUNT bone_whistle");
        int on = st.indexOf("SNEAK on");
        assertTrue(st.get(on - 1).startsWith("PROBE_RIDE "), "read just before the dismount");
        for (String s : st.subList(mount, on)) {
            assertFalse(s.startsWith("AIM ") || s.startsWith("RETURN") || s.matches("CMD (execute .* run )?tp @s .*"),
                    "a teleport in the saddle: " + s);
            assertFalse(s.matches("CMD .*tp @e\\[type=minecraft:wolf.*"), "the ridden mount teleported: " + s);
        }
    }

    /** NO ask in this gate: HS1, the one hit the ask would follow, is UNREAD. HS2 is the last row. */
    @Test
    void noAsk_hs2Last() {
        assertEquals(0, all().stream().filter(s -> s.startsWith("ASK ")).count());
        assertEquals("HS2", loaded().gates().get(GATE).getLast().row());
    }

    /** Amendment 2, A3: every `...Test` the gate names is a test file at this head, in some module. */
    @Test
    void everyTestTheGateNamesExists() throws IOException {
        TreeSet<String> files = new TreeSet<>();
        for (String m : List.of("../core", "../storage", ".")) {
            Path root = Path.of(m, "src", "test", "java");
            try (var walk = Files.walk(root)) {
                walk.map(p -> p.getFileName().toString()).filter(n -> n.endsWith("Test.java"))
                        .forEach(n -> files.add(n.substring(0, n.length() - ".java".length())));
            }
        }
        assertTrue(files.contains("GateFourthUpdateCommandTest") && files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
        TreeSet<String> named = new TreeSet<>();
        Matcher m = Pattern.compile("\\b([A-Z][A-Za-z0-9]*Test)\\b").matcher(doc());
        while (m.find()) named.add(m.group(1));
        assertTrue(named.size() > 20, "control: the pattern read the document (" + named.size() + ")");
        assertEquals(List.of(), named.stream().filter(t -> !files.contains(t)).toList());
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
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("anvil") && !c.equals("enchanting"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
