package io.github.butterflysmp.rpg.storage;

import io.github.butterflysmp.rpg.core.friend.FriendBook;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * THE FRIENDS FILE (the seat's brief K6, 2026-12-21): ONE document for the whole server, {@code friends.json}. A
 * friendship is one fact about two players, so it is written ONCE here, never into two player files where a crash
 * between the two writes would leave them disagreeing. The waiting requests and each player's last known name ride in
 * the same document, so one write moves the whole book.
 *
 * <p>Its own small records rather than core's, so a rename in {@code FriendBook} never changes the file's shape.
 *
 * @param schemaVersion {@link #CURRENT_SCHEMA_VERSION} for anything this build writes (1 from the first day)
 * @param friendships   each friendship once
 * @param requests      each waiting request: {@code from} asked {@code to}
 * @param names         each player's last known name
 */
public record FriendsDocument(int schemaVersion, List<Friendship> friendships, List<Waiting> requests,
                              List<KnownName> names) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public record Friendship(UUID a, UUID b) {
        public Friendship {
            if (a == null || b == null) throw new IllegalArgumentException("a friendship with a missing player");
            if (a.equals(b)) throw new IllegalArgumentException("a player listed as his own friend: " + a);
        }
    }

    public record Waiting(UUID from, UUID to) {
        public Waiting {
            if (from == null || to == null) throw new IllegalArgumentException("a request with a missing player");
            if (from.equals(to)) throw new IllegalArgumentException("a player listed as asking himself: " + from);
        }
    }

    public record KnownName(UUID id, String name) {
        public KnownName {
            if (id == null || name == null || name.isBlank()) {
                throw new IllegalArgumentException("a known name with a missing id or a blank name");
            }
        }
    }

    public FriendsDocument {
        // Gson leaves an absent array null; nothing is the right reading of it.
        friendships = friendships == null ? List.of() : List.copyOf(friendships);
        requests = requests == null ? List.of() : List.copyOf(requests);
        names = names == null ? List.of() : List.copyOf(names);
    }

    public static FriendsDocument empty() {
        return new FriendsDocument(CURRENT_SCHEMA_VERSION, List.of(), List.of(), List.of());
    }

    /** The book as it is to be written, in its own stable order (so two saves of one book are one file). */
    public static FriendsDocument from(FriendBook book) {
        return new FriendsDocument(CURRENT_SCHEMA_VERSION,
                book.friendships().stream().map(p -> new Friendship(p.a(), p.b())).toList(),
                book.requests().stream().map(r -> new Waiting(r.from(), r.to())).toList(),
                book.names().entrySet().stream().sorted(Map.Entry.comparingByKey())
                        .map(e -> new KnownName(e.getKey(), e.getValue())).toList());
    }

    public FriendBook toBook() {
        Map<UUID, String> byId = new HashMap<>();
        for (KnownName n : names) byId.put(n.id(), n.name());
        return FriendBook.of(
                friendships.stream().map(f -> new FriendBook.Pair(f.a(), f.b())).toList(),
                requests.stream().map(w -> new FriendBook.Request(w.from(), w.to())).toList(),
                byId);
    }

    public FriendsDocument withSchemaVersion(int version) {
        return new FriendsDocument(version, friendships, requests, names);
    }
}
