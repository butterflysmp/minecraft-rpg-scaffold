package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.storage.FightReturn;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * H1 (the seat, 2026-12-03): HIS HEALTH IS SAVED AT QUIT, AND WHEREVER THE PROFILE IS ALREADY SAVED FOR A LIVE PLAYER.
 * Those points, READ in {@code ProfileService}: {@code onQuit}, {@code saveAllAndClear} (the stop), and every
 * write-through setter ({@code setNexusSlot}, {@code addLifetimeXp} on a level change, {@code setLifetimeXp},
 * {@code setVaultMigrated}, {@code setStarEnabled}, and {@code update}'s six: the stone's two, max_summons, the fight's
 * return and its clear, the cell). Each applies the bound LIVE FIELDS, captured on the caller's thread at the call.
 * No new save path is added.
 */
class ProfileServiceHealthTest {

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        final AtomicInteger saves = new AtomicInteger();
        CompletableFuture<Optional<PlayerProfile>> pendingLoad;

        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
            if (pendingLoad != null) return pendingLoad;
            return CompletableFuture.completedFuture(Optional.ofNullable(saved.get(id)));
        }

        @Override public CompletableFuture<Void> save(PlayerProfile p) {
            saves.incrementAndGet();
            saved.put(p.playerId(), p);
            return CompletableFuture.completedFuture(null);
        }

        @Override public CompletableFuture<Boolean> tryAcquireLock(UUID p, String s) {
            return CompletableFuture.completedFuture(true);
        }

        @Override public CompletableFuture<Void> releaseLock(UUID p, String s) {
            return CompletableFuture.completedFuture(null);
        }
    }

    private Repo repo;
    private ProfileService service;
    private final UUID him = UUID.fromString("00000000-0000-0000-0000-0000000000d4");
    /** What the live fields write: his health "now", changed by a test between calls. */
    private final AtomicReference<Double> live = new AtomicReference<>(123.5);

    @BeforeEach
    void setUp() {
        repo = new Repo();
        Logger quiet = Logger.getLogger("ProfileServiceHealthTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        service = new ProfileService(repo, quiet, () -> 4242L);
        service.bindLiveFields(id -> {
            double now = live.get();          // CAPTURED HERE, on the caller's thread, at the call
            return p -> p.withSavedHealth(now);
        });
        service.onJoin(him);
    }

    private OptionalDouble savedOnDisk() {
        return repo.saved.get(him).savedHealth();
    }

    @Test
    void theQuitSavesHisLiveHealth() {
        service.onQuit(him);
        assertEquals(OptionalDouble.of(123.5), savedOnDisk());
    }

    /** THE VALUE IS THE ONE AT THE QUIT, even when the load settles after it (the save chains on the load). */
    @Test
    void theQuitCapturesHisHealthAtTheQuit_notWhenTheLoadSettles() {
        repo.pendingLoad = new CompletableFuture<>();
        UUID late = UUID.fromString("00000000-0000-0000-0000-0000000000d5");
        service.onJoin(late);
        live.set(77.0);
        service.onQuit(late);
        live.set(5.0);
        repo.pendingLoad.complete(Optional.empty());
        assertEquals(OptionalDouble.of(77.0), repo.saved.get(late).savedHealth());
    }

    @Test
    void theStopSavesHisLiveHealth() {
        live.set(64.25);
        service.saveAllAndClear().join();
        assertEquals(OptionalDouble.of(64.25), savedOnDisk());
    }

    @Test
    void everyWriteThroughSetterSavesHisLiveHealth() {
        // FIRST, from 0 XP, so the gain crosses a level (asserted, not assumed): only a level change writes.
        assertTrue(io.github.butterflysmp.rpg.core.progression.PlayerLevel.levelFor(0L)
                != io.github.butterflysmp.rpg.core.progression.PlayerLevel.levelFor(10_000L), "10,000 XP crosses a level");
        Map<String, Runnable> setters = new java.util.LinkedHashMap<>();
        setters.put("addLifetimeXp (a level change)", () -> service.addLifetimeXp(him, 10_000L));
        setters.put("setNexusSlot", () -> service.setNexusSlot(him, 3));
        setters.put("setLifetimeXp", () -> service.setLifetimeXp(him, 1_000_000L));
        setters.put("setVaultMigrated", () -> service.setVaultMigrated(him));
        setters.put("setStarEnabled", () -> service.setStarEnabled(him, false));
        setters.put("setStoneEnabled", () -> service.setStoneEnabled(him, false));
        setters.put("setStoneSlot", () -> service.setStoneSlot(him, 2));
        setters.put("setMaxSummonsBase", () -> service.setMaxSummonsBase(him, 4));
        setters.put("setFightReturn", () -> service.setFightReturn(him, new FightReturn("world", 1, 64, 1, 0f, 0f)));
        setters.put("clearFightReturn", () -> service.clearFightReturn(him));
        setters.put("setCell", () -> service.setCell(him, "ranger", "fire"));
        double v = 10.0;
        for (Map.Entry<String, Runnable> e : setters.entrySet()) {
            v += 1.0;
            live.set(v);
            int before = repo.saves.get();
            e.getValue().run();
            assertEquals(before + 1, repo.saves.get(), e.getKey() + " saved once");
            assertEquals(OptionalDouble.of(v), savedOnDisk(), e.getKey() + " saved his live health");
            assertEquals(OptionalDouble.of(v), service.profile(him).orElseThrow().savedHealth(),
                    e.getKey() + " cached what it saved");
        }
        assertEquals(11, setters.size());
    }

    /** A gain that crosses no level boundary writes nothing, as before (the per-orb cost this project refuses). */
    @Test
    void anOrbThatCrossesNoLevelSavesNothing() {
        int before = repo.saves.get();
        service.addLifetimeXp(him, 1L);
        assertEquals(before, repo.saves.get());
    }

    /** CACHE ONLY, {@code setSouls}' discipline: no disk write, and the next save carries it. */
    @Test
    void setSavedHealthIsCacheOnly() {
        service.bindLiveFields(id -> UnaryOperator.identity());
        int before = repo.saves.get();
        assertTrue(service.setSavedHealth(him, OptionalDouble.of(41.0)));
        assertEquals(before, repo.saves.get(), "no write");
        assertEquals(OptionalDouble.of(41.0), service.profile(him).orElseThrow().savedHealth());
        assertTrue(service.setSavedHealth(him, OptionalDouble.empty()));
        assertEquals(OptionalDouble.empty(), service.profile(him).orElseThrow().savedHealth());
        service.setSavedHealth(him, OptionalDouble.of(41.0));
        service.onQuit(him);
        assertEquals(OptionalDouble.of(41.0), savedOnDisk());
    }

    /** A LOAD WRITES ONE LINE with what his file held, so a gate can order the restore after it; a failed load writes none. */
    @Test
    void aLoadWritesOneLineWithHisSavedHealth() {
        List<String> seen = new java.util.ArrayList<>();
        Logger logger = Logger.getLogger("ProfileServiceHealthLoadLine");   // not a child of setUp's silenced logger
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        logger.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { seen.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        ProfileService s = new ProfileService(repo, logger, () -> 1L);
        UUID a = UUID.fromString("00000000-0000-0000-0000-0000000000d7");
        UUID b = UUID.fromString("00000000-0000-0000-0000-0000000000d8");
        repo.saved.put(a, PlayerProfile.fresh(a).withSavedHealth(300.0));
        s.onJoin(a);
        s.onJoin(b);
        assertEquals(List.of("PROFILE LOADED player=" + a + " health=300.000",
                "PROFILE LOADED player=" + b + " health=none"), seen);
        repo.pendingLoad = new CompletableFuture<>();
        s.onJoin(UUID.fromString("00000000-0000-0000-0000-0000000000d9"));
        repo.pendingLoad.completeExceptionally(new IllegalStateException("newer server"));
        assertEquals(2, seen.stream().filter(m -> m.startsWith("PROFILE LOADED")).count(), "a failed load: no line");
    }

    @Test
    void setSavedHealthRefusesAnUnloadedProfile() {
        UUID stranger = UUID.fromString("00000000-0000-0000-0000-0000000000d6");
        assertEquals(false, service.setSavedHealth(stranger, OptionalDouble.of(10.0)));
    }

    /** M6 (2026-12-05): {@code setSavedMana} is {@code setSavedHealth}'s twin, CACHE ONLY; 0 is a value, empty is none. */
    @Test
    void setSavedManaIsCacheOnly() {
        service.bindLiveFields(id -> UnaryOperator.identity());
        int before = repo.saves.get();
        assertTrue(service.setSavedMana(him, OptionalDouble.of(0.0)));
        assertEquals(before, repo.saves.get(), "no write");
        assertEquals(OptionalDouble.of(0.0), service.profile(him).orElseThrow().savedMana());
        assertTrue(service.setSavedMana(him, OptionalDouble.empty()));
        assertEquals(OptionalDouble.empty(), service.profile(him).orElseThrow().savedMana());
        service.setSavedMana(him, OptionalDouble.of(23.0));
        service.onQuit(him);
        assertEquals(OptionalDouble.of(23.0), repo.saved.get(him).savedMana());
        assertEquals(false, service.setSavedMana(UUID.fromString("00000000-0000-0000-0000-0000000000d6"),
                OptionalDouble.of(10.0)), "an unloaded profile");
    }

    /**
     * RULING d: {@code PROFILE LOADED} is NOT extended with mana. GATE-login-health (frozen) binds it whole, so a file
     * holding a {@code mana} key writes the same line it did before.
     */
    @Test
    void theLoadLineIsUnchangedByAManaKey() {
        List<String> seen = new java.util.ArrayList<>();
        Logger logger = Logger.getLogger("ProfileServiceManaLoadLine");
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        logger.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { seen.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        ProfileService s = new ProfileService(repo, logger, () -> 1L);
        UUID a = UUID.fromString("00000000-0000-0000-0000-0000000000da");
        repo.saved.put(a, PlayerProfile.fresh(a).withSavedMana(60.0));
        s.onJoin(a);
        assertEquals(List.of("PROFILE LOADED player=" + a + " health=none"), seen);
    }
}
