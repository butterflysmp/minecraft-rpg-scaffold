package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * STRENGTH AND THE HELD WEAPON (the seat's ST3, ST4 and ST5, 2026-12-08).
 *
 * <p>ST3/ST4: one predicate decides both whether a swing stamps and whether the bar draws the field, so it is held once,
 * for every class and for an empty hand. ST5: a trigger that costs Strength is refused on every class but melee, by name.
 *
 * <p>Mutations, each run and reverted: {@code isMelee} returning {@code held.isPresent()} reds
 * {@link #onlyAMeleeWeaponCounts}; the ST5 loop removed from {@code WeaponDefinition} reds
 * {@link #aStrengthCostIsRefusedOnEveryClassButMeleeByName}.
 */
class MeleeStrengthTest {

    private static WeaponDefinition weapon(WeaponClass weaponClass, ResourceCost cost) {
        AbilityDefinition trigger = new AbilityDefinition("w/right_click", "W", "kinetic", 0, cost,
                new CastSpec.Self(), List.of(new EffectSpec.Heal(1.0)));
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, weaponClass,
                WeaponDefinition.DEFAULT_MATERIAL, 0.0, 0.0, SweepShare.NONE,
                List.of(new TriggerBinding("right_click", trigger)), List.of());
    }

    @Test
    void onlyAMeleeWeaponCounts() {
        assertTrue(MeleeStrength.isMelee(Optional.of(weapon(WeaponClass.MELEE, ResourceCost.FREE))));
        assertFalse(MeleeStrength.isMelee(Optional.of(weapon(WeaponClass.MAGE, ResourceCost.FREE))));
        assertFalse(MeleeStrength.isMelee(Optional.of(weapon(WeaponClass.SUMMONER, ResourceCost.FREE))));
        assertFalse(MeleeStrength.isMelee(Optional.empty()), "an empty hand, or an item no weapon names");
    }

    @Test
    void aStrengthCostIsRefusedOnEveryClassButMeleeByName() {
        ResourceCost ten = new ResourceCost(ResourceCost.STRENGTH, 10);
        assertDoesNotThrow(() -> weapon(WeaponClass.MELEE, ten));
        for (WeaponClass c : List.of(WeaponClass.MAGE, WeaponClass.SUMMONER)) {
            var thrown = assertThrows(IllegalArgumentException.class, () -> weapon(c, ten), c.name());
            assertEquals("weapon 'w' trigger 'right_click' costs strength, which only a class: melee weapon may spend;"
                    + " its class is " + c.name().toLowerCase(java.util.Locale.ROOT), thrown.getMessage());
        }
    }

    @Test
    void aManaCostIsStillAcceptedOnAMage() {
        assertDoesNotThrow(() -> weapon(WeaponClass.MAGE, new ResourceCost(ResourceCost.DEFAULT_RESOURCE, 10)));
    }

    @Test
    void theStampLineByNamedFields() {
        assertEquals("STRENGTH stamp player=Ben weapon=bone_club value=50.000 tick=1234",
                MeleeStrength.stampLine("Ben", "bone_club", 50, 1234));
    }
}
