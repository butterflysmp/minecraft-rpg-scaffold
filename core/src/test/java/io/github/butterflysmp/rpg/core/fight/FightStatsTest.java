package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE DRAGON FIGHT'S TALLY (update 8, 2026-12-23; the seat's S1 to S6), executed: who has a row, what a hit counts for,
 * who a kill is credited to, and that nothing moves once the end has been told.
 */
class FightStatsTest {

    private static final UUID ANN = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID MOB = new UUID(9, 1);
    private static final UUID DRAGON = new UUID(9, 2);

    private static FightStats.Row row(FightStats s, UUID id) {
        return s.rows().stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
    }

    /** S1: an entrant has a row of zeros at once, in entry order; a second entry keeps the row he had. */
    @Test
    void everyEntrantHasARowOfZerosFromTheMomentHeEnters_inEntryOrder() {
        FightStats s = new FightStats();
        s.entered(BOB, "Bob");
        s.entered(ANN, "Ann");
        assertEquals(List.of(new FightStats.Row(BOB, "Bob", 0.0, 0, 0, 0), new FightStats.Row(ANN, "Ann", 0.0, 0, 0, 0)),
                s.rows());
        s.down(BOB, "Bob");
        s.entered(BOB, "Bob"); // he left and came back: the same row
        assertEquals(List.of(new FightStats.Row(BOB, "Bob", 0.0, 0, 1, 0), new FightStats.Row(ANN, "Ann", 0.0, 0, 0, 0)),
                s.rows());
    }

    /** S1: with no entrant list (the ordinary-world fixture) a row begins at the first credit, and not before. */
    @Test
    void aPlayerWhoNeverEnteredGetsARowAtHisFirstCredit() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 0.0, 100.0, 100.0, false);
        assertEquals(List.of(), s.rows(), "a hit that landed nothing is no credit");
        assertFalse(s.knows(ANN));
        s.hit(MOB, ANN, "Ann", 5.0, 95.0, 100.0, false);
        assertEquals(List.of(new FightStats.Row(ANN, "Ann", 5.0, 0, 0, 0)), s.rows());
        assertTrue(s.knows(ANN));
    }

    /** S2: what landed adds up; a hit nobody dealt is counted for nobody and makes no row. */
    @Test
    void damageAddsUpForItsDealer_andAHitWithNoPlayerBehindItCountsForNobody() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 10.25, 89.75, 100.0, false);
        s.hit(DRAGON, ANN, "Ann", 20.5, 979.5, 1000.0, false);
        s.hit(MOB, BOB, "Bob", 9.75, 80.0, 100.0, false);
        s.hit(MOB, null, null, 30.0, 50.0, 100.0, false);
        assertEquals(30.75, row(s, ANN).damage());
        assertEquals(9.75, row(s, BOB).damage());
        assertEquals(2, s.rows().size());
    }

    /** S2, overkill: the killing hit counts for the health that was left, whatever its own size. */
    @Test
    void theKillingHitCountsForNoMoreThanTheHealthThatWasLeft() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 70.0, 30.0, 100.0, false);
        s.hit(MOB, BOB, "Bob", 500.0, 0.0, 100.0, true);
        assertEquals(70.0, row(s, ANN).damage());
        assertEquals(30.0, row(s, BOB).damage(), "30 were left, not 500");
    }

    /** S2, overkill: one hit on a body never touched before: it was at its maximum (every body is seeded full). */
    @Test
    void oneHitThatKillsAFreshBodyCountsForItsMaximum() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 5000.0, 0.0, 100.0, true);
        assertEquals(100.0, row(s, ANN).damage());
    }

    /** S2, overkill: a heal, or a growth, between two hits moves the health the last one can take. */
    @Test
    void aHealBetweenHitsMovesWhatTheKillingHitCanCount() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 70.0, 30.0, 100.0, false);
        s.health(MOB, 55.0);
        s.hit(MOB, ANN, "Ann", 500.0, 0.0, 100.0, true);
        assertEquals(125.0, row(s, ANN).damage(), "70, then the 55 it had been healed to");
    }

    /** S2: a hit on a body already at zero (a corpse) counts for nothing, and makes no row. */
    @Test
    void aHitOnABodyAlreadyAtZeroCountsForNothing() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 500.0, 0.0, 100.0, true);
        s.hit(MOB, BOB, "Bob", 40.0, 0.0, 100.0, false);
        assertEquals(100.0, row(s, ANN).damage());
        assertFalse(s.knows(BOB));
    }

    /** S3: the kill is the dealer's of the hit that took it to zero, not whoever the fallback names. */
    @Test
    void theKillIsTheDealersOfTheHitThatTookItToZero() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 70.0, 30.0, 100.0, false);
        s.hit(MOB, BOB, "Bob", 30.0, 0.0, 100.0, true);
        assertEquals(0, row(s, BOB).kills(), "not before it dies");
        s.died(MOB, ANN, "Ann");
        assertEquals(1, row(s, BOB).kills());
        assertEquals(0, row(s, ANN).kills());
    }

    /** S3: taken to zero by nobody (the dragon itself, a fall): no kill, though the fallback names a player. */
    @Test
    void aBodyTakenToZeroByNoPlayerIsNobodysKill() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 70.0, 30.0, 100.0, false);
        s.hit(MOB, null, null, 30.0, 0.0, 100.0, true);
        s.died(MOB, ANN, "Ann");
        assertEquals(0, row(s, ANN).kills());
    }

    /** A1.4: taken to zero by Ann, it lives again (a heal), then dies with no new zeroing hit: the fallback's kill. */
    @Test
    void aBodyThatLivesAgainIsNoLongerTheKillOfHimWhoTookItToZero() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 100.0, 0.0, 100.0, true);
        s.health(MOB, 40.0);
        s.died(MOB, BOB, "Bob");
        assertEquals(0, row(s, ANN).kills());
        assertEquals(1, row(s, BOB).kills());
    }

    /** A1.4: it lives again and Bob then takes it to zero: Bob's kill, whatever the fallback says. */
    @Test
    void aBodyThatLivesAgainIsTheKillOfHimWhoNextTakesItToZero() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 100.0, 0.0, 100.0, true);
        s.health(MOB, 40.0);
        s.hit(MOB, BOB, "Bob", 60.0, 0.0, 100.0, true);
        s.died(MOB, ANN, "Ann");
        assertEquals(0, row(s, ANN).kills());
        assertEquals(1, row(s, BOB).kills());
        assertEquals(40.0, row(s, BOB).damage(), "and he took the 40 it had been healed to");
    }

    /** S3, the fallback: a death no zeroing hit was seen for (the void, /kill) is the fallback's, or nobody's. */
    @Test
    void aDeathWithNoZeroingHitSeenGoesToTheFallback() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 70.0, 30.0, 100.0, false);
        s.died(MOB, BOB, "Bob");
        assertEquals(1, row(s, BOB).kills());
        s.died(DRAGON, null, null);
        assertEquals(0, row(s, ANN).kills());
        assertEquals(2, s.rows().size());
    }

    /** S3: one body is one kill at most, however often its death is delivered. */
    @Test
    void oneBodyIsOneKillAtMost() {
        FightStats s = new FightStats();
        s.hit(MOB, ANN, "Ann", 100.0, 0.0, 100.0, true);
        s.died(MOB, null, null);
        s.died(MOB, null, null);
        s.died(MOB, BOB, "Bob");
        assertEquals(1, row(s, ANN).kills());
        assertFalse(s.knows(BOB));
    }

    /** S4 and S5: a down is his death, a revive is the reviver's; the revived player's own row does not change. */
    @Test
    void downsAndRevivesAreCountedForWhoWentDownAndWhoRevived() {
        FightStats s = new FightStats();
        s.entered(ANN, "Ann");
        s.entered(BOB, "Bob");
        s.down(ANN, "Ann");
        s.revived(BOB, "Bob");
        s.down(ANN, "Ann");
        assertEquals(new FightStats.Row(ANN, "Ann", 0.0, 0, 2, 0), row(s, ANN));
        assertEquals(new FightStats.Row(BOB, "Bob", 0.0, 0, 0, 1), row(s, BOB));
    }

    /** S2 and S7: once the end has been told nothing moves, and the time stands at that tick. */
    @Test
    void nothingMovesOnceTheEndHasBeenTold() {
        FightStats s = new FightStats();
        s.entered(ANN, "Ann");
        s.hit(MOB, ANN, "Ann", 10.0, 90.0, 100.0, false);
        assertFalse(s.closed());
        assertEquals(400, s.ticks(400), "open: the clock's own tick");
        s.close(400);
        assertTrue(s.closed());
        List<FightStats.Row> told = s.rows();
        s.entered(BOB, "Bob");
        s.hit(MOB, ANN, "Ann", 90.0, 0.0, 100.0, true);
        s.died(MOB, ANN, "Ann");
        s.down(ANN, "Ann");
        s.revived(ANN, "Ann");
        s.close(900);
        assertEquals(told, s.rows());
        assertEquals(400, s.ticks(900), "closed: the tick it was told on");
    }
}
