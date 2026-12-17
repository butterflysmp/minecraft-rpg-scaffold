package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-solar-divergence (the seat's gate brief, 2026-12-17): typed ALONE; lint clean; every row but the ask picks Fire Melee
 * with Solar Divergence on Q through the Build screen (his saved melee/fire cell names another ultimate, READ); every staged
 * mob is summoned by vanilla {@code summon}, placed by G1 one tick after its summon and probed after; WN1's and RD1's
 * presses are driven with the view set one tick before each; LF1 and AT1 are his own hands, each with a tell and a
 * generous wait, and nothing driven; the only hits aimed at him are RD1's two; ONE ask, the seat's words, in its own last
 * row; the parse table carries every command the gate sends.
 */
class GateSolarDivergenceCommandTest {

    static final String GATE = "solar-divergence";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-solar-divergence.md");
    static final List<String> ROWS = List.of("WN1", "RD1", "LF1", "AT1", "ASK1");

    /** The seat's ask, word for word, after the mode word. */
    static final String ASK = "While Solar Divergence was active, did a red bar at the top of your screen show your charges and"
            + " count the seconds down? Answer: yes, or no.";

    /** The pick, SF12's clicks with Melee for Ranger and Solar Divergence for Solar Flare, each followed by 3 ticks. */
    static final List<String> PICK = List.of("CMD build", "WAIT 3", "CLICK Class", "WAIT 3", "CLICK Melee", "WAIT 3",
            "CLICK Element", "WAIT 3", "CLICK Fire", "WAIT 3", "CLICK Q: ", "WAIT 3", "CLICK Solar Divergence", "WAIT 3",
            "CLOSE ", "WAIT 2", "EXPECT_CELL melee fire");

    static final String STAND = "CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0";
    static final String VIEW = "CMD tp @s ~ ~ ~ -90 0";
    static final String HIT = "CMD damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]";

    /** A NoAI zombie body (first-update's, its attack and health left open), at (east, south) from his stand. */
    static String zombie(String tag, int east, int south, String attack, String health) {
        return "CMD summon zombie ~" + east + " ~ ~" + south + " {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:[\""
                + tag + "\",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:" + health + "},{id:\"minecraft:"
                + "attack_damage\",base:" + attack + "},{id:\"minecraft:movement_speed\",base:0.0}],Health:" + health + "f}";
    }

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateSolarDivergenceCommandTest.class.getClassLoader()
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
    void typedAlone_setupThenTheFiveRows() {
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
    }

    /** Lint clean, every rule; the setup is the pad, the whole interior preflighted, night, clear, normal, traced. */
    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced_armourEmptied() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13"), "the pad's whole interior");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            assertTrue(setup.contains("CMD item replace entity @s " + slot + " with minecraft:air"), slot);
        }
    }

    /** Every row but the ask: back to the stand, cleared, then the pick, then the stone held. His level is READ (50). */
    @Test
    void everyRowPicksFireMeleeWithSolarDivergenceOnQ_thenHoldsTheStone() {
        for (String row : List.of("WN1", "RD1", "LF1", "AT1")) {
            List<String> st = steps(row);
            assertEquals(List.of("RETURN ", "WAIT 2", "CLEAR_INVENTORY ", "CLEAR_STATE ", "ACCESSORY clear", "WAIT 2"),
                    st.subList(0, 6), row);
            assertEquals(PICK, st.subList(6, 6 + PICK.size()), row);
            assertTrue(st.indexOf("STONE ") > 6 + PICK.size() - 1 && st.indexOf("HOLD stone") == st.indexOf("STONE ") + 1, row);
        }
        assertTrue(all().stream().noneMatch(s -> s.contains("playerxp")), "his level is READ (50), never staged");
    }

    /** G1: every summon is placed one tick after it by its own tag, then probed (health and place) after the placing. */
    @Test
    void everyBody_placedByG1_probedAfter_hisStandFirst() {
        Map<String, List<String>> bodies = Map.of(
                "RD1", List.of(zombie("r1", 3, 0, "0.2", "200.0")),
                "AT1", List.of(zombie("a1", 12, -2, "0.0", "1000.0"), zombie("a2", 12, 0, "0.0", "1000.0"),
                        zombie("a3", 12, 2, "0.0", "1000.0")));
        for (String row : ROWS) {
            assertEquals(bodies.getOrDefault(row, List.of()), steps(row).stream().filter(s -> s.startsWith("CMD summon ")).toList(),
                    row);
        }
        for (var e : bodies.entrySet()) {
            List<String> st = steps(e.getKey());
            for (String body : e.getValue()) {
                String tag = body.replaceAll("(?s).*Tags:\\[\"([a-z0-9]+)\".*", "$1");
                String east = body.replaceAll("^CMD summon zombie ~(-?\\d+) .*", "$1");
                int south = Integer.parseInt(body.replaceAll("^CMD summon zombie ~-?\\d+ ~ ~(-?\\d+) .*", "$1"));
                String place = "CMD execute align xz positioned ~" + east + ".5 ~ ~" + (south + 0.5) + " run tp @e[tag=" + tag
                        + ",distance=..16,limit=1] ~ ~ ~ 90 0";
                int i = st.indexOf(place);
                assertTrue(i > st.indexOf(body), e.getKey() + " " + tag + ": placed after its summon: " + place);
                assertEquals("WAIT 1", st.get(st.indexOf(st.stream().filter(s -> s.startsWith("CMD summon ")).toList().getLast()) + 1),
                        e.getKey() + ": one tick after the summons");
                assertTrue(st.indexOf("PROBE_AT " + tag) > i, e.getKey() + " " + tag + ": its place read after the placing");
                assertFalse(body.contains("mob_id"), "no mob_id of ours");
            }
        }
        assertEquals(STAND, steps("RD1").get(steps("RD1").indexOf(bodies.get("RD1").getFirst()) - 1), "RD1: his stand first");
        assertEquals("CMD execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0",
                steps("AT1").get(steps("AT1").indexOf(bodies.get("AT1").getFirst()) - 1), "AT1: his stand S first");
    }

    /** WN1: Strength set, read, Q (the cast), read; then a Left and a second Q; the view set one tick before each press. */
    @Test
    void wn1_theCast_theStrengthReads_theTwoSwallowedPresses() {
        List<String> st = steps("WN1");
        assertEquals(2, st.stream().filter("DROP selected"::equals).count());
        assertEquals(1, st.stream().filter("SWING HAND"::equals).count());
        int first = st.indexOf("DROP selected");
        int swing = st.indexOf("SWING HAND");
        int second = st.lastIndexOf("DROP selected");
        assertTrue(first < swing && swing < second);
        for (int press : List.of(first, swing, second)) {
            assertEquals(List.of(VIEW, "WAIT 1"), st.subList(press - 2, press), "the view one tick before");
        }
        assertEquals("PROBE_STRENGTH ", st.get(first - 3));
        assertEquals(List.of("WAIT 5", "PROBE_STRENGTH "), st.subList(first + 1, first + 3));
        assertTrue(st.indexOf("CMD rpg mana refill") < first, "Sunder could cast if the takeover were deleted");
        assertTrue(st.stream().noneMatch(s -> s.startsWith("USE ") || s.startsWith("ATTACK ") || s.startsWith("TELL ")));
    }

    /** RD1: the control hit before the cast, the window's hit after it; nothing else aimed at him. */
    @Test
    void rd1_theControlHit_theCast_theCutHit() {
        List<String> st = steps("RD1");
        int drop = st.indexOf("DROP selected");
        assertEquals(1, st.stream().filter("DROP selected"::equals).count());
        assertTrue(st.indexOf(HIT) < drop && drop < st.lastIndexOf(HIT));
        assertEquals(List.of(VIEW, "WAIT 1"), st.subList(drop - 2, drop));
        assertTrue(st.indexOf("PROBE_AT r1") < st.indexOf(HIT), "r1's place read before the first hit");
        assertEquals("CMD kill @e[tag=r1,distance=..16]", st.getLast());
    }

    /** The seat's words for each real-hands tell, tightened by CC, and the hands-off tell after. */
    static final String LF1_TELL = "Your turn now. Press the Ability Stone's ultimate key once. Then press Space once and let"
            + " go. Touch nothing until you are back on the ground and the next message appears.";
    static final String AT1_TELL = "Your turn now. Three zombies stand 12 blocks in front of you. Press the Ability Stone's"
            + " ultimate key once. Then press Space once: you are thrown up. While you are in the air, look at the zombies and"
            + " right-click with the stone: a fireball flies at them, and you crash down where it lands. You may do that up to"
            + " three times, pressing Space again from the ground each time. Then take your hands off until the next message.";

    /** LF1, AT1: real hands; his column read before the tell; a generous wait; nothing driven; the window's end waited out. */
    @Test
    void lf1_at1_realHands_aTellAndAGenerousWait_noDrivenPress() {
        for (String row : List.of("LF1", "AT1")) {
            List<String> st = steps(row);
            List<String> tells = st.stream().filter(s -> s.startsWith("TELL ")).toList();
            assertEquals(2, tells.size(), row);
            assertEquals("TELL " + (row.equals("LF1") ? LF1_TELL : AT1_TELL), tells.getFirst());
            assertTrue(tells.getLast().startsWith("TELL Hands off now."), row);
            int tell = st.indexOf(tells.getFirst());
            assertEquals("PROBE_BLOCKS AIR 0 0 0 0 10 0", st.get(tell - 1), row + ": his column read just before");
            assertTrue(Long.parseLong(st.get(tell + 1).substring(5)) >= 600, row + ": a generous wait");
            int off = st.indexOf(tells.getLast());
            assertTrue(Long.parseLong(st.get(off + 1).substring(5)) > GateSolarDivergenceNumbersTest.window().durationTicks(),
                    row + ": a window cast at the first wait's last tick has ended before the next row");
            assertTrue(st.stream().noneMatch(s -> s.startsWith("ATTACK ") || s.startsWith("USE ") || s.startsWith("SWING ")
                    || s.startsWith("DROP ") || s.startsWith("CMD damage")), row + ": his own hands");
        }
    }

    /** The only hits aimed at him are RD1's two; ONE ask, in ASK1, the last row, the seat's words. */
    @Test
    void safety_onlyRd1AimsAtHim_oneAskLast() {
        for (String row : ROWS) {
            for (String s : steps(row)) {
                if (s.startsWith("CMD damage")) assertEquals("RD1", row, s);
                assertFalse(s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
            }
        }
        assertEquals(2, steps("RD1").stream().filter(HIT::equals).count());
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
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
