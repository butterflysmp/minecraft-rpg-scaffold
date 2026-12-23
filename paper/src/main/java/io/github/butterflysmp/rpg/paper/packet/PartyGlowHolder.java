package io.github.butterflysmp.rpg.paper.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * THE ONE VOLATILE REFERENCE THE PARTY GLOW'S PACKET LISTENER READS (CLAUDE.md THREADING; the {@link AmmoTooltipHolder}
 * pattern). The snapshot is: each viewer's id, mapped to the network entity ids of the teammates he sees glow.
 * {@link #publish} is called on the MAIN thread with a map it has finished building, and copies it whole into an
 * immutable map; {@link #current} is read on a Netty thread and gets the old snapshot or the new one, never a half-built
 * one. Nothing here locks, and a published snapshot is never changed: a party or login change publishes another.
 */
public final class PartyGlowHolder {

    private volatile Map<UUID, Set<Integer>> current = Map.of();

    /** Main thread only: replace the snapshot with an immutable copy of {@code glowing}. */
    public void publish(Map<UUID, Set<Integer>> glowing) {
        Map<UUID, Set<Integer>> copy = new HashMap<>();
        glowing.forEach((viewer, ids) -> {
            if (!ids.isEmpty()) copy.put(viewer, Set.copyOf(ids));
        });
        this.current = Map.copyOf(copy);
    }

    /** Any thread: the entity ids this viewer sees glow, or an empty set. */
    public Set<Integer> glowingFor(UUID viewer) {
        return current.getOrDefault(viewer, Set.of());
    }
}
