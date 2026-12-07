package io.github.butterflysmp.rpg.paper.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * WHICH VIEWERS ARE IN CREATIVE, AS THEIR OWN CLIENTS WERE TOLD (S8; the seat's A5, 2026-12-07). Written and read on
 * NETTY threads only, from the clientbound packets that tell a client its own game mode (join, respawn, the game-mode
 * event: {@code docs/accounts/ammo-tooltip-reads.md} P4). Each connection writes its own entry on its own channel's
 * thread, in the order its client receives the packets, so the mode read for an item packet is the mode that client is
 * in when it receives it.
 *
 * <p><b>No lock</b> (CLAUDE.md THREADING, the ruling of 2026-12-07): the state is an immutable map behind one
 * {@link AtomicReference}. A reader takes one volatile read of a map nobody changes; a writer builds a new map and
 * publishes it by compare-and-set, retrying if another connection's write landed first. Writes are rare (a join, a
 * respawn, a mode change, a disconnect).
 *
 * <p><b>Fail closed:</b> a viewer with no recorded mode is NOT decorated. Every item packet of a session follows its join
 * packet, so the case is unreachable in a session; if it ever arises, the cost is no lines, never lines in creative.
 */
final class ViewerModes {

    private final AtomicReference<Map<UUID, Boolean>> creative = new AtomicReference<>(Map.of());

    /** Record what this viewer's client was just told. */
    void set(UUID viewer, boolean isCreative) {
        if (viewer == null) return;
        while (true) {
            Map<UUID, Boolean> now = creative.get();
            if (Boolean.valueOf(isCreative).equals(now.get(viewer))) return;
            Map<UUID, Boolean> next = new HashMap<>(now);
            next.put(viewer, isCreative);
            if (creative.compareAndSet(now, Map.copyOf(next))) return;
        }
    }

    /** The viewer left: drop his entry. */
    void forget(UUID viewer) {
        if (viewer == null) return;
        while (true) {
            Map<UUID, Boolean> now = creative.get();
            if (!now.containsKey(viewer)) return;
            Map<UUID, Boolean> next = new HashMap<>(now);
            next.remove(viewer);
            if (creative.compareAndSet(now, Map.copyOf(next))) return;
        }
    }

    /** A5: decorate this viewer's items? Only when his client was last told a mode that is not creative. */
    boolean decorates(UUID viewer) {
        return viewer != null && Boolean.FALSE.equals(creative.get().get(viewer));
    }
}
