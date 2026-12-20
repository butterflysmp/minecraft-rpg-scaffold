package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.souls.SoulSiphon;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SOUL SIPHON AT THE SERVICE (the seat's brief of 2026-12-20, F3 to F5): the siphon the pass kept is read at the kill, ONE
 * draw, the extra paid through the kill's own gain (so the max clamps it), and a line for every roll, paid or not, before
 * the gain line. Real core objects, a real ProfileService, the souls service's own rig (SoulsServiceTest's). Staged values
 * never collide: stored 4, max 30 (Soul Bank III), the knife's harvesting 1, Soul Siphon III's 5.
 */
class SoulSiphonServiceTest {

    private static final UUID HIM = new UUID(0, 44);
    private static final Map<String, Double> BANK_III = Map.of("soulbank:CHEST", 30.0);
    private static final Map<String, Double> KNIFE = Map.of("weapon:MAIN_HAND", 1.0);
    private static final SoulSiphon.Held SIPHON_III = SoulSiphon.Held.of(3, List.of(1, 3, 5), 0.2);

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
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

    private static final class Rig {
        final AtomicLong tick = new AtomicLong(7000);
        final CombatantStats stats = new CombatantStats();
        final ResourcePool pool = new ResourcePool(tick::get,
                (MaxResolver) (o, id) -> Souls.RESOURCE.equals(id) ? stats.maxSoulsValue(o) : 100,
                (RegenResolver) (o, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);
        final Repo repo = new Repo();
        final ProfileService profiles;
        final List<String> lines = new ArrayList<>();
        final double[] next = {0.5};
        final AtomicInteger draws = new AtomicInteger();
        final SoulsService souls;

        Rig(int stored) {
            Logger quiet = Logger.getLogger("SoulSiphonServiceTest");
            quiet.setUseParentHandlers(false);
            quiet.setLevel(Level.OFF);
            profiles = new ProfileService(repo, quiet, () -> 1L);
            repo.saved.put(HIM, PlayerProfile.fresh(HIM).withSouls(stored));
            profiles.onJoin(HIM);
            stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
            souls = new SoulsService(stats, pool, profiles, lines::add, () -> true, tick::get,
                    () -> { draws.incrementAndGet(); return next[0]; });
            souls.reconcile(HIM, "Ben", BANK_III, KNIFE);
        }
    }

    /** A paying draw: the kill's 1 plus the siphon's 5, one gain; the siphon line, then the gain line. */
    @Test
    void aPayingRollAddsItsSoulsToTheKillsOwn() {
        Rig r = new Rig(4);
        r.souls.siphon(HIM, SIPHON_III);
        r.next[0] = 0.1;
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(10.0, r.souls.current(HIM), "4 + 1 + 5");
        assertEquals(1, r.draws.get());
        assertEquals(List.of(
                "SOULS siphon player=Ben level=3 roll=0.100 chance=0.200 paid=true extra=5 tick=7000",
                "SOULS gain player=Ben victim=zombie harvesting=1 before=4 after=10 max=30 tick=7000"), r.lines);
    }

    /** A draw that does not pay is logged too, and the kill pays its own 1 alone. */
    @Test
    void aMissIsLoggedAndPaysTheKillAlone() {
        Rig r = new Rig(4);
        r.souls.siphon(HIM, SIPHON_III);
        r.next[0] = 0.2;
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(5.0, r.souls.current(HIM));
        assertEquals(List.of(
                "SOULS siphon player=Ben level=3 roll=0.200 chance=0.200 paid=false extra=0 tick=7000",
                "SOULS gain player=Ben victim=zombie harvesting=1 before=4 after=5 max=30 tick=7000"), r.lines);
    }

    /** No siphon kept for him (none in hand last pass): no draw, no siphon line, the kill as today. */
    @Test
    void noSiphonNoDrawNoLine() {
        Rig r = new Rig(4);
        r.next[0] = 0.0;
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(5.0, r.souls.current(HIM));
        assertEquals(0, r.draws.get());
        assertEquals(List.of("SOULS gain player=Ben victim=zombie harvesting=1 before=4 after=5 max=30 tick=7000"), r.lines);
        r.souls.siphon(HIM, SIPHON_III);
        r.souls.siphon(HIM, SoulSiphon.Held.NONE);
        assertEquals(SoulSiphon.Held.NONE, r.souls.siphonOf(HIM), "the next pass's none removes it");
    }

    /** The max clamps the sum: at 27 of 30, 1 + 5 lands on 30. */
    @Test
    void theMaxClampsTheSum() {
        Rig r = new Rig(27);
        r.souls.siphon(HIM, SIPHON_III);
        r.next[0] = 0.0;
        r.souls.onKill(HIM, "Ben", "zombie", 1.0);
        assertEquals(30.0, r.souls.current(HIM));
    }

    /**
     * AMENDMENT 1, A1 (the seat, 2026-12-20): an UNSEEDED killer rolls nothing. His gain is refused (the seed would
     * overwrite it), so a {@code paid=true} line would log a pay that never reached his pool. No draw, no siphon line,
     * nothing gained; the gain line as before (before == after).
     */
    @Test
    void anUnseededKillerRollsNothingAndLogsNoSiphonLine() {
        Rig r = new Rig(4);
        UUID unseeded = new UUID(0, 45);
        r.souls.siphon(unseeded, SIPHON_III);
        r.next[0] = 0.1;
        assertEquals(false, r.souls.isSeeded(unseeded), "the fixture's killer must be unseeded");
        r.souls.onKill(unseeded, "Ann", "zombie", 1.0);
        assertEquals(0, r.draws.get(), "no draw for an unseeded killer");
        assertEquals(0.0, r.souls.current(unseeded));
        assertEquals(1, r.lines.size(), "the gain line alone: " + r.lines);
        assertEquals(true, r.lines.get(0).startsWith("SOULS gain player=Ann "), r.lines.get(0));
        assertEquals(true, r.lines.get(0).contains(" before=0 after=0 "), r.lines.get(0));
    }

    /**
     * AMENDMENT 1, A3 (the seat, 2026-12-20): the WIRING half of "a kill that does not count rolls nothing". {@code onKill}
     * asks the roll with COUNTS and relies on {@link SoulKills} returning first on any other verdict; this drives the REAL
     * door with a summon's killing blow (a real SummonStore, inside the blow) for an owner with Soul Siphon III kept and a
     * draw that would pay: no draw, no siphon line, nothing gained, the skip line alone.
     */
    @Test
    void aSummonsKillingBlowReachesNoDrawThroughTheDoor() {
        Rig r = new Rig(4);
        r.souls.siphon(HIM, SIPHON_III);
        r.next[0] = 0.0;
        org.bukkit.NamespacedKey tag = new org.bukkit.NamespacedKey("rpg", "summon_owner");
        io.github.butterflysmp.rpg.core.summon.SummonStore summons = new io.github.butterflysmp.rpg.core.summon.SummonStore();
        UUID victimId = new UUID(0, 46);
        org.bukkit.persistence.PersistentDataContainer pdc = (org.bukkit.persistence.PersistentDataContainer)
                java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                        new Class<?>[]{org.bukkit.persistence.PersistentDataContainer.class}, (p, m, a) -> switch (m.getName()) {
                            case "has" -> false;   // the victim is NOT a summon: the verdict is the blow's, SUMMON_KILL
                            default -> throw new UnsupportedOperationException(m.getName());
                        });
        org.bukkit.entity.Zombie victim = (org.bukkit.entity.Zombie) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{org.bukkit.entity.Zombie.class}, (p, m, a) -> switch (m.getName()) {
                    case "getType" -> org.bukkit.entity.EntityType.ZOMBIE;
                    case "getUniqueId" -> victimId;
                    case "getPersistentDataContainer" -> pdc;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        org.bukkit.entity.Player killer = (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{org.bukkit.entity.Player.class}, (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> HIM;
                    case "getName" -> "Ben";
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        SoulKills door = new SoulKills(r.stats, summons, tag, r.souls, r.lines::add, () -> true, r.tick::get);
        summons.blowStarted(victimId);
        try {
            door.onCreditedKill(killer, victim);
        } finally {
            summons.blowEnded(victimId);
        }
        assertEquals(0, r.draws.get(), "a summon's kill draws nothing");
        assertEquals(4.0, r.souls.current(HIM), "nothing gained");
        assertEquals(List.of("SOULS skip player=Ben victim=zombie reason=summon_kill tick=7000"), r.lines);
    }

    /** Quit forgets what the pass kept. */
    @Test
    void quitForgetsTheSiphon() {
        Rig r = new Rig(4);
        r.souls.siphon(HIM, SIPHON_III);
        r.souls.onQuit(HIM);
        assertEquals(SoulSiphon.Held.NONE, r.souls.siphonOf(HIM));
    }
}
