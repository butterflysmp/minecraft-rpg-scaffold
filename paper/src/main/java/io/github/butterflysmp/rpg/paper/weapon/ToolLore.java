package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolLoreLines;
import net.kyori.adventure.text.Component;

import java.util.List;

/**
 * The tool tooltip: optional flavour, and the "&lt;Rarity&gt; &lt;Kind&gt;" footer.
 *
 * <h2>The thinnest of the four, because a tool has NO STAT BLOCK</h2>
 *
 * Every sibling opens with a stat line -- a weapon's damage, a shield's Damage Reduction, a piece of
 * armor's Defense -- rendered from a number its content file authored. A tool authors none. Mining
 * speed, harvest level and durability all belong to vanilla, and {@link ToolItems#mint} pins nothing.
 * (Until 2026-12-17 it hid nothing either, and vanilla's "When in Main Hand" block showed underneath
 * ours; since then it is hidden, on Ben's word: <i>"I don't want any of them"</i>.)
 *
 * <p><b>That absence is the design, not a gap to fill later.</b> A "Mining Speed: 6" line here would
 * be a number this project displays and does not own -- which is exactly the split
 * {@code ArmorConsistency} exists to police for Defense, and it can only police it because armor's
 * authored value and vanilla's live one are checked against each other at boot. A tool with no
 * authored number has nothing to drift.
 *
 * <p>Takes the definition and nothing else -- the same structural guarantee {@link WeaponLore} and
 * {@link ShieldLore} make. Lore that cannot see item state cannot drift from it. The enchant block
 * is NOT built here; {@link ToolItems#tooltip} adds the enchant names to the HEAD ({@link Tooltip#withEnchants}), and
 * the one assembler keeps the rarity footer literally last (the seat's O1 and O2, 2026-12-12).
 */
public final class ToolLore {

    private ToolLore() {}

    /**
     * The tool's lore, top to bottom: any flavour, then the rarity footer.
     *
     * <p>The blanks are the assembler's ({@link Tooltip}, O2). A tool with no flavour and no enchant is FOOTER-ONLY, and the
     * footer keeps the blank above it (O1): a plain pickaxe reads a blank, then "Common Pickaxe", as it did before.
     *
     * <p>The footer noun is the KIND, so an Iron Pickaxe reads "Common Pickaxe" -- not "Common
     * Tool", which is what a fallback would produce and is therefore the specific string a gate row
     * looks for. See {@code ToolLoreLines.kindNoun}, an exhaustive switch with no default arm.
     */
    public static List<Component> build(ToolDefinition tool) {
        return blocks(tool).lines();
    }

    /** The tool's BLOCKS: no HEAD, no STATS, its flavour and its footer. */
    public static Tooltip blocks(ToolDefinition tool) {
        return new Tooltip(List.of(), List.of(), List.of(), List.of(), GearLore.flavorLines(tool),
                List.of(GearLore.footerLine(tool)));
    }
}
