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
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WHISPER OF THE VOID'S ARROWS, flown through the real {@link CastExecutor} and {@link ProjectileFlight} against the
 * fake world (the seat's brief R1, 2026-12-18). The arrow flies down +x at 2 blocks a tick from (0, 1, 0), no gravity;
 * {@code boxHits} is on, so the impact point is where the arrow ENTERS the body's box (x = 8.7, y = 1 for a body whose
 * feet are at (9, 0, 0)), which differs from the feet on two axes.
 */
class WhisperVoidPullShotTest {

    private static final String SOURCE = "whisper_of_the_void/draw";
    private static final double ATTACK = 40.0;
    private static final double EPS = 1e-9;
    private static final Vec3 FEET = new Vec3(9, 0, 0);
    private static final Aim EAST = new Aim(new Vec3(0, 1, 0), new Vec3(1, 0, 0));

    /** The weapon's default row (Ben's 4 blocks, every 4th) with the Phage's drag, after its own damage and knockback. */
    static AbilityDefinition arrow() {
        var pull = new EffectSpec.ShotPull(4, new Implosion(4, Implosion.Falloff.VANILLA_EXPLOSION, 0, 0,
                Implosion.Resistance.EXPLOSION_KNOCKBACK, 20, 0.33), "void_implosion");
        return new AbilityDefinition(SOURCE, "Whisper", "void", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.0, 0.0, 40, null, null, null, "arrow", null, 0, null, 0.0, null,
                        ProjectileFlight.NO_DRAG),
                List.of(new EffectSpec.WeaponDamage("void", 1.0), new EffectSpec.Knockback(0.1), pull));
    }

    static List<ActiveBehaviour> voidpiercer(int level) {
        return List.of(new ActiveBehaviour("voidpiercer", level, new EnchantBehaviour.VoidPull("whisper_of_the_void",
                List.of(5.0, 6.0, 7.0), List.of(4, 3, 2))));
    }

    private static FakeWorld world() {
        var world = new FakeWorld();
        world.boxHits = true;
        return world;
    }

    private static FakeWorld.Dummy shooter(FakeWorld world) {
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.attackDamage = ATTACK;
        world.entities.add(caster);
        return caster;
    }

    private static FakeWorld.Dummy body(FakeWorld world, Vec3 at) {
        var d = new FakeWorld.Dummy(at);
        d.health = 1000;
        world.entities.add(d);
        return d;
    }

    /** Fire one arrow as the weapon's own trigger (a weapon hit), WITHOUT letting it fly. */
    private static void fire(FakeWorld world, FakeWorld.Dummy caster) {
        var def = arrow();
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.fireTrigger(caster.snapshot(), def, EAST));
        new CastExecutor(world).execute(success);
    }

    private static void fireAndLand(FakeWorld world, FakeWorld.Dummy caster) {
        fire(world, caster);
        world.advanceTicks(45);
    }

    // ===================================================================================== THE CENTRE

    /** The 4th arrow places the pull at the struck body's FEET; the impact point (x 8.7, y 1) is not used. */
    @Test
    void theFourthArrowPlacesThePullAtTheTargetsFeetNotTheImpactPoint() {
        var world = world();
        var caster = shooter(world);
        var target = body(world, FEET);
        for (int i = 1; i <= 3; i++) {
            fireAndLand(world, caster);
            assertEquals(0, world.drags.size(), "arrow " + i + " carries nothing");
        }
        fireAndLand(world, caster);
        assertEquals(1, world.drags.size(), "the 4th carries it");
        var drag = world.drags.get(0);
        Vec3 impact = new Vec3(8.7, 1, 0);
        assertNotEquals(impact.x(), FEET.x(), "the fixture's two candidates differ on x");
        assertNotEquals(impact.y(), FEET.y(), "and on y");
        assertEquals(FEET.x(), drag.origin().x(), EPS, "centre x is the feet's");
        assertEquals(FEET.y(), drag.origin().y(), EPS, "centre y is the feet's");
        assertEquals(FEET.z(), drag.origin().z(), EPS);
        assertEquals(4.0, drag.shape().reach(), EPS, "the default reach");
        assertEquals(0.33, drag.shape().drag(), EPS);
        assertEquals(20, drag.shape().durationTicks());
        assertEquals(Implosion.Resistance.EXPLOSION_KNOCKBACK, drag.shape().resistance());
        assertEquals(EffectSpec.Affects.MOBS, drag.affects());
        assertEquals(caster.id(), drag.casterId());
        assertEquals(List.of(4.0), world.presentedRadius, "the visual once, at the reach");
        assertTrue(world.presented.contains("void_implosion"));
        assertTrue(world.namedLines.stream().anyMatch(l -> l.startsWith("VOIDPULL placed player=Dummy source=" + SOURCE
                + " target=body1 " + target.id() + " at=9.000 0.000 0.000 reach=4 tick=")), world.namedLines.toString());
    }

    // ===================================================================================== THE ARROW ITSELF

    /** A carrying arrow lands exactly what a plain one does: its damage and its knockback; the pull adds no damage. */
    @Test
    void aCarryingArrowsDamageAndKnockbackAreUnchangedAndThePullDealsNothing() {
        var world = world();
        var caster = shooter(world);
        var target = body(world, FEET);
        var bystander = body(world, new Vec3(9, 0, 2));   // inside the pull's 4, off the arrow's line
        for (int i = 1; i <= 3; i++) fireAndLand(world, caster);
        double before = target.health;
        fireAndLand(world, caster);
        assertEquals(1, world.drags.size());
        assertEquals(ATTACK, before - target.health, EPS, "the 4th arrow's damage is the plain arrow's");
        assertEquals(4, target.damageCalls, "one damage per arrow, none from the pull");
        assertEquals(4, target.knockbackCalls, "one knockback per arrow");
        assertEquals(0.1, target.lastKnockbackStrength, EPS);
        assertEquals(0, bystander.damageCalls, "the pull damages no one");
        assertEquals(1000, bystander.health, EPS);
    }

    /** A non-carrying arrow places nothing; a carrying one that hits a wall or nothing places nothing, and the count is 0. */
    @Test
    void aCarryingArrowWithNoTargetPlacesNothingAndTheCountHasReturned() {
        var world = world();
        var caster = shooter(world);
        // No body at all: four misses.
        for (int i = 1; i <= 4; i++) fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the 4th missed: nothing placed");
        assertEquals(0, world.shotCounts().of(caster.id(), SOURCE), "the count returned to 0 all the same");
        assertTrue(world.namedLines.get(3).contains(" before=3 after=0 every=4 reach=4 carries=true "), world.namedLines.get(3));
        // A wall before the body: four more, the 4th carrying into the wall.
        var target = body(world, FEET);
        world.wallX = 5;
        for (int i = 1; i <= 4; i++) fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the wall resolves no body");
        assertEquals(0, target.damageCalls);
    }

    // ===================================================================================== THE SHOT'S FRAME

    /** The count moves when the arrow is FIRED, not when it lands: read before it has flown a tick. */
    @Test
    void theCountIsTakenOnTheShotsFrame() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        fire(world, caster);
        assertEquals(1, world.shotCounts().of(caster.id(), SOURCE), "counted at the shot");
        assertEquals(1, world.namedLines.size(), "and its line written at the shot");
        assertTrue(world.namedLines.get(0).startsWith("VOIDPULL shot player=Dummy source=" + SOURCE
                + " level=0 before=0 after=1 every=4 reach=4 carries=false tick="), world.namedLines.get(0));
    }

    /** The row travels with the arrow: fired at level 3 (reach 7, every 2nd), it lands at 7 though the bow changed. */
    @Test
    void theCarryingArrowsReachIsTheShotFramesRow() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        caster.behaviours = voidpiercer(3);
        fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the 1st of every 2nd");
        fire(world, caster);
        caster.behaviours = List.of();   // he takes the enchant off while it flies
        world.advanceTicks(45);
        assertEquals(1, world.drags.size(), "the 2nd carries");
        assertEquals(7.0, world.drags.get(0).shape().reach(), EPS, "level 3's reach, the shot's");
    }

    /** Level 2: every 3rd arrow, 6 blocks. */
    @Test
    void levelTwoIsEveryThirdAtSix() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        caster.behaviours = voidpiercer(2);
        for (int i = 1; i <= 9; i++) fireAndLand(world, caster);
        assertEquals(3, world.drags.size(), "arrows 3, 6 and 9");
        for (var drag : world.drags) assertEquals(6.0, drag.shape().reach(), EPS);
    }

    /** RULED for R1: a pierced second body gets no pull; ONE per carrying arrow, at the FIRST body it damages. */
    @Test
    void aPiercingCarryingArrowPlacesOnePullAtTheFirstBody() {
        var world = world();
        var caster = shooter(world);
        caster.pierces = 1;
        caster.behaviours = voidpiercer(3);   // every 2nd
        var first = body(world, FEET);
        var second = body(world, new Vec3(13, 0, 0));
        fireAndLand(world, caster);
        fireAndLand(world, caster);
        assertEquals(2, first.damageCalls);
        assertEquals(2, second.damageCalls, "both arrows pierced to the second");
        assertEquals(1, world.drags.size(), "one pull for the carrying arrow");
        assertEquals(FEET.x(), world.drags.get(0).origin().x(), EPS, "at the first body");
    }
}
