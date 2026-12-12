package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.BaseDamageEnchants;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Reading a player's main-hand weapon attack-damage as a reconcile "desired" modifier -- the attack
 * analogue of {@link io.github.butterflysmp.rpg.paper.health.HealthModifierItems}. The held weapon's
 * declared {@code attack_damage}, SCALED BY THE HELD ITEM'S GEAR SCORE, becomes a single MAIN_HAND
 * modifier on the player's ATTACK_DAMAGE
 * stat, which the basic melee hit (a {@code weapon_damage} effect) reads back. This is the real-weapon
 * replacement HealthModifierItems foretold: the same slot-keyed, diff-converged lifecycle, now sourcing
 * a stat from actual content instead of a _TEMP fixture.
 *
 * Keyed by the MAIN_HAND slot, not by weapon: one slot holds one item, so it is a single stable source
 * that add/replaces/removes cleanly as the hand's contents change -- and whatever route the weapon left
 * by (swap, drop, break, die, /clear) it is simply absent from the desired map next scan, so no
 * departure event can leak the modifier. A weapon with {@code attack_damage} 0 (a bow, a staff -- no
 * melee) contributes nothing: weapon-only melee, and an unarmed attack stat is 0. (Unarmed dealt nothing until
 * 2026-12-12; BEN: "Yes punching should do 5". A punch is a flat amount of its own, core's Punch, never this stat.)
 */
public final class WeaponAttackItems {

    private WeaponAttackItems() {}

    /** The single source key the main-hand weapon's attack contributes under. */
    public static final String MAIN_HAND_SOURCE = "MAIN_HAND";

    /**
     * The attack-damage modifier the player's main-hand weapon justifies RIGHT NOW, keyed by
     * {@link #MAIN_HAND_SOURCE}, or an empty map if the hand holds no weapon of ours (or one with no
     * melee). This is the "desired" set the attack reconciler converges to.
     */
    public static Map<String, Double> desiredAttackModifiers(Player player, Keys keys, WeaponRegistry weapons,
                                                             EnchantRegistry enchants) {
        Map<String, Double> desired = new HashMap<>();
        // THE GEAR SCORE OF THE ITEM IN HAND, read once, outside the optional -- it is a property of
        // the STACK, not of the definition, so two copies of one weapon scale differently. Read here
        // rather than inside the lambda because it is the same hand either way and a second read
        // would be a second chance for the two to disagree.
        int score = GearScoreItems.heldScore(player, keys, weapons);
        // HEAVY SHOTS (B6, 2026-12-12): the held item's base_damage enchants join the AUTHORED figure, inside the score
        // (BaseDamageEnchants.scaledBase), so the score and Power multiply them as they multiply the weapon. 0 for every
        // item with none, which leaves the stat exactly scaledDamage(attack_damage, score), as before.
        ItemStack held = player.getInventory().getItemInMainHand();
        WeaponItems.heldWeaponId(player, keys)
                .flatMap(weapons::find)
                // The gate is on the AUTHORED figure, deliberately, and not on the scaled one. They
                // agree at every score -- scaling is multiplication by a positive factor, so it can
                // neither create nor destroy a positive damage -- and asking the authored question
                // keeps "does this weapon have a melee hit at all" a property of the CONTENT rather
                // than of the stack a player happens to be holding.
                .filter(weapon -> weapon.attackDamage() > 0)
                .ifPresent(weapon -> desired.put(MAIN_HAND_SOURCE, BaseDamageEnchants.scaledBase(weapon.attackDamage(),
                        DamageEnchantItems.baseDamageOn(EnchantItems.read(held, keys), weapon.id(), enchants), score)));
        return desired;
    }

    /**
     * The authored melee cadence of the player's main-hand weapon, in attacks per second, or 0.0 if
     * the hand holds no weapon of ours, one with no melee basic, or one declaring no speed.
     *
     * <p>0.0 is the ABSENT signal, not a value: {@code AttackSpeedAttributeOverride} reads it as
     * "write no modifier and leave the player's vanilla base alone", which is what keeps a player
     * who has never held one of our weapons free of any trace of this plugin on their attack-speed
     * attribute. It must never be written to the attribute as a speed -- see the arithmetic's own
     * test for why that would zero it outright.
     *
     * <p>Resolved from the WEAPON DEFINITION, deliberately, and never from the live attribute: the
     * attribute is what the override writes, so reading it back as the input would make the value
     * chase itself downward on every scan. Same trap {@code ArmorBarOverride} documents for armor.
     *
     * <p>Sits beside the attack-damage read above because it is the same question asked of the same
     * item on the same scan -- one held-weapon resolution, two stats. A weapon swap therefore
     * follows within one reconcile period for both, with no equip event to miss.
     */
    public static double heldMeleeSpeed(Player player, Keys keys, WeaponRegistry weapons) {
        return WeaponItems.heldWeaponId(player, keys)
                .flatMap(weapons::find)
                // meleeCadence(), not attackSpeed(): the gate on "does this weapon actually have a
                // melee hit" lives in core where it is reddened, because everything around it here
                // needs a live Player and can only be boot-witnessed.
                .map(WeaponDefinition::meleeCadence)
                .orElse(0.0);
    }
}
