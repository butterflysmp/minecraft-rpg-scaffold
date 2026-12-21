package io.github.butterflysmp.rpg.storage;

import io.github.butterflysmp.rpg.core.friend.FriendBook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K6, THE FRIENDS FILE (the seat's brief, 2026-12-21), on a REAL file in a temp folder: ONE document for the whole
 * server, because a friendship is one fact about two players and must not be written into two player files.
 */
class FileFriendRepositoryTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID C = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    private Path file() {
        return dir.resolve("friends.json");
    }

    private FileFriendRepository repo() {
        return new FileFriendRepository(file(), DIRECT);
    }

    private static FriendBook sample() {
        FriendBook book = FriendBook.EMPTY.add(A, B).after().accept(B, A).after();
        return book.add(C, A).after().seen(A, "Ann").seen(B, "Bo").seen(C, "Cy");
    }

    /** No file is an empty book, not an error, and nothing is set aside. */
    @Test
    void noFileIsAnEmptyBook() {
        FriendsLoad loaded = repo().load().join();
        assertEquals(FriendsDocument.empty(), loaded.document());
        assertTrue(loaded.setAside().isEmpty());
    }

    /** Friendships AND waiting requests AND names survive a save and a load (a restart). */
    @Test
    void whatIsSavedIsWhatLoads() {
        FriendBook book = sample();
        repo().save(FriendsDocument.from(book)).join();
        FriendsLoad loaded = repo().load().join();
        assertTrue(loaded.setAside().isEmpty());
        FriendBook back = loaded.document().toBook();
        assertTrue(back.areFriends(A, B));
        assertTrue(back.areFriends(B, A));
        assertEquals(List.of(C), back.incoming(A), "the waiting request survives");
        assertEquals(Map.of(A, "Ann", B, "Bo", C, "Cy"), back.names());
        assertEquals(book.friendships(), back.friendships());
        assertEquals(book.requests(), back.requests());
        assertFalse(Files.exists(dir.resolve("friends.json.tmp")), "the temp file is moved, not left");
    }

    /** A schema version of 1 from the first day, and one friendship written ONCE. */
    @Test
    void theFileCarriesVersionOneAndEachFriendshipOnce() throws IOException {
        repo().save(FriendsDocument.from(sample())).join();
        String onDisk = Files.readString(file(), StandardCharsets.UTF_8);
        assertTrue(onDisk.contains("\"schemaVersion\": 1"), onDisk);
        assertEquals(1, count(onDisk, "\"a\": \"" + A + "\""), onDisk);
        assertEquals(0, count(onDisk, "\"a\": \"" + B + "\""), "never the mirror of the same friendship: " + onDisk);
    }

    /** K6: a corrupt file starts an EMPTY book, the bad file is kept aside under another name, and the load says so. */
    @Test
    void aCorruptFileIsSetAsideAndTheBookStartsEmpty() throws IOException {
        Files.writeString(file(), "{ this is not json", StandardCharsets.UTF_8);
        FriendsLoad loaded = repo().load().join();
        assertEquals(FriendsDocument.empty(), loaded.document());
        Path aside = dir.resolve("friends.json.unreadable-1");
        assertEquals("{ this is not json", Files.readString(aside, StandardCharsets.UTF_8), "kept, byte for byte");
        assertFalse(Files.exists(file()), "moved, so the next save cannot write over it");
        String said = loaded.setAside().orElseThrow();
        assertTrue(said.contains("friends.json.unreadable-1"), said);
        assertTrue(said.contains("not valid JSON"), said);
    }

    /** A second bad file never overwrites the first one set aside. */
    @Test
    void aSecondBadFileNeverOverwritesTheFirst() throws IOException {
        Files.writeString(file(), "first bad", StandardCharsets.UTF_8);
        repo().load().join();
        Files.writeString(file(), "second bad", StandardCharsets.UTF_8);
        FriendsLoad loaded = repo().load().join();
        assertEquals("first bad", Files.readString(dir.resolve("friends.json.unreadable-1"), StandardCharsets.UTF_8));
        assertEquals("second bad", Files.readString(dir.resolve("friends.json.unreadable-2"), StandardCharsets.UTF_8));
        assertTrue(loaded.setAside().orElseThrow().contains("friends.json.unreadable-2"));
    }

    /** Valid JSON that names a player his own friend is structurally bad: set aside too. */
    @Test
    void aStructurallyBadFileIsSetAside() throws IOException {
        Files.writeString(file(), """
                {"schemaVersion":1,"friendships":[{"a":"%s","b":"%s"}],"requests":[],"names":[]}
                """.formatted(A, A), StandardCharsets.UTF_8);
        FriendsLoad loaded = repo().load().join();
        assertEquals(FriendsDocument.empty(), loaded.document());
        assertTrue(Files.exists(dir.resolve("friends.json.unreadable-1")));
        assertTrue(loaded.setAside().orElseThrow().contains("structurally invalid"), loaded.setAside().get());
    }

    /** A file from a newer build is not read by this one, and not overwritten either. */
    @Test
    void aNewerSchemaIsSetAsideNotRead() throws IOException {
        Files.writeString(file(), "{\"schemaVersion\":2,\"friendships\":[],\"requests\":[],\"names\":[]}",
                StandardCharsets.UTF_8);
        FriendsLoad loaded = repo().load().join();
        assertEquals(FriendsDocument.empty(), loaded.document());
        assertTrue(Files.exists(dir.resolve("friends.json.unreadable-1")));
        assertTrue(loaded.setAside().orElseThrow().contains("schema version 2"), loaded.setAside().get());
    }

    /** Gson leaves an absent array null; a file with no lists, and a version-0 file, read as empty and are stamped 1. */
    @Test
    void absentListsAreEmptyAndVersionZeroIsStamped() throws IOException {
        Files.writeString(file(), "{}", StandardCharsets.UTF_8);
        FriendsLoad loaded = repo().load().join();
        assertTrue(loaded.setAside().isEmpty());
        assertEquals(FriendsDocument.empty(), loaded.document());
        assertEquals(1, loaded.document().schemaVersion());
    }

    private static int count(String text, String needle) {
        int n = 0;
        for (int i = text.indexOf(needle); i >= 0; i = text.indexOf(needle, i + 1)) n++;
        return n;
    }
}
