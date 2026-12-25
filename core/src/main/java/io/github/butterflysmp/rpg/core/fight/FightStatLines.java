package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * WHAT A DRAGON FIGHT'S STATS SAY (update 8, 2026-12-23): the chat message its players get when it is won or lost, and the
 * log lines every ending writes. Pure, so {@code FightStatLinesTest} pins every character; formatted with
 * {@link Locale#ROOT}.
 */
public final class FightStatLines {

    private static final int TICKS_PER_SECOND = 20;

    private FightStatLines() {}

    /** {@code m:ss}, whole seconds rounded down; an hour or more keeps counting minutes ({@code 75:03}). */
    public static String time(long ticks) {
        long seconds = ticks / TICKS_PER_SECOND;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * THE CHAT MESSAGE: a header, then one line per row, highest damage first; equal damage keeps entry order (the sort is
     * stable). SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN: the wording, the order, the rounding to whole damage.
     */
    public static List<String> message(List<FightStats.Row> rows, long ticks) {
        List<FightStats.Row> ordered = new ArrayList<>(rows);
        ordered.sort(Comparator.comparingDouble(FightStats.Row::damage).reversed());
        List<String> out = new ArrayList<>();
        out.add("Dragon Fight stats (time " + time(ticks) + ")");
        for (FightStats.Row r : ordered) {
            out.add(String.format(Locale.ROOT, "%s: %,d damage, %s, %s, %s", r.name(), Math.round(r.damage()),
                    count(r.kills(), "kill"), count(r.deaths(), "death"), count(r.revives(), "revive")));
        }
        return List.copyOf(out);
    }

    /**
     * THE LOG: one {@code FIGHTSTATS} line per row, in entry order, then the summary.
     *
     * @param t     the fight's tick the lines are written on
     * @param end   why it ended ({@code win}, {@code all-down-FAILED}, ...), or {@code command}
     * @param told  how many players were sent the chat message, 0 when none
     * @param ticks how long the fight lasted
     */
    public static List<String> log(List<FightStats.Row> rows, long t, String end, int told, long ticks) {
        List<String> out = new ArrayList<>();
        for (FightStats.Row r : rows) {
            out.add(String.format(Locale.ROOT, "FIGHTSTATS t=%d end=%s player=%s damage=%.3f kills=%d deaths=%d revives=%d",
                    t, end, r.name(), r.damage(), r.kills(), r.deaths(), r.revives()));
        }
        out.add(String.format(Locale.ROOT, "FIGHTSTATS t=%d end=%s rows=%d told=%d time=%s", t, end, rows.size(), told,
                time(ticks)));
        return List.copyOf(out);
    }

    /** {@code 1 kill}, else {@code 0 kills}, {@code 2 kills}. */
    private static String count(int n, String one) {
        return n + " " + one + (n == 1 ? "" : "s");
    }
}
