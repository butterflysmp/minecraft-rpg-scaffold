package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Scorch's store on a clock: the burn pool (Ben, 2026-12-20; the seat's R1 to R3) as the scheduler actually runs it.
 *
 * <p>REWRITTEN 2026-12-20 FOR THE BURN POOL. The rows about the 5%-of-max rate, the cap and the stack gate were deleted
 * with that rule (they are listed by name in the piece's report: {@code stacksDoNOTScaleTheDamage},
 * {@code theCapBINDSOnAHighMaxPoolAndTheTotalIsSixTimesIt}, {@code theMaxIsREADFreshEachTickSoAMidBurnMaxChangeIsHonoured},
 * {@code aNewApplierTakesTheCreditButNeverLowersTheCap}, {@code aHitTooSmallToBuyAStackScorchesNothing}). The clock rows,
 * the refresh-does-not-restart row, the lifecycle rows and the depth rows are kept, on the new signature, with their
 * account; the pool rows below replace what the deleted ones covered.
 *
 * <p>Two rows exist because nothing else in the project could catch what they catch, and both are TOTAL silent
 * failures rather than wrong numbers: {@link #reApplyingFasterThanThePeriodStillTicks} (restart the task on refresh and
 * a weapon hitting every 15 ticks re-phases the clock forever) and {@link #theSixSecondStatusLivesEXACTLYSixSeconds}.
 *
 * Each test names the mutation it forces red.
 */
class ScorchStatusTest {

    private static final double EPS = 1e-9;
    private static final double SHARE = 0.30;
    private static final int SIX = BurnPool.ticksFor(Scorch.DEFAULT_DURATION_TICKS, Scorch.PERIOD_TICKS);

    private static FakeScorchSink sink(FakeTickTarget clock) {
        return new FakeScorchSink(clock, 100.0);
    }

    /** A plain fire hit that DEALT {@code dealt}: 30% of it into the pool, six ticks. */
    private static boolean hit(ScorchStatus s, UUID id, FakeTickTarget clock, FakeScorchSink sink, double dealt,
                               UUID applier, int depth) {
        return s.apply(id, clock, sink, dealt, SHARE, SIX, applier, "fire", depth, HitAccrual.weapon());
    }

    // --- The clock ----------------------------------------------------------------------------

    @Test
    void theFirstBurnLandsONEPERIODInBecauseTheCLOCKIsTheOnlyThingThatBurns() {
        // Ben, 2026-12-20: "first tick 1 second after the hit". The clock is the only thing that burns; nothing burns on
        // application (the inline burn was deleted long before the pool; its history is in DotStatus's javadoc).
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);

        hit(scorch, UUID.randomUUID(), clock, sink, 60, UUID.randomUUID(), 0);

        assertEquals(0, sink.count(), "nothing burns on application -- the clock has not moved");
        clock.advance(20);
        assertEquals(1, sink.count(), "the first burn is the clock's first edge");
        assertEquals(20L, sink.burns.get(0).atTick(), "at t=20, not t=0");
        // Mutation: burn inline in apply() -> count 1 before the advance -> reddens.
    }

    @Test
    void aOneTickWindowStillBurnsOnceRatherThanVanishing() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        scorch.apply(id, clock, sink, 60, SHARE, BurnPool.ticksFor(1, Scorch.PERIOD_TICKS), UUID.randomUUID(), "fire", 0,
                HitAccrual.weapon());
        clock.advance(400);

        assertEquals(1, sink.count(), "a one-tick scorch burns once, not never");
        assertEquals(18.0, sink.burns.get(0).amount(), EPS, "and pays its WHOLE pool on that one tick");
        assertFalse(scorch.isScorched(id), "then it is gone");
    }

    @Test
    void burnsLandEveryTwentyTicksAndNotFaster() {
        // SCORCH MUST OWN AN EXPLICIT 20-TICK SCHEDULE (NEXT.md:833).
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);

        hit(scorch, UUID.randomUUID(), clock, sink, 60, UUID.randomUUID(), 0);
        clock.advance(60);

        assertEquals(List.of(20L, 40L, 60L), sink.burns.stream().map(FakeScorchSink.Burn::atTick).toList());
        // Mutation: start the task at period 1 -> 60 burns -> reddens.
    }

    @Test
    void theSixSecondStatusLivesEXACTLYSixSeconds() {
        // MEASURED by printing it: burns at [20, 40, 60, 80, 100, 120], and the status ends at t=120.
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);

        clock.advance(100);
        assertEquals(5, sink.count(), "five burns have landed by t=100");
        assertTrue(scorch.isScorched(id), "and the status is still running -- its last second is owed");

        clock.advance(20);
        assertEquals(6, sink.count(), "the SIXTH burn lands at t=120, the final period");
        assertEquals(120L, sink.lastBurnTick());
        assertFalse(scorch.isScorched(id), "and the status expires on that same tick -- 6.0s exactly");
        assertEquals(0, clock.pending(), "no re-armed tick left holding the clock");
        assertEquals(0, scorch.trackedVictims(), "and onStop cleared the map entry");
    }

    // --- THE POOL (R1, R2) -----------------------------------------------------------------------

    @Test
    void oneSixtyHitPaysEighteenInSixEqualTicksAndTheLastEmptiesIt() {
        // Ben's numbers: 30% of a 60 hit is 18, paid 18/6, 15/5, 12/4, 9/3, 6/2, 3/1 = 3 a second.
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        assertEquals(18.0, scorch.pool(id), EPS, "30% of what the hit DEALT");
        assertEquals(6, scorch.ticksLeft(id));
        clock.advance(400);

        assertEquals(6, sink.count());
        for (FakeScorchSink.Burn b : sink.burns) assertEquals(3.0, b.amount(), EPS, "pool / seconds remaining");
        assertEquals(18.0, sink.totalDealt(), EPS, "the burn pays exactly what went in");
        // Mutation: share 0.5 -> 30 and 5 a tick, red. Mutation: divide by the STARTING count -> the later ticks
        // shrink, red. Mutation: the last tick leaves a remainder -> the total is short, red.
    }

    @Test
    void theBurnDoesNotDependOnTheVictimsHealth() {
        // The 5%-of-max rule is gone (Ben: "Remove the 5%-of-max-health rule"): a 100-max and a 5000-max body burn
        // alike for the same hit. REPLACES theCapBINDSOnAHighMaxPool... and theMaxIsREADFreshEachTick...
        var clock = new FakeTickTarget();
        var small = new FakeScorchSink(clock, 100.0);
        var big = new FakeScorchSink(clock, 5000.0);
        var a = new ScorchStatus();
        var b = new ScorchStatus();
        hit(a, UUID.randomUUID(), clock, small, 60, UUID.randomUUID(), 0);
        hit(b, UUID.randomUUID(), clock, big, 60, UUID.randomUUID(), 0);
        clock.advance(400);
        assertEquals(small.totalDealt(), big.totalDealt(), 0.0);
        assertEquals(18.0, big.totalDealt(), EPS);
    }

    @Test
    void aHitThatDealtNothingScorchesNothingAndRefreshesNothing() {
        // REPLACES aHitTooSmallToBuyAStackScorchesNothing: the stack gate is gone; a hit that dealt 0 adds 0.
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        assertFalse(hit(scorch, id, clock, sink, 0, UUID.randomUUID(), 0));
        assertFalse(scorch.isScorched(id), "nothing added starts nothing");
        assertEquals(0, clock.pending(), "and leaves no task running");

        UUID first = UUID.randomUUID();
        hit(scorch, id, clock, sink, 60, first, 0);
        clock.advance(40);
        assertFalse(hit(scorch, id, clock, sink, 0, UUID.randomUUID(), 0));
        assertEquals(4, scorch.ticksLeft(id), "a zero hit does not reset the window");
        assertEquals(first, scorch.applier(id), "nor take the credit");
    }

    // --- R3: a re-hit ----------------------------------------------------------------------------

    @Test
    void aReHitAddsToThePoolAndSetsTheWindowBackToSix() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);   // 18 in
        clock.advance(40);                                         // 3 + 3 paid
        assertEquals(12.0, scorch.pool(id), EPS);
        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);   // 18 more
        assertEquals(30.0, scorch.pool(id), EPS, "added to what was left");
        assertEquals(6, scorch.ticksLeft(id), "and six ticks again");
        clock.advance(400);
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L, 120L, 140L, 160L),
                sink.burns.stream().map(FakeScorchSink.Burn::atTick).toList(), "two ticks, then six more");
        for (int i = 2; i < 8; i++) assertEquals(5.0, sink.burns.get(i).amount(), EPS, "30 over six");
        assertEquals(36.0, sink.totalDealt(), EPS, "every point added is paid, once");
        // Mutation: a re-hit that does not reset ticksLeft -> four ticks of 7.5, red.
    }

    @Test
    void reApplyingFasterThanThePeriodStillTicks() {
        // THE TOTAL SILENT FAILURE. Restarting the task on refresh re-phases the 20-tick clock, so a weapon hitting
        // every 15 ticks resets it forever and NO DAMAGE IS EVER DEALT.
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();
        UUID applier = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, applier, 0);
        for (int i = 0; i < 6; i++) {           // re-apply every 15 ticks, six times
            clock.advance(15);
            hit(scorch, id, clock, sink, 60, applier, 0);
        }
        assertEquals(List.of(20L, 40L, 60L, 80L),
                sink.burns.stream().map(FakeScorchSink.Burn::atTick).toList(),
                "the task keeps its own phase across refreshes");
        // MUTATION: cancel and restart the task inside apply()'s refresh arm -> the 20-tick clock never lands.
    }

    @Test
    void aRefreshDoesNotDealAnUNSCHEDULEDBurn() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        clock.advance(10);                                   // mid-period: nothing is due here
        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        clock.advance(400);

        assertTrue(sink.burns.stream().noneMatch(b -> b.atTick() == 10L), "the re-application burned on its own");
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L, 120L),
                sink.burns.stream().map(FakeScorchSink.Burn::atTick).toList(),
                "the re-hit at t=10 reset the window to six ticks from its own phase, and dealt nothing itself");
        assertEquals(36.0, sink.totalDealt(), EPS, "both hits' 18, paid on the clock");
    }

    @Test
    void aNewApplierTakesTheCredit() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, first, 0);
        clock.advance(20);
        assertEquals(first, sink.burns.get(0).applierId());
        hit(scorch, id, clock, sink, 10, second, 0);
        assertEquals(second, scorch.applier(id), "which is what Ignite will credit");
        clock.advance(20);
        assertEquals(second, sink.burns.get(1).applierId(), "the credit is the newest applier's, on the clock");
    }

    // --- Lifecycle ----------------------------------------------------------------------------

    @Test
    void whenTheVictimDiesTheTaskStopsWithoutTouchingIt() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        int burnsBeforeDeath = sink.count();
        clock.active = false;
        clock.advance(100);

        assertEquals(burnsBeforeDeath, sink.count(), "no burn was dealt to a dead victim");
        assertFalse(scorch.isScorched(id));
        assertEquals(0.0, scorch.pool(id), 0.0, "and its pool reads empty");
        assertEquals(0, scorch.trackedVictims());
    }

    @Test
    void forgetDropsAScorchAndItsPoolOutrightAndStopsItsTask() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        int burnsBeforeForget = sink.count();
        scorch.forget(id);
        clock.advance(200);

        assertFalse(scorch.isScorched(id), "forgotten");
        assertEquals(0.0, scorch.pool(id), 0.0, "pool and all");
        assertEquals(0, scorch.trackedVictims());
        assertEquals(burnsBeforeForget, sink.count(), "and it burns no more after being forgotten");

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        assertEquals(18.0, scorch.pool(id), EPS, "a later hit starts a FRESH pool, nothing carried over");
    }

    @Test
    void depthIsDEEPESTWinsWhileTheApplierIsNEWESTWins() {
        // THE ONE FIELD THAT IS NOT NEWEST-WINS, AND THE CHAIN LIMIT DEPENDS ON IT (see ScorchStatus.apply).
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, first, 3);
        hit(scorch, id, clock, sink, 20, second, 2);   // LATER, but SHALLOWER

        assertEquals(3, scorch.depth(id), "max, not overwrite");
        assertEquals(second, scorch.applier(id), "while CREDIT is newest-wins, in the same call");
    }

    @Test
    void aDeeperBlastStillRaisesTheDepth() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 1);
        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 3);
        assertEquals(3, scorch.depth(id));
    }

    @Test
    void depthIsZeroForAWeaponOrDevApplicationAndForAnUnknownId() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        assertEquals(0, scorch.depth(id));
        assertEquals(0, scorch.depth(UUID.randomUUID()));
    }

    @Test
    void forgettingTwiceIsANoOp() {
        // IGNITE'S ONCE-NESS GUARD RESTS ON THIS: onEntityDeath forgets, then onEntityRemove forgets again.
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = sink(clock);
        UUID id = UUID.randomUUID();

        hit(scorch, id, clock, sink, 60, UUID.randomUUID(), 0);
        scorch.forget(id);
        int burnsAfterFirstForget = sink.count();
        scorch.forget(id);

        assertFalse(scorch.isScorched(id));
        assertEquals(0, scorch.trackedVictims());
        clock.advance(200);
        assertEquals(burnsAfterFirstForget, sink.count());
        scorch.forget(UUID.randomUUID());
        assertEquals(0, scorch.trackedVictims(), "forgetting an unknown id is harmless too");
    }

    @Test
    void twoVictimsBurnIndependently() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var a = sink(clock);
        var b = sink(clock);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        hit(scorch, first, clock, a, 60, UUID.randomUUID(), 0);
        scorch.apply(second, clock, b, 10, SHARE, 2, UUID.randomUUID(), "fire", 0, HitAccrual.weapon());

        assertEquals(2, scorch.trackedVictims());
        clock.advance(60);
        assertTrue(scorch.isScorched(first), "the six-tick burn is still going");
        assertFalse(scorch.isScorched(second), "the two-tick one ended on its own schedule");
        assertEquals(1, scorch.trackedVictims());
        assertEquals(1.5, b.burns.get(0).amount(), EPS, "3 over two");
    }

    // --- R6's hold ----------------------------------------------------------------------------------

    @Test
    void aHoldIsTakenOnceAndTheMarkClearsWithIt() {
        var scorch = new ScorchStatus();
        UUID id = UUID.randomUUID();
        assertFalse(scorch.inFireBlow(id));
        scorch.fireBlowStarted(id);
        assertTrue(scorch.inFireBlow(id));
        var held = new ScorchStatus.Held(UUID.randomUUID(), 2, 10, 7.5);
        scorch.hold(id, held);
        assertEquals(held, scorch.fireBlowEnded(id), "the fire hit takes what the death handler held");
        assertFalse(scorch.inFireBlow(id), "and the mark is gone");
        scorch.fireBlowStarted(id);
        assertNull(scorch.fireBlowEnded(id), "a hit whose victim did not die takes nothing: one death, one blast");
    }
}
