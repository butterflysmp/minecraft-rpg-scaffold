package io.github.butterflysmp.rpg.core.summon;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SUMMON COPIES (2026-12-20, the seat's C5): every {@code SUMMON} line that prints {@code weapon=} gained
 * {@code item=<the casting item's first 8 characters>} at its END, {@code item=-} when no item cast the summon. The trace
 * tests written before it pin each line whole, over summons no item cast; they now ask this, which pins the same line,
 * every older token where it was, followed by exactly {@code " item=-"}. The token's own rows are {@code SummonCopiesTest}'s.
 */
final class TraceLines {

    private TraceLines() {}

    /** The line as it read before summon copies, then {@code " item=-"}, and nothing else. */
    static void assertLineThenNoItem(String before, String actual) {
        assertEquals(before + " item=-", actual);
    }

    static void assertLineThenNoItem(String before, String actual, String message) {
        assertEquals(before + " item=-", actual, message);
    }
}
