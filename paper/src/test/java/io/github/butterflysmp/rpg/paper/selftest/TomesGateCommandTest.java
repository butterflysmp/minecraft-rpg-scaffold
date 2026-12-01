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
 * GATE-tomes (the seat's briefs of 2026-12-01): typed ALONE, its setup then its rows, none chained; lint clean; ONE ask
 * (TH5's, 3600); SAFETY's shape (the ONE wound to him is TH4's rpg damage 15; every Blink trigger is unarmed, still and
 * 3 east; every zombie that hits the wolf is NoAI and hits it by selector; every kill tagged and bounded); the landing's
 * staging (every blink row from (20, 0), its trigger at (23, 0), the setup's PREFLIGHT_VOID); and every distinct command in
 * the gate file's PARSE CHECK table, verbatim.
 */
class TomesGateCommandTest {

    static final String GATE = "tomes";
    static final List<String> ROWS = List.of("TH1", "TH2", "TH3", "TH4", "TH5", "TH6a", "TH6b", "TH6c", "TH7", "TH8",
            "TB1", "TB2", "TB3", "TB4", "TB5", "TB6");
    static final List<String> BLINK_ROWS = List.of("TB2", "TB3", "TB4", "TB5", "TB6");

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> TomesGateCommandTest.class.getClassLoader()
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
    void typedAlone_itsSetupThenItsRows_noneChained_eachSelfStaged() {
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
            assertTrue(st.contains("CLASS mage"), r + " stages his class");
            assertTrue(st.contains("SATURATION 0"), r + " stages his saturation");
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
    }

    /** SAFETY's shape. Its terms are EXECUTED in TomesGateArithmeticTest. */
    @Test
    void safety_oneWound_unarmedStillTriggers_noAiWolfHitters_oneAsk_boundedKills() {
        List<String> wounds = all().stream().filter(st -> st.verb() == Scenario.Verb.CMD)
                .map(st -> st.arg().trim())
                .filter(c -> c.startsWith("rpg damage") || c.startsWith("kill @s") || (c.startsWith("damage ")
                        && !c.startsWith("damage @e[type=minecraft:wolf") && !c.startsWith("damage @e[tag=tz7")
                        && !c.startsWith("damage @e[tag=tc7")))
                .toList();
        assertEquals(List.of("rpg damage 15"), wounds, "the ONE wound to him in the whole command");
        assertTrue(steps(row("TH4")).contains("CMD rpg damage 15"));
        for (Scenario.Step st : all()) {
            if (st.verb() != Scenario.Verb.CMD) continue;
            String c = st.arg().trim();
            if (c.startsWith("summon zombie") && !c.contains("NoAI:1b")) {
                assertTrue(c.contains("{id:\"minecraft:attack_damage\",base:0.0}") && c.contains(
                        "{id:\"minecraft:movement_speed\",base:0.0}") && c.startsWith("summon zombie ~23 ~ ~0 "),
                        "an AI zombie is the Blink's trigger: unarmed (NBT form), still, three east of his stand: " + c);
            }
            if (c.startsWith("summon zombie ~4 ~ ~3 ")) {
                // The wolf's wound is EXECUTED at base 10 (TomesGateArithmeticTest.theWolf_100_woundedTo50): pinned here.
                assertTrue(c.contains("NoAI:1b") && c.endsWith("attributes:[{id:\"minecraft:attack_damage\",base:10.0}]}"),
                        "a wolf-hitter is NoAI with attack_damage 10, the executed price's base: " + c);
            }
            if (c.startsWith("damage @e[type=minecraft:wolf")) {
                assertTrue(c.matches("damage @e\\[type=minecraft:wolf,distance=\\.\\.12,limit=1,sort=nearest] 1"
                        + " minecraft:mob_attack by @e\\[tag=tw\\d?,limit=1]"), "the wolf, by selector: " + c);
            }
            if (c.startsWith("kill ")) {
                assertTrue(c.matches("kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+(,limit=1)?]")
                        || c.matches("kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"),
                        "a tagged, bounded kill, or the setup's stray hostiles (as GATE-smolder-3's): " + c);
            }
        }
        List<Scenario.Step> asks = all().stream().filter(st -> st.verb() == Scenario.Verb.ASK).toList();
        assertEquals(1, asks.size(), "ONE ask");
        assertEquals("1 3600 Did you see the pulse heal you and your wolf?", asks.get(0).arg());
        assertTrue(steps(row("TH5")).contains("ASK 1 3600 Did you see the pulse heal you and your wolf?"));
    }

    /** The landing's staging: every blink row from (20, 0), its trigger at (23, 0); the setup measures the void. */
    @Test
    void theLandingsStaging() {
        List<String> setup = steps(loaded().gates().get(GATE).stream().filter(s -> s.row().equals("setup")).findFirst()
                .orElseThrow());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("PREFLIGHT_VOID -8 -28 48 28 -3 1"), "the void beside it, every floor a landing could take");
        assertTrue(setup.indexOf("PAD ") < setup.indexOf("PREFLIGHT -2 -13 45 13")
                && setup.indexOf("PREFLIGHT -2 -13 45 13") < setup.indexOf("PREFLIGHT_VOID -8 -28 48 28 -3 1"));
        for (String r : BLINK_ROWS) {
            List<String> st = steps(row(r));
            int summon = -1;
            for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("CMD summon zombie ~23 ~ ~0 ")) summon = i;
            assertTrue(summon >= 0, r + ": its trigger three east of (20, 0)");
            assertEquals("CMD tp @s ~20 ~ ~", st.get(summon + 1), r + ": then he steps to (20, 0)");
            for (int i = 0; i < st.size(); i++) {
                if (st.get(i).equals("RETURN ")) {
                    assertEquals("CMD tp @s ~20 ~ ~", st.get(i + 2), r + ": every return is followed back to (20, 0)");
                }
            }
            assertEquals(1, st.stream().filter(x -> x.startsWith("CMD summon")).count(), r + ": one mob, the trigger");
        }
    }

    /** W3: every distinct command the gate sends is in GATE-tomes.md's PARSE CHECK table, verbatim. */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-tomes.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find(), "the table's heading names its count");
        assertEquals(Integer.parseInt(m.group(1)), sent.size(), "the distinct commands, as the heading counts them");
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList(), "each, verbatim");
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("enchanting") && !c.equals("gear") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList(), "each vanilla one, under the guard");
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    /** The two new steps' grammar. */
    @Test
    void theNewGrammar() {
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.OLD_FORM, "").isEmpty());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.OLD_FORM, "x").isPresent());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PREFLIGHT_VOID, "-8 -28 48 28 -3 1").isEmpty());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PREFLIGHT_VOID, "-8 -28 48 28").isPresent());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PROBE_ACCESSORIES, "").isEmpty());
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.PROBE_ACCESSORIES, "0").isPresent());
    }

    /** F1c's witness: the store's line, EXECUTED (CRC-32 of "abc" is 352441c2, the standard check value). */
    @Test
    void theStoreLine() {
        assertEquals("ACCSTORE slot=2 empty", SelfTestDrivers.storeLine(2, java.util.Optional.empty()));
        assertEquals("ACCSTORE slot=0 bytes=3 crc=352441c2", SelfTestDrivers.storeLine(0, java.util.Optional.of("abc")));
    }

    /** F1c: the store is read before and after each /gear look, and before the shift-click that unequips. */
    @Test
    void f1c_theStoreReadAroundEachLook() {
        for (String r : List.of("TH1", "TB1")) {
            List<String> st = steps(row(r));
            int gear = st.indexOf("CMD gear");
            assertEquals("PROBE_ACCESSORIES ", st.get(gear - 1), r + ": read before the look");
            assertEquals(List.of("WAIT 3", "DUMP menu", "PROBE_ACCESSORIES "), st.subList(gear + 1, gear + 4), r + ": and after");
            assertTrue(st.get(gear + 4).startsWith("SHIFT_CLICK top "), r + ": then the unequip");
        }
    }
}
