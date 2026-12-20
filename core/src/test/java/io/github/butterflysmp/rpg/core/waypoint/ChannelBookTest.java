package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.ChannelBook.Step;
import io.github.butterflysmp.rpg.core.waypoint.ChannelBook.Why;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CHANNEL (the seat's W3, 2026-12-03; Ben: "6. yes", the old game's stand still 15 s). Pure: the clock is a tick
 * counter this test moves, and where he stands is what each step is told.
 */
class ChannelBookTest {

    private long now;
    private ChannelBook channels;

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2);
    private static final ChannelBook.At START = new ChannelBook.At("world", 10.0, 64.0, 10.0);

    @BeforeEach
    void setUp() {
        now = 500;
        channels = new ChannelBook(() -> now);
    }

    private Step step(UUID p, ChannelBook.At at) {
        return channels.step(p, at, true, true);
    }

    @Test
    void benNumbersAndTheSeatPlaceholder() {
        assertEquals(300, ChannelBook.CHANNEL_TICKS, "the old game's 15 s, Ben: \"6. yes\"");
        assertEquals(0.5, ChannelBook.MOVE_LIMIT_BLOCKS, "SEAT PLACEHOLDER");
    }

    @Test
    void itCompletesOnTick300AndNotBefore() {
        channels.start(A, 7, START);
        for (now = 501; now < 800; now++) {
            assertInstanceOf(Step.Continue.class, step(A, START), "tick " + now);
        }
        assertEquals(new Step.Complete(7), step(A, START));
        assertTrue(channels.of(A).isEmpty(), "a completed channel is over");
        assertEquals(Step.NONE, step(A, START));
    }

    @Test
    void theCountdownIsAnnouncedOnceASecond_14Down_to_1() {
        channels.start(A, 7, START);
        List<Integer> said = new ArrayList<>();
        for (now = 501; now < 800; now++) {
            Step.Continue c = (Step.Continue) step(A, START);
            if (c.announce()) said.add(c.secondsLeft());
        }
        assertEquals(List.of(14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1), said);
    }

    @Test
    void aStepOnTheStartTickSaysNothing_theStartsOwnLineIsSaid() {
        channels.start(A, 7, START);
        assertEquals(new Step.Continue(15, false), step(A, START),
                "the tick loop may step a channel started earlier in the same tick");
    }

    @Test
    void turningHisHeadIsNotMoving_andHalfABlockExactlyIsNotPast() {
        channels.start(A, 7, START);
        now++;
        assertInstanceOf(Step.Continue.class, step(A, new ChannelBook.At("world", 10.5, 64.0, 10.0)),
                "0.5 blocks is not MORE than 0.5");
    }

    @Test
    void movingPastHalfABlockCancels_eachAxis() {
        for (double[] d : new double[][]{{0.51, 0, 0}, {0, 0.51, 0}, {0, 0, -0.51}, {0.3, 0.3, 0.3}}) {
            channels.start(A, 7, START);
            now++;
            Step s = step(A, new ChannelBook.At("world", 10 + d[0], 64 + d[1], 10 + d[2]));
            assertEquals(new Step.Cancelled(Why.MOVED, 7), s, java.util.Arrays.toString(d));
            assertTrue(channels.of(A).isEmpty());
        }
    }

    @Test
    void anotherWorldIsMoving() {
        channels.start(A, 7, START);
        now++;
        assertEquals(new Step.Cancelled(Why.MOVED, 7), step(A, new ChannelBook.At("world_nether", 10, 64, 10)));
    }

    @Test
    void theWaypointGoingAndNoLongerBeingAllowedCancel_goneFirst() {
        channels.start(A, 7, START);
        now++;
        assertEquals(new Step.Cancelled(Why.GONE, 7), channels.step(A, START, false, false));
        channels.start(A, 7, START);
        now++;
        assertEquals(new Step.Cancelled(Why.NOT_ALLOWED, 7), channels.step(A, START, true, false));
    }

    @Test
    void damageDeathAndQuitCancelFromOutside() {
        for (Why why : new Why[]{Why.DAMAGED, Why.DIED, Why.QUIT}) {
            channels.start(A, 7, START);
            assertEquals(Optional.of(7L), channels.cancel(A).map(ChannelBook.Channel::waypoint), why.name());
            assertTrue(channels.of(A).isEmpty());
        }
        assertEquals(Optional.empty(), channels.cancel(A), "nothing to cancel");
    }

    @Test
    void oneChannelPerPlayer_startingAnotherReplacesIt() {
        channels.start(A, 7, START);
        now += 100;
        Optional<ChannelBook.Channel> replaced = channels.start(A, 9, START);
        assertEquals(Optional.of(7L), replaced.map(ChannelBook.Channel::waypoint));
        for (int i = 0; i < 299; i++) {
            now++;
            assertInstanceOf(Step.Continue.class, step(A, START), "the new channel's own 300 ticks");
        }
        now++;
        assertEquals(new Step.Complete(9), step(A, START));
    }

    // ---- HIS BED (Ben, 2026-12-19: "Same 15 seconds"): an ordinary channel under a reserved id

    @Test
    void theBedsIdIsNegative_soNoWaypointCanHaveIt() {
        assertEquals(-1L, ChannelBook.BED);
        assertTrue(ChannelBook.BED <= 0, "WaypointBook issues ids from 1 upward");
    }

    @Test
    void aBedChannelCompletesOnTick300AndNotBefore_countingDownAsAPylons() {
        channels.start(A, ChannelBook.BED, START);
        List<Integer> said = new ArrayList<>();
        for (now = 501; now < 800; now++) {
            Step s = step(A, START);
            assertInstanceOf(Step.Continue.class, s, "tick " + now);
            if (((Step.Continue) s).announce()) said.add(((Step.Continue) s).secondsLeft());
        }
        assertEquals(List.of(14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1), said);
        assertEquals(new Step.Complete(ChannelBook.BED), step(A, START));
        assertTrue(channels.of(A).isEmpty());
    }

    @Test
    void aBedChannelIsCancelledByMovingAndFromOutside_asAPylons() {
        channels.start(A, ChannelBook.BED, START);
        now++;
        assertEquals(new Step.Cancelled(Why.MOVED, ChannelBook.BED),
                step(A, new ChannelBook.At("world", 10.51, 64.0, 10.0)));
        channels.start(A, ChannelBook.BED, START);
        assertEquals(Optional.of(ChannelBook.BED), channels.cancel(A).map(ChannelBook.Channel::waypoint));
    }

    @Test
    void twoPlayersChannelApart() {
        channels.start(A, 7, START);
        now += 10;
        channels.start(B, 7, START);
        now++;
        assertEquals(new Step.Cancelled(Why.MOVED, 7), step(A, new ChannelBook.At("world", 20, 64, 10)));
        assertInstanceOf(Step.Continue.class, step(B, START));
    }
}
