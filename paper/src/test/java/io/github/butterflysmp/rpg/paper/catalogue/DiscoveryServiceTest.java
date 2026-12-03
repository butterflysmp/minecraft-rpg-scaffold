package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.storage.DiscoveryRepository;
import io.github.butterflysmp.rpg.storage.PlayerDiscoveries;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** K3, THE DISCOVERIES SERVICE (the seat's brief, 2026-12-03), with an in-memory repository. Each test names its rule. */
class DiscoveryServiceTest {

    /** In-memory repository: saves land at once unless a failure or a pending load is set. */
    static final class FakeRepository implements DiscoveryRepository {
        final Map<UUID, PlayerDiscoveries> saved = new ConcurrentHashMap<>();
        final List<PlayerDiscoveries> savedInOrder = new ArrayList<>();
        CompletableFuture<Optional<PlayerDiscoveries>> pendingLoad;
        RuntimeException loadFailure;
        RuntimeException saveFailure;

        @Override public CompletableFuture<Optional<PlayerDiscoveries>> load(UUID playerId) {
            if (loadFailure != null) return CompletableFuture.failedFuture(loadFailure);
            if (pendingLoad != null) return pendingLoad;
            return CompletableFuture.completedFuture(Optional.ofNullable(saved.get(playerId)));
        }

        @Override public CompletableFuture<Void> save(PlayerDiscoveries d) {
            if (saveFailure != null) return CompletableFuture.failedFuture(saveFailure);
            saved.put(d.playerId(), d);
            savedInOrder.add(d);
            return CompletableFuture.completedFuture(null);
        }
    }

    static Logger capturing(List<String> lines) {
        Logger l = Logger.getLogger("DiscoveryServiceTest-" + System.nanoTime());
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return l;
    }

    private final List<String> lines = new ArrayList<>();
    private FakeRepository repo;
    private DiscoveryService service;
    private final UUID ben = UUID.fromString("5d6e7f80-91a2-43b4-85c6-d7e8f9a0b1c2");

    @BeforeEach
    void setUp() {
        repo = new FakeRepository();
        service = new DiscoveryService(repo, capturing(lines));
    }

    /** Before his file has loaded, add refuses and nothing is written: the catch-up reads him at settle. */
    @Test
    void beforeTheLoadSettles_addRefuses_andNothingIsWritten() {
        repo.pendingLoad = new CompletableFuture<>();
        service.onJoin(ben);
        assertFalse(service.add(ben, "boltor"));
        assertEquals(List.of(), repo.savedInOrder);
    }

    /** A new id is recorded and written through at once; the same id again records and writes nothing. */
    @Test
    void aNewId_isWrittenThrough_andASecondCopyWritesNothing() {
        service.onJoin(ben);
        assertTrue(service.add(ben, "boltor"), "new");
        assertEquals(List.of("boltor"), repo.saved.get(ben).ids(), "written through when made");
        assertFalse(service.add(ben, "boltor"), "already discovered");
        assertEquals(1, repo.savedInOrder.size(), "no second write");
    }

    /** What a file held loads back; a player with no file starts with nothing. */
    @Test
    void whatTheFileHeld_isWhatHeStartsWith() {
        repo.saved.put(ben, PlayerDiscoveries.empty(ben).with("iron_sword"));
        service.onJoin(ben);
        assertEquals(List.of("iron_sword"), service.discoveries(ben).orElseThrow().ids());
        UUID stranger = UUID.randomUUID();
        service.onJoin(stranger);
        assertEquals(List.of(), service.discoveries(stranger).orElseThrow().ids());
    }

    /** replace sets exactly the given ids, written through; it refuses before the load. */
    @Test
    void replace_setsExactlyTheGivenIds() {
        service.onJoin(ben);
        service.add(ben, "boltor");
        List<Boolean> settled = new ArrayList<>();
        assertTrue(service.replace(ben, List.of("iron_sword"), settled::add));
        assertEquals(List.of("iron_sword"), repo.saved.get(ben).ids());
        assertEquals(List.of(true), settled);
        assertFalse(service.replace(UUID.randomUUID(), List.of(), ok -> { }), "not tracked: refused");
    }

    /** A failed write is logged SEVERE and the discovery is kept in memory, so the next save carries it. */
    @Test
    void aFailedWrite_isLogged_andKeptInMemory() {
        service.onJoin(ben);
        repo.saveFailure = new RuntimeException("disk full");
        assertTrue(service.add(ben, "boltor"));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("SEVERE") && l.contains("Failed to save")), lines.toString());
        assertEquals(List.of("boltor"), service.discoveries(ben).orElseThrow().ids());
        repo.saveFailure = null;
        service.add(ben, "iron_sword");
        assertEquals(List.of("boltor", "iron_sword"), repo.saved.get(ben).ids(), "the next save writes them all");
    }

    /** A file that will not load discovers nothing and writes nothing this session. */
    @Test
    void aFailedLoad_discoversNothing() {
        repo.loadFailure = new IllegalStateException("bad file");
        service.onJoin(ben);
        assertFalse(service.add(ben, "boltor"));
        assertTrue(repo.savedInOrder.isEmpty());
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("SEVERE") && l.contains("Failed to load")), lines.toString());
    }

    /** At disable every tracked player's set is written, and none is tracked after. */
    @Test
    void saveAllAndClear_writesEachTracked_andForgetsThem() {
        UUID other = UUID.randomUUID();
        service.onJoin(ben);
        service.onJoin(other);
        service.add(ben, "boltor");
        repo.savedInOrder.clear();
        service.saveAllAndClear().join();
        assertEquals(2, repo.savedInOrder.size());
        assertEquals(Optional.empty(), service.discoveries(ben));
    }

    /** A quit forgets him and writes nothing: each discovery was written through when made. */
    @Test
    void aQuit_forgetsHim_andWritesNothing() {
        service.onJoin(ben);
        service.add(ben, "boltor");
        int writes = repo.savedInOrder.size();
        service.onQuit(ben);
        assertEquals(Optional.empty(), service.discoveries(ben));
        assertEquals(writes, repo.savedInOrder.size());
    }
}
