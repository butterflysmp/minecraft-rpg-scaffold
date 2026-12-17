package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaLunge;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * LUNGE ON THE ITEM (the seat's N2, 2026-12-14): writes VANILLA'S {@code minecraft:lunge} onto a weapon's meta at the
 * level {@link CarriedVanillaLunge} decides from our enchant state, or removes it. Called from ONE place,
 * {@code WeaponItems.applyLore}, which the mint, every remint (the enchant table, the grindstone, the smithing upgrade,
 * the join refresh) and every in-place refresh after an enchant write reach, so the carried level follows our state both
 * ways. Vanilla's own tooltip line is hidden ({@link ItemFlag#HIDE_ENCHANTS}) while it is carried; our enchant line is the
 * one shown. The glint is untouched: {@code applyLore} sets it from our state explicitly.
 *
 * <p>Needs a running server ({@code ItemMeta}, {@code Enchantment.LUNGE}): no unit test calls it. The decision is held by
 * {@code CarriedVanillaLungeTest}; the call site by {@code VanillaLungeWiringSignatureTest}. That the client hides the
 * line and the jab lunges is UNREAD until a boot.
 */
public final class VanillaLungeItems {

    private VanillaLungeItems() {}

    /** The sources: every enchant of effect {@code lunge}, at its active level on this state, and whether it names the weapon. */
    static List<CarriedVanillaLunge.Source> sources(WeaponDefinition weapon, EnchantState state,
            Collection<EnchantDefinition> enchants) {
        List<CarriedVanillaLunge.Source> out = new ArrayList<>();
        for (EnchantDefinition d : enchants) {
            if (d.effect() != EnchantEffect.LUNGE) continue;
            out.add(new CarriedVanillaLunge.Source(state.activeLevel(d.id()), d.weapons().contains(weapon.id())));
        }
        return out;
    }

    /** Carry vanilla's lunge at the decided level, or carry none. */
    public static void sync(ItemMeta meta, WeaponDefinition weapon, EnchantState state, Collection<EnchantDefinition> enchants) {
        int level = CarriedVanillaLunge.level(sources(weapon, state, enchants));
        if (level > 0) {
            meta.addEnchant(Enchantment.LUNGE, level, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } else {
            meta.removeEnchant(Enchantment.LUNGE);
            meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }
}
