package io.github.butterflysmp.rpg.core.friend;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * THE FRIEND BOOK (the seat's brief K1 to K4 and K6, 2026-12-21; Ben: "I want to add a new feature, Friends. /Friend
 * add,list,remove,accept,deny", "Saved; offline players too", "Until answered", "/f, limit of 50"). Who is friends with
 * whom, who has asked whom, and each player's last known name.
 *
 * <p><b>AN IMMUTABLE VALUE.</b> No method changes this book: each rule answers a {@link Result} holding its outcome and
 * the book after it (the same book when refused). The paper side publishes the book after each change through ONE
 * {@code volatile} field, so {@link #areFriends} can be asked from any thread with no lock: whoever reads the field holds
 * a whole book that nothing will ever change.
 *
 * <ul>
 *   <li>{@link #add}: refused for himself, a friend, a second ask, and at {@link #LIMIT}. If THAT player's request is
 *       already waiting for him, it accepts it instead (K2).</li>
 *   <li>{@link #accept}: a waiting request makes the two friends both ways at once; refused with no request, or if
 *       either would pass the limit.</li>
 *   <li>{@link #deny}: drops a waiting request. {@link #remove}: ends a friendship for both.</li>
 *   <li>K3 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): a player's friends PLUS the requests he has sent and not had
 *       answered may not pass {@link #LIMIT}, so nobody can queue unlimited requests ({@link #count}).</li>
 *   <li>K4: {@link #seen} records a player's name at each join, so an offline friend is listed and found by name.</li>
 * </ul>
 */
public final class FriendBook {

    /** Ben: "/f, limit of 50". Read by {@link FriendWords} for the limit lines. */
    public static final int LIMIT = 50;

    /**
     * One friendship: ONE fact about two players, held with the lower id first. (A {@code record} is a class whose
     * fields, constructor, equals and hashCode are written for you; the block below runs inside that constructor.)
     */
    public record Pair(UUID a, UUID b) {
        public Pair {
            if (a == null || b == null) throw new IllegalArgumentException("a friendship names two players");
            if (a.equals(b)) throw new IllegalArgumentException("a player cannot be his own friend: " + a);
            if (a.compareTo(b) > 0) {   // canonical order, so one friendship is one value whichever way it was named
                UUID t = a;
                a = b;
                b = t;
            }
        }
    }

    /** A waiting request: {@code from} asked {@code to}. */
    public record Request(UUID from, UUID to) {
        public Request {
            if (from == null || to == null) throw new IllegalArgumentException("a request names two players");
            if (from.equals(to)) throw new IllegalArgumentException("a player cannot ask himself: " + from);
        }
    }

    /** Every answer a verb can get. */
    public enum Outcome {
        REQUESTED, ACCEPTED, DENIED, REMOVED,
        SELF, ALREADY_FRIENDS, ALREADY_ASKED, YOU_AT_LIMIT, THEY_AT_LIMIT, NO_REQUEST, NOT_FRIENDS
    }

    /** A verb's answer: its outcome and the book after it. {@link #changed} says whether anything is to be saved. */
    public record Result(Outcome outcome, FriendBook after) {
        public boolean changed() {
            return outcome == Outcome.REQUESTED || outcome == Outcome.ACCEPTED || outcome == Outcome.DENIED
                    || outcome == Outcome.REMOVED;
        }
    }

    public static final FriendBook EMPTY = new FriendBook(Set.of(), Set.of(), Map.of());

    private static final Comparator<Pair> PAIR_ORDER = Comparator.comparing(Pair::a).thenComparing(Pair::b);
    private static final Comparator<Request> REQUEST_ORDER =
            Comparator.comparing(Request::from).thenComparing(Request::to);

    private final Set<Pair> friendships;
    private final Set<Request> requests;
    private final Map<UUID, String> names;
    /** Derived from {@link #friendships}: each player's friends, both ways. */
    private final Map<UUID, Set<UUID>> friendsOf;

    private FriendBook(Set<Pair> friendships, Set<Request> requests, Map<UUID, String> names) {
        this.friendships = Set.copyOf(friendships);
        this.requests = Set.copyOf(requests);
        this.names = Map.copyOf(names);
        Map<UUID, Set<UUID>> by = new HashMap<>();
        for (Pair p : this.friendships) {
            by.computeIfAbsent(p.a(), k -> new HashSet<>()).add(p.b());
            by.computeIfAbsent(p.b(), k -> new HashSet<>()).add(p.a());
        }
        Map<UUID, Set<UUID>> frozen = new HashMap<>();
        by.forEach((k, v) -> frozen.put(k, Set.copyOf(v)));
        this.friendsOf = Map.copyOf(frozen);
    }

    /**
     * A book from its saved parts. A request between two players who are already friends is dropped (it can only be
     * stale); a self friendship or self request is refused by its record.
     */
    public static FriendBook of(Collection<Pair> friendships, Collection<Request> requests, Map<UUID, String> names) {
        Set<Pair> pairs = new HashSet<>(friendships);
        Set<Request> live = new HashSet<>();
        for (Request r : requests) if (!pairs.contains(new Pair(r.from(), r.to()))) live.add(r);
        return new FriendBook(pairs, live, names);
    }

    // ------------------------------------------------------------------------------------------------ reads

    /** Are these two friends? Nobody is his own friend. Safe from any thread: this book never changes. */
    public boolean areFriends(UUID a, UUID b) {
        return friendsOf(a).contains(b);
    }

    public Set<UUID> friendsOf(UUID player) {
        return friendsOf.getOrDefault(player, Set.of());
    }

    /** Who has asked him, in id order. */
    public List<UUID> incoming(UUID player) {
        return requests.stream().filter(r -> r.to().equals(player)).map(Request::from).sorted().toList();
    }

    /** Whom he has asked, in id order. */
    public List<UUID> outgoing(UUID player) {
        return requests.stream().filter(r -> r.from().equals(player)).map(Request::to).sorted().toList();
    }

    /** K3: what counts against his {@link #LIMIT}: his friends plus the requests he has sent. */
    public int count(UUID player) {
        return friendsOf(player).size() + outgoing(player).size();
    }

    public Optional<String> nameOf(UUID player) {
        return Optional.ofNullable(names.get(player));
    }

    /** K4: a player by his last known name, without regard to case. */
    public Optional<UUID> idByName(String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        return names.entrySet().stream().filter(e -> e.getValue().toLowerCase(Locale.ROOT).equals(wanted))
                .map(Map.Entry::getKey).findFirst();
    }

    /** Every friendship, once each, in a stable order (the saved shape). */
    public List<Pair> friendships() {
        return friendships.stream().sorted(PAIR_ORDER).toList();
    }

    /** Every waiting request, in a stable order (the saved shape). */
    public List<Request> requests() {
        return requests.stream().sorted(REQUEST_ORDER).toList();
    }

    public Map<UUID, String> names() {
        return names;
    }

    // ------------------------------------------------------------------------------------------------ the verbs

    public Result add(UUID me, UUID target) {
        if (me.equals(target)) return refused(Outcome.SELF);
        if (areFriends(me, target)) return refused(Outcome.ALREADY_FRIENDS);
        if (requests.contains(new Request(target, me))) return accept(me, target);   // K2: their ask is waiting
        if (requests.contains(new Request(me, target))) return refused(Outcome.ALREADY_ASKED);
        if (count(me) >= LIMIT) return refused(Outcome.YOU_AT_LIMIT);
        Set<Request> next = new HashSet<>(requests);
        next.add(new Request(me, target));
        return new Result(Outcome.REQUESTED, new FriendBook(friendships, next, names));
    }

    /**
     * {@code me} accepts {@code from}'s waiting request. The limit is read on the book AFTER: the acceptor gains a friend;
     * the requester's count does not rise (his request already counted), so his arm is reached only from a saved file
     * that already holds more than the limit (FriendBookTest.acceptRefusesWhenTheRequesterIsOverTheLimit, its one test).
     */
    public Result accept(UUID me, UUID from) {
        if (!requests.contains(new Request(from, me))) return refused(Outcome.NO_REQUEST);
        Set<Request> nextRequests = new HashSet<>(requests);
        nextRequests.remove(new Request(from, me));
        nextRequests.remove(new Request(me, from));   // an opposite ask, possible only from a loaded file, is spent too
        Set<Pair> nextPairs = new HashSet<>(friendships);
        nextPairs.add(new Pair(me, from));
        FriendBook after = new FriendBook(nextPairs, nextRequests, names);
        if (after.count(me) > LIMIT) return refused(Outcome.YOU_AT_LIMIT);
        if (after.count(from) > LIMIT) return refused(Outcome.THEY_AT_LIMIT);
        return new Result(Outcome.ACCEPTED, after);
    }

    public Result deny(UUID me, UUID from) {
        if (!requests.contains(new Request(from, me))) return refused(Outcome.NO_REQUEST);
        Set<Request> next = new HashSet<>(requests);
        next.remove(new Request(from, me));
        return new Result(Outcome.DENIED, new FriendBook(friendships, next, names));
    }

    public Result remove(UUID me, UUID friend) {
        if (me.equals(friend) || !areFriends(me, friend)) return refused(Outcome.NOT_FRIENDS);
        Set<Pair> next = new HashSet<>(friendships);
        next.remove(new Pair(me, friend));
        return new Result(Outcome.REMOVED, new FriendBook(next, requests, names));
    }

    /**
     * K4: he joined under this name. The same book when nothing changed (so nothing is saved). A name has one holder at a
     * time, so any other record under the same name, without regard to case, is stale and loses it.
     */
    public FriendBook seen(UUID player, String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        Map<UUID, String> next = new HashMap<>(names);
        next.entrySet().removeIf(e -> !e.getKey().equals(player) && e.getValue().toLowerCase(Locale.ROOT).equals(wanted));
        next.put(player, name);
        return next.equals(names) ? this : new FriendBook(friendships, requests, next);
    }

    private Result refused(Outcome o) {
        return new Result(o, this);
    }
}
