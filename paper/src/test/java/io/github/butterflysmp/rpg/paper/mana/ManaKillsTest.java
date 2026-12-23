package io.github.butterflysmp.rpg.paper.mana;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ManaSiphon;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA SIPHON'S DOOR (the seat's brief of 2026-12-22, M2 and M3), driven through the REAL {@link ManaKills} with Bukkit
 * bodies faked by proxies (no server): the souls' victim rules before any draw, the hand asked only on a kill that counts,
 * one draw, the gain capped at his maximum, and one line per paid roll only.
 */
class ManaKillsTest {

    private static final UUID HIM = new UUID(0, 92);
    private static final NamespacedKey TAG = new NamespacedKey("rpg", "summon_owner");
    private static final ManaSiphon.Held III = new ManaSiphon.Held(3, 5, 0.2);

    private static final class Rig {
        final double[] next = {0.1};
        final AtomicInteger draws = new AtomicInteger();
        final AtomicInteger handReads = new AtomicInteger();
        final ManaSiphon.Held[] hand = {III};
        final List<String> lines = new ArrayList<>();
        final SummonStore summons = new SummonStore();
        final ResourcePool pool = new ResourcePool(new AtomicLong(1)::get, (MaxResolver) (o, id) -> 100,
                (RegenResolver) (o, id) -> 0.0);
        final ManaKills door = new ManaKills(summons, TAG, p -> { handReads.incrementAndGet(); return hand[0]; }, pool,
                () -> { draws.incrementAndGet(); return next[0]; }, lines::add, () -> 7000L);

        double mana() {
            return pool.current(HIM, ResourceCost.DEFAULT_RESOURCE);
        }
    }

    private static Player killer() {
        return (Player) Proxy.newProxyInstance(ManaKillsTest.class.getClassLoader(), new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> HIM;
                    case "getName" -> "Ben";
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static PersistentDataContainer pdc(boolean summonTag) {
        return (PersistentDataContainer) Proxy.newProxyInstance(ManaKillsTest.class.getClassLoader(),
                new Class<?>[]{PersistentDataContainer.class}, (p, m, a) -> switch (m.getName()) {
                    case "has" -> summonTag;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static LivingEntity victim(Class<? extends LivingEntity> kind, UUID id, boolean summonTag) {
        return (LivingEntity) Proxy.newProxyInstance(ManaKillsTest.class.getClassLoader(), new Class<?>[]{kind},
                (p, m, a) -> switch (m.getName()) {
                    case "getType" -> kind == Player.class ? EntityType.PLAYER : EntityType.ZOMBIE;
                    case "getUniqueId" -> id;
                    case "getPersistentDataContainer" -> pdc(summonTag);
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static LivingEntity zombie() {
        return victim(Zombie.class, new UUID(0, 50), false);
    }

    /** A counted kill, Mana Siphon III, a paying draw: one hand read, one draw, +5 mana, one line. */
    @Test
    void aCountedKillPays() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.door.onCreditedKill(killer(), zombie());
        assertEquals(1, r.handReads.get());
        assertEquals(1, r.draws.get());
        assertEquals(45.0, r.mana());
        assertEquals(List.of("MANA siphon player=Ben victim=zombie level=3 roll=0.100 chance=0.200 mana=5 before=40.00"
                + " after=45.00 filled=5.00 overflow=0.00 max=100 tick=7000"), r.lines);
    }

    /** M3: at 98 of 100 the 5 fills 2 and stops at his maximum. */
    @Test
    void theGainStopsAtHisMaximum() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 98);
        r.door.onCreditedKill(killer(), zombie());
        assertEquals(100.0, r.mana());
        assertTrue(r.lines.getFirst().contains(" after=100.00 filled=2.00 overflow=3.00 max=100 "), r.lines.getFirst());
    }

    /** A failed roll (exactly 0.2) writes nothing and says nothing. */
    @Test
    void aFailedRollDoesNothingAndSaysNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.next[0] = 0.2;
        r.door.onCreditedKill(killer(), zombie());
        assertEquals(1, r.draws.get(), "it rolled");
        assertEquals(40.0, r.mana());
        assertEquals(List.of(), r.lines);
    }

    /** No Mana Siphon in the hand: no draw, nothing. */
    @Test
    void noEnchantInTheHand_noDraw() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.hand[0] = ManaSiphon.Held.NONE;
        r.door.onCreditedKill(killer(), zombie());
        assertEquals(0, r.draws.get());
        assertEquals(40.0, r.mana());
        assertEquals(List.of(), r.lines);
    }

    /** THE SUMMON EXCLUSION (SoulKillRule, read by SoulKills.verdictOf): a summon victim pays nothing and draws nothing. */
    @Test
    void aSummonVictim_drawsNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.door.onCreditedKill(killer(), victim(Zombie.class, new UUID(0, 51), true));
        assertEquals(0, r.handReads.get(), "the hand is not even read");
        assertEquals(0, r.draws.get());
        assertEquals(40.0, r.mana());
        assertEquals(List.of(), r.lines);
    }

    /** THE SUMMON EXCLUSION, the blow: his summon's killing blow (inside the store's bracket) draws nothing. */
    @Test
    void aSummonsKillingBlow_drawsNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        UUID id = new UUID(0, 52);
        r.summons.blowStarted(id);
        try {
            r.door.onCreditedKill(killer(), victim(Zombie.class, id, false));
        } finally {
            r.summons.blowEnded(id);
        }
        assertEquals(0, r.draws.get());
        assertEquals(40.0, r.mana());
        // CONTROL: the same victim outside the bracket pays.
        r.door.onCreditedKill(killer(), victim(Zombie.class, id, false));
        assertEquals(45.0, r.mana());
    }

    /** A player victim draws nothing. */
    @Test
    void aPlayerVictim_drawsNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.door.onCreditedKill(killer(), victim(Player.class, new UUID(0, 53), false));
        assertEquals(0, r.draws.get());
        assertEquals(40.0, r.mana());
    }
}
