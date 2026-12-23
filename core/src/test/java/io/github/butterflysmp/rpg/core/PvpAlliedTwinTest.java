package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.SweptLine;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.party.Allegiance;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE TWIN OF {@code PvpTodayCharacterisationTest} (the seat's A2, 2026-12-02; Ben: "No party members cannot hurt each
 * other"). That file stays green and UNEDITED for the not-allied case; this one proves every path REFUSES an ally.
 *
 * <p>Each engine row runs its cast TWICE on fresh worlds: first with the victim NOT allied, where it must land exactly as
 * {@code PvpTodayCharacterisationTest} says (the row's own control: a zero below cannot be a cast that never ran), then
 * ALLIED with the caster, where it must not. The ally predicate names exactly (caster, victim), so a caller that asked the
 * port about the wrong pair is caught too.
 */
class PvpAlliedTwinTest {

    private static final double EYE = 1.62;

    private static FakeWorld.Dummy at(FakeWorld world, Vec3 pos, boolean player) {
        var d = new FakeWorld.Dummy(pos);
        d.player = player;
        world.entities.add(d);
        return d;
    }

    private static Allegiance pair(UUID a, UUID b) {
        return (x, y) -> x.equals(y) || (x.equals(a) && y.equals(b)) || (x.equals(b) && y.equals(a));
    }

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, CastSpec spec, List<EffectSpec> onHit) {
        var def = new AbilityDefinition("pvp_allied", "Test", "kinetic", 0, ResourceCost.FREE, spec, onHit);
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), new Aim(new Vec3(0, EYE, 0), new Vec3(1, 0, 0)),
                        Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(40);
    }

    private static List<EffectSpec> hit() {
        return List.of(new EffectSpec.Damage(10, "kinetic"));
    }

    /** One landing path: lands on a stranger (control), refused on an ally. */
    private static void landsOnAStrangerNotOnAnAlly(Vec3 victimAt, CastSpec spec, List<EffectSpec> onHit, String path) {
        for (boolean allied : new boolean[] {false, true}) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var other = at(world, victimAt, true);
            if (allied) world.allegiance = pair(him.id(), other.id());
            cast(world, him, spec, onHit);
            if (allied) assertEquals(0, other.damageCalls, path + ": an ALLY is refused");
            else assertTrue(other.damageCalls >= 1, path + ": CONTROL, a stranger is hit as today: " + other.damageCalls);
        }
    }

    @Test
    void theSwing() {
        landsOnAStrangerNotOnAnAlly(new Vec3(2, 0, 0), new CastSpec.Melee(3.0, 90), hit(), "SWING");
    }

    @Test
    void theRay() {
        landsOnAStrangerNotOnAnAlly(new Vec3(5, EYE, 0), new CastSpec.Ray(30), hit(), "RAY");
    }

    /**
     * The SWEEPING ray (pierce or tolerance: {@code CastExecutor.stepSweep}, the Knell Beam's walk), a different site from
     * the plain ray's. Added when a mutation of that site's port answer to {@code false} survived every other row
     * (SITE-BEAM, 2026-12-02): the plain ray takes {@code castRay}, never this walk.
     */
    @Test
    void theSweepingRay() {
        landsOnAStrangerNotOnAnAlly(new Vec3(5, EYE, 0), new CastSpec.Ray(30, null, true, 0.5), hit(), "RAY (sweep)");
    }

    @Test
    void theCone() {
        landsOnAStrangerNotOnAnAlly(new Vec3(3, 0, 0), new CastSpec.Cone(5.0, 60, 0, null), hit(), "CONE");
    }

    @Test
    void theBurst() {
        landsOnAStrangerNotOnAnAlly(new Vec3(2, 0, 0), new CastSpec.Self(),
                List.of(new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(10, "kinetic")))), "BURST");
    }

    @Test
    void theProjectile() {
        landsOnAStrangerNotOnAnAlly(new Vec3(6, EYE, 0), new CastSpec.Projectile(1.0, 0.0, 40, null, null, null), hit(),
                "PROJECTILE");
    }

    @Test
    void theArea() {
        landsOnAStrangerNotOnAnAlly(new Vec3(2, 0, 0), new CastSpec.Self(),
                List.of(new EffectSpec.Area(3.0, 20, 10, List.of(new EffectSpec.Damage(10, "kinetic")))), "AREA");
    }

    @Test
    void aStatusFromADirectHitIsNotPutOnAnAlly() {
        for (boolean allied : new boolean[] {false, true}) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var other = at(world, new Vec3(5, EYE, 0), true);
            if (allied) world.allegiance = pair(him.id(), other.id());
            cast(world, him, new CastSpec.Ray(30), List.of(new EffectSpec.Status("scorch", 60, 0)));
            assertEquals(allied ? List.of() : List.of("scorch"), other.statuses, "allied=" + allied);
        }
    }

    @Test
    void anImplosionAffectingPlayersDoesNotPullAnAlly() {
        var shape = new io.github.butterflysmp.rpg.core.shape.Implosion(6.0,
                io.github.butterflysmp.rpg.core.shape.Implosion.Falloff.VANILLA_EXPLOSION, 1.0, 0.0,
                io.github.butterflysmp.rpg.core.shape.Implosion.Resistance.NONE);
        for (boolean allied : new boolean[] {false, true}) {
            var world = new FakeWorld();
            var him = at(world, new Vec3(-20, 64, 0), true);
            var other = at(world, new Vec3(2, 64, 0), true);
            if (allied) world.allegiance = pair(him.id(), other.id());
            new io.github.butterflysmp.rpg.core.ability.effect.EffectApplier(world).applyAll(
                    List.of(new EffectSpec.Implosion(shape, EffectSpec.Affects.PLAYERS, null, null)), him.asCaster(), null,
                    new Vec3(0, 64, 0));
            assertEquals(allied ? 0 : 1, other.pullCalls, "allied=" + allied);
        }
    }

    /** The dash spares every player today; through the port overload an ally is spared too, and the mob is still taken. */
    @Test
    void theDashsLineThroughThePort() {
        var world = new FakeWorld();
        var him = at(world, Vec3.ZERO, true);
        var ally = at(world, new Vec3(2, 0, 0), true);
        var mob = at(world, new Vec3(3, 0, 0), false);
        List<Combatant> hits = SweptLine.enemiesAlong(Vec3.ZERO, new Vec3(1, 0, 0), 5.0, 1.0,
                world.combatantsNear(Vec3.ZERO, 10), him.id(), Side.PLAYER, pair(him.id(), ally.id()),
                io.github.butterflysmp.rpg.core.friend.Friendship.NOBODY);   // 2026-12-21, Friends piece 2: the port overload also takes the friend port
        assertEquals(List.of(mob.id()), hits.stream().map(Combatant::id).toList());
    }

    /** THE TABLE, every path: an allied PLAYER victim is refused; a stranger gets landsOnAPlayer(), unchanged. */
    @Test
    void everyPathRefusesAnAllyAndLeavesAStrangerAsToday() {
        for (PvpPath p : PvpPath.values()) {
            assertFalse(MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, true, p), p + ": an ally");
            assertEquals(p.landsOnAPlayer(), MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, false, p),
                    p + ": a stranger, as today");
        }
    }

    /** Ben's "3. A": allegiance moves NO other cell, for either answer, on any path. */
    @Test
    void noOtherCellReadsAllegiance() {
        for (Side a : Side.values()) {
            for (Side v : Side.values()) {
                if (a == Side.PLAYER && v == Side.PLAYER) continue;
                for (PvpPath p : PvpPath.values()) {
                    for (boolean passive : new boolean[] {false, true}) {
                        assertEquals(MobHostility.harms(a, v, false, passive, false, p),
                                MobHostility.harms(a, v, false, passive, true, p), a + " -> " + v + " on " + p);
                    }
                }
            }
        }
        assertEquals(MobHostility.harms(Side.SUMMON, Side.MOB, false, true, false, null), MobHostility.summonHarms(Side.MOB, true));
        assertFalse(MobHostility.summonHarms(Side.PLAYER, false), "a summon never hurts a player (3. A)");
        assertFalse(MobHostility.summonHarms(Side.SUMMON, false));
    }
}
