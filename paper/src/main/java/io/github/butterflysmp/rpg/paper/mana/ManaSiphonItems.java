package io.github.butterflysmp.rpg.paper.mana;

import io.github.butterflysmp.rpg.core.combat.ManaSiphon;
import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import org.bukkit.inventory.ItemStack;

/**
 * MANA SIPHON, READ OFF ONE ITEM (the seat's brief of 2026-12-22, M2): {@code SoulSiphonItems}' read for the mana enchant,
 * under the same two conditions (a minted weapon of ours, not broken). The ACTIVE level only ({@link
 * EnchantState#effective()}): a locked candidate or one not active in its column gives {@link ManaSiphon.Held#NONE}. Bound
 * by EFFECT, never by id.
 */
public final class ManaSiphonItems {

    private ManaSiphonItems() {}

    /** The item's Mana Siphon: none unless it is a minted weapon ({@code isWeapon}) and not {@code broken}. */
    public static ManaSiphon.Held held(ItemStack item, boolean isWeapon, boolean broken, Keys keys, EnchantRegistry enchants) {
        if (!isWeapon || broken || item == null) return ManaSiphon.Held.NONE;
        return heldFrom(EnchantItems.read(item, keys), enchants);
    }

    /** Pure over an already-decoded state: the first active Mana Siphon's level, mana and chance, or none. */
    public static ManaSiphon.Held heldFrom(EnchantState state, EnchantRegistry enchants) {
        if (state == null || enchants == null) return ManaSiphon.Held.NONE;
        for (ActiveEnchant active : state.effective()) {
            EnchantDefinition def = enchants.find(active.enchantId()).orElse(null);
            if (def == null || def.effect() != EnchantEffect.MANA_SIPHON) continue;
            if (!(def.behaviour() instanceof EnchantBehaviour.ManaSiphon spec)) continue;
            ManaSiphon.Held held = ManaSiphon.Held.of(active.level(), def.valueByLevel(), spec.chance());
            if (held.active()) return held;
        }
        return ManaSiphon.Held.NONE;
    }
}
