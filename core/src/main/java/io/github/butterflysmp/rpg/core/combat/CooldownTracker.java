package io.github.butterflysmp.rpg.core.combat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Cooldowns keyed by (caster, abilityId). Takes a tick supplier rather than
 * calling Bukkit.getCurrentTick() so it can be tested with a fake clock.
 *
 * Thread-safe. Under Folia two players in different regions cast on different
 * threads at the same instant, so this is written to be entered concurrently.
 * The outer map is shared; each inner map belongs to one player and in practice
 * is only ever written by the thread owning that player's region.
 *
 * A COOLDOWN SURVIVES A RELOG (update 3, 2026-12-17; until then a quit called
 * clear and a relog started every cooldown, ultimates included, from nothing).
 * Each entry is a deadline in SERVER ticks, so it keeps running while he is
 * offline and is still there, or already over, when he returns. It lives in
 * memory only: a server restart still clears every cooldown.
 *
 * Bounded by onQuit(quitter, isOnline), called at every quit: it drops the
 * quitter's entries that are already over, and the over entries of every
 * player who is not online, and any bucket left empty. Dropping an over entry
 * changes nothing a caller can see (an absent entry and an over one both read
 * ready). THE BOUND: an entry of a player who is not online outlives its own
 * deadline by no more than the gap between two quits on this server. An online
 * player's entries are left alone until his own quit, so the map holds at most
 * one bucket per online player plus the live cooldowns of offline players.
 *
 * clear(caster) still drops a player's bucket outright: the selftest's
 * row-start clean is its caller.
 */
public final class CooldownTracker {
    private final LongSupplier currentTick;
    private final Map<UUID, Map<String, Long>> readyAt = new ConcurrentHashMap<>();

    public CooldownTracker(LongSupplier currentTick) {
        this.currentTick = currentTick;
    }

    private Long readyTickOf(UUID caster, String abilityId) {
        Map<String, Long> forCaster = readyAt.get(caster);
        return forCaster == null ? null : forCaster.get(abilityId);
    }

    public boolean isReady(UUID caster, String abilityId) {
        Long ready = readyTickOf(caster, abilityId);
        return ready == null || currentTick.getAsLong() >= ready;
    }

    public long ticksRemaining(UUID caster, String abilityId) {
        Long ready = readyTickOf(caster, abilityId);
        if (ready == null) return 0;
        return Math.max(0, ready - currentTick.getAsLong());
    }

    public void trigger(UUID caster, String abilityId, int cooldownTicks) {
        // compute, not computeIfAbsent(...).put(...): the put happens INSIDE the map's lock for his key, so the
        // quit sweep's "drop the bucket if empty" (also a compute) can never drop a bucket this write just used.
        // UNGUARDABLE, NOT UNGUARDED: the race needs a rejoin's write and a quit's sweep on two threads (Folia only) inside
        // one map call, which no deterministic test can interleave; the old computeIfAbsent(...).put(...) passes every test.
        readyAt.compute(caster, (id, forCaster) -> {
            Map<String, Long> bucket = forCaster == null ? new ConcurrentHashMap<>() : forCaster;
            bucket.put(abilityId, currentTick.getAsLong() + cooldownTicks);
            return bucket;
        });
    }

    /**
     * A player quits. His LIVE cooldowns stay (they run on while he is away); his entries already over go, and so do
     * the over entries of every player {@code isOnline} says is not online. A bucket left empty goes with them. Safe
     * for an unknown quitter. The quitter is treated as gone whatever {@code isOnline} says of him, because the server
     * still lists a player as online during his own quit event.
     *
     * <p>{@code Predicate<UUID>} is a one-method function: {@code isOnline.test(id)} returns true or false.
     */
    public void onQuit(UUID quitter, Predicate<UUID> isOnline) {
        long now = currentTick.getAsLong();
        for (UUID caster : readyAt.keySet()) {
            if (!caster.equals(quitter) && isOnline.test(caster)) continue;   // an online player's entries are his own
            // computeIfPresent runs under the map's lock for this key; returning null removes the key.
            readyAt.computeIfPresent(caster, (id, forCaster) -> {
                forCaster.values().removeIf(ready -> now >= ready);   // over: the same >= as isReady
                return forCaster.isEmpty() ? null : forCaster;
            });
        }
    }

    /** Drop ONE cooldown for this player, leaving the rest (the selftest's row-start clean, for the blink). Safe for anyone. */
    public void reset(UUID caster, String abilityId) {
        Map<String, Long> forCaster = readyAt.get(caster);
        if (forCaster != null) forCaster.remove(abilityId);
    }

    /** Drop every cooldown for this player. O(1). Safe for an unknown player. */
    public void clear(UUID caster) {
        readyAt.remove(caster);
    }

    /** Number of players holding cooldown state. Bounds check for tests. */
    public int trackedPlayers() {
        return readyAt.size();
    }

    /** Number of entries this player holds, over ones included. Bounds check for tests. */
    public int trackedCooldowns(UUID caster) {
        Map<String, Long> forCaster = readyAt.get(caster);
        return forCaster == null ? 0 : forCaster.size();
    }
}
