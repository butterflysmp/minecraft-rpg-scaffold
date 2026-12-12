package io.github.butterflysmp.rpg.paper.weapon;

import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * THE ONE ASSEMBLER OF A GEAR TOOLTIP (the seat's O1 and O2, 2026-12-12; BEN: "13. Rework the ordering of item lore: Name,
 * GS, Element, Enchant 1, Enchant 2, Enchant 3, Enchant 4, space, Ability 1, space, Ability 2, space, Flair line, space,
 * Rarity &amp; Class &amp; Type"). Every gear builder ({@link WeaponLore}, {@link ArmorLore}, {@link ShieldLore},
 * {@link ToolLore}, {@link AccessoryLore}) hands this its BLOCKS, and only this places a blank line. No builder adds one.
 *
 * <p>(A record is a class whose fields are fixed at construction, with their accessors written for it.)
 *
 * <pre>
 *   1 HEAD       the Gear Score line, then the Element line, then the enchant names, no blank between them
 *   2 STATS      the stat lines (a weapon's magazine first)
 *   3 ABILITIES  each ability block, ONE blank between two of them
 *   4 SET BONUS  armour's
 *   5 FLAIR      the authored flavour lines
 *   6 FOOTER     the rarity footer, then the dev item line
 * </pre>
 *
 * A block with no line is left out, and exactly ONE blank stands between two present blocks. The footer keeps the blank
 * above it even when nothing else is above (a plain pickaxe reads blank, "Common Pickaxe", as it did).
 *
 * @param head      the Gear Score and Element lines; {@link #withEnchants} appends the enchant names after them
 * @param stats     the stat lines, in the builder's order
 * @param abilities one list per ability block
 * @param setBonus  armour's set bonus block
 * @param flair     the flavour lines, as authored
 * @param footer    the rarity footer line, then any line that follows it (the dev item line)
 */
public record Tooltip(List<Component> head, List<Component> stats, List<List<Component>> abilities,
                      List<Component> setBonus, List<Component> flair, List<Component> footer) {

    public Tooltip {
        head = List.copyOf(head);
        stats = List.copyOf(stats);
        abilities = abilities.stream().map(List::copyOf).toList();
        setBonus = List.copyOf(setBonus);
        flair = List.copyOf(flair);
        footer = List.copyOf(footer);
    }

    /** The same tooltip with the item's enchant name lines ({@code EnchantLore.lines}) at the end of the HEAD. */
    public Tooltip withEnchants(List<Component> enchantNames) {
        if (enchantNames.isEmpty()) return this;
        List<Component> h = new ArrayList<>(head);
        h.addAll(enchantNames);
        return new Tooltip(h, stats, abilities, setBonus, flair, footer);
    }

    /** The lore, top to bottom: the present blocks in order, one blank between two, and a blank above the footer. */
    public List<Component> lines() {
        List<List<Component>> blocks = new ArrayList<>();
        blocks.add(head);
        blocks.add(stats);
        blocks.addAll(abilities);
        blocks.add(setBonus);
        blocks.add(flair);
        List<Component> out = new ArrayList<>();
        for (List<Component> block : blocks) {
            if (block.isEmpty()) continue;
            if (!out.isEmpty()) out.add(GearLore.blank());
            out.addAll(block);
        }
        if (!footer.isEmpty()) {
            out.add(GearLore.blank());
            out.addAll(footer);
        }
        return out;
    }
}
