package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CooldownTrackerTest {

    @Test
    void triggerThenNotReadyUntilTickElapses() {
        var tick = new java.util.concurrent.atomic.AtomicLong(0);
        var cooldowns = new CooldownTracker(tick::get);
        var player = UUID.randomUUID();

        assertTrue(cooldowns.isReady(player, "grenade"));
        cooldowns.trigger(player, "grenade", 200);

        assertFalse(cooldowns.isReady(player, "grenade"));
        assertEquals(200, cooldowns.ticksRemaining(player, "grenade"));

        tick.set(200);
        assertTrue(cooldowns.isReady(player, "grenade"));
        assertEquals(0, cooldowns.ticksRemaining(player, "grenade"));
    }

    /**
     * Under Folia two players in different regions cast at the same instant, on
     * different threads. With a plain HashMap that races: a resize can drop
     * entries outright, so a cooldown silently never fires.
     */
    @Test
    void concurrentTriggersFromManyThreadsDoNotLoseCooldowns() throws Exception {
        var cooldowns = new CooldownTracker(() -> 0L);
        int players = 64, abilitiesEach = 32;

        List<UUID> ids = java.util.stream.Stream.generate(UUID::randomUUID)
                .limit(players).toList();

        ExecutorService pool = Executors.newFixedThreadPool(8);
        var start = new CountDownLatch(1);
        try {
            for (UUID id : ids) {
                pool.submit(() -> {
                    start.await();
                    for (int a = 0; a < abilitiesEach; a++) {
                        cooldowns.trigger(id, "ability_" + a, 200);
                    }
                    return null;
                });
            }
            start.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS), "workers did not finish");
        } finally {
            pool.shutdownNow();
        }

        // Every single (player, ability) pair must have survived the race.
        for (UUID id : ids) {
            for (int a = 0; a < abilitiesEach; a++) {
                assertFalse(cooldowns.isReady(id, "ability_" + a),
                        "lost cooldown for " + id + " ability_" + a);
            }
        }
    }

    @Test
    void clearRemovesOnlyThatPlayersCooldowns() {
        var cooldowns = new CooldownTracker(() -> 0L);
        var quitter = UUID.randomUUID();
        var stayer = UUID.randomUUID();

        cooldowns.trigger(quitter, "grenade", 200);
        cooldowns.trigger(stayer, "grenade", 200);

        cooldowns.clear(quitter);

        assertTrue(cooldowns.isReady(quitter, "grenade"), "quitter's entries must be gone");
        assertFalse(cooldowns.isReady(stayer, "grenade"), "stayer must be untouched");
    }

    /**
     * clear() must not merely reset the cooldown; it must drop the player's
     * bucket, or the map grows without bound for the lifetime of the server.
     */
    @Test
    void clearIsBoundedAndSafeForAnUnknownPlayer() {
        var cooldowns = new CooldownTracker(() -> 0L);
        assertEquals(0, cooldowns.trackedPlayers());

        var player = UUID.randomUUID();
        cooldowns.trigger(player, "grenade", 200);
        assertEquals(1, cooldowns.trackedPlayers());

        cooldowns.clear(player);
        assertEquals(0, cooldowns.trackedPlayers());

        assertDoesNotThrow(() -> cooldowns.clear(UUID.randomUUID()));
        assertEquals(0, cooldowns.trackedPlayers());
    }

    /** The Blink Tome's K9: the selftest's row-start clean resets ONE cooldown (the blink's) and leaves his others. */
    @Test
    void resetClearsOneAbility_andLeavesTheOthers() {
        var cooldowns = new CooldownTracker(() -> 0L);
        UUID him = UUID.randomUUID();
        cooldowns.trigger(him, "accessory:blink", 1200);
        cooldowns.trigger(him, "boltor/right_click", 16);
        cooldowns.reset(him, "accessory:blink");
        assertEquals(0, cooldowns.ticksRemaining(him, "accessory:blink"));
        assertEquals(16, cooldowns.ticksRemaining(him, "boltor/right_click"), "his other cooldowns are untouched");
        assertDoesNotThrow(() -> cooldowns.reset(UUID.randomUUID(), "accessory:blink"), "an unknown player is safe");
    }

    // ------------------------------------------------- A RELOG KEEPS HIS COOLDOWNS (update 3, PR A, 2026-12-17)

    /** R1: a cooldown started before his quit is still running after it, and is over at its own deadline. */
    @Test
    void aQuitKeepsALiveCooldown_andItEndsAtItsOwnDeadline() {
        var tick = new java.util.concurrent.atomic.AtomicLong(0);
        var cooldowns = new CooldownTracker(tick::get);
        UUID him = UUID.randomUUID();
        cooldowns.trigger(him, "solar_divergence", 7200);
        tick.set(50);
        cooldowns.onQuit(him, id -> false);
        assertFalse(cooldowns.isReady(him, "solar_divergence"), "his quit does not end a running cooldown");
        assertEquals(7150, cooldowns.ticksRemaining(him, "solar_divergence"));
        tick.set(7199);
        assertFalse(cooldowns.isReady(him, "solar_divergence"));
        tick.set(7200);
        assertTrue(cooldowns.isReady(him, "solar_divergence"), "over at its deadline, as if he had never left");
    }

    /**
     * R3: at his quit his entries that are already over go (an entry AT its deadline is over, {@code isReady}'s own
     * {@code >=}), his live one stays, and his bucket goes once nothing is left in it.
     */
    @Test
    void aQuitDropsHisOverEntries_andHisBucketWhenEmpty() {
        var tick = new java.util.concurrent.atomic.AtomicLong(0);
        var cooldowns = new CooldownTracker(tick::get);
        UUID him = UUID.randomUUID();
        cooldowns.trigger(him, "__broken_weapon_notice", 20);
        cooldowns.trigger(him, "boltor/right_click", 16);
        cooldowns.trigger(him, "fireball", 300);
        tick.set(20);
        cooldowns.onQuit(him, id -> true);   // the server still counts him as online during his own quit event
        assertEquals(1, cooldowns.trackedCooldowns(him), "the two over entries went, the live one stayed");
        assertEquals(280, cooldowns.ticksRemaining(him, "fireball"));
        assertEquals(1, cooldowns.trackedPlayers());

        tick.set(300);
        cooldowns.onQuit(him, id -> true);
        assertEquals(0, cooldowns.trackedCooldowns(him));
        assertEquals(0, cooldowns.trackedPlayers(), "an empty bucket is dropped");
    }

    /**
     * R3: the sweep at every quit. A player who is not online loses his over entries (and his bucket when empty) and
     * keeps his live ones; a player who IS online is not touched at all, over entries included.
     */
    @Test
    void theSweepDropsOverEntriesOfPlayersNotOnline_andLeavesOnlinePlayersAlone() {
        var tick = new java.util.concurrent.atomic.AtomicLong(0);
        var cooldowns = new CooldownTracker(tick::get);
        UUID gone = UUID.randomUUID();      // offline: one over entry, one live
        UUID goneAll = UUID.randomUUID();   // offline: only over entries
        UUID here = UUID.randomUUID();      // online: one over entry, one live
        UUID quitter = UUID.randomUUID();   // the quit that runs the sweep
        cooldowns.trigger(gone, "fireball", 40);
        cooldowns.trigger(gone, "solar_divergence", 7200);
        cooldowns.trigger(goneAll, "fireball", 40);
        cooldowns.trigger(goneAll, "boltor/right_click", 16);
        cooldowns.trigger(here, "fireball", 40);
        cooldowns.trigger(here, "solar_divergence", 7200);
        tick.set(100);

        // Set.of(here)::contains is a method reference: a Predicate that answers "is this id in the set?".
        cooldowns.onQuit(quitter, java.util.Set.of(here)::contains);

        assertEquals(1, cooldowns.trackedCooldowns(gone), "offline: the over entry went");
        assertEquals(7100, cooldowns.ticksRemaining(gone, "solar_divergence"), "offline: the live one stayed");
        assertEquals(0, cooldowns.trackedCooldowns(goneAll));
        assertEquals(2, cooldowns.trackedCooldowns(here), "online: not touched, over entry included");
        assertEquals(2, cooldowns.trackedPlayers(), "gone and here; goneAll's bucket and the quitter's (none) are gone");
    }

    /** An unknown quitter, an empty tracker: nothing thrown, nothing created. */
    @Test
    void aQuitIsSafeForAnUnknownPlayer() {
        var cooldowns = new CooldownTracker(() -> 0L);
        assertDoesNotThrow(() -> cooldowns.onQuit(UUID.randomUUID(), id -> false));
        assertEquals(0, cooldowns.trackedPlayers());
        assertEquals(0, cooldowns.trackedCooldowns(UUID.randomUUID()));
    }
}
