package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.QuiverRefill;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PLAYER'S QUIVER, LIVE AND SAVED (the seat's Q5 to Q9, 2026-12-07), over the REAL {@link ProfileService} and its
 * real binding ({@link PlayerQuivers.Profiles#over}) with a repository in memory: the seed at a join, the one read, the
 * refill pass and its clamp, and the save at a quit and a stop, read back off what the repository was given to save.
 *
 * <p>RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload." "The quiver refills itself: 2 arrows a second." "The
 * quiver never holds more than its size."). GONE: {@code aReloadCompletesByTimeAtTheOneRead} and the settle-in-full at a quit
 * and a stop, which pinned the player's reload, and the clamp at a spend, which the refill pass now does.
 */
class PlayerQuiversTest {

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

    private final UUID ben = UUID.fromString("00000000-0000-0000-0000-0000000000b0");
    private Repo repo;
    private ProfileService profiles;
    private final Map<UUID, Double> flat = new ConcurrentHashMap<>();
    private final Map<UUID, Double> percent = new ConcurrentHashMap<>();
    private final List<String> lines = new ArrayList<>();
    private boolean trace = true;
    /** B5a: whether his gear has been read since his last register. */
    private boolean ready = true;
    private PlayerQuivers quivers;

    @BeforeEach
    void setUp() {
        repo = new Repo();
        Logger quiet = Logger.getLogger("PlayerQuiversTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        profiles = new ProfileService(repo, quiet, () -> 4242L);
        quivers = new PlayerQuivers(id -> flat.getOrDefault(id, 0.0), id -> percent.getOrDefault(id, 0.0), id -> ready,
                lines::add, () -> trace);
        quivers.bind(PlayerQuivers.Profiles.over(profiles));
    }

    private void joinWithSaved(int saved) {
        repo.saved.put(ben, PlayerProfile.fresh(ben).withQuiver(saved));
        profiles.onJoin(ben);
    }

    private int savedOnDisk() {
        return repo.saved.get(ben).quiver();
    }

    private int count(long now) {
        return quivers.read(ben, "Ben", now).orElseThrow().count();
    }

    private QuiverRefill.Change pass(long now, boolean drawing, int rate) {
        return quivers.refill(ben, "Ben", now, () -> drawing, () -> rate);
    }

    /** Q6: AT A JOIN THE COUNT IS THE SAVED ONE, NOT CLAMPED: 40 saved against a capacity of 24 reads 40. */
    @Test
    void aJoinSeedsTheSavedCountUnclamped() {
        joinWithSaved(40);
        assertEquals(24, quivers.capacity(ben));
        assertEquals(40, count(100));
        assertEquals(List.of("QUIVER seed player=Ben saved=40 count=40 capacity=24 tick=100"), lines);
        quivers.read(ben, "Ben", 101);
        assertEquals(1, lines.size(), "seeded once");
    }

    /**
     * A2.4 (the seat, 2026-12-23): SEEDED BEFORE HIS GEAR HAS BEEN READ, THE LINE NAMES NO CAPACITY, because the bare 24 it
     * could print is not his: he wears Expanded Quiver leggings and holds 42.
     */
    @Test
    void aSeedBeforeHisGearIsReadPrintsNoCapacity() {
        ready = false;
        joinWithSaved(42);
        count(100);
        assertEquals(List.of("QUIVER seed player=Ben saved=42 count=42 capacity=not-ready tick=100"), lines);
    }

    /** A profile still loading: no quiver, nothing seeded, and a write is refused rather than lost. */
    @Test
    void beforeHisProfileLoadsNothingIsSeededOrWritten() {
        repo.pendingLoad = new CompletableFuture<>();
        profiles.onJoin(ben);
        assertTrue(quivers.read(ben, "Ben", 100).isEmpty());
        assertFalse(quivers.write(ben, "Ben", 100, q -> q.set(10, OptionalInt.of(24))));
        assertEquals(QuiverRefill.Change.NONE, pass(100, false, 20), "and nothing refills");
        assertFalse(quivers.seeded(ben));
        repo.pendingLoad.complete(Optional.of(PlayerProfile.fresh(ben).withQuiver(7)));
        assertEquals(7, count(101), "seeded once it loads");
    }

    /** Q5: absent reads 0 (SEAT PLACEHOLDER: a player starts with an empty quiver). */
    @Test
    void aProfileWithNoKeyStartsEmpty() {
        repo.saved.put(ben, PlayerProfile.fresh(ben));
        profiles.onJoin(ben);
        assertEquals(0, count(1));
        assertTrue(quivers.read(ben, "Ben", 1).orElseThrow().isEmpty());
    }

    /**
     * B5 (Ben: "Taking off Expanded Quiver leggings removes the extra arrows at once."): the pass's next tick clamps, says so
     * once, and the arrows are gone when the size comes back. A spend clamps nothing.
     */
    @Test
    void thePassRemovesWhatHisQuiverNoLongerHolds() {
        flat.put(ben, 18.0);
        joinWithSaved(42);
        assertEquals(QuiverRefill.Change.NONE, pass(99, false, 2));
        flat.remove(ben);   // the leggings off
        assertTrue(quivers.write(ben, "Ben", 100, q -> q.spend(1)));
        assertEquals(41, count(100), "the shot takes its one");
        assertEquals(QuiverRefill.Change.CLAMPED, pass(100, true, 2), "even while he draws");
        assertEquals(24, count(100));
        assertTrue(lines.contains("QUIVER clamp player=Ben from=41 to=24 tick=100"), lines.toString());
        flat.put(ben, 18.0);
        assertEquals(QuiverRefill.Change.NONE, pass(101, false, 2));
        assertEquals(24, count(101), "back on: the arrows are not returned");
    }

    /**
     * B5a (the seat's R2): UNTIL HIS GEAR HAS BEEN READ, HIS 42 IS NOT CLAMPED TO THE BARE 24, AND NOTHING REFILLS. His leggings
     * are worn, the stats still read none of them, and the pass runs; then they are read, and he has lost nothing.
     */
    @Test
    void aJoinInExpandedQuiverLeggingsLosesNothingBeforeHisGearIsRead() {
        ready = false;
        joinWithSaved(42);
        assertEquals(OptionalInt.empty(), quivers.readyCapacity(ben));
        for (int t = 1; t <= 5; t++) assertEquals(QuiverRefill.Change.NONE, pass(t, false, 20));
        assertEquals(42, count(5));
        assertTrue(quivers.write(ben, "Ben", 5, q -> q.spend(1)));
        assertEquals(41, count(5), "a shot in the window spends its one and clamps nothing");
        flat.put(ben, 18.0);
        ready = true;
        assertEquals(OptionalInt.of(42), quivers.readyCapacity(ben));
        pass(6, false, 2);
        assertEquals(41, count(6));
    }

    /** B2, B3, B10: ten ticks an arrow at 2 a second; a draw adds none; each arrow has its line, under the trace only. */
    @Test
    void thePassRefillsOneArrowAtATimeAndNoneWhileHeDraws() {
        joinWithSaved(4);
        for (int t = 1; t <= 9; t++) assertEquals(QuiverRefill.Change.NONE, pass(t, false, 2));
        assertEquals(QuiverRefill.Change.GAINED, pass(10, false, 2));
        assertEquals(5, count(10));
        assertTrue(lines.contains("QUIVER refill player=Ben count=5 capacity=24 rate=2 tick=10"), lines.toString());
        for (int t = 11; t <= 60; t++) assertEquals(QuiverRefill.Change.NONE, pass(t, true, 2));
        assertEquals(5, count(60), "50 ticks of a draw: none");
        trace = false;
        int before = lines.size();
        for (int t = 61; t <= 70; t++) pass(t, false, 2);
        assertEquals(6, count(70));
        assertEquals(before, lines.size(), "the refill line is written under the trace only");
    }

    /** A full quiver asks neither of his hands: the two reads are only for a quiver with room. */
    @Test
    void aFullQuiverReadsNothingOfHis() {
        joinWithSaved(24);
        assertEquals(QuiverRefill.Change.NONE, quivers.refill(ben, "Ben", 1, () -> { throw new AssertionError("drawing"); },
                () -> { throw new AssertionError("rate"); }));
    }

    /** Q4: his capacity is BASE 24 through his flat and percent stats, read at each call. */
    @Test
    void hisCapacityReadsBothStats() {
        assertEquals(24, quivers.capacity(ben));
        flat.put(ben, 6.0);
        assertEquals(30, quivers.capacity(ben));
        flat.put(ben, 18.0);
        assertEquals(42, quivers.capacity(ben));
        percent.put(ben, 50.0);
        assertEquals(63, quivers.capacity(ben), "(24 + 18) x 1.5");
    }

    /** Q6: AT A QUIT HIS COUNT IS CACHED BEFORE THE PROFILE SAVES, and so it is what the file holds. */
    @Test
    void aQuitPutsHisCountInHisProfileBeforeItSaves() {
        joinWithSaved(4);
        quivers.write(ben, "Ben", 100, q -> q.set(17, OptionalInt.of(24)));
        quivers.onQuit(ben, "Ben");
        profiles.onQuit(ben);
        assertEquals(17, savedOnDisk());
        assertFalse(quivers.seeded(ben), "forgotten");
        assertTrue(lines.contains("QUIVER save player=Ben at=quit count=17 saved=17"), lines.toString());
    }

    /** The order is the fix: the profile saved FIRST keeps the old count (the control for the wiring pin below). */
    @Test
    void theOrderMatters_theProfileSavedFirstKeepsTheOldCount() {
        joinWithSaved(4);
        quivers.write(ben, "Ben", 100, q -> q.set(17, OptionalInt.of(24)));
        profiles.onQuit(ben);
        quivers.onQuit(ben, "Ben");
        assertEquals(4, savedOnDisk());
    }

    /** Q6: AT A STOP every seeded player's count is cached before saveAllAndClear. */
    @Test
    void aStopSavesEveryone() {
        joinWithSaved(10);
        quivers.write(ben, "Ben", 100, q -> q.spend(2));
        quivers.saveAll();
        profiles.saveAllAndClear().join();
        assertEquals(8, savedOnDisk());
    }

    /** A player whose quiver was never read this session: his saved count is left exactly as it was. */
    @Test
    void aPlayerNeverSeededLeavesHisSavedCountAlone() {
        joinWithSaved(40);
        quivers.onQuit(ben, "Ben");
        profiles.onQuit(ben);
        assertEquals(40, savedOnDisk());
    }

    /**
     * ONE COUNT FOR EVERY BOW (Q1): nothing in this store is keyed by a weapon. No public method takes a weapon or a
     * weapon id, so two bows cannot have two counts; every bow's rounds route here by {@code RoundStore.PLAYER_QUIVER}.
     */
    @Test
    void nothingHereIsKeyedByAWeapon() {
        List<String> checked = new ArrayList<>();
        for (Method m : PlayerQuivers.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers())) continue;
            for (Class<?> t : m.getParameterTypes()) {
                assertFalse(t == WeaponDefinition.class, m.getName() + " takes a weapon");
            }
            checked.add(m.getName());
        }
        assertTrue(checked.containsAll(List.of("read", "write", "refill", "onQuit", "saveAll", "capacity")), checked.toString());
    }
}
