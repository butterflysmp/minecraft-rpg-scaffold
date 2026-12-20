package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;

/**
 * The plain-text half of the armor tooltip: pure String/number formatters over the content model.
 * No Adventure, no Bukkit -- lives in core so it runs in the 2-second test loop, and the paper
 * {@code ArmorLore} builder only wraps these in colour and layout. Same split, and same reason, as
 * {@link WeaponLoreLines} and {@link ShieldLoreLines}.
 *
 * <p>Describes the ITEM, never the holder, so it is mint-time safe and two players reading the same
 * helmet cannot see different numbers.
 */
public final class ArmorLoreLines {

    private ArmorLoreLines() {}

    /**
     * The stat's name, its own constant because the tooltip colours the LABEL and the VALUE
     * differently -- gray label, green number, the idiom the shield's damage-reduction line and the
     * weapon's damage line both use. Trailing space included so the caller concatenates rather than
     * remembering to.
     *
     * <p><b>"Defense", matching the action bar's {@code &#9736;} field and the stat itself</b>, not
     * "Armor" -- which is vanilla's word for the raw points and would invite a player to read the
     * number as vanilla's ~80% mitigation rather than this project's curve.
     */
    public static final String DEFENSE_LABEL = "Defense: ";

    /**
     * The stat a Growth enchant raises, as the LEADING label of a bonus line: {@code "Health: +30"}.
     *
     * <p>No colon here, unlike {@link #DEFENSE_LABEL}, and that is a division of labour rather than
     * a shape difference: a Defense line is concatenated directly by its caller, so its constant
     * carries its own {@code ": "}, while a bonus line goes through
     * {@code GearLore.appendFlatBonus}, which supplies the separator for every stat it renders. One
     * place owns the punctuation, so Defense, Health and Mana cannot drift apart on it.
     *
     * <p><b>Every stat line reads {@code "Label: value"}.</b> A bonus is told apart by the
     * {@code +} on its VALUE, not by being written backwards -- see {@link #bonusValue}.
     *
     * <p>"Health" rather than "Max Health" because the label column stays short and uniform beside
     * "Defense" and "Mana". The distinction Growth actually needs -- that it raises the CEILING and
     * grants no current health -- is carried by the {@code +} and stated at length in
     * {@code EnchantEffectLine}, which has room for a sentence.
     */
    public static final String MAX_HEALTH_LABEL = "Health";

    /**
     * The stat a Mana Bank enchant raises, as the LEADING label of a bonus line: {@code "Mana: +30"}.
     *
     * <p>Same shape as {@link #MAX_HEALTH_LABEL} and for the same reasons -- no colon, because
     * {@code GearLore.appendFlatBonus} supplies the separator for every bonus stat, and short so the
     * label column reads straight down beside "Defense" and "Health".
     *
     * <p>That column is the whole payoff of the reformat one slice ago: three stats, three labels,
     * one {@code "Label: value"} shape, and the {@code +} marking which of them are bonuses. This
     * constant is the third, and adding it required no new rendering at all -- which is what the
     * shared helper was built for.
     */
    public static final String MAX_MANA_LABEL = "Mana";

    /**
     * The stat a Mana Battery enchant raises (2026-11-27), as the leading label of a bonus line: {@code "Mana Regen: +3"},
     * in mana per FIVE SECONDS: the authored number, which is the number the sheet's Mana Regen line moves by (C4,
     * 2026-11-27). The fourth in the column, by the same helper. "Mana Regen" is the stats sheet's word for the stat.
     * <b>The value carries the sheet's suffix: "Mana Regen: +3/5s"</b> (Ben, 2026-11-27: "Yes the mana battery's tooltip
     * should read /5"; {@link #manaBatteryValue}). Wording otherwise SEAT PLACEHOLDER 2026-11-27.
     */
    public static final String MANA_REGEN_LABEL = "Mana Regen";

    /**
     * The value half of a flat BONUS line: {@code 30 -> "+30"}.
     *
     * <p><b>The {@code +} is what distinguishes a bonus from a total</b>, now that both are written
     * {@code "Label: value"}. {@code "Defense: 17"} is what the piece contributes; {@code "Health:
     * +30"} is what it ADDS to a pool it has none of. Dropping the sign would make the second read
     * as a total the piece carries, which is exactly the wrong claim for a piece of armor.
     *
     * <p>Nothing here knows which stat it is formatting, which is the point: Slice 2b's Mana Bank
     * gets {@code "Mana: +30"} from this same call. The alternative was a {@code growthLine()} that
     * would have needed a {@code manaBankLine()} beside it a slice later.
     */
    public static String bonusValue(double points) {
        return "+" + trimNumber(points);
    }

    /**
     * B8 (the seat, 2026-11-25): the header over a piece's set bonus. The same on all four pieces, and STATIC: a
     * tooltip does not know what else is worn. Wording SEAT PLACEHOLDER 2026-11-25, OPEN FOR BEN.
     */
    public static final String SET_BONUS_HEADER = "Set Bonus (4 pieces):";

    /**
     * The words after a {@code defense} set-bonus entry's number, Ben's (2026-12-20): "Every piece says '+20 Defense,
     * scales with gear score' (Netherite +40)". ONE constant, so the line and its tests cannot drift apart.
     */
    public static final String SCALES_WITH_GEAR_SCORE = ", scales with gear score";

    /**
     * A2 (the seat, 2026-12-03): the header over one TIER of a set's bonus, by the count its entries need. The existing
     * header's own wording with the count put in, so a set whose entries all need four (every set before A2) renders
     * {@link #SET_BONUS_HEADER} byte for byte. "1 piece", singular, for a count of one. Wording SEAT PLACEHOLDER
     * 2026-12-03.
     */
    public static String setBonusHeader(int pieces) {
        return "Set Bonus (" + pieces + (pieces == 1 ? " piece):" : " pieces):");
    }

    /**
     * A2: a set's entries grouped by the count they need, LOWEST count first, each group in declared order. The tooltip
     * writes one {@link #setBonusHeader} per group, so a two-tier set shows both tiers, each under its count. STATIC: the
     * tooltip describes the item, not what else is worn, so no tier is highlighted (CC'S CALL; the alternative, a
     * highlight of the tier being worn, needs a re-render on every equip change and two players would see one item
     * differently).
     */
    public static java.util.SortedMap<Integer, java.util.List<ArmorSetBonus>> setBonusTiers(
            java.util.List<ArmorSetBonus> entries) {
        java.util.SortedMap<Integer, java.util.List<ArmorSetBonus>> tiers = new java.util.TreeMap<>();
        for (ArmorSetBonus b : entries) tiers.computeIfAbsent(b.pieces(), k -> new java.util.ArrayList<>()).add(b);
        return tiers;
    }

    /**
     * B8: one line per set bonus entry, with real numbers. Wording SEAT PLACEHOLDER 2026-11-25, OPEN FOR BEN. An
     * exhaustive switch: a new type is a compile error here, not a blank line.
     *
     * <p><b>THE TWO REGEN LINES ARE IN THE STATS SHEET'S UNIT</b> (the seat's U1, 2026-11-27; Ben: "The golden set should
     * also"): the ENGINE's per-second value through the sheet's own formatter, so the number is what the sheet's line
     * moves by and the suffix is the sheet's. Leather's authored 2 per five seconds reads {@code "+2 Health Regen/5s"};
     * golden's authored 2 per SECOND (its strength, unchanged) reads {@code "+10 Mana Regen/5s"}. The other types stay
     * in their authored unit, which is the engine's.
     *
     * <p><b>A {@code defense} ENTRY SAYS IT SCALES (Ben, 2026-12-20).</b> Its STAT is multiplied by the set's average gear
     * score / 100 ({@code ArmorSetContributions.of}, {@link GearScore#setDefense}), but a tooltip is static and knows only
     * its own piece. Ben's ruling, "Base number, with words (Recommended)": "Every piece says '+20 Defense, scales with gear
     * score' (Netherite +40)". So the line prints the AUTHORED number and {@link #SCALES_WITH_GEAR_SCORE}, the same on every
     * piece at every score; the stats sheet shows the real total. (From dd571833 until this ruling a SEAT PLACEHOLDER
     * printed the bonus at the piece's own score, through a second, score-taking form of this function, now retired.)
     */
    public static String setBonusLine(ArmorSetBonus bonus) {
        String value = bonusValue(bonus.value());
        return switch (bonus.type()) {
            case HEALTH_REGEN -> regenLine(bonus.engineValue(), AccessoryStat.HEALTH_REGEN);
            case MANA_REGEN -> regenLine(bonus.engineValue(), AccessoryStat.MANA_REGEN);
            case MAX_SUMMONS -> value + " Max Summons";
            case MAX_HEALTH -> value + " Max Health";
            case DEFENSE -> value + " Defense" + SCALES_WITH_GEAR_SCORE;
            // Q3: the PERCENT, since the resolved number depends on the weapon held. Wording a SEAT PLACEHOLDER.
            case QUIVER_SIZE_PERCENT -> "+" + trimNumber(bonus.value()) + "% Quiver Size";
            // C1 (2026-12-07): the PERCENT off the held weapon's authored reload. Wording SEAT PLACEHOLDER 2026-12-07.
            case RELOAD_TIME_PERCENT -> "-" + trimNumber(bonus.value()) + "% Reload Time";
            // A3: the strike's own numbers, all from content. Wording SEAT PLACEHOLDER 2026-12-03.
            case STRIKE -> strikeLine(bonus.strike().orElseThrow());
            // V3 (the Voidren set, 2026-12-19): the entry's own description, as authored in the content. No number is
            // composed here: the kept summon's numbers depend on the worn pieces' scores, which a tooltip does not know.
            case SUMMON -> bonus.summon().orElseThrow().description();
        };
    }

    /**
     * A3: a strike's line, {@code "Wither Strike: 80 damage, 8 blocks, chains to 5, every 15s"}: the element's token
     * capitalised (core knows no element's display name), the damage to each body, the first target's radius, the bodies
     * in all, and the cooldown in seconds, trimmed. Who it picks (a mob targeting him or that he hit) is not on the line.
     * Wording SEAT PLACEHOLDER 2026-12-03, OPEN FOR BEN.
     */
    public static String strikeLine(ArmorStrike s) {
        String element = s.element().isEmpty() ? s.element()
                : Character.toUpperCase(s.element().charAt(0)) + s.element().substring(1);
        return element + " Strike: " + trimNumber(s.damage()) + " damage, " + trimNumber(s.radius()) + " blocks, chains to "
                + s.maxTargets() + ", every " + trimNumber(s.cooldownTicks() / 20.0) + "s";
    }

    /**
     * A set's regen line: the engine's per-second value, through the same seam the reconcile uses
     * ({@code AccessoryContributions.sourceValue}, which {@code ArmorSetContributions} calls), in the sheet's unit.
     */
    private static String regenLine(double engineValue, AccessoryStat stat) {
        return "+" + StatsSheetLines.perFiveSecondsAmount(AccessoryContributions.sourceValue(stat, engineValue))
                + " " + stat.label() + StatsSheetLines.RATE_SUFFIX;
    }

    /**
     * Mana Battery's stat-block value (the seat's U1, 2026-11-27; Ben: "Yes the mana battery's tooltip should read /5"):
     * the authored per-five-seconds total through the scan's own conversion and contribution
     * ({@code ManaBatteryModifierItems}), back out through the sheet's formatter: {@code 3 -> "+3/5s"}.
     */
    public static String manaBatteryValue(double authoredPerFiveSeconds) {
        return "+" + StatsSheetLines.perFiveSecondsBonus(
                ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(authoredPerFiveSeconds)));
    }

    /**
     * The stat a Recovery enchant raises (the seat's R4, 2026-11-28): {@code "Health Regen: +3/5s"}, Mana Battery's line for
     * the other regen stat. The stats sheet's own word ({@code StatsSheetLines.HEALTH_REGEN_LABEL}). Wording SEAT
     * PLACEHOLDER 2026-11-28.
     */
    public static final String HEALTH_REGEN_LABEL = StatsSheetLines.HEALTH_REGEN_LABEL;

    /**
     * Recovery's stat-block value (R4): the authored per-five-seconds total through the scan's own conversion and
     * contribution ({@code RecoveryModifierItems}), back out through the sheet's formatter: {@code 3 -> "+3/5s"}.
     */
    public static String recoveryValue(double authoredPerFiveSeconds) {
        return "+" + StatsSheetLines.perFiveSecondsBonus(io.github.butterflysmp.rpg.core.combat.HealthRegen.contribution(
                io.github.butterflysmp.rpg.core.combat.HealthRegen.perSecondFromPerFiveSeconds(authoredPerFiveSeconds)));
    }

    /**
     * T7 (the seat, 2026-11-28): Chronos's stat-block line on a chestplate, {@code "Cooldown Reduction: 30%"}, placed as
     * Mana Bank's line is. The sheet's own word ({@code StatsSheetLines.COOLDOWN_REDUCTION_LABEL}). Wording SEAT PLACEHOLDER
     * 2026-11-28.
     */
    public static final String COOLDOWN_REDUCTION_LABEL = StatsSheetLines.COOLDOWN_REDUCTION_LABEL;

    /** T7: the value half, the percent the seam applies (clamped), whole: {@code 30 -> "30%"}. No sign: it is a reduction. */
    public static String chronosValue(double percent) {
        return StatsSheetLines.cooldownReduction(percent);
    }

    /**
     * S6 (the seat, 2026-11-28): Soul Bank's stat-block line, {@code "Max Souls: +30"}, by the usual bonus record (its value
     * {@code "+N"}). The sheet's own word ({@code StatsSheetLines.MAX_SOULS_LABEL}). Wording SEAT PLACEHOLDER 2026-11-28.
     */
    public static final String MAX_SOULS_LABEL = StatsSheetLines.MAX_SOULS_LABEL;

    /** The value half: {@code 8 -> "8"}. Coloured, where {@link #DEFENSE_LABEL} is not. */
    public static String defenseValue(double defense) {
        return trimNumber(defense);
    }

    /**
     * Label and value in one string: {@code 8 -> "Defense: 8"}.
     *
     * <p>No percent conversion here, and that absence is deliberate: armor points are the stat's
     * own unit -- {@code HealthState.defense}'s javadoc records that they are kept as POINTS and
     * curved exactly once, at the point of use, because points add correctly across four slots
     * where damage-reduction fractions do not. Printing a percent on the item would be printing a
     * number the pieces cannot be added up in, and it would disagree with the {@code &#9736;} field
     * two pixels away. The shield shows a percent because ONE shield is the whole of its stat; the
     * four armor slots are not.
     *
     * <p>So the multiply-by-100 that forced {@code ShieldLoreLines} into a rounding pass never
     * happens, and whole values stay exact. The trim is still here because a content file may
     * legally author {@code 3.0}, and {@code "Defense: 3.0"} on an item that is worth 3 is noise.
     *
     * <p>Worked: {@code 0 -> "Defense: 0"}; {@code 3 -> "Defense: 3"}; {@code 8 -> "Defense: 8"}.
     */
    public static String defenseLabel(double defense) {
        return DEFENSE_LABEL + defenseValue(defense);
    }

    /**
     * The noun a piece is called in its rarity footer: {@code HEAD -> "Helmet"}.
     *
     * <p>An exhaustive switch with NO DEFAULT ARM, the same compiler-guided shape
     * {@code RarityColors} and {@code GearClassLabel} use. A fifth {@link ArmorSlot} is then a
     * compile error here until someone names it, rather than silently footering as some fallback.
     *
     * <p>These are the vanilla NOUNS, not the vanilla item names -- leather's pieces are called Cap,
     * Tunic, Pants and Boots, and those irregular names are authored per piece in the content file
     * as {@code display_name}. This is the generic word for the slot, which is what the footer
     * wants: a Leather Cap's footer reads "Common Helmet" because the footer says what KIND of gear
     * the item is, exactly as a weapon's reads "Rare Melee Weapon" rather than repeating its name.
     */
    public static String slotNoun(ArmorSlot slot) {
        return switch (slot) {
            case HEAD -> "Helmet";
            case CHEST -> "Chestplate";
            case LEGS -> "Leggings";
            case FEET -> "Boots";
        };
    }

    /**
     * THE FOOTER'S KIND WORD FOR A PIECE (the elytra, 2026-12-19): its own authored {@code footer_noun:} when it has one
     * ("Elytra", so an elytra is never called a chestplate), otherwise its slot's noun ({@link #slotNoun}), as every piece
     * before it.
     */
    public static String footerNoun(ArmorDefinition piece) {
        return piece.footerNoun().orElseGet(() -> slotNoun(piece.slot()));
    }

    /**
     * IS THE DEFENSE LINE SHOWN (the seat's brief E9, 2026-12-19: "A piece with 0 Defense shows no Defense line")? Only when
     * the number it would print, the piece's effective Defense ({@code GearScore.armorDefense}: its authored figure and its own
     * Protection, scaled together since 2026-12-20; until then the authored figure scaled, plus its own Protection), is
     * above 0. Every one of the 36 pieces before the elytra authors a Defense above 0, and a score never scales one to 0
     * (the floor is 100), so each still shows its line; an elytra shows one only when its Protection gives it Defense.
     */
    public static boolean showsDefense(double effectiveDefense) {
        return effectiveDefense > 0;
    }

    /** {@code 8.0 -> "8"}, {@code 2.5 -> "2.5"}. The idiom the other two lore-line classes use. */
    private static String trimNumber(double n) {
        return GearLoreLines.trimNumber(n);
    }
}
