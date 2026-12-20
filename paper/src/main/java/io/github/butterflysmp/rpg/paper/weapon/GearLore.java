package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearLoreLines;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

/**
 * The tooltip pieces every gear kind builds out of. One copy of what {@link WeaponLore},
 * {@link ShieldLore} and {@link ArmorLore} each held privately.
 *
 * <p>What moved here is the parts that were byte-identical across all three -- {@code plain},
 * {@code blank}, {@code titleCase} -- plus the two blocks that were identical except for one noun:
 * the flavour block and the rarity footer.
 *
 * <p><b>What did NOT move, and must not.</b> The stat line. A weapon's is a class-labelled damage
 * figure with an attack-speed line under it and a branch on whether the melee is vanilla-driven; a
 * shield's is one damage-reduction percent composed through Bulwark; armor's is a defense figure in
 * points. Three different shapes over three different units, and the shield's is the only one that
 * is enchant-derived. A "generic stat line" would have to take the label, the value, the colour and
 * a composition rule, which is every part of it -- an abstraction that costs more than it saves and
 * one this interface deliberately stops short of. {@link GearDefinition} has no stat accessor for
 * the same reason.
 *
 * <p>The ITALIC discipline is the reason {@link #plain} exists rather than bare
 * {@code Component.text}: Minecraft italicises custom lore by DEFAULT, so every line has to say
 * {@code ITALIC=false} explicitly, and flavour is the one block that says {@code true}. Getting that
 * wrong ships an entirely italic tooltip and nothing fails.
 */
public final class GearLore {

    private GearLore() {}

    /**
     * The gear-score line, at the very top of a scoreable item's tooltip. Adds NOTHING when absent.
     *
     * <h2>*** ABSENT RENDERS NO LINE, AND IT MUST NOT RENDER 100 ***</h2>
     *
     * <p>An item with no stamp BEHAVES as {@code GearScore.ABSENT} -- that is the whole of the
     * no-migration property -- but it must not SAY so. Two different things reach this method with no
     * stamp, and only one of them is an item:
     *
     * <ul>
     *   <li>a DEFINITIONS-ONLY rendering -- a recipe-browser icon, the golden-lore harness -- where
     *       there is no item and therefore no score to state. Printing 100 there would put a power
     *       rating on a preview of a thing that does not exist yet.
     *   <li>a REAL item minted before this slice, which is genuinely a baseline item. Printing 100 on
     *       it would be true, and it would also silently retrofit a rating onto every legacy item in
     *       the game -- the visible half of a migration this slice deliberately does not perform.
     * </ul>
     *
     * <p>So absence renders nothing, and the tooltip distinguishes scored gear from legacy gear by eye.
     * The same reasoning {@code WeaponLoreLines.quiverLine} applies to an unstamped magazine, with the
     * opposite outcome, and the difference is worth naming: a quiver renders {@code --/N} because an
     * unstamped count is a DEFECT that must look wrong. An unstamped score is CORRECT, so it is quiet.
     *
     * <p>AQUA for the value, which no other stat line on any gear tooltip uses -- damage is RED,
     * defense is the defense colour, the reduction percent is its own. A score is not a stat of the
     * same kind as those; it is the multiplier over them, and it reads as a different sort of number.
     */
    public static List<Component> scoreLines(OptionalInt score) {
        if (score.isEmpty()) return List.of();
        return List.of(plain(GearLoreLines.SCORE_LABEL, NamedTextColor.GRAY)
                .append(plain(GearLoreLines.scoreValue(score.getAsInt()), NamedTextColor.AQUA)));
    }

    /** A non-italic coloured line. The default state for everything but flavour. */
    public static Component plain(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    /** A spacer that is also explicitly non-italic, so it cannot inherit a style. */
    public static Component blank() {
        return Component.empty().decoration(TextDecoration.ITALIC, false);
    }

    /** {@code "COMMON" -> "Common"}. The enum names are SHOUTED; tooltips must not be. */
    public static String titleCase(String raw) {
        if (raw.isEmpty()) return raw;
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).toLowerCase(Locale.ROOT);
    }

    /**
     * One FLAT-STAT BONUS line: {@code "Health: +30"} -- gray label, coloured value.
     *
     * <p><b>The same {@code "Label: value"} shape every stat line uses</b>, so an armor tooltip
     * reads as one column rather than as two competing formats. A bonus is told apart from a total
     * by the {@code +} on its value, not by being written backwards:
     *
     * <pre>
     *   Defense: 17     what the piece contributes -- a total Protection edited
     *   Health:  +30    what it ADDS to a pool it has none of
     * </pre>
     *
     * That is the whole distinction, and it lives in {@link ArmorLoreLines#bonusValue}. Dropping the
     * sign would make the second read as a total the piece carries, which is the wrong claim.
     *
     * <p><b>The separator is supplied HERE, not by the label constant</b>, so every stat rendered
     * through this method punctuates identically and Defense, Health and Mana cannot drift apart on
     * it. {@code DEFENSE_LABEL} carries its own {@code ": "} only because its caller concatenates it
     * directly.
     *
     * <p><b>Deliberately generic, because the next one is already known.</b> Slice 2b's Mana Bank
     * gets {@code "Mana: +30"} from this same call. Passing the label and the colour in is what
     * makes that a call rather than a copy -- the alternative was a {@code growthLine} that would
     * have needed a {@code manaBankLine} beside it one slice later, and then a third.
     *
     * <p>Emits NOTHING when the value is not positive, so an unenchanted piece grows no line and no
     * blank. That check lives here rather than in each caller for the same reason
     * {@link #appendFlavor}'s does.
     *
     * <p>Colour is the CALLER'S, and it should come from {@code StatsBarText} rather than being
     * picked: these lines report the same stats the action bar does, so a player glancing between an
     * item and their HUD must not see two colours for one number.
     */
    public static void appendFlatBonus(List<Component> lore, double points, String label,
                                       NamedTextColor color) {
        appendFlatBonus(lore, points, label, ArmorLoreLines.bonusValue(points), color);
    }

    /**
     * The same line with its value already rendered: Mana Battery's {@code "+3/5s"}, which is in the stats sheet's unit
     * rather than the bare {@code "+N"} (the seat's U1, 2026-11-27). Same gate, same colours, same separator.
     */
    public static void appendFlatBonus(List<Component> lore, double points, String label, String shown,
                                       NamedTextColor color) {
        if (points <= 0) return;
        lore.add(plain(label + ": ", NamedTextColor.GRAY).append(plain(shown, color)));
    }

    /**
     * The authored flavour lines, the tooltip's FLAIR block, or none at all when there is none.
     *
     * <p>No blank line: the one assembler ({@link Tooltip}) places every blank (the seat's O2, 2026-12-12). Until then this
     * was {@code appendFlavor}, which emitted the separator inside its empty check so that a piece with no flavour grew no
     * stray blank; {@link Tooltip#lines} now leaves an empty block out, which is the same promise kept in one place.
     *
     * <p>Gray and italic -- the only italic block in any tooltip.
     */
    public static List<Component> flavorLines(GearDefinition gear) {
        List<Component> lines = new java.util.ArrayList<>();
        for (String line : gear.flavor()) {
            lines.add(Component.text(line, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, true));
        }
        return lines;
    }

    /**
     * Append the blank-then-footer that ends every gear tooltip: {@code "<Rarity> <noun>"} in the
     * tier's colour.
     *
     * <p>The {@code noun} is the caller's because the three disagree about what it is and each is
     * right: a weapon's is class-derived ("Melee Weapon"), a shield's is the literal word "Shield",
     * armor's is slot-derived ("Helmet"). Passing it in is what lets the LAST LINE be shared while
     * the word stays each kind's own business.
     *
     * <p>This must stay literally last. {@code EnchantLore.applied} PREPENDS the enchant block, so
     * anything appended after the footer pushes the tier badge into the middle of the tooltip where
     * it reads as a stray line -- which is the headline assertion in all three lore tests.
     *
     * <p><b>NO GEAR BUILDER CALLS THIS ANY MORE (the seat's O2, 2026-12-12)</b>: the five hand {@link Tooltip} the footer
     * line ({@link #footerLine(GearDefinition)}) and the assembler places the blank above it. It stays for the tests
     * that build a footer alone (the ammo tooltip's golden, the catalogue's dye test). ({@code EnchantLore.applied}, named above, is gone too: the enchant names now close the HEAD.)
     */
    public static void appendRarityFooter(List<Component> lore, Rarity rarity, String noun) {
        lore.add(blank());
        lore.add(footerLine(rarity, noun));
    }

    /**
     * {@link #appendRarityFooter(List, Rarity, String)} for a definition: its rarity and its {@link #footerNoun}. Every
     * gear tooltip's footer is written through this, so the noun is decided in ONE place (the Catalogue's brief, F3,
     * 2026-12-03: an undiscovered entry shows the same line, from {@link #footerLine(GearDefinition)}).
     */
    public static void appendRarityFooter(List<Component> lore, GearDefinition gear) {
        appendRarityFooter(lore, gear.rarity(), footerNoun(gear));
    }

    /** The footer's line alone, "Uncommon Pickaxe" in the tier's colour: the last line of the item's own tooltip. */
    public static Component footerLine(GearDefinition gear) {
        return footerLine(gear.rarity(), footerNoun(gear));
    }

    private static Component footerLine(Rarity rarity, String noun) {
        return plain(titleCase(rarity.name()) + " " + noun, RarityColors.of(rarity));
    }

    /**
     * WHAT KIND OF GEAR THIS IS, the footer's noun: a weapon's class and "Weapon" ("Ranged Weapon"), an armor piece's slot
     * ("Chestplate"), "Shield", a tool's kind ("Pickaxe"), an accessory's kind ("Artifact", "Accessory"). An exhaustive switch over the sealed kinds: a sixth
     * kind is a compile error here until it is given a noun.
     */
    public static String footerNoun(GearDefinition gear) {
        return switch (gear) {
            case io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon ->
                    WeaponClassLabel.of(weapon.weaponClass()) + " Weapon";
            case io.github.butterflysmp.rpg.core.weapon.ArmorDefinition armor -> ArmorLoreLines.footerNoun(armor);   // the elytra: its own word
            case io.github.butterflysmp.rpg.core.weapon.ShieldDefinition shield -> "Shield";
            case io.github.butterflysmp.rpg.core.weapon.ToolDefinition tool ->
                    io.github.butterflysmp.rpg.core.weapon.ToolLoreLines.kindNoun(tool.kind());
            // 2026-12-20 (BEN: "Common Artifact", "Uncommon Accessory"): "Artifact" or "Accessory". O3 (2026-12-12) had "Mage Tome".
            case io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition accessory ->
                    io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines.footerNoun(accessory);
        };
    }
}
