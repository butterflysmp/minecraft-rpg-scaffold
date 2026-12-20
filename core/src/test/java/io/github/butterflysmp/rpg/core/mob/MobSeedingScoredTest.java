package io.github.butterflysmp.rpg.core.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHO IS GIVEN A MOB GEAR SCORE (Ben's bug report, 2026-12-20: <i>"Blaze Lantern summoned in the nether has the 200 gs in
 * it's name"</i>). A hostile mob is scored; a passive one never is (M7); and a SUMMON's body never is, whatever kind of
 * entity it is, because its numbers are its owner's weapon's (fixed at the cast), never the world's. Every cell of the two
 * facts.
 */
class MobSeedingScoredTest {

    @Test
    void aWildHostileMobIsScored() {
        assertTrue(MobSeeding.scored(true, false), "a wild blaze or guardian keeps its [GS]");
    }

    @Test
    void aSummonsBodyIsNeverScoredEvenOnAHostileKind() {
        assertFalse(MobSeeding.scored(true, true), "the Blaze Lantern's blaze and the Voidren Eye's guardian");
    }

    @Test
    void aPassiveBodyIsNeverScoredSummonOrNot() {
        assertFalse(MobSeeding.scored(false, false), "a wild wolf (M7)");
        assertFalse(MobSeeding.scored(false, true), "the Bone Whistle's wolf, the Mini Golem's iron golem");
    }
}
