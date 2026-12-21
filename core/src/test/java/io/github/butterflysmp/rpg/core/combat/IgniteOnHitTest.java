package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import static io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.FRESH;
import static io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.HELD;
import static io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.NONE;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * WHAT A HIT IGNITES (R6 and the seat's A1, 2026-12-20): ONE DEATH, ONE BLAST. The adapter performs this decision after
 * its store call; here it is executed over every combination that matters.
 *
 * <p>Inputs, in order: aliveBefore, wasScorched, heldPresent, fireBlow, dealt, newCurrent.
 */
class IgniteOnHitTest {

    @Test
    void aScorchedMobThatDiedInsideThisFireHitIsHELD() {
        // wasScorched is true (read before the hit) and the listener held the death for this hit.
        assertEquals(HELD, Ignite.onHit(true, true, true, true, 30, 0));
    }

    @Test
    void anUnscorchedMobThisFireHitKilledIsFRESH() {
        assertEquals(FRESH, Ignite.onHit(true, false, false, true, 30, 0));
        assertEquals(FRESH, Ignite.onHit(true, false, false, true, 30, -5), "overkill: newCurrent below 0 still kills");
    }

    /**
     * THE CORPSE (A1): a body that died earlier this tick still has its health entry, at 0, until its removal. A second
     * fire hit on it reads dealt > 0 and newCurrent 0, exactly like a kill, and its scorch was already forgotten, so
     * without aliveBefore it would price a SECOND blast at the floor. Mutation: drop aliveBefore -> FRESH, reddens.
     */
    @Test
    void aFireHitOnACorpseIgnitesNothing() {
        assertEquals(NONE, Ignite.onHit(false, false, false, true, 30, 0));
        assertEquals(NONE, Ignite.onHit(false, true, false, true, 30, 0), "wherever its scorch went");
        assertEquals(NONE, Ignite.onHit(false, false, true, true, 30, 0), "and even a hold is not this hit's");
    }

    @Test
    void aScorchedMobWhoseDeathTheListenerOwnedIsNONE() {
        // Scorched before the hit, killed, but no hold: the death was not this hit's to price (a non-fire hit's mark is
        // never set, so in play this arises when the listener blasted on its own path).
        assertEquals(NONE, Ignite.onHit(true, true, false, true, 30, 0));
    }

    @Test
    void aHitThatDidNotKillIsNONE() {
        assertEquals(NONE, Ignite.onHit(true, false, false, true, 30, 70));
        assertEquals(NONE, Ignite.onHit(true, true, false, true, 30, 70));
    }

    @Test
    void aHitThatDealtNothingIsNONE() {
        // dealt 0 with newCurrent 0 is "there was nothing there", not "killed it" (DamageOutcome's known limitation).
        assertEquals(NONE, Ignite.onHit(true, false, false, true, 0, 0));
    }

    @Test
    void aNonFireHitIsNONEWhateverElse() {
        assertEquals(NONE, Ignite.onHit(true, false, false, false, 30, 0), "a kinetic kill of an unscorched mob");
        assertEquals(NONE, Ignite.onHit(true, true, true, false, 30, 0), "no mark is set without fire, so no hold is its");
    }

    /** Mutation: swap HELD and FRESH in onHit -> the first two rows above redden; this row pins them apart directly. */
    @Test
    void heldAndFreshAreDifferentAnswers() {
        assertEquals(HELD, Ignite.onHit(true, false, true, true, 30, 0), "a hold wins: the pool the listener captured");
        assertEquals(FRESH, Ignite.onHit(true, false, false, true, 30, 0));
    }
}
