package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * THE STORED MANA BURN PERCENT (the seat's R8, 2026-12-20), {@link HitAccrual#storedStampAfter}: a hit no blast caused
 * sets its own percent (newest wins, a plain hit clears it, as before the pool); a blast's hit keeps a survivor's own
 * percent and hands the dead mob's on to one that has none.
 */
class StoredStampTest {

    @Test
    void aWeaponHitSetsItsOwnPercentNewestWins() {
        assertEquals(30.0, HitAccrual.weapon().withScorchStamp(30).storedStampAfter(0), 0.0);
        assertEquals(10.0, HitAccrual.weapon().withScorchStamp(10).storedStampAfter(30), 0.0, "newest, not largest");
        assertEquals(0.0, HitAccrual.weapon().storedStampAfter(30), 0.0, "a plain fire hit sets it to 0, as today");
    }

    @Test
    void aBlastHandsOnToASurvivorThatHasNone() {
        HitAccrual blast = HitAccrual.chained(1).withHandedStamp(20);
        assertEquals(20.0, blast.storedStampAfter(0), 0.0, "none of its own: it takes the dead mob's");
        assertEquals(10.0, blast.storedStampAfter(10), 0.0, "its own is kept");
        assertEquals(0.0, HitAccrual.chained(2).storedStampAfter(0), 0.0, "a dead mob with none hands on none");
        // Mutation: drop the hand-on (a blast returns its own scorchStampPercent, 0) -> the first row is red.
    }

    @Test
    void theHandedStampIsNeverABoost() {
        HitAccrual blast = HitAccrual.chained(1).withHandedStamp(30);
        assertEquals(0.0, blast.scorchStampPercent(), 0.0, "what it ADDS to a pool carries no Mana Burn (R7)");
        assertThrows(IllegalArgumentException.class, () -> HitAccrual.chained(1).withHandedStamp(-1));
    }
}
