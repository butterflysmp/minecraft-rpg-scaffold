package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K3, THE DISCOVERIES FILE (the seat's brief, 2026-12-03), on a REAL file in a temp folder. Each test names the rule it
 * holds. {@code oneDiscoveryIsOnDisk_byItsId} is the test CT6 cites if no in-game verb can read the file.
 */
class FileDiscoveryRepositoryTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;
    private static final UUID PLAYER = UUID.fromString("0b1c2d3e-4f50-4617-8a9b-acbdcedf0f10");

    private FileDiscoveryRepository repo() {
        return new FileDiscoveryRepository(dir, DIRECT);
    }

    /** No file is nothing discovered, not an error. */
    @Test
    void noFileMeansNothingDiscovered() {
        assertEquals(Optional.empty(), repo().load(PLAYER).join());
    }

    /** What is saved is what loads, sorted and one of each, and the temp file is moved, not left. */
    @Test
    void whatIsSavedIsWhatLoads_andTheTempFileIsGone() {
        PlayerDiscoveries saved = PlayerDiscoveries.empty(PLAYER).with("iron_sword").with("boltor").with("iron_sword");
        repo().save(saved).join();
        PlayerDiscoveries loaded = repo().load(PLAYER).join().orElseThrow();
        assertEquals(saved, loaded);
        assertEquals(List.of("boltor", "iron_sword"), loaded.ids(), "sorted, one of each");
        assertTrue(Files.exists(dir.resolve(PLAYER + ".json")));
        assertFalse(Files.exists(dir.resolve(PLAYER + ".json.tmp")), "the temp file is moved, not left");
    }

    /** CT6's unit witness: one discovery reaches the file on disk as its id, in the JSON a person can read. */
    @Test
    void oneDiscoveryIsOnDisk_byItsId() throws IOException {
        repo().save(PlayerDiscoveries.empty(PLAYER).with("knell_beam")).join();
        String onDisk = Files.readString(dir.resolve(PLAYER + ".json"), StandardCharsets.UTF_8);
        assertTrue(onDisk.contains("\"knell_beam\""), onDisk);
        assertTrue(onDisk.contains("\"schemaVersion\": 1"), onDisk);
    }

    /** A blank id refuses the file rather than loading it empty, which the next save would write over it. */
    @Test
    void aBlankIdRefusesTheFile_ratherThanLoadingEmpty() throws IOException {
        write("""
                {"schemaVersion":1,"playerId":"%s","ids":["boltor",""]}
                """.formatted(PLAYER));
        CompletionException thrown = assertThrows(CompletionException.class, () -> repo().load(PLAYER).join());
        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertTrue(thrown.getCause().getMessage().contains("structurally invalid"), thrown.getCause().getMessage());
    }

    /** A file that is not JSON is refused, never read as empty. */
    @Test
    void badJsonRefusesTheFile() throws IOException {
        write("{ this is not json");
        CompletionException thrown = assertThrows(CompletionException.class, () -> repo().load(PLAYER).join());
        assertTrue(thrown.getCause().getMessage().contains("not valid JSON"), thrown.getCause().getMessage());
    }

    /** An absent ids array is nothing discovered. */
    @Test
    void anAbsentIdsArray_isNothingDiscovered() throws IOException {
        write("""
                {"schemaVersion":1,"playerId":"%s"}
                """.formatted(PLAYER));
        assertEquals(List.of(), repo().load(PLAYER).join().orElseThrow().ids());
    }

    private void write(String json) throws IOException {
        Files.writeString(dir.resolve(PLAYER + ".json"), json, StandardCharsets.UTF_8);
    }
}
