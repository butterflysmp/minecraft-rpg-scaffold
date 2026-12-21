package io.github.butterflysmp.rpg.core.friend;

import io.github.butterflysmp.rpg.core.friend.FriendLookup.Known;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * K4, WHO CAN BE ASKED (the seat's brief, 2026-12-21): an online player by exact name; else the book's own last-known
 * names, without regard to case; else the server's cached player who has played before. Never a web lookup: the two
 * server sources are functions here, and the paper side passes the cached, non-blocking calls.
 */
class FriendLookupTest {

    private static final UUID ONLINE = new UUID(0, 1), BOOKED = new UUID(0, 2), CACHED = new UUID(0, 3);

    private static Function<String, Optional<Known>> from(Map<String, Known> m) {
        return name -> Optional.ofNullable(m.get(name));
    }

    private static final FriendBook BOOK = FriendBook.EMPTY.seen(BOOKED, "Bo");

    @Test
    void anOnlinePlayerFirst() {
        Known online = new Known(ONLINE, "Bo");
        Known found = FriendLookup.resolve("Bo", from(Map.of("Bo", online)), BOOK,
                from(Map.of("Bo", new Known(CACHED, "Bo")))).orElseThrow();
        assertEquals(online, found, "the online player wins over the book and the cache");
    }

    @Test
    void elseTheBooksNameWithoutRegardToCase() {
        Known found = FriendLookup.resolve("bO", from(Map.of()), BOOK,
                from(Map.of("bO", new Known(CACHED, "bO")))).orElseThrow();
        assertEquals(new Known(BOOKED, "Bo"), found, "the book wins over the cache, and shows its own spelling");
    }

    @Test
    void elseTheServersCache() {
        Known cached = new Known(CACHED, "Cy");
        assertEquals(Optional.of(cached), FriendLookup.resolve("Cy", from(Map.of()), BOOK, from(Map.of("Cy", cached))));
    }

    @Test
    void elseNoSuchPlayerKnown() {
        assertEquals(Optional.empty(), FriendLookup.resolve("Zed", from(Map.of()), BOOK, from(Map.of())));
    }
}
