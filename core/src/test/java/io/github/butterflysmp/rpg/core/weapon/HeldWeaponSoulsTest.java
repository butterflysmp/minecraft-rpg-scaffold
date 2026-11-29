package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * S3 (the seat, 2026-11-28): the main hand's weapon, not broken, gives its declared {@code soul_harvesting}; a weapon
 * that declares none, a broken one, and no weapon give nothing (absent, not 0). Read off the field, never an id.
 */
class HeldWeaponSoulsTest {

    private static final List<TriggerBinding> MELEE = List.of(new TriggerBinding("left_click",
            new AbilityDefinition("w/left_click", "T", "undead", 0, ResourceCost.FREE,
                    new CastSpec.Melee(3.0, 120), List.of(new EffectSpec.WeaponDamage("undead")))));

    private static WeaponDefinition with(String id, double soulHarvesting) {
        return new WeaponDefinition(id, "W", "undead", Rarity.RARE, WeaponClass.MELEE, "iron_sword",
                71, 0.6, SweepShare.NONE, WeaponDefinition.NO_QUIVER, 0, MELEE, List.of(), Optional.empty(), false,
                null, WeaponDefinition.NO_CRIT, soulHarvesting);
    }

    @Test
    void theHeldWeaponGivesItsDeclaredHarvesting_unlessBroken() {
        assertEquals(Map.of("weapon:MAIN_HAND", 1.0), HeldWeaponSouls.sources(Optional.of(with("any_id", 1)), false),
                "read off the field: the id is not the Soul Knife's");
        assertEquals(Map.of(), HeldWeaponSouls.sources(Optional.of(with("any_id", 1)), true), "broken: none");
        assertEquals(Map.of(), HeldWeaponSouls.sources(Optional.of(with("other", 0)), false), "declares none");
        assertEquals(Map.of(), HeldWeaponSouls.sources(Optional.empty(), false), "nothing held");
    }

    /** Every weapon written before the key grants none: the convenience constructors pass NO_SOUL_HARVESTING. */
    @Test
    void aWeaponDeclaresNoneUnlessItSaysSo() {
        WeaponDefinition plain = new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.MELEE,
                "iron_sword", 23, 1.6, 0.5, WeaponDefinition.NO_QUIVER, 0, MELEE, List.of(), Optional.empty(), false,
                null, WeaponDefinition.NO_CRIT);
        assertEquals(0.0, plain.soulHarvesting());
    }

    /** A fraction, a negative and an infinity are content bugs, refused by name. */
    @Test
    void aFractionalOrNegativeHarvestingIsRefused() {
        for (double bad : new double[] {0.5, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> with("knife", bad),
                    "soul_harvesting " + bad);
            assertEquals(true, e.getMessage().contains("soul_harvesting"), e.getMessage());
        }
    }
}
