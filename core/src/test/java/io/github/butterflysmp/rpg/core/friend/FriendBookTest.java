package io.github.butterflysmp.rpg.core.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook.Outcome;
import io.github.butterflysmp.rpg.core.friend.FriendBook.Pair;
import io.github.butterflysmp.rpg.core.friend.FriendBook.Request;
import io.github.butterflysmp.rpg.core.friend.FriendBook.Result;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE FRIEND BOOK (the seat's brief K1 to K3, 2026-12-21; Ben: "/Friend add,list,remove,accept,deny", "/f, limit of 50").
 * The book is an immutable value: every rule answers an outcome and the book after it, so each test reads both.
 */
class FriendBookTest {

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3);

    /** A and B friends, by a request and its accept. */
    private static FriendBook friends(FriendBook book, UUID a, UUID b) {
        Result asked = book.add(a, b);
        assertEquals(Outcome.REQUESTED, asked.outcome());
        Result accepted = asked.after().accept(b, a);
        assertEquals(Outcome.ACCEPTED, accepted.outcome());
        return accepted.after();
    }

    // ---- K2 add

    @Test
    void addAsksAndTheRequestWaitsOnBothSides() {
        Result r = FriendBook.EMPTY.add(A, B);
        assertEquals(Outcome.REQUESTED, r.outcome());
        assertTrue(r.changed());
        assertEquals(List.of(A), r.after().incoming(B));
        assertEquals(List.of(B), r.after().outgoing(A));
        assertFalse(r.after().areFriends(A, B), "a request is not a friendship");
        assertTrue(FriendBook.EMPTY.incoming(B).isEmpty(), "the old book is untouched: it is a value");
    }

    @Test
    void addRefusesYourself() {
        Result r = FriendBook.EMPTY.add(A, A);
        assertEquals(Outcome.SELF, r.outcome());
        assertFalse(r.changed());
        assertSame(FriendBook.EMPTY, r.after());
    }

    @Test
    void addRefusesAFriend() {
        FriendBook book = friends(FriendBook.EMPTY, A, B);
        assertEquals(Outcome.ALREADY_FRIENDS, book.add(A, B).outcome());
        assertEquals(Outcome.ALREADY_FRIENDS, book.add(B, A).outcome());
    }

    @Test
    void addRefusesASecondAsk() {
        FriendBook book = FriendBook.EMPTY.add(A, B).after();
        Result r = book.add(A, B);
        assertEquals(Outcome.ALREADY_ASKED, r.outcome());
        assertSame(book, r.after());
    }

    /** K2: "If THAT player's request is already waiting for you, it accepts it instead." */
    @Test
    void addAcceptsTheirWaitingRequestInstead() {
        FriendBook book = FriendBook.EMPTY.add(A, B).after();
        Result r = book.add(B, A);
        assertEquals(Outcome.ACCEPTED, r.outcome());
        assertTrue(r.after().areFriends(A, B));
        assertTrue(r.after().areFriends(B, A));
        assertTrue(r.after().incoming(B).isEmpty(), "the request is spent");
        assertTrue(r.after().outgoing(A).isEmpty());
    }

    // ---- K2 accept and deny

    @Test
    void acceptMakesFriendsBothWaysAtOnce() {
        FriendBook book = FriendBook.EMPTY.add(A, B).after();
        Result r = book.accept(B, A);
        assertEquals(Outcome.ACCEPTED, r.outcome());
        assertTrue(r.after().areFriends(A, B));
        assertTrue(r.after().areFriends(B, A));
        assertEquals(Set.of(B), r.after().friendsOf(A));
        assertEquals(Set.of(A), r.after().friendsOf(B));
        assertTrue(r.after().incoming(B).isEmpty());
    }

    @Test
    void acceptRefusesWithNoRequest() {
        assertEquals(Outcome.NO_REQUEST, FriendBook.EMPTY.accept(B, A).outcome());
        // The request runs the other way: B asked A, so B cannot accept A.
        FriendBook book = FriendBook.EMPTY.add(B, A).after();
        assertEquals(Outcome.NO_REQUEST, book.accept(B, A).outcome());
    }

    @Test
    void denyDropsTheRequestAndMakesNoFriend() {
        FriendBook book = FriendBook.EMPTY.add(A, B).after();
        Result r = book.deny(B, A);
        assertEquals(Outcome.DENIED, r.outcome());
        assertTrue(r.changed());
        assertFalse(r.after().areFriends(A, B));
        assertTrue(r.after().incoming(B).isEmpty());
        assertTrue(r.after().outgoing(A).isEmpty());
        assertEquals(Outcome.REQUESTED, r.after().add(A, B).outcome(), "he may ask again");
    }

    @Test
    void denyRefusesWithNoRequest() {
        Result r = FriendBook.EMPTY.deny(B, A);
        assertEquals(Outcome.NO_REQUEST, r.outcome());
        assertFalse(r.changed());
    }

    // ---- K2 remove

    @Test
    void removeEndsItForBoth() {
        FriendBook book = friends(FriendBook.EMPTY, A, B);
        Result r = book.remove(B, A);
        assertEquals(Outcome.REMOVED, r.outcome());
        assertFalse(r.after().areFriends(A, B));
        assertFalse(r.after().areFriends(B, A));
        assertTrue(r.after().friendsOf(A).isEmpty());
        assertTrue(r.after().friendsOf(B).isEmpty());
    }

    @Test
    void removeRefusesANonFriend() {
        assertEquals(Outcome.NOT_FRIENDS, FriendBook.EMPTY.remove(A, B).outcome());
        FriendBook asked = FriendBook.EMPTY.add(A, B).after();
        assertEquals(Outcome.NOT_FRIENDS, asked.remove(A, B).outcome(), "a waiting request is not a friendship");
    }

    // ---- K3 the limit

    /** A book where A has {@code friends} friends and {@code sent} requests waiting on others. */
    private static FriendBook loaded(UUID who, int friends, int sent) {
        List<Pair> pairs = new ArrayList<>();
        List<Request> requests = new ArrayList<>();
        for (int i = 0; i < friends; i++) pairs.add(new Pair(who, new UUID(1, i)));
        for (int i = 0; i < sent; i++) requests.add(new Request(who, new UUID(2, i)));
        return FriendBook.of(pairs, requests, Map.of());
    }

    @Test
    void theLimitIsFiftyAndCountsFriendsPlusSentRequests() {
        assertEquals(50, FriendBook.LIMIT);
        FriendBook book = loaded(A, 40, 9);
        assertEquals(49, book.count(A));
        Result fiftieth = book.add(A, B);
        assertEquals(Outcome.REQUESTED, fiftieth.outcome(), "the 50th place may be taken");
        assertEquals(50, fiftieth.after().count(A));
        assertEquals(Outcome.YOU_AT_LIMIT, fiftieth.after().add(A, C).outcome(), "the 51st may not");
        // Friends alone below 50: it is the sent requests that fill the count.
        assertEquals(Outcome.YOU_AT_LIMIT, loaded(A, 0, 50).add(A, B).outcome());
        assertEquals(Outcome.YOU_AT_LIMIT, loaded(A, 50, 0).add(A, B).outcome());
    }

    @Test
    void acceptRefusesWhenTheAcceptorIsAtTheLimit() {
        FriendBook book = loaded(A, 50, 0).add(B, A).after();
        Result r = book.accept(A, B);
        assertEquals(Outcome.YOU_AT_LIMIT, r.outcome());
        assertSame(book, r.after(), "nothing changes; the request still waits");
        assertEquals(List.of(B), book.incoming(A));
        // The same through add: add's accept is the same rule.
        assertEquals(Outcome.YOU_AT_LIMIT, book.add(A, B).outcome());
    }

    /**
     * The requester's side. ONLY THIS TEST REACHES IT: through the commands the requester's own request already counts
     * against his 50, so his count never rises at an accept. It is reached by a saved file holding more than the limit
     * (hand-edited, or written under a larger limit), so the book is built from one.
     */
    @Test
    void acceptRefusesWhenTheRequesterIsOverTheLimit() {
        List<Pair> pairs = new ArrayList<>();
        for (int i = 0; i < 50; i++) pairs.add(new Pair(B, new UUID(1, i)));
        FriendBook book = FriendBook.of(pairs, List.of(new Request(B, A)), Map.of());
        assertEquals(51, book.count(B));
        Result r = book.accept(A, B);
        assertEquals(Outcome.THEY_AT_LIMIT, r.outcome());
        assertSame(book, r.after());
    }

    // ---- K4 names

    @Test
    void namesAreRecordedAtJoinAndFoundWithoutRegardToCase() {
        FriendBook book = FriendBook.EMPTY.seen(A, "Ben");
        assertEquals(Optional.of("Ben"), book.nameOf(A));
        assertEquals(Optional.of(A), book.idByName("ben"));
        assertEquals(Optional.of(A), book.idByName("BEN"));
        assertEquals(Optional.empty(), book.idByName("Ann"));
        assertSame(book, book.seen(A, "Ben"), "an unchanged name is no change, so nothing is saved");
        FriendBook renamed = book.seen(A, "Benjamin");
        assertEquals(Optional.of("Benjamin"), renamed.nameOf(A));
        assertEquals(Optional.empty(), renamed.idByName("Ben"));
    }

    /** A name has one holder at a time: a player who joins under a name takes it from a stale record. */
    @Test
    void aNameTakenByANewHolderLeavesTheOldRecord() {
        FriendBook book = FriendBook.EMPTY.seen(A, "Ben").seen(B, "ben");
        assertEquals(Optional.of(B), book.idByName("Ben"));
        assertEquals(Optional.empty(), book.nameOf(A));
    }

    // ---- K6 the snapshot's shape and its round trip

    @Test
    void ofBuildsTheSameBookItsPartsDescribe() {
        FriendBook book = friends(FriendBook.EMPTY, B, A).add(C, A).after().seen(A, "Ann").seen(C, "Cy");
        FriendBook again = FriendBook.of(book.friendships(), book.requests(), book.names());
        assertEquals(book.friendships(), again.friendships());
        assertEquals(book.requests(), again.requests());
        assertEquals(book.names(), again.names());
        assertEquals(List.of(new Pair(A, B)), book.friendships(), "one fact, stored once, lower id first");
        assertEquals(List.of(new Request(C, A)), book.requests());
    }

    @Test
    void ofRefusesASelfFriendshipOrSelfRequest() {
        assertThrows(IllegalArgumentException.class, () -> FriendBook.of(List.of(new Pair(A, A)), List.of(), Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> FriendBook.of(List.of(), List.of(new Request(A, A)), Map.of()));
    }

    @Test
    void ofDropsARequestBetweenFriends() {
        FriendBook book = FriendBook.of(List.of(new Pair(A, B)), List.of(new Request(A, B)), Map.of());
        assertTrue(book.requests().isEmpty());
    }

    @Test
    void anAcceptAlsoSpendsAnOppositeRequestFromALoadedFile() {
        FriendBook book = FriendBook.of(List.of(), List.of(new Request(A, B), new Request(B, A)), Map.of());
        Result r = book.accept(A, B);
        assertEquals(Outcome.ACCEPTED, r.outcome());
        assertTrue(r.after().requests().isEmpty());
    }

    @Test
    void theReadsAreSafeOnAnEmptyBook() {
        assertFalse(FriendBook.EMPTY.areFriends(A, B));
        assertFalse(FriendBook.EMPTY.areFriends(A, A), "nobody is his own friend");
        assertTrue(FriendBook.EMPTY.friendsOf(A).isEmpty());
        assertEquals(0, FriendBook.EMPTY.count(A));
    }
}
