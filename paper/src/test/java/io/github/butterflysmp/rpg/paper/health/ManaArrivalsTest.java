package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ManaTransition;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LOGIN MANA (the seat's M1 to M6, 2026-12-05; BEN, 2026-12-04: "A but when you respawn I want mana and health to be
 * full"). His mana rides the SAME restore as his health ({@link HealthArrivals#afterPass}: one window, one condition) and
 * the same three save states. Driven on a real store, a real pool resolved as {@code RpgPlugin}'s is (base 100 plus his
 * max-mana stat), the real {@code ManaTransition} in each pass, and a real {@code ProfileService} over a memory repository.
 */
class ManaArrivalsTest {

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        CompletableFuture<Optional<PlayerProfile>> pendingLoad;

        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
            if (pendingLoad != null) return pendingLoad;
            return CompletableFuture.completedFuture(Optional.ofNullable(saved.get(id)));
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

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000a7");
    private static final String MANA = ResourceCost.DEFAULT_RESOURCE;
    /** RpgPlugin's MANA_PER_TICK: 100 over 30 s. Any positive rate shows regeneration; this is the shipped one's shape. */
    private static final double RATE = 100.0 / (30 * 20);

    private Repo repo;
    private ProfileService profiles;
    private HealthArrivals arrivals;
    private CombatantStats stats;
    private ResourcePool pool;
    private final List<String> lines = new ArrayList<>();
    private long tick = 1000;
    /** His worn max-mana sources this pass (a Mana Bank piece, an accessory): what ManaTransition converges to. */
    private Map<String, Double> maxMana = Map.of("mana_bank", 50.0);

    @BeforeEach
    void setUp() {
        repo = new Repo();
        Logger quiet = Logger.getLogger("ManaArrivalsTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        profiles = new ProfileService(repo, quiet, () -> 1L);
        HealthArrivals[] box = new HealthArrivals[1];
        stats = new CombatantStats(change -> { if (box[0] != null) box[0].observe(change); });
        pool = new ResourcePool(() -> tick, (o, r) -> 100.0 + stats.maxManaBonusValue(o), (o, r) -> RATE);
        arrivals = new HealthArrivals(stats, profiles, lines::add, () -> tick, pool);
        box[0] = arrivals;
        profiles.bindLiveFields(arrivals::liveFields);
    }

    private void join(Double savedMana) {
        PlayerProfile p = PlayerProfile.fresh(HIM).withSavedHealth(150.0);
        repo.saved.put(HIM, savedMana == null ? p : p.withSavedMana(savedMana));
        profiles.onJoin(HIM);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        arrivals.begin(HIM, HealthArrival.Cause.JOIN);
    }

    /** One reconcile pass as PlayerHealthSystem's: his max health, then ManaTransition, then the arrival step LAST. */
    private OptionalDouble pass(boolean loaded) {
        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));
        ManaTransition.reconcile(stats, pool, HIM, MANA, maxMana, Map.of());
        return arrivals.afterPass(HIM, "Ben", loaded);
    }

    private double mana() {
        return pool.current(HIM, MANA);
    }

    private List<String> manaLines() {
        return lines.stream().filter(l -> l.startsWith("MANA ")).toList();
    }

    /** M1 and M5: a join restores what he logged out with, against his REAL max (150, not the base 100), once. */
    @Test
    void m1_aJoinRestoresTheSavedMana_againstHisRealMax_once() {
        join(130.0);
        assertEquals(100.0, mana(), "registered: absent reads full against the base");
        assertEquals(OptionalDouble.of(150.0), pass(true), "the health result is unchanged by mana");
        assertEquals(130.0, mana());
        assertEquals(150.0, pool.max(HIM, MANA));
        assertEquals(List.of("MANA ARRIVAL player=Ben cause=join target=130.000 max=150.000 net=0.000 result=130.000 tick=1000"),
                manaLines());
        pool.tryConsume(HIM, MANA, 30.0);
        pass(true);
        assertEquals(100.0, mana(), "never again in that life");
        assertEquals(1, manaLines().size());
    }

    /** M5: nothing is restored until the pass had all three stores; then once. */
    @Test
    void m5_nothingUntilLoaded() {
        join(60.0);
        pass(false);
        pass(false);
        assertEquals(100.0, mana(), "the pin keeps the registered 100 while his max rose to 150");
        assertEquals(0, manaLines().size());
        pass(true);
        assertEquals(60.0, mana());
    }

    /** M1: capped at his real max when it fell while he was away; and a saved 0 is 0, not full. */
    @Test
    void m1_theCap_andASavedZero() {
        join(180.0);
        pass(true);
        assertEquals(150.0, mana());
        profiles.onQuit(HIM);
        pool.clear(HIM);                                // the quit's order: the save, then the pool
        arrivals.forget(HIM);
        join(0.0);
        pass(true);
        assertEquals(0.0, mana(), "a pylon, then a logout: he comes back at 0");
    }

    /** M2: no key (a first login, an old file) is FULL against his REAL max: 150, never the base 100. */
    @Test
    void m2_noSavedValueIsFullAgainstHisRealMax() {
        join(null);
        pass(true);
        assertEquals(150.0, mana());
        assertTrue(manaLines().get(0).contains(" target=full max=150.000 net=0.000 result=150.000 "), manaLines().get(0));
    }

    /** M3: a respawn is FULL against his real max, whatever he had or had saved; the cache forgets the old value. */
    @Test
    void m3_aRespawnIsFull_andTheCacheForgetsTheOldValue() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 120.0);              // 10 left when he dies
        stats.damage(HIM, 500.0, null, false);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);   // the respawn's register
        arrivals.begin(HIM, HealthArrival.Cause.RESPAWN);
        assertEquals(OptionalDouble.empty(), profiles.profile(HIM).orElseThrow().savedMana(),
                "a quit in the respawn window saves none: the next join is full");
        profiles.setSavedMana(HIM, OptionalDouble.of(40.0));   // FULL by the cause, never by an emptied cache
        pass(true);
        assertEquals(150.0, mana());
        assertEquals("MANA ARRIVAL player=Ben cause=respawn target=full max=150.000 net=0.000 result=150.000 tick=1000",
                manaLines().get(1));
    }

    /** M4: nothing regenerates offline. Out at 30 for a long time, back at 30. */
    @Test
    void m4_noOfflineRegeneration() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 100.0);
        profiles.onQuit(HIM);                           // the save captures 30
        pool.clear(HIM);
        arrivals.forget(HIM);
        stats.clear(HIM);
        assertEquals(OptionalDouble.of(30.0), repo.saved.get(HIM).savedMana());
        tick += 72_000;                                 // an hour offline: 1200 mana at the shipped rate
        profiles.onJoin(HIM);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        arrivals.begin(HIM, HealthArrival.Cause.JOIN);
        pass(true);
        assertEquals(30.0, mana());
    }

    /** Ruling b: what he did in the window is carried (a 20 cast); the pin from his max rising is not. */
    @Test
    void theWindowsSpendIsCarried_theCeilingsPinIsNot() {
        join(60.0);
        pool.tryConsume(HIM, MANA, 20.0);               // a cast before his stores loaded
        pass(true);
        assertEquals(40.0, mana());
        assertTrue(manaLines().get(0).contains(" target=60.000 max=150.000 net=-20.000 result=40.000 "), manaLines().get(0));
    }

    /** Ruling b: a max that FELL in the window (a negative accessory loads) clamped him; the clamp is not carried. */
    @Test
    void aMaxThatFellInTheWindowIsNotCarried() {
        maxMana = Map.of("cursed", -20.0);
        join(60.0);
        pass(true);
        assertEquals(80.0, pool.max(HIM, MANA));
        assertEquals(60.0, mana(), "not 60 - 20");
    }

    /** M6: PENDING keeps the cached value; LIVE writes his mana, 0 included; dead writes none. One MANA SAVE line each. */
    @Test
    void m6_theLiveFields_andTheirLines() {
        join(60.0);
        PlayerProfile any = PlayerProfile.fresh(HIM).withSavedMana(9.0);
        assertEquals(OptionalDouble.of(9.0), arrivals.liveFields(HIM).apply(any).savedMana(), "pending: kept");
        assertEquals("MANA SAVE player=" + HIM + " state=pending current=100.000 writes=kept tick=1000", manaLines().get(0));
        pass(true);
        pool.tryConsume(HIM, MANA, 12.5);
        tick = 1200;
        assertEquals(OptionalDouble.of(47.5 + 200 * RATE), arrivals.liveFields(HIM).apply(any).savedMana(), "live, with regen");
        assertEquals("MANA SAVE player=" + HIM + " state=live current=" + HealthArrival.fmt(47.5 + 200 * RATE) + " writes="
                + HealthArrival.fmt(47.5 + 200 * RATE) + " tick=1200", manaLines().get(2));
        pool.setCurrent(HIM, MANA, 0.0);                // a pylon
        assertEquals(OptionalDouble.of(0.0), arrivals.liveFields(HIM).apply(any).savedMana(), "0 is saved as 0");
        stats.damage(HIM, 500.0, null, false);          // dead
        assertEquals(OptionalDouble.empty(), arrivals.liveFields(HIM).apply(any).savedMana(), "a dead quit saves none");
        assertEquals("MANA SAVE player=" + HIM + " state=live current=0.000 writes=none tick=1200", manaLines().get(4));
        arrivals.forget(HIM);
        arrivals.liveFields(HIM);
        assertEquals(5, manaLines().size(), "no line for a player in no state");
    }

    /** M6: the quit's save captures his mana BEFORE the pool is cleared (RpgListeners' order, pinned by the wiring test). */
    @Test
    void m6_theQuitSavesHisMana_beforeThePoolIsCleared() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 100.0);
        profiles.onQuit(HIM);
        pool.clear(HIM);
        assertEquals(OptionalDouble.of(30.0), repo.saved.get(HIM).savedMana());
    }

    /** THE ORDER IS LOAD-BEARING: the pool cleared first reads FULL, and that is what a save would write. */
    @Test
    void theOtherOrderWouldSaveFull_whichIsWhyTheQuitWasReordered() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 100.0);
        pool.clear(HIM);
        profiles.onQuit(HIM);
        assertEquals(OptionalDouble.of(150.0), repo.saved.get(HIM).savedMana(), "the defect the reorder prevents");
    }

    /** M6: every write-through save carries his live mana (one setter stands for the rest: they share ProfileService.update). */
    @Test
    void m6_aWriteThroughSaveCarriesHisLiveMana() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 50.0);
        profiles.setStarEnabled(HIM, false);
        assertEquals(OptionalDouble.of(80.0), repo.saved.get(HIM).savedMana());
    }

    /** M6, HELD: a run holds his saved mana at its start's value (70, staged unequal to the 130 cached at login). */
    @Test
    void m6_aHoldFreezesTheSavedMana_andTheReleaseReturnsToLive() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 60.0);
        arrivals.hold(HIM, stats.current(HIM), mana());
        assertEquals(OptionalDouble.of(70.0), profiles.profile(HIM).orElseThrow().savedMana());
        pool.tryConsume(HIM, MANA, 50.0);               // a row spends
        profiles.setStarEnabled(HIM, false);            // a write-through mid-run
        assertEquals(OptionalDouble.of(70.0), repo.saved.get(HIM).savedMana(), "the run-start value, not 20");
        assertTrue(manaLines().contains("MANA SAVE player=" + HIM + " state=held current=20.000 writes=kept tick=1000"),
                manaLines().toString());
        arrivals.release(HIM);
        PlayerProfile any = PlayerProfile.fresh(HIM);
        assertEquals(OptionalDouble.of(20.0), arrivals.liveFields(HIM).apply(any).savedMana(), "live again");
    }

    @Test
    void m6_aStopDuringAHoldSavesTheHeldMana() {
        join(130.0);
        pass(true);
        pool.tryConsume(HIM, MANA, 60.0);
        arrivals.hold(HIM, stats.current(HIM), mana());
        pool.tryConsume(HIM, MANA, 50.0);
        profiles.saveAllAndClear().join();
        assertEquals(OptionalDouble.of(70.0), repo.saved.get(HIM).savedMana());
    }

    /** A pool-carrying arrivals refuses the health-only hold: a hold that froze health alone would leak a run's mana. */
    @Test
    void theHealthOnlyHoldIsRefusedWhenManaIsCarried() {
        join(130.0);
        pass(true);
        assertThrows(IllegalStateException.class, () -> arrivals.hold(HIM, 150.0));
    }

    /**
     * NO CHANGE TO HEALTH'S BEHAVIOUR OR ITS LINES (ruling a): the same scenario through the health-only shape and this
     * one writes the same HEALTH lines, in the same order, and leaves the same health.
     */
    @Test
    void healthsLinesAreUnchangedByMana() {
        List<String> healthOnly = new ArrayList<>();
        Repo otherRepo = new Repo();
        Logger quiet = Logger.getLogger("ManaArrivalsTest.other");
        quiet.setUseParentHandlers(false);
        ProfileService otherProfiles = new ProfileService(otherRepo, quiet, () -> 1L);
        HealthArrivals[] box = new HealthArrivals[1];
        CombatantStats otherStats = new CombatantStats(change -> { if (box[0] != null) box[0].observe(change); });
        HealthArrivals plain = new HealthArrivals(otherStats, otherProfiles, healthOnly::add, () -> tick);
        box[0] = plain;
        otherProfiles.bindLiveFields(plain::liveFields);

        join(130.0);
        otherRepo.saved.put(HIM, PlayerProfile.fresh(HIM).withSavedHealth(150.0).withSavedMana(130.0));
        otherProfiles.onJoin(HIM);
        otherStats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        plain.begin(HIM, HealthArrival.Cause.JOIN);

        stats.damage(HIM, 7.0, null, false);
        otherStats.damage(HIM, 7.0, null, false);
        arrivals.liveFields(HIM);
        plain.liveFields(HIM);
        pass(true);
        otherStats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));
        plain.afterPass(HIM, "Ben", true);
        profiles.onQuit(HIM);
        otherProfiles.onQuit(HIM);

        assertEquals(healthOnly, lines.stream().filter(l -> l.startsWith("HEALTH ")).toList());
        assertEquals(3, healthOnly.size(), "a pending save, the arrival, the quit's save: " + healthOnly);
        assertEquals(otherStats.current(HIM), stats.current(HIM));
        assertEquals(otherRepo.saved.get(HIM).savedHealth(), repo.saved.get(HIM).savedHealth());
    }
}
