package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the Dragon Fight's stats say (update 8, 2026-12-23; the seat's S6 to S8): every character of the chat message and
 * of the log lines. Each is run under a comma-decimal default locale too, to prove {@code Locale.ROOT}.
 */
class FightStatLinesTest {

    private static FightStats.Row row(int n, String name, double damage, int kills, int deaths, int revives) {
        return new FightStats.Row(new UUID(0, n), name, damage, kills, deaths, revives);
    }

    private static void underGermany(Runnable r) {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            r.run();
        } finally {
            Locale.setDefault(before);
        }
    }

    /** S6: whole seconds rounded down, minutes that keep counting. */
    @Test
    void theFightsTimeIsMinutesAndSeconds() {
        assertEquals("0:00", FightStatLines.time(0));
        assertEquals("0:00", FightStatLines.time(19));
        assertEquals("0:01", FightStatLines.time(20));
        assertEquals("0:59", FightStatLines.time(1199));
        assertEquals("1:00", FightStatLines.time(1200));
        assertEquals("60:00", FightStatLines.time(72000));
        assertEquals("75:03", FightStatLines.time((75 * 60 + 3) * 20));
        assertEquals("6:42", FightStatLines.time((6 * 60 + 42) * 20 + 19));
    }

    /** S7: the whole message, the commas, the rounding, one and many. */
    @Test
    void theMessageIsPinnedWhole() {
        underGermany(() -> assertEquals(List.of(
                        "Dragon Fight stats (time 6:42)",
                        "Ann: 12,340 damage, 14 kills, 1 death, 2 revives",
                        "Bob: 1,000 damage, 1 kill, 0 deaths, 1 revive",
                        "Cat: 0 damage, 0 kills, 3 deaths, 0 revives"),
                FightStatLines.message(List.of(
                        row(1, "Ann", 12339.5, 14, 1, 2),
                        row(2, "Bob", 1000.49, 1, 0, 1),
                        row(3, "Cat", 0.0, 0, 3, 0)), 8040)));
    }

    /** S7: highest damage first, by the damage itself and not its rounding; equal damage keeps entry order. */
    @Test
    void theRowsAreOrderedByDamageAndEqualDamageKeepsEntryOrder() {
        assertEquals(List.of(
                        "Dragon Fight stats (time 0:00)",
                        "High: 10 damage, 0 kills, 0 deaths, 0 revives",
                        "Low: 10 damage, 0 kills, 0 deaths, 0 revives",
                        "First: 5 damage, 0 kills, 0 deaths, 0 revives",
                        "Second: 5 damage, 0 kills, 0 deaths, 0 revives"),
                FightStatLines.message(List.of(row(1, "First", 5.0, 0, 0, 0), row(2, "Low", 9.9, 0, 0, 0),
                        row(3, "Second", 5.0, 0, 0, 0), row(4, "High", 10.1, 0, 0, 0)), 0));
    }

    /** S7: a fight with nobody in it still says its header. */
    @Test
    void noRowsIsTheHeaderAlone() {
        assertEquals(List.of("Dragon Fight stats (time 0:01)"), FightStatLines.message(List.of(), 20));
    }

    /** S8: one line per row, in entry order, then the summary. */
    @Test
    void theLogLinesArePinnedWhole() {
        underGermany(() -> assertEquals(List.of(
                        "FIGHTSTATS t=8060 end=win player=Bob damage=1000.490 kills=1 deaths=0 revives=1",
                        "FIGHTSTATS t=8060 end=win player=Ann damage=12339.500 kills=14 deaths=1 revives=2",
                        "FIGHTSTATS t=8060 end=win rows=2 told=2 time=6:42"),
                FightStatLines.log(List.of(row(2, "Bob", 1000.49, 1, 0, 1), row(1, "Ann", 12339.5, 14, 1, 2)),
                        8060, "win", 2, 8040)));
        assertEquals(List.of("FIGHTSTATS t=5 end=command rows=0 told=0 time=0:00"),
                FightStatLines.log(List.of(), 5, "command", 0, 5));
    }
}
