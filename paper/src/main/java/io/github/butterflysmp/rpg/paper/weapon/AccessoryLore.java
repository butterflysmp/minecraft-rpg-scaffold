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
 * with its sign), the slot line, any flavour, then the rarity footer.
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
     * colour), then the slot line, flavour and rarity footer, as for every accessory. NO modifiers block (an enchantable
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
        List<Component> base = new ArrayList<>();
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
            // T8 (the seat, 2026-12-01): Radiant Pulse's line with the numbers ALL the item's current levels give, and each of
            // its modifiers' at its own level, gold as One of Us's are. WORDING SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN.
            for (String line : io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms.itemLines(def, active.level(),
                    io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms.levels(state), enchants::find)) {
                base.add(GearLore.plain(line, NamedTextColor.GOLD));
            }
            if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MANA_REGEN) {
                GearLore.appendFlatBonus(base, points, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.MANA_REGEN_LABEL,
                        io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.manaBatteryValue(points),
                        io.github.butterflysmp.rpg.paper.hud.StatsBarText.MANA_COLOR);
            }
        }
        base.add(GearLore.plain(AccessoryLoreLines.slotLine(accessory), NamedTextColor.GRAY));
        GearLore.appendFlavor(base, accessory);
        GearLore.appendRarityFooter(base, accessory.rarity(), "Accessory");
        appendDevItemLine(base, accessory);
        return EnchantLore.applied(base, EnchantLore.lines(state, enchants));
    }

    public static List<Component> build(AccessoryDefinition accessory) {
        List<Component> lore = new ArrayList<>();
        String classLabel = classLabel(accessory);

        // H11: a behaviour's lines go where the modifier lines are, above them: its name in gold (a weapon ability's name
        // colour), then what it does in gray. The text is AccessoryLoreLines.behaviour, every number from the YAML.
        if (accessory.behaviour() != null) {
            List<String> lines = AccessoryLoreLines.behaviour(accessory.behaviour());
            for (int i = 0; i < lines.size(); i++) {
                lore.add(GearLore.plain(lines.get(i), i == 0 ? NamedTextColor.GOLD : NamedTextColor.GRAY));
            }
        }

        List<Map.Entry<AccessoryStat, Double>> ordered = new ArrayList<>(accessory.modifiers().entrySet());
        // Bonuses first, drawbacks last -- the same order AccessoryLoreLines.modifiers gives.
        ordered.sort((a, b) -> Boolean.compare(
                AccessoryLoreLines.isDrawback(a.getValue()), AccessoryLoreLines.isDrawback(b.getValue())));
        for (Map.Entry<AccessoryStat, Double> m : ordered) {
            NamedTextColor color = AccessoryLoreLines.isDrawback(m.getValue())
                    ? NamedTextColor.RED : NamedTextColor.GREEN;
            lore.add(GearLore.plain(AccessoryLoreLines.modifier(m.getKey(), m.getValue(), classLabel), color));
        }

        lore.add(GearLore.plain(AccessoryLoreLines.slotLine(accessory), NamedTextColor.GRAY));

        GearLore.appendFlavor(lore, accessory);
        GearLore.appendRarityFooter(lore, accessory.rarity(), "Accessory");
        appendDevItemLine(lore, accessory);
        return lore;
    }

    /**
     * D4 (the seat, 2026-11-30): a dev item's tooltip ends with ONE line, {@link AccessoryLoreLines#DEV_ITEM_LINE}, in dark
     * grey, below the rarity footer. SEAT PLACEHOLDER, OPEN FOR BEN (wording, colour, place). Nothing for any other item.
     */
    private static void appendDevItemLine(List<Component> lore, AccessoryDefinition accessory) {
        if (accessory.devItem()) lore.add(GearLore.plain(AccessoryLoreLines.DEV_ITEM_LINE, NamedTextColor.DARK_GRAY));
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
