package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.SpearCharge;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.KineticWeapon;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ComplexLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * THE SERVER'S READS FOR A SPEAR'S HIT (the seat's brief of 2026-12-14, K4 and T1). Each is a read of vanilla's own
 * state at the damage event, which is raised INSIDE {@code Player.stabAttack}, synchronously, so the state read is the
 * state vanilla decided from. Every decision is core's ({@link SpearCharge}); this class only reads.
 *
 * <p>Needs a running server ({@code ItemStack} and {@code Player}); no unit test calls it. Its decisions are held by
 * {@code SpearChargeTest}, and its wiring by {@code SpearWiringSignatureTest}.
 */
public final class SpearHits {

    private SpearHits() {}

    /**
     * K4: is this landing a charge or a jab? Vanilla's own test (READ, {@code Player.stabAttack} offsets 79 to 94: using an
     * item, in this hit's hand), read through the API ({@code hasActiveItem()} is {@code isUsingItem()},
     * {@code getActiveItemHand()} is {@code getUsedItemHand()}: READ, {@code CraftLivingEntity}). The hit's hand is the
     * main hand ({@code PiercingWeapon.attack(player, MAINHAND)} and the use of a main-hand spear). It is asked only while
     * the main hand carries a {@code kinetic_weapon}, so no sword's swing is ever read as a charge.
     */
    public static SpearCharge.Kind kind(Player attacker) {
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        boolean kinetic = hand.hasData(DataComponentTypes.KINETIC_WEAPON);
        return SpearCharge.kind(kinetic && attacker.hasActiveItem(), attacker.getActiveItemHand() == EquipmentSlot.HAND);
    }

    /**
     * C1 and C2: is this victim a MULTI-PART BODY? READ: a hit on a dragon's part raises the damage event on the DRAGON
     * ({@code EnderDragonPart.hurtServer} hands it to {@code parentMob.hurt}, which scales the amount before the event;
     * {@code RpgListeners.onPrePlayerAttack}), so at the event the victim is the parent, a {@link ComplexLivingEntity},
     * never the part ({@code ComplexEntityPart}). The dragon itself is not pickable, so every charge that lands on such a
     * body landed on a part.
     */
    public static boolean multiPart(Entity victim) {
        return victim instanceof ComplexLivingEntity;
    }

    /**
     * C1, THE ONE READ OF THE DAMAGE EVENT'S AMOUNT on a player's melee hit (the seat's RULING 2, 2026-12-14: a narrow,
     * named exception to the rule that the melee rider never reads vanilla's amount; {@code FightDragonSourceTest} holds
     * it). Read ONLY when BOTH hold: the landing is a CHARGE (K4, {@code kind}), and the victim is NOT a multi-part body
     * ({@link #multiPart}). Otherwise {@code NaN}, and nothing is read. The value goes only into core's speed recovery
     * ({@code SpearCharge.price}); it is never a damage figure and never logged. Called BEFORE the rider tokens the event,
     * so it is vanilla's own amount: no handler of ours writes this event's damage at a lower priority (READ: every
     * {@code setDamage} in {@code paper/src/main} is a HIGH rider's token, each for another cause or damager).
     */
    public static double chargeAmount(EntityDamageByEntityEvent event, SpearCharge.Kind kind, boolean multiPart) {
        if (!SpearCharge.readsAmount(kind, multiPart)) return Double.NaN;
        return event.getDamage();
    }

    /**
     * C4: what this charge's landing is worth, from the spear's own {@code kinetic_weapon} (its {@code damage_multiplier}
     * and the {@code min_relative_speed} of its damage conditions, as vanilla's floats) and the attacker's BASE attack
     * damage, which vanilla added ({@code KineticWeapon.damageEntities} offsets 66 to 73). Empty when the main hand
     * carries no kinetic weapon or no damage conditions (no landing vanilla priced).
     */
    public static java.util.Optional<SpearCharge.Priced> price(Player attacker, boolean multiPart, double amount,
                                                              SpearCharge.Rule rule) {
        KineticWeapon kinetic = attacker.getInventory().getItemInMainHand().getData(DataComponentTypes.KINETIC_WEAPON);
        if (kinetic == null || kinetic.damageConditions() == null) return java.util.Optional.empty();
        AttributeInstance attack = attacker.getAttribute(Attribute.ATTACK_DAMAGE);
        double base = attack == null ? 1.0 : attack.getBaseValue();
        return java.util.Optional.of(SpearCharge.price(multiPart, amount, base, kinetic.damageMultiplier(),
                kinetic.damageConditions().minRelativeSpeed(), rule));
    }

    /**
     * T1: does this main hand STAB, so that it never raises the arm swing a sword's stamp rides? A spear's left click sends
     * no punch packet and its charge raises no swing (SP3, READ), so its landed hit is the only moment there is to stamp.
     */
    public static boolean stabs(ItemStack hand) {
        return hand != null && hand.hasData(DataComponentTypes.PIERCING_WEAPON);
    }
}
