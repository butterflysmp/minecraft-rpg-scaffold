package io.github.butterflysmp.rpg.storage;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;

/**
 * ONE PLAYER'S CATALOGUE DISCOVERIES (the seat's brief K3, 2026-12-03): the set of gear ids that have been in his
 * possession. Saved in its own file, {@code discoveries/<uuid>.json}, beside {@code vaults/} and {@code accessories/};
 * {@link PlayerProfile}'s shape is unchanged.
 *
 * <p>The vault's pattern: a versioned record, a {@link DiscoveryRepository} port, a file implementation and
 * {@link DiscoveryMigrations} at version 1.
 *
 * <p><b>A SET, stored as a sorted list.</b> The compact constructor (the record's constructor body, which runs on every
 * construction, Gson's included) sorts the ids and keeps one of each. A duplicate in a hand-edited file is therefore
 * dropped rather than refused, unlike a vault's two items in one cell: two copies of one id lose nothing. A blank id is
 * refused, because it names no gear and could only be a damaged file.
 *
 * @param schemaVersion the file's version; {@link #CURRENT_SCHEMA_VERSION} for anything this build writes
 * @param playerId      whose discoveries these are
 * @param ids           the discovered gear ids, sorted, one of each
 */
public record PlayerDiscoveries(int schemaVersion, UUID playerId, List<String> ids) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public PlayerDiscoveries {
        Objects.requireNonNull(playerId, "playerId");
        // Gson leaves an absent array null; no discoveries is the right reading of it.
        TreeSet<String> sorted = new TreeSet<>();
        for (String id : ids == null ? List.<String>of() : ids) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("discoveries for " + playerId + " hold a blank id;"
                        + " refusing to load rather than guessing what it named");
            }
            sorted.add(id);
        }
        ids = List.copyOf(sorted);
    }

    /** A player with nothing discovered. */
    public static PlayerDiscoveries empty(UUID playerId) {
        return new PlayerDiscoveries(CURRENT_SCHEMA_VERSION, playerId, List.of());
    }

    public boolean contains(String id) {
        return ids.contains(id);
    }

    /** These discoveries with {@code id} added; the same record's contents if it was already there. */
    public PlayerDiscoveries with(String id) {
        TreeSet<String> next = new TreeSet<>(ids);
        next.add(id);
        return new PlayerDiscoveries(schemaVersion, playerId, List.copyOf(next));
    }

    /** Exactly {@code replacement}, whatever was here before: the selftest's restore and the dev command's clear. */
    public PlayerDiscoveries withIds(Collection<String> replacement) {
        return new PlayerDiscoveries(schemaVersion, playerId, List.copyOf(replacement));
    }

    public PlayerDiscoveries withSchemaVersion(int version) {
        return new PlayerDiscoveries(version, playerId, ids);
    }

    public int size() {
        return ids.size();
    }
}
