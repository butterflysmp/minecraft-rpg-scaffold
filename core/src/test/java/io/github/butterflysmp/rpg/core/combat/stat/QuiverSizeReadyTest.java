package io.github.butterflysmp.rpg.core.combat.stat;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B5a (u8/e-bow-refill, the seat's R2, 2026-12-23): HIS QUIVER'S SIZE IS NOT TO BE BELIEVED UNTIL ONE RECONCILE PASS SINCE HIS
 * LAST REGISTER. A register, a join's or a respawn's, forgets both the gear and that it had been read.
 */
class QuiverSizeReadyTest {

    @Test
    void aRegisterForgetsItAndAPassMarksIt() {
        CombatantStats stats = new CombatantStats();
        UUID ben = new UUID(0, 1);
        assertFalse(stats.quiverSizeReady(ben), "nobody registered");
        stats.quiverSizeConverged(ben);
        assertFalse(stats.quiverSizeReady(ben), "marking nobody marks nothing");

        stats.register(ben, 100, true);
        assertFalse(stats.quiverSizeReady(ben));
        stats.reconcileQuiverSizeModifiers(ben, Map.of("expandedquiver:LEGS", 18.0));
        stats.reconcileQuiverSizePercentModifiers(ben, Map.of());
        assertFalse(stats.quiverSizeReady(ben), "the reconciles alone do not mark it: the pass does, once both have run");
        stats.quiverSizeConverged(ben);
        assertTrue(stats.quiverSizeReady(ben));
        assertEquals(18.0, stats.quiverSizeBonusValue(ben));

        stats.register(ben, 100, true);   // a respawn
        assertFalse(stats.quiverSizeReady(ben));
        assertEquals(0.0, stats.quiverSizeBonusValue(ben), "the hazard itself: a fresh register reads the bare base");
    }
}
