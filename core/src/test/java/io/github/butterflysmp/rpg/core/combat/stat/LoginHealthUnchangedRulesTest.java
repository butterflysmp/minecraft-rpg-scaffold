package io.github.butterflysmp.rpg.core.combat.stat;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * H4 (the seat, 2026-12-03): WHAT THE LOGIN-HEALTH WORK MUST NOT CHANGE, proven on the store the restore writes through.
 * Gaining maximum health in play does not heal him; losing it clamps; the restore itself is one {@code setCurrent} and
 * leaves both rules as they were after it.
 */
class LoginHealthUnchangedRulesTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Test
    void gainingMaxInPlayDoesNotHealHim_beforeOrAfterTheRestore() {
        CombatantStats stats = new CombatantStats();
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));               // the first pass: max 200
        assertEquals(100.0, stats.current(HIM), "a rise is headroom, never health");
        assertEquals(200.0, stats.max(HIM));

        stats.setCurrent(HIM, HealthArrival.arrival(java.util.OptionalDouble.of(150.0), stats.max(HIM), 0.0), HIM, true);
        assertEquals(150.0, stats.current(HIM), "the restore");

        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0, "CHEST", 40.0));   // a piece put on in play
        assertEquals(150.0, stats.current(HIM), "a piece put on after the restore heals nothing");
        assertEquals(240.0, stats.max(HIM));
    }

    @Test
    void losingMaxClampsAsToday() {
        CombatantStats stats = new CombatantStats();
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));
        stats.setCurrent(HIM, 190.0, HIM, true);
        stats.reconcileMaxModifiers(HIM, Map.of("level", 50.0));                // max 150
        assertEquals(150.0, stats.current(HIM), "clamped to the new max");
    }
}
