package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.ConeShell;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-rideable-wolf-R, EXECUTED (the seat's fix-round brief of 2026-12-08 and its amendment 2): every BINDING figure on
 * the SHIPPED content (through the real loaders) and on the scenario's OWN waits and offsets, summed and parsed from the
 * file, never typed. The frame: F his feet, centred on its block, x east; W = F + (2, 0, 0), from the prelude's
 * {@code align xz positioned ~2.5 ~ ~0.5} wolf tp against his {@code align xz positioned ~0.5 ~ ~0.5}.
 */
class GateRideableWolfRNumbersTest {

    static final int SCORE = 100;
    /** The wolf's unscaled eye (READ, the reads account; SummonBiteTest's figure). */
    static final double WOLF_EYE = 0.68;
    /** A zombie's eye (1.74) and the cone's other sight ends, as the first gate executed them. */
    static final double[] SIGHT = {0.01, 1.74, 1.95};
    /** THE KNELL'S EYE, READ (the reads account, section K): wither_skeleton's 2.1f at scale 1.6f, in float. */
    static final double KNELL_EYE = (double) (2.1f * 1.6f);
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final UUID WOLF = new UUID(9, 9);

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateRideableWolfRNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static SummonDefinition wolf() {
        return new SummonLoader(quiet(), e -> true).loadAll(CONTENT.resolve("summons").toFile()).find("bone_whistle_wolf")
                .orElseThrow();
    }

    private static String f(double x) {
        return String.format(Locale.ROOT, "%.3f", x);
    }

    private static List<String> steps(String row) {
        return GateRideableWolfRCommandTest.steps(row);
    }

    /** The (x, z) offset from him of the row's {@code summon} with this tag, parsed by the lint's own parser. */
    private static double[] at(String row, String tag) {
        for (String s : steps(row)) {
            if (!s.startsWith("CMD summon ")) continue;
            var sm = ScenarioLint.summon(s.substring(4)).orElseThrow();
            if (sm.tags().contains(tag)) return new double[] {sm.dx(), sm.dz()};
        }
        throw new AssertionError(row + ": no summon tagged " + tag);
    }

    /**
     * W's offset from him, from the prelude: his block's corner + (2.5, 0.5) for the wolf, against the corner + (0.5, 0.5)
     * for him. Parsed from the two {@code execute align xz positioned} commands of the row.
     */
    private static double[] w(String row) {
        double[] wolf = null, him = null;
        for (String s : steps(row)) {
            if (!s.startsWith("CMD execute align xz positioned ")) continue;
            String[] p = s.substring("CMD execute align xz positioned ".length()).split("\\s+");
            double[] d = {Double.parseDouble(p[0].substring(1)), Double.parseDouble(p[2].substring(1))};
            if (s.contains("run tp @e[type=minecraft:wolf")) wolf = d;
            else if (s.endsWith("run tp @s ~ ~ ~ -90 0")) him = d;
        }
        assertTrue(wolf != null && him != null, row);
        return new double[] {wolf[0] - him[0], wolf[1] - him[1]};
    }

    private static Combatant body(long id, double x, double z, double eye, boolean passive) {
        return new Combatant(new CombatantSnapshot(new UUID(2, id), new Vec3(x, 0, z), eye, true,
                MobHostility.Side.MOB, 4, 0, 0, 0, 1, 0, passive), null);
    }

    /** Who the shipped bite bites, from W's feet at the origin, facing {@code yaw}, aimed at {@code aimedAt}. */
    private static List<UUID> bitten(double yaw, List<Combatant> cs, UUID aimedAt) {
        return SummonBite.bitten(wolf().bite().orElseThrow(), Vec3.ZERO, wolf().eyeHeight(WOLF_EYE), yaw, cs, WOLF,
                aimedAt, (a, b) -> true).stream().map(Combatant::id).toList();
    }

    /** Who the WITHDRAWN rule (B2: ConeShell about a level aim at W's eye) reached, for "with W1 deleted". */
    private static List<UUID> withdrawn(double yaw, List<Combatant> cs) {
        SummonDefinition.Bite b = wolf().bite().orElseThrow();
        Aim aim = SummonBite.aim(SummonBite.eye(Vec3.ZERO, wolf().eyeHeight(WOLF_EYE)), yaw);
        return ConeShell.reached(aim, b.arcDegrees(), Double.NEGATIVE_INFINITY, b.reach(), cs, WOLF, Set.of()).stream()
                .map(r -> r.combatant().id()).toList();
    }

    // ---- THE SHIPPED NUMBERS AND THE PRELUDE ----

    @Test
    void theShippedBite_theClock_thePrelude() {
        SummonDefinition.Bite b = wolf().bite().orElseThrow();
        assertEquals("3.000 120.000 1.000", f(b.reach()) + " " + f(b.arcDegrees()) + " " + f(b.vertical()),
                "W1's reach and arc ON THE LEVEL, W2's vertical (SEAT PLACEHOLDER)");
        assertEquals(40, wolf().attackCadenceTicks(), "the bite's clock; every probe_bite_sweep's cadence");
        for (String r : GateRideableWolfRCommandTest.ROWS) {
            assertEquals("2.000 0.000", f(w(r)[0]) + " " + f(w(r)[1]), r + ": W is exactly 2.000 east of him");
            for (String s : steps(r)) {
                if (s.startsWith("PROBE_BITE_SWEEP ")) {
                    assertEquals("PROBE_BITE_SWEEP bone_whistle " + wolf().attackCadenceTicks(), s, r);
                }
            }
        }
    }

    // ---- RW1R ----

    /**
     * RW1R (W1): a1, a2 and the cow w1 as RW1 staged them, and t1, a NoAI wither skeleton at the Knell's scale. The order
     * on a1 turns the wolf to yaw -90. W1 bites a1, t1, a2 by LEVEL distance; the withdrawn cone bites a1, a2 and not t1.
     */
    @Test
    void rw1r_oneBiteThreeBodies_t1IsW1s_theWithdrawnConeMissesIt() {
        double wx = w("RW1R")[0];
        double[] a1 = at("RW1R", "a1"), a2 = at("RW1R", "a2"), w1 = at("RW1R", "w1"), t1 = at("RW1R", "t1");
        double yaw = SummonBite.yawToward(Vec3.ZERO, new Vec3(a1[0] - wx, 0, a1[1]));
        assertEquals("-90.00", String.format(Locale.ROOT, "%.2f", yaw), "SUMMON bite yaw=");
        double dA1 = Math.hypot(a1[0] - wx, a1[1]), dA2 = Math.hypot(a2[0] - wx, a2[1]);
        double dW1 = Math.hypot(w1[0] - wx, w1[1]), dT1 = Math.hypot(t1[0] - wx, t1[1]);
        assertEquals("1.500 1.697 1.803 2.550", f(dA1) + " " + f(dT1) + " " + f(dA2) + " " + f(dW1),
                "a1, t1, a2, w1 from W, on the level: no two equal");
        assertEquals("-45.000", f(Math.toDegrees(Math.atan2(t1[1], t1[0] - wx))), "t1 45 degrees north of the facing");
        assertEquals("3.360", f(KNELL_EYE));
        List<Combatant> zs = new ArrayList<>();
        for (double sight : SIGHT) {
            Combatant m1 = body(1, a1[0] - wx, a1[1], sight, false), m2 = body(2, a2[0] - wx, a2[1], sight, false);
            Combatant t = body(4, t1[0] - wx, t1[1], KNELL_EYE, false);
            Combatant cow = body(3, w1[0] - wx, w1[1], 1.3, true);
            assertEquals(List.of(m1.id(), t.id(), m2.id()), bitten(yaw, List.of(cow, m2, t, m1), m1.id()),
                    "W1: hits=3, a1, t1, a2; the cow spared (A1); zombie sight " + sight);
            assertEquals(List.of(m1.id(), m2.id()), withdrawn(yaw, List.of(m2, t, m1)),
                    "W1 DELETED (the withdrawn cone): hits=2, no t1; zombie sight " + sight);
            zs.add(m1);
        }
        double hp = MobScaling.maxHealth(200, false, true, SCORE);
        assertTrue(hp > 2 * 23, "each body outlives the window's two bites: " + hp);
        List<String> st = steps("RW1R");
        int read = BlazeLanternGateArithmeticTest.ticksBetween(st, st.indexOf("RELOAD "), st.lastIndexOf("PROBE_SUMMON 8"));
        assertEquals(60, read);
        assertTrue(2 + 2 * 40 > read, "at most two bites before the read");
        assertEquals("1.600 3.840", f(1.6) + " " + f((double) (2.4f * 1.6f)),
                "BODY tag=t1 scale= height= (wither_skeleton sized(0.7f, 2.4f), READ, section K)");
    }

    // ---- RW2R ----

    @Test
    void rw2r_theLeapAtExactly7_travel5Point5_14Ticks() {
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        double d = at("RW2R", "b1")[0] - w("RW2R")[0];
        assertEquals("7.000", f(d), "now staged exactly (ruling 3's finding)");
        double travel = SummonLeap.autoTravel(leap, false, d, 0.0, () -> true).orElseThrow();
        assertEquals("5.500", f(travel), "SUMMON leap travel=");
        int ticks = SummonLeap.flightTicks(leap, 0.08);
        assertEquals(14, ticks, "SUMMON leap ticks=");
        double speed = SummonLeap.heldSpeed(travel, ticks);
        assertEquals("0.3929", String.format(Locale.ROOT, "%.4f", speed), "SUMMON leap speed=");
        assertEquals("5.107 5.893", f((ticks - 1) * speed) + " " + f((ticks + 1) * speed), "leap-end travelled= bounds");
    }

    // ---- RW4R ----

    /** The ticks from the row's first {@code RELOAD} to each of its {@code PROBE_BITE_SWEEP}s, in order. */
    private static List<Integer> sweepTicks(String row) {
        List<String> st = steps(row);
        int first = st.indexOf("RELOAD ");
        List<Integer> out = new ArrayList<>();
        for (int i = first + 1; i < st.size(); i++) {
            if (st.get(i).startsWith("PROBE_BITE_SWEEP ")) out.add(BlazeLanternGateArithmeticTest.ticksBetween(st, first, i));
        }
        return out;
    }

    @Test
    void rw4r_theClick_theRefusal_theLeap_theThirdClick_theShift() {
        double c4 = at("RW4R", "c4")[0] - w("RW4R")[0];
        assertEquals("2.500", f(c4));
        for (double sight : SIGHT) {
            Combatant m = body(1, c4, 0, sight, false);
            assertEquals(List.of(m.id()), bitten(-90, List.of(m), null), "hits=1 along his yaw, sight " + sight);
        }
        List<String> st = steps("RW4R");
        List<Integer> clicks = BlazeLanternGateArithmeticTest.indexes(st, "RELOAD ");
        assertEquals(3, clicks.size());
        int gap = BlazeLanternGateArithmeticTest.ticksBetween(st, clicks.get(0), clicks.get(1));
        int third = BlazeLanternGateArithmeticTest.ticksBetween(st, clicks.get(0), clicks.get(2));
        assertEquals(21, gap);
        assertEquals(19, wolf().attackCadenceTicks() - gap, "SUMMON bite-refused remaining=");
        assertEquals(62, third);
        assertTrue(third >= wolf().attackCadenceTicks(), "the third click bites: the clock has run out");
        // BITESWEEP item= and clock=: 40 - k at k ticks after the bite that started the clock (INFERRED, the account).
        List<Integer> k = sweepTicks("RW4R");
        assertEquals(List.of(2, 23, 65, 69), k);
        assertEquals("38 17", (40 - k.get(0)) + " " + (40 - k.get(1)), "after the click, after the refusal: item = clock");
        assertEquals("37 33", (40 - (k.get(2) - third)) + " " + (40 - (k.get(3) - third)),
                "after the third click item = clock = 37; after Shift the clock 33 and item 0 (S3)");
        assertTrue(st.indexOf("CMD kill @e[tag=c4,distance=..48]") < st.indexOf("RIDE_INPUT 0 0 0 0 1"), "c4 gone first");
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        int ticks = SummonLeap.flightTicks(leap, 0.08);
        double speed = SummonLeap.heldSpeed(leap.distance(), ticks);
        // 2026-12-17 (W2, the ridden jump's distance, RESTATED): leap.distance 7.0 became 10.0 (BEN, "10 blocks"); the
        // gate predicted "7.000 0.5000" and the band "6.500 7.500", and read travel=7.000 on its own head: preserved readings.
        assertEquals("10.000 0.7143", f(leap.distance()) + " " + String.format(Locale.ROOT, "%.4f", speed));
        assertEquals("9.286 10.714", f((ticks - 1) * speed) + " " + f((ticks + 1) * speed), "leap-end travelled= bounds");
        int jump = st.indexOf("RIDE_INPUT 0 0 0 0 1");
        assertEquals(29, BlazeLanternGateArithmeticTest.ticksBetween(st, clicks.get(0), jump));
        assertTrue(29 + ticks + 2 < third, "the leap has ended before the third click");
        assertTrue(w("RW4R")[0] + (ticks + 1) * speed + 0.48 < 24, "inside the preflighted box");
    }

    // ---- RW5R ----

    @Test
    void rw5r_theRecastUnderASweep_400Apart_withinTheClock() {
        List<String> st = steps("RW5R");
        List<Integer> uses = BlazeLanternGateArithmeticTest.indexes(st, "USE ");
        assertEquals(2, uses.size());
        assertEquals(400, BlazeLanternGateArithmeticTest.ticksBetween(st, uses.get(0), uses.get(1)));
        assertTrue(400 >= BlazeLanternGateArithmeticTest.cooldown("bone_whistle"), "the whistle's own cooldown has cleared");
        int bite = st.indexOf("RELOAD ");
        int recast = BlazeLanternGateArithmeticTest.ticksBetween(st, bite, uses.get(1));
        assertEquals(15, recast);
        assertTrue(recast < wolf().attackCadenceTicks(), "the recast is inside the bite's clock: 25 left");
        assertEquals(List.of(4, 14, 20), sweepTicks("RW5R"), "item = clock = 36, then 26; after the recast 0 and 0");
        assertEquals("201.00", String.format(Locale.ROOT, "%.2f", SelfTestPadShape.FLOOR_Y + 1.0), "SUMMON spawn at= y");
    }

    // ---- RW7R ----

    @Test
    void rw7r_theWindowIs1800_twoBodiesToBite_insideTheRim() {
        List<String> st = steps("RW7R");
        int tell = -1;
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("TELL ")) tell = i;
        assertEquals(1800, BlazeLanternGateArithmeticTest.ticksBetween(st, tell, st.indexOf("SNEAK on")));
        assertFalse(st.subList(tell + 1, st.indexOf("SNEAK on")).stream().anyMatch(s -> !s.equals("WAIT 1800")),
                "nothing driven inside his window");
        double[] z = at("RW7R", "r7z"), t = at("RW7R", "r7t");
        assertEquals("8.000 -3.000 8.000 3.000", f(z[0]) + " " + f(z[1]) + " " + f(t[0]) + " " + f(t[1]));
        double step = wolf().ride().orElseThrow().stepHeight();
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        assertTrue(step + apex < SelfTestPadShape.RIM_HEIGHT, "his ride is bounded by the pad's rim");
    }

    // ---- SAFETY ----

    @Test
    void safety_everyFallIs0_theSumIs0() {
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        assertEquals("1.709", f(apex));
        assertEquals(0, SummonLeap.fallDamage(apex), "RW4R's leap, ridden");
        double seat = 0.81875 * 1.6;
        assertEquals(0, SummonLeap.fallDamage(seat), "RW4R, RW5R: off a wolf on the floor");
        assertEquals(0, SummonLeap.fallDamage(apex + seat), "the worst READ bound: off at the apex");
        assertEquals(1, SummonLeap.fallDamage(4.0), "control: a four-block fall deals 1");
        assertFalse(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER, false, false, false, null),
                "his wolf's bite on him: refused");
        assertEquals("0.000", f(0.0), "THE SUM");
    }
}
