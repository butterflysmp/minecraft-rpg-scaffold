package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S5 (the seat, 2026-11-28): WHERE HIS SOULS LIVE AND WHEN THEY ARE WRITTEN. The pool is seeded from his profile on the
 * first pass after it loads, against the max that pass reconciled; every change reaches the profile cache; quit and stop
 * write the STORED amount (never the clamped read) and only for a seeded player; the selftest's restore re-seeds.
 *
 * <p>Real core objects and a real {@code ProfileService} over an in-memory repository whose load is cranked by hand.
 * Staged values never collide: stored 23, bank III 30, bank I 10, set 6.
 */
class SoulsServiceTest {

    private static final UUID HIM = new UUID(0, 43);
    private static final Map<String, Double> BANK_III = Map.of("soulbank:CHEST", 30.0);
    private static final Map<String, Double> BANK_I = Map.of("soulbank:CHEST", 10.0);
    private static final Map<String, Double> KNIFE = Map.of("weapon:MAIN_HAND", 1.0);

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        CompletableFuture<Optional<PlayerProfile>> pending;

        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
            return pending != null ? pending : CompletableFuture.completedFuture(Optional.ofNullable(saved.get(id)));
        }
        @Override public CompletableFuture<Void> save(PlayerProfile p) {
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

    private static final class Rig {
        final AtomicLong tick = new AtomicLong(5000);
        final CombatantStats stats = new CombatantStats();
        final ResourcePool pool = new ResourcePool(tick::get,
                (MaxResolver) (o, id) -> Souls.RESOURCE.equals(id) ? stats.maxSoulsValue(o) : 100,
                (RegenResolver) (o, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);
        final Repo repo = new Repo();
        final ProfileService profiles;
        final List<String> lines = new ArrayList<>();
        final SoulsService souls;

        Rig(int storedSouls, boolean loadNow) {
            Logger quiet = Logger.getLogger("SoulsServiceTest");
            quiet.setUseParentHandlers(false);
            quiet.setLevel(Level.OFF);
            profiles = new ProfileService(repo, quiet, () -> 1L);
            repo.saved.put(HIM, PlayerProfile.fresh(HIM).withSouls(storedSouls));
            if (!loadNow) repo.pending = new CompletableFuture<>();
            profiles.onJoin(HIM);
            stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
            souls = new SoulsService(stats, pool, profiles, lines::add, () -> true, tick::get);
        }

        int cached() {
            return profiles.profile(HIM).orElseThrow().souls();
        }
    }

    /** THE SEED: stored 23, bank III worn: the first pass reconciles max 30 and seeds 23. No clamp line. */
    @Test
    void theFirstPassAfterLoad_seedsTheStoredValue_againstTheReconciledMax() {
        Rig r = new Rig(23, true);
        assertFalse(r.souls.isSeeded(HIM));
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        assertTrue(r.souls.isSeeded(HIM));
        assertEquals(23.0, r.souls.current(HIM));
        assertEquals(List.of(), r.lines);
    }

    /**
     * WHILE THE PROFILE IS STILL LOADING nothing is seeded, a kill gains nothing (traced, after == before), and a quit
     * writes nothing back: the stored 23 survives. The mutation (quit syncs an unseeded player) saves 0 over it.
     */
    @Test
    void anUnloadedProfile_isNeverOverwritten() {
        Rig r = new Rig(23, false);
        r.souls.reconcile(HIM, "Ben", BANK_III, KNIFE);
        assertFalse(r.souls.isSeeded(HIM));
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(0.0, r.souls.current(HIM), "no gain while unseeded");
        assertEquals(List.of("SOULS gain player=Ben victim=zombie harvesting=1 before=0 after=0 max=30 tick=5000"), r.lines);
        r.souls.onQuit(HIM);
        r.profiles.onQuit(HIM);
        r.repo.pending.complete(Optional.of(r.repo.saved.get(HIM)));
        assertEquals(23, r.repo.saved.get(HIM).souls(), "the stored value is untouched");
    }

    /** A GAIN reaches the profile cache at once (no disk write), and the quit's save carries it to disk. */
    @Test
    void aGain_reachesTheCache_andTheQuitSavesIt() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, KNIFE);
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(24, r.cached());
        assertEquals(23, r.repo.saved.get(HIM).souls(), "cache only: the disk still holds 23");
        r.souls.onQuit(HIM);
        r.profiles.onQuit(HIM);
        assertEquals(24, r.repo.saved.get(HIM).souls(), "kept on logout");
    }

    /**
     * QUIT AFTER THE STATS ARE CLEARED (the quit handler's order is not this class's to choose): the max reads 0, the
     * clamped read reads 0, and the save still writes 23. The mutation (save the read, not the stored) writes 0.
     */
    @Test
    void theQuitSavesTheStoredAmount_notTheClampedRead() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        r.stats.clear(HIM);
        assertEquals(0.0, r.souls.current(HIM), "the read is 0 now");
        r.souls.onQuit(HIM);
        r.profiles.onQuit(HIM);
        assertEquals(23, r.repo.saved.get(HIM).souls());
    }

    /** A CLAMP (S2) is traced once and reaches the cache: 23 at III, the bank to I: 10. */
    @Test
    void aClamp_isTracedAndStored() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        r.tick.set(5007);
        r.souls.reconcile(HIM, "Ben", BANK_I, Map.of());
        assertEquals(List.of("SOULS clamp player=Ben before=23 after=10 max=10 tick=5007"), r.lines);
        assertEquals(10, r.cached());
    }

    /** A SEED ABOVE THE MAX is clamped and traced (stored 23, nothing worn: max 0, so 0). */
    @Test
    void aSeedAboveTheMax_isClampedAndTraced() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", Map.of(), Map.of());
        assertEquals(0.0, r.souls.current(HIM));
        assertEquals(List.of("SOULS clamp player=Ben before=23 after=0 max=0 tick=5000"), r.lines);
        assertEquals(0, r.cached());
    }

    /** S10: set clamps to 0..max and stores; a set before the profile loads writes nothing (-1). */
    @Test
    void theDevSet() {
        Rig r = new Rig(0, true);
        r.souls.reconcile(HIM, "Ben", BANK_I, Map.of());
        assertEquals(6, r.souls.set(HIM, 6));
        assertEquals(6, r.cached());
        assertEquals(10, r.souls.set(HIM, 99), "clamped to max");
        Rig loading = new Rig(0, false);
        assertEquals(-1, loading.souls.set(HIM, 6));
    }

    /**
     * THE SELFTEST'S RESTORE: captured 23; a row set them to 6; the restore writes 23 to the cache and unseeds him, and
     * the next pass seeds 23 back against the max his restored armour gives (III: 30).
     */
    @Test
    void theSelftestRestore_reseedsFromTheCapture() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        int captured = r.souls.capture(HIM);
        assertEquals(23, captured);
        r.souls.set(HIM, 6);
        assertTrue(r.souls.restore(HIM, captured));
        assertFalse(r.souls.isSeeded(HIM));
        assertEquals(23, r.cached());
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        assertEquals(23.0, r.souls.current(HIM));
    }

    /**
     * A QUIT BETWEEN THE RESTORE AND THE NEXT PASS (or between the profile's load and the first pass): he is LOADED but
     * UNSEEDED, the pool holds no souls entry, and the quit must not write the pool's 0 over the profile's 23. This is the
     * row the seeded check in {@code onQuit} is the only guard of: while the profile is still loading,
     * {@code ProfileService.setSouls} refuses on its own (MS9's first run, 2026-11-28, survived on the loading row).
     */
    @Test
    void aQuitWhileLoadedButUnseeded_keepsTheProfilesValue() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        r.souls.set(HIM, 6);
        r.souls.restore(HIM, 23);
        r.souls.onQuit(HIM);
        r.profiles.onQuit(HIM);
        assertEquals(23, r.repo.saved.get(HIM).souls(), "the restored 23, not the cleared pool's 0");
    }

    /** SERVER STOP: saveAll puts every seeded player's stored souls into the cache before the profiles are saved. */
    @Test
    void theStopSave() {
        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, KNIFE);
        r.pool.setCurrent(HIM, Souls.RESOURCE, 29);   // a change the cache has not seen (a spend would be one)
        r.souls.saveAll();
        r.profiles.saveAllAndClear().join();
        assertEquals(29, r.repo.saved.get(HIM).souls(), "kept through a stop");
    }

    /** The dev command's reply, whole. */
    @Test
    void theCommandLine() {
        assertEquals("SOULS player=Ben current=7 max=30 harvesting=1 seeded=true",
                SoulsCommandLine.show("Ben", 7, 30, 1, true));
    }

    /**
     * U4 (Hunger): a cast's grant gains WITHOUT harvesting, capped at his max, and reaches the profile cache as a kill's
     * gain does; an unseeded player gains nothing (the seed would overwrite it).
     */
    @Test
    void aGrantGainsWithoutHarvesting_capsAndStores_andNeedsASeed() {
        // NOT SEEDED, WITH ROOM: the profile is still loading, so the pass reconciles max 30 and seeds nothing. Staged so
        // the seed rule and the cap give DIFFERENT answers (found 2026-11-29: an unseeded player at max 0 read (0, 0)
        // either way, and MUTU4F, the seed check removed, stayed green).
        Rig unseeded = new Rig(23, false);
        unseeded.souls.reconcile(HIM, "Ben", BANK_III, Map.of());
        assertEquals(30.0, unseeded.pool.max(HIM, Souls.RESOURCE), "control: there is room for a grant");
        assertEquals(new ResourcePool.Change(0, 0), unseeded.souls.grant(HIM, 1), "not seeded yet: nothing");
        assertEquals(0.0, unseeded.pool.current(HIM, Souls.RESOURCE));

        Rig r = new Rig(23, true);
        r.souls.reconcile(HIM, "Ben", BANK_III, Map.of());   // seeds 23 at max 30, harvesting 0
        assertEquals(new ResourcePool.Change(23, 24), r.souls.grant(HIM, 1), "no harvesting needed");
        assertEquals(24, r.cached(), "stored as a kill's gain is");
        r.pool.setCurrent(HIM, Souls.RESOURCE, 30);
        assertEquals(new ResourcePool.Change(30, 30), r.souls.grant(HIM, 1), "capped at his max");
    }
}
