package io.github.butterflysmp.rpg.paper.health;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * H1 and H3 (the seat, 2026-12-03): THE RESTORE RUNS ONCE PER JOIN AND ONCE PER RESPAWN, after the first reconcile pass
 * that has his loaded profile, accessories and build behind it; never again in that life. Driven on a real store and a
 * real {@code ProfileService} over an in-memory repository; the pass itself is the caller's ({@code PlayerHealthSystem}).
 */
class HealthArrivalsTest {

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

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000e5");

    private Repo repo;
    private ProfileService profiles;
    private HealthArrivals arrivals;
    private CombatantStats stats;
    private final List<String> lines = new ArrayList<>();
    private long tick = 1000;

    @BeforeEach
    void setUp() {
        repo = new Repo();
        Logger quiet = Logger.getLogger("HealthArrivalsTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        profiles = new ProfileService(repo, quiet, () -> 1L);
        // The store's listener is the arrivals' observe, as PlayerHealthSystem.onChange forwards it in production.
        HealthArrivals[] box = new HealthArrivals[1];
        stats = new CombatantStats(change -> { if (box[0] != null) box[0].observe(change); });
        arrivals = new HealthArrivals(stats, profiles, lines::add, () -> tick);
        box[0] = arrivals;
        profiles.bindLiveFields(arrivals::liveFields);
    }

    /** A join as PlayerHealthSystem does it: the profile starts loading, he is registered at 100, the window opens. */
    private void join(Double savedHealth) {
        PlayerProfile p = PlayerProfile.fresh(HIM);
        repo.saved.put(HIM, savedHealth == null ? p : p.withSavedHealth(savedHealth));
        profiles.onJoin(HIM);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        arrivals.begin(HIM, HealthArrival.Cause.JOIN);
    }

    /** One reconcile pass: his max converged (+100: his level), then the arrival step. */
    private OptionalDouble pass(boolean loaded) {
        stats.reconcileMaxModifiers(HIM, Map.of("level", 100.0));
        return arrivals.afterPass(HIM, "Ben", loaded);
    }

    @Test
    void aJoinRestoresWhatHeLoggedOutWith_onceAndNeverAgain() {
        join(150.0);
        assertEquals(100.0, stats.current(HIM), "registered at the base");
        assertEquals(OptionalDouble.of(150.0), pass(true));
        assertEquals(150.0, stats.current(HIM));
        assertEquals(List.of("HEALTH ARRIVAL player=Ben cause=join target=150.000 max=200.000 net=0.000 result=150.000 tick=1000"),
                lines);
        stats.damage(HIM, 20.0, null, false);
        assertEquals(OptionalDouble.empty(), pass(true), "never again in that life");
        assertEquals(130.0, stats.current(HIM));
        assertEquals(1, lines.size());
    }

    @Test
    void nothingIsRestoredUntilEverythingHasLoaded() {
        join(150.0);
        assertEquals(OptionalDouble.empty(), pass(false));
        assertEquals(OptionalDouble.empty(), pass(false));
        assertEquals(0, lines.size());
        assertEquals(OptionalDouble.of(150.0), pass(true));
    }

    /** "Loaded" is the caller's flag, but the profile is read here: a flag that lied cannot restore from nothing. */
    @Test
    void aProfileThatNeverLoads_restoresNothing_andTheQuitWritesNothingOverIt() {
        repo.pendingLoad = new CompletableFuture<>();
        profiles.onJoin(HIM);
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        arrivals.begin(HIM, HealthArrival.Cause.JOIN);
        assertEquals(OptionalDouble.empty(), pass(true));
        assertEquals(0, lines.size());
        PlayerProfile stored = PlayerProfile.fresh(HIM).withSavedHealth(42.0);   // ONE instance: fresh() stamps the clock
        assertEquals(stored, arrivals.liveFields(HIM).apply(stored), "unrestored: the live fields leave the stored value alone");
    }

    @Test
    void aFirstEverLoginIsFull_hisMaxNotOneHundred() {
        join(null);
        assertEquals(OptionalDouble.of(200.0), pass(true));
        assertTrue(lines.get(0).contains(" target=full max=200.000 net=0.000 result=200.000 "), lines.get(0));
    }

    @Test
    void aSavedValueAboveHisMaxIsCapped() {
        join(260.0);
        assertEquals(OptionalDouble.of(200.0), pass(true));
    }

    @Test
    void whatHeTookInTheWindowIsCarried() {
        join(150.0);
        stats.damage(HIM, 30.0, null, false);   // a hit before his max is known
        assertEquals(OptionalDouble.of(120.0), pass(true));
        assertTrue(lines.get(0).contains(" net=-30.000 result=120.000 "), lines.get(0));
    }

    @Test
    void aManWhoDiedInTheWindowStaysDead_andNothingIsWritten() {
        join(150.0);
        stats.damage(HIM, 100.0, null, false);
        assertEquals(0.0, stats.current(HIM));
        assertEquals(OptionalDouble.of(0.0), pass(true));
        assertEquals(0.0, stats.current(HIM), "stays dead");
        assertTrue(lines.get(0).contains(" result=0.000 "), lines.get(0));
    }

    @Test
    void aRespawnIsFull_whateverWasSaved_andTheCacheForgetsTheOldValue() {
        join(150.0);
        pass(true);
        stats.damage(HIM, 150.0, null, false);   // he dies
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);   // the respawn's register
        arrivals.begin(HIM, HealthArrival.Cause.RESPAWN);
        assertEquals(OptionalDouble.empty(), profiles.profile(HIM).orElseThrow().savedHealth(),
                "a quit in the respawn window saves none: the next join is at full");
        // AND THE TARGET IS FULL BY THE CAUSE, NOT BECAUSE THE CACHE WAS EMPTIED: a value put back in the cache (measured:
        // without this line, the mutation that took a respawn's target from the profile stayed green) is not read.
        profiles.setSavedHealth(HIM, OptionalDouble.of(150.0));
        assertEquals(OptionalDouble.of(200.0), pass(true));
        assertEquals("HEALTH ARRIVAL player=Ben cause=respawn target=full max=200.000 net=0.000 result=200.000 tick=1000",
                lines.get(1));
    }

    @Test
    void theLiveFieldsSaveHisCurrentHealthOnceLive_andAbsentAtZero() {
        join(150.0);
        PlayerProfile any = PlayerProfile.fresh(HIM).withSavedHealth(9.0);
        assertEquals(any, arrivals.liveFields(HIM).apply(any), "pending: the stored value stands");
        pass(true);
        stats.damage(HIM, 12.5, null, false);
        assertEquals(OptionalDouble.of(137.5), arrivals.liveFields(HIM).apply(any).savedHealth());
        stats.damage(HIM, 500.0, null, false);
        assertEquals(OptionalDouble.empty(), arrivals.liveFields(HIM).apply(any).savedHealth(), "a dead quit saves absent");
    }

    @Test
    void theQuitSavesTheLiveValueToDisk_andForgetDropsHim() {
        join(150.0);
        pass(true);
        stats.damage(HIM, 50.0, null, false);
        profiles.onQuit(HIM);
        assertEquals(OptionalDouble.of(100.0), repo.saved.get(HIM).savedHealth());
        arrivals.forget(HIM);
        stats.clear(HIM);
        PlayerProfile any = PlayerProfile.fresh(HIM).withSavedHealth(9.0);
        assertEquals(any, arrivals.liveFields(HIM).apply(any));
    }

    /** H6: a selftest run HOLDS his saved health at its start's value until its restore has written the store back. */
    @Test
    void aHoldFreezesTheSavedValue_andTheReleaseReturnsToLive() {
        join(150.0);
        pass(true);
        // THE RUN-START VALUE (140) IS STAGED UNEQUAL TO THE LOGIN'S (150) ALREADY IN THE CACHE: staged equal, the hold's
        // own write was invisible (measured: the mutation that deleted it stayed green).
        stats.damage(HIM, 10.0, null, false);
        arrivals.hold(HIM, stats.current(HIM));
        assertEquals(OptionalDouble.of(140.0), profiles.profile(HIM).orElseThrow().savedHealth());
        stats.damage(HIM, 80.0, null, false);   // a row wounds him
        PlayerProfile any = PlayerProfile.fresh(HIM).withSavedHealth(9.0);
        assertEquals(any, arrivals.liveFields(HIM).apply(any), "held: no mid-run value reaches a save");
        profiles.setStarEnabled(HIM, false);    // a write-through mid-run
        assertEquals(OptionalDouble.of(140.0), repo.saved.get(HIM).savedHealth(), "the run-start value, not 60");
        arrivals.release(HIM);
        assertEquals(OptionalDouble.of(60.0), arrivals.liveFields(HIM).apply(any).savedHealth(), "live again");
    }

    /** A stop or a quit during a run, before its delayed health write: the held value is what is saved. */
    @Test
    void aStopDuringAHoldSavesTheHeldValue() {
        join(150.0);
        pass(true);
        stats.damage(HIM, 10.0, null, false);   // 140 at the run's start, unequal to the 150 cached at login
        arrivals.hold(HIM, stats.current(HIM));
        stats.damage(HIM, 80.0, null, false);
        profiles.saveAllAndClear().join();
        assertEquals(OptionalDouble.of(140.0), repo.saved.get(HIM).savedHealth());
    }

    /**
     * THE SAVE'S LINE, so a gate can read what a save wrote against the store's current at that moment: one per save of a
     * tracked player, by named fields; none for a player in no state.
     */
    @Test
    void everySaveOfATrackedPlayerWritesOneLine() {
        join(150.0);
        PlayerProfile any = PlayerProfile.fresh(HIM).withSavedHealth(9.0);
        arrivals.liveFields(HIM);
        assertEquals("HEALTH SAVE player=" + HIM + " state=pending current=100.000 writes=kept tick=1000", lines.get(0));
        pass(true);
        stats.damage(HIM, 12.5, null, false);
        tick = 1200;
        arrivals.liveFields(HIM).apply(any);
        assertEquals("HEALTH SAVE player=" + HIM + " state=live current=137.500 writes=137.500 tick=1200", lines.get(2));
        arrivals.hold(HIM, 137.5);
        arrivals.liveFields(HIM);
        assertEquals("HEALTH SAVE player=" + HIM + " state=held current=137.500 writes=kept tick=1200", lines.get(3));
        arrivals.release(HIM);
        stats.damage(HIM, 500.0, null, false);
        arrivals.liveFields(HIM);
        assertEquals("HEALTH SAVE player=" + HIM + " state=live current=0.000 writes=none tick=1200", lines.get(4));
        arrivals.forget(HIM);
        arrivals.liveFields(HIM);
        assertEquals(5, lines.size(), "no line for a player in no state");
    }

    /** H4: a mob is never registered here, and a change to anyone without a window is ignored. */
    @Test
    void mobsAreUntouched() {
        UUID mob = UUID.fromString("00000000-0000-0000-0000-0000000000e6");
        stats.bootstrapIfAbsent(mob, 40.0, 3.0, false);
        stats.damage(mob, 10.0, HIM, true);
        assertEquals(30.0, stats.current(mob));
        assertEquals(OptionalDouble.empty(), arrivals.afterPass(mob, "zombie", true));
        PlayerProfile any = PlayerProfile.fresh(mob);
        assertEquals(any, arrivals.liveFields(mob).apply(any));
        assertEquals(0, lines.size());
    }
}
