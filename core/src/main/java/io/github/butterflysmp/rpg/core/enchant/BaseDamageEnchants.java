package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.weapon.GearScore;

import java.util.Collection;
import java.util.List;

/**
 * AN ENCHANT THAT ADDS TO A WEAPON'S BASE ATTACK DAMAGE ({@link EnchantEffect#BASE_DAMAGE}; Heavy Shots, the seat's B6,
 * 2026-12-12). Ben: <i>"Gilded Crossbow &amp; Regular Crossbow (Weapon Slot) : Heavy Shots - +4/8/12 damage"</i>.
 *
 * <p><b>THE RULE (the seat's):</b> the value joins the weapon's AUTHORED {@code attack_damage} BEFORE the gear score, so
 * the score and every damage enchant multiply it as they multiply the weapon:
 * {@code (attack_damage + value) x score/100 x the rest of the sum, unchanged}. This is the one place that addition is
 * written ({@link #scaledBase}); the ATTACK_DAMAGE stat ({@code WeaponAttackItems}) and the tooltip
 * ({@code ItemEnchantTerms.weaponBase}) both reach it.
 *
 * <p><b>NAME THE QUANTITY.</b> It moves {@code attack_damage}: Crossbow 37, Gilded Crossbow 76, both non-zero and
 * continuous, so a flat curve is honest. ELIGIBILITY: it rolls only in slot 0 of the weapons it names, and is read only
 * for a held weapon it names ({@link #bonus}), so it can never sit on a weapon whose hits do not read that number.
 *
 * <p>A record is a class whose fields are fixed at construction; {@code grant.weapons()} reads the field.
 */
public final class BaseDamageEnchants {

    private BaseDamageEnchants() {}

    /** One active enchant of this kind: the weapons it names, its curve, and the level the item has it at. */
    public record Grant(List<String> weapons, List<Integer> valueByLevel, int level) {
        public Grant {
            if (weapons == null || weapons.isEmpty()) {
                throw new IllegalArgumentException("a base-damage grant names the weapons whose base it adds to");
            }
            weapons = List.copyOf(weapons);
            valueByLevel = valueByLevel == null ? List.of() : List.copyOf(valueByLevel);
        }
    }

    /** The flat amount these grants add to {@code weaponId}'s base: the level's value of each grant naming it, summed. */
    public static double bonus(String weaponId, Collection<Grant> grants) {
        if (weaponId == null || grants == null) return 0.0;
        double total = 0.0;
        for (Grant g : grants) {
            if (g.weapons().contains(weaponId)) total += EnchantCurve.valueAt(g.valueByLevel(), g.level());
        }
        return total;
    }

    /** THE ONE ADDITION: {@code (authored + bonus) x score/100}, through {@link GearScore#scaledDamage}. */
    public static double scaledBase(double authoredAttackDamage, double bonus, int score) {
        return GearScore.scaledDamage(authoredAttackDamage + bonus, score);
    }
}
