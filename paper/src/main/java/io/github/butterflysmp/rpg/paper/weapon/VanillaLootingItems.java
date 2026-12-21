package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaLooting;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * LOOTING ON THE ITEM (the seat's brief of 2026-12-20, L3 and L4): writes VANILLA'S {@code minecraft:looting} onto a
 * weapon's meta at the level {@link CarriedVanillaLooting} decides from our enchant state, or removes it.
 * {@link VanillaLungeItems}' route: called from ONE place, {@code WeaponItems.applyLore}, right after the lunge's sync, which
 * the mint, every remint and every in-place refresh after an enchant write reach (the table's buy, level-up, activate and
 * right-click unequip among them), so the carried level follows our state both ways. Vanilla's own tooltip line is hidden
 * ({@link ItemFlag#HIDE_ENCHANTS}) while it is carried; our enchant line is the one shown. The glint is untouched:
 * {@code applyLore} sets it from our state explicitly.
 *
 * <p>THE FLAG IS SHARED WITH LUNGE, which runs first and removes the flag when it carries nothing. So this adds the flag
 * when looting is carried, and removes it only when lunge is not carried either; a spear carrying both keeps it.
 *
 * <p>Needs a running server ({@code ItemMeta}, {@code Enchantment.LOOTING}): no unit test calls it. The decision is held by
 * {@code CarriedVanillaLootingTest}; the call site by {@code VanillaLootingWiringSignatureTest}. That the client hides the
 * line and a mob drops as vanilla's Looting says is UNREAD until a boot.
 */
public final class VanillaLootingItems {

    private VanillaLootingItems() {}

    /** The sources: every enchant of effect {@code looting}, at its active level here, and whether it admits this weapon's class. */
    static List<CarriedVanillaLooting.Source> sources(WeaponDefinition weapon, EnchantState state,
            Collection<EnchantDefinition> enchants) {
        GearClass held = GearClass.of(weapon.weaponClass());
        List<CarriedVanillaLooting.Source> out = new ArrayList<>();
        for (EnchantDefinition d : enchants) {
            if (d.effect() != EnchantEffect.LOOTING) continue;
            out.add(new CarriedVanillaLooting.Source(state.activeLevel(d.id()), d.allows(held), d.valueByLevel()));
        }
        return out;
    }

    /** Carry vanilla's looting at the decided level, or carry none; the shared flag as the class javadoc says. */
    public static void sync(ItemMeta meta, WeaponDefinition weapon, EnchantState state, Collection<EnchantDefinition> enchants) {
        int level = CarriedVanillaLooting.level(sources(weapon, state, enchants));
        if (level > 0) {
            meta.addEnchant(Enchantment.LOOTING, level, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } else {
            meta.removeEnchant(Enchantment.LOOTING);
            if (!meta.hasEnchant(Enchantment.LUNGE)) meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }
}
