package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;

/**
 * ONE SLINGSHOT SHOT'S NUMBERS (S5, the seat's brief, 2026-12-06), from the ammunition it spends.
 *
 * <p>The seat's reading of Ben's words, which Ben has seen:
 * <ul>
 *   <li><b>Speed</b> = the slingshot's authored projectile {@code speed} (a UNIT, 1.0) x the ammunition's {@code power}
 *       x the plain Bow's full-force speed, READ at the shot from {@code bow.yml}'s {@code draw} cast, never retyped.
 *       Ben: "100% should be about a full drawn bow". The slingshot adds no power of its own.</li>
 *   <li><b>Damage</b>: the shot's amount is the slingshot's base plus the ammunition's damage, both scaled by the
 *       weapon's gear score (Ben, asked whether damage is (base + ammo) scaled by the weapon's score: "1. Yes"). The
 *       base already arrives scaled, as every weapon's attack damage does; {@link #attackBonus} is the ammunition's
 *       damage through the same {@link GearScore#scaledDamage}, added to it.</li>
 *   <li><b>Crit</b>: the ammunition's {@code crit_chance} is added to THIS shot's crit chance only.</li>
 *   <li><b>Look</b>: the projectile wears the item that was spent, by its material ({@code CastSpec.Projectile.item},
 *       which the engine renders as the bolt's body).</li>
 * </ul>
 *
 * @param speed       the launch speed, blocks per tick
 * @param attackBonus added to the caster's frozen attack damage for this shot
 * @param critBonus   added to the caster's crit chance for this shot's one roll
 * @param item        the spent item's material token
 */
public record SlingshotShot(double speed, double attackBonus, double critBonus, String item) {

    /**
     * @param ammo         the ammunition the pick chose
     * @param material     the picked stack's own material (a dye entry covers sixteen; the shot wears the one spent)
     * @param unit         the slingshot's authored projectile speed
     * @param bowSpeed     the plain Bow's authored full-force speed
     * @param score        the slingshot's gear score
     */
    public static SlingshotShot of(AmmoDefinition ammo, String material, double unit, double bowSpeed, int score) {
        return new SlingshotShot(unit * ammo.power() * bowSpeed, GearScore.scaledDamage(ammo.damage(), score),
                ammo.critChance(), CraftResultToken.token(material));
    }

    /** The slingshot's authored cast, flown at this shot's speed and wearing its item. */
    public CastSpec.Projectile cast(CastSpec.Projectile authored) {
        return authored.withShot(speed, item);
    }
}
