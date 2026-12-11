package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S2, S3, S4 and S6 (the seat's brief, 2026-12-11): THE TIMER. One repeating task per online player on his own entity
 * scheduler, every 1200 ticks, the first 1200 after his join, ended by his quit; each run calls the server's save of
 * his data and inventory and our flush, in the same run; a failure is logged once at WARNING and the timer carries on;
 * while a selftest run is in progress the timer does nothing.
 *
 * <p>The entity scheduler is stood in for by a CLOCK (a task lands {@code delay} ticks in the future and fires only when
 * the clock passes it), {@code FakeTickTarget}'s shape, which is package-private to {@code adapter}.
 */
class ProfileAutosaveTest {

    private static final UUID HIM = new UUID(0, 0xa5);
    private static final UUID OTHER = new UUID(0, 0xa6);

    /** A clock: a scheduled run lands {@code delay} ticks ahead and fires only when the clock passes it. */
    private static final class Clock implements RepeatingTaskTarget {
        private record Due(long at, long seq, Runnable run) {}
        private final PriorityQueue<Due> queue = new PriorityQueue<>(Comparator.comparingLong(Due::at).thenComparingLong(Due::seq));
        final List<Integer> delays = new ArrayList<>();
        long now;
        long seq;
        boolean online = true;

        @Override public boolean isActive() { return online; }
        @Override public void scheduleTick(int delayTicks, Runnable run) {
            delays.add(delayTicks);
            queue.add(new Due(now + delayTicks, seq++, run));
        }
        @Override public void loopFailed(String loopName, RuntimeException cause) {
            throw new AssertionError("the body must not throw out of the loop: " + loopName, cause);
        }
        void advance(int ticks) {
            long to = now + ticks;
            while (!queue.isEmpty() && queue.peek().at() <= to) {
                Due d = queue.poll();
                now = d.at();
                d.run().run();
            }
            now = to;
        }
        int pending() { return queue.size(); }
    }

    private final List<String> calls = new ArrayList<>();
    private final AtomicBoolean selftest = new AtomicBoolean(false);
    private final List<LogRecord> records = new ArrayList<>();

    private Logger capturing() {
        Logger log = Logger.getLogger("ProfileAutosaveTest." + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.ALL);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private ProfileAutosave autosave() {
        return new ProfileAutosave((id, name) -> {
            calls.add("flush " + name);
            return CompletableFuture.completedFuture(true);
        }, selftest::get, capturing());
    }

    /** S2: the first run 1200 ticks after his join, then every 1200; S3: the server's save and our flush, together. */
    @Test
    void theFirstRunIsTwelveHundredTicksAfterHisJoinAndEveryTwelveHundredAfter() {
        assertEquals(1200, ProfileAutosave.PERIOD_TICKS, "the seat's number");
        Clock clock = new Clock();
        autosave().start(HIM, "Ben", clock, () -> calls.add("server save Ben"));

        clock.advance(1199);
        assertEquals(List.of(), calls, "nothing before 1200");
        clock.advance(1);
        assertEquals(List.of("server save Ben", "flush Ben"), calls, "at 1200: both, in the same run");
        clock.advance(1200);
        assertEquals(4, calls.size(), "and again at 2400");
        assertTrue(clock.delays.stream().allMatch(d -> d == 1200), "every arm is 1200: " + clock.delays);
    }

    /** S2: his quit ends his timer, and only his. */
    @Test
    void hisQuitEndsHisTimerAndNoOneElses() {
        ProfileAutosave autosave = autosave();
        Clock his = new Clock();
        Clock other = new Clock();
        autosave.start(HIM, "Ben", his, () -> { });
        autosave.start(OTHER, "Friend", other, () -> { });
        assertEquals(2, autosave.running());

        autosave.stop(HIM);
        assertEquals(1, autosave.running(), "his handle is gone");
        his.advance(5000);
        other.advance(1200);
        assertEquals(List.of("flush Friend"), calls, "his timer ran nothing after his quit; his friend's ran");
    }

    /** A second start for one player replaces the first: never two timers for him. */
    @Test
    void aSecondStartReplacesTheFirst() {
        ProfileAutosave autosave = autosave();
        Clock first = new Clock();
        Clock second = new Clock();
        autosave.start(HIM, "Ben", first, () -> { });
        autosave.start(HIM, "Ben", second, () -> { });
        first.advance(1200);
        second.advance(1200);
        assertEquals(List.of("flush Ben"), calls, "one run, the second timer's");
        assertEquals(1, autosave.running());
    }

    /**
     * S6: WHILE A SELFTEST RUN IS IN PROGRESS THE TIMER DOES NOTHING: no server save and no flush, so a run's staged
     * state never reaches disk by the timer. It stays armed, and runs again once the run has ended.
     */
    @Test
    void duringASelftestRunTheTimerDoesNothing() {
        Clock clock = new Clock();
        autosave().start(HIM, "Ben", clock, () -> calls.add("server save Ben"));

        selftest.set(true);
        clock.advance(1200);
        assertEquals(List.of(), calls, "a run in progress: nothing written");
        assertEquals(1, clock.pending(), "still armed");

        selftest.set(false);
        clock.advance(1200);
        assertEquals(List.of("server save Ben", "flush Ben"), calls, "the run over: the next period writes");
        // Mutation: the timer running during a selftest -> the first assertion fails -> reddens.
    }

    /** S4: a run that throws is logged ONCE at WARNING with the player and the cause, and the timer carries on. */
    @Test
    void aRunThatThrowsIsLoggedOnceAndTheTimerCarriesOn() {
        RuntimeException cause = new IllegalStateException("boom");
        ProfileAutosave autosave = new ProfileAutosave((id, name) -> { throw cause; }, selftest::get, capturing());
        Clock clock = new Clock();
        autosave.start(HIM, "Ben", clock, () -> { });

        clock.advance(1200);
        List<LogRecord> warnings = records.stream().filter(r -> r.getLevel() == Level.WARNING).toList();
        assertEquals(1, warnings.size(), "once");
        assertTrue(warnings.getFirst().getMessage().contains("Ben") && warnings.getFirst().getMessage().contains(HIM.toString()),
                warnings.getFirst().getMessage());
        assertEquals(cause, warnings.getFirst().getThrown(), "with the cause");
        assertEquals(1, clock.pending(), "the timer carries on");
        clock.advance(1200);
        assertEquals(2, records.stream().filter(r -> r.getLevel() == Level.WARNING).count(), "and runs again");
    }

    /** S7 is STOPPED (no line is built): nothing at all is logged by a timer run that succeeds. */
    @Test
    void aSuccessfulRunLogsNothing() {
        Clock clock = new Clock();
        autosave().start(HIM, "Ben", clock, () -> { });
        clock.advance(2400);
        assertEquals(List.of(), records.stream().map(LogRecord::getMessage).toList());
    }
}
