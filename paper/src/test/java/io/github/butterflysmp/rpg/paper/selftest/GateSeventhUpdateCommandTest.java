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
 * GATE-seventh-update (the seat's brief "G7", 2026-12-22): typed ALONE; the shipped scenario loads with every step parsed and
 * its file found by the loader's exact name; lint clean; every row stages itself; every zombie is NoAI, or keeps its AI with
 * attack 0 and speed 0 (the lured ones); the four damage commands carry no player credit and none can select him; fall damage
 * is OFF; ONE ask, in BH8, while the Swarm III hive stands; every placed block is saved first; the parse table carries every
 * command the gate sends.
 */
class GateSeventhUpdateCommandTest {

    static final String GATE = "seventh-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-seventh-update.md");
    static final List<String> ROWS = List.of("BH8", "BH1", "BH7", "BH9", "LV1", "LV3", "LV4", "TB1", "TB2", "TB3", "BC1",
            "BS1", "BS2", "BS3", "SL1", "EY1", "FR1", "MS1", "SL2", "MK1", "AB1", "FB1", "FB2", "MB1", "BT1", "FG1",
            "IN1", "RG1", "ST1", "ST2");

    /** The file's only damage commands: each by TYPE (and the hive's tag), none with a player behind it. */
    static final List<String> HITS = List.of(
            "CMD damage @e[type=minecraft:bee,distance=..8,limit=1,sort=nearest] 40 minecraft:starve",
            "CMD damage @e[type=minecraft:pig,tag=rpg_summon_hive,distance=..8,limit=1,sort=nearest] 40 minecraft:fall",
            "CMD damage @e[type=minecraft:mannequin,tag=rpg_decoy_body,distance=..4,limit=1,sort=nearest] 30 minecraft:mob_attack by @e[tag=h2,distance=..16,limit=1]",
            "CMD damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 10 minecraft:fall");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateSeventhUpdateCommandTest.class.getClassLoader()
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

    @Test
    void typedAlone_setupThenTheThirtyRows_theFileFoundInTheLoadersCase() {
        assertEquals(30, ROWS.size());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateSeventhUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-seventh-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        int steps = loaded().gates().get(GATE).stream().mapToInt(s -> s.steps().size()).sum();
        assertEquals(steps, all().size());
        assertTrue(steps > 1000, "control: the steps were read, not an empty file (" + steps + ")");
    }

    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced_fallDamageOff() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
        assertTrue(setup.contains("CMD gamerule fall_damage false"), "the belt under every dismount and the dash");
        assertFalse(all().contains("CMD gamerule fall_damage true"), "never turned back on inside the run");
        assertFalse(all().stream().anyMatch(s -> s.startsWith("CMD time set ") && !s.equals("CMD time set 18000")),
                "night throughout: no NoAI zombie burns");
        assertTrue(setup.contains("CMD p leave"), "he starts in no party");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
    }

    static final String OFFHAND_CLEAR = "CMD item replace entity @s weapon.offhand with minecraft:air";

    /** Every row: back to the stand, the inventory and his state cleared (every cooldown, every summon), his accessories. */
    @Test
    void everyRowStagesItself_fromAClearedCooldown() {
        for (String row : ROWS) {
            List<String> st = steps(row);
            assertFalse(st.stream().anyMatch(x -> x.startsWith("AFTER ")), row + " chains on no row");
            assertEquals("RETURN ", st.get(0), row);
            assertTrue(st.get(1).startsWith("WAIT "), row);
            assertEquals(List.of("CLEAR_INVENTORY ", OFFHAND_CLEAR, "CLEAR_STATE ", "ACCESSORY clear"), st.subList(2, 6), row);
        }
    }

    /**
     * Every zombie NoAI, or (lz, lz1, lz2: the lured) AI with attack_damage 0 AND movement_speed 0; no other summon; the four
     * damage commands only; no effect but BH8's night vision; no lava, fire block, lightning or water; no kill of him.
     */
    @Test
    void safety_everyMobNoAiOrHarmless_noLavaFireLightningOrWater() {
        List<String> lured = new ArrayList<>();
        for (String s : all()) {
            assertFalse(s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s") || s.startsWith("CMD rpg mobdamage"), s);
            if (s.startsWith("CMD damage")) assertTrue(HITS.contains(s), s);
            if (s.startsWith("CMD effect ")) {
                assertTrue(s.equals("CMD effect give @s minecraft:night_vision 60 0 true")
                        || s.equals("CMD effect clear @s minecraft:night_vision"), s);
            }
            if (s.startsWith("CMD ")) {
                assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("water")
                        || s.contains("lightning"), s);
                assertFalse(s.startsWith("CMD rpg apply"), s);
            }
            if (s.startsWith("CMD summon zombie")) {
                if (!s.contains("NoAI:1b")) {
                    assertTrue(s.contains("{id:\"minecraft:attack_damage\",base:0.0}")
                            && s.contains("{id:\"minecraft:movement_speed\",base:0.0}"), s);
                    lured.add(s.substring(s.indexOf("Tags:[\"") + 7, s.indexOf("\",\"selftest\"")));
                }
            } else {
                assertFalse(s.startsWith("CMD summon "), "no other summon: " + s);
            }
        }
        assertEquals(List.of("lz1", "lz2", "lz"), lured, "the three lured zombies");
        for (String tag : lured) {
            assertTrue(all().contains("CMD kill @e[tag=" + tag + ",distance=..48]"), "removed in its row: " + tag);
        }
        assertEquals(HITS.size(), new TreeSet<>(all().stream().filter(s -> s.startsWith("CMD damage")).toList()).size());
        assertEquals(0, all().stream().filter(s -> s.startsWith("SPAWN ")).count(), "no spawn step");
        assertEquals(List.of("ATTACK t3", "ATTACK t3"), all().stream().filter(s -> s.startsWith("ATTACK ")).toList(),
                "the only driven melee: LV3's and TB3's bare punch on NoAI t3");
    }

    /** ONE ask, in BH8, after the hive's cast and before its end; its timeout inside the hive's life of 960. */
    @Test
    void oneAsk_inBh8_whileTheSwarmHiveStands() {
        List<String> asks = all().stream().filter(s -> s.startsWith("ASK ")).toList();
        assertEquals(1, asks.size());
        List<String> st = steps("BH8");
        int use = st.indexOf("USE ");
        int ask = st.indexOf(asks.getFirst());
        assertTrue(use > 0 && use < ask, st.toString());
        assertTrue(asks.getFirst().startsWith("ASK 1 800 yesno Is ") && asks.getFirst().endsWith("?"), asks.getFirst());
        long before = st.subList(use, ask).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
        assertTrue(before + 800 < 960, "the hive outlasts the ask's window: " + before + " + 800");
        // G7 amendment 1, A10: the last probe lands at C + before + t + (the wait after the ask), t his answer time >= 0, so
        // the hive (life 960) is gone at it for EVERY t only if the wait after the ask alone is at least 960.
        int probe = ask + st.subList(ask, st.size()).indexOf("PROBE_SUMMON 32");
        assertTrue(probe > ask, st.toString());
        long after = st.subList(ask, probe).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
        assertTrue(after >= 960, "the last probe is after the hive's end whatever his answer time: " + after);
    }

    /** Every block placed is saved first in its row; nothing is placed outside FG1, ST1 and ST2. */
    @Test
    void everyBlockPlacedIsSavedFirst() {
        for (String row : ROWS) {
            List<String> st = steps(row);
            for (int i = 0; i < st.size(); i++) {
                String s = st.get(i);
                if (s.startsWith("CMD setblock ") || s.startsWith("CMD fill ")) {
                    assertTrue(st.subList(0, i).stream().anyMatch(x -> x.startsWith("SAVE_BLOCKS ")), row + ": " + s);
                    assertTrue(List.of("FG1", "ST1", "ST2").contains(row), row + ": " + s);
                }
            }
        }
    }

    /** No scorched body is killed while a blaze of his could still be feeding its pool: clear_state first, then 130. */
    @Test
    void theScorchedBodiesAreKilledAfterTheBlazeIsGoneAndTheirPools() {
        for (String row : List.of("MK1", "FB2", "MB1", "BT1")) {
            List<String> st = steps(row);
            int kill = st.indexOf(st.stream().filter(s -> s.startsWith("CMD kill ")).findFirst().orElseThrow());
            int clear = st.lastIndexOf("CLEAR_STATE ");
            assertTrue(clear > 5 && clear < kill, row);
            long waits = st.subList(clear, kill).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
            assertEquals(130, waits, row);
        }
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
        assertTrue(files.contains("GateSeventhUpdateCommandTest") && files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
        TreeSet<String> named = new TreeSet<>();
        Matcher m = Pattern.compile("\\b([A-Z][A-Za-z0-9]*Test)\\b").matcher(doc());
        while (m.find()) named.add(m.group(1));
        assertTrue(named.size() > 40, "control: the pattern read the document (" + named.size() + ")");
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
        assertEquals(List.of(), sent.stream().filter(GateSeventhUpdateCommandTest::vanilla)
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
        System.out.println("G7CMDS distinct=" + sent.size() + " ours=" + sent.stream().filter(c -> !vanilla(c)).count());
    }

    /** Ours: the plugin's own commands, checked by the console's answer, never wrapped in an execute. */
    static boolean vanilla(String c) {
        return !(c.startsWith("rpg ") || c.equals("build") || c.startsWith("p ") || c.startsWith("friend ")
                || c.startsWith("f "));
    }
}
