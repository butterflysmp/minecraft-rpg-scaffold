package io.github.butterflysmp.rpg.paper.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook;
import io.github.butterflysmp.rpg.core.friend.FriendBook.Outcome;
import io.github.butterflysmp.rpg.core.friend.FriendWords;
import io.github.butterflysmp.rpg.storage.FriendRepository;
import io.github.butterflysmp.rpg.storage.FriendsDocument;
import io.github.butterflysmp.rpg.storage.FriendsLoad;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K6, THE LIVE BOOK AND ITS SAVES (the seat's brief, 2026-12-21): published through one volatile reference, a snapshot
 * saved after each change, a failed save logged with the live book kept, a bad load starting empty. No Bukkit: the
 * service's book side takes a repository and a logger, and the join's reminder a plain consumer.
 */
class FriendServiceTest {

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2);

    /** A repository the test drives: what it loads, whether a save fails, and every document it was asked to save. */
    private static final class FakeRepo implements FriendRepository {
        CompletableFuture<FriendsLoad> load = CompletableFuture.completedFuture(
                new FriendsLoad(FriendsDocument.empty(), Optional.empty()));
        boolean failSaves;
        final List<FriendsDocument> saved = new ArrayList<>();

        @Override public CompletableFuture<FriendsLoad> load() { return load; }

        @Override public CompletableFuture<Void> save(FriendsDocument document) {
            saved.add(document);
            return failSaves ? CompletableFuture.failedFuture(new java.io.IOException("disk full"))
                    : CompletableFuture.completedFuture(null);
        }
    }

    private final List<LogRecord> logged = new ArrayList<>();

    private Logger logger() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { logged.add(r); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private FriendService service(FakeRepo repo) {
        FriendService s = new FriendService(repo, logger(), id -> id.toString());
        s.load(5);
        return s;
    }

    private List<String> severe() {
        return logged.stream().filter(r -> r.getLevel() == Level.SEVERE).map(LogRecord::getMessage).toList();
    }

    @Test
    void aChangeIsPublishedAndItsSnapshotSaved() {
        FakeRepo repo = new FakeRepo();
        FriendService s = service(repo);
        FriendBook before = s.book();
        FriendBook.Result r = s.apply(b -> b.add(A, B));
        assertEquals(Outcome.REQUESTED, r.outcome());
        assertSame(r.after(), s.book(), "the book after is the one published");
        assertEquals(List.of(A), s.book().incoming(B));
        assertTrue(before.incoming(B).isEmpty(), "a reader holding the old snapshot sees it unchanged");
        assertEquals(List.of(FriendsDocument.from(s.book())), repo.saved, "one save, of the whole book after");
        s.apply(b -> b.accept(B, A));
        assertTrue(s.areFriends(A, B));
        assertTrue(s.areFriends(B, A));
        assertEquals(2, repo.saved.size());
    }

    @Test
    void aRefusalPublishesAndSavesNothing() {
        FakeRepo repo = new FakeRepo();
        FriendService s = service(repo);
        FriendBook before = s.book();
        assertEquals(Outcome.SELF, s.apply(b -> b.add(A, A)).outcome());
        assertSame(before, s.book());
        assertTrue(repo.saved.isEmpty());
    }

    @Test
    void aFailedSaveIsLoggedAndTheLiveBookIsKept() {
        FakeRepo repo = new FakeRepo();
        repo.failSaves = true;
        FriendService s = service(repo);
        s.apply(b -> b.add(A, B));
        assertEquals(List.of(A), s.book().incoming(B), "kept");
        assertEquals(1, severe().size(), severe().toString());
        assertTrue(severe().get(0).startsWith("Failed to save the friends file"), severe().get(0));
    }

    @Test
    void aFileSetAsideIsSaidLoudlyAndTheBookStartsEmptyAndSaves() {
        FakeRepo repo = new FakeRepo();
        repo.load = CompletableFuture.completedFuture(new FriendsLoad(FriendsDocument.empty(),
                Optional.of("The friends file is not valid JSON. It was moved aside to friends.json.unreadable-1")));
        FriendService s = service(repo);
        assertTrue(s.book().friendships().isEmpty() && s.book().requests().isEmpty());
        assertEquals(List.of("The friends file is not valid JSON. It was moved aside to friends.json.unreadable-1"),
                severe());
        s.apply(b -> b.add(A, B));
        assertEquals(1, repo.saved.size(), "the bad file is out of the way, so saving goes on");
    }

    @Test
    void aLoadThatFailsStartsEmptyAndRefusesToSave() {
        FakeRepo repo = new FakeRepo();
        repo.load = CompletableFuture.failedFuture(new IllegalStateException("could not be moved aside"));
        FriendService s = service(repo);
        assertTrue(s.book().friendships().isEmpty());
        assertEquals(1, severe().size());
        assertTrue(severe().get(0).startsWith("Refusing to save the friends file this session"), severe().get(0));
        s.apply(b -> b.add(A, B));
        assertEquals(List.of(A), s.book().incoming(B), "the commands still work, in memory");
        assertTrue(repo.saved.isEmpty(), "nothing is written over a file that could not be read or moved");
    }

    @Test
    void aLoadedBookIsTheOneOnDisk() {
        FakeRepo repo = new FakeRepo();
        FriendBook saved = FriendBook.EMPTY.add(A, B).after().accept(B, A).after().seen(A, "Ann");
        repo.load = CompletableFuture.completedFuture(new FriendsLoad(FriendsDocument.from(saved), Optional.empty()));
        FriendService s = service(repo);
        assertTrue(s.areFriends(A, B));
        assertEquals("Ann", s.displayName(A));
        assertEquals(B.toString(), s.displayName(B), "an id the book cannot name falls back");
    }

    /** K4 and K5: a join records his name (and saves it), and one reminder line names who is waiting. */
    @Test
    void aJoinRecordsHisNameAndRemindsHimOfWaitingRequests() {
        FakeRepo repo = new FakeRepo();
        FriendService s = service(repo);
        List<FriendWords.Msg> told = new ArrayList<>();
        s.joined(A, "Ann", told::add);
        assertEquals(Optional.of("Ann"), s.book().nameOf(A));
        assertEquals(1, repo.saved.size(), "a new name is saved");
        assertTrue(told.isEmpty(), "nothing waiting, nothing said");

        s.apply(b -> b.add(A, B));
        s.joined(B, "Bo", told::add);
        assertEquals(List.of(FriendWords.loginReminder(List.of("Ann")).orElseThrow()), told);

        int saves = repo.saved.size();
        s.joined(B, "Bo", m -> {});
        assertEquals(saves, repo.saved.size(), "an unchanged name saves nothing");
    }

    /** No interference between the reminder and the request: a reminder never answers or drops anything. */
    @Test
    void theReminderChangesNothing() {
        FakeRepo repo = new FakeRepo();
        FriendService s = service(repo);
        s.apply(b -> b.add(A, B));
        s.joined(B, "Bo", m -> {});
        assertEquals(List.of(A), s.book().incoming(B));
        assertFalse(s.areFriends(A, B));
    }
}
