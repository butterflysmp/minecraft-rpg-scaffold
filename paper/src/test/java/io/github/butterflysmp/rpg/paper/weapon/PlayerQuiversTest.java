package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.QuiverState;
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
 * clamp at a write, and the settle-in-full at a quit and a stop, read back off what the repository was given to save.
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
    private PlayerQuivers quivers;

    @BeforeEach
    void setUp() {
        repo = new Repo();
        Logger quiet = Logger.getLogger("PlayerQuiversTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        profiles = new ProfileService(repo, quiet, () -> 4242L);
        quivers = new PlayerQuivers(id -> flat.getOrDefault(id, 0.0), id -> percent.getOrDefault(id, 0.0), lines::add,
                () -> trace);
        quivers.bind(PlayerQuivers.Profiles.over(profiles));
    }

    private void joinWithSaved(int saved) {
        repo.saved.put(ben, PlayerProfile.fresh(ben).withQuiver(saved));
        profiles.onJoin(ben);
    }

    private int savedOnDisk() {
        return repo.saved.get(ben).quiver();
    }

    /** Q6: AT A JOIN THE COUNT IS THE SAVED ONE, NOT CLAMPED: 40 saved against a capacity of 24 reads 40. */
    @Test
    void aJoinSeedsTheSavedCountUnclamped() {
        joinWithSaved(40);
        assertEquals(24, quivers.capacity(ben));
        assertEquals(40, quivers.read(ben, "Ben", 100).orElseThrow().quiver().count());
        assertEquals(List.of("QUIVER seed player=Ben saved=40 count=40 capacity=24 tick=100"), lines);
        quivers.read(ben, "Ben", 101);
        assertEquals(1, lines.size(), "seeded once");
    }

    /** A profile still loading: no quiver, nothing seeded, and a write is refused rather than lost. */
    @Test
    void beforeHisProfileLoadsNothingIsSeededOrWritten() {
        repo.pendingLoad = new CompletableFuture<>();
        profiles.onJoin(ben);
        assertTrue(quivers.read(ben, "Ben", 100).isEmpty());
        assertFalse(quivers.write(ben, "Ben", 100, q -> q.set(10, 24)));
        assertFalse(quivers.seeded(ben));
        repo.pendingLoad.complete(Optional.of(PlayerProfile.fresh(ben).withQuiver(7)));
        assertEquals(7, quivers.read(ben, "Ben", 101).orElseThrow().quiver().count(), "seeded once it loads");
    }

    /** Q5: absent reads 0 (SEAT PLACEHOLDER: a player starts with an empty quiver). */
    @Test
    void aProfileWithNoKeyStartsEmpty() {
        repo.saved.put(ben, PlayerProfile.fresh(ben));
        profiles.onJoin(ben);
        assertEquals(0, quivers.read(ben, "Ben", 1).orElseThrow().quiver().count());
        assertEquals(QuiverState.Fire.EMPTY, quivers.read(ben, "Ben", 1).orElseThrow().quiver().fireVerdict(1));
    }

    /** Q9: a spend is a write and clamps at the capacity; the seed did not. */
    @Test
    void aSpendIsAWriteAndClampsAtHisCapacity() {
        joinWithSaved(40);
        assertTrue(quivers.write(ben, "Ben", 100, q -> q.spend(1, quivers.capacity(ben))));
        assertEquals(24, quivers.read(ben, "Ben", 100).orElseThrow().quiver().count(), "39 clamped to 24 at the write");
        assertTrue(quivers.write(ben, "Ben", 101, q -> q.spend(3, quivers.capacity(ben))));
        assertEquals(21, quivers.read(ben, "Ben", 101).orElseThrow().quiver().count());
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

    /** Q7/Q8: a reload completes by time; the one read settles it and says so once; the line is under the trace. */
    @Test
    void aReloadCompletesByTimeAtTheOneRead() {
        joinWithSaved(4);
        quivers.write(ben, "Ben", 100, q -> q.beginReload(100, 60, 20));
        assertFalse(quivers.read(ben, "Ben", 159).orElseThrow().completed());
        assertEquals(4, quivers.read(ben, "Ben", 159).orElseThrow().quiver().count());
        PlayerQuivers.Reading done = quivers.read(ben, "Ben", 160).orElseThrow();
        assertTrue(done.completed());
        assertEquals(24, done.quiver().count());
        assertFalse(quivers.read(ben, "Ben", 161).orElseThrow().completed(), "completed once");
        assertTrue(lines.contains("QUIVER reloaded player=Ben count=24 capacity=24 tick=160"), lines.toString());
        trace = false;
        quivers.write(ben, "Ben", 200, q -> q.spend(5, 24).beginReload(200, 10, 5));
        int before = lines.size();
        quivers.read(ben, "Ben", 210);
        assertEquals(before, lines.size(), "the reloaded line is written under the trace only");
    }

    /**
     * Q6: AT A QUIT A RUNNING RELOAD IS SETTLED IN FULL into the count, cached BEFORE the profile saves, and so it is
     * what the file holds. 4 in the quiver and 20 pending at tick 110 of a reload that completes at 160: 24 saved.
     */
    @Test
    void aQuitSettlesARunningReloadInFullBeforeTheProfileSaves() {
        joinWithSaved(4);
        quivers.write(ben, "Ben", 100, q -> q.beginReload(100, 60, 20));
        quivers.onQuit(ben, "Ben");
        profiles.onQuit(ben);
        assertEquals(24, savedOnDisk());
        assertFalse(quivers.seeded(ben), "forgotten");
        assertTrue(lines.contains("QUIVER save player=Ben at=quit count=4 pending=20 saved=24"), lines.toString());
    }

    /** The order is the fix: the profile saved FIRST keeps the old count (the control for the wiring pin below). */
    @Test
    void theOrderMatters_theProfileSavedFirstKeepsTheOldCount() {
        joinWithSaved(4);
        quivers.write(ben, "Ben", 100, q -> q.set(17, 24));
        profiles.onQuit(ben);
        quivers.onQuit(ben, "Ben");
        assertEquals(4, savedOnDisk());
    }

    /** Q6: AT A STOP every seeded player's reload is settled in full and cached before saveAllAndClear. */
    @Test
    void aStopSavesEveryoneSettled() {
        joinWithSaved(10);
        quivers.write(ben, "Ben", 100, q -> q.spend(2, 24).beginReload(100, 60, 6));
        quivers.saveAll();
        profiles.saveAllAndClear().join();
        assertEquals(14, savedOnDisk(), "8 + 6 pending");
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
        assertTrue(checked.containsAll(List.of("read", "write", "onQuit", "saveAll", "capacity")), checked.toString());
    }
}
