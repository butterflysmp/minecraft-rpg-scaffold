package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE END OF A SUMMON RUNS EVERY STEP (the seat's Beehive amendment 1, A2 and A3, 2026-12-22), in Levitate's form
 * ({@code Decoys.runEach}, "every step of an end runs"). Executed: steps that throw, in every position, over three steps.
 */
class SummonEndTest {

    private static List<SummonEnd.Step> three(List<String> ran, boolean[] throwsAt) {
        List<SummonEnd.Step> steps = new ArrayList<>();
        String[] names = {"hive", "stats", "body"};
        for (int i = 0; i < 3; i++) {
            String name = names[i];
            boolean boom = throwsAt[i];
            steps.add(new SummonEnd.Step(name, () -> {
                ran.add(name);
                if (boom) throw new IllegalStateException(name + " broke");
            }));
        }
        return steps;
    }

    /** A2: every one of the eight throw patterns: all three steps run, in order, and each throw is one failure, in order. */
    @Test
    void everyStepRuns_andEveryFailureIsReported_overEveryThrowPattern() {
        for (int mask = 0; mask < 8; mask++) {
            boolean[] at = {(mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0};
            List<String> ran = new ArrayList<>();
            List<SummonEnd.Failure> failed = SummonEnd.runEach(three(ran, at));
            assertEquals(List.of("hive", "stats", "body"), ran, "mask " + mask);
            List<String> want = new ArrayList<>();
            if (at[0]) want.add("hive");
            if (at[1]) want.add("stats");
            if (at[2]) want.add("body");
            assertEquals(want, failed.stream().map(SummonEnd.Failure::step).toList(), "mask " + mask);
            for (SummonEnd.Failure f : failed) assertEquals(f.step() + " broke", f.error().getMessage());
        }
    }

    /** A2: the warning line names the body, the cause, the step and the error. */
    @Test
    void theFailureLine() {
        UUID body = new UUID(0, 7);
        assertEquals("SUMMON end-failed body=00000000-0000-0000-0000-000000000007 cause=expired step=hive"
                        + " error=java.lang.IllegalStateException: hive broke",
                SummonEnd.failureLine(body, SummonRemoval.EXPIRED,
                        new SummonEnd.Failure("hive", new IllegalStateException("hive broke"))));
        assertEquals("SUMMON step-failed body=00000000-0000-0000-0000-000000000007 error=java.lang.IllegalStateException: x",
                SummonEnd.stepFailedLine(body, new IllegalStateException("x")));
        assertEquals("SUMMON start-failed body=00000000-0000-0000-0000-000000000007 step=first-lure"
                        + " error=java.lang.IllegalStateException: y",
                SummonEnd.startFailedLine(body, new SummonEnd.Failure("first-lure", new IllegalStateException("y"))));
    }

    /**
     * A3: a guarded repeating step. One that returns true or false passes it through and never calls the handler; one
     * that throws calls the handler ONCE with what it threw, and stops (false).
     */
    @Test
    void aGuardedStepThatThrows_isHandledOnce_andStops() {
        List<RuntimeException> handled = new ArrayList<>();
        assertTrue(SummonEnd.guarded(() -> true, handled::add).getAsBoolean());
        assertFalse(SummonEnd.guarded(() -> false, handled::add).getAsBoolean());
        assertEquals(List.of(), handled);
        RuntimeException boom = new IllegalStateException("step broke");
        assertFalse(SummonEnd.guarded(() -> { throw boom; }, handled::add).getAsBoolean());
        assertEquals(List.of(boom), handled);
    }
}
