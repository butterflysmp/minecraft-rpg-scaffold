package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.Protection;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import net.kyori.adventure.text.Component;
import io.github.butterflysmp.rpg.paper.hud.StatsBarText;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

/**
 * The armor tooltip: a stat block, optional flavour, and the "&lt;Rarity&gt; &lt;SlotNoun&gt;" footer.
 *
 * The colour half of {@link ArmorLoreLines}, exactly as {@link ShieldLore} is the colour half of
 * {@code ShieldLoreLines}. Every string comes from core; nothing here formats a number.
 *
 * <p><b>Takes the definition and nothing else.</b> No item, no meta, no holder -- the same
 * structural guarantee {@code WeaponLore} and {@code ShieldLore} make. The enchant block is NOT
 * built here; {@code ArmorItems.tooltip} adds the enchant names to the HEAD ({@link Tooltip#withEnchants}), and the
 * one assembler keeps the rarity footer literally last (the seat's O1 and O2, 2026-12-12).
 *
 * <h2>TWO KINDS OF ENCHANT LINE, one uniform shape</h2>
 *
 * Every stat line reads {@code "Label: value"} -- Defense, Health, and Mana when Slice 2b adds it --
 * so the block reads as one column. What differs is what the value MEANS, and the {@code +} is what
 * says so:
 *
 * <pre>
 *   Defense: 17     Protection EDITED a total the piece already has
 *   Health:  +30    Growth ADDED a stat the piece has none of
 * </pre>
 *
 * <ul>
 *   <li><b>Protection composes into the number.</b> Defense is armor's own stat, so the bonus goes
 *       inside the total -- the same reason {@link ShieldLore} composes Bulwark into its
 *       damage-reduction line rather than listing it separately. A tooltip showing the material's
 *       bare 8 while the piece contributes 17 is a display contradicting truth.
 *   <li><b>Growth cannot.</b> A helmet carries no max health, so there is no total to edit. Its
 *       line is a bonus, and the {@code +} is what stops {@code "Health: 30"} being read as a pool
 *       the piece carries -- which would be the wrong claim for a piece of armor.
 * </ul>
 *
 * <p><b>An earlier draft wrote the bonus backwards</b> -- {@code "+30 Max Health"} -- to mark that
 * difference in the SHAPE. It marks it in the value instead, because two line formats in one stat
 * block reads as an inconsistency rather than as a distinction, and because the shared helper has
 * to serve Mana next.
 *
 * Bonus lines arrive as a LIST of {@link StatBonus}, not as an argument per enchant, so Slice 2b's
 * Mana Bank is one more list entry rather than a fourth overload.
 *
 * <p>What it deliberately omits, against the weapon shape it mirrors: no element line (armor deals
 * no damage), no class label ({@code WeaponClassLabel.of} is an exhaustive switch over a closed enum
 * and armor has no {@code WeaponClass}), no ability blocks (wearing armor is not a trigger).
 */
public final class ArmorLore {

    private ArmorLore() {}

    /**
     * The piece's lore, top to bottom: the defense stat, any flavour, then the rarity footer.
     *
     * The leading blank line a weapon's stat block opens with is absent here for the reason
     * {@code ShieldLore} records: a weapon's stat block sits under an element line, and armor has
     * nothing above it to be separated from.
     */
    public static List<Component> build(ArmorDefinition armor) {
        return build(armor, Protection.NONE, List.of(), OptionalInt.empty());
    }

    /**
     * A flat stat an enchant ADDS to a piece that has none of its own.
     *
     * <p>Growth's {@code "Health: +30"} is the first; Slice 2b's Mana Bank is the second and needs
     * no change here beyond a second entry in the list its caller builds. Carrying label and colour
     * as data rather than branching per enchant is what makes that true -- and is why this record
     * exists at all rather than {@link #build} taking a {@code growthPoints} argument beside
     * {@code protectionPoints}, which is the shape that would have needed widening every slice.
     *
     * @param points the amount, already summed across the piece's active enchants for that stat
     * @param label  the stat's name, from {@code ArmorLoreLines}
     * @param color  the stat's HUD colour, from {@code StatsBarText} -- never picked at the call site
     */
    public record StatBonus(double points, String label, NamedTextColor color, String shown) {

        /** The usual bonus: its value shown as {@code "+N"} ({@code ArmorLoreLines.bonusValue}). */
        public StatBonus(double points, String label, NamedTextColor color) {
            this(points, label, color, io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.bonusValue(points));
        }
    }

    /**
     * The same tooltip, showing the EFFECTIVE Defense after this piece's own {@code protectionPoints}
     * are added.
     *
     * <p><b>The lore must not disagree with the stat.</b> Once Protection composes onto a piece's
     * Defense in the reconcile scan, a tooltip rendering the material's bare 8 while the piece
     * actually contributes 17 is a display contradicting truth -- the defect this project keeps a
     * whole invariant about. It is also what lets the boot gate read the expected number off the
     * screen BEFORE taking a hit.
     *
     * <p>Composed through {@code GearScore.armorDefense} (until 2026-12-20 {@code Protection.effectiveDefense}), the same function
     * {@code DefenseModifierItems.scan} calls, so the two cannot drift.
     * {@code Protection.NONE} makes the unenchanted case an exact identity -- which is why the
     * one-argument overload above changes nothing and the golden stays green.
     */
    public static List<Component> build(ArmorDefinition armor, double protectionPoints) {
        return build(armor, protectionPoints, List.of(), OptionalInt.empty());
    }

    /**
     * The full tooltip: the Defense stat with Protection composed in, then a BONUS LINE for every
     * flat stat an enchant has added to a piece that has none of its own.
     *
     * <p><b>Both kinds read "Label: value"; the + is what tells them apart.</b> Protection edits a
     * number the piece already has, so it stays inside the Defense line. Growth adds a stat armor
     * does not otherwise carry -- a helmet has no max health -- so its line is a bonus, and the sign
     * is what stops "Health: 30" being read as a pool the piece carries.
     *
     * <p>The bonuses arrive as a LIST rather than as one argument per enchant, which is what keeps
     * Slice 2b to a content file and one call-site entry: Mana Bank's {@code "Mana: +30"} falls out
     * of the same helper with a different noun and colour. See {@link StatBonus}.
     *
     * <p>Bonus lines sit under the stat block and above the flavour, so the mechanical numbers stay
     * together. An empty list adds nothing at all -- not even a blank -- which is what makes
     * {@link #build(ArmorDefinition, double)} an exact identity and the golden green.
     */
    public static List<Component> build(ArmorDefinition armor, double protectionPoints,
                                        List<StatBonus> bonuses, OptionalInt score) {
        return blocks(armor, protectionPoints, bonuses, score).lines();
    }

    /** The piece's BLOCKS for the one assembler ({@link Tooltip}; the seat's O1 and O2, 2026-12-12). No blank of its own. */
    public static Tooltip blocks(ArmorDefinition armor, double protectionPoints,
                                 List<StatBonus> bonuses, OptionalInt score) {
        List<Component> stats = new ArrayList<>();
        List<Component> setBonus = new ArrayList<>();

        // THE GEAR SCORE, THE HEAD (with the enchant names ArmorItems adds after it), exactly as on a weapon and a shield.
        // A piece that DECLARES itself unscored (the elytra, BEN: "Enchants only") shows none, whatever its PDC holds:
        // WeaponLore's rule for an unscored weapon, so a hand-stamped number never reads as a score it carries.
        OptionalInt shownScore = armor.unscored() ? OptionalInt.empty() : score;
        List<Component> head = GearLore.scoreLines(shownScore);

        // The stat block. Until 2026-12-19 one line, unconditionally, so a piece with no defense read "Defense: 0".
        // THE ELYTRA (the seat's E9, 2026-12-19): "A piece with 0 Defense shows no Defense line", so the line is shown
        // only when the number it prints is above 0 (ArmorLoreLines.showsDefense). Every piece before the elytra authors a
        // Defense above 0, so each renders exactly as before; an elytra shows one only when its Protection gives it some.
        //
        // GRAY label, coloured number -- the split WeaponLore's damage line and ShieldLore's
        // reduction line both use. The colour is StatsBarText.DEFENSE_COLOR ITSELF, not a copy of
        // its value: this line and the action bar's field report the SAME STAT, so a player
        // glancing between them must not see two colours, and a compile-time reference is what
        // makes that true rather than merely true today.
        // THE DEFENSE REWORK (Ben, 2026-12-20): "Per piece: Defense = (base + 25 + Protection) x score/100 - 25", through
        // GearScore.armorDefense, the ONE function DefenseModifierItems.scan also calls, at the score the scan reads
        // (GearScore.pieceScore: an unscored piece reads 100 whatever its PDC holds). It was Protection.effectiveDefense(
        // GearScore.scaledDefense(defense, score), protection) until that day.
        int pieceScore = GearScore.pieceScore(armor.unscored(), score);
        double effectiveDefense = GearScore.armorDefense(armor.defense(), protectionPoints, pieceScore);
        if (ArmorLoreLines.showsDefense(effectiveDefense)) {
            stats.add(GearLore.plain(ArmorLoreLines.DEFENSE_LABEL, NamedTextColor.GRAY)
                    .append(GearLore.plain(ArmorLoreLines.defenseValue(effectiveDefense), StatsBarText.DEFENSE_COLOR)));
        }

        for (StatBonus bonus : bonuses) {
            GearLore.appendFlatBonus(stats, bonus.points(), bonus.label(), bonus.shown(), bonus.color());
        }

        // B8 (2026-11-25): THE SET BONUS, the same on all four pieces of a set and STATIC (a tooltip does not know what
        // else is worn). A blank, the header, one line per entry with Ben's real number in his unit. Placement, wording
        // and colours are SEAT PLACEHOLDERS 2026-11-25, OPEN FOR BEN. A piece with no set bonus adds nothing at all, so
        // a set without one (chainmail, STOPPED) renders exactly as before.
        //
        // A2 (2026-12-03): ONE HEADER PER TIER, lowest count first, each tier's lines under it. A set whose entries all
        // need four has one tier and renders exactly as before (the header is SET_BONUS_HEADER). The assembler places the blank above the block (O2, 2026-12-12);
        // none between tiers (CC'S CALL; the alternative, a blank between tiers, is one line longer).
        //
        // THE DEFENSE ENTRY (Ben, 2026-12-20, "Base number, with words (Recommended)"): its line is the AUTHORED number and
        // ", scales with gear score", the same at every score, so the piece's score is not passed here. From dd571833
        // until that ruling a SEAT PLACEHOLDER passed it and printed the bonus at this piece's own score.
        if (!armor.setBonus().isEmpty()) {
            ArmorLoreLines.setBonusTiers(armor.setBonus()).forEach((pieces, entries) -> {
                setBonus.add(GearLore.plain(ArmorLoreLines.setBonusHeader(pieces), NamedTextColor.GOLD));
                for (var entry : entries) {
                    setBonus.add(GearLore.plain(ArmorLoreLines.setBonusLine(entry), NamedTextColor.GRAY));
                }
            });
        }

        // Rarity footer at the very bottom, coloured by tier: "Uncommon Helmet".
        //
        // The NOUN is the slot's, not the material's, so a Leather Cap reads "Common Helmet". The
        // footer says what KIND of gear this is -- the same job "Rare Melee Weapon" does -- rather
        // than repeating the item's own name two lines above it.
        return new Tooltip(head, stats, List.of(), setBonus, GearLore.flavorLines(armor),
                List.of(GearLore.footerLine(armor)));
    }


    /**
     * The tooltip for a piece with no ITEM behind it -- a definitions-only rendering.
     *
     * <p>Kept as its own overload rather than folded into the widened one, because the two callers are
     * different in kind: a recipe-browser icon and the golden-lore harness hold a DEFINITION and have
     * no stack to read a score off, while {@code ArmorItems.applyLore} holds meta and always has one.
     * Passing {@code OptionalInt.empty()} is the honest answer for the first and would be a bug in the
     * second, so the empty lives here, once, instead of at every definitions-only call site.
     *
     * <p>An exact IDENTITY with the pre-gear-score renderer: no stamp renders no score line, so every
     * existing expectation over this path -- {@code golden-lore.txt} included -- is unchanged.
     */
    public static List<Component> build(ArmorDefinition armor, double protectionPoints,
                                        List<StatBonus> bonuses) {
        return build(armor, protectionPoints, bonuses, OptionalInt.empty());
    }
}
