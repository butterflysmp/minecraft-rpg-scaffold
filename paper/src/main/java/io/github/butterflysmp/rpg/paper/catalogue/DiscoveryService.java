package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.storage.DiscoveryRepository;
import io.github.butterflysmp.rpg.storage.PlayerDiscoveries;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * EACH ONLINE PLAYER'S DISCOVERIES, loaded at join and saved on change (the seat's brief K3, 2026-12-03), in
 * {@code VaultService}'s shape.
 *
 * <p><b>READ 2026-12-03, how the others flush:</b> the vault, the accessories and the builds all write through on every
 * change and drop the player at quit with no write of their own. Only the vault also saves at disable
 * ({@code VaultService.saveAllAndClear}), so its last write is ISSUED and awaited before the storage executor drains.
 * This does the vault's: write-through, nothing at quit, {@link #saveAllAndClear} at disable.
 *
 * <p><b>A failed write is logged and NOT poisoning</b> (CC'S CALL; the vault poisons): every save writes the whole set,
 * so the next discovery's save carries everything a failed one missed, and a discovery cannot be lost the way a vault
 * item can. The record in memory keeps the discovery either way.
 *
 * <p>Before the file has loaded, {@link #add} refuses (returns false) and the discovery is not recorded: the join's
 * catch-up, which runs once the load settles, reads what he carries then.
 */
public final class DiscoveryService {

    private final DiscoveryRepository repository;
    private final Logger log;

    private final Map<UUID, CompletableFuture<PlayerDiscoveries>> loaded = new ConcurrentHashMap<>();

    public DiscoveryService(DiscoveryRepository repository, Logger log) {
        this.repository = repository;
        this.log = log;
    }

    /** Start loading his file. A file that will not load is logged, and his discoveries are untouched this session. */
    public void onJoin(UUID playerId) {
        CompletableFuture<PlayerDiscoveries> loading = repository.load(playerId)
                .thenApply(found -> found.orElseGet(() -> PlayerDiscoveries.empty(playerId)));
        loading.exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to load Catalogue discoveries for " + playerId
                    + "; nothing will be discovered or written for them this session", error);
            return null;
        });
        loaded.put(playerId, loading);
    }

    /** Forget him. Every change was already written through when it was made. */
    public void onQuit(UUID playerId) {
        loaded.remove(playerId);
    }

    /** Run {@code action} once his file has settled: his discoveries, or empty if it failed or he is not tracked. */
    public void whenSettled(UUID playerId, Consumer<Optional<PlayerDiscoveries>> action) {
        CompletableFuture<PlayerDiscoveries> loading = loaded.get(playerId);
        if (loading == null) {
            action.accept(Optional.empty());
            return;
        }
        loading.whenComplete((d, error) -> action.accept(error == null ? Optional.ofNullable(d) : Optional.empty()));
    }

    /** His discoveries, if loaded; empty while loading, after a failed load, or for a player not tracked. */
    public Optional<PlayerDiscoveries> discoveries(UUID playerId) {
        CompletableFuture<PlayerDiscoveries> loading = loaded.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) return Optional.empty();
        return Optional.ofNullable(loading.getNow(null));
    }

    /**
     * Record {@code id} as discovered and write the set through.
     *
     * @return true when this recorded a NEW discovery; false when it was already discovered or his file has not loaded
     */
    public boolean add(UUID playerId, String id) {
        Optional<PlayerDiscoveries> current = discoveries(playerId);
        if (current.isEmpty() || current.get().contains(id)) return false;
        PlayerDiscoveries updated = current.get().with(id);
        loaded.put(playerId, CompletableFuture.completedFuture(updated));
        save(updated, ok -> { });
        return true;
    }

    /**
     * Replace his discoveries with exactly {@code ids} and write them through: the selftest's restore and the dev
     * command's clear and add.
     *
     * @return false, and nothing written, when his file has not loaded
     */
    public boolean replace(UUID playerId, Collection<String> ids, Consumer<Boolean> onSettled) {
        Optional<PlayerDiscoveries> current = discoveries(playerId);
        if (current.isEmpty()) return false;
        PlayerDiscoveries updated = current.get().withIds(ids);
        loaded.put(playerId, CompletableFuture.completedFuture(updated));
        save(updated, onSettled);
        return true;
    }

    private void save(PlayerDiscoveries d, Consumer<Boolean> onSettled) {
        repository.save(d).whenComplete((ignored, error) -> {
            if (error != null) {
                log.log(Level.SEVERE, "Failed to save Catalogue discoveries for " + d.playerId() + " (" + d.size()
                        + " ids); they are kept in memory and the next save writes them all", error);
            }
            onSettled.accept(error == null);
        });
    }

    /**
     * At disable: write every tracked player's set and stop tracking them. Write-through means the file already holds
     * it; this makes the last write ISSUED and awaited before the storage executor drains (the vault's reason).
     */
    public CompletableFuture<Void> saveAllAndClear() {
        CompletableFuture<?>[] pending = loaded.keySet().stream().toList().stream()
                .map(id -> {
                    CompletableFuture<PlayerDiscoveries> loading = loaded.remove(id);
                    if (loading == null || (loading.isDone() && loading.isCompletedExceptionally())) {
                        return CompletableFuture.completedFuture(null);
                    }
                    return loading.thenCompose(repository::save).exceptionally(error -> {
                        log.log(Level.SEVERE, "Failed to save Catalogue discoveries for " + id + " during shutdown",
                                error);
                        return null;
                    });
                })
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(pending);
    }
}
