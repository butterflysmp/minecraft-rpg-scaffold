package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;

/**
 * Reading the HEALTH-REGEN bonus a player's worn armor grants through Recovery (the seat's R2, 2026-11-28; Ben: "The same
 * as mana battery but for health regen").
 *
 * <p>{@link ManaBatteryModifierItems} line for line, for the other regeneration stat: the same four
 * {@link DefenseModifierItems#ARMOR_SLOTS}, a BROKEN piece skipped (D3'), absent-not-zeroed, so a piece that leaves by any
 * route is absent from the next scan and the reconciler drops its source. A piece merely CARRIED is never read: only the
 * armor slots are walked.
 *
 * <h2>It does NOT reconcile on its own</h2>
 *
 * Health regen already has sources (the {@code health_regen_boost_TEMP} fixture, the armor set, accessories, fragments,
 * the level), and {@code ModifierReconciler} removes every source absent from the map it is handed. So this map is MERGED
 * into the first argument of the one health-regen reconcile ({@code PlayerHealthSystem}'s
 * {@code reconcileHealthRegenModifiers}, R3), never a call of its own. Its keys carry {@link #SOURCE_PREFIX} so they
 * cannot collide with the fixture's ({@code regen:}).
 */
public final class RecoveryModifierItems {

    private RecoveryModifierItems() {}

    /** The prefix that keeps these sources disjoint from every other health-regen source's. */
    static final String SOURCE_PREFIX = "recovery:";

    /** The health-regen modifiers (health per SECOND) the player's worn armor justifies right now, keyed by slot. */
    public static Map<String, Double> desiredModifiers(Player player, Keys keys, EnchantRegistry enchants) {
        Map<String, Double> desired = new HashMap<>();
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) return desired;

        // D3' (2026-11-25): a broken piece's enchants are off, exactly as Mana Battery's are (the first line of the loop,
        // in the form ArmorDurabilityWiringTest reads off every armor enchant scanner).
        for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS) {
            if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;
            // G3 (the seat, 2026-11-30): THE one function, shared with a worn accessory's Recovery (Accessories). It holds
            // the arithmetic this loop held, unchanged: authored per FIVE SECONDS (R3), the one conversion
            // (HealthRegen's), then the one seam, to per second.
            double contribution = io.github.butterflysmp.rpg.paper.weapon.WearerStatEnchants.contribution(
                    EnchantItems.read(equipment.getItem(slot), keys), enchants, EnchantEffect.HEALTH_REGEN);
            // HealthRegen.boosts is strictly > 0: an absent enchant writes NO source.
            if (HealthRegen.boosts(contribution)) {
                desired.put(SOURCE_PREFIX + slot.name(), contribution);
            }
        }
        return desired;
    }
}
