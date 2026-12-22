package io.github.butterflysmp.rpg.core.summon;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * EVERY STEP OF A SUMMON'S END RUNS (the seat's Beehive amendment 1, A2 and A3, 2026-12-22), in Levitate's form
 * ({@code Decoys.runEach}: "every step of an end runs"). A removal is a list of named steps; a step that throws does not
 * stop the next, so the body is removed even if a step before it failed, and EVERY failure is handed back for the caller
 * to log once each (Levitate's reports the first alone; a summon's end reports them all).
 */
public final class SummonEnd {

    private SummonEnd() {}

    /** One named step of an end. */
    public record Step(String name, Runnable run) {}

    /** A step that threw, and what it threw. */
    public record Failure(String step, RuntimeException error) {}

    /** A2: run every step in order, whatever any of them throws. Every failure, in order; empty when none threw. */
    public static List<Failure> runEach(List<Step> steps) {
        List<Failure> failed = new ArrayList<>();
        for (Step s : steps) {
            try {
                s.run().run();
            } catch (RuntimeException e) {
                failed.add(new Failure(s.name(), e));
            }
        }
        return List.copyOf(failed);
    }

    /** A2: the one warning line of one failed step. */
    public static String failureLine(UUID body, SummonRemoval cause, Failure f) {
        return "SUMMON end-failed body=" + body + " cause=" + cause.token() + " step=" + f.step() + " error=" + f.error();
    }

    /** A3: the one warning of a hive whose repeating step threw; the hive is then ended (BACKSTOP). */
    public static String stepFailedLine(UUID body, RuntimeException e) {
        return "SUMMON step-failed body=" + body + " error=" + e;
    }

    /** A3: the one warning of a step of a hive's START that threw; the hive still stands, clocked, with its task. */
    public static String startFailedLine(UUID body, Failure f) {
        return "SUMMON start-failed body=" + body + " step=" + f.step() + " error=" + f.error();
    }

    /**
     * A3: a repeating step that, when it throws, hands what it threw to {@code onThrow} ONCE and stops (false), so its
     * owner can end what the step kept alive. Otherwise it passes the step's own answer through. ({@code BooleanSupplier}
     * is plain Java's "no arguments, returns a boolean".)
     */
    public static BooleanSupplier guarded(BooleanSupplier step, Consumer<RuntimeException> onThrow) {
        return () -> {
            try {
                return step.getAsBoolean();
            } catch (RuntimeException e) {
                onThrow.accept(e);
                return false;
            }
        };
    }
}
