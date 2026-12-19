package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.*;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A TRIGGER THAT AUTHORS {@code wears: true} IS CHARGED ONE USE A PRESS (Ben, 2026-12-19: "Yes, the Breacher should wear
 * one a shot"; the seat's G1). Executed through {@link CastExecutor} with a COUNTING hook, the one the paper wiring fills
 * with {@code WeaponDurability.applyWearOnUse}.
 *
 * <p>The fixture is the Breacher's shape (READ, {@code breacher.yml}): a projectile with a four-pellet spread
 * ({@code count 4, angle 3, rotation 90}: three round the aim and one on it), whose on_hit is a LITERAL damage, so it is
 * not a basic attack. The pellets' damage here is 1, not the Breacher's 40, so that four landed pellets never kill the
 * dummy and every landing is counted ({@code damageCalls}).
 *
 * <p>HOW MANY PELLETS LAND is staged by the geometry, and each count is READ, never assumed: no body in front (0); a body
 * on the aim two blocks out (x 10) with a hit radius of 0.05, which only the pellet on the aim reaches (the others pass about
 * 0.1 wide there) (1); the same body with a hit radius of 0.6, which all four reach (4).
 */
class CastExecutorWearsTest {

    /**
     * An eye pointing along +X, with the shooter's right supplied as -Z, in the MIDDLE of a chunk column (x 8, z 8): FakeWorld
     * walks a trace column by column, as the server does, so a pellet drifting a hair below z = 0 would trace column -1
     * and miss a body centred in column 0 (READ on the first run of this file: two of four landed at z = 0).
     */
    private static final Aim EYE_FORWARD =
            new Aim(new Vec3(8, 1.62, 8), new Vec3(1, 0, 0), new Vec3(0, 0, -1));

    /** The Breacher's spread, READ off breacher.yml. */
    private static final CastSpec.Spread BREACHER_SPREAD = new CastSpec.Spread(4, 3, 90);

    private static AbilityDefinition breacherShot(boolean wears, List<EffectSpec> onHit) {
        return new AbilityDefinition("breacher/right_click", "Breacher", "kinetic", 20, ResourceCost.FREE,
                new CastSpec.Projectile(3.0, 0, 6, null, "cobblestone", null, null, BREACHER_SPREAD),
                onHit, List.of(), List.of(), wears);
    }

    private static List<EffectSpec> literal() {
        return List.of(new EffectSpec.Damage(1, "kinetic"));
    }

    private record Fired(int uses, int landed) {}

    /**
     * One press. {@code target} null: nobody in front. Otherwise a body on the aim at x = 10, two blocks out, and the world's hit radius is
     * {@code hitRadius}.
     */
    private static Fired fire(AbilityDefinition def, boolean target, double hitRadius) {
        var world = new FakeWorld();
        world.hitRadius = hitRadius;
        var caster = new FakeWorld.Dummy(new Vec3(8, 0, 8));
        world.entities.add(caster);
        var victim = new FakeWorld.Dummy(target ? new Vec3(10, 1.62, 8) : new Vec3(-20, 1.62, 8));
        world.entities.add(victim);

        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L),
                new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), EYE_FORWARD, Set.of(def.id())));

        int[] uses = {0};
        new CastExecutor(world, () -> uses[0]++).execute(success);
        int atCommit = uses[0];
        world.advanceTicks(20);                       // every pellet resolves: lands, or runs out of its 6 ticks
        assertEquals(atCommit, uses[0], "nothing is charged after the commit: a landing pellet costs nothing more");
        assertEquals(4, world.markersEverSpawned.size(), "CONTROL: four pellets left the crossbow");
        return new Fired(uses[0], victim.damageCalls);
    }

    @Test
    void aWearingCastIsChargedOnceAtCommitWhenNoPelletLands() {
        Fired fired = fire(breacherShot(true, literal()), false, 0.6);
        assertEquals(0, fired.landed(), "CONTROL: no pellet landed");
        assertEquals(1, fired.uses(), "one press, one use, though nothing was hit (an arrow costs the bow, like vanilla)");
    }

    @Test
    void aWearingCastIsChargedOnceWhenOnePelletLands() {
        Fired fired = fire(breacherShot(true, literal()), true, 0.05);
        assertEquals(1, fired.landed(), "CONTROL: exactly the pellet on the aim landed");
        assertEquals(1, fired.uses());
    }

    @Test
    void aWearingCastIsChargedOnceWhenAllFourPelletsLand() {
        Fired fired = fire(breacherShot(true, literal()), true, 0.6);
        assertEquals(4, fired.landed(), "CONTROL: all four pellets landed");
        assertEquals(1, fired.uses(), "four pellets, one press, ONE use -- never one a pellet");
    }

    /** The same cast without the key: not a basic attack, so nothing charges it, however many land. */
    @Test
    void theSameCastWithoutTheKeyIsNeverCharged() {
        Fired none = fire(breacherShot(false, literal()), false, 0.6);
        Fired all = fire(breacherShot(false, literal()), true, 0.6);
        assertEquals(4, all.landed(), "CONTROL: all four pellets landed");
        assertEquals(0, none.uses());
        assertEquals(0, all.uses());
    }

    /** A basic attack that ALSO authors the key is charged once, never twice: the key is an OR, not a second charge. */
    @Test
    void aBasicAttackThatAlsoAuthorsTheKeyIsChargedOnceNotTwice() {
        List<EffectSpec> basic = List.of(new EffectSpec.WeaponDamage("kinetic"));
        assertEquals(1, fire(breacherShot(true, basic), true, 0.6).uses(), "basic + wears: once");
        assertEquals(1, fire(breacherShot(false, basic), true, 0.6).uses(), "CONTROL: basic alone: once, as before");
    }

    /** The third site, the vanilla melee arm: a basic attack that also authors the key is charged once there too. */
    @Test
    void aVanillaMeleeHitThatAlsoAuthorsTheKeyIsChargedOnce() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        world.entities.add(caster);
        world.entities.add(victim);
        caster.attackDamage = 8.0;
        var melee = new AbilityDefinition("sword/left_click", "Sword", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Melee(3, 120), List.of(new EffectSpec.WeaponDamage("kinetic")), List.of(), List.of(), true);

        int[] uses = {0};
        new CastExecutor(world, () -> uses[0]++).landBasicMelee(melee, caster.snapshot(),
                new Combatant(victim.snapshot(), victim), AttackCharge.FULL_CHARGE);
        assertEquals(1, victim.damageCalls, "CONTROL: the hit landed");
        assertEquals(1, uses[0]);
    }

    /**
     * THE FAN (the seat's H2a, 2026-12-19): a wearing cast released along three directions through {@code executeFan} is
     * ONE press and is charged ONCE, as a fanned bow's basic shot is. The same fan without the key is charged nothing.
     */
    @Test
    void aWearingCastFannedThreeWaysIsChargedOnce() {
        for (boolean wears : new boolean[] {true, false}) {
            AbilityDefinition def = new AbilityDefinition("fan/right_click", "Fan", "kinetic", 20, ResourceCost.FREE,
                    new CastSpec.Projectile(3.0, 0, 6, null, "arrow"), literal(), List.of(), List.of(), wears);
            var world = new FakeWorld();
            var caster = new FakeWorld.Dummy(new Vec3(8, 0, 8));
            world.entities.add(caster);
            var registry = new AbilityRegistry();
            registry.register(def);
            var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
            var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                    service.cast(caster.snapshot(), def.id(), EYE_FORWARD, Set.of(def.id())));

            int[] uses = {0};
            new CastExecutor(world, () -> uses[0]++).executeFan(success, new double[] {-10, 0, 10});
            world.advanceTicks(20);
            assertEquals(3, world.markersEverSpawned.size(), "CONTROL: three arrows left, one a direction");
            assertEquals(wears ? 1 : 0, uses[0], "wears " + wears + ": one release, " + (wears ? "one use" : "no use"));
        }
    }

    /** The rule itself, on the four corners: a basic attack, the key, both, neither. */
    @Test
    void chargesIsABasicAttackOrTheKey() {
        List<EffectSpec> basic = List.of(new EffectSpec.WeaponDamage("kinetic"));
        assertTrue(CastExecutor.charges(breacherShot(false, basic)));
        assertTrue(CastExecutor.charges(breacherShot(true, literal())));
        assertTrue(CastExecutor.charges(breacherShot(true, basic)));
        assertFalse(CastExecutor.charges(breacherShot(false, literal())));
    }

    /** The key is carried by every rebuild a weapon cast meets before its charge is asked: a new cast, a new on_hit. */
    @Test
    void theKeySurvivesWithCastAndWithOnHit() {
        AbilityDefinition shot = breacherShot(true, literal());
        assertTrue(shot.withCast(new CastSpec.Projectile(1.0, 0, 6)).wears());
        assertTrue(shot.withOnHit(literal()).wears());
        assertFalse(breacherShot(false, literal()).withCast(new CastSpec.Projectile(1.0, 0, 6)).wears());
    }
}
