package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantValues;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;

/**
 * Reading the MAX SOULS a player's worn armor grants through Soul Bank (the seat's S6, 2026-11-28; Ben: build it now,
 * +10 / 20 / 30, a normal slot like Mana Bank).
 *
 * <p>{@link ManaBankModifierItems} line for line, for the second resource: the four {@link DefenseModifierItems#ARMOR_SLOTS},
 * each worn piece's total, summed per piece by the reconciler; a BROKEN piece skipped (D3', the loop's first line); a
 * piece merely CARRIED never read (only the armor slots are walked); absent-not-zeroed; the gear score nowhere (the
 * authored value, flat). Key {@code soulbank:<SLOT>}, disjoint from the element's base ({@code element:undead}).
 *
 * <h2>It does NOT reconcile on its own</h2>
 *
 * Max souls has a second source, the slotted fragments' Soul Vessel (U2; it was the undead element's base, deleted),
 * and {@code ModifierReconciler} removes every source absent from the map it is handed. So this map is MERGED with the fragments' MAX_SOULS sources into the one max-souls reconcile
 * ({@code PlayerHealthSystem} -> {@code SoulsService.reconcile}), never a call of its own.
 */
public final class SoulBankModifierItems {

    private SoulBankModifierItems() {}

    /** The prefix that keeps these sources disjoint from the element's base. */
    static final String SOURCE_PREFIX = "soulbank:";

    /** The max-souls modifiers (whole souls) the player's worn armor justifies right now, keyed by slot. */
    public static Map<String, Double> desiredModifiers(Player player, Keys keys, EnchantRegistry enchants) {
        Map<String, Double> desired = new HashMap<>();
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) return desired;

        for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS) {
            if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;
            double bonus = EnchantValues.totalFor(EnchantItems.read(equipment.getItem(slot), keys), enchants,
                    EnchantEffect.MAX_SOULS);
            // Strictly > 0: an absent enchant writes NO source.
            if (bonus > 0) desired.put(SOURCE_PREFIX + slot.name(), bonus);
        }
        return desired;
    }
}
