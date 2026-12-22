package io.github.butterflysmp.rpg.core.combat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * EVERY CASTER'S LIVE RING (Inferno, the seat's I9, 2026-12-22): one run per caster, on {@link PulseRuns}' pattern and
 * kept APART from it, so a ring and a pending Smolder pulse never replace each other. The server keeps ONE
 * ({@code CombatWorld.orbitRuns}). A run is started at the cast, given its bodies, told each tick it ran, and holds the
 * handle of its next tick's pending link. Every end takes it out and hands back what the caller must clear: the bodies,
 * the pending link and the tick it reached. The caller removes the bodies, hides the bar and writes the end line.
 *
 * <p>The ends: the duration ({@code CastExecutor}), a newer ring of his ({@link #start}, cause {@code replaced}), his
 * death, quit, world change, the plugin's disable and the selftest's clear ({@code OrbitRemovals}, paper).
 *
 * <p>Thread-safe by {@code synchronized}: a run is started and advanced on the caster's thread and ended from a player
 * event or the disable; on Paper all of those are the main thread.
 */
public final class OrbitRuns {

    /** One run: whose, its trace label, and a generation no other run shares. */
    public record Run(UUID caster, String label, long generation) {}

    /** A run that ended: the run, its bodies, the pending link's handle (-1 for none), and the last tick it ran. */
    public record Ended(Run run, List<UUID> bodies, long pendingHandle, int tick) {}

    /** A new run, and the run it replaced if the caster had one. */
    public record Started(Run run, Optional<Ended> replaced) {}

    private static final class Live {
        final Run run;
        List<UUID> bodies = List.of();
        long pending = -1;
        int tick;

        Live(Run run) {
            this.run = run;
        }

        Ended ended() {
            return new Ended(run, bodies, pending, tick);
        }
    }

    private final Map<UUID, Live> live = new HashMap<>();
    private long nextGeneration = 1;

    /** Start a run for {@code caster}. One per caster: a live one is replaced, and handed back to be cleared. */
    public synchronized Started start(UUID caster, String label) {
        Run run = new Run(caster, label, nextGeneration++);
        Live old = live.put(caster, new Live(run));
        return new Started(run, Optional.ofNullable(old).map(Live::ended));
    }

    /** Whether {@code run} is still its caster's live run. */
    public synchronized boolean isCurrent(Run run) {
        Live l = live.get(run.caster());
        return l != null && l.run.generation() == run.generation();
    }

    /** {@code run}'s bodies, once spawned. A run no longer current is ignored. */
    public synchronized void bodies(Run run, List<UUID> bodies) {
        Live l = current(run);
        if (l != null) l.bodies = List.copyOf(bodies);
    }

    /** {@code run}'s bodies, body 0 first; none for a run no longer current. */
    public synchronized List<UUID> bodiesOf(Run run) {
        Live l = current(run);
        return l == null ? List.of() : l.bodies;
    }

    /** The handle of {@code run}'s next tick's pending link. */
    public synchronized void pending(Run run, long handle) {
        Live l = current(run);
        if (l != null) l.pending = handle;
    }

    /** Tick {@code t} of {@code run} ran: its pending link is spent. */
    public synchronized void ticked(Run run, int t) {
        Live l = current(run);
        if (l == null) return;
        l.tick = t;
        l.pending = -1;
    }

    /** {@code run} ends of itself (its duration, or its caster gone): taken out if it is still current. */
    public synchronized Optional<Ended> finish(Run run) {
        Live l = current(run);
        if (l == null) return Optional.empty();
        live.remove(run.caster());
        return Optional.of(l.ended());
    }

    /** End {@code caster}'s run, if he has one. */
    public synchronized Optional<Ended> end(UUID caster) {
        return Optional.ofNullable(live.remove(caster)).map(Live::ended);
    }

    /** End every run (the disable). */
    public synchronized List<Ended> endAll() {
        List<Ended> out = new ArrayList<>();
        for (Live l : live.values()) out.add(l.ended());
        live.clear();
        return out;
    }

    /** Whether some live run owns the body {@code id}: what the sweep asks of a tagged body (paper's OrbitRemovals). */
    public synchronized boolean ownsBody(UUID id) {
        for (Live l : live.values()) if (l.bodies.contains(id)) return true;
        return false;
    }

    /** {@code caster}'s live run, if any. */
    public synchronized Optional<Run> of(UUID caster) {
        return Optional.ofNullable(live.get(caster)).map(l -> l.run);
    }

    /** How many runs are live. */
    public synchronized int size() {
        return live.size();
    }

    private Live current(Run run) {
        Live l = live.get(run.caster());
        return l != null && l.run.generation() == run.generation() ? l : null;
    }
}
