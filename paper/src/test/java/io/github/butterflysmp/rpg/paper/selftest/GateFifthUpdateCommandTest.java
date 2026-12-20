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
 * GATE-fifth-update (the seat's brief "G5", 2026-12-20): typed ALONE; the shipped scenario loads with every step parsed and
 * its file found by the loader's exact name; lint clean; every row stages itself; nothing is aimed at him and every mob but
 * VS6's e6 is NoAI; fall damage is OFF; ONE ask, inside BL3, while he rides; every wall is saved before it is built and
 * taken down in its row; the bed rows last; the parse table carries every command the gate sends.
 */
class GateFifthUpdateCommandTest {

    static final String GATE = "fifth-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-fifth-update.md");
    static final List<String> ROWS = List.of("LH1", "LH2", "RG1", "LC2", "BL1", "BL2", "BL3", "BL4", "SD1", "SD2", "SD3",
            "VS1", "VS2", "VS3", "VS4", "VS5", "VS6", "DF1", "DF2", "DF3", "DF4", "DF5", "EL1", "EL2", "EL3", "EL4", "GF1", "MR1",
            "MR2", "MR3", "MR4", "MR5", "MR6", "BF1", "BF2", "CB1", "PT1", "PT2", "PT3", "BT1", "BT3");

    /** AMENDMENT 1, A3: VS3's two hits, no attacker (no by clause), a world cause (FALL), one body each by type. */
    static final List<String> VS3_HITS = List.of(
            "CMD damage @e[type=minecraft:guardian,distance=..8,limit=1,sort=nearest] 4 minecraft:fall",
            "CMD damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateFifthUpdateCommandTest.class.getClassLoader()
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
    void typedAlone_setupThenTheFortyOneRows_theFileFoundInTheLoadersCase() {
        assertEquals(41, ROWS.size());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateFifthUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-fifth-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        int steps = loaded().gates().get(GATE).stream().mapToInt(s -> s.steps().size()).sum();
        assertEquals(steps, all().size());
        assertTrue(steps > 1000, "control: the steps were read, not an empty file (" + steps + ")");
    }

    /** Lint clean, every rule; the setup: the pad, its whole interior, night, clear, normal, traced, fall damage OFF, level 13. */
    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced_fallDamageOff_level13() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
        assertTrue(setup.contains("CMD gamerule fall_damage false"), "the safety belt under every dismount and the bed's arrival");
        assertFalse(all().contains("CMD gamerule fall_damage true"), "never turned back on inside the run");
        assertTrue(setup.contains("CMD p leave"), "he starts in no party");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
        int level = setup.indexOf("CMD rpg playerxp set @s 13 levels");
        assertTrue(level > 0 && setup.get(level + 1).equals("WAIT 40"), "/anvil needs 7 and /enchanting 10: staged, read 40 later");
    }

    /** Every row: back to the stand, the inventory and his state cleared (every cooldown, every summon), his accessories, first. */
    @Test
    void everyRowStagesItself_fromAClearedCooldown() {
        for (String row : ROWS) {
            List<String> st = steps(row);
            assertEquals("RETURN ", st.get(0), row);
            assertTrue(st.get(1).startsWith("WAIT "), row);
            assertEquals(List.of("CLEAR_INVENTORY ", "CLEAR_STATE ", "ACCESSORY clear"), st.subList(2, 5), row);
        }
    }

    /** Nothing aimed at him; every summoned mob NoAI but VS6's e6, which keeps its AI with attack 0 and speed 0. */
    @Test
    void safety_nothingIsAimedAtHim_everyMobNoAiButE6_noLavaFireOrWater() {
        for (String s : all()) {
            // AMENDMENT 1, A3 (2026-12-20): the ONLY vanilla damage commands are VS3's two, by type and distance, never
            // @s and never with a by clause (VS3 is asserted exactly below).
            if (s.startsWith("CMD damage")) assertTrue(VS3_HITS.contains(s), s);
            assertFalse(s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            assertFalse(s.startsWith("CMD rpg mobdamage") || s.startsWith("CMD effect "), s);
            assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("minecraft:water"), s);
            if (s.startsWith("CMD summon zombie")) {
                if (!s.contains("\"e6\"")) assertTrue(s.contains("NoAI:1b"), s);
            } else if (s.startsWith("CMD summon ")) {
                assertTrue(s.startsWith("CMD summon experience_orb "), "the only other summon: LC2's orb: " + s);
            }
        }
        List<String> e6 = all().stream().filter(s -> s.startsWith("CMD summon ") && s.contains("\"e6\"")).toList();
        assertEquals(1, e6.size());
        assertTrue(e6.getFirst().contains("{id:\"minecraft:attack_damage\",base:0.0}")
                && e6.getFirst().contains("{id:\"minecraft:movement_speed\",base:0.0}"), e6.getFirst());
        assertEquals(0, all().stream().filter(s -> s.startsWith("SPAWN ")).count(), "no spawn step");
        assertEquals(0, all().stream().filter(s -> s.startsWith("ATTACK ")).filter(s -> !s.matches("ATTACK s[123]")).count(),
                "the only driven melee: the three dismiss rows, on his own wolf");
    }

    /**
     * AMENDMENT 1, A3 (2026-12-20): VS3, CANNOT BE HURT WITH NO ATTACKER. The set worn and the Whistle pressed (the row
     * casts, so it may read its summons), a SUMMONPROBE, the two FALL hits (the Eye's, then the wolf's: the positive
     * control), a wait, a SUMMONPROBE; exactly these two damage commands in the whole file, and none at him.
     */
    @Test
    void vs3_theEyeAndTheWolf_oneFallHitEach_betweenTwoSummonProbes() {
        assertEquals(VS3_HITS, all().stream().filter(s -> s.startsWith("CMD damage")).toList());
        List<String> st = steps("VS3");
        int use = st.indexOf("USE ");
        int eye = st.indexOf(VS3_HITS.get(0));
        int wolf = st.indexOf(VS3_HITS.get(1));
        assertTrue(use > 0 && eye > use && wolf == eye + 1, st.toString());
        assertEquals("PROBE_SUMMON 16", st.get(eye - 1), "the first read, just before the hits");
        assertTrue(st.get(wolf + 1).startsWith("WAIT "), st.toString());
        assertEquals("PROBE_SUMMON 16", st.get(wolf + 2), "the second read, after the wait");
        for (String slot : List.of("head", "chest", "legs", "feet")) {
            assertTrue(st.indexOf("CMD item replace entity @s armor." + slot + " from entity @s weapon.mainhand") < use, slot);
        }
        assertTrue(st.contains("HOLD bone_whistle"), "the Whistle pressed: the wolf, the control");
    }

    /** ONE ask, in BL3, while he is mounted: after the mount and the bursts' wait, before the dismount. */
    @Test
    void oneAsk_insideBl3_whileMounted() {
        List<String> asks = all().stream().filter(s -> s.startsWith("ASK ")).toList();
        assertEquals(1, asks.size());
        List<String> st = steps("BL3");
        int mount = st.indexOf("MOUNT blaze_lantern");
        int ask = st.indexOf(asks.getFirst());
        int sneak = st.indexOf("SNEAK on");
        assertTrue(mount > 0 && mount < ask && ask < sneak, st.toString());
        assertTrue(asks.getFirst().startsWith("ASK 1 3600 words "), asks.getFirst());
    }

    /** BL3 and BL4: no teleport of him or of the blaze once mounted; a PROBE_RIDE just before each dismount. */
    @Test
    void theRides_noTeleportInTheSaddle_aProbeRideBeforeTheSneak() {
        for (String row : List.of("BL3", "BL4")) {
            List<String> st = steps(row);
            int mount = st.indexOf("MOUNT blaze_lantern");
            int on = st.indexOf("SNEAK on");
            assertTrue(mount > 0 && on > mount, row);
            assertTrue(st.get(on - 1).startsWith("PROBE_RIDE "), row + ": read just before the dismount");
            for (String s : st.subList(mount, on)) {
                assertFalse(s.startsWith("AIM ") || s.startsWith("RETURN") || s.matches("CMD (execute .* run )?tp @s .*"),
                        row + ": a teleport in the saddle: " + s);
                assertFalse(s.matches("CMD .*tp @e\\[type=minecraft:blaze.*"), row + ": the ridden mount teleported: " + s);
            }
        }
    }

    /** Every wall is saved before it is built and taken down in its own row; no block is placed anywhere else. */
    @Test
    void everyWallSavedFirst_andTakenDownInItsRow() {
        for (String row : List.of("BF2", "CB1")) {
            List<String> st = steps(row);
            String save = st.stream().filter(s -> s.startsWith("SAVE_BLOCKS ")).findFirst().orElseThrow();
            String build = st.stream().filter(s -> s.startsWith("CMD fill ") && s.endsWith("minecraft:stone")).findFirst().orElseThrow();
            String down = build.replace("minecraft:stone", "minecraft:air");
            assertTrue(st.indexOf(save) < st.indexOf(build) && st.indexOf(build) < st.indexOf(down), row);
        }
        for (String s : all()) {
            if (s.startsWith("CMD fill ") || s.startsWith("CMD setblock ")) {
                assertTrue(steps("BF2").contains(s) || steps("CB1").contains(s), "a block placed outside the two wall rows: " + s);
            }
        }
    }

    /** The bed rows are LAST (they move his respawn point), and each sets it by /spawnpoint at his stand first. */
    @Test
    void theBedRowsLast_eachSetsTheRespawnPointFirst() {
        var gate = loaded().gates().get(GATE);
        assertEquals("BT3", gate.getLast().row());
        assertEquals("BT1", gate.get(gate.size() - 2).row());
        for (String row : List.of("BT1", "BT3")) {
            List<String> st = steps(row);
            assertTrue(st.indexOf("CMD spawnpoint @s ~ ~ ~") < st.indexOf("CMD rifts"), row);
            assertTrue(st.indexOf("CMD rifts") < st.indexOf("CLICK Your Bed"), row);
        }
        assertTrue(all().stream().filter(s -> s.startsWith("CMD spawnpoint")).count() == 2, "only the two bed rows");
    }

    /** Every `...Test` the gate names is a test file at this head, in some module. */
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
        assertTrue(files.contains("GateFifthUpdateCommandTest") && files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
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
        // AMENDMENT 1 (2026-12-20): RECOUNTED from the file after VS3: 169 (108 vanilla, 61 ours); 167 was the value.
        assertEquals(169, sent.size());
        assertEquals(61, sent.stream().filter(c -> !vanilla(c)).count());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList());
        assertEquals(List.of(), sent.stream().filter(GateFifthUpdateCommandTest::vanilla)
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    /** Ours: the plugin's own commands, checked by the console's answer, never wrapped in an execute. */
    static boolean vanilla(String c) {
        return !(c.startsWith("rpg ") || c.equals("anvil") || c.equals("enchanting") || c.equals("rifts")
                || c.startsWith("p ") || c.startsWith("party "));
    }
}
