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
import java.util.List;
import java.util.Map;

/**
 * Reading the COOLDOWN REDUCTION a player's worn chestplate grants through Chronos (the seat's T2, 2026-11-28; Ben:
 * "Chronos will be Chestplate only").
 *
 * <p>The other armor stat scans' shape ({@link ManaBatteryModifierItems}): a BROKEN piece skipped (D3', the loop's first
 * line), absent-not-zeroed, a piece merely CARRIED never read. <b>It walks the CHEST slot only</b> ({@link #SLOTS}, CC'S
 * CALL): Chronos rolls on a chestplate's slot 0 and nowhere else, so the chest slot is the only place shipped play can put
 * it; a dev-staged Chronos on another piece is read nowhere. The alternative was the four armor slots, as the other scans
 * walk, which would let two dev-staged pieces stack past what any rolled piece can grant.
 *
 * <p>Its stat has ONE source today, so it is reconciled on its own ({@code reconcileCooldownReductionModifiers}); a later
 * source is merged into that call, never a second one. Key {@code chronos:<SLOT>}.
 */
public final class ChronosModifierItems {

    private ChronosModifierItems() {}

    static final String SOURCE_PREFIX = "chronos:";

    /** The slots walked: the chest only (CC'S CALL above). */
    static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.CHEST);

    /** The cooldown-reduction modifiers (percent) the worn chestplate justifies right now, keyed by slot. */
    public static Map<String, Double> desiredModifiers(Player player, Keys keys, EnchantRegistry enchants) {
        Map<String, Double> desired = new HashMap<>();
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) return desired;

        for (EquipmentSlot slot : SLOTS) {
            if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;
            double percent = EnchantValues.totalFor(EnchantItems.read(equipment.getItem(slot), keys), enchants,
                    EnchantEffect.COOLDOWN_REDUCTION);
            // Strictly > 0: an absent enchant writes NO source. The value is the authored percent; the reader clamps.
            if (percent > 0) desired.put(SOURCE_PREFIX + slot.name(), percent);
        }
        return desired;
    }
}
