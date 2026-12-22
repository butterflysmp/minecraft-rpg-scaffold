package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A6 (the seat's Beehive amendment 1, 2026-12-22): A HIVE REPLACED ON OR AFTER ITS LAST TICK ENDED BY TIME. The hive's life
 * equals its weapon's cooldown, so which of the two removals reaches it first was an ordering accident; now it is not.
 */
class SummonHiveEndTest {

    /**
     * Every cause, at the boundary ticks life-1, life and life+1, for a 600-tick and a 720-tick life (Swarm I's): only a
     * REPLACE at life or after becomes EXPIRED; a REPLACE at life-1 stays REPLACE; every other cause is itself.
     */
    @Test
    void aReplaceOnOrAfterTheLastTickIsAnExpiry_overTheBoundary() {
        for (int life : new int[] {600, 720}) {
            for (SummonRemoval cause : SummonRemoval.values()) {
                List<SummonRemoval> got = new ArrayList<>();
                for (long elapsed : new long[] {life - 1, life, life + 1}) got.add(SummonHive.endCause(cause, elapsed, life));
                List<SummonRemoval> want = cause == SummonRemoval.REPLACE
                        ? List.of(SummonRemoval.REPLACE, SummonRemoval.EXPIRED, SummonRemoval.EXPIRED)
                        : List.of(cause, cause, cause);
                assertEquals(want, got, cause + " life " + life);
            }
        }
    }

    /** A6: the store keeps a hive's clock from its start, hands it to the removal once, and keeps none for a non-hive. */
    @Test
    void theHivesClockIsTakenOnce() {
        SummonStore store = new SummonStore();
        UUID owner = new UUID(1, 1);
        UUID hive = UUID.randomUUID();
        store.place(SummonStore.Summon.cast(owner, "beehive", hive, SummonHiveTest.hiveDef(), 100, "nature").withItem("a"));
        store.clockHive(hive, 1000, 600);
        store.clockHive(UUID.randomUUID(), 1000, 600);   // a body the store does not own: nothing
        assertEquals(1, store.hiveClocks());
        assertEquals(Optional.of(new SummonStore.HiveClock(1000, 600)), store.takeHiveClock(hive));
        assertEquals(Optional.empty(), store.takeHiveClock(hive), "taken once");
        assertEquals(0, store.hiveClocks());
    }
}
