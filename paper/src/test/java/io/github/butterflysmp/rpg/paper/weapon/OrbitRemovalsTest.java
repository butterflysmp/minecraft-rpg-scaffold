package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.OrbitRuns;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INFERNO'S ENDS (the seat's I9, 2026-12-22). Each end that is not the engine's own takes the run out and does the four
 * acts (the pending link cancelled, the eight bodies removed, his bar hidden, the line with its cause), recorded here by
 * a sink; and each cause is wired where its event arrives, read from the source as the pulses' removals are.
 */
class OrbitRemovalsTest {

    private record Act(String kind, String what) {}

    private static final class Recording implements OrbitRemovals.Sink {
        final List<Act> acts = new ArrayList<>();
        @Override public void cancel(long pendingHandle) { acts.add(new Act("cancel", Long.toString(pendingHandle))); }
        @Override public void removeBody(UUID body) { acts.add(new Act("remove", body.toString())); }
        @Override public void hideBar(UUID who) { acts.add(new Act("hide", who.toString())); }
        @Override public void line(OrbitRuns.Ended ended, String cause) { acts.add(new Act("line", cause + " t=" + ended.tick())); }
    }

    private static List<UUID> eight() {
        List<UUID> out = new ArrayList<>();
        for (int i = 0; i < 8; i++) out.add(UUID.randomUUID());
        return out;
    }

    /** Every cause the events name: death, quit, world_change, selftest; and the disable's stop. */
    @Test
    void everyEndCancelsTheLinkRemovesTheEightBodiesHidesTheBarAndSaysWhy() {
        for (String cause : List.of("death", "quit", "world_change", "selftest")) {
            var runs = new OrbitRuns();
            UUID him = UUID.randomUUID();
            var run = runs.start(him, "INFERNO").run();
            List<UUID> bodies = eight();
            runs.bodies(run, bodies);
            runs.ticked(run, 57);
            runs.pending(run, 4242);
            var sink = new Recording();

            assertTrue(OrbitRemovals.end(runs, him, cause, sink), cause);

            List<Act> expected = new ArrayList<>();
            expected.add(new Act("cancel", "4242"));
            for (UUID b : bodies) expected.add(new Act("remove", b.toString()));
            expected.add(new Act("hide", him.toString()));
            expected.add(new Act("line", cause + " t=57"));
            assertEquals(expected, sink.acts, cause);
            assertEquals(0, runs.size(), cause + ": the run is gone");
            assertFalse(runs.ownsBody(bodies.get(0)), cause + ": its bodies are owned by nothing now");
            assertFalse(OrbitRemovals.end(runs, him, cause, new Recording()), cause + ": a second end finds nothing");
        }
    }

    @Test
    void theDisableEndsEveryRingWithCauseStop() {
        var runs = new OrbitRuns();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        runs.bodies(runs.start(a, "INFERNO").run(), eight());
        runs.bodies(runs.start(b, "INFERNO").run(), eight());
        var sink = new Recording();
        OrbitRemovals.endAll(runs, sink);
        assertEquals(0, runs.size());
        assertEquals(16, sink.acts.stream().filter(x -> x.kind().equals("remove")).count());
        assertEquals(2, sink.acts.stream().filter(x -> x.kind().equals("hide")).count());
        assertEquals(List.of("stop t=0", "stop t=0"),
                sink.acts.stream().filter(x -> x.kind().equals("line")).map(Act::what).toList());
        assertEquals(0, sink.acts.stream().filter(x -> x.kind().equals("cancel")).count(), "no link was pending");
    }

    /** Nobody's ring: nothing at all is done. */
    @Test
    void aPlayerWithNoRingIsLeftAlone() {
        var sink = new Recording();
        assertFalse(OrbitRemovals.end(new OrbitRuns(), UUID.randomUUID(), "quit", sink));
        assertEquals(List.of(), sink.acts);
    }

    // ================================================================================= the wiring, read from the source

    private static String source(String... path) throws IOException {
        Path p = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
        for (String s : path) p = p.resolve(s);
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    /**
     * Each event ends his ring, once, beside his pulses' end: death, world change, quit, the selftest's two clears, and
     * the disable; and the sweep sits with the orb's. The control: the pulses' own lines are found the same way.
     */
    @Test
    void everyEventEndsHisRingBesideHisPulses() throws IOException {
        String listeners = source("listener", "RpgListeners.java");
        for (String cause : List.of("death", "world_change", "quit")) {
            assertEquals(1, count(listeners, "PulseRemovals.end(adapters, event.getPlayer().getUniqueId(), \"" + cause + "\")"),
                    "CONTROL: " + cause);
            assertEquals(1, count(listeners, "OrbitRemovals.end(adapters, event.getPlayer().getUniqueId(), \"" + cause + "\")"),
                    cause);
        }
        assertEquals(1, count(listeners, "OrbitRemovals.sweepAppeared(adapters, event.getEntity())"));
        assertEquals(1, count(source("RpgPlugin.java"), "OrbitRemovals.endAll(adapters)"));
        assertEquals(1, count(source("selftest", "SelfTestDrivers.java"), "OrbitRemovals.end(adapters, id, \"selftest\")"));
        assertEquals(1, count(source("selftest", "SelfTestRun.java"),
                "OrbitRemovals.end(service.adapters(), player.getUniqueId(), \"selftest\")"));
        // A teleport within his world ends nothing: no teleport handler names the ring.
        assertEquals(0, count(listeners, "OrbitRemovals.end(adapters, event.getPlayer().getUniqueId(), \"teleport\")"));
    }

    /** The bar's title: the display name's words, its tags dropped. */
    @Test
    void theBarsNameIsTheDisplayNamesWords() {
        assertEquals("Inferno", io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld.plain("<gold>Inferno</gold>"));
        assertEquals("Inferno   10.0s", io.github.butterflysmp.rpg.core.combat.OrbitRing.barText(
                io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld.plain("<gold>Inferno</gold>"), 200));
    }
}
