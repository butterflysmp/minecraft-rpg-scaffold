package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.paper.souls.SoulsService;
import io.github.butterflysmp.rpg.paper.weapon.PlayerQuivers;
import io.github.butterflysmp.rpg.storage.FilePlayerRepository;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S1 and S4 (the seat's brief, 2026-12-11; Ben: "Yes regular auto save is good."): ONE PUBLIC FLUSH. It persists ONE
 * online player's profile and KEEPS his cache entry; before the write it pulls his live souls and his quiver into the
 * cache by the same calls his quit makes; it writes what a quit would write, his health and mana read at that moment.
 *
 * <p>THE CRASH: a flush, then a NEW {@code ProfileService} over a NEW {@code FilePlayerRepository} on the same folder,
 * with no quit and no stop, reads back what was flushed. Real core objects, a real souls service, a real quiver store,
 * and a real file repository on a temporary folder, its executor inline so a write has finished when the call returns.
 *
 * <p>Every staged value differs from what the cache held before the flush, so a pull that did not happen cannot pass:
 * lifetime XP 37 (cache only, no level crossed), souls 20 in the cache and 14 in the pool (a cast's spend, which no
 * store follows), quiver 5 live and the fresh default in the cache, health 123.5 and mana 47.25 read at the flush.
 */
class ProfileFlushTest {

    private static final UUID HIM = new UUID(0, 0x5a7e);
    private static final Map<String, Double> BANK_III = Map.of("soulbank:CHEST", 30.0);

    @TempDir Path folder;

    private final AtomicLong tick = new AtomicLong(9000);
    private final CombatantStats stats = new CombatantStats();
    private final ResourcePool pool = new ResourcePool(tick::get,
            (MaxResolver) (o, id) -> Souls.RESOURCE.equals(id) ? stats.maxSoulsValue(o) : 100,
            (RegenResolver) (o, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);
    private final AtomicReference<Double> health = new AtomicReference<>(123.5);
    private final AtomicReference<Double> mana = new AtomicReference<>(47.25);
    private final List<LogRecord> records = new ArrayList<>();

    private ProfileService profiles;
    private SoulsService souls;
    private PlayerQuivers quivers;

    private Logger capturing() {
        Logger log = Logger.getLogger("ProfileFlushTest." + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.ALL);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private ProfileService service(PlayerRepository repo) {
        ProfileService s = new ProfileService(repo, capturing(), () -> 4242L);
        s.bindLiveFields(id -> {
            double h = health.get();    // read NOW, on the flush's thread, as HealthArrivals.liveFields does
            double m = mana.get();
            return p -> p.withSavedHealth(h).withSavedMana(m);
        });
        return s;
    }

    @BeforeEach
    void setUp() {
        profiles = service(new FilePlayerRepository(folder, Runnable::run));
        souls = new SoulsService(stats, pool, profiles, line -> { }, () -> false, tick::get);
        quivers = new PlayerQuivers(id -> 0.0, id -> 0.0, id -> true, line -> { }, () -> false);
        quivers.bind(PlayerQuivers.Profiles.over(profiles));
        profiles.bindFlushPulls(souls::pull, quivers::pull);
        profiles.onJoin(HIM);                       // no file: a fresh profile
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
    }

    /** Stage everything a flush must carry, each in a state where the cache does NOT yet hold it. */
    private void stage() {
        assertTrue(profiles.addLifetimeXp(HIM, 37L).isPresent(), "37 XP, cache only");
        souls.reconcile(HIM, "Ben", BANK_III, Map.of());          // seeded, max 30
        assertEquals(20, souls.set(HIM, 20), "souls 20, into the cache");
        assertTrue(pool.tryConsume(HIM, Souls.RESOURCE, 6), "a cast spends 6 from the pool; nothing stores it");
        assertEquals(20, profiles.profile(HIM).orElseThrow().souls(), "the cache still says 20");
        int capacity = quivers.capacity(HIM);
        assertTrue(capacity >= 5, "capacity " + capacity);
        assertTrue(quivers.write(HIM, "Ben", tick.get(), q -> q.set(5, java.util.OptionalInt.of(capacity))), "his quiver set to 5, live only");
        assertTrue(profiles.profile(HIM).orElseThrow().quiver() != 5, "the cache does not hold 5");
        assertFalse(Files.exists(folder.resolve(HIM + ".json")), "nothing on disk before the flush");
    }

    private PlayerProfile readBackAsAfterACrash() {
        ProfileService afterCrash = service(new FilePlayerRepository(folder, Runnable::run));
        afterCrash.onJoin(HIM);
        return afterCrash.profile(HIM).orElseThrow();
    }

    /** THE CRASH TEST: flush, then a new service on the same folder with no quit and no stop reads it all back. */
    @Test
    void aFlushThenACrashReadsBackHisExperienceSoulsQuiverHealthAndMana() {
        stage();
        assertTrue(profiles.flush(HIM, "Ben").join(), "written");

        PlayerProfile back = readBackAsAfterACrash();
        assertEquals(37L, back.lifetimeXp(), "his experience");
        assertEquals(14, back.souls(), "his LIVE souls, pulled from the pool, not the cache's 20");
        assertEquals(5, back.quiver(), "his live quiver, pulled");
        assertEquals(OptionalDouble.of(123.5), back.savedHealth(), "his health at the flush");
        assertEquals(OptionalDouble.of(47.25), back.savedMana(), "his mana at the flush");
        // Mutations: the flush without the souls pull -> 20 -> reddens; without the quiver pull -> the fresh
        // default -> reddens.
    }

    /** Health and mana are read AT THE FLUSH, not when he joined and not at a later quit. */
    @Test
    void healthAndManaAreReadAtTheMomentOfTheFlush() {
        stage();
        health.set(88.0);
        mana.set(3.5);
        assertTrue(profiles.flush(HIM, "Ben").join());
        health.set(1.0);
        mana.set(1.0);
        PlayerProfile back = readBackAsAfterACrash();
        assertEquals(OptionalDouble.of(88.0), back.savedHealth());
        assertEquals(OptionalDouble.of(3.5), back.savedMana());
    }

    /** S1: the flush KEEPS his cache entry, so he plays on, and what he does next still reaches the quit's save. */
    @Test
    void aFlushKeepsHisCacheEntry() {
        stage();
        assertTrue(profiles.flush(HIM, "Ben").join());

        assertEquals(1, profiles.trackedPlayers(), "still tracked");
        assertTrue(profiles.profile(HIM).isPresent(), "still readable");
        assertEquals(14, profiles.profile(HIM).orElseThrow().souls(), "the cache now holds what was written");
        assertTrue(profiles.addLifetimeXp(HIM, 5L).isPresent(), "a gain after the flush is cached");
        profiles.onQuit(HIM);
        assertEquals(42L, readBackAsAfterACrash().lifetimeXp(), "and the quit's save carries it");
        // Mutation: the flush that clears the cache -> not tracked, not readable -> reddens.
    }

    /** S1: the pulls do not forget him: his souls stay seeded and his quiver stays live after a flush. */
    @Test
    void aFlushForgetsNeitherHisSoulsNorHisQuiver() {
        stage();
        assertTrue(profiles.flush(HIM, "Ben").join());
        assertTrue(souls.isSeeded(HIM), "souls still seeded (a quit would forget him)");
        assertTrue(quivers.seeded(HIM), "quiver still live (a quit would forget him)");
        assertEquals(14.0, souls.current(HIM), "and the pool is untouched");
    }

    /** A player whose profile has not loaded (or failed) is not written: nothing would be his to write. */
    @Test
    void aFlushOfAProfileNotYetLoadedWritesNothing() {
        CompletableFuture<Optional<PlayerProfile>> never = new CompletableFuture<>();
        ProfileService loading = new ProfileService(new PlayerRepository() {
            @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) { return never; }
            @Override public CompletableFuture<Void> save(PlayerProfile p) { throw new AssertionError("no write"); }
            @Override public CompletableFuture<Boolean> tryAcquireLock(UUID p, String s) { return CompletableFuture.completedFuture(true); }
            @Override public CompletableFuture<Void> releaseLock(UUID p, String s) { return CompletableFuture.completedFuture(null); }
        }, capturing(), () -> 1L);
        loading.onJoin(HIM);
        assertFalse(loading.flush(HIM, "Ben").join(), "loading: nothing written");
        assertFalse(loading.flush(new UUID(0, 1), "Nobody").join(), "untracked: nothing written");
    }

    /** S4: A FAILED WRITE is logged ONCE at WARNING, with the player and the cause, and answers false. */
    @Test
    void aFailedWriteIsLoggedOnceAtWarningWithThePlayerAndTheCause() {
        UncheckedIOException cause = new UncheckedIOException(new java.io.IOException("disk full"));
        ProfileService failing = new ProfileService(new PlayerRepository() {
            @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            @Override public CompletableFuture<Void> save(PlayerProfile p) { return CompletableFuture.failedFuture(cause); }
            @Override public CompletableFuture<Boolean> tryAcquireLock(UUID p, String s) { return CompletableFuture.completedFuture(true); }
            @Override public CompletableFuture<Void> releaseLock(UUID p, String s) { return CompletableFuture.completedFuture(null); }
        }, capturing(), () -> 1L);
        failing.onJoin(HIM);
        records.clear();

        assertFalse(failing.flush(HIM, "Ben").join(), "a failed write answers false");
        List<LogRecord> warnings = records.stream().filter(r -> r.getLevel() == Level.WARNING).toList();
        assertEquals(1, warnings.size(), "logged once: " + records.stream().map(LogRecord::getMessage).toList());
        assertTrue(warnings.getFirst().getMessage().contains("Ben"), "names him");
        assertTrue(warnings.getFirst().getMessage().contains(HIM.toString()), "by his id too");
        assertEquals(cause, warnings.getFirst().getThrown(), "with the cause");
        assertTrue(failing.profile(HIM).isPresent(), "and his cache entry is kept");
    }
}
