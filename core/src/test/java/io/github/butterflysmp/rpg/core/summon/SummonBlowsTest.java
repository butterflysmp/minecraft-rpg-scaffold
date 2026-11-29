package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S4 (the seat, 2026-11-28; the summon-kill rule a SEAT PLACEHOLDER): a summon's blow marks its victim for exactly the
 * store call, so the death chain inside it can tell "his summon's kill" from his own. Counted per victim, so a nested
 * blow (a death chain that lands a second summon hit on the same body) cannot unmark the outer one; another victim is
 * never marked.
 */
class SummonBlowsTest {

    private static final UUID ZOMBIE = new UUID(0, 51);
    private static final UUID SKELETON = new UUID(0, 52);

    @Test
    void aBlowMarksItsVictimUntilItEnds_nestedBlowsCount_andNothingElseIsMarked() {
        SummonStore store = new SummonStore();
        assertFalse(store.inSummonBlow(ZOMBIE));
        store.blowStarted(ZOMBIE);
        assertTrue(store.inSummonBlow(ZOMBIE));
        assertFalse(store.inSummonBlow(SKELETON), "another victim is never marked");
        store.blowStarted(ZOMBIE);
        store.blowEnded(ZOMBIE);
        assertTrue(store.inSummonBlow(ZOMBIE), "the inner blow ending leaves the outer one marked");
        store.blowEnded(ZOMBIE);
        assertFalse(store.inSummonBlow(ZOMBIE));
        store.blowEnded(ZOMBIE);
        assertFalse(store.inSummonBlow(ZOMBIE), "an extra end is harmless");
    }
}
