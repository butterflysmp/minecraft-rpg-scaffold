package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.weapon.GearLoreLines;

import java.util.Locale;

/**
 * The plain-text half of the {@code /rpg stats} sheet: pure String/number formatters over the eight
 * stats. No Adventure, no Bukkit -- lives in core so it runs in the 2-second test loop, and the paper
 * side only wraps these in colour and layout. Same split, and same reason, as {@code ArmorLoreLines}.
 *
 * <h2>THREE UNIT CONVENTIONS MEET HERE, and that is the whole reason this class exists</h2>
 *
 * The eight stats arrive in units that do not match, and the mismatch is the single most likely way
 * to ship a wrong number:
 *
 * <ul>
 *   <li><b>Capacities and points</b> -- max health, max mana, defense. Whole-ish; {@link #capacity}.
 *   <li><b>Rates</b> -- health regen is ALREADY per second; mana regen comes out of
 *       {@code ResourcePool.regen} per TICK and the caller must put it through
 *       {@code ManaRegen.perSecond} first. {@link #perSecond} formats, it does not convert.
 *   <li><b>Fractions</b> -- crit chance is a probability in {@code [0,1]}, NOT a percent; crit damage
 *       is a BONUS whose multiplier is {@code 1 + value}. {@link #critChance} and
 *       {@link #critDamage} own both conversions so no caller performs them.
 * </ul>
 *
 * <h2>Why not {@code Math.round}, and why not {@code trimNumber} either</h2>
 *
 * {@code StatsBarText} rounds with {@code Math.round} because it is a glanceable HUD with no room for
 * decimals. This sheet is the PRECISE view, so it does not. But {@code GearLoreLines.trimNumber} is
 * wrong for rates in the other direction: it falls back to {@code String.valueOf}, so a gear-modified
 * rate of {@code 0.2 + 0.1} per second prints over five seconds as <b>{@code 1.5000000000000002}</b>.
 * Executed, not guessed. So capacities take {@code trimNumber} (a whole 100 stays {@code "100"}) and
 * rates and damage take two decimals.
 *
 * <p><b>Both shipped bases happen to land on whole numbers over five seconds</b> -- health regen
 * reads {@code 1.00/5s} and mana {@code 5.00/5s} -- which makes it tempting to conclude the trimmer
 * would do. It would not: the moment gear moves either rate off a round value the sixteen digits are
 * back. The example above is reachable with a {@code +0.1/s} bonus.
 *
 * <p>That means the sheet and the action bar CAN disagree in the last digit -- a 137.5 max prints
 * {@code "137.5"} here and {@code "138"} there. Deliberate: they are answering different questions,
 * one exactly and one at a glance.
 */
public final class StatsSheetLines {

    private StatsSheetLines() {}

    /**
     * The header the eight lines sit under -- <b>and, since the Nexus hub, also an ITEM DISPLAY
     * NAME.</b>
     *
     * <p><b>THE SECOND CONSUMER HAS DIFFERENT RULES, WHICH IS WHY IT IS NAMED HERE.</b> A chat
     * header is a place people add decoration -- {@code === Your Stats ===}, a rule of dashes,
     * something to say where the message starts. <b>A button's name is not.</b> The hub's stats head
     * wears this string as its display name and deliberately carries no header LINE, because a
     * tooltip is nothing but frame and would otherwise state its own name twice.
     *
     * <p>So decorate this and you have decorated a button. If chat wants a rule of dashes, that is
     * a second constant, not an edit to this one.
     */
    public static final String HEADER = "Your Stats";

    /**
     * What every surface says when the stat engine is not tracking a player yet.
     *
     * <p><b>ONE CONSTANT BECAUSE TWO SURFACES SAY IT.</b> {@code /rpg stats} prints it in red and
     * the Nexus stats head renders it as its only lore line. A freshly-joined player reaches this
     * before their reconcile loop has registered them, and it is the hub's head they are most
     * likely to meet it on.
     *
     * <p><b>It exists so neither surface can render ZEROES instead.</b> A readout showing {@code 0}
     * when nothing was counted is indistinguishable from a working readout that measured zero --
     * {@code MenuIcons.placeholder}'s own argument, and the reason
     * {@code StatsSheetProjection.of} returns an {@code Optional} rather than a zeroed sheet.
     *
     * <p>Two surfaces that disagree about the FAILURE are as wrong as two that disagree about the
     * numbers, and the failure is the case nobody re-reads.
     */
    public static final String UNTRACKED = "No stats tracked yet -- try rejoining.";

    // --- Labels. No trailing punctuation: the paper side supplies the separator, exactly as
    // --- GearLore.appendFlatBonus does, so one place owns it and the eight cannot drift apart.

    public static final String MAX_HEALTH_LABEL = "Max Health";
    public static final String HEALTH_REGEN_LABEL = "Health Regen";
    public static final String MAX_MANA_LABEL = "Max Mana";
    public static final String MANA_REGEN_LABEL = "Mana Regen";
    public static final String DEFENSE_LABEL = "Defense";
    public static final String DAMAGE_LABEL = "Damage";
    public static final String CRIT_CHANCE_LABEL = "Crit Chance";
    public static final String CRIT_DAMAGE_LABEL = "Crit Damage";

    /**
     * The quiver pair, shown ONLY when a quiver weapon is held -- see {@code StatsSheetValues}.
     *
     * <p>"Quiver" rather than "Quiver Size" and "Reload" rather than "Reload Time": both must fit
     * {@link #LABEL_WIDTH}, and the shorter forms read as the thing rather than as the stat's
     * engineering name, which is what every other label on this sheet does too.
     */
    public static final String QUIVER_SIZE_LABEL = "Quiver";
    public static final String RELOAD_TIME_LABEL = "Reload";

    /**
     * B7 (u8/e-bow-refill, 2026-12-23): with a BOW in hand the line under "Quiver" is this one, not "Reload": his quiver's live
     * refill rate, "2/s" to "5/s". Wording SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN.
     */
    public static final String REFILL_LABEL = "Refill";

    /**
     * T6 (the seat, 2026-11-28): Chronos's line, shown ONLY when the stat is above 0 (CC'S CALL: a sheet with no Chronos
     * is the eight lines it is today; the alternative, always shown, reads "0%" for everyone). Longer than
     * {@link #LABEL_WIDTH}, so {@link #label} leaves it unpadded. Wording SEAT PLACEHOLDER 2026-11-28.
     */
    public static final String COOLDOWN_REDUCTION_LABEL = "Cooldown Reduction";

    /** T6: the stat as the seam applies it, clamped, a whole percent: {@code 30.0 -> "30%"}, {@code 120 -> "90%"}. */
    public static String cooldownReduction(double percent) {
        return Math.round(CooldownReduction.clamp(percent)) + "%";
    }

    /** S8 (the seat, 2026-11-28): the two souls lines' labels. Wording SEAT PLACEHOLDER 2026-11-28. */
    public static final String MAX_SOULS_LABEL = "Max Souls";
    public static final String SOUL_HARVESTING_LABEL = "Soul Harvesting";

    /** S8: a souls figure, a whole number: {@code 30.0 -> "30"}. */
    public static String souls(double value) {
        return Long.toString(io.github.butterflysmp.rpg.core.souls.Souls.whole(value));
    }

    /** Width the labels are padded to, so the value column starts in one place. */
    static final int LABEL_WIDTH = 13;

    /**
     * A label padded to {@link #LABEL_WIDTH} so the values line up.
     *
     * <p><b>Approximate by nature.</b> Minecraft chat is a PROPORTIONAL font, so equal character
     * counts are not equal pixel widths and the column will be slightly ragged. Pinned here anyway
     * because a consistent character count is what makes the raggedness small and predictable rather
     * than arbitrary; the boot gate confirms it is acceptable on screen.
     */
    public static String label(String label) {
        if (label.length() >= LABEL_WIDTH) return label;
        return label + " ".repeat(LABEL_WIDTH - label.length());
    }

    /** A capacity or a points value: {@code 100}, {@code 137.5}, {@code 20}. */
    public static String capacity(double value) {
        return GearLoreLines.trimNumber(value);
    }

    /** The display window for a regen rate. Rates are STORED per second and SHOWN per five. */
    public static final int RATE_WINDOW_SECONDS = 5;

    /**
     * A rate, shown over {@link #RATE_WINDOW_SECONDS}: {@code 0.2/s} reads {@code "1.00/5s"}.
     *
     * <p>Five seconds, not one, because at one second the interesting rates are all fractions -- base
     * health regen is 0.2 and reads as noise. Over five it is a whole 1, which is also how the stat
     * was designed ("1 HP every 5 seconds") and how a player counts it.
     *
     * <p><b>Takes a value ALREADY in per-second, and multiplies only for display.</b> Health regen is
     * stored that way; mana regen is stored per tick and the caller converts with
     * {@code ManaRegen.perSecond}, which is the one home for THAT conversion. The x5 here is a
     * presentation choice and never leaves this method -- nothing downstream sees a per-5s number.
     *
     * <p>Still two decimals, even though both shipped bases land on whole numbers over five seconds.
     * A gear-modified rate does not: {@code 0.2 + 0.1} is {@code 0.30000000000000004}, which over five
     * seconds is {@code 1.5000000000000002}. Executed. That is exactly what {@code trimNumber} would
     * print and what two decimals renders as {@code "1.50"}.
     */
    public static String perFiveSeconds(double perSecond) {
        return two(perSecond * RATE_WINDOW_SECONDS) + RATE_SUFFIX;
    }

    /** The sheet's unit, as every regen line prints it: {@code "/5s"}. Built from the window, never typed. */
    public static final String RATE_SUFFIX = "/" + RATE_WINDOW_SECONDS + "s";

    /**
     * U1 (the seat, 2026-11-27): <b>EVERY REGEN NUMBER A PLAYER READS ON A TOOLTIP IS IN THE SHEET'S UNIT.</b> A
     * per-second rate, a bonus, as the amount the sheet's line moves by: the SAME x {@link #RATE_WINDOW_SECONDS} as
     * {@link #perFiveSeconds} and its two decimals, then whole when it is whole to the cent ({@code 2.0 -> "10"},
     * {@code 0.1 -> "0.50"}, {@code 0.19999999999999996 -> "1"}). Whole because a tooltip's other bonuses print whole
     * ({@code "+30"}); two decimals otherwise because that is what the sheet prints and the
     * {@code 1.5000000000000002} trap above still applies. Takes the ENGINE's per-second value, so the number is what
     * the engine does, never what was authored.
     */
    public static String perFiveSecondsAmount(double perSecond) {
        String cents = two(perSecond * RATE_WINDOW_SECONDS);
        return cents.endsWith(".00") ? cents.substring(0, cents.length() - 3) : cents;
    }

    /** {@link #perFiveSecondsAmount} with the sheet's suffix: {@code 2.0 -> "10/5s"}. */
    public static String perFiveSecondsBonus(double perSecond) {
        return perFiveSecondsAmount(perSecond) + RATE_SUFFIX;
    }

    /** A composed hit, to two decimals: {@code "14.20"}. */
    public static String damage(double amount) {
        return two(amount);
    }

    /**
     * A crit chance, from a {@code [0,1]} PROBABILITY to a whole percent: {@code 0.15 -> "15%"}.
     *
     * <p>Clamped through {@link Crit#chance} rather than by a second rule here, so the sheet reports
     * the ceiling the combat path actually applies: gear stacked past 100% shows {@code "100%"}
     * because every hit crits, not {@code "150%"}.
     */
    public static String critChance(double probability) {
        return Math.round(Crit.chance(probability) * 100) + "%";
    }

    /**
     * A crit multiplier, from the stored BONUS: {@code 1.0 -> "2.00x"}.
     *
     * <p>The stat is a bonus, not a multiplier -- {@code Crit.multiplier} returns {@code 1 + bonus} --
     * so printing the raw value would tell a player their crits do nothing. This is the same
     * {@code 1 +} the combat path multiplies by.
     */
    public static String critDamage(double bonus) {
        return two(1.0 + bonus) + "x";
    }

    /** A resolved quiver capacity, in whole rounds: {@code 28 -> "28"}. */
    public static String quiverSize(int rounds) {
        return Integer.toString(rounds);
    }

    /** Ticks per second: the whole of this class's one unit conversion, named rather than a bare 20. */
    private static final double TICKS_PER_SECOND = 20.0;

    /**
     * A resolved reload duration: {@code 48 -> "48t (2.40s)"}.
     *
     * <p><b>BOTH UNITS, and that is a decision this sheet does not make anywhere else.</b> Every
     * other line picks one unit, and the regen lines pick the PLAYER's ({@code /5s}) over the
     * storage unit. Reload gets both because its two readers want different ones: a player counts
     * seconds, and the stat is authored, stamped and modified in TICKS -- so a sheet that printed
     * only seconds could not be compared against {@code reload_ticks: 34} in a yml, and one that
     * printed only ticks would tell a player nothing they can feel.
     *
     * <p>It matches {@code /rpg reloadtime}'s readout deliberately, so a dev reading the command and
     * then the sheet sees one quantity in one form rather than two presentations of it.
     *
     * <p><b>A negative duration is clamped to 0 for DISPLAY only.</b> {@code ReloadTime.resolve}
     * deliberately has no floor and {@code Quiver.reloadCompletesAt}'s {@code Math.max} is what
     * actually governs -- so {@code "-6t"} would be a number no mechanic ever uses. Showing
     * {@code "0t (0.00s)"} is what the weapon will really do: an instant reload.
     */
    public static String reloadTime(int ticks) {
        int shown = Math.max(ticks, 0);
        return shown + "t (" + two(shown / TICKS_PER_SECOND) + "s)";
    }

    /** B7: his quiver's refill rate, whole arrows a second: {@code "2/s"}. SEAT PLACEHOLDER 2026-12-23. */
    public static String refill(int arrowsPerSecond) {
        return arrowsPerSecond + "/s";
    }

    /** Two decimals, {@code Locale.ROOT} so a comma-decimal locale cannot change what ships. */
    private static String two(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
