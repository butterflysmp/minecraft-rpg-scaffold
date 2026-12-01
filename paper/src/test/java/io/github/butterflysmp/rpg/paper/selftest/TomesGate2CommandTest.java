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
 * GATE-tomes-2 (the seat's brief of 2026-12-01): typed ALONE; lint clean (and the click-label rule); ONE ask (TB3R's, at
 * its end); SAFETY 0.000's shape; R3, A TRIGGER THE ROW CONTROLS; D1, an area cast pinned at G; TB5R's mana reads; TH6cR's
 * raise in the equip's tick; the parse table.
 */
class TomesGate2CommandTest {

    static final String GATE = "tomes-2";
    static final List<String> ROWS = List.of("TB3R", "TH6cR", "TB5R");
    static final List<String> BLINK_ROWS = List.of("TB3R", "TB5R");
    static final String AI_TRIGGER = "CMD summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:[\"";
    static final String STAND = "CMD tp @s ~20 ~ ~";

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> TomesGate2CommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static List<String> steps(String row) {
        return loaded().gates().get(GATE).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps()
                .stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    private static List<String> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).map(st -> st.verb() + " " + st.arg())
                .toList();
    }

    @Test
    void typedAlone_itsSetupThenItsRows_eachSelfStaged() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        for (String r : ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "), r);
            assertTrue(st.contains("CLASS mage") && st.contains("SATURATION 0"), r);
            assertTrue(st.stream().anyMatch(x -> x.startsWith("CMD rpg playerxp set @s ")), r);
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r);
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -8 -28 48 28 -3 1"));
    }

    @Test
    void lintClean_andTheClickLabelRule() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        assertEquals(List.of(), ScenarioLint.clickLabels(GATE, loaded().gates().get(GATE), ClickLabelLintTest::shippedName));
        assertTrue(steps("TB3R").containsAll(List.of("CLICK Blink I", "CLICK Blink II")), "the cells, by their whole text");
        assertFalse(steps("TB3R").contains("CLICK Blink"), "never the bare word");
    }

    /** SAFETY 0.000's shape: no wound at all; every AI zombie unarmed, still, 3 east; the wolf hit by selector; one ask. */
    @Test
    void safety_noWound_oneAsk() {
        for (String c : all()) {
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s"), c);
            if (c.startsWith("CMD damage ")) assertTrue(c.startsWith("CMD damage @e[type=minecraft:wolf,"), c);
            if (c.startsWith("CMD summon zombie") && !c.contains("NoAI:1b")) {
                assertTrue(c.startsWith(AI_TRIGGER) && c.endsWith(",\"selftest\"],attributes:[{id:\"minecraft:attack_damage\","
                        + "base:0.0},{id:\"minecraft:movement_speed\",base:0.0}]}"), c);
            }
            if (c.startsWith("CMD kill ")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        List<String> asks = all().stream().filter(c -> c.startsWith("ASK ")).toList();
        assertEquals(List.of("ASK 1 3600 Did you blink three times in a row?"), asks);
        List<String> tb3 = steps("TB3R");
        int ask = tb3.indexOf(asks.getFirst());
        assertEquals("CMD kill @e[tag=tr5,distance=..48]", tb3.get(ask - 1), "the ask after the last trigger is gone");
    }

    /**
     * R3, A TRIGGER THE ROW CONTROLS: no AI zombie exists before its trigger step, which SUMMONS it 3 east of him at (20, 0)
     * and targets it in the same tick (no step between); the tome goes on before the first; before every later trigger the
     * previous trigger is killed; and he is brought back to (20, 0) before every trigger that follows a blink.
     */
    @Test
    void r3_everyTriggerIsSummonedAtItsStep_threeEastOfTheStand() {
        for (String r : BLINK_ROWS) {
            List<String> st = steps(r);
            int equip = st.indexOf("ACCESSORY equip 0");
            List<Integer> at = new ArrayList<>();
            for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith(AI_TRIGGER)) at.add(i);
            assertFalse(at.isEmpty(), r);
            for (int k = 0; k < at.size(); k++) {
                int i = at.get(k);
                String tag = st.get(i).substring(AI_TRIGGER.length(), st.get(i).indexOf('"', AI_TRIGGER.length()));
                assertTrue(i > equip, r + " " + tag + ": the tome is on before any trigger exists");
                assertEquals("MOB_TARGET " + tag, st.get(i + 1), r + " " + tag + ": targeted in its own summon's tick");
                int stand = st.subList(0, i).lastIndexOf(STAND);
                int ret = st.subList(0, i).lastIndexOf("RETURN ");
                assertTrue(stand > ret, r + " " + tag + ": he stands at (20, 0), not moved since");
                assertTrue(st.subList(stand + 1, i).stream().noneMatch(s -> s.startsWith("CMD tp ") && !s.equals(
                        "CMD tp @s ~ ~ ~ -90 0")), r + " " + tag + ": nothing moved him off it");
                if (k > 0) {
                    int prev = at.get(k - 1);
                    String prevTag = st.get(prev).substring(AI_TRIGGER.length(), st.get(prev).indexOf('"', AI_TRIGGER.length()));
                    assertTrue(st.subList(prev, i).contains("CMD kill @e[tag=" + prevTag + ",distance=..48]"),
                            r + " " + tag + ": the previous trigger is killed first");
                }
            }
        }
        // TB3R: a return to (20, 0) before every trigger that follows a BLINK (tr2, tr3, tr4); tr5 follows tr4, refused.
        List<String> tb3 = steps("TB3R");
        for (String tag : List.of("tr2", "tr3", "tr4")) {
            int i = tb3.indexOf(tb3.stream().filter(s -> s.startsWith(AI_TRIGGER + tag + "\"")).findFirst().orElseThrow());
            assertEquals(List.of("RETURN ", "WAIT 2", STAND), tb3.subList(i - 3, i), tag + ": back at (20, 0) first");
        }
    }

    /** D1: TB5R's accepted Smolder is made at G, read before and a tick after, and the row outlasts its last front. */
    @Test
    void d1_andTheManaReads() {
        List<String> st = steps("TB5R");
        String mana = "";
        int casts = 0;
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("CMD rpg mana ")) mana = st.get(i);
            if (!st.get(i).equals("DROP selected")) continue;
            assertEquals("PROBE_MANA ", st.get(i - 1), "a mana read before each stone press");
            assertEquals(List.of("WAIT 1", "PROBE_MANA "), st.subList(i + 1, i + 3), "and one tick after (K1)");
            if (!mana.equals("CMD rpg mana refill")) continue;
            casts++;
            assertEquals(List.of("RETURN ", "WAIT 2", TomesGateCommandTest.G_TP, "WAIT 1", "PROBE_INVISIBILITY ", "PROBE_MANA "),
                    st.subList(i - 6, i), "the accepted press at G");
            int waited = 0;
            for (String s : st.subList(i + 1, st.lastIndexOf("ACCESSORY clear"))) {
                assertFalse(s.equals("RETURN ") || s.startsWith("CMD tp "), "nothing moves him after the cast: " + s);
                if (s.startsWith("WAIT ")) waited += Integer.parseInt(s.substring(5).trim());
            }
            assertTrue(waited >= TomesGateArithmeticTest.smolderLastFrontTicks(), waited + " under the last front");
        }
        assertEquals(1, casts, "control: the accepted Smolder is found");
        int use = st.indexOf("USE ");
        assertEquals("PROBE_MANA ", st.get(use - 1), "the whistle's mana read before");
        assertEquals(List.of("WAIT 1", "PROBE_MANA "), st.subList(use + 1, use + 3), "and after");
        int refill = st.lastIndexOf("CMD rpg mana refill");
        assertEquals(List.of("PROBE_MANA ", "RETURN "), st.subList(refill + 1, refill + 3), "the move's read before it");
    }

    /** TH6cR: the raise in the equip's own tick, after the wolf's kill, so the bound has no settle in it. */
    @Test
    void th6cR_theRaiseInTheEquipsTick() {
        List<String> st = steps("TH6cR");
        int raise = st.indexOf("CMD rpg playerxp set @s 5 levels");
        assertEquals("ACCESSORY equip 0", st.get(raise + 1));
        assertTrue(st.indexOf("CMD kill @e[tag=tw8,distance=..16]") < raise);
        assertTrue(st.indexOf("CMD tp @s ~10 ~ ~ -90 0") < st.indexOf("ACCESSORY equip 0"), "worn at G");
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-tomes-2.md"), StandardCharsets.UTF_8).replace("\r", "");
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
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("enchanting") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"));
    }
}
