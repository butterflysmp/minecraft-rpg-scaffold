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
 * GATE-first-update (the seat's brief and its Amendment 1, 2026-12-12): typed ALONE, or without GS1 (M6); lint clean;
 * PU1 to LV1 each stage ONE body, GATE-playtest MW1's summon with {@code NoAI:1b} added (M4.1), placed by G1 one tick after
 * its summon and read by {@code probe_at} after it, and ONE attack after its turn; each row's hand is its own; LV1 clears
 * his accessories (M4.2) and stages no level; GS1's places are probed before the number (M7); nothing aims at him; ONE ask,
 * the brief's words, in its own last row; the parse table carries every command the gate sends.
 */
class GateFirstUpdateCommandTest {

    static final String GATE = "first-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-first-update.md");
    static final List<String> HIT_ROWS = List.of("PU1", "PU2", "PU3", "LV1");
    static final List<String> TAGS = List.of("p1", "p2", "p3", "l1");

    /** The brief's ask, word for word, after the mode word. */
    static final String ASK = "Open the build menu and hover the Vigor, Keen and Ward fragment icons. Are the dye lines"
            + " ('Power', 'Can Dye Sheep') gone from them? Answer: gone, or still there.";

    /** The storage form new to every boot (M6). */
    static final String STORAGE_FORM = "item replace entity @s inventory.";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateFirstUpdateCommandTest.class.getClassLoader()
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
    void typedAlone_setupThenTheSixRows_andWithoutGS1TheAskStillRuns() {
        assertEquals(List.of(GATE + "#setup", GATE + "#PU1", GATE + "#PU2", GATE + "#PU3", GATE + "#LV1", GATE + "#GS1",
                GATE + "#ASK1"), queue(GATE));
        assertEquals(List.of(GATE + "#setup", GATE + "#PU1", GATE + "#PU2", GATE + "#PU3", GATE + "#LV1", GATE + "#ASK1"),
                queue(GATE + ".PU1.PU2.PU3.LV1.ASK1"), "M6's command: GS1 NOT RUN, the boot goes on");
    }

    /**
     * ONE KNOWN FINDING, PINNED EXACTLY (CC'S CALL, 2026-12-12, in the gate's CC'S CALLS): SELF_STAGED's "presses without
     * holding a weapon" excludes {@code hold: empty} by name, because before #536 no press was meant to be empty-handed.
     * PU1's empty hand IS the condition under test, staged in the row by {@code hold: empty}. Any other finding, or this
     * one on another row, is red.
     */
    @Test
    void lintCleanButPU1sEmptyHand_andTheSetupIsNightClearNormalTraced() {
        assertEquals(List.of("LINT first-update#PU1 SELF_STAGED presses without holding a weapon in the row"),
                ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line).toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
    }

    /** M4.1 and G1: MW1's body with NoAI:1b added, its own tag; placed one tick after its summon; probed after it. */
    @Test
    void hitRows_oneBodyEach_mw1sBodyWithNoAi_placedByG1_probedAfter() {
        String mw1 = GatePlaytestCommandTest.steps("MW1").stream().filter(s -> s.startsWith("CMD summon ")).findFirst()
                .orElseThrow();
        for (int r = 0; r < HIT_ROWS.size(); r++) {
            String row = HIT_ROWS.get(r);
            String tag = TAGS.get(r);
            List<String> st = steps(row);
            List<Integer> summons = new ArrayList<>();
            for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("CMD summon ")) summons.add(i);
            assertEquals(1, summons.size(), row + ": one body");
            int s = summons.getFirst();
            String expected = mw1.replace("{PersistenceRequired", "{NoAI:1b,PersistenceRequired")
                    .replace("Tags:[\"m1\",", "Tags:[\"" + tag + "\",");
            assertTrue(expected.contains("NoAI:1b") && expected.contains("\"" + tag + "\""), "control: " + expected);
            assertEquals(expected, st.get(s), row);
            assertEquals("WAIT 1", st.get(s + 1), row);
            assertEquals("CMD execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=" + tag + ",distance=..16,limit=1] ~ ~ ~ 90 0",
                    st.get(s + 2), row);
            assertEquals("CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", st.get(s - 1), row + ": his stand first");
            int firstProbeAt = st.indexOf("PROBE_AT " + tag);
            int attack = st.indexOf("ATTACK " + tag);
            assertTrue(firstProbeAt > s + 2 && firstProbeAt < attack, row + ": probed after the placing, before the hit");
            assertTrue(st.indexOf("PROBE " + tag) < attack && st.lastIndexOf("PROBE " + tag) > attack, row + ": a read each side");
            assertEquals(1, st.stream().filter(("ATTACK " + tag)::equals).count(), row + ": one attack");
            assertEquals("CMD kill @e[tag=" + tag + ",distance=..16]", st.getLast(), row + ": the cleanup is the row's tag");
        }
    }

    /** Each attack follows its turn ONE tick before (the press rule); nothing shares the attack's own tick after it. */
    @Test
    void hitRows_everyAttackAfterItsTurn_oneTickBefore() {
        for (int r = 0; r < HIT_ROWS.size(); r++) {
            List<String> st = steps(HIT_ROWS.get(r));
            int i = st.indexOf("ATTACK " + TAGS.get(r));
            assertEquals("WAIT 1", st.get(i - 1), HIT_ROWS.get(r));
            assertEquals("AIM " + TAGS.get(r), st.get(i - 2), HIT_ROWS.get(r));
            assertTrue(st.get(i + 1).startsWith("WAIT "), HIT_ROWS.get(r));
        }
    }

    /** The hand is the row's own: empty, the pickaxe, the staff, the sword at 100 with no enchant and no accessories. */
    @Test
    void hitRows_eachHandIsStagedInTheRow_LV1ClearsAccessories_noLevelStaged() {
        assertTrue(steps("PU1").contains("HOLD empty") && steps("PU1").stream().noneMatch(s -> s.startsWith("CMD rpg give")));
        assertTrue(steps("PU2").contains("CMD rpg give iron_pickaxe") && steps("PU2").contains("HOLD iron_pickaxe"));
        assertTrue(steps("PU3").contains("CMD rpg give flint_staff") && steps("PU3").contains("HOLD flint_staff"));
        List<String> lv1 = steps("LV1");
        assertTrue(lv1.contains("ACCESSORY clear") && lv1.contains("CMD rpg give iron_sword") && lv1.contains("HOLD iron_sword"));
        assertTrue(lv1.indexOf("CMD rpg enchant clear") < lv1.indexOf("CMD rpg gearscore set 100"));
        assertTrue(lv1.indexOf("CMD rpg gearscore set 100") < lv1.indexOf("ATTACK l1"));
        for (String row : HIT_ROWS) {
            List<String> st = steps(row);
            assertEquals("CLEAR_INVENTORY ", st.get(0), row);
            assertEquals("CLEAR_STATE ", st.get(1), row);
        }
        assertTrue(all().stream().noneMatch(s -> s.contains("playerxp")), "his level is READ (50), never staged");
    }

    /** M7: armour and off hand emptied first; each piece copied to storage after its stamp; the places probed first. */
    @Test
    void gs1_placesAreStagedThenProbed_beforeTheFirstNumber() {
        List<String> st = steps("GS1");
        int firstGive = st.indexOf("CMD rpg give iron_sword");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            int i = st.indexOf("CMD item replace entity @s " + slot + " with minecraft:air");
            assertTrue(i > 0 && i < firstGive, slot);
        }
        int set300 = st.indexOf("CMD rpg gearscore set 300");
        int to9 = st.indexOf("CMD item replace entity @s inventory.0 from entity @s weapon.mainhand");
        int set200 = st.indexOf("CMD rpg gearscore set 200");
        int to10 = st.indexOf("CMD item replace entity @s inventory.1 from entity @s weapon.mainhand");
        assertTrue(firstGive < set300 && set300 < to9 && to9 < set200 && set200 < to10, st.toString());
        assertTrue(st.get(set300 + 1).startsWith("WAIT ") && st.get(set200 + 1).startsWith("WAIT "), "the stamp settles first");
        int show1 = st.indexOf("CMD rpg gearscore show");
        for (String probe : List.of("PROBE_INVENTORY iron_sword", "PROBE_ITEMS iron_chestplate", "PROBE_ARMOR ")) {
            int i = st.indexOf(probe);
            assertTrue(i > to10 && i < show1, probe + " before the number");
        }
        int set150 = st.indexOf("CMD rpg gearscore set 150");
        int show2 = st.lastIndexOf("CMD rpg gearscore show");
        assertTrue(show1 < set150 && set150 < show2, "the second number after the 150");
        assertEquals("HOLD iron_sword", st.get(set150 - 1));
        assertTrue(st.subList(set150, show2).contains("PROBE_INVENTORY iron_sword"));
    }

    /** Nothing aims a hit at him; ONE ask, in ASK1, the last row, the brief's words, the window a hover needs. */
    @Test
    void safety_nothingAimsAtHim_oneAskLast() {
        for (String s : all()) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
        }
        assertEquals(1, all().stream().filter(s -> s.startsWith("ASK ")).count());
        assertEquals(List.of("ASK 1 " + SelfTestAsk.DO_FIRST_TICKS + " words " + ASK), steps("ASK1"));
        assertEquals("ASK1", loaded().gates().get(GATE).getLast().row());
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
        assertEquals(2, sent.stream().filter(c -> c.startsWith(STORAGE_FORM)).count(), "M6's form, two slots");
    }
}
