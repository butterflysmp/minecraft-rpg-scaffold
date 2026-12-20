package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * R5 (Ben's regeneration bug, 2026-12-19): {@code RepeatingTask.step} reports an inactive target through
 * {@code stoppedInactive} just BEFORE it stops the loop, and only from that branch. The loop's stop is unchanged: it
 * stops at the same step, runs {@code onStop} once, and leaves nothing scheduled.
 */
class RepeatingTaskStoppedInactiveTest {

    /** The inactive branch reports once, by the loop's name, BEFORE onStop; and stops exactly as before. */
    @Test
    void anInactiveStepReportsOnceBeforeOnStopAndStopsAsBefore() {
        FakeTickTarget target = new FakeTickTarget();
        List<String> events = new ArrayList<>();
        int[] bodyRuns = {0};
        TaskHandle task = RepeatingTask.start(target, 20, "health-reconcile", () -> {
            bodyRuns[0]++;
            return true;
        }, () -> events.add("onStop after " + target.inactiveStops.size() + " report(s)"));

        target.advance(40);
        assertEquals(2, bodyRuns[0]);
        target.active = false;
        target.advance(20);

        assertEquals(List.of("health-reconcile"), target.inactiveStops, "one report, the loop's name");
        assertEquals(List.of("onStop after 1 report(s)"), events, "onStop ran once, after the report");
        assertEquals(2, bodyRuns[0], "the inactive step ran no body");
        assertFalse(task.isRunning());
        assertEquals(0, target.pending(), "nothing scheduled: stopped for good, as before");

        target.active = true;
        target.advance(100);
        assertEquals(2, bodyRuns[0], "an inactive stop is still final");
        assertEquals(1, target.inactiveStops.size());
    }

    /** A cancel, a body's own done, and a throw never report as inactive. */
    @Test
    void noOtherEndingReportsInactive() {
        FakeTickTarget cancelled = new FakeTickTarget();
        TaskHandle a = RepeatingTask.start(cancelled, 5, "a", () -> true, () -> { });
        cancelled.advance(5);
        a.cancel();
        cancelled.advance(20);

        FakeTickTarget done = new FakeTickTarget();
        RepeatingTask.start(done, 5, "b", () -> false, () -> { });
        done.advance(20);

        FakeTickTarget threw = new FakeTickTarget();
        RepeatingTask.start(threw, 5, "c", () -> { throw new IllegalStateException("boom"); }, () -> { });
        threw.advance(20);

        assertEquals(List.of(), cancelled.inactiveStops);
        assertEquals(List.of(), done.inactiveStops);
        assertEquals(List.of(), threw.inactiveStops);
        assertEquals(List.of("c"), threw.failures, "the throw went to loopFailed, as before");
    }

    /** A report that throws cannot wedge the loop: it still stops and runs onStop. */
    @Test
    void aReportThatThrowsStillStopsTheLoop() {
        FakeTickTarget inner = new FakeTickTarget();
        io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget throwing =
                new io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget() {
                    @Override public boolean isActive() { return inner.isActive(); }
                    @Override public void scheduleTick(int delayTicks, Runnable run) { inner.scheduleTick(delayTicks, run); }
                    @Override public void loopFailed(String loopName, RuntimeException cause) { }
                    @Override public void stoppedInactive(String loopName) { throw new IllegalStateException("report"); }
                };
        List<String> stops = new ArrayList<>();
        TaskHandle task = RepeatingTask.start(throwing, 5, "d", () -> true, () -> stops.add("stopped"));
        inner.active = false;
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> inner.advance(5));
        assertEquals("report", thrown.getMessage());
        assertEquals(List.of("stopped"), stops);
        assertFalse(task.isRunning(), "not wedged as running");
        assertEquals(0, inner.pending());
    }
}
