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
 * GATE-eighth-update (the seat's brief "G8", 2026-12-24): typed ALONE; the shipped scenario loads with every step parsed and
 * its file found by the loader's exact name; lint clean; every row stages itself; every zombie is NoAI, or keeps its AI with
 * attack 0 and speed 0 and is killed in its row; no damage command at all; fall damage is OFF; ONE ask, in TB1, with the
 * Tattered Bow held; no block is placed; every stand and body is a line of the gate's coordinate table; Gunslinger and every
 * summon are over before their row ends; the parse table carries every command the gate sends.
 */
class GateEighthUpdateCommandTest {

    static final String GATE = "eighth-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-eighth-update.md");
    static final List<String> ROWS = List.of("TB1", "TB2", "BQ1", "BQ3", "BQ4", "BQ5", "BQ6", "BQ7", "BF1", "BF2", "BF3",
            "BF4", "HZ1", "HZ2", "HZ3", "HZ4", "HZ5", "GS1", "GS2", "GS3", "GS5", "GS6", "OG1", "OG2", "OG3", "OG4", "OG6",
            "OG7", "OG8", "RS1", "RC1", "RC2", "RC3", "WB1");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateEighthUpdateCommandTest.class.getClassLoader()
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

    /** The waits between two step positions of one row. */
    static long waits(List<String> st, int from, int to) {
        return st.subList(from, to).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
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
    void typedAlone_setupThenTheThirtyFourRows_theFileFoundInTheLoadersCase() {
        assertEquals(34, ROWS.size());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateEighthUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-eighth-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        assertTrue(all().size() > 1000, "control: the steps were read, not an empty file (" + all().size() + ")");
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
        assertTrue(setup.contains("CMD gamerule fall_damage false"), "the belt under the Recall's dash");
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
            assertTrue(st.contains("CMD rpg playerxp set @s 1 levels"), row + " stages his level");
        }
    }

    /** Every zombie NoAI, or AI with attack 0 AND speed 0 and killed in its row; no damage command; no other summon or mob. */
    @Test
    void safety_everyMobNoAiOrHarmless_noDamageCommand_noBlock() {
        List<String> lured = new ArrayList<>();
        for (String row : ROWS) {
            for (String s : steps(row)) {
                assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s")
                        || s.startsWith("CMD rpg mobdamage") || s.startsWith("CMD rpg apply") || s.startsWith("CMD rpg fight"), s);
                assertFalse(s.startsWith("CMD setblock") || s.startsWith("CMD fill") || s.startsWith("SAVE_BLOCKS"), s);
                assertFalse(s.startsWith("SPAWN ") || s.startsWith("DETONATE ") || s.startsWith("POUNCE "), s);
                if (s.startsWith("CMD effect ")) {
                    assertTrue(s.equals("CMD effect give @s minecraft:night_vision 90 0 true")
                            || s.equals("CMD effect clear @s minecraft:night_vision"), s);
                }
                if (s.startsWith("CMD ")) assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("water")
                        || s.contains("lightning"), s);
                if (s.startsWith("CMD summon ")) {
                    assertTrue(s.startsWith("CMD summon zombie "), "no other summon: " + s);
                    String tag = s.substring(s.indexOf("Tags:[\"") + 7, s.indexOf("\",\"selftest\""));
                    assertTrue(steps(row).contains("CMD kill @e[tag=" + tag + ",distance=..48]"), row + " removes " + tag);
                    if (!s.contains("NoAI:1b")) {
                        assertTrue(s.contains("{id:\"minecraft:attack_damage\",base:0.0}")
                                && s.contains("{id:\"minecraft:movement_speed\",base:0.0}"), s);
                        lured.add(tag);
                    }
                }
            }
        }
        assertEquals(List.of("lz", "kb", "ta", "tb", "tc"), lured, "the five that keep their AI");
        assertEquals(List.of("ATTACK rs"), all().stream().filter(s -> s.startsWith("ATTACK ")).toList(),
                "the only driven melee: RS1's, on NoAI rs");
    }

    /** ONE ask, in TB1, with the Tattered Bow held, a yes the pass, its window a minute. */
    @Test
    void oneAsk_inTb1_withTheTatteredBowHeld() {
        List<String> asks = all().stream().filter(s -> s.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 1200 yesno Does the item in your hand look like a bow, and not like a purple and black cube?"), asks);
        List<String> st = steps("TB1");
        int held = st.indexOf("HOLD tattered_bow");
        int ask = st.indexOf(asks.getFirst());
        assertTrue(held > 0 && held < ask, st.toString());
        assertFalse(st.subList(held + 1, ask).stream().anyMatch(s -> s.startsWith("HOLD ")), "nothing else is held between");
        assertEquals("TB1", ROWS.getFirst(), "first, while the pack and he are fresh");
        assertEquals("CMD time set 18000", st.get(ask + 1), "the night starts again after his answer, however long it took");
    }

    /** Each Gunslinger cast is followed, in its own row, by at least its 120 ticks: it is over before the row ends. */
    @Test
    void gunslingerIsOverBeforeItsRowEnds() {
        List<String> cast = new ArrayList<>();
        for (String row : ROWS) {
            List<String> st = steps(row);
            if (!st.contains("HOLD stone")) continue;
            cast.add(row);
            int from = st.indexOf("HOLD stone") + st.subList(st.indexOf("HOLD stone"), st.size()).indexOf("SWING ");
            assertTrue(waits(st, from, st.size()) > 120, row + ": " + waits(st, from, st.size()));
        }
        assertEquals(List.of("GS1", "GS2", "GS3"), cast);
    }

    /** Each summon cast is followed, in its own row, by a clear_state, which removes it. */
    @Test
    void everySummonIsRemovedInItsRow() {
        List<String> cast = new ArrayList<>();
        for (String row : ROWS) {
            List<String> st = steps(row);
            if (!row.startsWith("OG") || !st.contains("USE ")) continue;
            cast.add(row);
            assertTrue(st.lastIndexOf("CLEAR_STATE ") > st.lastIndexOf("USE "), row);
        }
        assertEquals(List.of("OG1", "OG2", "OG3", "OG4", "OG6", "OG7"), cast);
    }

    /** OG3 (A1.5): kb's place is read before the cast, so a read always precedes the first hit, ordered or not. */
    @Test
    void og3_kbIsReadBeforeTheCast() {
        List<String> st = steps("OG3");
        int cast = st.indexOf("USE ");
        assertTrue(st.indexOf("PROBE_AT kb") > 0 && st.indexOf("PROBE_AT kb") < cast, st.toString());
        assertEquals(46, st.stream().filter("PROBE_AT kb"::equals).count(), "one before, five in the 10 ticks after, forty round the hits");
    }

    /** Each Haze row waits out its last haze (80 ticks) after its last killing shot, or ends it by a shot. */
    @Test
    void noHazeRowEndsInvisible() {
        for (String row : List.of("HZ1", "HZ2", "HZ4")) {
            List<String> st = steps(row);
            long after = waits(st, st.lastIndexOf("RELEASE 20"), st.size());
            assertTrue(after > 80 + 10, row + ": " + after);
            assertTrue(st.lastIndexOf("PROBE_INVISIBILITY ") > st.lastIndexOf("RELEASE 20"), row + " reads it gone");
        }
        assertEquals(3, steps("HZ3").stream().filter(s -> s.equals("RELEASE 20")).count(), "the second shot ends it");
    }

    /** The coordinate table and the scenario agree: every body and every stand of a row is in that row's line. */
    @Test
    void theCoordinateTableNamesEveryBodyAndStand_insideTheBox() throws IOException {
        String md = doc();
        String table = md.substring(md.indexOf("## THE COORDINATE TABLE"), md.indexOf("## SAFETY"));
        int bodies = 0;
        Pattern put = Pattern.compile("CMD execute align xz positioned ~(-?[0-9.]+) ~ ~(-?[0-9.]+) run tp (@s|@e\\[tag=(\\w+),.*]) .*");
        for (String row : ROWS) {
            for (String s : steps(row)) {
                Matcher m = put.matcher(s);
                if (!m.matches()) continue;
                int dx = (int) Math.floor(Double.parseDouble(m.group(1)));
                int dz = (int) Math.floor(Double.parseDouble(m.group(2)));
                assertTrue(dx >= -2 && dx <= 45 && dz >= -13 && dz <= 13, s);
                if (m.group(4) == null && dx == 0 && dz == 0) continue;   // F, every row's stand
                String cell = (m.group(4) == null ? "stand" : m.group(4)) + " (" + dx + ", " + dz + ")";
                String line = table.lines().filter(l -> l.startsWith("| " + row + " |")).findFirst().orElseThrow();
                assertTrue(line.contains(cell), row + " names " + cell + ": " + line);
                bodies++;
            }
        }
        assertEquals(25, bodies, "control: every placing was read");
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
        assertTrue(files.contains("GateEighthUpdateCommandTest") && files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
        TreeSet<String> named = new TreeSet<>();
        Matcher m = Pattern.compile("\\b([A-Z][A-Za-z0-9]*Test)\\b").matcher(doc());
        while (m.find()) named.add(m.group(1));
        assertTrue(named.size() > 25, "control: the pattern read the document (" + named.size() + ")");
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
        assertEquals(List.of(), sent.stream().filter(GateEighthUpdateCommandTest::vanilla)
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
        System.out.println("G8CMDS distinct=" + sent.size() + " ours=" + sent.stream().filter(c -> !vanilla(c)).count());
    }

    /** Ours: the plugin's own commands, checked by the console's answer, never wrapped in an execute. */
    static boolean vanilla(String c) {
        return !(c.startsWith("rpg ") || c.equals("build") || c.startsWith("p "));
    }
}
