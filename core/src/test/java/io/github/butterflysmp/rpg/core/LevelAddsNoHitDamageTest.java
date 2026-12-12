package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A LEVEL ADDS NO WEAPON DAMAGE (Ben, 2026-12-12: <i>"I also want to remove the damage bonus gained from player
 * level."</i>; the seat's V1). Until that day this file was {@code LevelDamageWeaponOnlyTest}, and its rows proved the
 * opposite: a level's bonus (staged at 7) reached weapon hits and not stone casts. The bonus, its stat, its snapshot term
 * and {@code Caster.weaponLevelDamage} are gone, so there is no level input left to stage.
 *
 * <p>What stays provable, and is proved: the WEAPON-HIT FLAG is still set on exactly the paths it was (it now gates
 * only a volley's behaviours), and the same ability deals THE SAME through a weapon trigger, a basic swing, a volley and
 * a stone cast: the figures the old rows gave for a stone (10, 12) are now every path's.
 *
 * <p>Every row runs the REAL {@link AbilityService} and {@link CastExecutor}; only the world is fake.
 */
class LevelAddsNoHitDamageTest {

    private static final double EPS = 1e-9;

    private static AbilityDefinition rayOf(EffectSpec effect) {
        return new AbilityDefinition("test", "Test", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Ray(30), List.of(effect));
    }

    private static AbilityService serviceFor(AbilityDefinition def) {
        var registry = new AbilityRegistry();
        registry.register(def);
        return new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
    }

    private static Aim east() {
        return new Aim(Vec3.ZERO, new Vec3(1, 0, 0));
    }

    private static FakeWorld.Dummy casterIn(FakeWorld world) {
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        return caster;
    }

    private static FakeWorld.Dummy victimAt(FakeWorld world, Vec3 where) {
        var victim = new FakeWorld.Dummy(where);
        world.entities.add(victim);
        return victim;
    }

    private static double asWeaponTrigger(AbilityDefinition def, FakeWorld world, FakeWorld.Dummy caster,
                                          FakeWorld.Dummy victim) {
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).fireTrigger(caster.snapshot(), def, east()));
        new CastExecutor(world).execute(success);
        return victim.health;
    }

    private static double asStoneCast(AbilityDefinition def, FakeWorld world, FakeWorld.Dummy caster,
                                      FakeWorld.Dummy victim) {
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).cast(caster.snapshot(), def.id(), east(), Set.of(def.id())));
        new CastExecutor(world).execute(success);
        return victim.health;
    }

    /** The flag is still set only by a weapon trigger; a stone cast and a dev cast carry it false. */
    @Test
    void aStoneCastCarriesWeaponTriggerFalseAndOnlyATriggerCarriesItTrue() {
        var def = rayOf(new EffectSpec.Damage(10, "kinetic"));
        var caster = new FakeWorld.Dummy(Vec3.ZERO);

        var stone = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).cast(caster.snapshot(), def.id(), east(), Set.of(def.id())));
        assertFalse(stone.weaponTrigger(), "a stone cast is not a weapon hit");

        var dev = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).castUnchecked(caster.snapshot(), def.id(), east()));
        assertFalse(dev.weaponTrigger(), "an operator's dev cast is not a weapon hit");

        var trigger = assertInstanceOf(AbilityService.CastResult.Success.class,
                serviceFor(def).fireTrigger(caster.snapshot(), def, east()));
        assertTrue(trigger.weaponTrigger(), "a weapon trigger is");
    }

    /** The literal arm: a weapon trigger deals the stone's 10. The old row read 17 (10 + level 7). */
    @Test
    void aLiteralDamageWeaponTriggerDealsWhatTheSameStoneCastDeals() {
        var def = rayOf(new EffectSpec.Damage(10, "kinetic"));

        var world = new FakeWorld();
        assertEquals(100 - 10, asWeaponTrigger(def, world, casterIn(world), victimAt(world, new Vec3(5, 0, 0))), EPS);

        var world2 = new FakeWorld();
        assertEquals(100 - 10, asStoneCast(def, world2, casterIn(world2), victimAt(world2, new Vec3(5, 0, 0))), EPS);
    }

    /** The WeaponDamage arm: 12 either way. The old trigger row read 19. */
    @Test
    void aWeaponDamageTriggerDealsWhatTheSameStoneCastDeals() {
        var def = rayOf(new EffectSpec.WeaponDamage("kinetic"));

        var world = new FakeWorld();
        var caster = casterIn(world);
        caster.attackDamage = 12.0;
        assertEquals(100 - 12, asWeaponTrigger(def, world, caster, victimAt(world, new Vec3(5, 0, 0))), EPS);

        var world2 = new FakeWorld();
        var caster2 = casterIn(world2);
        caster2.attackDamage = 12.0;
        assertEquals(100 - 12, asStoneCast(def, world2, caster2, victimAt(world2, new Vec3(5, 0, 0))), EPS);
    }

    /** Class damage still adds after the enchant multiplier: 10 x 1.5 + 3 = 18 (the old row's 25 held a level 7). */
    @Test
    void classDamageStillAddsAfterTheEnchantMultiplier() {
        var def = rayOf(new EffectSpec.Damage(10, "kinetic"));
        var world = new FakeWorld();
        var caster = casterIn(world);
        caster.enchantDamagePercent = 50.0;
        caster.classDamageBonus = 3.0;

        assertEquals(100 - 18, asWeaponTrigger(def, world, caster, victimAt(world, new Vec3(5, 0, 0))), EPS);
    }

    /** A basic melee swing deals its attack: 8. The old row read 15 (8 + level 7). */
    @Test
    void aBasicMeleeSwingDealsItsAttackAlone() {
        var world = new FakeWorld();
        var caster = casterIn(world);
        caster.attackDamage = 8.0;
        var victim = victimAt(world, new Vec3(1, 0, 0));

        new CastExecutor(world).landBasicMelee(
                new AbilityDefinition("swing", "Swing", "kinetic", 0, ResourceCost.FREE,
                        new CastSpec.Melee(3, 120), List.of(new EffectSpec.WeaponDamage("kinetic"))),
                caster.snapshot(), new Combatant(victim.snapshot(), victim), AttackCharge.FULL_CHARGE);

        assertEquals(100 - 8, victim.health, EPS);
    }

    /** Both shots of a volley deal 10, from a trigger and from a stone alike. The old trigger row read 2 x 17. */
    @Test
    void everyShotOfAVolleyDealsTheSameFromATriggerAndAStone() {
        double eye = 1.62;
        var def = new AbilityDefinition("test", "Test", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Volley(0, 2, 1, new CastSpec.Ray(30)),
                List.of(new EffectSpec.Damage(10, "kinetic")));

        var world = new FakeWorld();
        var victim = victimAt(world, new Vec3(5, eye, 0));
        asWeaponTrigger(def, world, casterIn(world), victim);
        world.advanceTicks(1);
        assertEquals(2, victim.damageCalls, "both shots landed");
        assertEquals(100 - 2 * 10, victim.health, EPS);

        var world2 = new FakeWorld();
        var victim2 = victimAt(world2, new Vec3(5, eye, 0));
        asStoneCast(def, world2, casterIn(world2), victim2);
        world2.advanceTicks(1);
        assertEquals(2, victim2.damageCalls, "both shots landed");
        assertEquals(100 - 2 * 10, victim2.health, EPS);
    }
}
