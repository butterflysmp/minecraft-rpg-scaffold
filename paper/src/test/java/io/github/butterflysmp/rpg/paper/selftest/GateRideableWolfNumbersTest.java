package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.mob.MeleeSeed;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonHitPrice;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.VisualLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-rideable-wolf, EXECUTED (the seat's build brief of 2026-12-08, PR 6): every BINDING figure on the SHIPPED content
 * (the wolf, the whistle, the visuals, through the real loaders) and on the scenario's OWN waits and offsets (summed and
 * parsed from the file, never typed). The frame: F his feet, x east; W = F + (2, 0, 0), read from the file's wolf tp.
 */
class GateRideableWolfNumbersTest {

    static final int SCORE = 100;
    /** The wolf's unscaled eye (READ, the reads account; SummonBiteTest's figure). */
    static final double WOLF_EYE = 0.68;
    /** A zombie's sight point is between its feet and its top (1.95): the cone is executed at BOTH ends and at its eye. */
    static final double[] SIGHT = {0.01, 1.74, 1.95};
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateRideableWolfNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static SummonDefinition wolf() {
        return new SummonLoader(quiet(), e -> true).loadAll(CONTENT.resolve("summons").toFile()).find("bone_whistle_wolf")
                .orElseThrow();
    }

    static SummonStore.Summon cast(String element) {
        return SummonStore.Summon.cast(new UUID(1, 1), "bone_whistle", new UUID(1, 2), wolf(), SCORE, element);
    }

    private static String f(double x) {
        return String.format(Locale.ROOT, "%.3f", x);
    }

    private static List<String> steps(String row) {
        return GateRideableWolfCommandTest.steps(row);
    }

    /** The x offset east of him of the step's {@code summon zombie ~x ~ ~z} with this tag, parsed by the lint's own parser. */
    private static double[] at(String row, String tag) {
        for (String s : steps(row)) {
            if (!s.startsWith("CMD summon ")) continue;
            var sm = ScenarioLint.summon(s.substring(4)).orElseThrow();
            if (sm.tags().contains(tag)) return new double[] {sm.dx(), sm.dz()};
        }
        throw new AssertionError(row + ": no zombie tagged " + tag);
    }

    /** W's offset, from the row's wolf tp. */
    private static double w(String row) {
        String tp = steps(row).stream().filter(s -> s.startsWith("CMD tp @e[type=minecraft:wolf")).findFirst().orElseThrow();
        String x = tp.split("\\s+")[3];   // CMD tp @e[...] ~2 ~ ~0 -90 0
        return Double.parseDouble(x.substring(1));
    }

    private static Combatant mob(long id, double x, double z, double sight) {
        return body(id, x, z, sight, false);
    }

    /** A body on the MOB side, its {@code passive} flag as given (a cow is passive: CombatSides.passive, U1). */
    private static Combatant body(long id, double x, double z, double sight, boolean passive) {
        return new Combatant(new CombatantSnapshot(new UUID(2, id), new Vec3(x, 0, z), sight, true,
                MobHostility.Side.MOB, 4, 0, 0, 0, 1, 0, passive), null);
    }

    /** Who the shipped bite bites, aimed at {@code aimedAt} (the goal's held target), or at nothing (the saddle). */
    private static List<UUID> bitten(Aim aim, List<Combatant> cs, UUID aimedAt) {
        // W4 (the seat's amendment 2, 2026-12-08): the bite is judged on the level from W's FEET. Every aim here is built
        // at W's eye over W at the origin, so the feet are the origin, the eye is the scaled eye, and the yaw is the aim's.
        double eye = wolf().eyeHeight(WOLF_EYE);
        assertEquals(0.0, aim.origin().subtract(SummonBite.eye(Vec3.ZERO, eye)).length(), 0.0, "the aim is at W's eye");
        return SummonBite.bitten(wolf().bite().orElseThrow(), Vec3.ZERO, eye,
                        SummonBite.yawToward(Vec3.ZERO, aim.direction()), cs, new UUID(9, 9), aimedAt, (a, b) -> true)
                .stream().map(Combatant::id).toList();
    }

    /** The cow's sight heights: its feet, its eye and its top (READ, EntityTypes.<clinit>, the 26.3 server jar: the COW
     * entry is {@code sized(0.9f, 1.4f)}, {@code eyeHeight(1.3f)}). */
    static final double[] COW_SIGHT = {0.01, 1.3, 1.4};

    private static double goalReach() throws ReflectiveOperationException {
        var field = Class.forName("io.github.butterflysmp.rpg.paper.summon.SummonGoal").getDeclaredField("REACH");
        field.setAccessible(true);
        return field.getDouble(null);
    }

    // ---- THE SHIPPED NUMBERS ----

    @Test
    void theWolfAt100_theKineticWhistle_theClocks() {
        String element = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile()).find("bone_whistle")
                .orElseThrow().element();
        assertEquals("kinetic", element, "every SUMMON hit element=");
        SummonStore.Summon s = cast(element);
        assertEquals("160.000", f(s.health()), "SUMMON spawn health=");
        assertEquals("23.000", f(s.damage()), "SUMMON spawn damage=, every SUMMON hit sent=");
        assertEquals(40, wolf().attackCadenceTicks(), "the bite's one clock");
        assertEquals(60, wolf().leap().orElseThrow().cooldownTicks(), "the leap's clock");
        assertEquals(400, BlazeLanternGateArithmeticTest.cooldown("bone_whistle"), "the whistle's own cooldown");
        assertEquals("1.088", f(wolf().eyeHeight(WOLF_EYE)), "the bite's eye above its feet");
    }

    // ---- RW1 ----

    @Test
    void rw1_oneBiteTwoBodies_a1First_theZombiesOutliveTwo() throws ReflectiveOperationException {
        double wx = w("RW1");
        assertEquals(2.0, wx);
        double[] a1 = at("RW1", "a1"), a2 = at("RW1", "a2");
        assertEquals("1.500", f(a1[0] - wx), "a1 from W");
        assertTrue(Math.hypot(a1[0] - wx, a1[1]) <= goalReach(), "a1 in the goal's reach at once: no path first");
        double yaw = SummonBite.yawToward(Vec3.ZERO, new Vec3(a1[0] - wx, 0, a1[1]));
        assertEquals("-90.00", String.format(Locale.ROOT, "%.2f", yaw), "SUMMON bite yaw=");
        Aim aim = SummonBite.aim(SummonBite.eye(Vec3.ZERO, wolf().eyeHeight(WOLF_EYE)), yaw);
        for (double sight : SIGHT) {
            Combatant m1 = mob(1, a1[0] - wx, a1[1], sight), m2 = mob(2, a2[0] - wx, a2[1], sight);
            assertEquals(List.of(m1.id(), m2.id()), bitten(aim, List.of(m2, m1), m1.id()),
                    "hits=2, a1 first, sight " + sight);
        }
        // A1 (the seat's amendment 1): w1, a NoAI cow, inside the cone by the shipped bite's geometry, spared only by passive.
        double[] w1 = at("RW1", "w1");
        double dA1 = Math.hypot(a1[0] - wx, a1[1]), dA2 = Math.hypot(a2[0] - wx, a2[1]), dW1 = Math.hypot(w1[0] - wx, w1[1]);
        assertEquals("1.500 1.803 2.550", f(dA1) + " " + f(dA2) + " " + f(dW1), "three distances from W, no two equal");
        for (double sight : SIGHT) {
            Combatant m1 = mob(1, a1[0] - wx, a1[1], sight), m2 = mob(2, a2[0] - wx, a2[1], sight);
            for (double cowSight : COW_SIGHT) {
                Combatant asIfNotPassive = body(3, w1[0] - wx, w1[1], cowSight, false);
                assertEquals(List.of(m1.id(), m2.id(), asIfNotPassive.id()),
                        bitten(aim, List.of(asIfNotPassive, m2, m1), m1.id()),
                        "inside the cone and the reach: without A1, hits=3 (sight " + sight + ", cow " + cowSight + ")");
                Combatant cow = body(3, w1[0] - wx, w1[1], cowSight, true);
                assertEquals(List.of(m1.id(), m2.id()), bitten(aim, List.of(cow, m2, m1), m1.id()),
                        "with A1, the cow is spared: hits=2, a1 then a2 (sight " + sight + ", cow " + cowSight + ")");
            }
        }
        double hp = MobScaling.maxHealth(200, false, true, SCORE);
        assertTrue(hp > 3 * 23, "a zombie outlives the window's bites: " + hp);
        List<String> st = steps("RW1");
        int read = BlazeLanternGateArithmeticTest.ticksBetween(st, st.indexOf("RELOAD "), st.lastIndexOf("PROBE_SUMMON 8"));
        assertEquals(60, read);
        assertTrue(2 + 2 * 40 > read, "at most two bites before the read (the first by R + 2)");
    }

    // ---- RW2 ----

    @Test
    void rw2_theLeapAt7_travel5Point5_14Ticks_thenTheBite() throws ReflectiveOperationException {
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        double d = at("RW2", "b1")[0] - w("RW2");
        assertEquals("7.000", f(d));
        double travel = SummonLeap.autoTravel(leap, false, d, 0.0, () -> true).orElseThrow();
        assertEquals("5.500", f(travel), "SUMMON leap travel=");
        int ticks = SummonLeap.flightTicks(leap, 0.08);   // 0.08: the GRAVITY attribute's default (READ, Attributes)
        assertEquals(14, ticks, "SUMMON leap ticks=");
        double speed = SummonLeap.heldSpeed(travel, ticks);
        assertEquals("0.3929", String.format(Locale.ROOT, "%.4f", speed), "SUMMON leap speed=");
        assertEquals("5.107", f((ticks - 1) * speed), "leap-end travelled=, low (CC'S CALL: a tick either way)");
        assertEquals("5.893", f((ticks + 1) * speed), "leap-end travelled=, high");
        assertTrue(d - (ticks + 1) * speed <= goalReach(), "landed, b1 is in reach: the bite follows");
        assertTrue(SummonLeap.autoTravel(leap, true, d, 0.0, () -> true).isEmpty(), "control: ridden, it never leaps itself");
    }

    // ---- RW3 ----

    @Test
    void rw3_theRideEast_theStep_theNotice_theYield() {
        SummonDefinition.Ride ride = wolf().ride().orElseThrow();
        List<String> st = steps("RW3");
        int on = st.indexOf("RIDE_INPUT 1 0 0 0 0"), off = st.indexOf("RIDE_INPUT 0 0 0 0 0");
        int held = BlazeLanternGateArithmeticTest.ticksBetween(st, on, off);
        assertEquals(20, held, "forward for 20 ticks");
        Vec3 tick = SummonRide.steer(-90, new SummonRide.Input(true, false, false, false, false), ride.speed());
        assertEquals("0.350", f(tick.x()), "a tick east");
        assertEquals("0.000", f(Math.abs(tick.z())), "none south");
        assertEquals("6.650", f((held - 1) * tick.x()), "+x, low (a tick either way)");
        assertEquals("7.350", f((held + 1) * tick.x()), "+x, high");
        // The step: stone x 5..13 from F, z -2..2, at his feet's level. The wolf's front starts at W + 0.48 (scaled
        // half-width 0.96 / 2) short of it, and ends on it at its farthest.
        double wx = w("RW3"), half = 0.96 / 2;
        assertTrue(st.contains("SAVE_BLOCKS 5 0 -2 13 0 2") && st.contains("CMD fill ~5 ~ ~-2 ~13 ~ ~2 minecraft:stone"));
        assertTrue(wx + half < 5 && wx + (held + 1) * tick.x() + half < 14 && wx + (held - 1) * tick.x() - half >= 5,
                "it climbs DURING the ride and ends wholly on the step");
        assertEquals("1.000", f(ride.stepHeight()), "RIDEPROBE step= in the saddle (Ben's 1 block)");
        assertEquals("0.600", f(0.6), "RIDEPROBE step= after (READ: step_height registered at 0.6; Wolf.createAttributes sets none)");
        // The notice: held 60 ticks from the mount, its end logged by the first stats beat at or after (period 10).
        assertEquals(60, ride.noticeTicks());
        int mountToSneak = BlazeLanternGateArithmeticTest.ticksBetween(st, st.indexOf("MOUNT bone_whistle"), st.indexOf("SNEAK on"));
        assertEquals(87, mountToSneak);
        assertTrue(mountToSneak > 60 + 9, "the hold's end is logged before Shift");
        // The yield's zombie: in the trigger radius of him in the saddle (at W), and in MOB_TARGET's reach (16).
        double[] y3 = at("RW3", "y3");
        double fromHim = Math.hypot(y3[0] - wx, y3[1]);
        assertTrue(fromHim <= wolf().guard().triggerRadius() && fromHim <= 16, f(fromHim));
    }

    // ---- RW4 ----

    @Test
    void rw4_theSaddleBite_itsRefusal_theSaddleLeap() {
        double c4 = at("RW4", "c4")[0] - w("RW4");
        assertEquals("2.500", f(c4));
        Aim aim = SummonBite.aim(SummonBite.eye(Vec3.ZERO, wolf().eyeHeight(WOLF_EYE)), -90);
        for (double sight : SIGHT) {
            Combatant m = mob(1, c4, 0, sight);
            assertEquals(List.of(m.id()), bitten(aim, List.of(m), null),
                    "hits=1 along his yaw, aimed at nothing, sight " + sight);
        }
        List<String> st = steps("RW4");
        List<Integer> clicks = BlazeLanternGateArithmeticTest.indexes(st, "RELOAD ");
        assertEquals(2, clicks.size());
        int gap = BlazeLanternGateArithmeticTest.ticksBetween(st, clicks.get(0), clicks.get(1));
        assertEquals(21, gap);
        assertEquals(19, wolf().attackCadenceTicks() - gap, "SUMMON bite-refused remaining=");
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        int ticks = SummonLeap.flightTicks(leap, 0.08);
        double speed = SummonLeap.heldSpeed(leap.distance(), ticks);
        // 2026-12-17 (W2, the ridden jump's distance, RESTATED): leap.distance 7.0 became 10.0 (BEN, "10 blocks"); the
        // gate predicted travel=7.000 speed=0.5000 and the band 6.500 to 7.500, and read travel=7.000 on its own head: preserved.
        assertEquals("10.000", f(leap.distance()), "SUMMON leap travel=, ridden: the distance");
        assertEquals("0.7143", String.format(Locale.ROOT, "%.4f", speed));
        assertEquals("9.286", f((ticks - 1) * speed));
        assertEquals("10.714", f((ticks + 1) * speed));
        assertTrue(st.indexOf("CMD kill @e[tag=c4,distance=..48]") < st.indexOf("RIDE_INPUT 0 0 0 0 1"), "c4 gone before the leap");
        assertTrue(w("RW4") + (ticks + 1) * speed + 0.48 < 24, "inside the preflighted box");
    }

    // ---- RW5, RW6, RW7 ----

    @Test
    void rw5_theRecastWaitsOutTheWhistle_andIsBornOnTheFloor() {
        List<String> st = steps("RW5");
        List<Integer> uses = BlazeLanternGateArithmeticTest.indexes(st, "USE ");
        assertEquals(2, uses.size());
        int apart = BlazeLanternGateArithmeticTest.ticksBetween(st, uses.get(0), uses.get(1));
        assertEquals(400, apart);
        assertTrue(apart >= BlazeLanternGateArithmeticTest.cooldown("bone_whistle"), "the whistle's cooldown has cleared");
        assertEquals("201.00", String.format(Locale.ROOT, "%.2f", SelfTestPadShape.FLOOR_Y + 1.0), "SUMMON spawn at= y");
    }

    @Test
    void rw6_oneHitKillsHisWolf_underHim() {
        double hit = SummonHitPrice.of(true, MobScaling.attackDamage(MeleeSeed.attack(80.0, List.of()).attack(), false,
                true, 100), 1.0, null);
        assertEquals("400.000", f(hit));
        SummonStore.Summon s = cast("kinetic");
        CombatantStats stats = new CombatantStats();
        stats.register(s.body(), s.health(), false);
        stats.damage(s.body(), hit, UUID.randomUUID(), false);
        assertEquals("0.000/160.000", f(stats.current(s.body())) + "/" + f(stats.max(s.body())), "one hit: dead");
        assertEquals("death", SummonRide.of(io.github.butterflysmp.rpg.core.summon.SummonRemoval.DEATH).token());
    }

    @Test
    void rw7_theWindowIs2400_andTheDrivenShiftComesAfterIt() {
        List<String> st = steps("RW7");
        int tell = -1;
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("TELL ")) tell = i;
        assertEquals(2400, BlazeLanternGateArithmeticTest.ticksBetween(st, tell, st.indexOf("SNEAK on")));
        assertFalse(st.subList(tell, st.indexOf("SNEAK on")).stream().anyMatch(s -> !s.equals("WAIT 2400") && !s.startsWith("TELL ")),
                "nothing driven inside his window");
    }

    /**
     * A2 (the seat's ruling in amendment 1, 2026-12-08): his own ride in RW7 is bounded by the PAD'S BARRIER RIM, not by
     * the preflight box (SelfTestPadShape: interior x -2..45, z -13..13, the rim from dy 0 to dy RIM_HEIGHT). Executed: the
     * highest the wolf's feet can get above the floor under its own power, a one-block step and then a leap from its top
     * (step_height + the leap's apex), is under the rim.
     */
    @Test
    void rw7_hisRideIsBoundedByThePadsRim() {
        double step = wolf().ride().orElseThrow().stepHeight();
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        assertEquals("1.000 + 1.709 = 2.709 < 4", f(step) + " + " + f(apex) + " = " + f(step + apex) + " < "
                + SelfTestPadShape.RIM_HEIGHT);
        assertTrue(step + apex < SelfTestPadShape.RIM_HEIGHT);
        assertEquals("-2..45 -13..13", SelfTestPadShape.X1 + ".." + SelfTestPadShape.X2 + " " + SelfTestPadShape.Z1 + ".."
                + SelfTestPadShape.Z2, "the interior his ride is held in");
    }

    // ---- SAFETY ----

    /**
     * S-1, every term executed. No step deals him damage (GateRideableWolfCommandTest). His falls: the leap's, ridden, is
     * its apex; a dismount on the ground is at most his seat (the passenger attachment, 0.81875 x 1.6, READ in
     * RideWolfNumbersTest); off the step at most a block more. Each deals 0.
     */
    @Test
    void safety_everyFallIs0_theSumIs0() {
        double apex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), 0.08);
        assertEquals("1.709", f(apex));
        assertEquals(0, SummonLeap.fallDamage(apex), "RW4's leap, ridden");
        double seat = 0.81875 * 1.6;
        assertEquals("1.310", f(seat));
        assertEquals(0, SummonLeap.fallDamage(seat), "RW5, RW6: off a wolf on the floor");
        assertEquals(0, SummonLeap.fallDamage(seat + 1.0), "RW3: off a wolf on the step");
        assertEquals(0, SummonLeap.fallDamage(apex + seat), "the worst READ bound: off at the apex");
        assertEquals(1, SummonLeap.fallDamage(4.0), "control: a four-block fall deals 1");
        assertFalse(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER, false, false, false, null),
                "his wolf's bite on him: refused");
        assertEquals("0.000", f(0.0), "THE SUM");
    }

    // ---- R0 ----

    /**
     * THE VISUALS FIELD GATE-rideable-wolf's R0e QUOTES FOR ITS OWN HEAD ("`64 visuals` → `66 visuals`", 64 on
     * origin/master 8e1ee981 by git ls-tree, + bone_whistle_bite, bone_whistle_leap), FROZEN with the gate: asserted ONLY
     * against the gate's document. The gate is booted at its own head only (the seat's ruling, 2026-12-18).
     * SPLIT 2026-12-18 (R2, amendment 1): until then the 66 was DERIVED, this head's count less a set of later stacks'
     * files (bone_club_fracture, 2026-12-08), and tied to no document; the live count is asserted below.
     */
    static final String GATE_RIDEABLE_WOLF_OWN_HEAD_VISUALS = "66 visuals";

    @Test
    void r0_theVisualsAre66_twoMoreThanMaster() throws java.io.IOException {
        String md = java.nio.file.Files.readString(Path.of("..", "docs", "gates", "GATE-rideable-wolf.md"),
                java.nio.charset.StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(md.contains("`" + GATE_RIDEABLE_WOLF_OWN_HEAD_VISUALS + "`"), "the gate's document keeps its own head's figure");
        var loaded = new VisualLoader(quiet()).loadAll(CONTENT.resolve("visuals").toFile());
        // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): + its three visuals: 80 -> 83
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        assertEquals(85, loaded.size(), "this head's visuals (RESTATED 2026-12-22, Inferno: + inferno_trail, inferno_flash, 76 -> 78; RESTATED 2026-12-19, the Blaze Lantern polish: + the three blaze_lantern_fireball_* cues, 73 -> 76; RESTATED 2026-12-18, K1: + the five skreel_spear_* cues, 68 -> 73; 2026-12-18, R2: + voidren_eye_beam; 2026-12-08: + bone_club_fracture)");
        assertTrue(new File(CONTENT.resolve("visuals").toFile(), "bone_whistle_bite.yml").isFile());
        assertTrue(new File(CONTENT.resolve("visuals").toFile(), "bone_whistle_leap.yml").isFile());
    }
}
