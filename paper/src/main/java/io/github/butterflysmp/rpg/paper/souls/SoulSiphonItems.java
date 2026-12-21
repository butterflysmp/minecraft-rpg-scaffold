package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.souls.SoulSiphon;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import org.bukkit.inventory.ItemStack;

/**
 * SOUL SIPHON, READ OFF THE ITEM WHOSE HARVESTING THE KILL READS (the seat's brief of 2026-12-20, F4). Soul harvesting is
 * the MAIN HAND's weapon, not broken, reconciled once a pass ({@code PlayerHealthSystem}'s souls block,
 * {@code HeldWeaponSouls}); this reads the same main hand in the same pass, under the same two conditions (a minted weapon,
 * not broken), and {@code SoulsService.siphon} keeps it beside the stat until the next pass. So a kill reads harvesting
 * and Soul Siphon off ONE item, as of ONE moment: there is no second way of deciding which weapon made the kill.
 *
 * <p>The ACTIVE level only ({@link EnchantState#effective()}): a locked candidate (level 0) or one not the active candidate
 * of its column gives {@link SoulSiphon.Held#NONE}. Bound by EFFECT, never by id ({@code EnchantValues}' rule).
 */
public final class SoulSiphonItems {

    private SoulSiphonItems() {}

    /** The main hand's Soul Siphon: none unless it is a minted weapon ({@code isWeapon}) and not {@code broken}. */
    public static SoulSiphon.Held held(ItemStack mainHand, boolean isWeapon, boolean broken, Keys keys,
                                       EnchantRegistry enchants) {
        if (!isWeapon || broken || mainHand == null) return SoulSiphon.Held.NONE;
        return heldFrom(EnchantItems.read(mainHand, keys), enchants);
    }

    /** Pure over an already-decoded state: the first active Soul Siphon's level, souls and chance, or none. */
    public static SoulSiphon.Held heldFrom(EnchantState state, EnchantRegistry enchants) {
        if (state == null || enchants == null) return SoulSiphon.Held.NONE;
        for (ActiveEnchant active : state.effective()) {
            EnchantDefinition def = enchants.find(active.enchantId()).orElse(null);
            if (def == null || def.effect() != EnchantEffect.SOUL_SIPHON) continue;
            if (!(def.behaviour() instanceof EnchantBehaviour.SoulSiphon spec)) continue;
            SoulSiphon.Held held = SoulSiphon.Held.of(active.level(), def.valueByLevel(), spec.chance());
            if (held.active()) return held;
        }
        return SoulSiphon.Held.NONE;
    }
}
