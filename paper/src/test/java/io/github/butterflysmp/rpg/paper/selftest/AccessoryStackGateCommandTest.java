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
 * GATE-accessory-stack (the seat's briefs of 2026-11-30): typed ALONE, its setup then fifteen rows, none chained; lint
 * clean; ONE ask (CG6's, 3600); SAFETY's shape (every body summoned with NBT, immune to zombification, attack_damage 0,
 * movement_speed 0, at least 3 blocks out on an axis; every kill tagged and bounded; no wound to him); the furnace cells
 * saved before they are set; and every distinct command in the gate file's PARSE CHECK table, verbatim.
 */
class AccessoryStackGateCommandTest {

    static final String GATE = "accessory-stack";
    static final List<String> ROWS = List.of("DA1", "MM1", "MM2", "MM3", "MM4", "MM5", "CG1", "CG2", "CG3", "CG4", "CG5",
            "CG6", "CG7", "CG8", "CG9");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> AccessoryStackGateCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static Scenario row(String name) {
        return loaded().gates().get(GATE).stream().filter(s -> s.row().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(GATE + "#" + name));
    }

    private static List<String> steps(Scenario s) {
        return s.steps().stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    private static List<Scenario.Step> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).toList();
    }

    @Test
    void typedAlone_itsSetupThenFifteenRows_noneChained_eachSelfStaged() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        for (String r : ROWS) {
            List<String> st = steps(row(r));
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r + " chains on no row");
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "),
                    r + " stages his inventory, slots and state");
            assertTrue(st.stream().anyMatch(x -> x.startsWith("CLASS ")), r + " stages his class");
            assertTrue(st.stream().anyMatch(x -> x.startsWith("CMD rpg playerxp set @s ")), r + " stages his level");
        }
    }

    @Test
    void lintClean_everyRule() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.KILL_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.SWING_READ_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream()
                .map(ScenarioLint.Finding::line).toList());
        assertEquals("PAD ", steps(row(Scenario.SETUP)).get(0));
    }

    private static final Pattern SUMMON = Pattern.compile(
            "summon minecraft:(piglin|piglin_brute) ~(-?\\d+) ~ ~(-?\\d*) \\{Tags:\\[\"selftest\",\"(\\w+)\"\\],(.*)\\}");

    /** SAFETY's shape: every body can choose him and can never reach or wound him; nothing else deals him damage. */
    @Test
    void safety_everyBodyIsUnarmedStillAndOutOfReach_noWound_oneAsk() {
        int bodies = 0;
        for (Scenario.Step st : all()) {
            if (st.verb() != Scenario.Verb.CMD || !st.arg().startsWith("summon ")) continue;
            Matcher m = SUMMON.matcher(st.arg().trim());
            assertTrue(m.matches(), "only piglins and brutes are summoned, in the one shape: " + st.arg());
            bodies++;
            String nbt = m.group(5);
            assertTrue(nbt.contains("IsImmuneToZombification:1b"), "immune: " + st.arg());
            assertTrue(nbt.contains("{id:\"minecraft:attack_damage\",base:0.0}"), "deals 0: " + st.arg());
            assertTrue(nbt.contains("{id:\"minecraft:movement_speed\",base:0.0}"), "never moves: " + st.arg());
            assertFalse(nbt.contains("NoAI"), "WITH its AI: " + st.arg());
            int dx = Math.abs(Integer.parseInt(m.group(2)));
            int dz = m.group(3).isEmpty() ? 0 : Math.abs(Integer.parseInt(m.group(3)));
            assertTrue(Math.max(dx, dz) >= 3, "at least 3 blocks out on an axis (SAFETY S-1's 'nearest'): " + st.arg());
        }
        assertEquals(9, bodies, "nine bodies: CG2 three, CG3 two, CG4 one, CG7 one, CG8 one, CG9 one");
        List<Scenario.Step> all = all();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN || st.verb() == Scenario.Verb.USE
                || st.verb() == Scenario.Verb.SWING).count());
        assertEquals(1, all.stream().filter(st -> st.verb() == Scenario.Verb.ATTACK).count(), "CG4's one melee hit, his");
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage ")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.CMD && st.arg().contains("kill @e[")) {
                    assertTrue(st.arg().trim().matches("kill @e\\[tag=(selftest,distance=\\.\\.64|cg\\d\\w,distance=\\.\\.16)\\]"),
                            "every kill tagged and bounded: " + st.arg());
                }
            }
        }
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(List.of("1 3600 Did the table show One of Us, Growth and Recovery in three columns for the Clump of Gold?"),
                asks);
        assertEquals(Scenario.Verb.ASK, row("CG6").steps().getLast().verb(), "CG6's, last");
    }

    /** CG7: the furnace cells are SAVED before they are set, and every raw-gold use sits beside its plain control. */
    @Test
    void cg7_cellsSavedFirst_everyUseBesideItsControl() {
        List<String> st = steps(row("CG7"));
        assertTrue(st.indexOf("SAVE_BLOCKS 3 0 3 6 0 3") < st.indexOf("CMD setblock ~3 ~ ~3 minecraft:furnace"));
        List<String> uses = st.stream().filter(s -> s.startsWith("VANILLA_USE ")).toList();
        assertEquals(List.of("VANILLA_USE raw_gold_block held", "VANILLA_USE raw_gold_block plain",
                "VANILLA_USE furnace_load held 3 0 3", "VANILLA_USE furnace_load held 4 0 3",
                "VANILLA_USE furnace_load plain 5 0 3", "VANILLA_USE furnace_load plain 6 0 3",
                "VANILLA_USE furnace_read 3 0 3", "VANILLA_USE furnace_read 4 0 3", "VANILLA_USE furnace_read 5 0 3",
                "VANILLA_USE furnace_read 6 0 3", "VANILLA_USE pickup held cg7p", "VANILLA_USE pickup_read cg7p",
                "VANILLA_USE pickup plain cg7p", "VANILLA_USE pickup_read cg7p"), uses);
    }

    /** CG8: the anger's whole life inside the row: refused, one ability-path hit, allowed, 600 ticks, away and back. */
    @Test
    void cg8_oneAbilityPathHit_thenTheVanillaLength_thenANewStart() {
        List<String> st = steps(row("CG8"));
        int hit = st.indexOf("CMD rpg mobdamage 1");
        assertTrue(st.indexOf("AIM cg8p") == hit - 1, "aimed at it the step before");
        assertTrue(st.indexOf("WAIT 600") > hit, "the vanilla length, waited");
        assertTrue(st.indexOf("CMD tp @s ~27 ~ ~") > st.indexOf("WAIT 600") && st.indexOf("RETURN ") > st.indexOf("CMD tp @s ~27 ~ ~"));
    }

    /**
     * THE SEAT'S D1 (2026-11-30): every coordinate a row puts him on, AND the column each side of it, is inside the
     * preflighted box and the pad's interior. "PAD builds the floor" is not the rule; the preflight is the check that it
     * did. His stand F is (0, 0); a {@code tp @s ~X ~ ~Z} moves him to (X, Z); RETURN puts him back on F.
     */
    @Test
    void d1_everyCellHeStandsOn_andTheColumnEachSide_isPreflightedAndOnThePad() {
        Scenario setup = loaded().gates().get(GATE).stream().filter(s -> s.row().equals(Scenario.SETUP)).findFirst()
                .orElseThrow();
        SelfTestPreflight.Box box = setup.steps().stream().filter(st -> st.verb() == Scenario.Verb.PREFLIGHT)
                .map(st -> SelfTestPreflight.parse(st.arg()).orElseThrow()).findFirst().orElseThrow();
        Pattern tp = Pattern.compile("tp @s ~(-?\\d*) ~ ~(-?\\d*)");
        List<int[]> stands = new ArrayList<>(List.of(new int[]{0, 0}));
        for (Scenario.Step st : all()) {
            if (st.verb() != Scenario.Verb.CMD || !st.arg().startsWith("tp ")) continue;
            Matcher m = tp.matcher(st.arg());
            assertTrue(m.matches(), "a tp this test can read: " + st.arg());
            stands.add(new int[]{m.group(1).isEmpty() ? 0 : Integer.parseInt(m.group(1)),
                    m.group(2).isEmpty() ? 0 : Integer.parseInt(m.group(2))});
        }
        assertEquals(2, stands.size(), "CONTROL: F and CG8's one step were both found");
        for (int i = 0; i < stands.size(); i++) {
            int[] s = stands.get(i);
            int side = i == 0 ? 0 : 1;   // F is the cell itself (the box starts at its column); a step adds the column each side
            for (int dx = -side; dx <= side; dx++) {
                for (int dz = -side; dz <= side; dz++) {
                    int x = s[0] + dx, z = s[1] + dz;
                    String at = "(" + x + ", " + z + ") at his stand (" + s[0] + ", " + s[1] + ")";
                    assertTrue(x >= SelfTestPadShape.X1 && x <= SelfTestPadShape.X2
                            && z >= SelfTestPadShape.Z1 && z <= SelfTestPadShape.Z2, at + " is on the pad's interior");
                    assertTrue(x >= box.x1() && x <= box.x2() && z >= box.z1() && z <= box.z2(), at + " is inside " + box.label());
                }
            }
        }
    }

    /** W3: every distinct command the gate sends is in GATE-accessory-stack.md's PARSE CHECK table, verbatim. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-accessory-stack.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        assertEquals(69, sent.size(), "the distinct commands (the grep in the gate file)");
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList(), "each, verbatim");
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("enchanting") && !c.equals("gear"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList(), "each vanilla one, under the guard");
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    /** The extended verb's grammar, and the new probe's. */
    @Test
    void theNewGrammar() {
        for (String ok : List.of("raw_gold_block held", "furnace_load plain 6 0 3", "furnace_read -3 0 16", "pickup held cg7p",
                "pickup_read cg7p", "trim held")) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, ok).isEmpty(), ok);
        }
        for (String bad : List.of("furnace_load held 3 0", "furnace_read 3 0 17", "pickup cg7p", "raw_gold_block both")) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, bad).isPresent(), "'" + bad + "' is refused");
        }
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PROBE_FIRE_RESISTANCE, "").isEmpty());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PROBE_FIRE_RESISTANCE, "x").isPresent());
        assertEquals("FIRERES present=true ticks=215 ambient=true particles=false",
                SelfTestStaging.fireResistanceLine(true, 215, true, false));
        assertEquals("thunder", SelfTestSnapshot.weatherField(true, true));
        assertEquals("rain", SelfTestSnapshot.weatherField(true, false));
        assertEquals("clear", SelfTestSnapshot.weatherField(false, true), "thunder without a storm shows nothing");
    }
}
