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
 * GATE-strength (the seat's brief of 2026-12-08, PR str/d-gate): typed ALONE; lint clean; the pad, night, SURVIVAL'S
 * staging; SAFETY's shape (nothing aims a hit at him, every mob a NoAI tagged zombie, every driven fall a 2.15-block
 * {@code tp @s ~ ~2.15 ~ -90 0}); each falling attack's witness, {@code probe_self}, in the attack's own tick; SG1's control swing
 * with an EMPTY hand; SG4's window and its one tell; THE ONE ASK last; the parse table.
 */
class GateStrengthCommandTest {

    static final String GATE = "strength";
    static final List<String> ROWS = List.of("SG1", "SG2", "SG3", "SG4");
    static final String FALL = "CMD tp @s ~ ~2.15 ~ -90 0";
    static final String TURN = "CMD tp @s ~ ~ ~ -90 0";
    static final String TELL = "Hold the Bone Club. Jump and hit the zombie on your way down, three or four times, and watch"
            + " the Strength bar above your hotbar. Each jump attack throws the zombie back, and it stays where it lands: walk to it"
            + " for the next. Then stop attacking and watch it refill.";
    static final String ASK = "ASK 1 1200 When your jump attack hit, did the Strength bar above your hotbar drop by 10?";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateStrengthCommandTest.class.getClassLoader()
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

    @Test
    void typedAlone_theRowsInOrder_lintClean_thePadAtNight() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> queue = SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList();
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue);
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        assertEquals(List.of(), ScenarioLint.lint(GATE, l.gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = steps("setup");
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -4 6 4") && setup.contains("TRACE true"), setup.toString());
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000")
                && setup.contains("DIFFICULTY normal") && setup.contains("CMD rpg playerxp set @s 1 levels"));
    }

    /** K4 (2026-12-09): the bodies that must be THROWN keep their AI; the rest are NoAI. */
    static final List<String> THROWN = List.of("j2", "j3a", "j4");
    static final String NO_HARM = "{id:\"minecraft:attack_damage\",base:0.0},{id:\"minecraft:movement_speed\",base:0.0}]";

    /**
     * SAFETY's shape: NO step aims a hit at him (no {@code damage}, no {@code rpg damage}, no {@code kill @s}); every mob a
     * zombie tagged {@code selftest}: the three that must be thrown ({@link #THROWN}, K4) WITH their AI and both
     * {@code attack_damage} 0 and {@code movement_speed} 0 (the pad rule), the other two NoAI; every kill bounded; his only
     * teleports are the stand's centring and the three driven falls, each exactly {@code tp @s ~ ~2.15 ~}.
     */
    @Test
    void safety_noHitAtHim_thrownBodiesHarmless_restNoAI_threeDrivenFalls() {
        List<String> all = all();
        int summons = 0;
        int falls = 0;
        List<String> withAi = new ArrayList<>();
        for (String c : all) {
            assertFalse(c.startsWith("CMD damage") || c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s"), c);
            if (c.startsWith("CMD summon ")) {
                summons++;
                assertTrue(c.startsWith("CMD summon zombie ") && c.contains("\"selftest\"]"), c);
                Matcher tag = Pattern.compile("Tags:\\[\"([a-z0-9]+)\",\"selftest\"]").matcher(c);
                assertTrue(tag.find(), c);
                if (THROWN.contains(tag.group(1))) {
                    assertFalse(c.contains("NoAI"), c);
                    assertTrue(c.contains(NO_HARM), c);
                    withAi.add(tag.group(1));
                } else {
                    assertTrue(c.contains("NoAI:1b"), c);
                }
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
            if (c.contains("tp @s")) {
                if (c.equals(FALL)) falls++;
                else if (!c.equals(TURN)) assertEquals("CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", c);
            }
        }
        assertEquals(5, summons, "j2, j3a, j3b, j3c, j4");
        assertEquals(THROWN, withAi, "K4: exactly the thrown three keep their AI");
        assertEquals(3, falls, "SG2, SG3's (b) and (c)");
        assertEquals(List.of(FALL), steps("SG2").stream().filter(FALL::equals).toList());
        assertEquals(List.of(FALL, FALL), steps("SG3").stream().filter(FALL::equals).toList());
    }

    /**
     * HIS BOX'S HEIGHT, READ (javap, {@code run/versions/26.3/paper-26.3.jar}, manifest {@code 26.3-273-f9a9898},
     * 2026-12-09): {@code Avatar.<clinit>} sets {@code STANDING_DIMENSIONS = EntityDimensions.scalable(0.6f, 1.8f)
     * .withEyeHeight(1.62f)} (offsets 21 to 48); {@code scalable} multiplies it by the {@code scale} attribute, whose
     * default {@code Attributes} registers as 1.0 ({@code RangedAttribute("attribute.name.scale", 1.0, 0.0625, 16.0)},
     * offsets 827 to 841). Our code writes {@code SCALE} only on mobs and summons ({@code MobBodyApplier}), never on him.
     * The float is kept as the jar holds it: {@code (double) 1.8f}.
     */
    static final double HIS_BOX_HEIGHT = (double) 1.8f;

    /**
     * THE SEAT'S AMENDMENT 4, V2 (2026-12-09), the rule its U2 ruling broke: EVERY LIFT IN THIS FILE KEEPS HIS WHOLE BOX
     * INSIDE THE AIR THE PAD BUILDS. His feet's dy (the pad's own {@code Stand.feetY() - floorY()}, 1) plus the lift plus
     * {@link #HIS_BOX_HEIGHT} is below {@code SelfTestPadShape.RIM_HEIGHT + 1}, the top face of the pad's highest air
     * cell. Above it is a cell no step builds, clears or reads (strength-reads.md, U2). Every lift is found by the lint's
     * own {@code ScenarioLint.isLift}, never by a typed form, and their count is held so the loop cannot pass empty.
     */
    @Test
    void everyLift_keepsHisWholeBoxInsideThePadsAir() {
        SelfTestPadShape.Stand stand = SelfTestPadShape.stand(0, 0);
        int feetDy = stand.feetY() - stand.floorY();
        assertEquals(1, feetDy, "his feet stand at dy 1 (SelfTestPadShape)");
        double ceiling = SelfTestPadShape.RIM_HEIGHT + 1;
        Pattern up = Pattern.compile("^tp\\s+@s\\s+~\\s+~(-?\\d+(?:\\.\\d+)?)\\s");
        List<String> lifts = new ArrayList<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD || !ScenarioLint.isLift(st.arg())) continue;
                Matcher m = up.matcher(st.arg().trim());
                assertTrue(m.find(), st.arg());
                double top = feetDy + Double.parseDouble(m.group(1)) + HIS_BOX_HEIGHT;
                assertTrue(top < ceiling, s.row() + ": " + st.arg() + " puts the top of his box at dy " + top
                        + ", not below " + ceiling);
                lifts.add(s.row());
            }
        }
        assertEquals(List.of("SG2", "SG3", "SG3"), lifts, "the three lifts, each checked");
    }

    /**
     * Each driven attack: a falling one is {@code tp @s ~ ~2.15 ~ -90 0}, {@code wait 5}, {@code probe_self}, {@code attack}, the
     * witness in the attack's own tick; the ground one (SG3 a) is {@code tp @s ~ ~ ~ -90 0}, {@code wait 1}, {@code probe_self}, {@code attack}. Each turn meets the lint's VIEW_UNSET: two ticks at most before the press, or, for an attack after a lift, five (U1, {@code ScenarioLint.LIFT_ATTACK_WINDOW_TICKS}).
     * Every attack is followed by {@code reset_charge} (the click's server half, which {@code Player#attack} skips) and a
     * wait before any Strength read.
     */
    @Test
    void everyAttack_itsWitnessInItsTick_thenTheChargeReset_thenAWaitBeforeARead() {
        List<String> attacks = new ArrayList<>();
        for (String r : ROWS) {
            List<String> st = steps(r);
            for (int i = 0; i < st.size(); i++) {
                if (!st.get(i).startsWith("ATTACK ")) continue;
                attacks.add(r + " " + st.get(i));
                assertEquals("PROBE_SELF ", st.get(i - 1), r + ": the witness, in the attack's tick");
                assertEquals("RESET_CHARGE ", st.get(i + 1), r);
                assertTrue(st.get(i + 2).startsWith("WAIT "), r + ": a wait before the next read");
                boolean falling = st.get(i - 3).equals(FALL) && st.get(i - 2).equals("WAIT 5");
                boolean ground = st.get(i - 3).equals(TURN) && st.get(i - 2).equals("WAIT 1");
                assertEquals(!st.get(i).equals("ATTACK j3a"), falling, r + " " + st.get(i));
                assertEquals(st.get(i).equals("ATTACK j3a"), ground, r + " " + st.get(i));
            }
        }
        assertEquals(List.of("SG2 ATTACK j2", "SG3 ATTACK j3a", "SG3 ATTACK j3b", "SG3 ATTACK j3c"), attacks);
        assertFalse(steps("SG1").stream().anyMatch(s -> s.startsWith("ATTACK ")), "SG1 attacks nothing");
        assertFalse(steps("SG4").stream().anyMatch(s -> s.startsWith("ATTACK ") || s.startsWith("SWING ")), "SG4 is his");
    }

    static final String PLACE = "PROBE_POSITIONS zombie 64";

    /**
     * K4, SG2 and SG3 (a): the thrown body's place is read TWICE, each a {@code probe_positions} right after a
     * {@code probe_self} (his feet and the offset, in one tick): once before the attack (before SG2's lift), once after it.
     * The ticks from the attack to the second read are the file's waits, and the same in both rows: {@link #displacementTicks}.
     */
    @Test
    void k4_theThrownBodysPlace_readBeforeAndAfter_theSameTicksInBothRows() {
        for (String[] r : List.of(new String[] {"SG2", "ATTACK j2"}, new String[] {"SG3", "ATTACK j3a"})) {
            List<String> st = steps(r[0]);
            int attack = st.indexOf(r[1]);
            List<Integer> reads = new ArrayList<>();
            for (int i = 0; i < st.size(); i++) if (st.get(i).equals(PLACE)) reads.add(i);
            List<Integer> mine = reads.stream().filter(i -> i < attack + 30 && i > attack - 12).toList();
            assertEquals(2, mine.size(), r[0] + ": before and after " + r[1]);
            for (int i : mine) assertEquals("PROBE_SELF ", st.get(i - 1), r[0] + ": his feet in the same tick");
            assertTrue(mine.getFirst() < attack && mine.get(1) > attack, r[0]);
            if (r[0].equals("SG2")) assertTrue(mine.getFirst() < st.indexOf(FALL), "SG2: before the lift");
            assertEquals(22, displacementTicks(r[0], r[1]), r[0]);
        }
        assertEquals(4, all().stream().filter(PLACE::equals).count(), "no other row reads a place");
    }

    /** The waits from the attack to the next {@code probe_positions}: the file's own, never typed. */
    static int displacementTicks(String row, String attack) {
        List<String> st = steps(row);
        int t = 0;
        for (String s : st.subList(st.indexOf(attack), st.size())) {
            if (s.startsWith("WAIT ")) t += Integer.parseInt(s.substring(5).trim());
            if (s.equals(PLACE)) return t;
        }
        throw new AssertionError(row + ": no read after " + attack);
    }

    /** SG1: Strength set to 0; the Bone Club's swing (A); later an EMPTY-HAND swing, the control; the club held again. */
    @Test
    void sg1_theStampSwing_thenTheEmptyHandControl() {
        List<String> st = steps("SG1");
        List<Integer> swings = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).equals("SWING ")) swings.add(i);
        assertEquals(2, swings.size());
        String held = null;
        List<String> heldAtSwing = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("HOLD ")) held = st.get(i).substring(5);
            if (st.get(i).equals("SWING ")) heldAtSwing.add(held);
        }
        assertEquals(List.of("bone_club", "empty"), heldAtSwing);
        assertTrue(st.indexOf("CMD rpg strength set 0") < swings.getFirst());
        assertEquals("bone_club", held, "the club is held again for the probes");
        assertEquals(4, st.stream().filter(s -> s.equals("PROBE_STRENGTH ")).count());
    }

    /** SG4: one tell, then a window of 1200 ticks read every 50; the kill before the ask; THE ONE ASK, the gate's last step. */
    @Test
    void sg4_theTell_theWindow_theOneAskLast() {
        List<String> all = all();
        assertEquals(List.of("TELL " + TELL), all.stream().filter(s -> s.startsWith("TELL ")).toList());
        assertEquals(List.of(ASK), all.stream().filter(s -> s.startsWith("ASK ")).toList());
        assertEquals(ASK, all.getLast(), "the ask is the gate's last step");
        List<String> st = steps("SG4");
        int tell = st.indexOf("TELL " + TELL);
        int waits = 0;
        int reads = 0;
        for (String s : st.subList(tell + 1, st.size())) {
            if (s.startsWith("WAIT ")) {
                assertEquals("WAIT 50", s);
                waits += 50;
            }
            if (s.equals("PROBE_STRENGTH ")) reads++;
        }
        assertEquals(1200, waits, "the window");
        assertEquals(24, reads, "a read every 50 ticks");
        assertTrue(st.indexOf("CMD kill @e[tag=j4,distance=..64]") < st.indexOf(ASK));
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-strength.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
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
    }
}
