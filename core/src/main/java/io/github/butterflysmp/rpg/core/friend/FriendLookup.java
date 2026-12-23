package io.github.butterflysmp.rpg.core.friend;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * K4, WHO CAN BE ASKED (the seat's brief, 2026-12-21): anyone the server can name without a network lookup, in this
 * order. The two server sources are passed in, so the order is a pure rule with its own test (FriendLookupTest).
 */
public final class FriendLookup {

    private FriendLookup() {}

    /** A player the server can name: his id and his name as it is to be shown. */
    public record Known(UUID id, String name) {}

    /**
     * @param name         as typed
     * @param onlineExact  an online player by exact name
     * @param book         the friend book, whose last-known names are matched without regard to case
     * @param cachedPlayed the server's cached player by name, only if he has played before; NEVER a call that can block
     *                     on a web lookup
     * @return the player, or empty for "no such player known"
     */
    public static Optional<Known> resolve(String name, Function<String, Optional<Known>> onlineExact, FriendBook book,
                                          Function<String, Optional<Known>> cachedPlayed) {
        Optional<Known> online = onlineExact.apply(name);
        if (online.isPresent()) return online;
        Optional<Known> booked = book.idByName(name).map(id -> new Known(id, book.nameOf(id).orElse(name)));
        if (booked.isPresent()) return booked;
        return cachedPlayed.apply(name);
    }
}
