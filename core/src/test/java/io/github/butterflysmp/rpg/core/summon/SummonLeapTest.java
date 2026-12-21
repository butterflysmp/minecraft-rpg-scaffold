package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobPounce;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 to L5 and L7 (the seat's brief, 2026-12-08). Every figure below was EXECUTED (jshell, 2026-12-08, the same
 * sequence: v(0) = 0.5, v(i+1) = (v(i) - 0.08) x (double) 0.98f): T = 14, apex 1.7088339133399502, 7.0 / 14 = 0.5,
 * 5.5 / 14 = 0.39285714285714285, fall 0.
 */
class SummonLeapTest {

    /** The wolf's numbers, SEAT PLACEHOLDERS but for the cooldown (Ben's "3s"). */
    static final SummonDefinition.Leap LEAP = new SummonDefinition.Leap(7.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60,
            "bone_whistle_leap");

    @Test
    void theFlightIsTheSkreelsRuleReused_fourteenTicksAtHalfABlock() {
        assertEquals(14, SummonLeap.flightTicks(LEAP, SummonLeap.VANILLA_GRAVITY));
        assertEquals(14, MobPounce.flightTicks(0.5, 0.08, 0.0, 60), "the one rule, asked directly");
        assertEquals(1.7088339133399502, SummonLeap.apex(0.5, 0.08), 0.0, "the apex, executed");
        assertEquals(0.5, SummonLeap.heldSpeed(7.0, 14), 0.0, "his leap: 7 blocks in 14 ticks");
        assertEquals(0.39285714285714285, SummonLeap.heldSpeed(5.5, 14), 0.0, "its own at 7: 5.5 in 14");
        assertEquals(0, SummonLeap.fallDamage(SummonLeap.apex(0.5, 0.08)), "a level leap falls 1.71: no damage");
        assertEquals(1, SummonLeap.fallDamage(4.0), "control: a 4-block fall deals 1");
        assertEquals(0, SummonLeap.fallDamage(3.0), "control: 3 deals 0");
        assertTrue(SummonLeap.flightTicks(new SummonDefinition.Leap(7, 0.8, 5, 8, 1.5, 1.5, 60, "v"), 0.08) > 14,
                "control: a higher launch flies longer");
    }

    @Test
    void theHeldVelocityWritesTheHorizontalAndKeepsTheVertical() {
        Vec3 launch = SummonLeap.launchVelocity(-90, 0.5, 0.5);
        assertEquals(0.5, launch.x(), 1e-12, "yaw -90 is +x");
        assertEquals(0.5, launch.y(), 0.0, "launch_up");
        assertEquals(0.0, launch.z(), 1e-12);
        Vec3 held = SummonLeap.heldVelocity(-90, 0.5, -0.237);
        assertEquals(-0.237, held.y(), 0.0, "the vertical is the body's own, never written");
        assertEquals(0.5, held.x(), 1e-12);
        Vec3 diag = SummonLeap.heldVelocity(45, 0.5, 0);
        assertEquals(0.5, Math.hypot(diag.x(), diag.z()), 1e-12, "the same speed on any line");
    }

    // ---- F1, F2 (the seat's ruling 4 on the boot of 50fa5119, 2026-12-08): the flight ends LANDED only after it left ----

    /**
     * A BODY UNDER A FLIGHT, for F2: one {@link #move} is one world tick's move. The vertical is vanilla's sequence, the
     * SAME one {@link MobPounce#flightTicks} walks (y += v; v = (v - g) x drag; it lands on the first FALLING move at or
     * below its floor), so on level ground it is back down on move 14 exactly as the flight's ticks say. The horizontal
     * is the held speed each move (the flight writes it before every move it does not end). It starts on the ground.
     */
    private static final class Body {
        final double floor;
        double x, y, vy;
        boolean onGround = true;
        int moves;

        Body(double launchUp, double floor) {
            this.vy = launchUp;
            this.floor = floor;
        }

        void move(double speed) {
            moves++;
            x += speed;
            y += vy;
            boolean falling = vy < 0;
            vy = (vy - SummonLeap.VANILLA_GRAVITY) * MobPounce.AIR_DRAG;
            onGround = falling && y <= floor;
            if (onGround) y = floor;
        }
    }

    /**
     * Flies one leap to its end: each server tick, the flight's run (paper's entity-scheduler pass) and then the world's
     * move, in that order (the reads account, I.0). {@code launchedInWorldTick}: the goal's timing, whose launch is inside
     * the world tick, so its first move comes BEFORE the first run; else his key's, whose first run comes first.
     */
    private static SummonLeap.End fly(SummonLeap.Flight flight, Body body, double speed, boolean launchedInWorldTick) {
        if (launchedInWorldTick) body.move(speed);
        for (int guard = 0; guard < 100; guard++) {
            Optional<SummonLeap.End> end = flight.run(body.onGround);
            if (end.isPresent()) return end.get();
            body.move(speed);
        }
        throw new AssertionError("the flight never ended");
    }

    private static final int T = 14;
    private static final double HIS = 0.5;                  // his leap: 7.0 / 14
    private static final double OWN = 5.5 / 14;             // its own at 7: 5.5 / 14

    @Test
    void f2_launchedFromHisKey_itDoesNotEndOnItsFirstRun_andLandsOneRunAfterItsFourteenthMove() {
        assertEquals(T, SummonLeap.flightTicks(LEAP, SummonLeap.VANILLA_GRAVITY), "the shipped leap's ticks");
        SummonLeap.Flight first = new SummonLeap.Flight(T);
        assertEquals(Optional.empty(), first.run(true), "his key: the first run reads it still on the ground, and flies on");

        SummonLeap.Flight f = new SummonLeap.Flight(T);
        Body b = new Body(LEAP.launchUp(), 0);
        assertEquals(SummonLeap.End.LANDED, fly(f, b, HIS, false));
        assertEquals(T, b.moves, "fourteen moves");
        assertEquals(T + 1, f.runs(), "it ends one run after its fourteenth move");
        assertEquals(T - 1, f.airRuns(), "runs 2 to 14 read it in the air");
        assertEquals(7.0, b.x, 1e-12, "at the held speed: 14 x 0.5, the travel RW4 should have read");
    }

    @Test
    void f2_launchedFromTheGoal_itEndsLandedOnItsFourteenthRun_asRw2Read() {
        SummonLeap.Flight f = new SummonLeap.Flight(T);
        Body b = new Body(LEAP.launchUp(), 0);
        assertEquals(SummonLeap.End.LANDED, fly(f, b, OWN, true));
        assertEquals(T, f.runs(), "the fourteenth run (RW2: launch 1778, leap-end 1792)");
        assertEquals(T, b.moves);
        assertEquals(5.5, b.x, 1e-9, "14 x 5.5/14");
    }

    @Test
    void f2_offALedge_itEndsOnTime_afterExactlyTheFlightsTicksOfHeldMoves_eitherTiming() {
        for (boolean goal : new boolean[] {false, true}) {
            SummonLeap.Flight f = new SummonLeap.Flight(T);
            Body b = new Body(LEAP.launchUp(), Double.NEGATIVE_INFINITY);   // nothing below: it never comes down
            assertEquals(SummonLeap.End.TIME, fly(f, b, HIS, goal), goal ? "the goal's timing" : "his key's timing");
            assertEquals(T, b.moves, "exactly fourteen held moves");
            assertEquals(T, f.airRuns(), "the air runs reach the ticks");
            assertEquals(goal ? T : T + 1, f.runs(), "his key's first run read the ground and is not an air run");
        }
    }

    @Test
    void f2_neverOffTheGround_itEndsOnTime_atTheFlightsTicks() {
        SummonLeap.Flight f = new SummonLeap.Flight(T);
        Optional<SummonLeap.End> end = Optional.empty();
        while (end.isEmpty()) end = f.run(true);   // a wall in front, or a ceiling: it never rises
        assertEquals(SummonLeap.End.TIME, end.get());
        assertEquals(T, f.runs(), "at the flight's ticks");
        assertFalse(f.leftGround());
        assertEquals(0, f.airRuns());
    }

    @Test
    void f1_landedNeedsAnEarlierAirRun_andTheTokensAreUnchanged() {
        SummonLeap.Flight f = new SummonLeap.Flight(T);
        assertEquals(Optional.empty(), f.run(true));
        assertEquals(Optional.empty(), f.run(false), "this run leaves the ground; it is not a landing");
        assertEquals(Optional.of(SummonLeap.End.LANDED), f.run(true), "on the ground after an EARLIER air run");
        assertThrows(IllegalArgumentException.class, () -> new SummonLeap.Flight(0));
        assertEquals("landed time removed", SummonLeap.End.LANDED.token() + " " + SummonLeap.End.TIME.token() + " "
                + SummonLeap.End.REMOVED.token());
    }

    @Test
    void itMayLaunchOnTheGround_withItsClockReady_andNoFlightRunning_firstFailureFirst() {
        assertEquals(Optional.empty(), SummonLeap.mayLaunch(true, 0, false));
        assertEquals(Optional.of(SummonLeap.Refusal.FLYING), SummonLeap.mayLaunch(false, 5, true));
        assertEquals(Optional.of(SummonLeap.Refusal.COOLDOWN), SummonLeap.mayLaunch(false, 5, false));
        assertEquals(Optional.of(SummonLeap.Refusal.AIRBORNE), SummonLeap.mayLaunch(false, 0, false));
    }

    /**
     * W1 (Ben, 2026-12-17: "Remove the cooldown on the jump while riding"): THE SADDLE'S JUMP IS NEVER REFUSED FOR THE
     * LEAP CLOCK, at any remaining value. It is still refused while a flight runs (FLYING) and off the ground (AIRBORNE),
     * in that order. The wolf's OWN leap is refused for the clock exactly as before, and the three-argument form is the
     * own leap's.
     */
    @Test
    void theSaddlesJumpHasNoCooldown_butIsStillRefusedFlyingThenAirborne_andItsOwnLeapKeepsTheClock() {
        for (long remaining : new long[] {0, 1, 5, 59, 60, Long.MAX_VALUE}) {
            assertEquals(Optional.empty(), SummonLeap.mayLaunch(true, remaining, false, true),
                    "the saddle on the ground, no flight: never refused for the clock, remaining " + remaining);
            assertEquals(Optional.of(SummonLeap.Refusal.FLYING), SummonLeap.mayLaunch(false, remaining, true, true),
                    "the saddle in a flight, remaining " + remaining);
            assertEquals(Optional.of(SummonLeap.Refusal.FLYING), SummonLeap.mayLaunch(true, remaining, true, true),
                    "the saddle in a flight while it reads the ground, remaining " + remaining);
            assertEquals(Optional.of(SummonLeap.Refusal.AIRBORNE), SummonLeap.mayLaunch(false, remaining, false, true),
                    "the saddle off the ground, no flight: AIRBORNE, never COOLDOWN, remaining " + remaining);
        }
        // the wolf's own leap: the clock as before, and the three-argument form is its
        assertEquals(Optional.of(SummonLeap.Refusal.COOLDOWN), SummonLeap.mayLaunch(true, 1, false, false));
        assertEquals(Optional.of(SummonLeap.Refusal.COOLDOWN), SummonLeap.mayLaunch(true, 60, false, false));
        assertEquals(Optional.of(SummonLeap.Refusal.COOLDOWN), SummonLeap.mayLaunch(false, 5, false, false),
                "own: the clock before the ground");
        assertEquals(Optional.empty(), SummonLeap.mayLaunch(true, 0, false, false));
        assertEquals(Optional.of(SummonLeap.Refusal.COOLDOWN), SummonLeap.mayLaunch(true, 1, false),
                "the three-argument form is the own leap's");
    }

    @Test
    void onItsOwnItLeapsOnlyInTheBand_level_seen_andUnridden_landingShort() {
        assertEquals(OptionalDouble.of(5.5), SummonLeap.autoTravel(LEAP, false, 7.0, 0.0, () -> true), "7 away: 5.5");
        assertEquals(OptionalDouble.of(3.5), SummonLeap.autoTravel(LEAP, false, 5.0, 0.0, () -> true), "auto_min inclusive");
        assertEquals(OptionalDouble.of(6.5), SummonLeap.autoTravel(LEAP, false, 8.0, 1.5, () -> true), "auto_max, rise inclusive");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 4.99, 0.0, () -> true), "too near");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 8.01, 0.0, () -> true), "too far");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 7.0, 1.51, () -> true), "above");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 7.0, -1.51, () -> true), "below");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 7.0, 0.0, () -> false), "unseen");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, true, 7.0, 0.0, () -> true), "ridden: only his");
        java.util.function.BooleanSupplier never = () -> { throw new AssertionError("the world was read for a target out of the band"); };
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 4.0, 0.0, never), "no raytrace out of the band");
        assertEquals(OptionalDouble.empty(), SummonLeap.autoTravel(LEAP, false, 7.0, 3.0, never), "nor out of the rise");
    }

    @Test
    void theBlockRefusesEachBadNumberByName() {
        assertEquals("leap.distance must be more than 0, was 0.0", message(() -> new SummonDefinition.Leap(0, 0.5, 5, 8, 1.5, 1.5, 60, "v")));
        assertEquals("leap.launch_up must be more than 0, was -0.5", message(() -> new SummonDefinition.Leap(7, -0.5, 5, 8, 1.5, 1.5, 60, "v")));
        assertEquals("leap.cooldown_ticks must be more than 0, was 0", message(() -> new SummonDefinition.Leap(7, 0.5, 5, 8, 1.5, 1.5, 0, "v")));
        assertEquals("leap.auto_min (8.5) must be at most leap.auto_max (8.0)",
                message(() -> new SummonDefinition.Leap(7, 0.5, 8.5, 8, 1.5, 1.5, 60, "v")));
        assertEquals("leap.auto_min - leap.auto_land_short must be more than 0 (an own leap always travels forward), was 0.0",
                message(() -> new SummonDefinition.Leap(7, 0.5, 5, 8, 5, 1.5, 60, "v")));
        assertEquals("leap.auto_max - leap.auto_land_short (7.5) must be at most leap.distance (7.0): an own leap is never longer than his",
                message(() -> new SummonDefinition.Leap(7, 0.5, 5, 9, 1.5, 1.5, 60, "v")));
        assertEquals("leap.visual is required", message(() -> new SummonDefinition.Leap(7, 0.5, 5, 8, 1.5, 1.5, 60, "")));
        new SummonDefinition.Leap(6.5, 0.5, 5, 8, 1.5, 1.5, 60, "v");   // control: auto_max - land_short == distance loads
    }

    private static String message(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    @Test
    void onlyAGuardHasALeap() {
        SummonDefinition wolf = new SummonDefinition("w", "wolf", "n", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.of(LEAP)));
        assertEquals(Optional.of(LEAP), wolf.leap());
        assertEquals(Optional.empty(), new SummonDefinition("w", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100).leap());
        assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), null));
    }

    // ---- L4: the one leap clock per body, and the flight ----

    private static SummonStore.Summon summon(UUID owner, UUID body) {
        SummonDefinition def = new SummonDefinition("bone_whistle_wolf", "wolf", "n", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.of(LEAP)));
        return SummonStore.Summon.cast(owner, "bone_whistle", body, def, 100, "kinetic");
    }

    @Test
    void oneLeapClockPerBody_fromTheLaunch_andTheFlightRunsUntilItLands() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(6, 1), body = new UUID(6, 2);
        store.place(summon(him, body));
        assertEquals(0, store.leapRemaining(body, 100, 60));
        assertFalse(store.inFlight(body));
        assertTrue(store.launched(body, 100));
        assertTrue(store.inFlight(body));
        assertEquals(60, store.leapRemaining(body, 100, 60));
        assertEquals(1, store.leapRemaining(body, 159, 60));
        assertEquals(0, store.leapRemaining(body, 160, 60), "100 + 60");
        store.landed(body);
        assertFalse(store.inFlight(body));
        assertEquals(46, store.leapRemaining(body, 114, 60), "landing does not reset the clock: it runs from the launch");
        assertFalse(store.launched(new UUID(6, 3), 100), "an unowned body keeps no clock");
    }

    @Test
    void theLeapClockAndTheFlightGoWithTheBody_onEveryRemovalPath() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(7, 1);
        UUID a = new UUID(7, 2), b = new UUID(7, 3), c = new UUID(7, 4);
        store.place(summon(him, a));
        store.launched(a, 10);
        store.place(summon(him, b));   // replace
        assertEquals(0, store.leapClocks(), "replace");
        assertEquals(0, store.flightsRunning(), "replace");
        store.launched(b, 20);
        store.remove(b);
        assertEquals(0, store.leapClocks() + store.flightsRunning(), "remove");
        store.place(summon(him, c));
        store.launched(c, 30);
        store.removeAllOf(him);
        assertEquals(0, store.leapClocks() + store.flightsRunning(), "removeAllOf");
        store.place(summon(him, a));
        store.launched(a, 40);
        assertEquals(1, store.leapClocks(), "control");
        assertEquals(1, store.flightsRunning(), "control");
        store.removeAll();
        assertEquals(0, store.leapClocks() + store.flightsRunning(), "removeAll");
    }

    @Test
    void theTraceLinesReadByNamedFields() {
        SummonStore.Summon s = summon(new UUID(8, 1), new UUID(8, 2));
        String head = "owner=00000000-0000-0008-0000-000000000001 weapon=bone_whistle body=00000000-0000-0008-0000-000000000002";
        TraceLines.assertLineThenNoItem("SUMMON leap " + head + " at=1.00 64.00 3.00 ridden=false yaw=-90.00 travel=5.500 ticks=14"
                + " speed=0.3929 tick=500", SummonTrace.leap(s, new Vec3(1, 64, 3), false, -90, 5.5, 14, 5.5 / 14, 500));
        TraceLines.assertLineThenNoItem("SUMMON leap-end " + head + " at=6.50 64.00 3.00 travelled=5.500 reason=landed tick=514",
                SummonTrace.leapEnd(s, new Vec3(6.5, 64, 3), 5.5, SummonLeap.End.LANDED, 514));
    }
}
