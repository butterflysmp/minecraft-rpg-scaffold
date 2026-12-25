package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.Defense;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.mob.MobGearScore;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SoulBond;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-wolf-enchants, EXECUTED (the seat's brief of 2026-12-10, PART D): every BINDING figure on the SHIPPED content
 * (through the real loaders) and on the scenario's OWN waits, placing lines and staging, parsed from the file, never
 * typed. The frame: F his feet, centred on its block (X, Z its corner), x east; W = F + (2, 0, 0). A placing line's
 * {@code ~dx ~ ~dz} is from his block's corner, so the body stands at F + (dx - 0.5, dz - 0.5).
 *
 * <p>G3: every tick count goes through {@link #anchored}, which refuses a span with a {@code kill} inside it (a kill
 * settles for as long as a body is dying, so the waits across it lie).
 */
class GateWolfEnchantsNumbersTest {

    static final int SCORE = 100;
    static final double WOLF_EYE = 0.68;
    static final double[] SIGHT = {0.01, 1.74, 1.95};
    static final double KNELL_EYE = (double) (2.1f * 1.6f);
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final UUID WOLF = new UUID(9, 9);
    private static final UUID HIM = new UUID(8, 1);
    private static final UUID BODY = new UUID(8, 2);
    private static final UUID MOB = new UUID(8, 3);
    private static final Pattern ATTACK = Pattern.compile("\\{id:\"minecraft:attack_damage\",base:([0-9.]+)}");
    private static final Pattern BY = Pattern.compile("^damage (\\S+) [0-9.]+ minecraft:mob_attack by @e\\[tag=([a-z0-9]+),limit=1]$");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateWolfEnchantsNumbersTest-" + System.nanoTime());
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
        return GateWolfEnchantsCommandTest.steps(row);
    }

    /**
     * G3: the ticks from step {@code from} to step {@code to}, refused if a {@code kill} lies between them (its settle
     * adds ticks no wait names: 20 read in RW4R).
     */
    static int anchored(List<String> st, int from, int to) {
        for (int i = from + 1; i < to; i++) {
            if (st.get(i).startsWith("CMD kill ")) throw new AssertionError("a kill between the anchor and the read: " + st.get(i));
        }
        return BlazeLanternGateArithmeticTest.ticksBetween(st, from, to);
    }

    /** G1: each placed body's (x, z) from F, by its tag, parsed from its placing line. */
    static Map<String, double[]> placed(String row) {
        Map<String, double[]> out = new LinkedHashMap<>();
        for (String s : steps(row)) {
            Matcher m = GateWolfEnchantsCommandTest.PLACING.matcher(s);
            if (m.matches()) out.put(m.group(3), new double[] {Double.parseDouble(m.group(1)) - 0.5,
                    Double.parseDouble(m.group(2)) - 0.5});
        }
        return out;
    }

    private static double[] at(String row, String tag) {
        double[] p = placed(row).get(tag);
        if (p == null) throw new AssertionError(row + ": " + tag + " has no placing line (G1)");
        return p;
    }

    /** W's offset from him, from the prelude's two {@code align xz positioned} tps (the wolf's and his). */
    private static double[] w(String row) {
        double[] wolf = null, him = null;
        for (String s : steps(row)) {
            if (!s.startsWith("CMD execute align xz positioned ") || s.contains("@e[tag=")) continue;
            String[] p = s.substring("CMD execute align xz positioned ".length()).split("\\s+");
            double[] d = {Double.parseDouble(p[0].substring(1)), Double.parseDouble(p[2].substring(1))};
            if (s.contains("run tp @e[type=minecraft:wolf")) wolf = d;
            else if (s.endsWith("run tp @s ~ ~ ~ -90 0")) him = d;
        }
        assertTrue(wolf != null && him != null, row);
        return new double[] {wolf[0] - him[0], wolf[1] - him[1]};
    }

    /** The AT line's x= and z= the placing gives, from his block's corner (X, Z): {@code <X+n>.ddd}. */
    private static String atLine(String row, String tag) {
        double[] p = at(row, tag);
        return "x=" + corner("X", p[0] + 0.5) + " z=" + corner("Z", p[1] + 0.5);
    }

    private static String corner(String axis, double d) {
        long whole = (long) Math.floor(d);
        String frac = String.format(Locale.ROOT, "%.3f", d - whole).substring(1);
        return "<" + axis + (whole < 0 ? "" : "+") + whole + ">" + frac;
    }

    private static Combatant body(long id, double x, double z, double eye, boolean passive) {
        return new Combatant(new CombatantSnapshot(new UUID(2, id), new Vec3(x, 0, z), eye, true,
                MobHostility.Side.MOB, 4, 0, 0, 0, 1, 0, passive), null);
    }

    private static List<UUID> bitten(double yaw, List<Combatant> cs, UUID aimedAt) {
        return SummonBite.bitten(wolf().bite().orElseThrow(), Vec3.ZERO, wolf().eyeHeight(WOLF_EYE), yaw, cs, WOLF,
                aimedAt, (a, b) -> true).stream().map(Combatant::id).toList();
    }

    // ---- G1 AND G3: THE PLACES AND THE ANCHOR ----

    /**
     * G1, EXECUTED: every placed body's level distance from W, and the AT line each placing gives. Each is the old gates'
     * coordinate-table point (the RW gate's summon offsets and the SE gate's), now reached by the placing, not the summon.
     */
    @Test
    void g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine() {
        Map<String, String> got = new LinkedHashMap<>();
        for (String r : GateWolfEnchantsCommandTest.ROWS) {
            if (!r.equals("SE2")) assertEquals("2.000 0.000", f(w(r)[0]) + " " + f(w(r)[1]), r + ": W is 2.000 east of him");
            for (var e : placed(r).entrySet()) {
                double d = Math.hypot(e.getValue()[0] - 2.0, e.getValue()[1]);
                got.put(r + " " + e.getKey(), f(d) + " " + atLine(r, e.getKey()));
            }
        }
        Map<String, String> want = new LinkedHashMap<>();
        want.put("RW1R2 a1", "1.500 x=<X+4>.000 z=<Z+0>.500");
        want.put("RW1R2 a2", "1.803 x=<X+4>.000 z=<Z+1>.500");
        want.put("RW1R2 w1", "2.550 x=<X+5>.000 z=<Z+0>.000");
        want.put("RW1R2 t1", "1.697 x=<X+3>.700 z=<Z-1>.300");
        want.put("RW2R2 b1", "7.000 x=<X+9>.500 z=<Z+0>.500");
        want.put("RW4R2 c4", "2.500 x=<X+5>.000 z=<Z+0>.500");
        want.put("SE1 s1a", "1.500 x=<X+4>.000 z=<Z+0>.500");
        want.put("SE3 p3", "5.000 x=<X+6>.500 z=<Z-3>.500");
        want.put("SE3 q3", "5.000 x=<X+6>.500 z=<Z+3>.500");
        want.put("SE4 q4", "5.000 x=<X+6>.500 z=<Z+3>.500");
        want.put("SE5 p5", "5.000 x=<X+6>.500 z=<Z-3>.500");
        want.put("SE5 q5", "5.000 x=<X+6>.500 z=<Z+3>.500");
        want.put("RW7R2 r7z", "6.708 x=<X+8>.500 z=<Z-3>.500");
        want.put("RW7R2 r7t", "6.708 x=<X+8>.500 z=<Z+3>.500");
        assertEquals(want, got);
        for (String r : GateWolfEnchantsCommandTest.ROWS) {
            for (var e : placed(r).entrySet()) {
                double[] p = e.getValue();
                assertTrue(p[0] > -2 && p[0] < 24 && p[1] > -12 && p[1] < 12, r + " " + e.getKey() + ": inside the preflight box");
            }
        }
    }

    /** G3's guard, WATCHED FAILING: the old RW4R count, Shift from the first click, crosses c4's kill and is refused. */
    @Test
    void g3_aCountAcrossAKillIsRefused() {
        List<String> st = steps("RW4R2");
        int first = st.indexOf("RELOAD ");
        int shift = st.indexOf("SNEAK on");
        assertThrows(AssertionError.class, () -> anchored(st, first, shift));
        assertEquals(1, BlazeLanternGateArithmeticTest.indexes(st, "CMD kill @e[tag=c4,distance=..48]").size());
    }

    // ---- RW1R2 ----

    /** RW1R2 (W1 and G4): ONE bite, hits=3, a1, t1, a2 by level distance; the window ends before the clock bites again. */
    @Test
    void rw1r2_oneBite_threeBodies_theWindowEndsBeforeTheClock() {
        double wx = w("RW1R2")[0];
        double[] a1 = at("RW1R2", "a1"), a2 = at("RW1R2", "a2"), w1 = at("RW1R2", "w1"), t1 = at("RW1R2", "t1");
        double yaw = SummonBite.yawToward(Vec3.ZERO, new Vec3(a1[0] - wx, 0, a1[1]));
        assertEquals("-90.00", String.format(Locale.ROOT, "%.2f", yaw), "SUMMON bite yaw=");
        for (double sight : SIGHT) {
            Combatant m1 = body(1, a1[0] - wx, a1[1], sight, false), m2 = body(2, a2[0] - wx, a2[1], sight, false);
            Combatant t = body(4, t1[0] - wx, t1[1], KNELL_EYE, false);
            Combatant cow = body(3, w1[0] - wx, w1[1], 1.3, true);
            assertEquals(List.of(m1.id(), t.id(), m2.id()), bitten(yaw, List.of(cow, m2, t, m1), m1.id()),
                    "hits=3, a1, t1, a2; no hit on w1; zombie sight " + sight);
        }
        List<String> st = steps("RW1R2");
        int order = st.indexOf("RELOAD ");
        int end = st.indexOf("CMD kill @e[tag=a1,distance=..48]");
        int window = anchored(st, order, end);
        assertEquals(30, window, "G4: the window, from the order to the first kill");
        assertTrue(window < wolf().attackCadenceTicks(), "G4: B >= the order, so the window ends before B + 40");
        assertEquals(30, anchored(st, order, st.lastIndexOf("PROBE_SUMMON 8")));
        double hp = MobScaling.maxHealth(200, false, true, SCORE);
        assertTrue(hp > 23, "each body outlives the one bite: " + hp);
    }

    // ---- RW2R2 ----

    @Test
    void rw2r2_theLeapAtExactly7_travel5Point5_14Ticks() {
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        double d = at("RW2R2", "b1")[0] - w("RW2R2")[0];
        assertEquals("7.000", f(d), "b1 exactly 7.000 from W");
        double travel = SummonLeap.autoTravel(leap, false, d, 0.0, () -> true).orElseThrow();
        assertEquals("5.500", f(travel), "SUMMON leap travel=");
        int ticks = SummonLeap.flightTicks(leap, 0.08);
        assertEquals(14, ticks, "SUMMON leap ticks=");
        double speed = SummonLeap.heldSpeed(travel, ticks);
        assertEquals("0.3929", String.format(Locale.ROOT, "%.4f", speed), "SUMMON leap speed=");
        assertEquals("5.107 5.893", f((ticks - 1) * speed) + " " + f((ticks + 1) * speed), "leap-end travelled= bounds");
        List<String> st = steps("RW2R2");
        assertEquals(60, anchored(st, st.indexOf("RELOAD "), st.indexOf("PROBE_SUMMON 16")));
    }

    // ---- RW4R2 ----

    /**
     * RW4R2 under G3. Before c4's kill, from the first click C: the sweeps at C+2 (38/38) and C+23 (17/17), the refusal at
     * C+21 (remaining=19). After it, from the jump's DRIVE line J: RIDEPROBE at J+32, the third click T3 = J+33; from T3:
     * its sweep and Shift at T3+3 (37/37), the probe at T3+7 (item=0 clock=33).
     */
    @Test
    void rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill() {
        double c4 = at("RW4R2", "c4")[0] - w("RW4R2")[0];
        assertEquals("2.500", f(c4));
        for (double sight : SIGHT) {
            Combatant m = body(1, c4, 0, sight, false);
            assertEquals(List.of(m.id()), bitten(-90, List.of(m), null), "hits=1 along his yaw, sight " + sight);
        }
        int cadence = wolf().attackCadenceTicks();
        List<String> st = steps("RW4R2");
        List<Integer> clicks = BlazeLanternGateArithmeticTest.indexes(st, "RELOAD ");
        List<Integer> sweeps = BlazeLanternGateArithmeticTest.indexes(st, "PROBE_BITE_SWEEP bone_whistle 40");
        assertEquals(3, clicks.size());
        assertEquals(4, sweeps.size());
        int c = clicks.get(0);
        assertEquals(21, anchored(st, c, clicks.get(1)));
        assertEquals(19, cadence - anchored(st, c, clicks.get(1)), "SUMMON bite-refused remaining=");
        assertEquals("2 23", anchored(st, c, sweeps.get(0)) + " " + anchored(st, c, sweeps.get(1)));
        assertEquals("38 17", (cadence - anchored(st, c, sweeps.get(0))) + " " + (cadence - anchored(st, c, sweeps.get(1))));
        int jump = st.indexOf("RIDE_INPUT 0 0 0 0 1");
        int t3 = clicks.get(2);
        int probe = st.subList(jump, t3).lastIndexOf("PROBE_RIDE bone_whistle") + jump;
        assertEquals(32, anchored(st, jump, probe), "RIDEPROBE at J+32");
        assertEquals(33, anchored(st, jump, t3), "the third click at J+33");
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        int ticks = SummonLeap.flightTicks(leap, 0.08);
        assertTrue(ticks + 2 < 32, "the leap has ended before RIDEPROBE");
        int shift = st.indexOf("SNEAK on");
        assertEquals("3 3 7", anchored(st, t3, sweeps.get(2)) + " " + anchored(st, t3, shift) + " "
                + anchored(st, t3, sweeps.get(3)));
        assertEquals("37 33", (cadence - anchored(st, t3, sweeps.get(2))) + " " + (cadence - anchored(st, t3, sweeps.get(3))),
                "after the third click item = clock = 37; after Shift clock 33 and item 0");
        double speed = SummonLeap.heldSpeed(leap.distance(), ticks);
        // 2026-12-17 (W2, the ridden jump's distance, RESTATED): leap.distance 7.0 became 10.0 (BEN, "10 blocks"); the
        // gate predicted "7.000 0.5000" and the band "6.500 7.500", and read travel=7.000 on its own head: preserved readings.
        assertEquals("10.000 0.7143", f(leap.distance()) + " " + String.format(Locale.ROOT, "%.4f", speed));
        assertEquals("9.286 10.714", f((ticks - 1) * speed) + " " + f((ticks + 1) * speed), "leap-end travelled= bounds");
        assertTrue(w("RW4R2")[0] + (ticks + 1) * speed + 0.48 < 24, "inside the preflighted box");
    }

    // ---- RW5R2 ----

    @Test
    void rw5r2_theRecastUnderASweep_400Apart_withinTheClock() {
        List<String> st = steps("RW5R2");
        List<Integer> uses = BlazeLanternGateArithmeticTest.indexes(st, "USE ");
        assertEquals(2, uses.size());
        assertEquals(400, anchored(st, uses.get(0), uses.get(1)));
        assertTrue(400 >= BlazeLanternGateArithmeticTest.cooldown("bone_whistle"));
        int bite = st.indexOf("RELOAD ");
        assertEquals(15, anchored(st, bite, uses.get(1)));
        List<Integer> k = new ArrayList<>();
        for (int i : BlazeLanternGateArithmeticTest.indexes(st, "PROBE_BITE_SWEEP bone_whistle 40")) k.add(anchored(st, bite, i));
        assertEquals(List.of(4, 14, 20), k);
        assertEquals("201.00", String.format(Locale.ROOT, "%.2f", SelfTestPadShape.FLOOR_Y + 1.0), "SUMMON spawn at= y");
    }

    // ---- RW7R2 ----

    @Test
    void rw7r2_theWindowIs1200_twoBodiesToBite_insideTheRim() {
        List<String> st = steps("RW7R2");
        int tell = -1;
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("TELL ")) tell = i;
        assertEquals(1200, anchored(st, tell, st.indexOf("SNEAK on")));
        assertEquals(List.of("WAIT 1200"), st.subList(tell + 1, st.indexOf("SNEAK on")), "nothing driven in his window");
        double step = wolf().ride().orElseThrow().stepHeight();
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        assertTrue(step + apex < SelfTestPadShape.RIM_HEIGHT, "his ride is bounded by the pad's rim");
    }

    // ---- SE1 TO SE5: GATE-summon-enchants's figures, on this file ----

    private record Shipped(EnchantRegistry enchants, SummonRegistry summons) {}

    private static Shipped shipped() {
        File dir = CONTENT.toFile();
        WeaponRegistry weapons = new WeaponLoader(quiet()).loadAll(new File(dir, "weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), ELEMENTS::contains, weapons::find, false)
                .loadAll(new File(dir, "enchants"));
        SummonRegistry summons = new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(new File(dir, "summons"));
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, summons.all().size(), "CONTROL: the six shipped summons loaded (RESTATED 2026-12-22, the Beehive: 4 -> 5, + beehive_hive, ls content/summons/*.yml | wc -l = 5; RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian)");
        return new Shipped(enchants, summons);
    }

    private static int score(String row) {
        List<String> set = steps(row).stream().filter(s -> s.startsWith("CMD rpg gearscore set ")).toList();
        assertEquals(1, set.size(), row);
        return Integer.parseInt(set.getFirst().substring("CMD rpg gearscore set ".length()));
    }

    private static EnchantState state(String row) {
        List<String> ids = new ArrayList<>();
        List<Integer> levels = new ArrayList<>();
        List<Boolean> active = new ArrayList<>();
        for (String s : steps(row)) {
            if (s.equals("CMD rpg enchant clear")) {
                ids.clear();
                levels.clear();
                active.clear();
            } else if (s.startsWith("CMD rpg enchant candidate ")) {
                String[] p = s.substring("CMD rpg enchant candidate ".length()).split(" ");
                assertEquals(ids.size(), Integer.parseInt(p[0]), row);
                ids.add(p[1]);
                levels.add(1);
                active.add(false);
            } else if (s.startsWith("CMD rpg enchant level ")) {
                String[] p = s.substring("CMD rpg enchant level ".length()).split(" ");
                assertEquals("0", p[1], row);
                levels.set(Integer.parseInt(p[0]), Integer.parseInt(p[2]));
            } else if (s.startsWith("CMD rpg enchant active ")) {
                String[] p = s.substring("CMD rpg enchant active ".length()).split(" ");
                assertEquals("0", p[1], row);
                active.set(Integer.parseInt(p[0]), true);
            }
        }
        List<EnchantSlot> slots = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            assertTrue(active.get(i), row + ": slot " + i + " is made active");
            slots.add(new EnchantSlot(List.of(new EnchantCandidate(ids.get(i), levels.get(i))), 0));
        }
        return new EnchantState(slots);
    }

    private static double attack(String row, String tag) {
        for (String s : steps(row)) {
            if (!s.startsWith("CMD summon zombie ") || !s.contains("\"" + tag + "\"")) continue;
            Matcher m = ATTACK.matcher(s);
            assertTrue(m.find(), row + ": " + tag + " names its attack");
            return Double.parseDouble(m.group(1));
        }
        throw new AssertionError(row + ": no zombie tagged " + tag);
    }

    private static List<String[]> hits(String row) {
        List<String[]> out = new ArrayList<>();
        for (String s : steps(row)) {
            if (!s.startsWith("CMD damage ")) continue;
            Matcher m = BY.matcher(s.substring(4));
            assertTrue(m.matches(), row + ": " + s);
            out.add(new String[] {m.group(1), m.group(2)});
        }
        return out;
    }

    private static double priced(double attack, int score) {
        return MobScaling.attackDamage(attack, false, true, score);
    }

    private static SummonStore.Summon cast(Shipped s, String row, String weapon, String summon, String element) {
        SummonDefinition def = s.summons().find(summon).orElseThrow();
        SummonEnchants.AtCast at = SummonEnchantItems.atCast(state(row), s.enchants());
        return SummonStore.Summon.cast(HIM, weapon, BODY, def, score(row), element, at);
    }

    @Test
    void se1_se2_theSpawnLines() {
        Shipped s = shipped();
        SummonStore.Summon wolf = cast(s, "SE1", "bone_whistle", "bone_whistle_wolf", "kinetic");
        assertEquals("health=256.000 damage=26.450", "health=" + f(wolf.health()) + " damage=" + f(wolf.damage()));
        SummonStore.Summon b = cast(s, "SE2", "blaze_lantern", "blaze_lantern_blaze", "fire");
        assertEquals("health=160.000 damage=34.500", "health=" + f(b.health()) + " damage=" + f(b.damage()));
        SummonStore.Summon bare = SummonStore.Summon.cast(HIM, "bone_whistle", BODY,
                s.summons().find("bone_whistle_wolf").orElseThrow(), SCORE, "kinetic", SummonEnchants.AtCast.NONE);
        assertEquals("160.000 23.000", f(bare.health()) + " " + f(bare.damage()), "control: with neither");
        double d = at("SE1", "s1a")[0] - w("SE1")[0];
        Combatant m = body(1, d, 0, 1.74, false);
        assertEquals(List.of(m.id()), bitten(-90, List.of(m), m.id()), "s1a bitten: 1.500 from W");
    }

    @Test
    void se3_se4_se5_theBond() {
        Shipped s = shipped();
        SummonStore.Summon w3 = cast(s, "SE3", "bone_whistle", "bone_whistle_wolf", "kinetic");
        double in3 = priced(attack("SE3", "p3"), SCORE);
        CombatantStats st3 = new CombatantStats();
        st3.bootstrapIfAbsent(BODY, w3.health(), 0.0, false);
        DamageOutcome o3 = st3.damage(BODY, SoulBond.reduced(in3, w3.enchants().bond()), MOB, false);
        assertEquals("in=10.000 out=7.000 left=153.000", "in=" + f(in3) + " out=" + f(o3.dealt()) + " left=" + f(o3.newCurrent()));
        double his3 = priced(attack("SE3", "q3"), SCORE);
        assertEquals("0.010", f(his3), "HURT before=");
        assertFalse(SoulBond.takenBySummon(false, w3.enchants().bond(), SoulBond.Source.MOB, his3));

        SummonStore.Summon w4 = cast(s, "SE4", "bone_whistle", "bone_whistle_wolf", "kinetic");
        double in4 = priced(attack("SE4", "q4"), SCORE);
        assertTrue(SoulBond.takenBySummon(true, w4.enchants().bond(), SoulBond.Source.MOB, in4));
        CombatantStats st4 = new CombatantStats();
        st4.bootstrapIfAbsent(BODY, w4.health(), 0.0, false);
        DamageOutcome o4 = st4.damage(BODY, SoulBond.reduced(in4, w4.enchants().bond()), MOB, false);
        assertEquals("in=0.500 took=0.350 left=159.650", "in=" + f(in4) + " took=" + f(o4.dealt()) + " left=" + f(o4.newCurrent()));

        SummonStore.Summon w5 = cast(s, "SE5", "bone_whistle", "bone_whistle_wolf", "kinetic");
        assertEquals("10", String.format(Locale.ROOT, "%.0f", w5.enchants().bond()));
        CombatantStats st5 = new CombatantStats();
        st5.bootstrapIfAbsent(BODY, w5.health(), 0.0, false);
        double pre = priced(attack("SE5", "p5"), SCORE);
        DamageOutcome first = st5.damage(BODY, SoulBond.reduced(pre, 10), MOB, false);
        assertEquals("in=177.000 out=159.300 left=0.700", "in=" + f(pre) + " out=" + f(first.dealt()) + " left=" + f(first.newCurrent()));
        double in5 = priced(attack("SE5", "q5"), SCORE);
        assertTrue(SoulBond.takenBySummon(true, 10, SoulBond.Source.MOB, in5));
        DamageOutcome last = st5.damage(BODY, SoulBond.reduced(in5, 10), MOB, false);
        assertEquals("in=1.000 took=0.900 left=0.000", "in=" + f(in5) + " took=" + f(last.dealt()) + " left=" + f(last.newCurrent()));
    }

    // ---- SAFETY ----

    /**
     * Every hit aimed at him, priced at the worst score (S-3: {@code MobGearScore.CAP}) with the bond FAILING and his
     * defence 0, executed; the wolf rows' falls, executed. The sum is at most 20.
     */
    @Test
    void safety_theWorstSumIs7Point550_everyFallIs0() {
        List<String> terms = new ArrayList<>();
        double sum = 0;
        for (String row : GateWolfEnchantsCommandTest.ROWS) {
            for (String[] h : hits(row)) {
                if (!h[0].equals("@s")) {
                    assertEquals("@e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest]", h[0], row);
                    continue;
                }
                double worst = Defense.applyDefense(priced(attack(row, h[1]), MobGearScore.CAP), 0);
                terms.add(row + " " + h[1] + " " + f(worst));
                sum += worst;
            }
        }
        assertEquals(List.of("SE3 q3 0.050", "SE4 q4 2.500", "SE5 q5 5.000"), terms);
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        double seat = 0.81875 * 1.6;
        int falls = SummonLeap.fallDamage(apex) + SummonLeap.fallDamage(seat) + SummonLeap.fallDamage(apex + seat);
        assertEquals(0, falls, "RW4R2's ridden leap, off a wolf on the floor, off at the apex");
        assertEquals(1, SummonLeap.fallDamage(4.0), "control: a four-block fall deals 1");
        assertFalse(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER, false, false, false, null));
        assertEquals("7.550", f(sum + falls));
        assertTrue(sum + falls <= 20.0);
    }
}
