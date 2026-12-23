package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantValues;
import org.bukkit.inventory.ItemStack;

/**
 * C2 (the seat's brief of 2026-12-08): THE SUMMONER ENCHANTS ON THE WEAPON IN HIS HAND, READ ONCE AT THE CAST. The caller
 * ({@code WeaponFire}, beside the score it reads off the same main hand) passes the result to the cast, which fixes it on
 * the summon for its life ({@code SummonStore.Summon.cast}). Nothing is saved.
 *
 * <p>Bound by EFFECT, never by id ({@code EnchantValues}'s rule): a second Empower-like file is a yml file. The ACTIVE
 * enchants only ({@code EnchantState.effective}): a locked candidate grants nothing.
 */
public final class SummonEnchantItems {

    private SummonEnchantItems() {}

    /** The held item's summoner enchants; {@link SummonEnchants.AtCast#NONE} for an item that carries none. */
    public static SummonEnchants.AtCast atCast(ItemStack held, Keys keys, EnchantRegistry enchants) {
        if (held == null || held.isEmpty() || !held.hasItemMeta()) return SummonEnchants.AtCast.NONE;
        return atCast(EnchantItems.read(held, keys), enchants);
    }

    /** The same, off an already-decoded state: the half a unit test reaches with no server. */
    public static SummonEnchants.AtCast atCast(EnchantState state, EnchantRegistry enchants) {
        return new SummonEnchants.AtCast(
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_DAMAGE),
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_HEALTH),
                EnchantValues.totalFor(state, enchants, EnchantEffect.SOUL_BOND),    // S1, 2026-12-08
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_MARK),  // Mark, 2026-12-21 (C3)
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_BATTERY),  // Arcane Battery, 2026-12-21 (C3)
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_FIREBALL),  // Fireball, 2026-12-22 (W3): active only
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_TRAIN),   // Blaze Train, 2026-12-22 (X3): active only
                SummonEnchants.manaBurn(io.github.butterflysmp.rpg.paper.weapon.BehaviourItems.activeOf(state, null,
                        enchants::find)),   // Mana Burn, 2026-12-22 (Y3): the active ScorchBoost's percent at its level
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_SWARM),   // Swarm, u7/bf-swarm (S1): active only
                EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_TERRITORIAL));   // Territorial, u7/bg-territorial (T1): active only
    }
}
