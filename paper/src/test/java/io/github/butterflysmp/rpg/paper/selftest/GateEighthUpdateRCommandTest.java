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
 * GATE-eighth-update-R (the seat's ruling 4 on GATE-eighth-update, 2026-12-24): BF3 re-run as BF3R, the one row. Typed ALONE;
 * it loads, lints clean, stages itself, holds and reads the chestplate before it wears it, summons one NoAI zombie, asks
 * nothing, and sends no command a boot has not parsed.
 */
class GateEighthUpdateRCommandTest {

    static final String GATE = "eighth-update-r";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-eighth-update-R.md");

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateEighthUpdateRCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    static List<String> steps(String gate, String row) {
        return loaded().gates().get(gate).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps()
                .stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    static List<String> row() {
        return steps(GATE, "BF3R");
    }

    static String doc() throws IOException {
        return Files.readString(DOC, StandardCharsets.UTF_8).replace("\r", "");
    }

    /** Every distinct command a gate's scenario sends. */
    private static TreeSet<String> sent(String gate) {
        TreeSet<String> out = new TreeSet<>();
        for (Scenario s : loaded().gates().get(gate)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) out.add(st.arg().trim());
        }
        return out;
    }

    @Test
    void typedAlone_theSetupThenTheOneRow_theFileFoundInTheLoadersCase() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        var q = SelfTestGateList.queue(parsed, l.gates());
        assertNull(SelfTestGateList.padRefusal(q));
        assertEquals(List.of(GATE + "#setup", GATE + "#BF3R"), q.stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertTrue(GateEighthUpdateRCommandTest.class.getClassLoader().getResource("selftest/GATE-eighth-update-r.yml") != null,
                "the file, by the exact name the loader builds from the index entry");
        assertEquals("eighth-update-R", SelfTestScenariosTest.docOf(GATE));
    }

    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = steps(GATE, "setup");
        assertEquals("PAD ", setup.getFirst());
        for (String s : List.of("PREFLIGHT -2 -13 45 13", "TRACE true", "DIFFICULTY normal", "CMD time set 18000", "CMD weather clear",
                "CMD gamerule spawn_mobs false", "CMD gamerule spawn_phantoms false", "CMD p leave")) {
            assertTrue(setup.contains(s), s + " in " + setup);
        }
    }

    /** From a cleared cooldown, level 1, his four armour slots emptied; and no ask. */
    @Test
    void theRowStagesItself_fromAClearedCooldown_andAsksNothing() {
        List<String> st = row();
        assertEquals("RETURN ", st.get(0));
        assertEquals("WAIT 2", st.get(1));
        assertEquals(List.of("CLEAR_INVENTORY ", GateEighthUpdateCommandTest.OFFHAND_CLEAR, "CLEAR_STATE ", "ACCESSORY clear",
                "CLASS ranger"), st.subList(2, 7));
        int worn = st.indexOf(WEAR);
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet")) {
            int cleared = st.indexOf("CMD item replace entity @s " + slot + " with minecraft:air");
            assertTrue(cleared > 0 && cleared < worn, slot);
        }
        assertTrue(st.contains("CMD rpg playerxp set @s 1 levels"));
        assertFalse(st.stream().anyMatch(s -> s.startsWith("ASK ") || s.startsWith("AFTER ")), "no ask, and it chains on no row");
        assertFalse(steps(GATE, "setup").stream().anyMatch(s -> s.startsWith("ASK ")));
    }

    static final String WEAR = "CMD item replace entity @s armor.chest from entity @s weapon.mainhand";

    /** The chestplate is held and read in his hand, given Soul Bank III and nothing else, worn, and read on him; then taken off. */
    @Test
    void theChestplateIsHeldAndReadBeforeItIsWorn_andReadOnHim_andTakenOff() {
        List<String> st = row();
        int give = st.indexOf("CMD rpg give iron_chestplate");
        assertTrue(give > 0, st.toString());
        assertEquals("HOLD empty", st.get(give - 1));
        assertEquals(List.of("WAIT 2", "PROBE_HELD ", "CMD rpg gearscore set 100", "CMD rpg enchant clear",
                "CMD rpg enchant candidate 0 soul_bank", "CMD rpg enchant level 0 0 3", "CMD rpg enchant active 0 0", "WAIT 2", WEAR,
                "CMD item replace entity @s weapon.mainhand with minecraft:air", "WAIT 10", "PROBE_ARMOR "), st.subList(give + 1, give + 13));
        assertEquals(1, st.stream().filter(WEAR::equals).count());
        assertTrue(st.lastIndexOf("CMD item replace entity @s armor.chest with minecraft:air") > st.lastIndexOf("CMD rpg souls"),
                "taken off after the last read");
    }

    /**
     * WHAT PUTS HIS OWN ARMOUR BACK (READ; SelfTestWornSlotsTest executes the slots' own rule): the snapshot is taken before
     * the first step, captures the five worn slots by name, and its restore writes them back, reads them back and prints them.
     */
    @Test
    void hisOwnArmourIsCapturedBeforeTheFirstStep_andWrittenBackAtEveryEnd() throws IOException {
        Path at = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "selftest");
        String run = Files.readString(at.resolve("SelfTestRun.java"), StandardCharsets.UTF_8).replace("\r", "");
        int start = run.indexOf("    void start(String what) {");
        int take = run.indexOf("snapshot = SelfTestSnapshot.take(", start), walk = run.indexOf("nextScenario();", start);
        assertTrue(start > 0 && start < take && take < walk, "captured, then the walk");
        int end = run.indexOf("    private void end(String why,");
        assertTrue(end > 0 && run.indexOf("snapshot.restore(player,", end) > end, "the one end every exit takes");
        String snap = Files.readString(at.resolve("SelfTestSnapshot.java"), StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(snap.contains("this.worn = SelfTestWornSlots.capture(wornPort(p), ItemStack::clone, SelfTestSnapshot::emptyItem);"));
        int restore = snap.indexOf("    String restore(Player p,");
        int written = snap.indexOf("String wornLine = restoreWorn(p);", restore), printed = snap.indexOf("+ \" \" + wornLine;", written);
        assertTrue(restore > 0 && restore < written && written < printed, "written back in the restore, and on its line");
        assertTrue(snap.contains("case CHEST -> inv.getChestplate();") && snap.contains("case CHEST -> inv.setChestplate(item);"));
    }

    /** One summon in the gate, a NoAI zombie ten blocks off, removed by its tag; no damage, no block, no other hazard. */
    @Test
    void safety_oneNoAiZombie_noDamageCommand_noBlock() {
        List<String> all = new ArrayList<>(steps(GATE, "setup"));
        all.addAll(row());
        List<String> summons = all.stream().filter(s -> s.startsWith("CMD summon ")).toList();
        assertEquals(1, summons.size());
        assertTrue(summons.getFirst().startsWith("CMD summon zombie ~10 ~ ~0 {NoAI:1b,"), summons.toString());
        assertEquals(steps("eighth-update", "BF3").stream().filter(s -> s.startsWith("CMD summon ")).toList(), summons, "BF3's own");
        assertEquals("CMD kill @e[tag=rr,distance=..48]", row().getLast());
        for (String s : all) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s") || s.startsWith("CMD rpg mobdamage")
                    || s.startsWith("CMD rpg apply") || s.startsWith("CMD rpg fight") || s.startsWith("CMD effect ") || s.startsWith("CMD setblock")
                    || s.startsWith("CMD fill") || s.startsWith("SPAWN ") || s.startsWith("ATTACK ") || s.startsWith("DETONATE ")
                    || s.startsWith("CMD gamerule fall_damage"), s);
            if (s.startsWith("CMD ")) assertFalse(s.contains("lava") || s.contains("minecraft:fire") || s.contains("water")
                    || s.contains("lightning"), s);
        }
    }

    /** The coordinate table and the scenario agree, inside the box. */
    @Test
    void theCoordinateTableNamesTheStandAndTheBody_insideTheBox() throws IOException {
        String md = doc();
        String line = md.substring(md.indexOf("## THE COORDINATE TABLE"), md.indexOf("## SAFETY")).lines()
                .filter(l -> l.startsWith("| BF3R |")).findFirst().orElseThrow();
        Matcher m = Pattern.compile("CMD execute align xz positioned ~(-?[0-9.]+) ~ ~(-?[0-9.]+) run tp (@s|@e\\[tag=(\\w+),.*]) .*")
                .matcher("");
        List<String> cells = new ArrayList<>();
        for (String s : row()) {
            if (!m.reset(s).matches()) continue;
            int dx = (int) Math.floor(Double.parseDouble(m.group(1))), dz = (int) Math.floor(Double.parseDouble(m.group(2)));
            assertTrue(dx >= -2 && dx <= 45 && dz >= -13 && dz <= 13, s);
            cells.add((m.group(4) == null ? "F" : m.group(4)) + " (" + dx + ", " + dz + ")");
        }
        assertEquals(List.of("F (0, 0)", "rr (10, 0)"), cells);
        for (String c : cells) assertTrue(line.contains(c), c + " in " + line);
    }

    /** Every `...Test` the gate names is a test file at this head, and every `Test.method` it names is in that file. */
    @Test
    void everyTestTheGateNamesExists() throws IOException {
        java.util.Map<String, Path> files = new java.util.TreeMap<>();
        for (String mod : List.of("../core", "../storage", ".")) {
            try (var walk = Files.walk(Path.of(mod, "src", "test", "java"))) {
                walk.filter(p -> p.getFileName().toString().endsWith("Test.java"))
                        .forEach(p -> files.put(p.getFileName().toString().replace(".java", ""), p));
            }
        }
        assertTrue(files.size() > 500, "control: the walk found the tests (" + files.size() + ")");
        Matcher m = Pattern.compile("\\b([A-Z][A-Za-z0-9]*Test)\\b(?:\\.([a-z]\\w*))?").matcher(doc());
        int methods = 0;
        while (m.find()) {
            assertTrue(files.containsKey(m.group(1)), "no such test: " + m.group(1));
            if (m.group(2) == null) continue;
            assertTrue(Pattern.compile("\\b" + m.group(2) + "\\(").matcher(Files.readString(files.get(m.group(1)), StandardCharsets.UTF_8)).find(),
                    m.group());
            methods++;
        }
        assertTrue(methods > 10, "control: the pattern read the document (" + methods + ")");
    }

    /** The table holds every command, and none is new: each is in the text of one of the two gates whose boots parsed it. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim_andNoneIsNewToABoot() throws IOException {
        String md = doc();
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->"), to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from);
        String table = md.substring(from, to);
        TreeSet<String> sent = sent(GATE);
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find());
        assertEquals(Integer.parseInt(m.group(1)), sent.size());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("| `" + c + "` |")).toList());
        assertEquals(List.of(), sent.stream().filter(GateEighthUpdateCommandTest::vanilla)
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertEquals(sent.size(), table.lines().filter(l -> l.matches("\\| \\d+ \\|.*")).count(), "one line each, and no line more");
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
        TreeSet<String> eighth = sent("eighth-update"), repeater = sent("revenant-repeater");
        List<String> older = sent.stream().filter(c -> !eighth.contains(c)).toList();
        System.out.println("G8RCMDS distinct=" + sent.size() + " ours=" + sent.stream().filter(c -> !GateEighthUpdateCommandTest.vanilla(c)).count()
                + " not in eighth-update=" + older);
        assertEquals(List.of("item replace entity @s armor.chest from entity @s weapon.mainhand", "rpg enchant candidate 0 soul_bank",
                "rpg give iron_chestplate"), older);
        assertTrue(repeater.containsAll(older), "and those three are GATE-revenant-repeater's");
        String asRead = Files.readString(Path.of("..", "docs", "gates", "GATE-revenant-repeater.md"), StandardCharsets.UTF_8);
        for (String c : older) assertTrue(asRead.contains("| `" + c + "` |"), "in the table its boot was fed: " + c);
        assertFalse(table.contains("NEW TO ANY BOOT"));
        assertTrue(md.replaceAll("\\s+", " ").contains("(" + (sent.size() + 1) + " console lines between the brackets, " + (sent.size() + 3) + " in all)"));
    }
}
