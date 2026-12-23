package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.IntConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TERRITORIAL (u7/bg-territorial, the seat's brief of 2026-12-22, T1 to T3). Ben: "When the hive is destroyed, release a
 * swarm of 4/5/6 bees", and, asked whether only then: "Whenever the hive ends". Executed: the release over every cause and
 * level, and the store's record of a released bee.
 */
class SummonTerritorialTest {

    static final UUID HIM = SummonBeesTest.HIM;

    /** T2: the whole grid, every removal cause x Territorial 0 / 4 / 5 / 6. Only a time-out and a destruction release. */
    @Test
    void onlyATimeOutOrADestructionReleases_theLevelsBees() {
        double[] levels = {0, 4, 5, 6};
        Map<SummonRemoval, List<Integer>> got = new EnumMap<>(SummonRemoval.class);
        for (SummonRemoval cause : SummonRemoval.values()) {
            List<Integer> row = new ArrayList<>();
            for (double t : levels) row.add(SummonHive.releases(cause, SummonEnchants.AtCast.NONE.withTerritorial(t)));
            got.put(cause, row);
        }
        Map<SummonRemoval, List<Integer>> want = new EnumMap<>(SummonRemoval.class);
        for (SummonRemoval cause : SummonRemoval.values()) {
            want.put(cause, cause == SummonRemoval.EXPIRED || cause == SummonRemoval.DEATH
                    ? List.of(0, 4, 5, 6) : List.of(0, 0, 0, 0));
        }
        assertEquals(want, got);
        assertEquals(14, got.size(), "CONTROL: every cause was asked");
        assertEquals(0, SummonHive.releases(SummonRemoval.EXPIRED, SummonEnchants.AtCast.NONE), "no Territorial, no bees");
    }

    /**
     * A6 (the seat's Beehive amendment 1, 2026-12-22), Territorial's side: his recast on or after the hive's last tick is
     * its time-out, so it releases; a recast before it does not. Lives 600 (no Swarm) and 960 (Swarm III), at life - 1,
     * life and life + 1, Territorial III.
     */
    @Test
    void a6_aRecastOnOrAfterTheHivesEndReleases_oneBeforeItDoesNot() {
        SummonEnchants.AtCast t3 = SummonEnchants.AtCast.NONE.withTerritorial(6);
        List<List<Integer>> got = new ArrayList<>();
        for (int life : new int[] {600, 960}) {
            List<Integer> row = new ArrayList<>();
            for (long elapsed : new long[] {life - 1, life, life + 1}) {
                row.add(SummonHive.releases(SummonHive.endCause(SummonRemoval.REPLACE, elapsed, life), t3));
            }
            got.add(row);
        }
        assertEquals(List.of(List.of(0, 6, 6), List.of(0, 6, 6)), got);
    }

    /** T1: a negative or non-finite Territorial is refused; the nine-value form means none. */
    @Test
    void aBadTerritorialIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SummonEnchants.AtCast.NONE.withTerritorial(-1));
        assertThrows(IllegalArgumentException.class, () -> SummonEnchants.AtCast.NONE.withTerritorial(Double.POSITIVE_INFINITY));
        assertEquals(SummonEnchants.AtCast.NONE, new SummonEnchants.AtCast(0, 0, 0, 0, 0, 0, 0, 0, 0));
        assertEquals(6.0, SummonEnchants.AtCast.NONE.withSwarm(18).withTerritorial(6).territorial());
        assertEquals(18.0, SummonEnchants.AtCast.NONE.withTerritorial(6).withSwarm(18).swarm(), "each with keeps the other");
    }

    private static SummonStore.Summon hive(UUID body) {
        return SummonStore.Summon.cast(HIM, "beehive", body, SummonBeesTest.hiveDef(), 100, "nature").withItem("item-a");
    }

    private static SummonStore.Summon bee(UUID body) {
        return SummonStore.Summon.cast(HIM, "beehive", body, SummonBeesTest.beeDef(), 100, "nature").withItem("item-a");
    }

    /**
     * T2: the hive's release is kept while it stands, read before its end, and forgotten by its end; a hive marked
     * without one has none.
     */
    @Test
    void theReleaseIsKeptWhileTheHiveStands_andForgottenAtItsEnd() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h));
        List<Integer> asked = new ArrayList<>();
        IntConsumer release = asked::add;
        assertTrue(store.markHive(h, 600, release));
        assertEquals(Optional.of(release), store.releaseOf(h));
        store.remove(h);   // the removal's order: the store lets the hive go first, then the discard reads and ends it
        assertEquals(Optional.of(release), store.releaseOf(h), "still readable until the hive's end");
        store.hiveEnded(h, true, 1000);
        assertEquals(Optional.empty(), store.releaseOf(h));
        UUID other = UUID.randomUUID();
        store.place(hive(other));
        assertTrue(store.markHive(other, 600));
        assertEquals(Optional.empty(), store.releaseOf(other));
        assertEquals(List.of(), asked, "the store never calls it");
    }

    /**
     * T3: a released bee is a bee in every way (owned, his, free of the slot, under the same copy's left click) and is
     * already lingering: it guards no hive and leaves at its tick. Placed twice, it is refused.
     */
    @Test
    void aReleasedBeeIsOwnedFreeAndAlreadyLingering() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h));
        assertTrue(store.markHive(h, 600, n -> { }));
        UUID kept = UUID.randomUUID();
        assertTrue(store.placeFree(bee(kept), h));
        store.remove(h);
        store.hiveEnded(h, true, 1000);
        List<UUID> released = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            UUID b = UUID.randomUUID();
            assertTrue(store.placeLingering(bee(b), 1600));
            released.add(b);
            assertFalse(store.placeLingering(bee(b), 1600), "a body already owned is refused");
        }
        for (UUID b : released) {
            assertTrue(store.owns(b));
            assertEquals(Optional.empty(), store.hiveOf(b));
            assertEquals(OptionalLong.of(1600), store.lingerUntil(b));
        }
        assertEquals(List.of(), store.live(HIM), "no slot taken");
        List<UUID> all = new ArrayList<>(List.of(kept));
        all.addAll(released);
        assertEquals(all, store.bees(HIM, "beehive", "item-a"), "the left click reaches them all, oldest first");
        assertEquals(7, store.beesLingering());
        UUID target = UUID.randomUUID();
        assertEquals(7, store.directBees(HIM, "beehive", "item-a", null, target));
        for (UUID b : released) store.remove(b);
        assertEquals(1, store.beesOwned());
        assertEquals(1, store.beesLingering());
    }

    /**
     * A4 (the seat's Beehive amendment 1, 2026-12-22): the left-click order standing on the hive when it ends is kept past
     * the store's letting it go (which forgets every order of that body), so a bee released then takes it; the removal
     * forgets it once it has released. A hive with no order keeps none, and a body that was no hive keeps none.
     */
    @Test
    void a4_theHivesOrderOutlivesItsBody_untilItsReleaseHasTakenIt() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h));
        assertTrue(store.markHive(h, 600, n -> { }));
        UUID kept = UUID.randomUUID();
        assertTrue(store.placeFree(bee(kept), h));
        UUID target = UUID.randomUUID();
        assertEquals(1, store.directBees(HIM, "beehive", "item-a", h, target));
        assertEquals(Optional.empty(), store.endedOrderOf(h), "nothing kept while the hive stands");
        store.remove(h);
        assertEquals(Optional.empty(), store.directed(h), "CONTROL: the store's letting go forgets the hive's order");
        assertEquals(Optional.of(target), store.endedOrderOf(h));
        store.hiveEnded(h, true, 1000);
        assertEquals(Optional.of(target), store.endedOrderOf(h), "readable by the release, after the hive's end");
        UUID b = UUID.randomUUID();
        assertTrue(store.placeLingering(bee(b), 1600, target));
        assertEquals(Optional.of(target), store.directed(b), "the released bee takes the order");
        UUID plain = UUID.randomUUID();
        assertTrue(store.placeLingering(bee(plain), 1600, null));
        assertEquals(Optional.empty(), store.directed(plain), "no order, none taken");
        assertEquals(1, store.hiveOrders());
        store.forgetEndedOrder(h);
        assertEquals(Optional.empty(), store.endedOrderOf(h));
        assertEquals(0, store.hiveOrders());
        // a hive ended without an order keeps none; an ordered bee's own order is never kept as a hive's
        UUID quiet = UUID.randomUUID();
        store.place(hive(quiet));
        assertTrue(store.markHive(quiet, 600, n -> { }));
        store.remove(quiet);
        assertEquals(Optional.empty(), store.endedOrderOf(quiet));
        store.remove(b);
        assertEquals(Optional.empty(), store.endedOrderOf(b));
        assertEquals(0, store.hiveOrders());
        // the server stop forgets every kept order
        UUID last = UUID.randomUUID();
        store.place(hive(last));
        assertTrue(store.markHive(last, 600, n -> { }));
        assertTrue(store.placeFree(bee(UUID.randomUUID()), last));
        store.directBees(HIM, "beehive", "item-a", last, target);
        store.remove(last);
        assertEquals(1, store.hiveOrders());
        store.removeAll();
        assertEquals(0, store.hiveOrders());
    }
}
