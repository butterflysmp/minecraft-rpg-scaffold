package io.github.butterflysmp.rpg.paper.haze;

import io.github.butterflysmp.rpg.core.combat.Hazes;
import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * HAZE, READ OFF THE MAIN HAND (the seat's brief of 2026-12-23, H2 and H4): {@code ManaSiphonItems}' read, under the same two
 * conditions (a minted weapon of ours, not broken) and the ACTIVE level only. One read, asked at the kill and at the firing.
 * Bound by EFFECT, never by id.
 */
public final class HazeItems {

    private HazeItems() {}

    /** What his main hand's Haze is now. On his own thread at a firing; on the mob's at a kill (Mana Siphon's FOLIA SITE). */
    public static Hazes.Held mainHand(Player player, Keys keys, WeaponRegistry weapons, EnchantRegistry enchants) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (WeaponItems.weaponId(item, keys).flatMap(weapons::find).isEmpty() || WeaponDurability.isBroken(item)) {
            return Hazes.Held.NONE;
        }
        return heldFrom(EnchantItems.read(item, keys), enchants);
    }

    /** Pure over an already-decoded state: the first active Haze's level, ticks and bonus, or none. */
    public static Hazes.Held heldFrom(EnchantState state, EnchantRegistry enchants) {
        if (state == null || enchants == null) return Hazes.Held.NONE;
        for (ActiveEnchant active : state.effective()) {
            EnchantDefinition def = enchants.find(active.enchantId()).orElse(null);
            if (def == null || def.effect() != EnchantEffect.HAZE) continue;
            if (!(def.behaviour() instanceof EnchantBehaviour.Haze spec)) continue;
            Hazes.Held held = Hazes.Held.of(active.level(), def.valueByLevel(), spec.damagePercent());
            if (held.active()) return held;
        }
        return Hazes.Held.NONE;
    }
}
