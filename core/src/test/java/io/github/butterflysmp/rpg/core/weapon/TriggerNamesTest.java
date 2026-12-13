package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which weapon triggers have a NAME (the cooldown-lines brief, 2026-12-12, L3 and L4): the tooltip's own split. The
 * shipped list is executed in paper's CooldownLineContentTest.
 */
class TriggerNamesTest {

    private static final List<EffectSpec> BASIC = List.of(new EffectSpec.WeaponDamage("kinetic", 1.0));
    private static final List<EffectSpec> LITERAL = List.of(new EffectSpec.Damage(30, "fire"));

    @Test
    void aBasicAttackHasNoName_exceptAJumpAttack_andEveryOtherTriggerIsNamed() {
        assertFalse(TriggerNames.named("right_click", BASIC), "a crossbow's shot: the stat block, no name");
        assertFalse(TriggerNames.named("left_click", BASIC));
        assertFalse(TriggerNames.named(WeaponDefinition.DRAW_TRIGGER, BASIC), "a bow's draw");
        assertTrue(TriggerNames.named(WeaponDefinition.JUMP_ATTACK, BASIC), "FR5: a jump attack is an ability");
        assertTrue(TriggerNames.named("right_click", LITERAL), "a literal-damage special: an ability block");
        assertTrue(TriggerNames.named("left_click", List.of()), "an effect with no damage at all (a summon, an orb)");
    }
}
