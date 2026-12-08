package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** THE PLAYER'S QUIVER, its BASE, its one read and its clamp (the seat's Q4, Q6 to Q9 and Q12, 2026-12-07). */
class PlayerQuiverTest {

    /** Q4: Ben's "24 arrows", one constant, resolved through QuiverSize with its ".5s round up". */
    @Test
    void theCapacityIsTheBaseThroughQuiverSize() {
        assertEquals(24, QuiverSize.PLAYER_BASE);
        assertEquals(24, PlayerQuiver.BASE);
        assertEquals(24, PlayerQuiver.capacity(0, 0));
        assertEquals(30, PlayerQuiver.capacity(6, 0));
        assertEquals(36, PlayerQuiver.capacity(12, 0));
        assertEquals(42, PlayerQuiver.capacity(18, 0));
        assertEquals(31, PlayerQuiver.capacity(0, 30), "24 x 1.3 = 31.2, half-up 31");
        assertEquals(45, PlayerQuiver.capacity(6, 50), "(24 + 6) x 1.5 = 45: percent after flat");
    }

    /** Q6: a join's seed is UNCLAMPED; a negative reads 0. */
    @Test
    void aSeedIsNotClamped() {
        assertEquals(99, PlayerQuiver.of(99).count());
        assertEquals(0, PlayerQuiver.of(-3).count());
        assertEquals(99, PlayerQuiver.of(99).read(1000, 24).count(), "a read never clamps");
    }

    /** Q7 and Q8: a reload completes BY TIME and the one read settles it; until then the count is unmoved. */
    @Test
    void aReloadCompletesByTime_andTheOneReadSettlesIt() {
        PlayerQuiver q = PlayerQuiver.of(4).beginReload(100, 60, 20);
        assertTrue(q.isReloading(159));
        assertEquals(4, q.read(159, 24).count());
        assertEquals(20, q.read(159, 24).pending());
        assertEquals(QuiverState.Fire.RELOADING, q.read(159, 24).fireVerdict(159));
        assertEquals(1, q.reloadTicksRemaining(159));
        PlayerQuiver done = q.read(160, 24);
        assertEquals(24, done.count());
        assertEquals(0, done.pending());
        assertFalse(done.isReloading(160));
        assertEquals(QuiverState.Fire.FIRE, done.fireVerdict(160));
        // Without the read, the verdict says the reload matured: the read is what settles it.
        assertEquals(QuiverState.Fire.RELOAD_MATURED, q.fireVerdict(160));
    }

    /** Q7: the reload's verdicts, asked of the settled value, and what it asks of his inventory. */
    @Test
    void theReloadVerdicts() {
        assertEquals(20, PlayerQuiver.of(4).roundsNeeded(24));
        assertEquals(0, PlayerQuiver.of(30).roundsNeeded(24), "never negative");
        assertEquals(QuiverState.Reload.BEGIN, PlayerQuiver.of(4).reloadVerdict(0, 24, 5));
        assertEquals(QuiverState.Reload.NO_AMMO, PlayerQuiver.of(4).reloadVerdict(0, 24, 0));
        assertEquals(QuiverState.Reload.ALREADY_FULL, PlayerQuiver.of(24).reloadVerdict(0, 24, 5));
        assertEquals(QuiverState.Reload.ALREADY_FULL, PlayerQuiver.of(30).reloadVerdict(0, 24, 5));
        assertEquals(QuiverState.Reload.ALREADY_RELOADING,
                PlayerQuiver.of(4).beginReload(0, 60, 5).reloadVerdict(10, 24, 5));
        assertEquals(QuiverState.Fire.EMPTY, PlayerQuiver.of(0).fireVerdict(0));
    }

    /** Q9: a spend is a WRITE and clamps to the capacity; a capacity under the count is felt only at that write. */
    @Test
    void aCapacityBelowTheCountClampsAtTheNextWrite() {
        PlayerQuiver held = PlayerQuiver.of(40);
        assertEquals(40, held.read(0, 24).count(), "the read leaves it");
        assertEquals(24, held.spend(1, 24).count(), "40 - 1 = 39, clamped to 24 at the write");
        assertEquals(38, held.spend(2, 42).count(), "under the capacity, a plain spend");
        assertEquals(0, PlayerQuiver.of(1).spend(3, 24).count(), "never below 0");
        // A reload completing is a write: 20 pending onto 10 at a capacity that fell to 24 lands on 24.
        assertEquals(24, PlayerQuiver.of(10).beginReload(0, 10, 20).read(10, 24).count());
    }

    /** Q12: /rpg rounds with a bow sets the count, clamped as a write clamps. */
    @Test
    void aStoreCommandIsAWrite() {
        assertEquals(12, PlayerQuiver.of(0).set(12, 24).count());
        assertEquals(24, PlayerQuiver.of(0).set(99, 24).count());
        assertEquals(0, PlayerQuiver.of(5).set(-1, 24).count());
    }

    /** Q6: a quit settles a running reload IN FULL, whatever its time, unclamped; with none running it is the count. */
    @Test
    void aQuitSettlesARunningReloadInFull() {
        PlayerQuiver running = PlayerQuiver.of(4).beginReload(100, 60, 20);
        PlayerQuiver settled = running.settleInFull();
        assertEquals(24, settled.count());
        assertFalse(settled.isReloading(101));
        assertEquals(0, settled.pending());
        assertEquals(7, PlayerQuiver.of(7).settleInFull().count());
    }
}
