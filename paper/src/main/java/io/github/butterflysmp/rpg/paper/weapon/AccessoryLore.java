package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * An accessory's tooltip, top to bottom: one line per modifier (bonuses green, drawbacks red, each
 * with its sign), any flavour, then the rarity footer ("<Rarity> <Class> <Type>", O3, 2026-12-12; the slot line that
 * stood above the flavour is no longer printed). The blanks are {@link Tooltip}'s.
 *
 * <p>The TEXT is {@link AccessoryLoreLines}' -- this only colours it, the split every lore class in
 * this package keeps. No gear-score line and no enchant block: ruling A4, accessories take part in
 * neither.
 */
public final class AccessoryLore {

    private AccessoryLore() {}

    /**
     * THE TOOLTIP OF AN ENCHANTABLE ACCESSORY (the seat's E7, 2026-11-30): its enchant "the way armor shows one". So the
     * enchant block on top ({@code EnchantLore.lines}, "Mana Bank I"), its blank, then armor's own stat line for that
     * effect ({@code GearLore.appendFlatBonus} with {@code ArmorLoreLines.MAX_MANA_LABEL}: "Mana: +10", in the mana
     * colour), then (since 2026-12-12) the ABILITY block of a tome, flavour and rarity footer, as for every accessory. NO modifiers block (an enchantable
     * accessory has none, E1). An accessory that declares no enchant renders by {@link #build(AccessoryDefinition)}
     * exactly as before: the eight are byte for byte unchanged (GoldenLoreTest). Wording and order SEAT PLACEHOLDER
     * 2026-11-30, OPEN FOR BEN.
     *
     * <p><b>Several enchants (M7):</b> every ACTIVE enchant's name in the top block and its stat line below, both in column
     * order (the state's {@code effective()} order). A LOCKED enchant is not shown, which is how gear shows a locked
     * candidate today (READ: {@code EnchantLore.lines} lists {@code effective()} only). Wording and order SEAT PLACEHOLDER
     * 2026-11-30, OPEN FOR BEN.
     */
    public static List<Component> build(AccessoryDefinition accessory, io.github.butterflysmp.rpg.core.enchant.EnchantState state,
                                        io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants) {
        if (!accessory.enchantable()) return build(accessory);
        List<Component> base = new ArrayList<>();   // the STATS block
        List<List<Component>> abilities = new ArrayList<>();
        for (io.github.butterflysmp.rpg.core.enchant.ActiveEnchant active : state.effective()) {
            io.github.butterflysmp.rpg.paper.content.EnchantDefinition def =
                    enchants == null ? null : enchants.find(active.enchantId()).orElse(null);
            if (def == null) continue;
            double points = EnchantValues.totalFor(state, enchants, def.effect());
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MAX_MANA) {
                GearLore.appendFlatBonus(base, points, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.MAX_MANA_LABEL,
                        io.github.butterflysmp.rpg.paper.hud.StatsBarText.MANA_COLOR);
            }
            // M7 (the seat, 2026-11-30): Mana Battery's line as armor shows it (ArmorItems.statLore), in the sheet's unit,
            // "Mana Regen: +3/5s", by armor's own formatter (ArmorLoreLines.manaBatteryValue).
            // G3 (the seat, 2026-11-30): Growth and Recovery as armor shows them (ArmorItems.statLore): "Health: +N" and
            // "Health Regen: +N/5s", by armor's own labels and formatter.
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MAX_HEALTH) {
                GearLore.appendFlatBonus(base, points, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.MAX_HEALTH_LABEL,
                        io.github.butterflysmp.rpg.paper.hud.StatsBarText.HEALTH_COLOR);
            }
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.HEALTH_REGEN) {
                GearLore.appendFlatBonus(base, points, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.HEALTH_REGEN_LABEL,
                        io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.recoveryValue(points),
                        io.github.butterflysmp.rpg.paper.hud.StatsBarText.HEALTH_COLOR);
            }
            // G2 (amended): One of Us's lines for the level it is active at, in level order (core OneOfUs.lines), gold as
            // a behaviour's name is. WORDING SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN.
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.ONE_OF_US) {
                for (String line : io.github.butterflysmp.rpg.core.accessory.OneOfUs.lines(active.level())) {
                    base.add(GearLore.plain(line, NamedTextColor.GOLD));
                }
            }
            // T1 TO T4 (the seat, 2026-12-12; BEN: "15. Healing Tome ability description doesn't match other abilities"): Radiant
            // Pulse and Blink, the item's own behaviour, are ONE ABILITY BLOCK each, read as a weapon's ability is: the name
            // GOLD and " Passive" YELLOW, the description GRAY, the cadence DARK GRAY, with the numbers ALL the item's current
            // levels give. A modifier (Pulsar, Overflow, Refund, Mirage, Displacement) prints no line of its own here any
            // more (T4): its name is in the HEAD and its number is in the block. Until 2026-12-12 these were gold lines in the
            // stat block (T8, 2026-12-01). The stats sheet and the enchant table keep their lines (AccessoryEnchantLines).
            io.github.butterflysmp.rpg.paper.accessory.AccessoryEnchantLines.abilityBlock(def,
                    io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms.levels(state), enchants::find)
                    .ifPresent(b -> abilities.add(abilityBlock(b)));
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MANA_REGEN) {
                GearLore.appendFlatBonus(base, points, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.MANA_REGEN_LABEL,
                        io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.manaBatteryValue(points),
                        io.github.butterflysmp.rpg.paper.hud.StatsBarText.MANA_COLOR);
            }
        }
        // O3 (2026-12-12): no slot line; the footer names the class and type ("Rare Mage Tome").
        // 2026-12-19: ACCESSORY, so its enchants' names take "Unique and three common" (Ben), index 0 yellow, the rest white.
        return new Tooltip(EnchantLore.lines(state, enchants, io.github.butterflysmp.rpg.core.weapon.GearClass.ACCESSORY),
                base, abilities, List.of(), GearLore.flavorLines(accessory),
                footer(accessory)).lines();
    }

    public static List<Component> build(AccessoryDefinition accessory) {
        List<Component> lore = new ArrayList<>();
        String classLabel = classLabel(accessory);

        List<Map.Entry<AccessoryStat, Double>> ordered = new ArrayList<>(accessory.modifiers().entrySet());
        // Bonuses first, drawbacks last -- the same order AccessoryLoreLines.modifiers gives.
        ordered.sort((a, b) -> Boolean.compare(
                AccessoryLoreLines.isDrawback(a.getValue()), AccessoryLoreLines.isDrawback(b.getValue())));
        for (Map.Entry<AccessoryStat, Double> m : ordered) {
            NamedTextColor color = AccessoryLoreLines.isDrawback(m.getValue())
                    ? NamedTextColor.RED : NamedTextColor.GREEN;
            lore.add(GearLore.plain(AccessoryLoreLines.modifier(m.getKey(), m.getValue(), classLabel), color));
        }

        // O3 (2026-12-12): no slot line ("Universal accessory", "Ranger class accessory"); the footer names the class and
        // type instead ("Uncommon Universal Accessory", "Rare Ranger Quiver"), and the one assembler places the blanks.
        return new Tooltip(List.of(), lore, List.of(), List.of(), GearLore.flavorLines(accessory), footer(accessory)).lines();
    }

    /**
     * D4 (the seat, 2026-11-30): a dev item's tooltip ends with ONE line, {@link AccessoryLoreLines#DEV_ITEM_LINE}, in dark
     * grey, below the rarity footer. SEAT PLACEHOLDER, OPEN FOR BEN (wording, colour, place). Nothing for any other item.
     */
    private static List<Component> footer(AccessoryDefinition accessory) {
        List<Component> footer = new ArrayList<>();
        footer.add(GearLore.footerLine(accessory));
        if (accessory.devItem()) footer.add(GearLore.plain(AccessoryLoreLines.DEV_ITEM_LINE, NamedTextColor.DARK_GRAY));
        return footer;
    }

    /**
     * A tome's ability block, coloured as a weapon's (T1): "Radiant Pulse" GOLD then " Passive" YELLOW, one space; the
     * description GRAY; the cadence DARK GRAY.
     */
    private static List<Component> abilityBlock(io.github.butterflysmp.rpg.paper.accessory.AccessoryEnchantLines.AbilityBlock b) {
        List<Component> block = new ArrayList<>();
        block.add(GearLore.plain(b.name(), NamedTextColor.GOLD)
                .append(GearLore.plain(" " + AccessoryLoreLines.PASSIVE_LABEL, NamedTextColor.YELLOW)));
        for (String line : b.description()) block.add(GearLore.plain(line, NamedTextColor.GRAY));
        block.add(GearLore.plain(b.cadence(), NamedTextColor.DARK_GRAY));
        return block;
    }

    /**
     * The class-damage label for a class accessory: "Ranged" for a ranger's. {@link WeaponClassLabel}
     * owns the spelling, so a Quiver's "+3 Ranged Damage" and a weapon's class line cannot disagree.
     * A universal accessory has no class and carries no class damage, so its label is never read.
     */
    public static String classLabel(AccessoryDefinition accessory) {
        return accessory.accessoryClass() == null ? "" : WeaponClassLabel.of(accessory.accessoryClass());
    }
}
