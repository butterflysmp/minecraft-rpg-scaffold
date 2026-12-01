package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The seat's P2 (2026-11-30): one pending clear per mob, vanilla's length after the LAST hit, cleared only if it names him. */
class AngerLedgerTest {

    private static final UUID MOB = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID MOB2 = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void p2_theLengthIsVanillas_600AfterTheHit() {
        assertEquals(600, AngerLedger.VANILLA_ANGER_DURATION_TICKS, "PiglinAi/PiglinBruteAi.ANGER_DURATION, READ");
        AngerLedger l = new AngerLedger();
        assertEquals(1600, l.record(MOB, HIM, 1000).untilTick());
    }

    @Test
    void p2_aNewHitRestartsTheCount_andTheOldClearIsStale() {
        AngerLedger l = new AngerLedger();
        AngerLedger.Pending first = l.record(MOB, HIM, 1000);
        AngerLedger.Pending second = l.record(MOB, HIM, 1300);
        assertEquals(1900, second.untilTick(), "restarted from the LAST hit");
        assertEquals(1, l.size(), "one pending clear per mob, replaced not stacked");
        assertTrue(l.expire(MOB, first.generation()).isEmpty(), "the replaced clear does nothing");
        assertEquals(second, l.peek(MOB).orElseThrow(), "and leaves the current one");
        assertEquals(second, l.expire(MOB, second.generation()).orElseThrow());
        assertTrue(l.peek(MOB).isEmpty());
        // Mutation: expire ignores the generation -> the stale row reddens (an early clear 600 after the FIRST hit).
    }

    @Test
    void p2_clearOnlyIfItStillNamesHim() {
        assertTrue(AngerLedger.shouldClear(HIM, HIM));
        assertFalse(AngerLedger.shouldClear(OTHER, HIM), "another player rewrote it: leave it");
        assertFalse(AngerLedger.shouldClear(null, HIM), "vanilla already ended it");
        // Mutation: shouldClear returns true -> reddens.
    }

    @Test
    void p3_dropAndDrainEmptyTheLedger() {
        AngerLedger l = new AngerLedger();
        l.record(MOB, HIM, 10);
        l.record(MOB2, OTHER, 20);
        assertEquals(HIM, l.drop(MOB).orElseThrow().player());
        assertTrue(l.drop(MOB).isEmpty());
        assertEquals(1, l.drainAll().size());
        assertEquals(0, l.size());
    }
}
