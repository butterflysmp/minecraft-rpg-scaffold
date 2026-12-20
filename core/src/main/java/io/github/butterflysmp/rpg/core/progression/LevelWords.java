package io.github.butterflysmp.rpg.core.progression;

import java.util.List;
import java.util.OptionalInt;

/**
 * A PLAYER'S LEVEL IN CHAT, AND THE LEVEL-UP LINE THE WHOLE SERVER SEES (Ben, 2026-12-19: "the old server had a players
 * level in chat when they messaged and a global level up message anytime they leveled up. I'd like that to be added").
 *
 * <p>The words and colours are the old server's, as the seat's searcher read them: the chat line
 * {@code <Name [Lv N]> message}, and {@code Name reached Level N!} after the {@link #STAR}. Pure DATA here, a list of coloured parts; the paper
 * adapter ({@code LevelChat}) turns each part into an Adventure {@code Component}, as {@code PartyService.component}
 * turns a {@code PartyWords.Msg}. Pinned word for word and colour for colour by {@code LevelWordsTest}.
 *
 * <p><b>THE LEVEL IS THE EFFECTIVE ONE</b> ({@link PlayerLevel#effectiveLevel}, clamped to {@link PlayerLevel#ACTIVE_CAP}),
 * the number his sidebar shows: so the chat tag and the sidebar agree, nothing is announced past the active cap, and an
 * announcement fires exactly when the sidebar's number changes. SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.
 */
public final class LevelWords {

    private LevelWords() {}

    /** The colours these lines use, by the old server's names. The paper adapter maps each to a named colour. */
    public enum Tone { WHITE, GRAY, AQUA, GOLD, YELLOW }

    /** One run of text in one colour, bold or not. */
    public record Part(String text, Tone tone, boolean bold) {
        public Part(String text, Tone tone) {
            this(text, tone, false);
        }
    }

    /** U+2726, FOUR POINTED BLACK STAR, the level-up line's mark. Written as an escape, so the source stays ASCII. */
    public static final String STAR = "\u2726";

    /** The chat line opens with this, before the sender's name. */
    public static final Part CHAT_OPEN = new Part("<", Tone.WHITE);

    /** The sender's name (the event's display name) is recoloured to this. */
    public static final Tone CHAT_NAME_TONE = Tone.WHITE;

    /** After the name, up to the message: {@code " [Lv N]> "}. The message follows as typed. */
    public static List<Part> chatLevelTag(int effectiveLevel) {
        return List.of(
                new Part(" ", Tone.WHITE),
                new Part("[", Tone.GRAY),
                new Part("Lv " + effectiveLevel, Tone.AQUA),
                new Part("]", Tone.GRAY),
                new Part("> ", Tone.WHITE));
    }

    /** The level-up line, to the whole server: the {@link #STAR}, a space, then {@code Name reached Level N!}. */
    public static List<Part> levelUp(String name, int effectiveLevel) {
        return List.of(
                new Part(STAR + " ", Tone.GOLD),
                new Part(name, Tone.YELLOW),
                new Part(" reached ", Tone.GRAY),
                new Part("Level " + effectiveLevel, Tone.AQUA, true),
                new Part("!", Tone.GRAY));
    }

    /** The parts' text, joined: what a reader of the line sees without its colours. */
    public static String plain(List<Part> parts) {
        StringBuilder out = new StringBuilder();
        for (Part p : parts) out.append(p.text());
        return out.toString();
    }

    /**
     * WHAT ONE GAIN ANNOUNCES: the EFFECTIVE level after it, when that is higher than the effective level before it, and
     * otherwise nothing. ONE answer per gain, carrying the FINAL level when the gain crossed several (the old server's
     * one line per XP gain). At the active cap the effective level stops moving, so nothing past it is announced.
     */
    public static OptionalInt announcedLevel(long lifetimeXpBefore, long lifetimeXpAfter) {
        int before = PlayerLevel.effectiveLevel(lifetimeXpBefore);
        int after = PlayerLevel.effectiveLevel(lifetimeXpAfter);
        return after > before ? OptionalInt.of(after) : OptionalInt.empty();
    }

    /** The trace line a gate reads when a level-up is announced, in the house {@code KEY field=value} form. */
    public static String traceLine(String name, int from, int to, long tick) {
        return "LEVELUP player=" + name + " from=" + from + " to=" + to + " tick=" + tick;
    }
}
