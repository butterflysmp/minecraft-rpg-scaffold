package io.github.butterflysmp.rpg.core.combat.stat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RESTORE'S WRITE (H3, 2026-12-03): {@code CombatantStats.restoreCurrent}. One change, clamped to 0..max, with NO
 * DEALER: {@code setCurrent} would emit a fall as DAMAGE dealt by himself, and {@code DamagePopupManager.shouldShow}
 * draws a number for any DAMAGE with a player dealer, so a login below 100 would have shown him a damage number.
 */
class RestoreCurrentTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000c3");

    private static CombatantStats store(List<HealthChange> seen) {
        CombatantStats stats = new CombatantStats(seen::add);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));
        seen.clear();
        return stats;
    }

    @Test
    void upIsOneHealWithNoDealer() {
        List<HealthChange> seen = new ArrayList<>();
        CombatantStats stats = store(seen);
        stats.restoreCurrent(HIM, 150.0);
        assertEquals(150.0, stats.current(HIM));
        assertEquals(1, seen.size());
        HealthChange c = seen.get(0);
        assertEquals(HealthChange.Kind.HEAL, c.kind());
        assertEquals(50.0, c.amount());
        assertNull(c.dealer());
        assertFalse(c.dealerIsPlayer());
        assertEquals(150.0, c.newCurrent());
        assertEquals(200.0, c.max());
        assertFalse(c.reachedZero());
    }

    @Test
    void downIsOneDamageWithNoDealer_soNoPopupIsDrawn() {
        List<HealthChange> seen = new ArrayList<>();
        CombatantStats stats = store(seen);
        stats.restoreCurrent(HIM, 37.5);
        assertEquals(37.5, stats.current(HIM));
        assertEquals(1, seen.size());
        HealthChange c = seen.get(0);
        assertEquals(HealthChange.Kind.DAMAGE, c.kind());
        assertEquals(62.5, c.amount());
        assertNull(c.dealer(), "a dealer would draw a damage number over him");
        assertFalse(c.dealerIsPlayer());
        assertFalse(c.throughDefense(), "never through Defense: armour does not wear on a login");
        assertFalse(c.reachedZero());
    }

    @Test
    void clampedToTheMaxAndToZero_andZeroIsATransition() {
        List<HealthChange> seen = new ArrayList<>();
        CombatantStats stats = store(seen);
        stats.restoreCurrent(HIM, 999.0);
        assertEquals(200.0, stats.current(HIM));
        stats.restoreCurrent(HIM, -5.0);
        assertEquals(0.0, stats.current(HIM));
        assertTrue(seen.get(seen.size() - 1).reachedZero(), "a restore to 0 is a death, as the clamp in H2 rules");
    }

    @Test
    void nothingMovedNothingEmitted_andAnUntrackedIdIsANoOp() {
        List<HealthChange> seen = new ArrayList<>();
        CombatantStats stats = store(seen);
        stats.restoreCurrent(HIM, 100.0);
        assertEquals(0, seen.size());
        stats.restoreCurrent(UUID.randomUUID(), 50.0);
        assertEquals(0, seen.size());
    }

    @Test
    void notANumberWritesNothing() {
        List<HealthChange> seen = new ArrayList<>();
        CombatantStats stats = store(seen);
        stats.restoreCurrent(HIM, Double.NaN);
        assertEquals(100.0, stats.current(HIM));
        assertEquals(0, seen.size());
    }
}
