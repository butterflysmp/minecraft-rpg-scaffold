package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE EVIDENCE FOR THE FR3 STOP (2026-12-08), EXECUTED: a {@code knockback} effect landed by a melee hit is handed a
 * ZERO direction. {@code CastExecutor.landBasicMelee} detonates at the victim's own position, and the Knockback arm's
 * direction is that position minus it; {@code BukkitCombatant.applyKnockback} adds nothing when the length is 0 (READ,
 * {@code docs/accounts/strength-reads.md}, FR3). So "a knockback, direction: the existing effect's" cannot throw
 * Fracture's target, and the Bone Club's Fracture authors none until the seat rules.
 *
 * <p>THIS PINS TODAY'S BEHAVIOUR, NOT A WANTED ONE. When the seat rules a direction for a melee push, this test is the
 * one that changes, deliberately.
 */
class MeleeKnockbackDirectionTest {

    @Test
    void aMeleeKnockbackGetsAZeroDirection() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.attackDamage = 44;
        world.entities.add(caster);
        var victim = new FakeWorld.Dummy(new Vec3(2, 1.62, 0));   // two blocks along +x: a push would point along +x
        victim.maxHealth = 1000;
        victim.health = 1000;
        world.entities.add(victim);

        AbilityDefinition hit = new AbilityDefinition("bone_club/x", "X", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Melee(3.0, 120.0),
                List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(2.5)));
        new CastExecutor(world).landBasicMelee(hit, caster.snapshot(), new Combatant(victim.snapshot(), victim),
                AttackCharge.FULL_CHARGE);

        assertEquals(956.0, victim.health, 1e-9, "control: the hit landed, so the knockback arm was reached");
        assertEquals(2.5, victim.lastKnockbackStrength, "the arm ran, with the authored strength");
        assertEquals(new Vec3(0, 0, 0), victim.lastKnockbackDir, "and a ZERO direction: nothing to throw along");
    }
}
