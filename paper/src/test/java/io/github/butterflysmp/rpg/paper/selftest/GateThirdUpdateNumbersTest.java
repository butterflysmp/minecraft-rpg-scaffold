package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.DamageReduction;
import io.github.butterflysmp.rpg.core.combat.Defense;
import io.github.butterflysmp.rpg.core.combat.HitOrigin;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants;
import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.core.summon.RideHeadroom;
import io.github.butterflysmp.rpg.core.summon.SoulBond;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.BootLines;
import io.github.butterflysmp.rpg.paper.content.RecipeLoader;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.SmithingLoader;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-third-update's numbers (the seat's brief "G3", G10, 2026-12-18), EXECUTED on the shipped content (the real summon,
 * gear, recipe and smithing loaders) and on the scenario file's own steps and waits, parsed from the file and never typed.
 * Every figure the gate document binds is asserted here and quoted from here. Where an earlier builder's report gave a figure,
 * it is executed again here, not carried.
 *
 * <p>WHAT IS INFERRED, NOT READ, AND SAID SO WHERE IT IS USED: the rider's seat on the blaze ({@link #SEAT_ABOVE_BODY}),
 * the blaze's sink of 0.114 a tick ({@link #SINK_SLOWEST}, the builder of #579's READ of {@code Blaze.aiStep}, not
 * re-read here), and the block overlap the guard asks (HR1 is the row that settles it).
 */
class GateThirdUpdateNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    /** The pad's floor top (SelfTestPadShape.FLOOR_Y + 1). */
    static final double FLOOR = SelfTestPadShape.FLOOR_Y + 1;

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateThirdUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static SummonDefinition summon(String id) {
        return new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile()).find(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    static SummonDefinition blaze() { return summon("blaze_lantern_blaze"); }
    static SummonDefinition wolf() { return summon("bone_whistle_wolf"); }
    static SummonDefinition.Fly fly() { return blaze().ride().orElseThrow().fly().orElseThrow(); }
    static SummonDefinition.Sentry sentry() { return (SummonDefinition.Sentry) blaze().kind(); }

    /** FROZEN 2026-12-20: GearScore.scaledDefense as GATE-third-update ran it, before the Defense rework. Not the live rule. */
    private static double frozenScaledDefense(double authored, int score) {
        return authored * score / 100.0;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    static List<String> steps(String row) {
        return GateThirdUpdateCommandTest.steps(row);
    }

    static long[] clock(List<String> st) {
        return GateSolarDivergenceNumbersTest.clock(st);
    }

    /** The indexes of every step equal to {@code step}. */
    static List<Integer> at(List<String> st, String step) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).equals(step)) out.add(i);
        return out;
    }

    /** The n-th (0-based) step equal to {@code step}. */
    static int nth(List<String> st, String step, int n) {
        return at(st, step).get(n);
    }

    // ------------------------------------------------------------------------------------------------ the seat (INFERRED)

    /**
     * INFERRED, NOT READ ON A BOOT: his feet above the blaze's feet while he rides it. READ by javap on the 26.3 server jar
     * (the brief's instrument): {@code EntityTypes} registers the BLAZE {@code sized(0.6, 1.8)} with no passenger
     * attachment, so its passenger point falls back to {@code AT_HEIGHT}, the box's height; the PLAYER's vehicle attachment
     * is {@code Avatar.DEFAULT_VEHICLE_ATTACHMENT}, {@code (0, 0.6, 0)}, and his eye 1.62. At the shipped scale 0.5 the box is
     * 0.9 tall. The composition (feet = body + 0.9 - 0.6) is inferred from those reads, not executed in the game.
     */
    static final double BLAZE_HEIGHT = 1.8;
    static final double PLAYER_VEHICLE_ATTACHMENT = 0.6;
    static final double PLAYER_EYE = 1.62;
    /**
     * A11: read from the shipped {@code blaze_lantern_blaze.yml}, as the wolf's is, never a literal. FROZEN 2026-12-19 (the
     * seat's brief for the Blaze Lantern's polish, B1; Ben: "Increase the blaze Lanterns blaze size to normal"): the file
     * now authors 1.0, and this gate's rows were written and read at 0.5, so 0.5 is kept here as the literal the frozen
     * gate stands on. The scale 1.0's seat is {@code BlazeLanternGateArithmeticTest}'s.
     */
    static final double BLAZE_SCALE = 0.5;
    static final double BLAZE_BOX = BLAZE_HEIGHT * BLAZE_SCALE;
    static final double SEAT_ABOVE_BODY = BLAZE_BOX - PLAYER_VEHICLE_ATTACHMENT;
    /** INFERRED (the builder of #579's READ, not re-read): a falling blaze's vertical x 0.6 in {@code Blaze.aiStep}. */
    static final double SINK_SLOWEST = 0.6 * 0.19;

    @Test
    void theShippedBlaze_rise0_11_sink0_19_scale_theSeat() {
        assertEquals(0.11, fly().rise(), 0.0);
        assertEquals(0.19, fly().sink(), 0.0);
        assertEquals(0.5, BLAZE_SCALE, 0.0);
        assertEquals("0.900", f(BLAZE_BOX));
        assertEquals("0.300", f(SEAT_ABOVE_BODY));
        assertEquals("0.114", f(SINK_SLOWEST));
        assertEquals(3, sentry().shots());
        assertEquals(50, sentry().burstEveryTicks());
        assertEquals(1.5, sentry().hoverHeight(), 0.0);
    }

    // ------------------------------------------------------------------------------------------------ BZ1 (b): the rise

    /** The written vertical while jump is held, through the ride kernel itself. */
    /** Read once per JVM: the sweeps call it in their inner loops. */
    private static Double rise;

    static double risePerTick() {
        if (rise != null) return rise;
        SummonDefinition.Ride ride = blaze().ride().orElseThrow();
        return rise = SummonRide.rideVelocity(false, -90.0, new SummonRide.Input(false, false, false, false, true), ride, 0.0)
                .orElseThrow().y();
    }

    /** BZ1 (b)'s two reads: the first and second probe_ride after the jump's press, and their clock gap. */
    static long riseGap() {
        List<String> st = steps("BZ1");
        long[] c = clock(st);
        int press = nth(st, "RIDE_INPUT 0 0 0 0 1", 0);
        int a = indexAfter(st, press, "PROBE_RIDE blaze_lantern");
        int b = indexAfter(st, a + 1, "PROBE_RIDE blaze_lantern");
        assertTrue(b < nth(st, "RIDE_INPUT 0 0 0 0 0", 0), "both reads while jump is held");
        return c[b] - c[a];
    }

    static int indexAfter(List<String> st, int from, String step) {
        for (int i = from; i < st.size(); i++) if (st.get(i).equals(step)) return i;
        throw new AssertionError(step + " after " + from);
    }

    /** THE TOLERANCE, DERIVED: two reads, each printed to 3 decimals, so the difference carries at most 0.001 of rounding. */
    static final double RISE_TOLERANCE = 0.010;

    /**
     * BZ1 (b): the rise between the two reads is 10 x 0.11 = 1.100, inside +/- 0.010 (the basis: the two 3-decimal reads'
     * 0.001 of rounding, with margin). THE BAND IS A CONTROL, NOT A RANGE: it EXCLUDES no rise (0), the sink's rate
     * risen instead (10 x 0.19 = 1.900), the sink's slowed rate (10 x 0.114 = 1.140), the rise with vanilla's gravity left in
     * (10 x (0.11 - 0.08) = 0.300), and one tick more or fewer between the reads (0.990, 1.210). NOT EXCLUDED, UNREAD (A11):
     * vanilla's own blaze drift ({@code Blaze.aiStep}'s vertical terms while it is ridden) is not modelled here; a reading
     * off the band by such a term would be a finding, not a pass.
     */
    @Test
    void bz1_theRise_1_100_plusMinus0_010_andTheBandExcludesTheOtherRates() {
        assertEquals("0.110", f(risePerTick()));
        assertEquals(10, riseGap());
        double predicted = riseGap() * risePerTick();
        assertEquals("1.100", f(predicted));
        double lo = predicted - RISE_TOLERANCE, hi = predicted + RISE_TOLERANCE;
        assertEquals("1.090", f(lo));
        assertEquals("1.110", f(hi));
        for (double other : new double[] {0.0, 10 * fly().sink(), 10 * SINK_SLOWEST, 10 * (fly().rise() - SummonLeap.VANILLA_GRAVITY),
                9 * fly().rise(), 11 * fly().rise()}) {
            assertFalse(other >= lo && other <= hi, "the band admits " + f(other));
        }
    }

    // ------------------------------------------------------------------------------------------------ G4: heights

    /** BZ1: the most ticks jump can be held, from its press to its release, by the file's waits, plus one for the phase. */
    static long bzRiseTicksWorst() {
        List<String> st = steps("BZ1");
        long[] c = clock(st);
        return c[nth(st, "RIDE_INPUT 0 0 0 0 0", 0)] - c[nth(st, "RIDE_INPUT 0 0 0 0 1", 0)] + 1;
    }

    /** HR1: jump held from its press to its release. */
    /** Read once per JVM: the sweeps call it in their inner loops. */
    private static Long held;

    static long hrHeld() {
        if (held != null) return held;
        List<String> st = steps("HR1");
        long[] c = clock(st);
        return held = c[nth(st, "RIDE_INPUT 0 0 0 0 0", 0)] - c[nth(st, "RIDE_INPUT 0 0 0 0 1", 0)];
    }

    /** The price of a fall from {@code blocks}, through our own pricing (vanilla's rule, then the reroute at his max 350). */
    static double fallPrice(double blocks) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), true,
                GateSolarDivergenceNumbersTest.hisMax(), 20.0, true);
    }

    /** A suffocation hurt (vanilla's in-wall 1.0), through our own pricing at his max 350. */
    static double suffocationHurt() {
        return RerouteDamagePrice.of(1.0, Optional.empty(), true, GateSolarDivergenceNumbersTest.hisMax(), 20.0, true);
    }

    /**
     * G4: THE WORST DROP. READ by javap on the 26.3 jar: {@code LivingEntity.dismountVehicle} asks the vehicle's
     * {@code getDismountLocationForPassenger}; {@code Entity}'s is {@code (x, boundingBox.maxY, z)}, the top of the box, and
     * the blaze has no override; the wolf's ({@code Animal}'s) searches floor spots beside it and falls back to that top.
     * INFERRED: in the air no floor spot is found, so the top is the worst. At every height a row can hold him, the drop from
     * there costs 0: BZ1's rise at its worst (14 ticks), HR1's held body, HR1 with the guard FAILED (the body risen the whole
     * 13-tick hold, 1.430, under the ceiling's stop), the blaze unplaced at its hover point (1.5 above the floor), and the wolf at the apex of
     * its leap. FOUR of the five are at or under 3 blocks; THE WOLF'S IS 3.069, under 4 blocks, so it costs 0 (EXECUTED; accepted by the seat in amendment 1):
     * vanilla's {@code calculateFallDamage} FLOORS (READ, {@code Mth.floor}).
     * CONTROL: 4 blocks costs 17.5 (the builder of #579's figure, executed again here).
     */
    @Test
    void g4_everyDropAnAbortCanMakeCosts0_theWolfsIsOver3AndUnder4() {
        assertEquals(14, bzRiseTicksWorst());
        double bzBody = FLOOR + bzRiseTicksWorst() * risePerTick();
        double hrBody = hrHeldBody();
        double hrFailedBody = hrFailedBody();
        double unplaced = FLOOR + sentry().hoverHeight();
        double wolfApex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), SummonLeap.VANILLA_GRAVITY);
        double wolfBox = 0.85f * (float) wolf().scale().getAsDouble();   // RideWolfNumbersTest: WOLF sized(0.6, 0.85) x its scale 1.6
        double[] drops = {bzBody + BLAZE_BOX - FLOOR, hrBody + BLAZE_BOX - FLOOR, hrFailedBody + BLAZE_BOX - FLOOR,
                unplaced + BLAZE_BOX - FLOOR, wolfApex + wolfBox};
        assertEquals(List.of("2.440", "1.780", "2.330", "2.400", "3.069"),
                java.util.Arrays.stream(drops).mapToObj(GateThirdUpdateNumbersTest::f).toList());
        for (double d : drops) {
            assertEquals(0, SummonLeap.fallDamage(d), f(d));
            assertEquals(0.0, fallPrice(d), 0.0, f(d));
        }
        assertEquals(1, SummonLeap.fallDamage(4.0));
        assertEquals("17.500", f(fallPrice(4.0)), "CONTROL: 4 blocks");
    }

    /**
     * G4: THE HIGHEST HIS FEET EVER ARE IN THIS GATE, above the floor's top. Planned: the wolf's leap's apex plus his seat on
     * it (RideWolfNumbersTest: the wolf's passenger point 1.31; less his 0.6), 2.419; then BZ1's rise, 14 x 0.11 + 0.3 = 1.84;
     * then HR1's held body, 0.88 + 0.3 = 1.18. With HR1's guard FAILED: 13 x 0.11 + 0.3 = 1.73.
     */
    @Test
    void g4_theHighestHisFeetAre() {
        double wolfSeat = 0.81875 * (double) (float) wolf().scale().getAsDouble() - PLAYER_VEHICLE_ATTACHMENT;   // RideWolfNumbersTest
        double wolfApex = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), SummonLeap.VANILLA_GRAVITY);
        assertEquals("1.709", f(wolfApex));
        assertEquals("2.419", f(wolfApex + wolfSeat));
        assertEquals("1.840", f(bzRiseTicksWorst() * risePerTick() + SEAT_ABOVE_BODY));
        assertEquals("1.180", f(hrHeldBody() - FLOOR + SEAT_ABOVE_BODY));
        assertEquals("1.730", f(hrFailedBody() - FLOOR + SEAT_ABOVE_BODY));
    }

    // ------------------------------------------------------------------------------------------------ HR1

    /** His suffocation box (the guard's own {@link RideHeadroom#box}) against a full stone block's cell at y 204. */
    static boolean blockedByCeiling(Vec3 eye, Vec3 offset) {
        RideHeadroom.Box b = RideHeadroom.box(eye, 0.6, offset);
        return b.maxY() > 204.0 && b.minY() < 205.0;   // the block's own frame: the cell's 0..1, moved by -204
    }

    /**
     * HR1, the guard as shipped, tick by tick, at a given seat: [the tick it engaged (1 = the first tick of the hold; -1 if
     * it never did while held), the eye before that tick's move, the body at the release, the start lines].
     */
    static double[] hrGuard(double seat) {
        double body = FLOOR;
        Vec3 v = new Vec3(0, risePerTick(), 0);
        RideHeadroom.Pick before = RideHeadroom.Pick.GIVEN;
        double engagedAt = -1, eyeAt = -1;
        int starts = 0;
        for (int t = 1; t <= hrHeld(); t++) {
            Vec3 eye = new Vec3(2.5, body + seat + PLAYER_EYE, 0.5);
            RideHeadroom.Choice c = RideHeadroom.choose(v, off -> blockedByCeiling(eye, off));
            if (RideHeadroom.edge(before, c.pick()) == RideHeadroom.Edge.START) {
                starts++;
                assertEquals(RideHeadroom.Pick.NO_RISE, c.pick(), "took=no-rise");
                if (engagedAt < 0) { engagedAt = t; eyeAt = eye.y(); }
            }
            before = c.pick();
            body += c.velocity().y();
        }
        return new double[] {engagedAt, eyeAt, body, starts};
    }

    /** At the inferred seat: exactly one start line. */
    static double[] hrGuard() {
        double[] g = hrGuard(SEAT_ABOVE_BODY);
        assertEquals(1.0, g[3], "one start line");
        return g;
    }

    static double hrHeldBody() {
        return hrGuard()[2];
    }

    /**
     * HR1: the guard engages on the 9th tick of the hold with his eye before the move inside (203.790, 203.900]: free at
     * 203.79 + 0.11 + 0.1 = 204.0, blocked one tick later (that window does not depend on the inferred seat: it is
     * C - rise - margin to C - margin, C the ceiling's underside); the body is then held at 201.880. Jump is held 13 ticks
     * (A1: the longest hold whose failure price is 2 hurts; see the sweep). The start line's text, by its writer, up to the
     * uuids and the tick.
     */
    @Test
    void hr1_theGuardEngagesOnThe9thTick_eyeInsideTheWindow_bodyHeld201_880_held13() {
        double[] g = hrGuard();
        assertEquals(9.0, g[0]);
        assertEquals("203.800", f(g[1]));
        assertTrue(g[1] > 204.0 - risePerTick() - RideHeadroom.MARGIN && g[1] <= 204.0 - RideHeadroom.MARGIN, f(g[1]));
        assertEquals("203.790", f(204.0 - risePerTick() - RideHeadroom.MARGIN));
        assertEquals("203.900", f(204.0 - RideHeadroom.MARGIN));
        assertEquals("201.880", f(g[2]));
        assertEquals(13, hrHeld(), "A1: the longest hold at 2 hurts");
        UUID him = new UUID(0, 1), body = new UUID(0, 2);
        assertEquals("RIDE headroom start rider=" + him + " body=" + body + " took=no-rise eye=2.500,203.800,0.500 tick=7",
                SummonTrace.rideHeadroom(him, body, RideHeadroom.Edge.START, RideHeadroom.Pick.NO_RISE, new Vec3(2.5, g[1], 0.5), 7));
        // On the release the sink is asked: free below the ceiling, so GIVEN, so the stop line.
        Vec3 eye = new Vec3(2.5, g[2] + SEAT_ABOVE_BODY + PLAYER_EYE, 0.5);
        RideHeadroom.Choice released = RideHeadroom.choose(new Vec3(0, -fly().sink(), 0), off -> blockedByCeiling(eye, off));
        assertEquals(RideHeadroom.Pick.GIVEN, released.pick());
        assertEquals(RideHeadroom.Edge.STOP, RideHeadroom.edge(RideHeadroom.Pick.NO_RISE, released.pick()));
    }

    /**
     * The engaging tick depends on the INFERRED seat, so it is swept too: over every seat 0.00 to 0.70 the guard engages
     * between the 6th and the 12th tick, ONE start line at each, and always inside the 13-tick hold. The 9th is the
     * inferred seat's; at a seat under 0.30 the +10 and +11 reads can fall before the engagement.
     */
    @Test
    void hr1_theEngagingTickOverTheSeatSweep_7to12_alwaysInsideTheHold() {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int s = 0; s <= SEAT_STEPS; s++) {
            double[] g = hrGuard(s / 100.0);
            assertEquals(1.0, g[3], "one start line at seat " + s);
            lo = Math.min(lo, (int) g[0]);
            hi = Math.max(hi, (int) g[0]);
        }
        assertEquals(List.of(6, 12), List.of(lo, hi));
        assertTrue(hi < hrHeld());
    }

    /** HR1's probes while held: three after the 9th tick, nothing after the release. */
    @Test
    void hr1_theReadsAfterTheEngagingTickAreTheHeldOnes() {
        List<String> st = steps("HR1");
        long[] c = clock(st);
        int press = nth(st, "RIDE_INPUT 0 0 0 0 1", 0);
        int release = nth(st, "RIDE_INPUT 0 0 0 0 0", 0);
        List<Long> reads = new ArrayList<>();
        for (int i = press; i < release; i++) if (st.get(i).equals("PROBE_RIDE blaze_lantern")) reads.add(c[i] - c[press]);
        assertEquals(List.of(4L, 10L, 11L, 12L), reads);
        assertEquals(3, reads.stream().filter(r -> r > 9).count(), "three reads of the held body, one before it");
    }

    /** A1: every seat 0.00 to 0.70 in steps of 0.01 (the seat is INFERRED, so it is swept, not trusted). */
    static final int SEAT_STEPS = 70;

    /** A1's sweep: the sink at the slowed rate (0.6 x 0.19), at the shipped rate and at half the slowed one. */
    static double[] sweptSinks() {
        return new double[] {SINK_SLOWEST, fly().sink(), SINK_SLOWEST / 2};
    }

    /**
     * A1: the in-wall ticks of a guard that NEVER fires. Jump held {@code hold} ticks, the body rising 0.11 a tick and its own
     * box stopped by the ceiling's underside (204.0 - the box); then the sink at {@code sink} to the floor. His eye is
     * body + seat + 1.62; READ (javap, the 26.3 jar), {@code Entity.isInWall} is a box of height 1.0E-6 at the eye, so he
     * is in the wall on a tick whose eye lies in the stone cell [204, 205).
     */
    static List<Integer> failedInWall(int hold, double seat, double sink) {
        double body = FLOOR;
        List<Integer> inWall = new ArrayList<>();
        int t = 0;
        while (t < hold) {
            t++;
            body = Math.min(body + risePerTick(), 204.0 - BLAZE_BOX);
            double eye = body + seat + PLAYER_EYE;
            if (eye >= 204.0 && eye < 205.0) inWall.add(t);
        }
        while (body > FLOOR) {
            t++;
            body = Math.max(FLOOR, body - sink);
            double eye = body + seat + PLAYER_EYE;
            if (eye >= 204.0 && eye < 205.0) inWall.add(t);
        }
        return inWall;
    }

    /**
     * The hurts those ticks make. READ: vanilla's {@code LivingEntity.baseTick} hurts an in-wall entity 1.0 on every tick
     * it is in the wall; SUFFOCATION is rerouted ({@code VanillaDamagePolicy.forCause}) and {@code DamageWindow.claim}
     * passes the first and none sooner than {@code WINDOW_TICKS} (10) after it.
     */
    static int hurts(List<Integer> inWall) {
        int n = 0;
        long last = Long.MIN_VALUE / 2;
        for (int tick : inWall) {
            if (tick - last >= 10) { n++; last = tick; }
        }
        return n;
    }

    /** The most hurts a failed guard can cost over the whole sweep, at this hold. */
    static int failedHurtsMax(int hold) {
        int max = 0;
        for (int s = 0; s <= SEAT_STEPS; s++) {
            for (double sink : sweptSinks()) max = Math.max(max, hurts(failedInWall(hold, s / 100.0, sink)));
        }
        return max;
    }

    /**
     * HR1, THE FAILURE PRICE (A1, the seat's ruling): a guard that never fires, swept over every seat 0.00 to 0.70 and the
     * sinks 0.114, 0.19 and 0.057. THE WHOLE TABLE of the maximum, by hold: 8 and 9 cost 1; 10 to 13 cost 2; 14 to 23 cost
     * 3; 24 to 29 cost 4. So the brief's 29 cost 4 and the amendment's 16 cost 3; 13 is the longest hold at 2, and the
     * scenario holds 13. The price: 2 x 17.500 = 35.000. A RISK, not planned.
     */
    @Test
    void hr1_theFailurePrice_sweptOverSeatAndSink_atMost2Hurts_35_0() {
        List<Integer> table = new ArrayList<>();
        for (int h = 8; h <= 29; h++) table.add(failedHurtsMax(h));
        assertEquals(List.of(1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4), table);
        assertEquals(2, failedHurtsMax((int) hrHeld()), "the scenario's own hold");
        assertEquals("17.500", f(suffocationHurt()));
        assertEquals("35.000", f(failedHurtsMax((int) hrHeld()) * suffocationHurt()));
    }

    /** HR1's sink after the release, and the dismount's wait (A3). */
    static long hrSinkWait() {
        List<String> st = steps("HR1");
        long[] c = clock(st);
        int release = nth(st, "RIDE_INPUT 0 0 0 0 0", 0);
        return c[nth(st, "SNEAK on", 0)] - c[release];
    }

    /** HR1 with the guard FAILED: the highest body the scenario's hold can reach (its box capped by the ceiling). */
    static double hrFailedBody() {
        return Math.min(FLOOR + hrHeld() * risePerTick(), 204.0 - BLAZE_BOX);
    }

    /** The clock gap from the Nth step {@code from} to the first {@code SNEAK on} after it. */
    static long toSneak(String row, String from, int n) {
        List<String> st = steps(row);
        long[] c = clock(st);
        int a = nth(st, from, n);
        return c[indexAfter(st, a, "SNEAK on")] - c[a];
    }

    /** Ticks a sink at {@code rate} needs to bring a body {@code height} above the floor down to it. */
    static long sinkTicks(double height, double rate) {
        return (long) Math.ceil(height / rate);
    }

    /**
     * A3: probe_ride is a READING, never a guard: it waits for nothing. Each dismount follows a FIXED wait, and here is each
     * wait against what the body needs, at the slowed sink 0.114 and at half that, from the HIGHEST body the row can hold
     * (and, for HR1, the body of a guard that failed); then the drop from the dismount point (the box's top) and its price,
     * if the body is still up. As "[wait, ticks at 0.114, ticks at 0.057, drop, price]". BW1's wolf does not sink: its leap
     * flies 14 ticks and lands by vanilla's gravity, against the wait from its last press.
     */
    @Test
    void a3_eachDismountsFixedWait_againstTheSink() {
        double hrHeld = hrHeldBody() - FLOOR, hrFailed = hrFailedBody() - FLOOR;
        double bz = bzRiseTicksWorst() * risePerTick();
        List<String> got = new ArrayList<>();
        for (double h : new double[] {hrHeld, hrFailed}) {
            got.add(hrSinkWait() + " " + sinkTicks(h, SINK_SLOWEST) + " " + sinkTicks(h, SINK_SLOWEST / 2) + " "
                    + f(h + BLAZE_BOX) + " " + f(fallPrice(h + BLAZE_BOX)));
        }
        long bzWait = toSneak("BZ1", "RIDE_INPUT 0 0 0 0 0", 0);
        got.add(bzWait + " " + sinkTicks(bz, SINK_SLOWEST) + " " + sinkTicks(bz, SINK_SLOWEST / 2) + " "
                + f(bz + BLAZE_BOX) + " " + f(fallPrice(bz + BLAZE_BOX)));
        double wolfDrop = SummonLeap.apex(wolf().leap().orElseThrow().launchUp(), SummonLeap.VANILLA_GRAVITY)
                + 0.85f * (float) wolf().scale().getAsDouble();
        got.add(toSneak("BW1", "RIDE_INPUT 0 0 0 0 1", 2) + " " + SummonLeap.flightTicks(wolf().leap().orElseThrow(), SummonLeap.VANILLA_GRAVITY) + " - "
                + f(wolfDrop) + " " + f(fallPrice(wolfDrop)));
        assertEquals(List.of("41 8 16 1.780 0.000", "41 13 26 2.330 0.000", "139 14 28 2.440 0.000", "39 14 - 3.069 0.000"), got);
    }

    /** His free fall from a dismount point, vanilla's law (the leap kernel's): y += v; v = (v - 0.08) x 0.98. */
    static List<Double> freeFallEyes(double feet, double floor) {
        List<Double> eyes = new ArrayList<>();
        double y = feet, v = 0;
        while (y > floor) {
            eyes.add(y + PLAYER_EYE);
            y = Math.max(floor, y + v);
            v = (v - SummonLeap.VANILLA_GRAVITY) * io.github.butterflysmp.rpg.core.mob.MobPounce.AIR_DRAG;
        }
        return eyes;
    }

    /**
     * A4: BEN'S OWN SHIFT DURING A HELD RISE, a stated risk (the `tell` asking for hands off is the only guard). In HR1 with
     * the ceiling in place he is put at the box's top, his eye in or under the stone, and falls: "[feet, in-wall ticks,
     * hurts, price, drop price]" at the held body and at a failed guard's highest body. In BZ1 and BW1 only the drop.
     */
    @Test
    void a4_hisOwnShiftDuringAHeldRise() {
        List<String> got = new ArrayList<>();
        for (double body : new double[] {hrHeldBody(), hrFailedBody()}) {
            double feet = body + BLAZE_BOX;
            List<Integer> in = new ArrayList<>();
            List<Double> eyes = freeFallEyes(feet, FLOOR);
            for (int i = 0; i < eyes.size(); i++) if (eyes.get(i) >= 204.0 && eyes.get(i) < 205.0) in.add(i + 1);
            got.add(f(feet) + " " + in.size() + " " + hurts(in) + " " + f(hurts(in) * suffocationHurt()) + " "
                    + f(fallPrice(feet - FLOOR)));
        }
        assertEquals(List.of("202.780 4 1 17.500 0.000", "203.330 6 1 17.500 0.000"), got);
    }

    /**
     * A4 WITH A1: a guard that never fires AND his shift, at ANY tick of the hold or the sink, over the whole sweep (every
     * seat 0.00 to 0.70, the three sinks): the in-wall ticks of the failed ride up to the shift, then those of his fall from
     * the box's top. The most hurts any such path makes, and its price.
     */
    @Test
    void a4_aFailedGuardAndHisShift_theWorstOverTheSweep() {
        int max = 0;
        for (int s = 0; s <= SEAT_STEPS; s++) {
            double seat = s / 100.0;
            for (double sink : sweptSinks()) {
                List<Double> bodies = new ArrayList<>();   // the body after each tick of the failed ride, from tick 1
                double body = FLOOR;
                for (int t = 0; t < hrHeld(); t++) bodies.add(body = Math.min(body + risePerTick(), 204.0 - BLAZE_BOX));
                while (body > FLOOR) bodies.add(body = Math.max(FLOOR, body - sink));
                for (int k = 1; k <= bodies.size(); k++) {
                    List<Integer> in = new ArrayList<>();
                    for (int t = 1; t <= k; t++) {
                        double eye = bodies.get(t - 1) + seat + PLAYER_EYE;
                        if (eye >= 204.0 && eye < 205.0) in.add(t);
                    }
                    List<Double> fall = freeFallEyes(bodies.get(k - 1) + BLAZE_BOX, FLOOR);
                    for (int i = 1; i < fall.size(); i++) {
                        if (fall.get(i) >= 204.0 && fall.get(i) < 205.0) in.add(k + i);
                    }
                    max = Math.max(max, hurts(in));
                }
            }
        }
        assertEquals("3 52.500", max + " " + f(max * suffocationHurt()), "a risk of two failures at once: the guard's and his hands'");
    }

    // ------------------------------------------------------------------------------------------------ BZ1 (d) to (j)

    /** BZ1 (d): the goal is silent from the mount (z1 summoned in the same pass) to the first click: at least 60 ticks. */
    @Test
    void bz1_theGoalSilentWindow_atLeast60() {
        List<String> st = steps("BZ1");
        long[] c = clock(st);
        int mount = st.indexOf("MOUNT blaze_lantern");
        int z1 = st.indexOf(st.stream().filter(s -> s.startsWith("CMD summon zombie ")).findFirst().orElseThrow());
        assertTrue(z1 < mount && c[z1] == c[mount], "z1 summoned in the mount's own pass");
        long silent = c[nth(st, "RELOAD ", 0)] - c[mount];
        assertTrue(silent >= 60, "silent " + silent);
        assertEquals(83, silent);
    }

    /** BZ1 (e): the burst's three bolts at 0, 4 and 8; each sends 36.000 (authored 30 x 120/100; crit, class and level none). */
    @Test
    void bz1_theBurst_0_4_8_andEachBoltSends36() {
        // FROZEN 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): SummonSentry.saddleShotTicks is removed
        // with the saddle burst (Ben: "Replacing it on the left click is a new attack"); this gate's 0, 4, 8 is kept as
        // the literal it was read at, and the goal's own spacing still gives it.
        assertEquals(List.of(0L, 4L, 8L), List.of(0L, (long) sentry().shotGapTicks(), 2L * sentry().shotGapTicks()));
        UUID him = new UUID(0, 1), body = new UUID(0, 2), z1 = new UUID(0, 3);
        SummonStore.Summon s = SummonStore.Summon.cast(him, "blaze_lantern", body, blaze(), 120, "fire");
        assertEquals("36.000", f(s.damage()));
        assertEquals("30.000", f(s.authoredDamage()));
        assertEquals("30.000", f(blaze().damage()));
        assertEquals("SUMMON hit owner=" + him + " weapon=blaze_lantern body=" + body + " at=unknown victim=" + z1
                        + " authored=30.000 score=120 sent=36.000 crit=none class=0 level=0 element=fire tick=5"
                        + " item=-",   // SUMMON COPIES (2026-12-20, C5): the item token, last; this blaze no item cast
                SummonTrace.hit(s, null, z1, s.authoredDamage(), s.damage(), "fire", 5));
        assertTrue(steps("BZ1").contains("CMD rpg gearscore set 120"));
    }

    /** BZ1 (f): the second click 11 ticks after the first: burst-refused remaining=39, through the store's one clock. */
    @Test
    void bz1_theSecondClick_remaining39() {
        List<String> st = steps("BZ1");
        long[] c = clock(st);
        long first = c[nth(st, "RELOAD ", 0)], second = c[nth(st, "RELOAD ", 1)];
        assertEquals(11, second - first);
        SummonStore store = new SummonStore();
        UUID him = new UUID(0, 1), body = new UUID(0, 2);
        store.place(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze(), 120, "fire"));
        assertTrue(store.burstBegan(body, 1000 + first));
        // FROZEN 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): SummonStore.burstRemaining is removed
        // with the saddle burst; its arithmetic (last start + every - now, floored at 0) is restated here on the store's
        // own clock, so this gate's 39 still stands on the read it was taken at.
        assertEquals(39, Math.max(0L, store.lastBurst(body) + sentry().burstEveryTicks() - (1000 + second)));
    }

    /** BZ1 (h): the cow's click comes after the clock (0 remaining); (j): the last read is 50 past it with room. */
    @Test
    void bz1_theCowClickAfterTheClock_andTheGoalsShotIsWaitedFor() {
        List<String> st = steps("BZ1");
        long[] c = clock(st);
        long first = c[nth(st, "RELOAD ", 0)], cow = c[nth(st, "RELOAD ", 2)];
        assertEquals(52, cow - first);
        SummonStore store = new SummonStore();
        UUID him = new UUID(0, 1), body = new UUID(0, 2);
        store.place(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze(), 120, "fire"));
        store.burstBegan(body, first);
        // FROZEN 2026-12-19 (B5): burstRemaining's arithmetic restated, as in bz1_theSecondClick_remaining39.
        assertEquals(0, Math.max(0L, store.lastBurst(body) + sentry().burstEveryTicks() - cow));
        int off = st.indexOf("SNEAK on");
        assertTrue(c[st.size() - 1] - cow >= sentry().burstEveryTicks() + 50, "the goal's next shot is waited for");
        assertTrue(c[off] > cow, "dismounted after the cow's click");
        // The sink from the worst rise is down before the first click, long before the dismount.
        long down = c[nth(st, "RELOAD ", 0)] - c[nth(st, "RIDE_INPUT 0 0 0 0 0", 0)];
        assertTrue(bzRiseTicksWorst() * risePerTick() / SINK_SLOWEST < down);
    }

    // ------------------------------------------------------------------------------------------------ BW1

    /** BW1: the ridden leap's line figures, travel 10.000, 14 ticks, 0.7143 a tick; the band one tick's travel either side. */
    @Test
    void bw1_theLeap_10_000_14_0_7143_andTheBand() {
        SummonDefinition.Leap leap = wolf().leap().orElseThrow();
        int ticks = SummonLeap.flightTicks(leap, SummonLeap.VANILLA_GRAVITY);
        double speed = SummonLeap.heldSpeed(leap.distance(), ticks);
        assertEquals("10.000", f(leap.distance()));
        assertEquals(14, ticks);
        assertEquals("0.7143", String.format(Locale.ROOT, "%.4f", speed));
        assertEquals("9.286", f(leap.distance() - speed));
        assertEquals("10.714", f(leap.distance() + speed));
        assertEquals(60, leap.cooldownTicks(), "the wolf's own clock; a saddle jump is never refused on it (W1)");
    }

    /** BW1's clock: the flying press 5 ticks into the first flight; the second leap 27 after the first, past its landing. */
    @Test
    void bw1_theClock_aPressInFlight_theSecondLeapAfterTheLandingInside60() {
        List<String> st = steps("BW1");
        long[] c = clock(st);
        List<Integer> presses = at(st, "RIDE_INPUT 0 0 0 0 1");
        assertEquals(3, presses.size());
        long p0 = c[presses.get(0)], p1 = c[presses.get(1)], p2 = c[presses.get(2)];
        int ticks = SummonLeap.flightTicks(wolf().leap().orElseThrow(), SummonLeap.VANILLA_GRAVITY);
        assertEquals(5, p1 - p0);
        assertTrue(p1 - p0 < ticks, "in flight");
        assertEquals(27, p2 - p0);
        assertTrue(p2 - p0 > ticks + 1 && p2 - p0 < 60, "landed, and inside the wolf's own 60");
        assertTrue(c[presses.get(2) - 2] - p0 > ticks, "the ground read before the second press is after the first landing");
    }

    // ------------------------------------------------------------------------------------------------ TE, AR

    /** TE1 to TE3: our three at the levels the rows set carry vanilla's silk_touch 1, fortune 3, efficiency 5. */
    @Test
    void te_theMappedLevels() {
        assertEquals(1, carried(CarriedVanillaToolEnchants.Carried.SILK_TOUCH, 1, List.of(1)));
        assertEquals(3, carried(CarriedVanillaToolEnchants.Carried.FORTUNE, 3, List.of(1, 2, 3)));
        assertEquals(5, carried(CarriedVanillaToolEnchants.Carried.EFFICIENCY, 3, List.of(1, 3, 5)));
        assertEquals(0, carried(CarriedVanillaToolEnchants.Carried.EFFICIENCY, 0, List.of(1, 3, 5)), "unlocked, not active");
        var shipped = shippedEnchants();
        assertEquals(List.of(1), shipped.find("silk_touch").orElseThrow().valueByLevel());
        assertEquals(List.of(1, 2, 3), shipped.find("fortune").orElseThrow().valueByLevel());
        assertEquals(List.of(1, 3, 5), shipped.find("efficiency").orElseThrow().valueByLevel());
        assertTrue(steps("TE2").contains("CMD rpg enchant level 0 0 3") && steps("TE3").contains("CMD rpg enchant level 0 0 3"));
        assertTrue(steps("TE1").contains("CMD rpg enchant level 0 0 1"));
    }

    /** The shipped enchants, loaded as ManaNecklaceContentTest loads them (that helper is package-private to content). */
    static io.github.butterflysmp.rpg.paper.content.EnchantRegistry shippedEnchants() {
        Logger log = quiet();
        var weapons = new WeaponLoader(log).loadAll(CONTENT.resolve("weapons").toFile());
        return io.github.butterflysmp.rpg.paper.content.EnchantLoader.withWeapons(log,
                        Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains, weapons::find, false)
                .withTools(io.github.butterflysmp.rpg.paper.content.ShippedTools.ids())
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    private static int carried(CarriedVanillaToolEnchants.Carried kind, int active, List<Integer> byLevel) {
        return CarriedVanillaToolEnchants.level(kind, List.of(new CarriedVanillaToolEnchants.Source(active, true, byLevel)));
    }

    /** AR1 to AR4: the four untagged materials the rows put on him are each claimed (MINT) by the id its line names. */
    @Test
    void ar_theFourMaterialsAreClaimed_byTheIdsTheLinesName() {
        Logger log = quiet();
        ArmorRegistry armor = new ArmorLoader(log).loadAll(CONTENT.resolve("armor").toFile());
        ArrivalClaims arrivals = arrivals();
        for (String m : List.of("golden_leggings", "iron_pickaxe", "shield", "shears")) {
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, m), arrivals.decide(false, m), m);
            assertEquals(ArrivalClaims.Kind.MINT, arrivals.decide(false, m).kind());
        }
        assertTrue(arrivals.decide(true, "iron_pickaxe").kind() != ArrivalClaims.Kind.MINT, "CONTROL: an item of ours is not");
        assertEquals(7.0, armor.find("golden_leggings").orElseThrow().defense(), 0.0, "Ben, 2026-11-25");
    }

    /** The arrival claims, by BootCountLinesTest's walk (the plugin's own steps). */
    static ArrivalClaims arrivals() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(CONTENT.resolve("weapons").toFile());
        ToolRegistry tools = new ToolLoader(log).loadAll(CONTENT.resolve("tools").toFile());
        ArmorRegistry armor = new ArmorLoader(log).loadAll(CONTENT.resolve("armor").toFile());
        RecipeRegistry recipes = new RecipeLoader(log).loadAll(CONTENT.resolve("recipes").toFile());
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                id -> armor.find(id).map(a -> a.slot().name().toLowerCase(Locale.ROOT)), name -> true)
                .load(CONTENT.resolve("smithing.yml").toFile());
        List<GearDefinition> gear = new ArrayList<>(weapons.all());
        gear.addAll(new ShieldLoader(log).loadAll(CONTENT.resolve("shields").toFile()).all());
        gear.addAll(armor.all());
        gear.addAll(tools.all());
        return ArrivalClaims.build(gear, CraftResultIndex.build(gear, recipes.all(), log::warning, d -> false), smithing,
                log::warning);
    }

    /** AR1: the golden leggings' Defense at a score, the figure his Defense rises by (the line's score= read on the boot). */
    @Test
    void ar1_theLeggingsDefense_7AtScore100() {
        // FROZEN 2026-12-20 (the Defense rework retired GearScore.scaledDefense): the gate ran at authored x score / 100.
        assertEquals("7.000", f(frozenScaledDefense(7, 100)));
        assertTrue(frozenScaledDefense(7, 120) > frozenScaledDefense(7, 100), "it moves with the score");
    }

    // ------------------------------------------------------------------------------------------------ R0

    /** R0: the Convert-on-arrival line, by the plugin's own steps (BootCountLinesTest's walk), as the gate quotes it. */
    @Test
    void r0_theConvertOnArrivalLine_isTheOneTheGateQuotes() throws Exception {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(CONTENT.resolve("weapons").toFile());
        ToolRegistry tools = new ToolLoader(log).loadAll(CONTENT.resolve("tools").toFile());
        ArmorRegistry armor = new ArmorLoader(log).loadAll(CONTENT.resolve("armor").toFile());
        RecipeRegistry recipes = new RecipeLoader(log).loadAll(CONTENT.resolve("recipes").toFile());
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                id -> armor.find(id).map(a -> a.slot().name().toLowerCase(Locale.ROOT)), name -> true)
                .load(CONTENT.resolve("smithing.yml").toFile());
        List<GearDefinition> gear = new ArrayList<>(weapons.all());
        gear.addAll(new ShieldLoader(log).loadAll(CONTENT.resolve("shields").toFile()).all());
        gear.addAll(armor.all());
        gear.addAll(tools.all());
        ArrivalClaims arrivals = ArrivalClaims.build(gear, CraftResultIndex.build(gear, recipes.all(), log::warning, d -> false),
                smithing, log::warning);
        String line = BootLines.convertOnArrival(arrivals);
        // SPLIT 2026-12-19 (the elytra, E8: craft_result: elytra): this head claims 75 materials, elytra=elytra among them;
        // the gate quotes its own head's 74, FROZEN here as the live line with that one claim taken out.
        assertTrue(line.startsWith("Convert-on-arrival: 75 materials {bow=bow, "), line);
        assertTrue(line.contains(", elytra=elytra, "), line);
        String gates = line.replace("Convert-on-arrival: 75 materials", "Convert-on-arrival: 74 materials")
                .replace(", elytra=elytra, ", ", ");
        assertTrue(gates.startsWith("Convert-on-arrival: 74 materials {bow=bow, "), gates);
        assertTrue(GateThirdUpdateCommandTest.doc().contains("`" + gates + "`"), "the gate quotes it whole: " + gates);
    }

    /**
     * THE SUMMON LINE GATE-third-update's R0e READ ON ITS OWN HEAD ({@code e5835afe}), FROZEN with the gate: asserted ONLY
     * against the gate's document. The gate read it on its own head and is booted at its own head only (the seat's ruling,
     * 2026-12-18). SPLIT 2026-12-18 (R2, the Voidren Eye): this head loads four.
     */
    static final String GATE_THIRD_UPDATE_OWN_HEAD_SUMMONS = "Loaded 3 summon(s)";

    /**
     * R0: the summons' Loaded line, the blaze's file loaded whole (its ride and fly parse, or the file is skipped). The
     * gate's own line is {@link #GATE_THIRD_UPDATE_OWN_HEAD_SUMMONS}, against its document; this head's line is the live
     * one, against this head's load (RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian).
     */
    @Test
    void r0_theSummonsLoaded_theBlazeWithItsRideAndFly() throws Exception {
        assertTrue(GateThirdUpdateCommandTest.doc().contains("`" + GATE_THIRD_UPDATE_OWN_HEAD_SUMMONS + "`"),
                "the gate's document keeps its own head's line");
        var all = new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals("Loaded 6 summon(s)", "Loaded " + all.size() + " summon(s)");   // RESTATED 2026-12-22 (the Beehive): 4 -> 5, + beehive_hive
        assertTrue(blaze().ride().orElseThrow().fly().isPresent());
        assertFalse(blaze().ride().orElseThrow().canBeKnockedOff());
    }

    /**
     * THE LINE GATE-third-update's R0e READ ON ITS OWN HEAD ({@code e5835afe}), FROZEN with the gate: asserted ONLY against
     * the gate's document, never against this head's load. The pattern for every later content PR: a frozen gate's quoted
     * line lives in a {@code GATE_<NAME>_OWN_HEAD_<LINE>} constant; the live line moves in its own constant.
     */
    static final String GATE_THIRD_UPDATE_OWN_HEAD_MAIN_DEV = "Loaded 35 abilities, 67 visuals, 5 statuses, 7 elements,"
            + " 49 enchants, 28 pools, 8 fragments, 7 aspects, 42 weapons, 1 shields, 32 armor, 29 tools, 10 accessories,"
            + " 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes";

    /**
     * R0: the main Loaded line, by GATE-solar-divergence's own walk (restated by #573). SPLIT 2026-12-18 (the Whisper of the
     * Void, R1): the gate read 49 enchants and 42 weapons on its own head {@code e5835afe}; this head loads 50 and 43. The
     * gate is booted at its own head only (the seat's ruling, 2026-12-18), so its document keeps its own line.
     */
    @Test
    void r0_theLoadedLine_49Enchants() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        assertEquals(GateSolarDivergenceNumbersTest.MAIN_DEV, dev.getLast());
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertTrue(dev.getLast().contains(" 64 enchants, "));   // RESTATED 2026-12-22 (Mana Siphon, update 7): 58 -> 59; RESTATED 2026-12-22 (Blaze Train, update 7): 59 -> 60;   // RESTATED 2026-12-22 (Fireball, update 7): 58 -> 59; RESTATED 2026-12-21 (Arcane Battery, update 7): 57 -> 58; RESTATED 2026-12-21 (Mark, update 7): 56 -> 57; RESTATED 2026-12-21 (Smelting Touch, update 7): 55 -> 56; RESTATED 2026-12-21 (Fragmentation, update 7): 54 -> 55; RESTATED 2026-12-20 (Mending, update 6): 53 -> 54; RESTATED 2026-12-20 (Looting and Critical, update 6): 51 -> 53; RESTATED 2026-12-20 (Soul Siphon, update 6): 50 -> 51
        assertTrue(GateThirdUpdateCommandTest.doc().contains("`" + GATE_THIRD_UPDATE_OWN_HEAD_MAIN_DEV + "`"));
        assertTrue(GATE_THIRD_UPDATE_OWN_HEAD_MAIN_DEV.contains(" 49 enchants, ")
                && GATE_THIRD_UPDATE_OWN_HEAD_MAIN_DEV.contains(" 42 weapons, "), "the gate's own head's figures");
        // RESTATED 2026-12-21 (Levitate, update 7 piece o: + levitate, + levitate_cast and levitate_end): 32 abilities became 33 and 76 visuals 78, read back here.
        assertEquals(GATE_THIRD_UPDATE_OWN_HEAD_MAIN_DEV,
                // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
                // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
                // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
                // Joined 2026-12-22: 6 -> 7 aspects (a no-op replace, as p says) (Time Bomb on Levitate) at this position in the line
                // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
                // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
                // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
                // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
                // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons, read back to the gate's 42
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons, read back to the gate's 42
                // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons and 80 -> 83 visuals, read back to the gate's 42 and 67
                // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons, read back to the gate's 42
                // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals. The gate ran on 35 too, so the abilities replace is a no-op at this head; kept because the next ability added restates its left side
                dev.getLast().replace(" 64 enchants, ", " 49 enchants, ").replace(" 49 weapons, ", " 42 weapons, ").replace(" 85 visuals, ", " 67 visuals, ").replace(" 2 shields, ", " 1 shields, ").replace(" 37 armor, ", " 32 armor, ").replace("Loaded 35 abilities, ", "Loaded 35 abilities, ").replace(" 24 pools, ", " 28 pools, ").replace(" 9 fragments, ", " 8 fragments, ").replace(" 6 aspects, ", " 7 aspects, "),   // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): this head loads 7 aspects again, so the 6 -> 7 replace is now a no-op, kept for the record. RESTATED 2026-12-20 (Purify, update 6 piece three: - lingering_sun): 7 aspects became 6. RESTATED 2026-12-20 (Shatter Step, update 6 piece two: + fragment_ember_step): 8 fragments became 9. RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools)
                  // RESTATED 2026-12-18 (K1: + skreel_spear, + 5 visuals); RESTATED 2026-12-18 (Ben: + buckler, + 1 shield); RESTATED 2026-12-19 (the Voidren set: + 4 armor); RESTATED 2026-12-19 (- voidren_eye, deleted: 45 -> 44 weapons); RESTATED 2026-12-19 (the Blaze Lantern polish: + 3 visuals, 73 -> 76); RESTATED 2026-12-19 (the elytra: + 1 armor, 36 -> 37)
                "control: only the enchant, weapon and visual counts moved from the gate's own head (RESTATED 2026-12-18, R2: + 1 weapon, + 1 visual)");
    }

    /**
     * R0: the pack THIS head serves, and the gate's own line kept in its document. RENAMED 2026-12-20 (Update 6 tidy, T1)
     * from {@code r0_thePackLine_unchanged}: when it was written no resourcepack file had moved since the gate (READ by
     * git diff then), and Update 6's Blast Fungus picture moved it, so "unchanged" no longer says what the row proves.
     * No assertion changed. {@code GATE-third-update.md} cites the row by its old name; that file is frozen and keeps it.
     */
    @Test
    void r0_thePackLine_thisHeadsAndTheGatesOwn() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "I also have a texture for it"): the pack gained his Blast
        // Fungus picture, its model and item definition, so this head's line moved. The gate's own line, which it keeps,
        // is the one before; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        assertTrue(GateThirdUpdateCommandTest.doc().contains(
                "`PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`"));
    }

    // ------------------------------------------------------------------------------------------------ G12: Ben's time

    /** Each row's ticks, by the file's own waits ({@link #clock}), the ask's 3600-tick window excluded: "row=ticks". */
    static List<String> rowTicks(String gate) {
        ScenarioLoader.Loaded l = GateThirdUpdateCommandTest.loaded();
        List<String> out = new ArrayList<>();
        for (Scenario s : l.gates().get(gate)) {
            List<String> st = s.steps().stream().filter(x -> x.verb() != Scenario.Verb.ASK)
                    .map(x -> x.verb() + " " + x.arg()).toList();
            out.add(s.row() + "=" + (st.isEmpty() ? 0 : clock(st)[st.size() - 1]));
        }
        return out;
    }

    /**
     * G12: THE WAITS OF EACH COMMAND, IN TICKS (20 a second). third-update: 665 ticks, 33.25 seconds of waits; solar-divergence: 2919 ticks, 146.0 seconds; plus each
     * row's steps' own passes and the ask's answer. solar-divergence's rows are its own (LF1 and AT1 are real hands: their
     * waits are the windows given him). The estimate in the gate adds a margin for the row starts; it is an ESTIMATE.
     */
    @Test
    void g12_theWaitsOfEachCommand() {
        assertEquals(List.of("setup=20", "AR1=36", "AR2=6", "AR3=6", "AR4=7", "TE1=14", "TE2=14", "TE3=14", "HR1=109", "BZ1=311",
                "BW1=128", "ASK1=0"), rowTicks("third-update"));
        assertEquals(665, rowTicks("third-update").stream().mapToLong(r -> Long.parseLong(r.substring(r.indexOf('=') + 1))).sum());
        assertEquals(List.of("setup=20", "WN1=302", "RD1=376", "LF1=673", "AT1=1528", "ASK1=20"), rowTicks("solar-divergence"));
        assertEquals(2919, rowTicks("solar-divergence").stream().mapToLong(r -> Long.parseLong(r.substring(r.indexOf('=') + 1))).sum());
    }

    // ------------------------------------------------------------------------------------------------ SAFETY

    /**
     * SAFETY (S-1 to S-3): THE BOOT'S PLANNED SUM. This gate's scenario plans 0.000 (nothing aimed at him: the command test);
     * the frozen solar-divergence scenario plans RD1's two hits, executed by ITS OWN functions at the pad's worst score and
     * his worst Defense: 1.200. The boot: 1.200, under 20.000. THE RISK, APART: HR1's failure price, 35.000.
     */
    @Test
    void safety_theBootsPlannedSum_1_200_andHr1sFailurePriceApart() {
        double in = GateSolarDivergenceNumbersTest.r1Hit(GateSolarDivergenceNumbersTest.padScore());
        double out = DamageReduction.cut(GateSolarDivergenceNumbersTest.reduction(), SoulBond.Source.MOB, HitOrigin.SORTED, in);
        double frozen = Defense.applyDefense(in, 0) + Defense.applyDefense(out, 0);
        double mine = 0.0;
        assertEquals("1.200", f(frozen));
        assertEquals("1.200", f(frozen + mine));
        assertTrue(frozen + mine < 20.0);
        assertEquals("36.200", f(frozen + mine + failedHurtsMax((int) hrHeld()) * suffocationHurt()), "with HR1's failure: still under his 350, not under 20");
    }
}
