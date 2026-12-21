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
 * GATE-sixth-update (the seat's brief "G6", 2026-12-20): typed ALONE; the shipped scenario loads with every step parsed and
 * its file found by the loader's exact name; lint clean; every row stages itself (SC2, SC3 and SC4 each cast their own two
 * wolves, 400 ticks apart, because the two copies share one cooldown); nothing is aimed at him and every mob is NoAI; fall damage is OFF; ONE ask, FG2, while he
 * holds the Blast Fungus; the one block placed is saved first and taken down; SH3 puts him off the trail before any mark's
 * first burn; the parse table carries every command the gate sends.
 */
class GateSixthUpdateCommandTest {

    static final String GATE = "sixth-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-sixth-update.md");
    static final List<String> ROWS = List.of("BP1", "BP2", "BP3", "BP4", "BP5", "BP6", "BP8", "FG1", "FG2", "SC1", "SC2",
            "SC3", "SC4", "SC5", "SC6", "SH1", "SH2", "SH3", "PU1", "PU2", "IB1", "IB2", "UB1", "UB2", "UB3", "MD1", "EN1", "EN2",
            "EN3", "EN4", "EN5", "EN6", "AR1", "AR2");

    /** PU2's one hit: no attacker (no by clause), a world cause (FALL), one body by type. The file's only damage command. */
    static final String PU2_HIT = "CMD damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateSixthUpdateCommandTest.class.getClassLoader()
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
    void typedAlone_setupThenTheThirtyFourRows_theFileFoundInTheLoadersCase() {
        assertEquals(34, ROWS.size());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
        assertTrue(GateSixthUpdateCommandTest.class.getClassLoader().getResource("selftest/GATE-sixth-update.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        int steps = loaded().gates().get(GATE).stream().mapToInt(s -> s.steps().size()).sum();
        assertEquals(steps, all().size());
        assertTrue(steps > 1000, "control: the steps were read, not an empty file (" + steps + ")");
    }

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
        assertTrue(setup.contains("CMD gamerule fall_damage false"), "the safety belt under every dash");
        assertFalse(all().contains("CMD gamerule fall_damage true"), "never turned back on inside the run");
        assertFalse(all().stream().anyMatch(s -> s.startsWith("CMD weather ") && !s.equals("CMD weather clear")),
                "no rain: a wet body would change BP's lines, and rain wets him too");
        assertTrue(setup.contains("CMD p leave"), "he starts in no party");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
        int level = setup.indexOf("CMD rpg playerxp set @s 13 levels");
        assertTrue(level > 0 && setup.get(level + 1).equals("WAIT 40"), "/enchanting needs 10: staged, read 40 later");
    }

    /** Every row: back to the stand, the inventory and his state cleared (every cooldown, every summon), his accessories. */
    @Test
    void everyRowStagesItself_fromAClearedCooldown() {
        for (String row : ROWS) {
            List<String> st = steps(row);
            assertFalse(st.stream().anyMatch(x -> x.startsWith("AFTER ")), row + " chains on no row");
            assertEquals("RETURN ", st.get(0), row);
            assertTrue(st.get(1).startsWith("WAIT "), row);
            // AMENDMENT 1 (A, the seat, 2026-12-21): clear_inventory empties slots 0 to 35 only, so the off hand is emptied
            // too, or an earlier row's crit charm (CritModifierItems reads every EquipmentSlot) rides into this one.
            assertEquals(List.of("CLEAR_INVENTORY ", OFFHAND_CLEAR, "CLEAR_STATE ", "ACCESSORY clear"), st.subList(2, 6), row);
        }
    }

    static final String OFFHAND_CLEAR = "CMD item replace entity @s weapon.offhand with minecraft:air";

    /** Nothing aimed at him; every summoned mob NoAI; no lava, fire or water; one damage command, PU2's, on his wolf. */
    @Test
    void safety_nothingIsAimedAtHim_everyMobNoAi_noLavaFireOrWater() {
        for (String s : all()) {
            if (s.startsWith("CMD damage")) assertEquals(PU2_HIT, s);
            assertFalse(s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            assertFalse(s.startsWith("CMD rpg mobdamage"), s);
            if (s.startsWith("CMD effect ")) {
                assertTrue(s.equals("CMD effect give @s minecraft:slowness 60 0 true")
                        || s.equals("CMD effect clear @s minecraft:slowness"), "PU1's one harmless status: " + s);
            }
            assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("water"), s);
            assertFalse(s.startsWith("CMD rpg apply scorch"), "no burn staged by the dev route on anything");
            if (s.startsWith("CMD summon zombie") || s.startsWith("CMD summon wither_skeleton")) {
                assertTrue(s.contains("NoAI:1b"), s);
            } else if (s.startsWith("CMD summon ")) {
                assertTrue(s.startsWith("CMD summon experience_orb "), "the only other summon: MD1's orbs: " + s);
            }
        }
        assertEquals(List.of(PU2_HIT), all().stream().filter(s -> s.startsWith("CMD damage")).toList());
        assertEquals(0, all().stream().filter(s -> s.startsWith("SPAWN ")).count(), "no spawn step");
        assertEquals(new TreeSet<>(List.of("ATTACK wa", "ATTACK l6", "ATTACK u1")),
                new TreeSet<>(all().stream().filter(s -> s.startsWith("ATTACK ")).toList()),
                "the only driven melee: SC4 on his own wolf, EN6 and UB1 on NoAI bodies");
    }

    /** ONE ask, FG2, while he holds the Blast Fungus. */
    @Test
    void oneAsk_inFg2_whileHeHoldsTheBlastFungus() {
        List<String> asks = all().stream().filter(s -> s.startsWith("ASK ")).toList();
        assertEquals(1, asks.size());
        List<String> st = steps("FG2");
        int hold = st.indexOf("HOLD blast_fungus");
        int ask = st.indexOf(asks.getFirst());
        assertTrue(hold > 0 && hold < ask, st.toString());
        assertTrue(asks.getFirst().startsWith("ASK 1 3600 words ") && asks.getFirst().endsWith("?"), asks.getFirst());
        assertEquals("ASK", st.getLast().substring(0, 3), "the ask is the row's last step: nothing changes his hand after it");
    }

    /** The one block placed (UB3's stone) is saved first and taken down in its row; no fill. */
    @Test
    void theOneBlockSavedFirst_andTakenDownInItsRow() {
        List<String> st = steps("UB3");
        int save = st.indexOf("SAVE_BLOCKS 2 0 0 2 0 0");
        int build = st.indexOf("CMD setblock ~2 ~ ~ minecraft:stone");
        int down = st.indexOf("CMD setblock ~2 ~ ~ minecraft:air");
        assertTrue(save >= 0 && save < build && build < down, st.toString());
        for (String s : all()) {
            assertFalse(s.startsWith("CMD fill "), s);
            if (s.startsWith("CMD setblock ")) assertTrue(st.contains(s), "a block placed outside UB3: " + s);
        }
    }

    /** SH3: he is put 4 south of where he landed 14 ticks after the press, before any trail mark's first burn (age 20). */
    @Test
    void sh3_offTheTrailBeforeAnyMarksFirstBurn() {
        List<String> st = steps("SH3");
        int swing = st.indexOf("SWING ");
        int tp = st.indexOf(SH3_OFF_THE_TRAIL);
        assertTrue(swing > 0 && tp > swing, st.toString());
        long waits = st.subList(swing, tp).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
        assertEquals(14, waits);
        assertTrue(waits + 2 < 20, "the stone decides one tick late and the dash runs a tick after: the earliest mark is laid "
                + "at the press + 2, so its first burn is at the press + 22");
    }

    /**
     * AMENDMENT 1 (D, the seat, 2026-12-21): the step off the trail is 9 blocks south, more than TrailPath.MAX_STEP (8.0),
     * so the path ends with no walk whether or not the dash had ended. align xz puts him on z + 9.5 of his block's floor,
     * so the step is more than 8.5 whatever his z was inside the block (GateSixthUpdateNumbersTest executes the path).
     */
    static final String SH3_OFF_THE_TRAIL = "CMD execute align xz positioned ~0.5 ~ ~9.5 run tp @s ~ ~ ~ -90 0";

    /**
     * AMENDMENT 1 (B, the seat, 2026-12-21): no body is killed by command while scorched, except BP8's v8 (the row's own
     * reading). A scorched body's death blasts whatever killed it (RpgListeners.onEntityDeath), and a spent pool ends the
     * status (DotStatus: the tick returns !spent, so RepeatingTask stops). So every kill of a body that took fire waits out
     * its pool: these are the waits between the row's last fire and the kill, against the pool's last payment
     * (GateSixthUpdateNumbersTest.noBodyIsKilledWhileScorched_theWaitsCoverTheLastPayment).
     */
    @Test
    void theScorchedBodiesAreKilledOnlyAfterTheirPools() {
        assertEquals(200, waitsBetween("BP4", "USE right_click", 2, "CMD kill @e[tag=n4,distance=..16]"));
        assertEquals(200, waitsBetween("BP6", "USE right_click", 1, "CMD kill @e[tag=nb6,distance=..16]"));
        assertEquals(260, waitsBetween("SH3", "SWING ", 1, "CMD kill @e[tag=e3,distance=..48]"));
        assertEquals(160, waitsBetween("BP1", "USE right_click", 1, "CMD kill @e[tag=v1,distance=..16]"));
        assertEquals(150, waitsBetween("BP2", "USE right_click", 2, "CMD kill @e[tag=v2,distance=..16]"));
        assertEquals(10, waitsBetween("BP8", "USE right_click", 1, "CMD kill @e[tag=v8,distance=..16]"),
                "v8 is killed while scorched ON PURPOSE: its blast is the row's reading");
    }

    /** The waits from the n-th occurrence of {@code from} to the first {@code to} after it. */
    static long waitsBetween(String row, String from, int nth, String to) {
        List<String> st = steps(row);
        int i = -1;
        for (int k = 0; k < nth; k++) i = st.subList(i + 1, st.size()).indexOf(from) + i + 1;
        int j = st.subList(i, st.size()).indexOf(to) + i;
        assertTrue(i >= 0 && j > i, row + " " + st);
        return st.subList(i, j).stream().filter(s -> s.startsWith("WAIT ")).mapToLong(s -> Long.parseLong(s.substring(5))).sum();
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
        assertTrue(files.contains("GateSixthUpdateCommandTest") && files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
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
        assertEquals(List.of(), sent.stream().filter(GateSixthUpdateCommandTest::vanilla)
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
        System.out.println("G6CMDS distinct=" + sent.size() + " ours=" + sent.stream().filter(c -> !vanilla(c)).count());
    }

    /** Ours: the plugin's own commands, checked by the console's answer, never wrapped in an execute. */
    static boolean vanilla(String c) {
        return !(c.startsWith("rpg ") || c.equals("enchanting") || c.equals("build") || c.startsWith("p "));
    }
}
