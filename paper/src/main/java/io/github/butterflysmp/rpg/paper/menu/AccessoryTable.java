package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;

/**
 * What the enchant table decides about an accessory (the seat's E4, 2026-11-30), pure so each rule is a unit row
 * ({@code AccessoryEnchantsPaperTest}); {@code EnchantMenu} asks here.
 *
 * <h2>Which accessory the table takes</h2>
 *
 * READ, at 8733fec2: the table took NO accessory (ruling A4: {@code acceptsInput} and {@code resolveGear} refuse one with
 * {@code AccessoryRefusals.ENCHANT}). It now takes one that DECLARES a guaranteed enchant, and still refuses the eight,
 * with the same words. It takes it as the item being enchanted: the screen's only input is {@code INPUT_SLOT}; it has no
 * fuel slot.
 *
 * <h2>What its one cell shows, and the class its effect line is read on</h2>
 *
 * The accessory's state is one slot, so its one enchant renders in the FIRST column, at candidate 0. SEAT PLACEHOLDER
 * 2026-11-30, OPEN FOR BEN: the brief asked for the column the normal enchants use (columns 3-4, slots 2-3) "unless a READ
 * shows a better fit". READ: putting it there needs two EMPTY slots before it, and an empty slot 0 or 1 paints
 * {@code EnchantMenuLayout.emptyMarkerFor}'s "No weapon enchant" and "No unique enchant" markers, which Ben would see
 * and no ruling covers. One slot paints one cell and nothing else.
 *
 * <p>Its effect line is described on the ENCHANT'S OWN class ({@link #lineClass}), because {@code EnchantEffectLine}'s
 * class check would read Mana Bank (class armor) on an accessory as "inert: an Armor enchant on an Accessory", which is
 * false: the accessory's declaration is the permission (E2). So the cell reads "+10 Max Mana" at I.
 *
 * <h2>The click</h2>
 *
 * The SAME click and price as every enchant: the one candidate is unlocked and active, so {@code EnchantClickIntent} is
 * LEVEL_UP below the cap and AT_MAX at it ("is already at its maximum", nothing charged). UNLOCK and ACTIVATE cannot
 * arise (one candidate, active, level at least 1), and the table has no deactivate.
 */
public final class AccessoryTable {

    private AccessoryTable() {}

    /** True for an accessory the table levels: one that declares a guaranteed enchant. */
    public static boolean accepts(AccessoryDefinition accessory) {
        return accessory != null && accessory.guaranteedEnchant().isPresent();
    }

    /** The class an enchant's effect line is described on: the enchant's own on an accessory, else the gear's. */
    public static GearClass lineClass(GearClass gearClass, EnchantDefinition enchant) {
        if (gearClass == GearClass.ACCESSORY && enchant != null) return enchant.gearClass();
        return gearClass;
    }
}
