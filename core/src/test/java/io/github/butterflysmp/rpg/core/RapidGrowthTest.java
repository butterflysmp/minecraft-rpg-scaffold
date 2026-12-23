package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.CastTunes;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.PolygonSpread;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.SpreadPattern;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RAPID GROWTH (the seat's brief of 2026-12-22, G1, G2, G3, G8; Ben: "Replace Fast and Fungal enchant with Rapid Growth -
 * +1/2/3 Spores", "I want them to land in a triangle/square/pentagon/hexagon in front of the player"). A SPREAD_COUNT cast
 * tune ADDS its level's value to the right click's spread count; the Blast Fungus's spread is a POLYGON, so the press throws
 * 3 + level chunks onto the corners of a regular polygon about the straight chunk's landing. Through the real cast path on
 * {@link FakeWorld}: a floor at y 0, he stands at the origin, his eye 1.62 above it, looking east.
 */
class RapidGrowthTest {

    static final EnchantBehaviour.CastTune RAPID = new EnchantBehaviour.CastTune("blast_fungus",
            EnchantBehaviour.CastTune.Quantity.SPREAD_COUNT, List.of(1.0, 2.0, 3.0));
    static final EnchantBehaviour.ClusterBombs BOMBS = new EnchantBehaviour.ClusterBombs("blast_fungus",
            List.of(50.0, 75.0, 100.0), "nature", 3.25, "red_mushroom_block", 3, 2.5, 20, 0.25);
    static final Vec3 RIGHT = new Vec3(0, 0, 1);
    static final Aim EAST = new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0), RIGHT);
    static final double RADIUS = 2.5;

    static CastSpec.Projectile polygonShot() {
        return new CastSpec.Projectile(0.7, 0.04, 100, null, "nether_wart_block", null, null,
                CastSpec.Spread.polygon(3, RADIUS), 40);
    }

    static AbilityDefinition fungus(String weapon) {
        return new AbilityDefinition(weapon + "/right_click", "Fungal Barrage", "nature", 120, new ResourceCost("mana", 20),
                polygonShot(),
                List.of(new EffectSpec.Visual("fungus_blast"),
                        new EffectSpec.Burst(2.25, List.of(new EffectSpec.Damage(50, "nature")))));
    }

    static List<ActiveBehaviour> rapid(int level) {
        return level == 0 ? List.of() : List.of(new ActiveBehaviour("rapid_growth", level, RAPID));
    }

    // ---------------------------------------------------------------------------------------------------------- G1

    @Test
    void theTuneAddsItsLevelToTheSpreadCount_andTouchesNothingElse() {
        AbilityDefinition base = fungus("blast_fungus");
        for (int level = 0; level <= 3; level++) {
            AbilityDefinition tuned = CastTunes.tune(base, rapid(level));
            CastSpec.Projectile p = (CastSpec.Projectile) tuned.cast();
            assertEquals(3 + level, p.spread().count(), "level " + level);
            assertEquals(RADIUS, p.spread().radius(), 0.0, "the radius is the weapon's");
            assertTrue(p.spread().polygon());
            assertEquals(120, tuned.cooldownTicks(), "level " + level + ": the cooldown is NOT changed by it");
            assertEquals(base.cost(), tuned.cost(), "one press, one cost");
            assertEquals(base.onHit(), tuned.onHit(), "each chunk is an ordinary chunk");
            assertEquals(0.7, p.speed(), 0.0);
            assertEquals(40, p.fuseTicks());
        }
        AbilityDefinition other = fungus("flint_staff");
        assertSame(other, CastTunes.tune(other, rapid(3)), "another weapon's cast: untouched");
    }

    @Test
    void onARingSpreadItAddsToTheRingToo_andOnNoSpreadItDoesNothing() {
        AbilityDefinition ring = new AbilityDefinition("blast_fungus/right_click", "x", "nature", 120, ResourceCost.FREE,
                new CastSpec.Projectile(0.7, 0.04, 100, null, null, null, null, new CastSpec.Spread(3, 25, 0), 40),
                List.of(new EffectSpec.Burst(2.25, List.of(new EffectSpec.Damage(5, "nature")))));
        CastSpec.Spread s = ((CastSpec.Projectile) CastTunes.tune(ring, rapid(2)).cast()).spread();
        assertEquals(new CastSpec.Spread(5, 25, 0), s, "a ring keeps its angle and rotation");
        AbilityDefinition none = new AbilityDefinition("blast_fungus/right_click", "x", "nature", 120, ResourceCost.FREE,
                new CastSpec.Projectile(0.7, 0.04, 100), List.of(new EffectSpec.Damage(5, "nature")));
        assertSame(none, CastTunes.tune(none, rapid(2)), "no spread count to add to (the loader refuses this, by name)");
    }

    @Test
    void theRecordRefusesAFractionOrNothing() {
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.CastTune("blast_fungus",
                EnchantBehaviour.CastTune.Quantity.SPREAD_COUNT, List.of(1.5)));
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.CastTune("blast_fungus",
                EnchantBehaviour.CastTune.Quantity.SPREAD_COUNT, List.of(0.0)));
    }

    // ---------------------------------------------------------------------------------------------------------- G3

    @Test
    void aPolygonSpreadIsJudgedByName() {
        assertThrows(IllegalArgumentException.class, () -> CastSpec.Spread.polygon(2, RADIUS), "two corners is no polygon");
        assertThrows(IllegalArgumentException.class, () -> CastSpec.Spread.polygon(3, 0), "no radius");
        assertThrows(IllegalArgumentException.class, () -> CastSpec.Spread.polygon(3, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Projectile(0.7, 0.04, 100, null, null, null, null,
                CastSpec.Spread.polygon(3, RADIUS), 0), "a polygon lands, so it needs a fuse to rest on");
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Projectile(0.7, 0.0, 100, null, null, null, null,
                CastSpec.Spread.polygon(3, RADIUS), 40), "with no gravity it never lands");
        var ring = assertThrows(IllegalArgumentException.class,
                () -> SpreadPattern.directionsFor(new Vec3(1, 0, 0), RIGHT, CastSpec.Spread.polygon(3, RADIUS)));
        assertTrue(ring.getMessage().contains("polygon"), ring.getMessage());
    }

    @Test
    void aVolleyOfAPolygonIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Volley(0, 2, 5, polygonShot(), false, null));
    }

    /** Where each chunk comes to rest on the floor, read from the FakeWorld's own trace. */
    static List<Vec3> rests(FakeWorld world) {
        List<Vec3> out = new ArrayList<>();
        for (var l : world.fusedLines) if (l.event().equals("rest")) out.add(l.at());
        return out;
    }

    static FakeWorld floor() {
        var world = new FakeWorld();
        world.hitRadius = 0.3;
        world.floorY = 0;
        return world;
    }

    /** THE PRESS: 3 + level chunks, each resting on its corner of the polygon PolygonSpread plans, all on one tick. */
    @Test
    void thePressThrowsThreePlusLevelChunks_eachRestingOnItsCorner_allOnOneTick() {
        for (int level = 0; level <= 3; level++) {
            var world = floor();
            var him = new FakeWorld.Dummy(Vec3.ZERO);
            him.player = true;
            him.behaviours = rapid(level);
            world.entities.add(him);
            AbilityDefinition tuned = CastTunes.tune(fungus("blast_fungus"), him.behaviours);
            new CastExecutor(world).execute(new AbilityService.CastResult.Success(fungus("blast_fungus"), him.snapshot(), EAST, true));
            int n = 3 + level;
            assertEquals(n, world.markersEverSpawned.size(), "level " + level + ": " + n + " chunks");
            assertEquals(n, ((CastSpec.Projectile) tuned.cast()).spread().count());
            world.advanceTicks(39);
            List<Vec3> rests = rests(world);
            assertEquals(n, rests.size(), "level " + level + ": all " + n + " rest before the fuse");
            PolygonSpread.Throw plan = PolygonSpread.plan(EAST.origin(), 0, EAST.direction(), RIGHT, 0.7, 0.04, n, RADIUS);
            for (int i = 0; i < n; i++) {
                assertTrue(rests.get(i).distanceSquared(plan.corners().get(i)) < 1e-18,
                        "level " + level + " chunk " + i + " rests at " + rests.get(i) + ", corner " + plan.corners().get(i));
            }
            long restTick = world.fusedLines.stream().filter(l -> l.event().equals("rest")).findFirst().orElseThrow().tick();
            assertTrue(world.fusedLines.stream().filter(l -> l.event().equals("rest")).allMatch(l -> l.tick() == restTick),
                    "level " + level + ": every chunk lands on the same tick");
            world.advanceTicks(1);
            assertEquals(n, world.fusedLines.stream().filter(l -> l.event().equals("detonate")).count(),
                    "each its own fuse, 40 from the throw");
        }
    }

    /** G2: one press is one mana cost and one cooldown, whatever the count. */
    @Test
    void onePressPaysOnceWhateverTheCount() {
        for (int level = 0; level <= 3; level++) {
            var caster = new FakeWorld.Dummy(Vec3.ZERO);
            var cooldowns = new CooldownTracker(() -> 0L);
            var mana = new ResourcePool(() -> 0L, 100, 1.0);
            var service = new AbilityService(new AbilityRegistry(), cooldowns, mana);
            assertInstanceOf(AbilityService.CastResult.Success.class,
                    service.fireTrigger(caster.snapshot(), fungus("blast_fungus"), EAST, rapid(level)));
            assertEquals(120, cooldowns.ticksRemaining(caster.id(), "blast_fungus/right_click"), "level " + level);
            assertEquals(80, mana.current(caster.id(), "mana"), 1e-9, "level " + level + ": one 20-mana cost");
        }
    }

    /** G8: with Cluster Bombs active the press throws its one big chunk, which splits into three, whatever Rapid Growth's level. */
    @Test
    void clusterBombsIsUnchanged_rapidGrowthsLevelDoesNotReachIt() {
        for (int level = 0; level <= 3; level++) {
            var world = floor();
            var him = new FakeWorld.Dummy(Vec3.ZERO);
            him.player = true;
            // Both staged at once (a column has one active candidate, so this cannot happen in play): the strongest case.
            List<ActiveBehaviour> both = new ArrayList<>(rapid(level));
            both.add(new ActiveBehaviour("cluster_bombs", 1, BOMBS));
            him.behaviours = both;
            world.entities.add(him);
            new CastExecutor(world).execute(new AbilityService.CastResult.Success(fungus("blast_fungus"), him.snapshot(), EAST, true));
            assertEquals(1, world.markersEverSpawned.size(), "level " + level + ": one big chunk");
            world.advanceTicks(40);
            assertEquals(1, world.splits.size());
            assertEquals(3, world.splits.getFirst().bursts(), "level " + level + ": its split stays three");
        }
    }
}
