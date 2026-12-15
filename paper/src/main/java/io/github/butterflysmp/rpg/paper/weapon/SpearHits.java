package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.SpearCharge;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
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
     * T1: does this main hand STAB, so that it never raises the arm swing a sword's stamp rides? A spear's left click sends
     * no punch packet and its charge raises no swing (SP3, READ), so its landed hit is the only moment there is to stamp.
     */
    public static boolean stabs(ItemStack hand) {
        return hand != null && hand.hasData(DataComponentTypes.PIERCING_WEAPON);
    }
}
