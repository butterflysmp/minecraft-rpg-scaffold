package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A fight's stats at its end, executed (amendment 1, A1.1): told at most once, logged exactly once, a throw contained. */
class FightStatsEndTest {

    private static final String ROW = "FIGHTSTATS t=40 end=win player=Ann damage=0.000 kills=0 deaths=0 revives=0";

    private final List<String> did = new ArrayList<>();
    private final List<String> warned = new ArrayList<>();

    private static FightStats ann() {
        FightStats s = new FightStats();
        s.entered(new UUID(0, 1), "Ann");
        return s;
    }

    private int tell(List<String> message) {
        for (String line : message) did.add("chat " + line);
        return 3;
    }

    @Test
    void aToldEndingSendsTheMessageThenWritesTheLog_andOnlyOnce() {
        FightStats s = ann();
        FightStatsEnd.end(s, 40, "win", this::tell, did::add, warned::add);
        FightStatsEnd.end(s, 240, "win", null, did::add, warned::add); // finish, later
        FightStatsEnd.end(s, 240, "win", this::tell, did::add, warned::add);
        assertEquals(List.of("chat Dragon Fight stats (time 0:02)", "chat Ann: 0 damage, 0 kills, 0 deaths, 0 revives", ROW,
                "FIGHTSTATS t=40 end=win rows=1 told=3 time=0:02"), did);
        assertEquals(List.of(), warned);
    }

    /** A1.1: the telling throws part way: the log is still written, told=0, one warning, nothing thrown, never retold. */
    @Test
    void anEndingWhoseTellingThrowsStillWritesItsLog() {
        FightStats s = ann();
        FightStatsEnd.end(s, 40, "win", m -> { throw new IllegalStateException("no chat"); }, did::add, warned::add);
        FightStatsEnd.end(s, 240, "win", this::tell, did::add, warned::add);
        assertEquals(List.of(ROW, "FIGHTSTATS t=40 end=win rows=1 told=0 time=0:02"), did);
        assertEquals(List.of("FIGHT stats failed t=40 end=win at=tell -- java.lang.IllegalStateException: no chat"), warned);
    }

    @Test
    void anUntoldEndingOnlyWritesTheLog() {
        FightStatsEnd.end(ann(), 40, "win", null, did::add, warned::add);
        assertEquals(List.of(ROW, "FIGHTSTATS t=40 end=win rows=1 told=0 time=0:02"), did);
    }

    /** The log throwing is contained too: the caller still has the rewards' return to schedule. */
    @Test
    void aLogThatThrowsIsContained() {
        FightStatsEnd.end(ann(), 40, "win", null, line -> { throw new IllegalStateException("no log"); }, warned::add);
        assertEquals(List.of("FIGHT stats failed t=40 end=win at=log -- java.lang.IllegalStateException: no log"), warned);
        assertTrue(did.isEmpty());
    }
}
