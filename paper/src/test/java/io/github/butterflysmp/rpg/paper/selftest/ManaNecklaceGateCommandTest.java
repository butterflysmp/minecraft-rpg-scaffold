package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-mana-necklace (the seat's brief of 2026-11-30): typed ALONE, its setup then MN1 to MN7, none chained (MN4 buys
 * its own III); lint clean; ONE ask (MN3's, 3600, at the table); no wound, no spawn, no summon; every
 * kill the tagged form; the table rows' wallets staged before each click; the six lapis uses, each beside its control; and
 * every distinct command in the gate file's PARSE CHECK table, in W3's verbatim console form.
 */
class ManaNecklaceGateCommandTest {

    static final String GATE = "mana-necklace";
    static final List<String> ROWS = List.of("MN1", "MN2", "MN3", "MN4", "MN5", "MN6", "MN7");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> ManaNecklaceGateCommandTest.class.getClassLoader()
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
    void typedAlone_itsSetupThenSevenRows_noneChained() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        for (String r : ROWS) {
            List<String> st = steps(row(r));
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r + " chains on no row (SELF_STAGED)");
            assertTrue(st.contains("CLEAR_INVENTORY "), r + " empties his inventory first");
            assertTrue(st.contains("CLASS mage") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "),
                    r + " stages his class, his slots and his state");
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

    /** SAFETY's shape: no wound, no spawn, no summon, no press; one ask, MN3's, last in its row. */
    @Test
    void oneAsk_noWound_noMob_noPress() {
        List<Scenario.Step> all = all();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN || st.verb() == Scenario.Verb.USE
                || st.verb() == Scenario.Verb.SWING || st.verb() == Scenario.Verb.ATTACK).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s") || st.arg().startsWith("summon "))).count());
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(List.of("1 3600 Did the enchanting table show the Mana Necklace with Mana Bank, and did it go from I to II"
                + " and then to III?"), asks);
        assertEquals(Scenario.Verb.ASK, row("MN3").steps().getLast().verb(), "MN3's, last");
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.CMD && st.arg().contains("kill @e[")) {
                    assertEquals("kill @e[tag=selftest,distance=..64]", st.arg().trim(), s.row());
                }
            }
        }
    }

    /** MN3: each click follows the wallet it is predicted on: 25, then 39, then 40, then 5 levels, each set to 0 points. */
    @Test
    void mn3_everyClickFollowsItsStagedWallet_andTheTableOpensAtLevelTen() {
        List<String> st = steps(row("MN3"));
        assertTrue(st.indexOf("CMD rpg playerxp set @s 10 levels") < st.indexOf("CMD enchanting"), "the station's level 10");
        List<String> wallets = new ArrayList<>();
        String last = null;
        for (String s : st) {
            if (s.startsWith("CMD xp set @s ") && s.endsWith(" levels")) last = s.substring("CMD xp set @s ".length());
            if (s.equals("CLICK Mana Bank")) wallets.add(last);
        }
        assertEquals(List.of("25 levels", "39 levels", "40 levels", "5 levels"), wallets);
        assertEquals(4, st.stream().filter(s -> s.equals("CMD xp set @s 0 points")).count(), "each wallet at 0 points");
        assertTrue(st.indexOf("SHIFT_CLICK bottom mana_necklace") > st.indexOf("CMD enchanting"), "into the table's input");
    }

    /** MN5: the three lapis uses, each with the necklace and then its plain-lapis control. */
    @Test
    void mn5_everyLapisUseBesideItsControl() {
        List<String> uses = steps(row("MN5")).stream().filter(s -> s.startsWith("VANILLA_USE ")).toList();
        assertEquals(List.of("VANILLA_USE blue_dye held", "VANILLA_USE blue_dye plain", "VANILLA_USE lapis_block held",
                "VANILLA_USE lapis_block plain", "VANILLA_USE trim held", "VANILLA_USE trim plain"), uses);
        assertTrue(steps(row("MN5")).indexOf("HOLD mana_necklace") < steps(row("MN5")).indexOf("VANILLA_USE blue_dye held"),
                "the necklace is in his hand for every 'held'");
    }

    /** W3: every distinct command the gate sends is in GATE-mana-necklace.md's PARSE CHECK table, verbatim. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-mana-necklace.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        assertEquals(33, sent.size(), "the distinct commands (the grep in the gate file)");
        List<String> missing = sent.stream().filter(c -> !table.contains("`" + c + "`")).toList();
        assertEquals(List.of(), missing, "every distinct command, verbatim in backticks");
        List<String> notVerbatim = sent.stream()
                .filter(c -> !c.startsWith("rpg ") && !c.equals("enchanting") && !c.equals("gear"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList();
        assertEquals(List.of(), notVerbatim, "each vanilla command's console line is the command itself, under the guard");
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    /** The new verb's grammar: the six forms load; anything else is a named refusal at boot. */
    @Test
    void vanillaUse_grammar() {
        for (String ok : List.of("blue_dye held", "lapis_block plain", "trim held")) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, ok).isEmpty(), ok);
        }
        for (String bad : List.of("", "trim", "fuel held", "trim both")) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, bad).isPresent(), "'" + bad + "' is refused");
        }
    }
}
