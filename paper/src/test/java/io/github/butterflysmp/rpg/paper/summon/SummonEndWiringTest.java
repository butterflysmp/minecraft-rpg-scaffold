package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BEEHIVE'S AMENDMENT 1 (the seat, 2026-12-22), WIRED: A2 every step of a removal runs; A3 a hive whose step throws is
 * ended, and its start makes its task whatever the first lure does; A6 a hive's end reads its clock. The decisions are
 * core's ({@code SummonEnd}, {@code SummonHive.endCause}) and are tested there; this pins that the paper side calls them.
 */
class SummonEndWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon");

    private static List<String> lines(String file) throws IOException {
        return Files.readAllLines(MAIN.resolve(file), StandardCharsets.UTF_8).stream().map(String::trim).toList();
    }

    private static int once(List<String> s, String exact) {
        int found = -1;
        for (int i = 0; i < s.size(); i++) {
            if (s.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    /**
     * A2: discard is ONE list of steps run by {@code SummonEnd.runEach}, in the order it always had (the hive's look, the
     * stats, the train, the eject, the body), every failure logged, then the one removed line. The body's removal is the
     * last step, so nothing before it can stop it.
     */
    @Test
    void a2_everyStepOfARemovalRuns_theBodyLast() throws IOException {
        List<String> r = lines("SummonRemovals.java");
        int run = once(r, "List<SummonEnd.Failure> failed = SummonEnd.runEach(List.of(");
        int hive = once(r, "new SummonEnd.Step(\"hive\", () -> SummonHives.removed(ctx, s, body)),   // the Beehive (2026-12-22): a hive's look goes with it, every cause");
        int stats = once(r, "new SummonEnd.Step(\"stats\", () -> ctx.stats().clear(s.body())),");
        int body = once(r, "new SummonEnd.Step(\"body\", () -> { if (body != null && body.isValid()) body.remove(); })));");
        int log = once(r, "for (SummonEnd.Failure f : failed) ctx.log().warning(SummonEnd.failureLine(s.body(), why, f));");
        int removed = once(r, "ctx.log().info(SummonTrace.removed(s, at, why));");
        assertTrue(run < hive && hive < stats && stats < body && body < log && log < removed);
        assertEquals("new SummonEnd.Step(\"train\", () -> SummonTrains.removed(ctx, s, why, Bukkit.getCurrentTick())),   // A1: its running train ends here, once, before the eject",
                r.get(stats + 1));
        assertEquals("new SummonEnd.Step(\"eject\", () -> { if (body != null) SummonRides.eject(ctx, body, SummonRide.of(why), s.weaponId()); }),   // R12: him off first, in this tick",
                r.get(stats + 2));
        assertEquals(body, stats + 3, "the body directly after the eject (R12)");
    }

    /** A6: the cause a removal logs and passes on is the hive's end cause, read once from the hive's clock. */
    @Test
    void a6_aRemovalReadsTheHivesClock() throws IOException {
        List<String> r = lines("SummonRemovals.java");
        int why = once(r, "SummonRemoval why = SummonHives.endCause(ctx, s, cause, Bukkit.getCurrentTick());   // A6: a hive replaced after its time ended by time");
        int run = once(r, "List<SummonEnd.Failure> failed = SummonEnd.runEach(List.of(");
        assertTrue(why < run);
        List<String> h = lines("SummonHives.java");
        once(h, "return ctx.summons().takeHiveClock(s.body())");
        once(h, ".map(c -> SummonHive.endCause(cause, now - c.cast(), c.lifeTicks())).orElse(cause);");
    }

    /**
     * A3: the hive's start clocks it and makes its task BEFORE the first lure, which runs as a guarded step; the task's
     * step is guarded, and a throw ends the hive through the ordinary removal (BACKSTOP) with one warning.
     */
    @Test
    void a3_aHiveWhoseStepThrowsIsEnded_andItsStartAlwaysMakesItsTask() throws IOException {
        List<String> h = lines("SummonHives.java");
        // RESTATED 2026-12-22 (u7/bf-swarm): the clock carries the life AS CAST, Swarm's seconds included, so a recast
        // on or after a Swarm hive's own last tick is its expiry (the 720 column of SummonHiveEndTest).
        int clock = once(h, "ctx.summons().clockHive(id, cast, life);   // A6: its clock, for its end (S1: its life as cast, with Swarm)");
        int task = once(h, "RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, \"summon-hive\", SummonEnd.guarded(() -> {");
        int guard = once(h, "}, e -> stepFailed(ctx, id, e)), () -> removeLook(body.getWorld(), at, id));");
        int lure = once(h, "for (SummonEnd.Failure f : SummonEnd.runEach(List.of(new SummonEnd.Step(\"first-lure\", () -> lure(ctx, summon, hive, body, refused, cast))))) {");
        assertTrue(clock < task && task < guard && guard < lure);
        int failed = once(h, "private static void stepFailed(AdapterContext ctx, UUID id, RuntimeException e) {");
        assertEquals("ctx.log().warning(SummonEnd.stepFailedLine(id, e));", h.get(failed + 1));
        assertEquals("SummonRemovals.remove(ctx, id, SummonRemoval.BACKSTOP);", h.get(failed + 2));
    }
}
