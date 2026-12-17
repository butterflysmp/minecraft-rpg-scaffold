package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;

import java.util.List;

/**
 * DOES A WEAPON TRIGGER HAVE A NAME: does its tooltip show it as an ability (a gold name, its prose, its cadence), or as
 * the weapon's stat block, with no name? ONE answer for the tooltip ({@code WeaponLore}), the right-click handler's
 * basic-attack silence, and the cooldown line a named trigger earns when it is pressed on cooldown (the cooldown-lines
 * brief, the seat, 2026-12-12, L3 and L4).
 *
 * <p>A basic attack (a {@code weapon_damage} payload, {@link DamagePayload#isBasicAttack}) has no name, EXCEPT a jump
 * attack, which carries a basic attack's payload but is an ability (FR5, 2026-12-08). Every other trigger, an
 * enchant-granted one included, is named.
 */
public final class TriggerNames {

    private TriggerNames() {}

    /** Is a trigger bound to {@code input} with this {@code onHit} shown by name? */
    public static boolean named(String input, List<EffectSpec> onHit) {
        return !DamagePayload.isBasicAttack(onHit) || input.equals(WeaponDefinition.JUMP_ATTACK);
    }

    /** {@link #named(String, List)} for a binding as it is pressed. */
    public static boolean named(TriggerBinding binding) {
        return named(binding.input(), binding.ability().onHit());
    }
}
