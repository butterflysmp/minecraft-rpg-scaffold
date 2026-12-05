package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.combat.BowForce;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * WHAT A RELEASE FIRES (the Ranger rework, T4, 2026-12-05): nothing below the threshold, nothing on an empty store, else
 * ONE release at the hold's force, and the Dragon's Plume's 1/3/5 only on a {@code charge_fan} bow. Replaced the tap
 * bands' rows of 2026-09 (this file at {@code 2a7baab4}), whose mechanism is gone.
 */
class DrawReleaseTest {

    @Test
    void belowTheThresholdNothingFiresAndNothingIsSaid() {
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.BELOW_THRESHOLD), DrawRelease.decide(0, 20, 8, false));
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.BELOW_THRESHOLD), DrawRelease.decide(2, 20, 8, false));
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.BELOW_THRESHOLD), DrawRelease.decide(1, 12, 8, false));
        // ...and the threshold is checked first: a twitch on an empty store is silent, not a notice.
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.BELOW_THRESHOLD), DrawRelease.decide(2, 20, 0, false));
    }

    @Test
    void anEmptyStoreFiresNothingAndSaysSo() {
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.NO_ROUNDS), DrawRelease.decide(20, 20, 0, false));
        assertEquals(new DrawRelease.Nothing(DrawRelease.Reason.NO_ROUNDS), DrawRelease.decide(52, 20, 0, true));
    }

    @Test
    void oneReleaseIsOneArrowAtTheHoldsForce() {
        assertEquals(new DrawRelease.Shot(BowForce.force(3, 20), 0, 1), DrawRelease.decide(3, 20, 8, false));
        assertEquals(new DrawRelease.Shot(0.41666666f, 0, 1), DrawRelease.decide(6, 12, 8, false));
        assertEquals(new DrawRelease.Shot(1.0f, 0, 1), DrawRelease.decide(12, 12, 8, false));
        // A plain bow held far past its draw is still ONE arrow at full force: only charge_fan fans.
        assertEquals(new DrawRelease.Shot(1.0f, 0, 1), DrawRelease.decide(60, 20, 8, false));
    }

    @Test
    void thePlumesChargeFansPastFullDrawAndIsCappedByTheStore() {
        // Below full draw a charge_fan bow fires one arrow at the force, as any bow (the taps' place).
        assertEquals(new DrawRelease.Shot(BowForce.force(15, 20), 0, 1), DrawRelease.decide(15, 20, 25, true));
        // Steps at 20 / 36 / 52 (CHARGE_SECOND_TICKS 16): 1, 3, 5 arrows at force 1.
        assertEquals(new DrawRelease.Shot(1.0f, 1, 1), DrawRelease.decide(20, 20, 25, true));
        assertEquals(new DrawRelease.Shot(1.0f, 2, 3), DrawRelease.decide(36, 20, 25, true));
        assertEquals(new DrawRelease.Shot(1.0f, 3, 5), DrawRelease.decide(52, 20, 25, true));
        // Capped by what the store can pay: 4 rounds afford step 2 (3 arrows), not step 3.
        assertEquals(new DrawRelease.Shot(1.0f, 2, 3), DrawRelease.decide(60, 20, 4, true));
        assertEquals(new DrawRelease.Shot(1.0f, 1, 1), DrawRelease.decide(60, 20, 2, true));
    }
}
