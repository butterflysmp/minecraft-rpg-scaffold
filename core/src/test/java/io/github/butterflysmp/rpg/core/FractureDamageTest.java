package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * FR2 (the seat, 2026-12-08), EXECUTED: the Bone Club's 44.000 becomes 66.000 under Fracture's {@code multiplier: 1.5}.
 *
 * <p>EVERY TERM OF THE SUM, NAMED: attack damage {@code GearScore.scaledDamage(44, 100)} (the shipped club at score 100);
 * enchant percent 0 (no enchant); class bonus 0 (no gear); level bonus {@code LevelBonus.at(1)}, 0 ("Level 1 grants
 * nothing"); charge {@code AttackCharge.FULL_CHARGE}; crit {@code Crit.NO_CRIT} (no roll); hit chain 1.0 (no Wildfire);
 * the multiplier 1.5. The paper side's {@code FractureContentTest} holds that the SHIPPED trigger is this payload.
 *
 * <p>Mutation: the {@code amount *= wd.multiplier()} line removed from EffectApplier reds
 * {@link #fractureSendsSixtySixWhereThePlainHitSendsFortyFour} (66 reads 44).
 */
class FractureDamageTest {

    private static final double EPS = 1e-9;

    private static AbilityDefinition melee(double multiplier) {
        return new AbilityDefinition("bone_club/x", "X", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Melee(3.0, 120.0), List.of(new EffectSpec.WeaponDamage("kinetic", multiplier)));
    }

    /** What one full-charge swing at score 100, level 1, no enchant, no crit takes from a 1000-health body. */
    private static double dealt(double multiplier) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        var victim = new FakeWorld.Dummy(new Vec3(2, 1.62, 0));
        victim.maxHealth = 1000;
        victim.health = 1000;
        world.entities.add(victim);

        caster.attackDamage = GearScore.scaledDamage(44.0, 100);            // 44.000: the shipped club at score 100
        caster.enchantDamagePercent = 0.0;                                   // no enchant
        caster.classDamageBonus = 0.0;                                       // no class gear
        caster.levelDamageBonus = LevelBonus.at(1).weaponDamageSources().values().stream()
                .mapToDouble(Double::doubleValue).sum();                    // 0.000 at level 1
        caster.critMultiplier = Crit.NO_CRIT;                                // no crit roll

        new CastExecutor(world).landBasicMelee(melee(multiplier), caster.snapshot(),
                new Combatant(victim.snapshot(), victim), AttackCharge.FULL_CHARGE);
        return 1000 - victim.health;
    }

    @Test
    void theTermsAreWhatTheyAreNamed() {
        assertEquals(44.0, GearScore.scaledDamage(44.0, 100), EPS);
        assertEquals(java.util.Map.of(), LevelBonus.at(1).weaponDamageSources(), "level 1 grants nothing");
        assertEquals(1.0, Crit.NO_CRIT);
    }

    @Test
    void fractureSendsSixtySixWhereThePlainHitSendsFortyFour() {
        assertEquals(44.000, dealt(EffectSpec.WeaponDamage.NONE), EPS, "the plain hit: every term 1 or 0");
        assertEquals(66.000, dealt(1.5), EPS, "Fracture: one more factor of 1.5 on the whole hit");
    }

    /** The tooltip's headline carries the same factor, so the Fracture block reads 66 on a 44 club. */
    @Test
    void theHeadlineCarriesTheMultiplier() {
        assertEquals(66.0, DamagePayload.of(melee(1.5).onHit(), 44.0).orElseThrow().amount(), EPS);
        assertEquals(44.0, DamagePayload.of(melee(1.0).onHit(), 44.0).orElseThrow().amount(), EPS);
    }

    @Test
    void absentIsOneAndNothingAtOrBelowZeroIsAccepted() {
        assertEquals(1.0, new EffectSpec.WeaponDamage("kinetic").multiplier());
        for (double bad : new double[] {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            var thrown = assertThrows(IllegalArgumentException.class, () -> new EffectSpec.WeaponDamage("kinetic", bad));
            assertEquals("Effect 'weapon_damage' multiplier must be above 0, got: " + bad, thrown.getMessage());
        }
    }
}
