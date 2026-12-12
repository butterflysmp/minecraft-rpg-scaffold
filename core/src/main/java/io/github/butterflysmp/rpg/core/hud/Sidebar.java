package io.github.butterflysmp.rpg.core.hud;

import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.progression.PlayerLevelLines;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * THE SIDEBAR, AS ONE PURE FUNCTION (the seat's S1, 2026-12-02; Ben: "Copy the old repo. Minus the coins for now
 * obviously"): what he is shown, top to bottom, from inputs read elsewhere. The paper side sends these lines and decides
 * nothing about them.
 *
 * <pre>
 *   Butterfly SMP ETS                 the title (the objective's name), gold, bold        TITLE
 *   Dec 2, 2026                       America/New_York, "MMM d, yyyy", gray (the clock is injected)
 *   (blank)
 *   Level                             white, bold
 *   Lv: 13 1,234/2,770                "Lv: 13 " aqua, the numbers gray; at the cap "Lv: 50 " + "MAX" gold bold
 *   ■■■■■■■■■■                        floor(10 x into / needed) aqua, the rest dark gray; NONE at the cap
 *   Gear Score: 87                    label gray, number aqua (the item line's; C1, 2026-12-12)
 *   (blank)
 *   Resources                         white, bold
 *   XP: 6,152                         his VANILLA XP total; label white, number green. NO Coins line.
 *   (blank)                           } only in a party
 *   Party                             } white, bold
 *   ★ Ben ❤173/300                    } join order; leader "★ " gold, others "• " gray; " ❤" red, OUR health rounded
 *   • Cy (offline)                    } an offline member: " (offline)" dark gray in place of health
 * </pre>
 *
 * <p><b>Level, into and needed come from {@link PlayerLevel}</b> ({@code effectiveLevel}, {@code intoCurrentLevel},
 * {@code xpToNextEffectiveLevel}), never a second formula; "the top level" is the ACTIVE cap, as every display reads it.
 *
 * <p><b>FIFTEEN LINES AT MOST.</b> READ, the 26.1.2 client jar: {@code Gui.displayScoreboardSidebar} takes at most 15
 * scores ({@code Stream.limit(15)}). The old layout with a full party of six is 17 lines; CC'S CALL: blank lines are
 * dropped, LAST FIRST, until it fits, so no member is cut (alternative: keep the blanks and lose the last members).
 *
 * <p>SEAT PLACEHOLDERS / CC'S CALLS where the old layout does not settle it: numbers with thousands separators
 * ({@link PlayerLevelLines#amount}, as the stats sheet); a member's name and his health figures white; health rounded
 * half-up ({@link Math#round}); the date in {@link Locale#ENGLISH}.
 */
public final class Sidebar {

    private Sidebar() {}

    /** The client's limit on sidebar rows (READ, above). */
    public static final int MAX_LINES = 15;

    public static final ZoneId ZONE = ZoneId.of("America/New_York");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private static final String SQUARE = "■";
    private static final int BAR_SQUARES = 10;

    /** The colours the sidebar uses; the paper side maps each to Adventure's named colour of the same name. */
    public enum Colour { GOLD, GRAY, WHITE, AQUA, DARK_GRAY, LIGHT_PURPLE, GREEN, RED }

    /** One run of text in one colour. */
    public record Span(String text, Colour colour, boolean bold) {}

    /** One sidebar line: its spans, left to right. A blank line has none. */
    public record Line(List<Span> spans) {
        public Line {
            spans = List.copyOf(spans);
        }

        public String plain() {
            StringBuilder b = new StringBuilder();
            for (Span s : spans) b.append(s.text());
            return b.toString();
        }

        public boolean blank() {
            return plain().isEmpty();
        }
    }

    /** A party member as the sidebar shows him: name, leader, online, and OUR health and max (ignored when offline). */
    public record Member(String name, boolean leader, boolean online, double health, double max) {}

    /**
     * Everything the lines are a function of.
     *
     * @param lifetimeXp  his lifetime XP (the profile's), which buys his level
     * @param gearScore   his average gear score, as {@code GearScore.averageOf} computes it
     * @param vanillaXp   his vanilla XP total
     * @param party       his party's members in join order, or empty when he is in none
     */
    public record Input(Clock clock, long lifetimeXp, int gearScore, int vanillaXp, Optional<List<Member>> party) {}

    /** The title: the objective's display name. */
    public static final Span TITLE = new Span("Butterfly SMP ETS", Colour.GOLD, true);

    public static List<Line> lines(Input in) {
        List<Line> out = new ArrayList<>();
        out.add(line(new Span(LocalDate.now(in.clock().withZone(ZONE)).format(DATE), Colour.GRAY, false)));
        out.add(blankLine());
        out.add(line(new Span("Level", Colour.WHITE, true)));
        long xp = in.lifetimeXp();
        int level = PlayerLevel.effectiveLevel(xp);
        var toNext = PlayerLevel.xpToNextEffectiveLevel(xp);
        if (toNext.isEmpty()) {
            out.add(line(new Span("Lv: " + level + " ", Colour.AQUA, false), new Span("MAX", Colour.GOLD, true)));
        } else {
            long into = PlayerLevel.intoCurrentLevel(xp);
            long needed = into + toNext.getAsLong();
            out.add(line(new Span("Lv: " + level + " ", Colour.AQUA, false),
                    new Span(PlayerLevelLines.amount(into) + "/" + PlayerLevelLines.amount(needed), Colour.GRAY, false)));
            int filled = (int) Math.max(0, Math.min(BAR_SQUARES, BAR_SQUARES * into / needed));
            List<Span> bar = new ArrayList<>();
            if (filled > 0) bar.add(new Span(SQUARE.repeat(filled), Colour.AQUA, false));
            if (filled < BAR_SQUARES) bar.add(new Span(SQUARE.repeat(BAR_SQUARES - filled), Colour.DARK_GRAY, false));
            out.add(new Line(bar));
        }
        // C1 (BEN, 2026-12-12: "When I said coloring I meant the coloring of the score board. not the item tool tip. I want them
        // to match"): the item's Gear Score line's colours (GearLore.scoreLines), label GRAY and number AQUA. They were
        // LIGHT_PURPLE and WHITE until then.
        out.add(line(new Span("Gear Score: ", Colour.GRAY, false),
                new Span(String.valueOf(in.gearScore()), Colour.AQUA, false)));
        out.add(blankLine());
        out.add(line(new Span("Resources", Colour.WHITE, true)));
        out.add(line(new Span("XP: ", Colour.WHITE, false),
                new Span(PlayerLevelLines.amount(in.vanillaXp()), Colour.GREEN, false)));
        in.party().ifPresent(members -> {
            out.add(blankLine());
            out.add(line(new Span("Party", Colour.WHITE, true)));
            for (Member m : members) out.add(memberLine(m));
        });
        return fit(out);
    }

    private static Line memberLine(Member m) {
        List<Span> s = new ArrayList<>();
        s.add(m.leader() ? new Span("★ ", Colour.GOLD, false) : new Span("• ", Colour.GRAY, false));
        s.add(new Span(m.name(), Colour.WHITE, false));
        if (m.online()) {
            s.add(new Span(" ❤", Colour.RED, false));
            s.add(new Span(Math.round(m.health()) + "/" + Math.round(m.max()), Colour.WHITE, false));
        } else {
            s.add(new Span(" (offline)", Colour.DARK_GRAY, false));
        }
        return new Line(s);
    }

    /** CC'S CALL (above): drop blanks, last first, until the client shows every line. */
    static List<Line> fit(List<Line> lines) {
        List<Line> out = new ArrayList<>(lines);
        for (int i = out.size() - 1; i >= 0 && out.size() > MAX_LINES; i--) {
            if (out.get(i).blank()) out.remove(i);
        }
        return List.copyOf(out);
    }

    private static Line line(Span... spans) {
        return new Line(List.of(spans));
    }

    private static Line blankLine() {
        return new Line(List.of());
    }
}
