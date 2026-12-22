package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.Answer;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.Choice;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.End;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.Ended;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R1 (the seat's Eye brief, 2026-12-21): THE PARTY READY CHECK, pure, on a tick clock this test moves. Ben: "Holder opens,
 * members can accept or opt out. There will be a 30 second timer to allow all players to have time to accept or opt out.
 * IF all party memebrs choose before the timer runs out, all party members that accept are pulled into the arena at the
 * same time."
 */
class ReadyCheckTest {

    private long now;
    private ReadyCheck check;

    private static final UUID HOLDER = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4),
            OUTSIDER = new UUID(0, 9);

    @BeforeEach
    void setUp() {
        now = 1000;
        check = new ReadyCheck(() -> now);
    }

    @Test
    void thirtySecondsIsSixHundredTicks() {
        assertEquals(600, ReadyCheck.DEADLINE_TICKS, "Ben: \"a 30 second timer\"");
    }

    @Test
    void oneCheckAtATime() {
        assertTrue(check.start(HOLDER, List.of(B, C)));
        assertFalse(check.start(B, List.of(HOLDER)), "one Rift at a time, so one check at a time");
        assertEquals(Optional.of(HOLDER), check.holder());
        assertTrue(check.abandon());
        assertFalse(check.abandon(), "nothing left to abandon");
        assertTrue(check.start(B, List.of(HOLDER)));
    }

    @Test
    void theHolderIsNeverAskedAndTheAskedKeepTheirOrder() {
        check.start(HOLDER, List.of(C, HOLDER, B, C));
        assertEquals(List.of(C, B), check.asked(), "the holder dropped, each once, in the order given");
        assertEquals(Answer.NOT_ASKED, check.choose(HOLDER, Choice.ACCEPT), "the holder counts as accepted already");
    }

    @Test
    void whenEveryoneHasChosenItEndsAndPullsTheHolderThenTheAcceptersInOrder() {
        check.start(HOLDER, List.of(B, C, D));
        assertEquals(Answer.RECORDED, check.choose(D, Choice.ACCEPT));
        assertEquals(Optional.empty(), check.poll(), "C and B have not chosen");
        assertEquals(Answer.RECORDED, check.choose(C, Choice.OPT_OUT));
        assertEquals(Answer.RECORDED, check.choose(B, Choice.ACCEPT));
        Ended e = check.poll().orElseThrow();
        assertEquals(End.ALL_CHOSEN, e.end());
        assertEquals(List.of(HOLDER, B, D), e.pulled(), "holder first, then the accepters in the party's order");
        assertEquals(List.of(C), e.optedOut());
        assertEquals(Optional.empty(), check.holder(), "the check is over");
        assertEquals(Optional.empty(), check.poll(), "it ends once");
    }

    @Test
    void aChoiceIsFinal() {
        check.start(HOLDER, List.of(B, C));
        assertEquals(Answer.RECORDED, check.choose(B, Choice.OPT_OUT));
        assertEquals(Answer.ALREADY_CHOSEN, check.choose(B, Choice.ACCEPT));
        assertEquals(Optional.of(Choice.OPT_OUT), check.choiceOf(B));
        assertEquals(Answer.NOT_ASKED, check.choose(OUTSIDER, Choice.ACCEPT), "a member who joined later is not asked");
    }

    @Test
    void atTheDeadlineItTimesOutAndNoChoiceIsAnOptOut() {
        check.start(HOLDER, List.of(B, C));
        check.choose(C, Choice.ACCEPT);
        now = 1000 + 599;
        assertEquals(Optional.empty(), check.poll(), "one tick before the deadline");
        assertEquals(1, check.ticksLeft());
        now = 1000 + 600;
        Ended e = check.poll().orElseThrow();
        assertEquals(End.TIMED_OUT, e.end());
        assertEquals(List.of(HOLDER, C), e.pulled());
        assertEquals(List.of(B), e.optedOut(), "no choice by the deadline is an opt out");
        assertEquals(Answer.NO_CHECK, check.choose(B, Choice.ACCEPT), "too late");
    }

    @Test
    void nobodyToAskEndsAtOnceWithTheHolderAlone() {
        check.start(HOLDER, List.of());
        Ended e = check.poll().orElseThrow();
        assertEquals(End.ALL_CHOSEN, e.end());
        assertEquals(List.of(HOLDER), e.pulled());
        assertEquals(List.of(), e.optedOut());
    }

    @Test
    void theSecondsShownRoundUp() {
        check.start(HOLDER, List.of(B));
        assertEquals(30, check.secondsLeft());
        now += 1;
        assertEquals(30, check.secondsLeft(), "599 ticks left still reads 30");
        now += 579;
        assertEquals(1, check.secondsLeft(), "20 ticks left reads 1");
        now += 19;
        assertEquals(1, check.secondsLeft(), "1 tick left reads 1");
        now += 1;
        assertEquals(0, check.secondsLeft());
    }

    @Test
    void abandoningPullsNobody() {
        check.start(HOLDER, List.of(B));
        check.choose(B, Choice.ACCEPT);
        assertTrue(check.abandon());
        assertEquals(Optional.empty(), check.poll(), "an abandoned check never ends with a pull");
    }
}
