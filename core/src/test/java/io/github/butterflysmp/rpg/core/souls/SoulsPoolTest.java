package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S1 (the seat, 2026-11-28): SOULS IN THE POOL. Absent is 0 (never the max: the mana behaviour is the mutation), no
 * regeneration, whole numbers, a gain capped at the max; and S9: a cost naming "souls" is refused below it and spends
 * exactly it at or above it, through the same {@code tryConsume} mana uses.
 *
 * <p>The pool here is built the way {@code RpgPlugin} builds it: a per-resource ceiling (mana 100, souls a value the
 * test moves) and a per-resource rate (mana 1/tick, souls 0). The figures are chosen so no two collide: mana 100, souls
 * max 30, souls staged 7 and 25.
 */
class SoulsPoolTest {

    private static final UUID HIM = new UUID(0, 41);

    private static final class Rig {
        final AtomicLong tick = new AtomicLong(1000);
        final double[] soulsMax = {30};
        final ResourcePool pool = new ResourcePool(tick::get,
                (MaxResolver) (owner, id) -> Souls.RESOURCE.equals(id) ? soulsMax[0] : 100,
                (RegenResolver) (owner, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);
    }

    /** THE TRAP (S1): an owner with no souls entry reads 0. Mana's absent owner is full (the control, same pool). */
    @Test
    void absentSouls_readZero_neverTheMax_whileAbsentManaReadsFull() {
        Rig r = new Rig();
        assertEquals(0.0, r.pool.current(HIM, Souls.RESOURCE), "souls start EMPTY: absent is 0, never 30");
        assertEquals(100.0, r.pool.current(HIM, ResourceCost.DEFAULT_RESOURCE), "the control: mana starts full");
        assertTrue(ResourcePool.startsEmpty(ResourceCost.SOULS));
        assertFalse(ResourcePool.startsEmpty(ResourceCost.DEFAULT_RESOURCE));
    }

    /** S1 through the OTHER absent read: a souls cost on an owner with no entry is refused, nothing spent. */
    @Test
    void absentSouls_cannotBeSpent() {
        Rig r = new Rig();
        assertFalse(r.pool.tryConsume(HIM, Souls.RESOURCE, 1), "absent reads 0 inside tryConsume too");
        assertEquals(0.0, r.pool.current(HIM, Souls.RESOURCE));
    }

    /** S1: no regeneration and no drain. Seven stays seven across 6000 ticks. */
    @Test
    void soulsNeitherRegenerateNorDrain() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, Souls.RESOURCE, 7);
        r.tick.addAndGet(6000);
        assertEquals(7.0, r.pool.current(HIM, Souls.RESOURCE));
    }

    /** S4's cap, at the pool: +1 from 28 is 29, from 29 is 30, at 30 nothing; at a max of 0 nothing, and no entry made. */
    @Test
    void aGain_isCappedAtTheMax_andAtMaxZeroNothingMoves() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, Souls.RESOURCE, 28);
        assertEquals(new ResourcePool.Change(28, 29), r.pool.gain(HIM, Souls.RESOURCE, 1));
        assertEquals(new ResourcePool.Change(29, 30), r.pool.gain(HIM, Souls.RESOURCE, 1));
        assertEquals(new ResourcePool.Change(30, 30), r.pool.gain(HIM, Souls.RESOURCE, 1), "at max: no gain past it");
        assertEquals(new ResourcePool.Change(30, 30), r.pool.gain(HIM, Souls.RESOURCE, 5));

        Rig zero = new Rig();
        zero.soulsMax[0] = 0;
        assertEquals(new ResourcePool.Change(0, 0), zero.pool.gain(HIM, Souls.RESOURCE, 1), "max 0: nothing");
        assertTrue(zero.pool.stored(HIM, Souls.RESOURCE).isEmpty(), "and no entry was written");
    }

    /** {@code /rpg mana refill} clears MANA alone: his souls survive it. The all-resources clear would empty them. */
    @Test
    void clearingManaAlone_keepsSouls() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, Souls.RESOURCE, 7);
        r.pool.tryConsume(HIM, ResourceCost.DEFAULT_RESOURCE, 40);
        r.pool.clear(HIM, ResourceCost.DEFAULT_RESOURCE);
        assertEquals(100.0, r.pool.current(HIM, ResourceCost.DEFAULT_RESOURCE), "mana refilled");
        assertEquals(7.0, r.pool.current(HIM, Souls.RESOURCE), "souls kept");
        r.pool.clear(HIM);
        assertEquals(0.0, r.pool.current(HIM, Souls.RESOURCE), "the all-resources clear EMPTIES souls: quit only");
    }

    /** {@code stored} is the written amount, not the clamped read: max 0 reads 0 while 25 is still held. */
    @Test
    void stored_isTheWrittenAmount_notTheClampedRead() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, Souls.RESOURCE, 25);
        r.soulsMax[0] = 0;
        assertEquals(0.0, r.pool.current(HIM, Souls.RESOURCE));
        assertEquals(25.0, r.pool.stored(HIM, Souls.RESOURCE).orElseThrow());
    }

    // ------------------------------------------------------------------ S9: the spending path

    private static AbilityDefinition soulCost(double amount) {
        return new AbilityDefinition("soul_test", "soul_test", "undead", 20, new ResourceCost(ResourceCost.SOULS, amount),
                new CastSpec.Projectile(1.2, 0.03, 100), List.of(new EffectSpec.Damage(5, "undead")));
    }

    private static CombatantSnapshot him() {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0,
                0.0);
    }

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    /**
     * S9: a cost naming "souls" is REFUSED below it (2 against 3: InsufficientResource, nothing spent, no cooldown) and
     * spends EXACTLY its cost at it (3 -> 0) and above it (5 -> 2). Mana is untouched throughout.
     */
    @Test
    void aSoulsCost_isRefusedBelow_andSpendsExactlyAtOrAbove() {
        for (int[] row : new int[][] {{2, 2, 0}, {3, 0, 1}, {5, 2, 1}}) {
            Rig r = new Rig();
            AbilityRegistry registry = new AbilityRegistry();
            AbilityDefinition def = soulCost(3);
            registry.register(def);
            AbilityService service = new AbilityService(registry, new CooldownTracker(r.tick::get), r.pool);
            r.pool.setCurrent(HIM, Souls.RESOURCE, row[0]);
            AbilityService.CastResult result = service.fireTrigger(him(), def, FORWARD);
            if (row[2] == 0) {
                AbilityService.CastResult.InsufficientResource refused =
                        assertInstanceOf(AbilityService.CastResult.InsufficientResource.class, result, "at " + row[0]);
                assertEquals(ResourceCost.SOULS, refused.resourceId());
                assertEquals(3.0, refused.required());
                assertEquals(2.0, refused.available());
            } else {
                assertInstanceOf(AbilityService.CastResult.Success.class, result, "at " + row[0]);
            }
            assertEquals(row[1], r.pool.current(HIM, Souls.RESOURCE), "souls after, from " + row[0]);
            assertEquals(100.0, r.pool.current(HIM, ResourceCost.DEFAULT_RESOURCE), "mana untouched");
        }
    }

    /** The two lines, whole, every field named (S2, S4). */
    @Test
    void theTraceLines_whole() {
        assertEquals("SOULS gain player=Ben victim=zombie harvesting=1 before=0 after=1 max=10 tick=5000",
                Souls.gainLine("Ben", "zombie", 1.0, 0, 1, 10, 5000));
        assertEquals("SOULS gain player=Ben victim=zombie harvesting=0 before=4 after=4 max=10 tick=5001",
                Souls.gainLine("Ben", "zombie", 0.0, 4, 4, 10, 5001));
        assertEquals("SOULS clamp player=Ben before=25 after=10 max=10 tick=5002",
                Souls.clampLine("Ben", 25, 10, 10, 5002));
    }

    // S2's element-base row was DELETED with the base (U2, 2026-11-29); its replacements are SoulsTransitionTest's
    // noFragment_maxZeroAndHarvestingZero and soulVesselIsTwentyMax_reaperIsOneHarvesting_andBothSum.

    /** U2: the line the Build screen and the fragment sheet print for each souls fragment (AccessoryLoreLines). */
    @Test
    void theFragmentLinesReadAsTheSheetsLabels() {
        assertEquals("+20 Max Souls", io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines.modifier(
                io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_SOULS, 20, null));
        assertEquals("+1 Soul Harvesting", io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines.modifier(
                io.github.butterflysmp.rpg.core.accessory.AccessoryStat.SOUL_HARVESTING, 1, null));
    }

    /** S4: floor(harvesting); 0 at or below 0 and for NaN. */
    @Test
    void perKill_isTheFloorOfHarvesting() {
        assertEquals(0, Souls.perKill(0));
        assertEquals(0, Souls.perKill(0.9));
        assertEquals(1, Souls.perKill(1));
        assertEquals(2, Souls.perKill(2.7));
        assertEquals(0, Souls.perKill(-1));
        assertEquals(0, Souls.perKill(Double.NaN));
    }
}
