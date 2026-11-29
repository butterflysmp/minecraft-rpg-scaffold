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
 * GATE-revenant-repeater (the seat's brief of 2026-11-29, K3 and R1 to R6): typed ALONE, its setup then seven rows, none
 * chained; lint clean (K1's READ_IN_SWING_TICK included); the setup is GATE-souls-2's step for step but the preflight,
 * widened east so the wisp's whole flight is measured; ONE ask (RR5's, 3600); no wound, no spawn, every mob a frozen NoAI
 * zombie or cow; every kill a bounded form; UM4R's souls staged within its max; and every distinct command it sends in
 * the gate file's PARSE CHECK table, in W3's verbatim console form.
 */
class RevenantRepeaterGateCommandTest {

    static final String GATE = "revenant-repeater";
    static final List<String> ROWS = List.of("RR1", "RR2", "RR3", "RR4", "RR5", "RR6", "UM4R");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> RevenantRepeaterGateCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static Scenario row(String gate, String name) {
        return loaded().gates().get(gate).stream().filter(s -> s.row().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(gate + "#" + name));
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
            List<String> st = steps(row(GATE, r));
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r + " chains on no row (SELF_STAGED)");
            assertTrue(st.contains("CMD rpg critchance -1"), r + " stages crit away");
            assertTrue(r.equals("UM4R") ? st.contains("EXPECT_CELL melee undead") : st.contains("CLASS ranger"), r + " stages his class");
        }
    }

    /** Lint clean, every rule; the setup is souls-2's but the one preflight line (CC'S CALL: -2 -12 30 12 -> 40). */
    @Test
    void lintClean_andTheSetupIsGateSoulsTwosButThePreflight() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.KILL_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.SWING_READ_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream()
                .map(ScenarioLint.Finding::line).toList());
        List<String> mine = new ArrayList<>(steps(row(GATE, Scenario.SETUP)));
        List<String> theirs = new ArrayList<>(steps(row("souls-2", Scenario.SETUP)));
        assertEquals("PREFLIGHT -2 -12 30 12", theirs.get(1));
        assertEquals("PREFLIGHT -2 -12 40 12", mine.get(1));
        mine.remove(1);
        theirs.remove(1);
        assertEquals(theirs, mine);
    }

    /** SAFETY's shape: no wound, no spawn; ten summons, nine NoAI zombies and one NoAI cow, tagged; ONE ask, RR5's, 3600. */
    @Test
    void oneAsk_noWound_everyMobFrozen() {
        List<Scenario.Step> all = all();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        List<String> summons = all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && st.arg().trim().startsWith("summon "))
                .map(Scenario.Step::arg).toList();
        assertEquals(10, summons.size(), summons.toString());
        assertEquals(1, summons.stream().filter(s -> s.startsWith("summon cow ")).count());
        summons.forEach(s -> assertTrue((s.startsWith("summon zombie ") || s.startsWith("summon cow ")) && s.contains("{NoAI:1b,")
                && s.contains("\"selftest\"]"), s));
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(List.of("1 3600 Did the shots look like green wisps that curved toward the zombie, with no arrow?"
                + " (yes / no / not sure)"), asks);
        assertEquals(1, row(GATE, "RR5").steps().stream().filter(st -> st.verb() == Scenario.Verb.ASK).count(), "RR5's");
    }

    /** Every kill is the tagged form or a setup sweep; no row needs a drop kill (K2's row-start clean takes the drops). */
    @Test
    void everyKillIsAKnownBoundedForm() {
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD || !st.arg().contains("kill @e[")) continue;
                String a = st.arg().trim();
                assertTrue(a.equals("kill @e[tag=selftest,distance=..64]")
                        || (s.row().equals(Scenario.SETUP) && a.matches("kill @e\\[type=minecraft:[a-z]+,distance=\\.\\.64,tag=!selftest]")),
                        s.row() + ": " + a);
            }
        }
    }

    /** K3: UM4R wears Soul Bank III before any souls set, every set is within its max of 50, and each mana read waits 2. */
    @Test
    void um4rStagesItsSoulsWithinTheMax_andReadsManaTwoTicksAfterEachSwing() {
        List<String> st = steps(row(GATE, "UM4R"));
        int bank = st.indexOf("CMD rpg enchant candidate 0 soul_bank");
        int worn = st.indexOf("CMD item replace entity @s armor.chest from entity @s weapon.mainhand");
        int firstSet = st.indexOf("CMD rpg souls set 19");
        assertTrue(bank > 0 && worn > bank && firstSet > worn, "Soul Bank III worn before the first souls set");
        assertTrue(st.contains("CLICK Soul Vessel"), "and Soul Vessel slotted: 20 + 30 = 50");
        List<Integer> sets = st.stream().filter(x -> x.startsWith("CMD rpg souls set ")).map(x -> Integer.parseInt(x.substring(18))).toList();
        assertEquals(List.of(19, 25, 25), sets);
        sets.forEach(n -> assertTrue(n <= 50, "within the max: " + n));
        int swings = 0;
        for (int i = 0; i < st.size(); i++) {
            if (!st.get(i).equals("SWING ")) continue;
            swings++;
            assertEquals(List.of("WAIT 2", "PROBE_MANA "), st.subList(i + 1, i + 3), "the read 2 ticks after swing " + swings);
            assertEquals("PROBE_MANA ", st.get(i - 1), "and one in the press's tick, before it");
        }
        assertEquals(3, swings);
    }

    /**
     * D1 (the seat, 2026-11-29): RR5 IS AUTO and asks nothing of his hands. No tell, no hold_only. The driver presses at
     * T, T + 8 (on cooldown), T + 16, T + 32, T + 48 and T + 64 (at 0 souls), each a tick after a view-setting tp; the
     * souls are read a tick after the early press and a tick after the last; then the one ask.
     */
    @Test
    void rr5IsAuto_sixPressesAtTheirTicks_eachAfterItsView() {
        List<Scenario.Step> st = row(GATE, "RR5").steps();
        assertTrue(st.stream().noneMatch(s -> s.verb() == Scenario.Verb.TELL || s.verb() == Scenario.Verb.HOLD_ONLY),
                "nothing asked of his hands");
        List<Long> presses = new ArrayList<>();
        List<Long> soulReads = new ArrayList<>();
        long t = 0;
        Long first = null;
        for (int i = 0; i < st.size(); i++) {
            Scenario.Step s = st.get(i);
            if (s.verb() == Scenario.Verb.WAIT) t += Long.parseLong(s.arg().trim());
            if (s.verb() == Scenario.Verb.USE) {
                if (first == null) first = t;
                presses.add(t - first);
                assertEquals("CMD tp @s ~ ~ ~ -90 0", st.get(i - 2).verb() + " " + st.get(i - 2).arg(), "the view set before press " + presses.size());
                assertEquals("WAIT 1", st.get(i - 1).verb() + " " + st.get(i - 1).arg(), "one tick before press " + presses.size());
            }
            if (first != null && s.verb() == Scenario.Verb.CMD && s.arg().trim().equals("rpg souls")) soulReads.add(t - first);
        }
        assertEquals(List.of(0L, 8L, 16L, 32L, 48L, 64L), presses);
        assertEquals(List.of(9L, 65L), soulReads);
        assertEquals(Scenario.Verb.ASK, st.getLast().verb(), "the ask comes last");
    }

    /** W3: every distinct command the gate sends is in GATE-revenant-repeater.md's PARSE CHECK table, verbatim. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-revenant-repeater.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        List<String> missing = sent.stream().filter(c -> !table.contains("`" + c + "`")).toList();
        assertEquals(List.of(), missing, "every distinct command, verbatim in backticks");
        List<String> notVerbatim = sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList();
        assertEquals(List.of(), notVerbatim, "each vanilla command's console line is the command itself, under the guard");
        assertTrue(sent.size() >= 30, "control: the gate's commands were collected, " + sent.size());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
