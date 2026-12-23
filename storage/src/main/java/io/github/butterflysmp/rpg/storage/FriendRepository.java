package io.github.butterflysmp.rpg.storage;

import java.util.concurrent.CompletableFuture;

/**
 * The friends file's seam (the seat's brief K6, 2026-12-21), in {@link DiscoveryRepository}'s shape: async by contract,
 * and separate from {@link PlayerRepository} because it is not one player's data. A friendship is one fact about TWO
 * players, so it lives in ONE server-wide document ({@link FriendsDocument}) rather than in two player files.
 *
 * <p>Loaded once at enable; a snapshot of the whole book saved after each change.
 */
public interface FriendRepository {

    /**
     * The saved book. No file is an empty book. A file that cannot be read is moved aside under another name (never
     * overwritten), the book is empty, and {@link FriendsLoad#setAside} says what happened; the future fails only when
     * even the move fails, and then nothing may be saved over the file this session.
     */
    CompletableFuture<FriendsLoad> load();

    CompletableFuture<Void> save(FriendsDocument document);
}
