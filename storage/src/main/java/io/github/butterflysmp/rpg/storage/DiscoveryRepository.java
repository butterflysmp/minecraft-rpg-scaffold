package io.github.butterflysmp.rpg.storage;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The Catalogue's seam (the seat's brief K3, 2026-12-03), in {@link VaultRepository}'s shape: async by contract, and
 * separate from {@link PlayerRepository} for the vault's reason, a different file with a different write rate.
 */
public interface DiscoveryRepository {

    /** Empty if the player has no discoveries file: nothing discovered, not an error. */
    CompletableFuture<Optional<PlayerDiscoveries>> load(UUID playerId);

    CompletableFuture<Void> save(PlayerDiscoveries discoveries);
}
