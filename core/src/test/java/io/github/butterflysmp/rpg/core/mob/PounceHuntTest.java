package io.github.butterflysmp.rpg.core.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SKREEL PAIR'S HUNT (update 7, the seat's ruling R1, 2026-12-21): the mount walks toward the fight's hunt target
 * ONLY when the cycle's own answer is STAND because it chose nobody inside its acquire range, the mount can act, and
 * the hunt target is live. Every other answer is the cycle's, unchanged.
 */
class PounceHuntTest {

    @Test
    void onlyStandWithNobodyChosenIsReplaced() {
        for (PounceCycle.Step s : PounceCycle.Step.values()) {
            boolean expected = s == PounceCycle.Step.STAND;
            assertEquals(expected, PounceHunt.walks(s, false, true, true), s.name());
        }
    }

    @Test
    void aStandWithATargetChosenIsTheCyclesOwn() {
        // STAND also means "in the band, ready": the pair holds still for its wind-up. Never replaced.
        for (PounceCycle.Step s : PounceCycle.Step.values()) assertFalse(PounceHunt.walks(s, true, true, true), s.name());
    }

    @Test
    void aMountThatCannotActNeverWalks() {
        // STAND also means "no AI" (a frozen mount): it stays frozen.
        for (PounceCycle.Step s : PounceCycle.Step.values()) assertFalse(PounceHunt.walks(s, false, false, true), s.name());
    }

    @Test
    void withNoLiveHuntTargetNothingIsEverReplaced() {
        // A pair outside any fight never has a hunt target: every answer is the cycle's, exactly as before.
        for (PounceCycle.Step s : PounceCycle.Step.values()) {
            for (boolean chose : new boolean[] {false, true}) {
                for (boolean canAct : new boolean[] {false, true}) {
                    assertFalse(PounceHunt.walks(s, chose, canAct, false), s + " " + chose + " " + canAct);
                }
            }
        }
    }

    @Test
    void theStepsAreTheOnesThisTableWasWrittenFor() {
        // A new Step must be decided here, not inherited: the table above covers these eight.
        assertEquals(8, PounceCycle.Step.values().length);
        assertTrue(PounceHunt.walks(PounceCycle.Step.valueOf("STAND"), false, true, true));
    }
}
