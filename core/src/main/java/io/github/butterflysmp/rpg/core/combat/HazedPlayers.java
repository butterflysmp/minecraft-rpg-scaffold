package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.accessory.Blinks;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * THE HAZED STATE (Haze, the seat's H3, 2026-12-23): one per player, the engine's own record, never a reading of the potion
 * effect. Held as {@code BlinkedPlayers} is: one instance per server in {@code AdapterContext}, in memory only (nothing is
 * saved).
 *
 * <p>Thread-safe: written on the player's own thread and read on any mob's (a target event, a mob ability's choice), so the
 * map is concurrent and each state is an immutable value. {@link #end} removes and returns in one step, so two ends racing
 * for one state end it once.
 */
public final class HazedPlayers {

    /**
     * One haze: the tick it began (its LATEST start: a refresh replaces it), the tick it expires, its level, whether it put
     * its own Invisibility on him, and HIS OWN shorter Invisibility to give back ({@code prior}, as it stood at
     * {@code startTick}). A {@code record} is a class whose fields are fixed at construction.
     */
    public record State(long startTick, long endTick, int level, boolean applied, Optional<Blinks.Effect> prior) {
        public int ticks() {
            return (int) (endTick - startTick);
        }

        /** The ticks still to run at {@code now}; never below 0. */
        public int left(long now) {
            return (int) Math.max(0, endTick - now);
        }
    }

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    /** Begin or refresh: the new state replaces the old one, and its end is {@link Hazes#start}'s: never sooner, never added (A1.1). */
    public void begin(UUID player, State state) {
        states.put(player, state);
    }

    public boolean isHazed(UUID player) {
        return player != null && states.containsKey(player);
    }

    public Optional<State> state(UUID player) {
        return player == null ? Optional.empty() : Optional.ofNullable(states.get(player));
    }

    /** End his state: removed and returned, once. Empty when none was running. */
    public Optional<State> end(UUID player) {
        return Optional.ofNullable(states.remove(player));
    }

    /** End his state only if it is still {@code state} (the expiry's own check: a refresh has replaced an older one). */
    public boolean endIf(UUID player, State state) {
        return states.remove(player, state);
    }
}
