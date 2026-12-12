package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.TracedHit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PIERCING (the seat's P2 to P10, 2026-12-12; Ben: "Gilded &amp; Regular Crossbow (Weapon Slot) : Piercing - Pierces
 * 1/2/3 times"), flown through the real {@link CastExecutor} and {@link ProjectileFlight} against the fake world, as
 * {@code ProjectileHomingTest} flies its bolts. The pierce count is the CASTER'S {@code piercesOf} at the shot, which is
 * what the server answers off the held crossbow's enchants.
 *
 * <p>THE GEOMETRY. The bolt flies down +x at 2 blocks a tick from the origin, no gravity and no drag unless a row says, so
 * tick n traces the segment [2n, 2n + 2]. The fake strikes a body whose centre projects inside a segment (within
 * {@code hitRadius}), so bodies at 5, 9, 13, 17 and 21 are met on five different ticks, and two at 6.5 and 7.5 on one.
 */
class ProjectilePierceTest {

    private static final double SPEED = 2.0;
    private static final int LIFETIME = 40;
    private static final double ATTACK = 37.0;
    private static final double EPS = 1e-9;

    private static AbilityDefinition bolt(double gravity, double drag, int lifetime) {
        return new AbilityDefinition("bolt", "Bolt", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(SPEED, gravity, lifetime, null, null, null, "arrow", null, 0, null, 0.0, null, drag),
                List.of(new EffectSpec.WeaponDamage("kinetic", 1.0), new EffectSpec.Knockback(0.1)));
    }

    private static AbilityDefinition bolt() {
        return bolt(0.0, ProjectileFlight.NO_DRAG, LIFETIME);
    }

    private static AbilityService serviceFor(AbilityDefinition def) {
        var registry = new AbilityRegistry();
        registry.register(def);
        return new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
    }

    private static final Aim EAST = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    /** The crossbow's own path: its weapon TRIGGER, so the shot is a weapon hit and its pierces are read. */
    private static void shoot(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def) {
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).fireTrigger(caster.snapshot(), def, EAST));
        new CastExecutor(world).execute(success);
        world.advanceTicks(def.cast() instanceof CastSpec.Projectile p ? p.maxLifetimeTicks() + 5 : 0);
    }

    private static FakeWorld.Dummy shooter(FakeWorld world, int pierces) {
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.attackDamage = ATTACK;
        caster.pierces = pierces;
        world.entities.add(caster);
        return caster;
    }

    private static FakeWorld.Dummy mob(FakeWorld world, double x) {
        var mob = new FakeWorld.Dummy(new Vec3(x, 0, 0));
        world.entities.add(mob);
        return mob;
    }

    private static List<FakeWorld.Dummy> mobs(FakeWorld world, double... xs) {
        List<FakeWorld.Dummy> out = new ArrayList<>();
        for (double x : xs) out.add(mob(world, x));
        return out;
    }

    /** The ids of every body struck, in the order the hits landed (the PLAYERHIT trace, one per damage). */
    private static List<UUID> struckOrder(FakeWorld world) {
        return world.traced.stream().map(TracedHit::targetId).toList();
    }

    private static boolean struck(FakeWorld.Dummy d) {
        return d.damageCalls > 0;
    }

    /** The one bolt's body: where it was removed. */
    private static Vec3 bodyRemovedAt(FakeWorld world) {
        assertEquals(1, world.boltMarkerBodies.size(), "one bolt, one body");
        UUID body = world.boltMarkerBodies.keySet().iterator().next();
        assertTrue(world.markerRemovedAt.containsKey(body), "the bolt's body was removed");
        return world.markerRemovedAt.get(body);
    }

    // =========================================================================================== THE COUNTS

    /** L 0 and one body: struck once, and the flight ends there, as every bolt today. */
    @Test
    void p2_noPierceStrikesOneBodyAndEnds() {
        var world = new FakeWorld();
        shooter(world, 0);
        var a = mob(world, 5);
        shoot(world, world.entities.get(0), bolt());
        assertEquals(1, a.damageCalls, "struck once");
        assertEquals(100 - ATTACK, a.health, EPS, "the bolt's whole damage");
        assertEquals(1, a.knockbackCalls, "and its knockback");
        assertEquals(4.0, bodyRemovedAt(world).x(), EPS, "the body goes on the tick it struck: segment [4, 6]");
        assertEquals(List.of(), world.castRayIgnored, "a bolt with no pierce never asks the piercing trace");
    }

    /** L 1 and two bodies in line: both struck, and the flight ends at the second. */
    @Test
    void p2_onePierceStrikesTwoInLineAndEndsAtTheSecond() {
        var world = new FakeWorld();
        var caster = shooter(world, 1);
        var bodies = mobs(world, 5, 9);
        shoot(world, caster, bolt());
        assertEquals(List.of(bodies.get(0).id(), bodies.get(1).id()), struckOrder(world), "both, in order");
        assertEquals(8.0, bodyRemovedAt(world).x(), EPS, "the body went on the second's tick, segment [8, 10]");
        double last = world.castRayFrom.get(world.castRayFrom.size() - 1).x();
        assertEquals(8.0, last, EPS, "and nothing was traced after it: the flight ended at the second");
    }

    /** L 1 and three bodies: the third untouched. */
    @Test
    void p2_onePierceLeavesTheThirdUntouched() {
        var world = new FakeWorld();
        var caster = shooter(world, 1);
        var bodies = mobs(world, 5, 9, 13);
        shoot(world, caster, bolt());
        assertTrue(struck(bodies.get(0)) && struck(bodies.get(1)), "the first two");
        assertEquals(0, bodies.get(2).damageCalls, "the third untouched");
        assertEquals(100.0, bodies.get(2).health, EPS);
        assertEquals(0, bodies.get(2).knockbackCalls);
    }

    /** L 3 and five bodies: four struck, the fifth untouched. */
    @Test
    void p2_threePiercesStrikeFourOfFive() {
        var world = new FakeWorld();
        var caster = shooter(world, 3);
        var bodies = mobs(world, 5, 9, 13, 17, 21);
        shoot(world, caster, bolt());
        assertEquals(bodies.subList(0, 4).stream().map(FakeWorld.Dummy::id).toList(), struckOrder(world), "four, in order");
        assertEquals(0, bodies.get(4).damageCalls, "the fifth untouched");
        assertEquals(16.0, bodyRemovedAt(world).x(), EPS, "ended at the fourth, segment [16, 18]");
    }

    /** P2: with pierces left over and nothing more to strike, the bolt flies out its whole lifetime. */
    @Test
    void p2_aBoltWithPiercesLeftFliesOutItsLifetime() {
        var world = new FakeWorld();
        var caster = shooter(world, 3);
        var a = mob(world, 5);
        shoot(world, caster, bolt());
        assertEquals(1, a.damageCalls);
        assertEquals(2.0 * (LIFETIME - 1), world.castRayFrom.get(world.castRayFrom.size() - 1).x(), EPS,
                "its last segment is its lifetime's last");
    }

    // =========================================================================================== P3, P4, P7

    /** P4: a block between two bodies ends the flight, pierces or not. */
    @Test
    void p4_aBlockEndsTheFlightAlways() {
        var world = new FakeWorld();
        world.wallX = 11.0;
        var caster = shooter(world, 3);
        var bodies = mobs(world, 5, 13);
        shoot(world, caster, bolt());
        assertEquals(1, bodies.get(0).damageCalls, "the first, before the block");
        assertEquals(0, bodies.get(1).damageCalls, "the second, behind the block, untouched");
        assertEquals(10.0, bodyRemovedAt(world).x(), EPS, "the body went at the block's tick, segment [10, 12]");
    }

    /** P7: two bodies in one tick's segment are struck nearest first, each under P2. */
    @Test
    void p7_twoBodiesInOneSegmentAreStruckNearestFirst() {
        var world = new FakeWorld();
        var caster = shooter(world, 1);
        // Registered FAR FIRST, so the fake's own list order cannot hand back the right answer by accident.
        var far = mob(world, 7.5);
        var near = mob(world, 6.5);
        shoot(world, caster, bolt());
        assertEquals(List.of(near.id(), far.id()), struckOrder(world), "near, then far, on one tick");
        assertEquals(6.0, bodyRemovedAt(world).x(), EPS, "both on the segment [6, 8], and the flight ended there");
    }

    /** P7's control: without a pierce the same pair gives the NEAR one only, as today. */
    @Test
    void p7_withoutAPierceOnlyTheNearerOfThePairIsStruck() {
        var world = new FakeWorld();
        var caster = shooter(world, 0);
        var far = mob(world, 7.5);
        var near = mob(world, 6.5);
        shoot(world, caster, bolt());
        assertEquals(List.of(near.id()), struckOrder(world));
        assertEquals(0, far.damageCalls);
    }

    /**
     * P3: a body the bolt would meet again on a later tick is struck ONCE. In box mode a body standing on the boundary
     * at x = 6 (its box 5.7 to 6.3) is met by the segment [4, 6] AND by [6, 8], which begins inside it; the second meeting
     * must not strike it, and the pierce goes on to the body behind.
     */
    @Test
    void p3_aBodyMetAgainOnALaterTickIsStruckOnce() {
        var world = new FakeWorld();
        world.boxHits = true;
        var caster = shooter(world, 2);
        var straddler = mob(world, 6.0);
        var behind = mob(world, 13.0);
        shoot(world, caster, bolt());
        assertEquals(1, straddler.damageCalls, "struck once, never twice");
        assertEquals(100 - ATTACK, straddler.health, EPS);
        assertEquals(1, behind.damageCalls, "and the pierce it did not take carried on to the body behind");
        assertTrue(world.castRayFrom.stream().anyMatch(p -> Math.abs(p.x() - 6.0) < EPS),
                "the segment [6, 8] was traced, so the second meeting was really presented");
    }

    // =========================================================================================== P5, P6

    /**
     * P6: an ally between two bodies is PASSED: nothing dealt, no pierce spent. L 2 with A, the ally, B and C: A spends
     * one, the ally none, B the last, and C is struck as the last body. Had the ally spent one, C would be untouched.
     */
    @Test
    void p6_anAllyIsPassedAndSpendsNoPierce() {
        var world = new FakeWorld();
        var caster = shooter(world, 2);
        var a = mob(world, 5);
        var ally = new FakeWorld.Dummy(new Vec3(9, 0, 0));
        ally.player = true;
        world.entities.add(ally);
        var b = mob(world, 13);
        var c = mob(world, 17);
        world.allegiance = (x, y) -> x.equals(y)
                || Set.of(caster.id(), ally.id()).containsAll(Set.of(x, y));
        shoot(world, caster, bolt());
        assertEquals(0, ally.damageCalls, "the ally takes nothing");
        assertEquals(0, ally.knockbackCalls, "not even the knockback");
        assertEquals(100.0, ally.health, EPS);
        assertEquals(List.of(a.id(), b.id(), c.id()), struckOrder(world), "A, B and C: the ally cost no pierce");
    }

    /** P6's control: a bolt WITHOUT Piercing still ends on the ally, dealing nothing, as today. */
    @Test
    void p6_withoutPiercingTheBoltStillEndsOnTheAlly() {
        var world = new FakeWorld();
        var caster = shooter(world, 0);
        var ally = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        ally.player = true;
        world.entities.add(ally);
        var b = mob(world, 9);
        world.allegiance = (x, y) -> x.equals(y)
                || Set.of(caster.id(), ally.id()).containsAll(Set.of(x, y));
        shoot(world, caster, bolt());
        assertEquals(0, ally.damageCalls);
        assertEquals(0, b.damageCalls, "the body behind him untouched: the bolt ended on the ally");
        assertEquals(4.0, bodyRemovedAt(world).x(), EPS);
    }

    /** P5: a summon and a dead body between two bodies are passed and cost nothing. L 1: A, then B as the last. */
    @Test
    void p5_aSummonAndADeadBodyCostNoPierce() {
        var world = new FakeWorld();
        var caster = shooter(world, 1);
        var a = mob(world, 5);
        var summon = mob(world, 9);
        summon.summon = true;
        var dead = mob(world, 13);
        dead.health = 0;
        var b = mob(world, 17);
        shoot(world, caster, bolt());
        assertEquals(0, summon.damageCalls, "the summon passed");
        assertEquals(0, dead.damageCalls, "the dead passed");
        assertEquals(List.of(a.id(), b.id()), struckOrder(world), "A and B: neither cost a pierce");
    }

    // =========================================================================================== X4: ONE SHOT, ONE ROLL

    /** Every body struck takes the first's damage and the first's crit: one frozen caster, one roll for the bolt. */
    @Test
    void p2_everyBodyStruckTakesTheFirstsDamageAndCrit() {
        var world = new FakeWorld();
        var caster = shooter(world, 3);
        caster.critMultiplier = 2.0;
        var bodies = mobs(world, 5, 9, 13, 17);
        shoot(world, caster, bolt());
        assertEquals(4, world.traced.size());
        TracedHit first = world.traced.get(0);
        assertTrue(first.crit(), "the fixture's bolt crits, so a body that did NOT would differ");
        assertEquals(2.0 * ATTACK, first.sent(), EPS);
        for (TracedHit hit : world.traced) {
            assertEquals(first.sent(), hit.sent(), EPS, "the same number");
            assertEquals(first.crit(), hit.crit(), "the same crit");
        }
        for (var d : bodies) assertEquals(100 - 2.0 * ATTACK, d.health, EPS);
    }

    // =========================================================================================== P2's path, P8

    /**
     * P2: the flight GOES ON with its velocity, gravity, drag and lifetime unchanged. The crossbow's own numbers (3.15,
     * gravity 0.05, drag 0.99, 120 ticks), flown once through an empty world and once with Piercing III through two
     * bodies set ON that path: the two flights trace the same segments, tick for tick, to the same last one.
     */
    @Test
    void p2_aPiercedFlightTracesTheSamePathAsAnUnobstructedOne() {
        var def = new AbilityDefinition("bolt", "Bolt", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(3.15, 0.05, 120, null, null, null, "arrow", null, 0, null, 0.0, null, 0.99),
                List.of(new EffectSpec.WeaponDamage("kinetic", 1.0)));
        var empty = new FakeWorld();
        shoot(empty, shooter(empty, 3), def);
        List<Vec3> clear = List.copyOf(empty.castRayFrom);

        var world = new FakeWorld();
        var caster = shooter(world, 3);
        var first = new FakeWorld.Dummy(clear.get(3));
        var second = new FakeWorld.Dummy(clear.get(7));
        world.entities.add(first);
        world.entities.add(second);
        shoot(world, caster, def);
        assertTrue(struck(first) && struck(second), "both struck");
        List<Vec3> pierced = new ArrayList<>();
        for (Vec3 p : world.castRayFrom) if (pierced.isEmpty() || !pierced.get(pierced.size() - 1).equals(p)) pierced.add(p);
        assertEquals(clear, pierced, "the same segments, tick for tick, to the same last one");
    }

    /** Only the weapon's own trigger pierces: a stone cast from the same hand flies as today. */
    @Test
    void p8_aStoneCastNeverPierces() {
        var world = new FakeWorld();
        var caster = shooter(world, 3);
        var bodies = mobs(world, 5, 9);
        var def = bolt();
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).cast(caster.snapshot(), def.id(), EAST, Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(LIFETIME + 5);
        assertEquals(1, bodies.get(0).damageCalls);
        assertEquals(0, bodies.get(1).damageCalls, "the second untouched: a stone is not the held crossbow");
        assertEquals(List.of(), world.castRayIgnored);
    }

    // =========================================================================================== P9

    /** P9: the bolt's body lasts until the flight ends: not removed at the first body, removed at the last. */
    @Test
    void p9_theBodyGoesOnWithTheFlightAndGoesAtItsEnd() {
        var world = new FakeWorld();
        var caster = shooter(world, 1);
        mobs(world, 5, 13);
        shoot(world, caster, bolt());
        assertEquals(12.0, bodyRemovedAt(world).x(), EPS, "removed on the second body's tick, segment [12, 14], not at [4, 6]");
    }
}
