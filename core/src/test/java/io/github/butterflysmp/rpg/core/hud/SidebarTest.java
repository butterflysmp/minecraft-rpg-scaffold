package io.github.butterflysmp.rpg.core.hud;

import io.github.butterflysmp.rpg.core.hud.Sidebar.Colour;
import io.github.butterflysmp.rpg.core.hud.Sidebar.Line;
import io.github.butterflysmp.rpg.core.hud.Sidebar.Member;
import io.github.butterflysmp.rpg.core.hud.Sidebar.Span;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SIDEBAR'S LINES, ONE PURE FUNCTION (the seat's S1, 2026-12-02; Ben: "Copy the old repo. Minus the coins for now
 * obviously"). Every expected figure below is EXECUTED from {@link PlayerLevel}, never typed from a table.
 */
class SidebarTest {

    /** 2026-12-02 03:30 UTC is still Dec 1 in New York (UTC-5): the date line must read the ZONE, not UTC. */
    private static final Clock LATE_UTC = Clock.fixed(Instant.parse("2026-12-02T03:30:00Z"), ZoneOffset.UTC);
    private static final Clock NOON_UTC = Clock.fixed(Instant.parse("2026-12-02T17:00:00Z"), ZoneOffset.UTC);

    private static List<String> plain(List<Line> lines) {
        List<String> out = new ArrayList<>();
        for (Line l : lines) out.add(l.plain());
        return out;
    }

    /** Level 13, part-way in: a lifetime chosen so that into, needed and the bar are three different numbers. */
    private static long level13Plus(long into) {
        return PlayerLevel.totalForLevel(13) + into;
    }

    @Test
    void noPartyEveryLineInOrderAndNoCoinsAndNoPartySection() {
        long xp = level13Plus(1234);
        long into = PlayerLevel.intoCurrentLevel(xp);
        long needed = into + PlayerLevel.xpToNextEffectiveLevel(xp).getAsLong();
        int filled = (int) (10 * into / needed);
        List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, xp, 87, 6152, Optional.empty())));
        assertEquals(List.of(
                "Dec 2, 2026",
                "",
                "Level: 13",
                "■".repeat(10),
                String.format(java.util.Locale.ROOT, "%,d/%,d", into, needed),
                "Gear Score: 87",
                "",
                "Resources",
                "XP: 6,152"), lines);
        assertEquals(1234, into, "the staging: 1,234 into level 13");
        assertEquals(2770, needed, "level 13's rung, EXECUTED from PlayerLevel (index 13)");
        assertEquals(4, filled, "floor(10 x 1234 / 2770) = 4 (4.45): the bar is four filled of ten");
        assertTrue(lines.stream().noneMatch(s -> s.contains("Coins")));
        assertTrue(lines.stream().noneMatch(s -> s.equals("Party")));
    }

    @Test
    void theBarFillsFloorTenIntoOverNeededInAquaTheRestDarkGray() {
        long xp = level13Plus(1234);
        Line bar = Sidebar.lines(new Sidebar.Input(NOON_UTC, xp, 100, 0, Optional.empty())).get(3);
        assertEquals(List.of(new Span("■■■■", Colour.AQUA, false), new Span("■■■■■■", Colour.DARK_GRAY, false)),
                bar.spans());
        // Mutation: round instead of floor -> 1234/2770 x 10 = 4.45 rounds to 4 as well, so a second point bites it:
        Line nearly = Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(2700), 100, 0, Optional.empty())).get(3);
        assertEquals("■".repeat(9), nearly.spans().get(0).text(), "floor(10 x 2700 / 2770) = 9 (9.75), not round's 10");
    }

    @Test
    void theLevelLineIsAGrayLabelAndAnAquaNumber() {
        Line lv = Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 100, 0, Optional.empty())).get(2);
        assertEquals(List.of(new Span("Level: ", Colour.GRAY, false), new Span("13", Colour.AQUA, false)),
                lv.spans(), "Ben, 2026-12-17, item 2: the word gray, the number the gear score number's blue");
    }

    @Test
    void atTheActiveCapTheLevelLineSaysMaxAndThereIsNoBar() {
        long xp = PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP) + 5;
        List<Line> lines = Sidebar.lines(new Sidebar.Input(NOON_UTC, xp, 100, 0, Optional.empty()));
        assertEquals(List.of(new Span("Level: ", Colour.GRAY, false), new Span("" + PlayerLevel.ACTIVE_CAP, Colour.GOLD, false),
                new Span(" ", Colour.GOLD, false), new Span("MAX", Colour.GOLD, true)), lines.get(2).spans());
        assertEquals("Gear Score: 100", lines.get(3).plain(), "no bar line and no figures line at the cap");
        assertEquals(7, lines.size());
    }

    @Test
    void theDateIsNewYorksNotUtcs() {
        assertEquals("Dec 1, 2026",
                Sidebar.lines(new Sidebar.Input(LATE_UTC, 0, 0, 0, Optional.empty())).get(0).plain());
        assertEquals(Colour.GRAY, Sidebar.lines(new Sidebar.Input(LATE_UTC, 0, 0, 0, Optional.empty())).get(0)
                .spans().get(0).colour());
    }

    @Test
    void theTitleIsGoldAndBold() {
        assertEquals(new Span("Butterfly SMP ETS", Colour.GOLD, true), Sidebar.TITLE);
    }

    @Test
    void labelsAndColoursOfTheFixedLines() {
        List<Line> lines = Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152, Optional.empty()));
        assertEquals(List.of(new Span("1,234/2,770", Colour.GRAY, false)), lines.get(4).spans(), "item 3: gray, under the bar");
        assertEquals(List.of(new Span("Gear Score: ", Colour.GRAY, false), new Span("87", Colour.AQUA, false)),
                lines.get(5).spans(), "C1 (BEN, 2026-12-12: \"I want them to match\"): the item line's colours, label GRAY, number AQUA");
        assertEquals(List.of(new Span("Resources", Colour.WHITE, true)), lines.get(7).spans());
        assertEquals(List.of(new Span("XP: ", Colour.WHITE, false), new Span("6,152", Colour.GREEN, false)),
                lines.get(8).spans());
    }

    @Test
    void aPartyOfOneShowsHimAsLeaderWithOurHealthRounded() {
        List<Line> lines = Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152,
                Optional.of(List.of(new Member("Ben", true, true, 172.5, 300.4)))));
        assertEquals("", lines.get(9).plain());
        assertEquals(List.of(new Span("Party", Colour.WHITE, true)), lines.get(10).spans());
        // Math.round: 172.5 -> 173 (half up), 300.4 -> 300.
        assertEquals(List.of(new Span("★ ", Colour.GOLD, false), new Span("Ben", Colour.WHITE, false),
                new Span(" ❤", Colour.RED, false), new Span("173/300", Colour.WHITE, false)), lines.get(11).spans());
        assertEquals(12, lines.size());
    }

    @Test
    void membersInJoinOrderTheOthersDottedAndAnOfflineOneSaysSo() {
        List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152,
                Optional.of(List.of(new Member("Ann", false, true, 50, 100), new Member("Ben", true, true, 20, 100),
                        new Member("Cy", false, false, 99, 100))))));
        assertEquals(List.of("• Ann ❤50/100", "★ Ben ❤20/100", "• Cy (offline)"), lines.subList(11, 14));
        Line cy = Sidebar.lines(new Sidebar.Input(NOON_UTC, 0, 0, 0,
                Optional.of(List.of(new Member("Cy", false, false, 99, 100))))).get(11);
        assertEquals(List.of(new Span("• ", Colour.GRAY, false), new Span("Cy", Colour.WHITE, false),
                new Span(" (offline)", Colour.DARK_GRAY, false)), cy.spans());
    }

    /**
     * READ, the 26.1.2 client jar: {@code Gui.displayScoreboardSidebar} shows at most 15 scores ({@code Stream.limit(15)}).
     * A full party of six is 17 lines; CC'S CALL: blank lines go, LAST FIRST, until it fits, so no member is ever cut.
     */
    @Test
    void aFullPartyFitsFifteenByDroppingBlanksFromTheBottom() {
        List<Member> six = new ArrayList<>();
        for (int i = 0; i < 6; i++) six.add(new Member("P" + i, i == 0, true, 100, 100));
        List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152,
                Optional.of(six))));
        assertEquals(Sidebar.MAX_LINES, lines.size());
        assertEquals(15, Sidebar.MAX_LINES);
        assertEquals("• P5 ❤100/100", lines.get(14), "the last member is shown");
        assertEquals("", lines.get(1), "the first blank survives: only two had to go");
        assertEquals(1, lines.stream().filter(String::isEmpty).count());
        // Five members: 16 lines, so ONE blank goes (the last, before Party).
        List<String> five = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152,
                Optional.of(six.subList(0, 5)))));
        assertEquals(15, five.size());
        assertEquals(List.of("XP: 6,152", "Party"), five.subList(8, 10));
        assertEquals("", five.get(6), "the blank before Resources stays");
        // Four members fit as written.
        List<String> four = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152,
                Optional.of(six.subList(0, 4)))));
        assertEquals(15, four.size());
        assertEquals(3, four.stream().filter(String::isEmpty).count());
    }

    @Test
    void negativeOrZeroInputsDoNotThrow() {
        List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, -5, 0, 0, Optional.empty())));
        assertEquals("Level: 1", lines.get(2));
        assertEquals("0/1,000", lines.get(4));
        assertFalse(lines.isEmpty());
    }

    // ---- THE LEVEL SECTION, REDRAWN (BEN, 2026-12-17: items 1 to 5; the class javadoc quotes them)

    private static Span s(String text, Colour colour) {
        return new Span(text, colour, false);
    }

    private static Line l(Span... spans) {
        return new Line(List.of(spans));
    }

    private static final Line BLANK = new Line(List.of());
    private static final Line DATE = l(s("Dec 2, 2026", Colour.GRAY));
    private static final Line RESOURCES = l(new Span("Resources", Colour.WHITE, true));
    private static final Line XP_6152 = l(s("XP: ", Colour.WHITE), s("6,152", Colour.GREEN));

    private static Line gearScore(String n, Colour c) {
        return l(s("Gear Score: ", Colour.GRAY), s(n, c));
    }

    /** Level 13, 1,234 into 2,770: every line, every span, its colour and weight. */
    @Test
    void wholeSidebar_level13Partway() {
        assertEquals(List.of(
                DATE,
                BLANK,
                l(s("Level: ", Colour.GRAY), s("13", Colour.AQUA)),
                l(s("■■■■", Colour.AQUA), s("■■■■■■", Colour.DARK_GRAY)),
                l(s("1,234/2,770", Colour.GRAY)),
                gearScore("87", Colour.AQUA),
                BLANK,
                RESOURCES,
                XP_6152), Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152, Optional.empty())));
    }

    /** Level 13 with nothing into it: the bar is all dark gray, and the figures line still reads 0/2,770. */
    @Test
    void wholeSidebar_level13AtZeroInto() {
        assertEquals(List.of(
                DATE,
                BLANK,
                l(s("Level: ", Colour.GRAY), s("13", Colour.AQUA)),
                l(s("■■■■■■■■■■", Colour.DARK_GRAY)),
                l(s("0/2,770", Colour.GRAY)),
                gearScore("87", Colour.AQUA),
                BLANK,
                RESOURCES,
                XP_6152), Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(0), 87, 6152, Optional.empty())));
    }

    /** At the active cap: "Level: 50 MAX", the number gold and not bold (SEAT PLACEHOLDER), no bar, no figures. */
    @Test
    void wholeSidebar_atTheCap() {
        long xp = PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP) + 5;
        List<Line> lines = Sidebar.lines(new Sidebar.Input(NOON_UTC, xp, 87, 6152, Optional.empty()));
        assertEquals(List.of(
                DATE,
                BLANK,
                l(s("Level: ", Colour.GRAY), s("50", Colour.GOLD), s(" ", Colour.GOLD), new Span("MAX", Colour.GOLD, true)),
                gearScore("87", Colour.AQUA),
                BLANK,
                RESOURCES,
                XP_6152), lines);
        assertEquals(50, PlayerLevel.ACTIVE_CAP, "the staging: the cap is 50");
        assertEquals("Level: 50 MAX", lines.get(2).plain());
        assertTrue(lines.get(3).plain().startsWith("Gear Score: "), "the line after Level: 50 MAX is the Gear Score line");
    }

    /** Item 5: the number is GOLD exactly from GearScore.HARD_CAP up, AQUA below it; the label always GRAY. */
    @Test
    void theGearScoreNumberIsGoldAtTheHardCapAndAquaBelowIt() {
        int cap = io.github.butterflysmp.rpg.core.weapon.GearScore.HARD_CAP;
        assertEquals(500, cap, "the staging: the top of the score scale");
        assertEquals(gearScore("499", Colour.AQUA), gsLine(cap - 1));
        assertEquals(gearScore("400", Colour.AQUA), gsLine(400), "the drop ceiling (SOFT_CAP) is not the maximum");
        assertEquals(gearScore("500", Colour.GOLD), gsLine(cap));
        assertEquals(gearScore("501", Colour.GOLD), gsLine(cap + 1), "above it (an int allows it): still gold");
        // The shown number reaches it: five seats at the hard cap average to exactly the hard cap.
        int[] five = {cap, cap, cap, cap, cap};
        assertEquals(cap, io.github.butterflysmp.rpg.core.weapon.GearScore.averageOf(five));
        assertEquals(gearScore("500", Colour.GOLD),
                gsLine(io.github.butterflysmp.rpg.core.weapon.GearScore.averageOf(five)));
    }

    private static Line gsLine(int score) {
        return Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), score, 0, Optional.empty())).get(5);
    }

    /** Item 1: no line reads "Level" alone; item 3: the figures line sits between the bar and the Gear Score line. */
    @Test
    void noLevelHeaderAndTheFiguresLineSitsUnderTheBar() {
        for (long xp : new long[] {0, level13Plus(1234), PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP)}) {
            List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, xp, 87, 6152, Optional.empty())));
            assertTrue(lines.stream().noneMatch(t -> t.equals("Level")), "no header line: " + lines);
            assertTrue(lines.stream().noneMatch(t -> t.startsWith("Lv")), "no Lv: line: " + lines);
        }
        List<String> lines = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152, Optional.empty())));
        int bar = lines.indexOf("■".repeat(10));
        assertEquals("1,234/2,770", lines.get(bar + 1), "immediately after the bar");
        assertEquals("Gear Score: 87", lines.get(bar + 2), "immediately before the Gear Score line");
    }

    /**
     * S6, the worst case: a full party of six. Below the cap the level section is still three lines (17 before fit, as
     * before 2026-12-17), so two blanks go; at the cap it is one line (15, where it was 16), so nothing goes.
     */
    @Test
    void aFullPartyOfSix_belowTheCapDropsTwoBlanks_atTheCapNone() {
        List<Member> six = new ArrayList<>();
        for (int i = 0; i < 6; i++) six.add(new Member("P" + i, i == 0, true, 100, 100));
        List<String> below = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC, level13Plus(1234), 87, 6152, Optional.of(six))));
        assertEquals(15, below.size());
        assertEquals(1, below.stream().filter(String::isEmpty).count(), "3 blanks written, 2 dropped: 17 before fit");
        List<String> atCap = plain(Sidebar.lines(new Sidebar.Input(NOON_UTC,
                PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP), 87, 6152, Optional.of(six))));
        assertEquals(15, atCap.size());
        assertEquals(3, atCap.stream().filter(String::isEmpty).count(), "3 blanks written, none dropped: 15 before fit");
        assertEquals("• P5 ❤100/100", atCap.get(14), "the last member is shown");
    }
}
