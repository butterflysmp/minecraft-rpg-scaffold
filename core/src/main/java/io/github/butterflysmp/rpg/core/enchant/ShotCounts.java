package io.github.butterflysmp.rpg.core.enchant;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * THE WHISPER OF THE VOID'S ARROW COUNTS, ONE PER PLAYER PER WEAPON TRIGGER (the seat's brief R1, 2026-12-18). Held by
 * the server's one {@code BehaviourHits}, beside Drumming Beat's streaks, and kept as they are: in memory, never saved,
 * forgotten on his quit ({@link #forget}). NOT reset by swapping away from the bow (SEAT PLACEHOLDER 2026-12-18). The
 * decision is {@link VoidPulls#decide}; this only remembers its answer.
 */
public final class ShotCounts {

    private final Map<UUID, Map<String, Integer>> counts = new HashMap<>();

    /** His count for {@code source} ({@code <weapon>/<input>}) before the next arrow: 0 when he has none. */
    public synchronized int of(UUID player, String source) {
        Map<String, Integer> his = counts.get(player);
        return his == null ? 0 : his.getOrDefault(source, 0);
    }

    /** One arrow of {@code source} fired at the N in force: decided, remembered, returned. */
    public synchronized VoidPulls.Decision shoot(UUID player, String source, int every) {
        VoidPulls.Decision d = VoidPulls.decide(of(player, source), every);
        Map<String, Integer> his = counts.computeIfAbsent(player, k -> new HashMap<>());
        if (d.after() == 0) his.remove(source);
        else his.put(source, d.after());
        if (his.isEmpty()) counts.remove(player);
        return d;
    }

    /**
     * Forgotten on his quit, and by the selftest's {@code clear_state} (the seat's ruling, 2026-12-18: a gate row must be
     * able to start from a known count). NOT on death or a world change (SEAT PLACEHOLDER 2026-12-18).
     */
    public synchronized void forget(UUID player) {
        counts.remove(player);
    }

    /** The sum of his counts over every source: what {@code clear_state} logs as forgotten. */
    public synchronized int total(UUID player) {
        Map<String, Integer> his = counts.get(player);
        return his == null ? 0 : his.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** How many players hold a count. */
    public synchronized int held() {
        return counts.size();
    }
}
