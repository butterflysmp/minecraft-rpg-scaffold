package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * K2 (2026-12-18): the {@code sneak_charge} trigger and the {@code type: pounce} cast belong together, on a melee weapon,
 * costing Strength or nothing. Each refusal read by its message.
 */
class SneakChargeValidationTest {

    static final CastSpec.Pounce SPEC = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, null, 0, null, null, null, null);

    static TriggerBinding jab() {
        return new TriggerBinding("left_click", new AbilityDefinition("w/left_click", "w", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Melee(3.0, 120), List.of(new EffectSpec.WeaponDamage("kinetic"))));
    }

    static TriggerBinding bind(String input, CastSpec cast, ResourceCost cost) {
        return new TriggerBinding(input, new AbilityDefinition("w/" + input, "Pounce", "kinetic", 120, cost, cast,
                List.of(new EffectSpec.Damage(40, "kinetic"))));
    }

    static WeaponDefinition weapon(WeaponClass cls, TriggerBinding... extra) {
        List<TriggerBinding> t = new java.util.ArrayList<>(List.of(jab()));
        t.addAll(List.of(extra));
        return new WeaponDefinition("w", "W", "kinetic", Rarity.EPIC, cls, "netherite_spear", 24, 0.87, SweepShare.NONE, t,
                List.of());
    }

    @Test
    void aMeleeWeaponMayBindAPounceToSneakCharge() {
        WeaponDefinition w = weapon(WeaponClass.MELEE, bind(WeaponDefinition.SNEAK_CHARGE, SPEC, new ResourceCost("strength", 10)));
        assertEquals(SPEC, w.trigger(WeaponDefinition.SNEAK_CHARGE).orElseThrow().ability().cast());
        weapon(WeaponClass.MELEE, bind(WeaponDefinition.SNEAK_CHARGE, SPEC, ResourceCost.FREE));
    }

    @Test
    void aPounceUnderAnyOtherInputIsRefused() {
        var e = assertThrows(IllegalArgumentException.class, () ->
                weapon(WeaponClass.MELEE, bind("right_click", SPEC, ResourceCost.FREE)));
        assertEquals("weapon 'w' binds a 'type: pounce' cast to 'right_click'; it belongs only under the 'sneak_charge' trigger",
                e.getMessage());
    }

    @Test
    void sneakChargeWithAnyOtherCastIsRefused() {
        var e = assertThrows(IllegalArgumentException.class, () ->
                weapon(WeaponClass.MELEE, bind(WeaponDefinition.SNEAK_CHARGE, new CastSpec.Self(), ResourceCost.FREE)));
        assertEquals("weapon 'w' declares a 'sneak_charge' trigger whose cast is not type pounce; a held Shift launches only"
                + " a pounce", e.getMessage());
    }

    @Test
    void aPounceOnAWeaponThatIsNotMeleeIsRefused() {
        var e = assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic", Rarity.EPIC,
                WeaponClass.MAGE, "stick", 0, 0, SweepShare.NONE,
                List.of(bind(WeaponDefinition.SNEAK_CHARGE, SPEC, ResourceCost.FREE)), List.of()));
        assertEquals("weapon 'w' declares a 'sneak_charge' trigger, which only a class: melee weapon may; its class is mage",
                e.getMessage());
    }

    @Test
    void aPounceCostingManaIsRefused() {
        var e = assertThrows(IllegalArgumentException.class, () ->
                weapon(WeaponClass.MELEE, bind(WeaponDefinition.SNEAK_CHARGE, SPEC, new ResourceCost("mana", 10))));
        assertEquals("weapon 'w' declares a 'sneak_charge' trigger that costs mana; a melee pounce costs an amount of"
                + " strength, or nothing", e.getMessage());
    }

    @Test
    void thePounceRecordRefusesNonsense() {
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(0, 12, 1.2, 3, 0.7, 0.4, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 0, 1.2, 3, 0.7, 0.4, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 12, 0, 3, 0.7, 0.4, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 12, 1.2, 0, 0.7, 0.4, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 12, 1.2, 3, -1, 0.4, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 12, 1.2, 3, 0.7, -1, null, 0, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Pounce(20, 12, 1.2, 3, 0.7, 0.4, "c", 0, null, null, null, null));
    }

    @Test
    void theLabelIsHoldShift() {
        assertEquals("Hold Shift", WeaponLoreLines.inputLabel(WeaponDefinition.SNEAK_CHARGE));
    }
}
