package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * F10 PART 3: EVERY BODY ONE FIGHT'S WAVES OWN (the seat's brief W3, 2026-12-18). Pure: a body is only its uuid here,
 * so the paper side keeps the entities and this keeps who each one is. One instance belongs to one fight.
 *
 * <ul>
 *   <li>A TOKENED body: a spawned order's body, or an adopted split child. It has the director's {@link
 *       WaveDirector.Token}, and its death or removal is told to the director.</li>
 *   <li>A MOUNT (a Skreel's Withered Mount): owned by the fight and removed at its end, but it has NO token and counts
 *       toward nothing (SEAT PLACEHOLDER 2026-12-18). Its death only forgets it.</li>
 * </ul>
 *
 * <p>NOT THREAD-SAFE, as the director is not: every call comes from the fight's own thread.
 */
public final class WaveRoster {

    /**
     * One owned body. A {@code record} is an immutable data class whose constructor and getters Java writes.
     *
     * @param body    the entity's uuid
     * @param token   the director's token, or {@code null} for a mount
     * @param mobId   the mob it was spawned as ({@code enderman}, {@code knell}, the mount's id, ...)
     * @param groupId its group's id, or {@code null} for the trickle, an adopted child or a mount
     */
    public record Entry(UUID body, WaveDirector.Token token, String mobId, String groupId) {
        /** Whether this is a mount: owned, never counted. */
        public boolean mount() {
            return token == null;
        }
    }

    private final Map<UUID, Entry> bodies = new LinkedHashMap<>();

    /**
     * F10 part 4: the owned bodies a channel has turned on a player ({@link ChannelAggro}). Only a count is read from it
     * (the probe); it is forgotten exactly where {@link #bodies} is ({@link #gone}, {@link #removeAll}), so it cannot
     * outlive a body or the fight.
     */
    private final java.util.Set<UUID> angered = new java.util.HashSet<>();

    /** A tokened body exists: a spawned order's, or an adopted child's. A second call for one uuid replaces it. */
    public void owned(UUID body, WaveDirector.Token token, String mobId, String groupId) {
        if (token == null) throw new IllegalArgumentException("a tokened body needs its token: " + body);
        bodies.put(body, new Entry(body, token, mobId, groupId));
    }

    /** A mount exists: owned, with no token. */
    public void mount(UUID body, String mobId) {
        bodies.put(body, new Entry(body, null, mobId, null));
    }

    public Optional<Entry> entry(UUID body) {
        return Optional.ofNullable(bodies.get(body));
    }

    /**
     * The body died or is gone: forgotten, and its entry returned (a mount's has no token), or empty when this roster
     * never owned it (or already forgot it).
     */
    public Optional<Entry> gone(UUID body) {
        angered.remove(body);
        return Optional.ofNullable(bodies.remove(body));
    }

    /**
     * F10 part 4: a channel gave this owned body a target. True the first time; false when it was already counted or
     * the roster does not own it.
     */
    public boolean angered(UUID body) {
        return bodies.containsKey(body) && angered.add(body);
    }

    /** How many owned bodies a channel has turned on a player (the probe's {@code angered=}). */
    public int angeredCount() {
        return angered.size();
    }

    /** Every owned body, tokened and mounts, in the order owned. A copy. */
    public List<Entry> entries() {
        return List.copyOf(bodies.values());
    }

    /**
     * THE END: every owned uuid, tokened and mounts, in the order owned; the roster is empty afterwards. The caller
     * removes each entity.
     */
    public List<UUID> removeAll() {
        List<UUID> out = new ArrayList<>(bodies.keySet());
        bodies.clear();
        angered.clear();
        return out;
    }

    public int size() {
        return bodies.size();
    }

    /** How many owned bodies are mounts. */
    public int mounts() {
        int n = 0;
        for (Entry e : bodies.values()) if (e.mount()) n++;
        return n;
    }

    /** How many owned bodies carry a token. */
    public int tokened() {
        return size() - mounts();
    }
}
