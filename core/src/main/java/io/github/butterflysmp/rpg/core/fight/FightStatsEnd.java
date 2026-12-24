package io.github.butterflysmp.rpg.core.fight;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * A FIGHT'S STATS AT ITS END (update 8, amendment 1, A1.1; 2026-12-23), pure so a test runs it: the tally is closed, the chat
 * message told, the log written. The message is told at most once and the log written once, whatever ends the fight next.
 */
public final class FightStatsEnd {

    private FightStatsEnd() {}

    /**
     * Ends {@code stats} on tick {@code t}; does nothing when they have already ended. The telling and the log are contained
     * APART: a throw from the telling is one warning and {@code told=0}, and the log is still written. Nothing is thrown.
     *
     * @param why  why the fight ended
     * @param tell sends the message's lines and returns how many players got them; null for an ending nobody is told of
     * @param log  writes one line to the log
     * @param warn writes one warning line
     */
    public static void end(FightStats stats, long t, String why, ToIntFunction<List<String>> tell, Consumer<String> log,
                           Consumer<String> warn) {
        if (stats.closed()) return;
        stats.close(t);
        int told = 0;
        try {
            if (tell != null) told = tell.applyAsInt(FightStatLines.message(stats.rows(), stats.ticks(t)));
        } catch (RuntimeException e) {
            warn.accept("FIGHT stats failed t=" + t + " end=" + why + " at=tell -- " + e);
        }
        try {
            for (String line : FightStatLines.log(stats.rows(), t, why, told, stats.ticks(t))) log.accept(line);
        } catch (RuntimeException e) {
            warn.accept("FIGHT stats failed t=" + t + " end=" + why + " at=log -- " + e);
        }
    }
}
