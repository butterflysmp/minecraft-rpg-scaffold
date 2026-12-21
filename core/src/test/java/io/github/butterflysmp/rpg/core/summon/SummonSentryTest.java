package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Burst;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.BurstStep;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Candidate;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Change;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Decision;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Held;
import io.github.butterflysmp.rpg.core.summon.SummonSentry.Reason;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SENTRY AS TABLES (the Blaze Lantern brief's M3 to M5; the seat's addendum 1, 2026-12-01). He stands at the origin;
 * the Blaze at B = (0, 1.5, 2) unless a row moves it. Every distance a rule reads is FROM THE BLAZE, except the snap-back
 * and the hover, which are from HIM. Numbers: Ben's (shots 3, every 50, sight 20, prefer 12) and the seat's placeholders
 * (range 24, gap 4, speed 1.2, follow 4, teleport 16), with CC's hover (height 1.5, standoff 2, speed 0.6).
 *
 * <p><b>THE GOAL RUNS ON ALTERNATE TICKS</b> (READ, addendum 1), so the clock rows step the decision every SECOND tick and
 * assert the ticks the rules land on: the sight drop at lastSeen + 22, the shots at +0, +4, +8, the next burst at +50.
 */
class SummonSentryTest {

    static SummonDefinition.Sentry sentry() {
        return new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2.0, 0.6, 16,
                "blaze_lantern_bolt_trail", "blaze_lantern_shot");
    }

    private static final SummonDefinition.Sentry S = sentry();
    private static final Vec3 HIM = Vec3.ZERO;
    private static final Vec3 B = new Vec3(0, 1.5, 2);
    private static final long NOW = 1000;
    private static final UUID A = new UUID(7, 1), C = new UUID(7, 2), D = new UUID(7, 3), E = new UUID(7, 4);

    /** A hostile mob {@code x} blocks east of the Blaze, at its height, alive and in sight. */
    private static Candidate mob(UUID id, double x) {
        return new Candidate(id, Side.MOB, B.add(new Vec3(x, 0, 0)), true, false, true);
    }

    private static Candidate blind(UUID id, double x) {
        return new Candidate(id, Side.MOB, B.add(new Vec3(x, 0, 0)), true, false, false);
    }

    private static Decision decide(Optional<UUID> directed, Optional<Held> held, List<Candidate> cs, long now) {
        return SummonSentry.decide(S, HIM, B, directed, held, cs, now);
    }

    private static Decision decide(Optional<UUID> directed, Optional<Held> held, List<Candidate> cs) {
        return decide(directed, held, cs, NOW);
    }

    // --- ACQUIRE ----------------------------------------------------------------------------------------------------

    @Test
    void nothingHeld_takesTheNearestEligible_notTheFirstListed() {
        Decision d = decide(Optional.empty(), Optional.empty(), List.of(mob(A, 9), mob(C, 5), mob(D, 7)));
        assertEquals(Optional.of(C), d.target());
        assertEquals(Change.ACQUIRED, d.change());
        assertEquals("acquired:nearest", d.reason());
        assertEquals(NOW, d.held().orElseThrow().lastSeen(), "seen now");
        assertFalse(d.held().orElseThrow().directed());
    }

    @Test
    void aTie_goesToTheSmallerId_whateverTheScanOrder() {
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.empty(), List.of(mob(C, 5), mob(A, 5))).target());
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.empty(), List.of(mob(A, 5), mob(C, 5))).target());
    }

    @Test
    void eligibility_eachClauseRefusesAlone() {
        Candidate player = new Candidate(A, Side.PLAYER, B.add(new Vec3(3, 0, 0)), true, false, true);
        Candidate summon = new Candidate(A, Side.SUMMON, B.add(new Vec3(3, 0, 0)), true, false, true);
        Candidate passive = new Candidate(A, Side.MOB, B.add(new Vec3(3, 0, 0)), true, true, true);
        Candidate dead = new Candidate(A, Side.MOB, B.add(new Vec3(3, 0, 0)), false, false, true);
        for (Candidate c : List.of(player, summon, passive, dead, blind(A, 3), mob(A, 24.001))) {
            assertEquals(Optional.empty(), decide(Optional.empty(), Optional.empty(), List.of(c)).target(), c.toString());
        }
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.empty(), List.of(mob(A, 24.0))).target(),
                "24.0 from the Blaze is in range");
    }

    @Test
    void rangeIsMeasuredFromTheBlaze_notFromHim() {
        // 23 from the Blaze, 23.05 from him: in range. Then a Blaze moved away: 25 from it, 3 from him: out of range.
        Candidate c = new Candidate(A, Side.MOB, new Vec3(23, 1.5, 2), true, false, true);
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.empty(), List.of(c)).target());
        Candidate near = new Candidate(A, Side.MOB, new Vec3(-3, 0, 0), true, false, true);
        Decision far = SummonSentry.decide(S, HIM, new Vec3(22, 1.5, 0), Optional.empty(), Optional.empty(),
                List.of(near), NOW);
        assertEquals(Optional.empty(), far.target(), "25 from the Blaze, 3 from him");
    }

    @Test
    void aMobThatIsNotTargetingHim_isStillShot() {
        // The candidate carries no "targets him" at all: a sentry shoots hostile mobs near it (the brief's M3).
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.empty(), List.of(mob(A, 6))).target());
    }

    // --- HOLD -------------------------------------------------------------------------------------------------------

    @Test
    void aHeldTarget_isKept_whenANearerMobBeyondThePreferRadiusAppears() {
        Optional<Held> h = Optional.of(new Held(A, false, NOW - 2));
        Decision d = decide(Optional.empty(), h, List.of(mob(A, 10), mob(C, 4)));
        assertEquals(Optional.of(A), d.target(), "A inside 12: no switch for a nearer mob");
        assertEquals(Change.NONE, d.change());
        assertFalse(d.traced(), "nothing written");
        assertEquals(NOW, d.held().orElseThrow().lastSeen(), "seen again now");
    }

    @Test
    void preferRadius_aHeldMobBeyond12_givesWayToAnEligibleMobInside12_reasonNearer() {
        Optional<Held> h = Optional.of(new Held(A, false, NOW - 2));
        Decision d = decide(Optional.empty(), h, List.of(mob(A, 18), mob(C, 11)));
        assertEquals(Optional.of(C), d.target());
        assertEquals(Change.SWITCHED, d.change());
        assertEquals("switched:nearer", d.reason());
        // The boundaries: held at exactly 12 is NOT beyond; the newcomer at exactly 12 IS inside; 12.001 is not.
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.of(new Held(A, false, NOW - 2)),
                List.of(mob(A, 12), mob(C, 5))).target(), "held at 12.0: kept");
        assertEquals(Optional.of(C), decide(Optional.empty(), Optional.of(new Held(A, false, NOW - 2)),
                List.of(mob(A, 13), mob(C, 12))).target(), "newcomer at 12.0: taken");
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.of(new Held(A, false, NOW - 2)),
                List.of(mob(A, 13), mob(C, 12.001))).target(), "newcomer at 12.001: not");
    }

    @Test
    void preferRadius_aNewcomerOutOfSight_doesNotPull() {
        Decision d = decide(Optional.empty(), Optional.of(new Held(A, false, NOW - 2)), List.of(mob(A, 18), blind(C, 4)));
        assertEquals(Optional.of(A), d.target());
    }

    @Test
    void drops_deadGoneRange_eachWithItsReason_andANewPickInTheSameTick() {
        Optional<Held> h = Optional.of(new Held(A, false, NOW - 2));
        Candidate deadA = new Candidate(A, Side.MOB, B.add(new Vec3(5, 0, 0)), false, false, true);
        assertEquals("dropped:dead,acquired:nearest", decide(Optional.empty(), h, List.of(deadA, mob(C, 9))).reason());
        assertEquals("dropped:gone,acquired:nearest", decide(Optional.empty(), h, List.of(mob(C, 9))).reason());
        Decision range = decide(Optional.empty(), h, List.of(mob(A, 24.001)));
        assertEquals("dropped:range", range.reason());
        assertEquals(Change.DROPPED, range.change());
        assertEquals(Optional.of(Reason.RANGE), range.dropped());
        assertEquals(Optional.of(A), decide(Optional.empty(), h, List.of(mob(A, 24.0))).target(), "24.0 kept");
    }

    // --- SIGHT, ON THE GOAL'S ALTERNATE TICKS (addendum 1) -------------------------------------------------------------

    @Test
    void sight_lastSeenPlus20Held_dropAtLastSeenPlus22_steppedOnAlternateTicks() {
        // Seen at L = 1000 (a goal tick); the wall goes up; the decision is asked at L+2, L+4, ... as the goal runs.
        long seen = 1000;
        Optional<Held> held = Optional.of(new Held(A, false, seen));
        long droppedAt = -1;
        for (long t = seen + 2; t <= seen + 30; t += 2) {
            Decision d = decide(Optional.empty(), held, List.of(blind(A, 6), mob(C, 9)), t);
            if (d.dropped().isPresent()) {
                assertEquals(Optional.of(Reason.SIGHT), d.dropped());
                assertEquals(Optional.of(C), d.target(), "the visible second mob, in the same decision");
                assertEquals("dropped:sight,acquired:nearest", d.reason());
                droppedAt = t;
                break;
            }
            assertEquals(Optional.of(A), d.target(), "held at " + (t - seen));
            assertEquals(seen, d.held().orElseThrow().lastSeen(), "the clock is the tick it was LAST SEEN");
            held = d.held();
        }
        assertEquals(seen + 22, droppedAt, "the first goal tick past 20 unseen");
        // And on the tick boundary itself, decided directly: 20 unseen holds, 21 drops (a per-tick driver would read 21).
        assertEquals(Optional.of(A), decide(Optional.empty(), Optional.of(new Held(A, false, seen)),
                List.of(blind(A, 6)), seen + 20).target());
        assertEquals(Optional.of(Reason.SIGHT), decide(Optional.empty(), Optional.of(new Held(A, false, seen)),
                List.of(blind(A, 6)), seen + 21).dropped());
    }

    @Test
    void sight_aGlimpseRestartsTheClock() {
        Optional<Held> held = Optional.of(new Held(A, false, 1000));
        Decision glimpse = decide(Optional.empty(), held, List.of(mob(A, 6)), 1016);
        assertEquals(1016, glimpse.held().orElseThrow().lastSeen());
        assertEquals(Optional.of(A), decide(Optional.empty(), glimpse.held(), List.of(blind(A, 6)), 1036).target(),
                "20 after the glimpse: held");
    }

    @Test
    void sight_aBodyDroppedForSight_isNotRetaken_untilTheBlazeSeesIt() {
        Decision dropped = decide(Optional.empty(), Optional.of(new Held(A, false, 1000)), List.of(blind(A, 6)), 1022);
        assertEquals(Optional.empty(), dropped.target());
        Decision stillBlind = decide(Optional.empty(), dropped.held(), List.of(blind(A, 6)), 1024);
        assertEquals(Optional.empty(), stillBlind.target(), "unseen: not eligible, by ELIGIBLE's sight clause");
        Decision seen = decide(Optional.empty(), stillBlind.held(), List.of(mob(A, 6)), 1026);
        assertEquals(Optional.of(A), seen.target(), "seen again: taken again");
    }

    // --- HIS ORDER --------------------------------------------------------------------------------------------------

    @Test
    void anOrder_isTakenOverAnythingHeld_andKeptAgainstThePreferRule() {
        Decision d = decide(Optional.of(D), Optional.of(new Held(A, false, NOW - 2)), List.of(mob(A, 5), mob(D, 20)));
        assertEquals(Optional.of(D), d.target());
        assertEquals("switched:directed", d.reason());
        assertTrue(d.held().orElseThrow().directed());
        // Next tick: D (directed) is 20 out, A is 5 in: KEPT (the seat's reading of a directed target).
        Decision next = decide(Optional.of(D), d.held(), List.of(mob(A, 5), mob(D, 20)), NOW + 2);
        assertEquals(Optional.of(D), next.target());
        assertFalse(next.traced());
    }

    @Test
    void anOrder_withNothingHeld_isAcquiredDirected() {
        Decision d = decide(Optional.of(D), Optional.empty(), List.of(mob(A, 5), mob(D, 20)));
        assertEquals("acquired:directed", d.reason());
    }

    @Test
    void anOrder_onTheMobAlreadyHeld_marksItDirected_withNoSwitch() {
        Decision d = decide(Optional.of(A), Optional.of(new Held(A, false, NOW - 2)), List.of(mob(A, 15), mob(C, 5)));
        assertEquals(Optional.of(A), d.target());
        assertEquals(Change.DIRECTED, d.change());
        assertEquals("directed", d.reason());
        assertTrue(d.held().orElseThrow().directed(), "and so kept against C inside 12");
    }

    @Test
    void anOrderItCannotShoot_isDroppedOnce_withItsReason_andWhatIsHeldStays() {
        Candidate cow = new Candidate(D, Side.MOB, B.add(new Vec3(4, 0, 0)), true, true, true);
        Object[][] rows = {
                {List.of(mob(A, 5)), "gone"},
                {List.of(mob(A, 5), new Candidate(D, Side.MOB, B.add(new Vec3(4, 0, 0)), false, false, true)), "dead"},
                {List.of(mob(A, 5), cow), "passive"},
                {List.of(mob(A, 5), new Candidate(D, Side.PLAYER, B.add(new Vec3(4, 0, 0)), true, false, true)), "side"},
                {List.of(mob(A, 5), mob(D, 30)), "range"},
                {List.of(mob(A, 5), blind(D, 4)), "sight"},
        };
        for (Object[] row : rows) {
            @SuppressWarnings("unchecked") List<Candidate> cs = (List<Candidate>) row[0];
            Decision d = decide(Optional.of(D), Optional.of(new Held(A, false, NOW - 2)), cs);
            assertEquals(Optional.of(A), d.target(), "held stays: " + row[1]);
            assertTrue(d.clearDirected(), "the order is forgotten: " + row[1]);
            assertEquals("order_dropped:" + row[1], d.reason());
        }
    }

    @Test
    void aDirectedTargetLostForSight_endsTheOrderToo_andTheNearestIsTaken() {
        Decision d = decide(Optional.of(A), Optional.of(new Held(A, true, 1000)), List.of(blind(A, 18), mob(C, 9)), 1022);
        assertEquals(Optional.of(Reason.SIGHT), d.dropped());
        assertTrue(d.clearDirected());
        assertEquals(Optional.empty(), d.orderDropped(), "the drop says why; no second reason");
        assertEquals("dropped:sight,acquired:nearest", d.reason());
    }

    // --- TELEPORT (M4: target or not) ---------------------------------------------------------------------------------

    @Test
    void teleport_beyond16OfHim_targetOrNot() {
        Vec3 at16 = new Vec3(16, 0, 0), past = new Vec3(16.001, 0, 0);
        assertFalse(SummonSentry.decide(S, HIM, at16, Optional.empty(), Optional.empty(), List.of(), NOW).teleport());
        assertTrue(SummonSentry.decide(S, HIM, past, Optional.empty(), Optional.empty(), List.of(), NOW).teleport());
        Candidate c = new Candidate(A, Side.MOB, new Vec3(20, 0, 0), true, false, true);
        assertTrue(SummonSentry.decide(S, HIM, past, Optional.empty(), Optional.of(new Held(A, false, NOW - 2)),
                List.of(c), NOW).teleport(), "holding a target is no reason to stay away: it never chases");
    }

    // --- THE BURST (M5), ON ALTERNATE TICKS ---------------------------------------------------------------------------

    /** Steps the burst on the goal's alternate ticks from {@code from} to {@code to}, holding A in sight; the shot ticks. */
    private static List<String> fire(long from, long to) {
        List<String> shots = new ArrayList<>();
        Optional<Burst> running = Optional.empty();
        long last = SummonSentry.NEVER;
        for (long t = from; t <= to; t += 2) {
            BurstStep s = SummonSentry.burst(S, running, last, Optional.of(A), true, t);
            final long tick = t;
            s.fire().ifPresent(n -> shots.add(n + "@" + (tick - from)));
            running = s.burst();
            last = s.lastStart();
        }
        return shots;
    }

    @Test
    void burst_shotsAtPlus0Plus4Plus8_nextBurstAtPlus50_steppedOnAlternateTicks() {
        assertEquals(List.of("1@0", "2@4", "3@8", "1@50", "2@54", "3@58", "1@100"), fire(1000, 1100));
    }

    @Test
    void burst_aGapNotOnTheGoalsParity_firesAtTheFirstDecisionPastIt() {
        // An odd gap (5) on alternate ticks: shot 2 due at +5 fires at +6, shot 3 due at +10 at +10. TIME-based, not calls.
        SummonDefinition.Sentry odd = new SummonDefinition.Sentry(3, 50, 5, 20, 12, 24, 1.2, 4, 1.5, 2.0, 0.6, 16, "t", "v");
        List<String> shots = new ArrayList<>();
        Optional<Burst> running = Optional.empty();
        long last = SummonSentry.NEVER;
        for (long t = 1000; t <= 1012; t += 2) {
            BurstStep s = SummonSentry.burst(odd, running, last, Optional.of(A), true, t);
            final long tick = t;
            s.fire().ifPresent(n -> shots.add(n + "@" + (tick - 1000)));
            running = s.burst();
            last = s.lastStart();
        }
        assertEquals(List.of("1@0", "2@6", "3@10"), shots);
    }

    @Test
    void burst_endsWhenTheTargetIsNoLongerHeld_andTheRestAreFiredAtNobody() {
        BurstStep first = SummonSentry.burst(S, Optional.empty(), SummonSentry.NEVER, Optional.of(A), true, 1000);
        assertEquals(Optional.of(1), first.fire());
        BurstStep gone = SummonSentry.burst(S, first.burst(), first.lastStart(), Optional.empty(), false, 1004);
        assertEquals(Optional.empty(), gone.fire(), "no shot at anyone");
        assertEquals(Optional.of(new Burst(A, 1000, 1)), gone.ended());
        assertEquals(Optional.empty(), gone.burst());
        BurstStep switched = SummonSentry.burst(S, first.burst(), first.lastStart(), Optional.of(C), true, 1004);
        assertEquals(Optional.empty(), switched.fire(), "switched: the burst ends, C is not shot by it");
        assertTrue(switched.ended().isPresent());
        // The next burst at C still waits for 50 after the FIRST shot at A.
        assertEquals(Optional.empty(), SummonSentry.burst(S, Optional.empty(), 1000, Optional.of(C), true, 1048).fire());
        assertEquals(Optional.of(1), SummonSentry.burst(S, Optional.empty(), 1000, Optional.of(C), true, 1050).fire());
    }

    @Test
    void burst_doesNotStart_outOfSight_orWithNothingHeld() {
        assertEquals(Optional.empty(), SummonSentry.burst(S, Optional.empty(), SummonSentry.NEVER, Optional.of(A), false,
                1000).fire());
        assertEquals(Optional.empty(), SummonSentry.burst(S, Optional.empty(), SummonSentry.NEVER, Optional.empty(), true,
                1000).fire());
    }

    @Test
    void burst_shotsTwoAndThree_doNotAskForSight() {
        BurstStep first = SummonSentry.burst(S, Optional.empty(), SummonSentry.NEVER, Optional.of(A), true, 1000);
        assertEquals(Optional.of(2), SummonSentry.burst(S, first.burst(), 1000, Optional.of(A), false, 1004).fire());
    }

    // --- THE BOLT AND THE HOVER --------------------------------------------------------------------------------------

    @Test
    void theBoltFliesTwentyTicks_24BlocksAt1Point2_executed() {
        assertEquals(20, S.boltLifetimeTicks());
        // EXECUTED (2026-12-01): 24 / 1.2 is exactly 20.0 in doubles (a prediction that it was 20.000000000000004 was
        // written first and was WRONG). The tolerance in boltLifetimeTicks guards a quotient that is not exact.
        assertEquals(20.0, 24 / 1.2, 0.0);
        assertEquals(10, new SummonDefinition.Sentry(3, 50, 4, 20, 12, 3, 0.3, 4, 1.5, 2, 0.6, 16, "t", "v")
                .boltLifetimeTicks(), "3 / 0.3 = " + (3 / 0.3) + " in doubles: within the tolerance, so 10, not 11");
        assertEquals(21, new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24.5, 1.2, 4, 1.5, 2, 0.6, 16, "t", "v")
                .boltLifetimeTicks(), "a real remainder rounds up");
    }

    @Test
    void hoverPoint_isBesideHim_onTheSideTheBlazeIsAlready_atHoverHeight() {
        assertEquals(new Vec3(0, 1.5, 2), SummonSentry.hoverPoint(S, HIM, new Vec3(0, 3, 9)));
        assertEquals(new Vec3(-2, 1.5, 0), SummonSentry.hoverPoint(S, HIM, new Vec3(-5, 0, 0)));
        assertEquals(new Vec3(2, 1.5, 0), SummonSentry.hoverPoint(S, HIM, new Vec3(0, 7, 0)), "straight above: east");
        assertEquals(Math.hypot(2, 1.5), SummonSentry.distance(HIM, SummonSentry.hoverPoint(S, HIM, B)), 1e-12,
                "2.5 from his feet: inside the follow radius 4");
    }

    @Test
    void hoverVelocity_isCappedAtHoverSpeed_andProportionalNearTheGoal() {
        assertEquals(0.6, SummonSentry.hoverVelocity(S, HIM, new Vec3(0, 1.5, 12)).length(), 1e-12);
        Vec3 near = SummonSentry.hoverVelocity(S, HIM, new Vec3(0, 1.5, 2.8));
        assertEquals(0.4, near.length(), 1e-12, "HOVER_GAIN 0.5 x a gap of 0.8");
        assertEquals(Vec3.ZERO, SummonSentry.hoverVelocity(S, HIM, B), "at its point: still");
    }

    /**
     * BL7's BOUND, EXECUTED, ON THE GATE'S OWN GEOMETRY. The Blaze spawned at its hover point on his LEFT: facing east, 2
     * north, 1.5 up, (0, 1.5, -2). He is moved 8 east, to (8, 0, 0). A decision every 2 ticks sets the hover velocity;
     * between decisions the body flies on at {@code f} of its speed per tick. Vanilla's air friction is NOT read here
     * (INFERRED near 0.91), so the bound is taken at the WORST case, f = 0 (it moves one tick per decision), and the
     * expected case f = 0.91 beside it. The gate reads at {@link #BL7_READ_TICKS}, past the worst case.
     */
    static int ticksToWithinFollow(double friction) {
        Vec3 him = new Vec3(8, 0, 0);
        Vec3 at = new Vec3(0, 1.5, -2);
        Vec3 v = Vec3.ZERO;
        for (int t = 0; t < 400; t++) {
            if (SummonSentry.distance(at, him) <= S.followRadius()) return t;
            if (t % 2 == 0) v = SummonSentry.hoverVelocity(S, him, at); else v = v.scale(friction);
            at = at.add(v);
        }
        return -1;
    }

    static final int BL7_READ_TICKS = 30;

    @Test
    void bl7_theFollowBound_executedAtWorstAndExpectedFriction() {
        int worst = ticksToWithinFollow(0.0);
        int expected = ticksToWithinFollow(0.91);
        // EXECUTED on the gate's geometry (2026-12-01). The first draft's geometry (a Blaze 2 WEST) gave 21 and 11, and a
        // prediction of 19 written before that run was wrong; these are read off this run, not predicted.
        assertEquals(15, worst, "the worst case, every second tick still");
        assertEquals(8, expected, "air friction 0.91 (INFERRED)");
        // The move can land up to 2 ticks before the goal's first tick after it (the goal runs on alternate ticks).
        assertTrue(worst + 2 < BL7_READ_TICKS, "the gate's read comes after the worst case and the goal's phase");
    }

    // --- THE DEFINITION -----------------------------------------------------------------------------------------------

    @Test
    void theSentryRefusesAnInconsistentFile_eachByName() {
        Object[][] bad = {
                {new SummonDefinition.Sentry(3, 8, 4, 20, 12, 24, 1.2, 4, 1.5, 2, 0.6, 16, "t", "v"), "does not end before"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 25, 24, 1.2, 4, 1.5, 2, 0.6, 16, "t", "v"), "prefer_radius"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 3.5, 2, 0.6, 16, "t", "v"), "hover point"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2, 0.6, 4, "t", "v"), "teleport_back"},
                {new SummonDefinition.Sentry(0, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2, 0.6, 16, "t", "v"), "burst_shots"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 0, 4, 1.5, 2, 0.6, 16, "t", "v"), "bolt_speed"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2, 0.6, 16, " ", "v"), "bolt_trail"},
                {new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.2, 4, 1.5, 2, 0.6, 16, "t", null), "shot_visual"},
        };
        for (Object[] row : bad) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> new SummonDefinition("b",
                    "blaze", "n", 160, 30, OptionalDouble.of(0.5), (SummonDefinition.Kind) row[0]));
            assertTrue(ex.getMessage().contains((String) row[1]), ex.getMessage());
        }
    }

    @Test
    void aSentryHasNoGuardNumbers_andAGuardNoSentryNumbers_eachSaidByName() {
        SummonDefinition blaze = new SummonDefinition("b", "blaze", "n", 160, 30, OptionalDouble.of(0.5), S);
        assertTrue(assertThrows(IllegalStateException.class, blaze::guardRadius).getMessage().contains("not a guard"));
        SummonDefinition wolf = new SummonDefinition("w", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100);
        assertTrue(assertThrows(IllegalStateException.class, wolf::sentry).getMessage().contains("not a sentry"));
        assertEquals(OptionalDouble.empty(), wolf.scale(), "the wolf's constructor: no scale");
        assertEquals(8, wolf.guardRadius(), "and its numbers read as before");
        assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition("b", "blaze", "n", 160, 30, OptionalDouble.of(0), S), "scale 0 refused");
    }

    @Test
    void theSentryTraceLine_namesEveryField() {
        SummonStore.Summon s = new SummonStore.Summon(new UUID(1, 1), "blaze_lantern", new UUID(1, 2), "b", 100, 160, 30,
                30, "fire");
        Decision d = decide(Optional.empty(), Optional.of(new Held(A, false, NOW - 2)), List.of(mob(A, 18), mob(C, 11)));
        String line = SummonTrace.sentry(s, B, d, OptionalDouble.of(11), 1234);
        TraceLines.assertLineThenNoItem("SUMMON sentry owner=00000000-0000-0001-0000-000000000001 weapon=blaze_lantern"
                + " body=00000000-0000-0001-0000-000000000002 at=0.00 1.50 2.00 target=" + C + " directed=false"
                + " dist=11.000 dropped=- order_dropped=- last_seen=1000 dropped_seen=- reason=switched:nearer tick=1234",
                line);
        Decision sight = decide(Optional.empty(), Optional.of(new Held(A, false, 1000)), List.of(blind(A, 6)), 1022);
        assertTrue(SummonTrace.sentry(s, B, sight, OptionalDouble.empty(), 1022)
                // SUMMON COPIES (2026-12-20, C5): the line now ends with the item token, after every older field.
                .endsWith(" dist=- dropped=sight order_dropped=- last_seen=- dropped_seen=1000 reason=dropped:sight tick=1022"
                        + " item=-"),
                "BL5's witness: tick - dropped_seen = 22");
    }

    @Test
    void droppedSeen_isTheLetGoTargetsLastSight_andEmptyWhenNothingIsLetGo() {
        Decision kept = decide(Optional.empty(), Optional.of(new Held(A, false, 1000)), List.of(blind(A, 6)), 1020);
        assertEquals(java.util.OptionalLong.empty(), kept.droppedSeen());
        Decision dropped = decide(Optional.empty(), Optional.of(new Held(A, false, 1000)), List.of(blind(A, 6)), 1022);
        assertEquals(java.util.OptionalLong.of(1000), dropped.droppedSeen());
        Decision dead = decide(Optional.empty(), Optional.of(new Held(A, false, 996)),
                List.of(new Candidate(A, Side.MOB, B.add(new Vec3(5, 0, 0)), false, false, true)), 1000);
        assertEquals(java.util.OptionalLong.of(996), dead.droppedSeen(), "any drop, not only sight");
    }
}
