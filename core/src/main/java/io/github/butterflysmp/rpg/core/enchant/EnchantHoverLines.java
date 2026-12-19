package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * THE ENCHANT TABLE'S CELL, COMPOSED (Ben, 2026-12-19: <i>"I want each enchant, when hovered, to display the stats of the
 * current level, the stats of the next level and it's cost, and the stats of all available levels."</i>).
 *
 * <p>Pure: plain strings in, plain strings out, each with a {@link Role}. The test reads the TEXT; the adapter
 * ({@code EnchantMenu}) only turns a role into a colour, and the {@link Role#NAME} line into its column's colour. No
 * Bukkit, no Adventure, so it runs in the two-second loop.
 *
 * <p>The lines, in order:
 * <pre>
 *   &lt;name&gt;                                         the NAME, coloured by its column (the adapter's)
 *   Current: &lt;stats&gt;            | Current: locked
 *   Next (&lt;n&gt;): &lt;stats&gt; -- &lt;price&gt; XP | Next: none. This is its highest level.
 *   &lt;blank&gt;
 *   All levels:
 *   &lt;n&gt;: &lt;stats&gt;                  one a level, 1 to the cap; the current level's line has its own role
 *   &lt;blank&gt;
 *   Equipped. | Unlocked. | Locked.
 *   Left click to unlock. | Left click to equip. | Left click to raise its level.   (none when equipped at its cap)
 *   Right click to unequip.         only when equipped
 * </pre>
 *
 * <p><b>THE PRICE IS AN INPUT, NOT A DERIVATION.</b> It is the number the click charges, computed by the caller with the
 * call that charges it ({@code EnchantCharge.price}); composing it here from a cost table would be a second expression
 * that agrees with the first only until one of them changes.
 *
 * <p><b>EVERY WORD BELOW IS A SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.</b>
 */
public final class EnchantHoverLines {

    private EnchantHoverLines() {}

    /** What a line is, so the adapter can colour it without reading its text. */
    public enum Role {
        /** The enchant's name and numeral: its COLUMN's colour (Ben, 2026-12-19), whatever its state. */
        NAME,
        CURRENT,
        NEXT,
        BLANK,
        /** "All levels:". */
        HEADING,
        /** One level under "All levels:". */
        LEVEL,
        /** The level the enchant is at now, under "All levels:": it stands out. */
        LEVEL_CURRENT,
        /** The status words: one role per state, since the name no longer carries it. */
        LOCKED,
        UNLOCKED,
        EQUIPPED,
        /** What a left click does here. */
        ACTION,
        /** "Right click to unequip.". */
        UNEQUIP
    }

    /** One line of the cell. */
    public record Line(String text, Role role) {
        public Line {
            if (text == null || role == null) throw new IllegalArgumentException("a line needs text and a role");
        }
    }

    // ---------------------------------------------------------------- the words: SEAT PLACEHOLDERS 2026-12-19, OPEN FOR BEN

    public static final String CURRENT_PREFIX = "Current: ";
    public static final String CURRENT_LOCKED = "Current: locked";
    public static final String NEXT_PREFIX = "Next";
    public static final String NEXT_AT_CAP = "Next: none. This is its highest level.";
    public static final String ALL_LEVELS = "All levels:";
    public static final String EQUIPPED = "Equipped.";
    public static final String UNLOCKED = "Unlocked.";
    public static final String LOCKED = "Locked.";
    public static final String LEFT_UNLOCK = "Left click to unlock.";
    public static final String LEFT_EQUIP = "Left click to equip.";
    public static final String LEFT_RAISE = "Left click to raise its level.";
    public static final String RIGHT_UNEQUIP = "Right click to unequip.";

    /** "Next (II): +20 Max Mana -- 910 XP". */
    public static String nextLine(int nextLevel, String stats, int price) {
        return NEXT_PREFIX + " (" + EnchantLoreLines.romanNumeral(nextLevel) + "): " + stats + " -- " + price + " XP";
    }

    /** "II: +20 Max Mana". */
    public static String levelLine(int level, String stats) {
        return EnchantLoreLines.romanNumeral(level) + ": " + stats;
    }

    /**
     * The cell of an enchant whose content is loaded.
     *
     * @param name         its display name
     * @param level        its level on this item; 0 is LOCKED, whatever {@code equipped} says (a locked candidate never takes
     *                     effect: {@link EnchantState#effective()} skips it)
     * @param cap          the highest level it can be bought to, {@code min(maxLevel, EnchantState.MAX_LEVEL)}; at least 1
     * @param equipped     whether it is the active candidate of its column
     * @param statsByLevel its stats text at level 1, 2, ..., at least {@code max(cap, level)} entries
     * @param nextPrice    the price of the next rung, the charging call's own number: present exactly when
     *                     {@code level < cap}
     */
    public static List<Line> compose(String name, int level, int cap, boolean equipped, List<String> statsByLevel,
                                     OptionalInt nextPrice) {
        if (name == null) throw new IllegalArgumentException("a name is required");
        if (level < 0) throw new IllegalArgumentException("level must be 0 or more, was " + level);
        if (cap < 1) throw new IllegalArgumentException("cap must be 1 or more, was " + cap);
        if (statsByLevel == null || statsByLevel.size() < Math.max(cap, level)) {
            throw new IllegalArgumentException("stats are needed for levels 1 to " + Math.max(cap, level) + ", got "
                    + (statsByLevel == null ? "none" : statsByLevel.size()));
        }
        boolean belowCap = level < cap;
        if (nextPrice.isPresent() != belowCap) {
            throw new IllegalArgumentException("a next price is shown exactly below the cap: level " + level + ", cap "
                    + cap + ", price " + nextPrice);
        }
        boolean locked = level == 0;
        boolean on = equipped && !locked;

        List<Line> lines = new ArrayList<>();
        lines.add(new Line(EnchantLoreLines.label(name, level, cap), Role.NAME));

        lines.add(locked
                ? new Line(CURRENT_LOCKED, Role.CURRENT)
                : new Line(CURRENT_PREFIX + statsByLevel.get(level - 1), Role.CURRENT));
        // A locked enchant's next level is I, at the unlock price; an enchant at or past its cap has none.
        lines.add(belowCap
                ? new Line(nextLine(level + 1, statsByLevel.get(level), nextPrice.getAsInt()), Role.NEXT)
                : new Line(NEXT_AT_CAP, Role.NEXT));

        lines.add(new Line("", Role.BLANK));
        lines.add(new Line(ALL_LEVELS, Role.HEADING));
        for (int at = 1; at <= cap; at++) {
            lines.add(new Line(levelLine(at, statsByLevel.get(at - 1)), at == level ? Role.LEVEL_CURRENT : Role.LEVEL));
        }

        lines.add(new Line("", Role.BLANK));
        if (locked) {
            lines.add(new Line(LOCKED, Role.LOCKED));
            lines.add(new Line(LEFT_UNLOCK, Role.ACTION));
        } else if (on) {
            lines.add(new Line(EQUIPPED, Role.EQUIPPED));
            if (belowCap) lines.add(new Line(LEFT_RAISE, Role.ACTION));
            lines.add(new Line(RIGHT_UNEQUIP, Role.UNEQUIP));
        } else {
            // An un-equipped enchant keeps its level (2026-12-19, the right click), and a left click equips it, at its
            // cap or below.
            lines.add(new Line(UNLOCKED, Role.UNLOCKED));
            lines.add(new Line(LEFT_EQUIP, Role.ACTION));
        }
        return List.copyOf(lines);
    }

    /**
     * The cell of an enchant with NO content file: today's words, no levels, and no click line (a left click is refused,
     * and so is a right click, which says so in chat).
     *
     * @param unknownText the stats text an unknown enchant shows, {@code EnchantEffectLine}'s
     *                    {@code "unknown enchant -- grants nothing"}
     */
    public static List<Line> composeUnknown(String name, int level, boolean equipped, String unknownText) {
        if (name == null || unknownText == null) throw new IllegalArgumentException("a name and a text are required");
        boolean locked = level <= 0;
        return List.of(
                new Line(EnchantLoreLines.label(name, level, EnchantState.MAX_LEVEL), Role.NAME),
                new Line(unknownText, Role.CURRENT),
                new Line("", Role.BLANK),
                locked ? new Line(LOCKED, Role.LOCKED)
                        : equipped ? new Line(EQUIPPED, Role.EQUIPPED) : new Line(UNLOCKED, Role.UNLOCKED));
    }
}
