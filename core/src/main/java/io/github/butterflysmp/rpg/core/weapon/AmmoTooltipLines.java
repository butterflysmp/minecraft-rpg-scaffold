package io.github.butterflysmp.rpg.core.weapon;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * THE LINES AN AMMUNITION SHOWS ON ITS OWN TOOLTIP (S8; the seat's A1, 2026-12-07). One pure function, an
 * {@link AmmoDefinition} to its lines, so the lines are content: adding an ammunition adds its lines with no code.
 *
 * <p>Ben, 2026-12-06: <i>"6. Everything is common for now. The tool tip should say \"Rarity\" Ammo"</i>, and on where the
 * stats show, <i>"7. A"</i> (on the item itself); then <i>"2. They should be listed on the actual items used for
 * ammo."</i> His list's wording is the lines' wording: <i>"1. Gold Nugget: +75% Power; +12 Damage"</i>.
 *
 * <p><b>The order is BEN'S</b> (B1, 2026-12-07, at the gate's AT1: <i>"I'd rather Common line show at the bottom with
 * the stats right below the name, matching every other item"</i>; it replaced the seat's A1, which put the rarity line
 * first): only where the ammunition has them, {@code "+<P>% Power"}, {@code "+<D> Damage"}, {@code "+<C>% Crit
 * Chance"}; then the effect's AUTHORED sentence ({@code effect_text:}); then, for an off-hand-only ammunition,
 * {@link #OFF_HAND_LINE}; then THE ENDING EVERY GEAR TOOLTIP HAS: {@link Line#BLANK}, then {@code "<Rarity> Ammo"}
 * ({@link #FOOTER_NOUN}), last. A damage of 0 prints no Damage line (the dyes); a crit chance of 0 prints no Crit
 * Chance line. Power is always printed: every entry has one ({@code power > 0} is {@link AmmoDefinition}'s rule).
 *
 * <p>The ending's LOOK (the blank line's decoration, the footer's colour and italics) is gear's, from
 * {@code GearLore.appendRarityFooter} in {@code paper/}; the snapshot renders it so, and {@code AmmoTooltipGoldenTest}
 * holds that the two are the same component for component.
 *
 * <p>Numbers print as authored ({@link #number}): {@code 0.75} power is {@code 75}, {@code 12} damage is {@code 12},
 * {@code 0.10} crit is {@code 10}; a decimal prints only where the file has one ({@code 12.5} is {@code 12.5}). Done in
 * decimal ({@link BigDecimal#valueOf}, the double's shortest form), never by multiplying a double by 100.
 *
 * <p>No colour here: {@code core} knows no Adventure. Each piece carries a {@link Tone}, and the paper side maps tones
 * to colours in one place.
 */
public final class AmmoTooltipLines {

    /** SEAT PLACEHOLDER 2026-12-07 (the brief's A1): the off-hand-only line's wording. */
    public static final String OFF_HAND_LINE = "Fired from the off hand";

    /** The footer's noun: {@code "Common Ammo"}, as a sword's is {@code "Common Melee Weapon"}. Ben's word, 2026-12-06. */
    public static final String FOOTER_NOUN = "Ammo";

    private AmmoTooltipLines() {
    }

    /** What a piece of a line is, for its colour: the rarity word, a stat's label, a stat's value, or a sentence. */
    public enum Tone {
        RARITY,
        LABEL,
        VALUE,
        NOTE
    }

    /** One run of text in one tone. */
    public record Segment(String text, Tone tone) {
        public Segment {
            if (text == null || text.isEmpty()) throw new IllegalArgumentException("a segment needs text");
            if (tone == null) throw new IllegalArgumentException("a segment needs a tone");
        }
    }

    /**
     * One tooltip line: its segments, in order. A line with NO segments is the blank line ({@link #BLANK}), the spacer
     * before the footer; every other line has at least one segment, and a segment is never empty.
     */
    public record Line(List<Segment> segments) {

        /** The blank line before the footer: no text, so no tone. The paper side draws it as gear's blank line. */
        public static final Line BLANK = new Line(List.of());

        public Line {
            segments = List.copyOf(segments);
        }

        /** Is this the blank line. */
        public boolean isBlank() {
            return segments.isEmpty();
        }

        static Line of(Segment... segments) {
            return new Line(List.of(segments));
        }

        /** The line as a player reads it, colours aside. */
        public String text() {
            StringBuilder b = new StringBuilder();
            for (Segment s : segments) b.append(s.text());
            return b.toString();
        }
    }

    /** The lines, in Ben's order (B1): the stats, the sentence, the off-hand line, then the blank line and the footer. */
    public static List<Line> lines(AmmoDefinition ammo) {
        List<Line> out = new ArrayList<>();
        out.add(stat("+" + percent(ammo.power()) + "%", " Power"));
        if (ammo.damage() > 0) out.add(stat("+" + number(ammo.damage()), " Damage"));
        if (ammo.critChance() > 0) out.add(stat("+" + percent(ammo.critChance()) + "%", " Crit Chance"));
        ammo.effectText().ifPresent(text -> out.add(Line.of(new Segment(text, Tone.NOTE))));
        if (ammo.offHandOnly()) out.add(Line.of(new Segment(OFF_HAND_LINE, Tone.NOTE)));
        out.add(Line.BLANK);
        out.add(Line.of(new Segment(titleCase(ammo.rarity()) + " " + FOOTER_NOUN, Tone.RARITY)));
        return List.copyOf(out);
    }

    /** A stat line: the value first, then its label, as Ben wrote them ("+75% Power"). */
    private static Line stat(String value, String label) {
        return Line.of(new Segment(value, Tone.VALUE), new Segment(label, Tone.LABEL));
    }

    /** "Common", from {@code COMMON}. */
    static String titleCase(Rarity rarity) {
        String n = rarity.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    /** A fraction as a percentage, in decimal: {@code 0.75} is {@code "75"}, {@code 1.0} is {@code "100"}. */
    static String percent(double fraction) {
        return BigDecimal.valueOf(fraction).movePointRight(2).stripTrailingZeros().toPlainString();
    }

    /** A number as authored: {@code 12.0} is {@code "12"}, {@code 12.5} is {@code "12.5"}. */
    static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
