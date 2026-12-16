package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.combat.DamageReductions;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.End;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W2, W3, W5's removal and W6 (the seat's build brief, Solar Divergence part 2, 2026-12-15): the per-player store, and
 * WHAT THE WINDOW HOLDS OPEN, opened in one place and closed in one place on EVERY end. The holds here are the real
 * reduction (#560's door) and the real bar hold over a recording sink. Fixture numbers: a 10-tick, 2-charge window.
 */
class UltimateWindowsTest {

    /** A bar sink that records what it was told. */
    static final class FakeSink implements WindowBars.BarSink {
        final List<String> calls = new ArrayList<>();

        @Override public void show(UUID who, String text, float progress, WindowContext ctx) {
            calls.add("show " + text + " " + progress + " " + ctx.spec().barColor());
        }

        @Override public void update(UUID who, String text, float progress) {
            calls.add("update " + text + " " + progress);
        }

        @Override public void hide(UUID who) {
            calls.add("hide");
        }
    }

    private final UUID ben = UUID.randomUUID();
    private final WindowContext ctx = new WindowContext("fixture_window", "fire", new CastSpec.Window(10, 2, "red"));

    private DamageReductions reductions;
    private FakeSink sink;
    private WindowBars bars;
    private List<String> trace;
    private UltimateWindows windows;

    @BeforeEach
    void setUp() {
        reductions = new DamageReductions();
        reductions.bindUltimate(OptionalDouble.of(0.5));
        sink = new FakeSink();
        bars = new WindowBars(sink);
        trace = new ArrayList<>();
        windows = new UltimateWindows(List.of(new ReductionHold(reductions), bars), trace::add);
    }

    private void open() {
        assertTrue(windows.open(ben, "Ben", ctx));
    }

    /** W3: the cast opens the reduction and the bar with the window. */
    @Test
    void w3_openingOpensTheReductionAndTheBar() {
        open();
        assertTrue(windows.isOpen(ben));
        assertEquals(OptionalDouble.of(0.5), reductions.live(ben));
        assertTrue(bars.shows(ben));
        assertEquals(List.of("show 2/2 Charges   0.5s 1.0 red"), sink.calls);
    }

    /** A second open while one is open opens nothing (the stone swallows its key anyway, W4). */
    @Test
    void aSecondOpenWhileOpenIsRefused() {
        open();
        assertFalse(windows.open(ben, "Ben", ctx));
        assertEquals(1, sink.calls.size());
    }

    /** W3, W5: EVERY end closes the reduction and removes the bar, and the store forgets him. */
    @Test
    void w3_everyEndClosesTheReductionAndRemovesTheBar() {
        for (End end : End.values()) {
            setUp();
            open();
            switch (end) {
                case DURATION -> { for (int i = 0; i < 10; i++) windows.tick(ben); }
                case CHARGES_SPENT -> {
                    for (int i = 0; i < 2; i++) {
                        windows.launched(ben);
                        assertTrue(windows.fire(ben));
                        windows.attackEnded(ben, UltimateWindow.AttackEnd.CRASH_LANDED);
                    }
                }
                case DISABLED -> windows.exitAll(End.DISABLED);
                default -> windows.exit(ben, end);
            }
            assertFalse(windows.isOpen(ben), end + ": the window is gone");
            assertEquals(OptionalDouble.empty(), reductions.live(ben), end + ": no reduction left open");
            assertFalse(bars.shows(ben), end + ": no bar survives");
            assertEquals("hide", sink.calls.get(sink.calls.size() - 1), end + ": the bar was hidden");
            assertTrue(trace.get(trace.size() - 1).endsWith("reason=" + end.token()), end + " " + trace);
        }
    }

    /** R3: an attack under way holds the reduction and the bar open past the duration. */
    @Test
    void r3_anOverrunHoldsEverythingOpenUntilTheAttackEnds() {
        open();
        windows.launched(ben);
        assertTrue(windows.fire(ben));
        for (int i = 0; i < 15; i++) windows.tick(ben);
        assertTrue(windows.isOpen(ben));
        assertTrue(bars.shows(ben));
        assertEquals(OptionalDouble.of(0.5), reductions.live(ben));
        assertEquals("update 1/2 Charges   0.0s 0.0", sink.calls.get(sink.calls.size() - 1), "0.0s and empty in the overrun");
        windows.attackEnded(ben, UltimateWindow.AttackEnd.CRASH_LANDED);
        assertFalse(windows.isOpen(ben));
        assertFalse(bars.shows(ben));
    }

    /** W5: the bar is re-sent every 2 ticks while open. */
    @Test
    void w5_theBarIsResentEveryTwoTicks() {
        open();
        for (int i = 0; i < 6; i++) windows.tick(ben);
        assertEquals(List.of("show 2/2 Charges   0.5s 1.0 red",
                "update 2/2 Charges   0.4s 0.8", "update 2/2 Charges   0.3s 0.6", "update 2/2 Charges   0.2s 0.4"), sink.calls);
    }

    /** W2: a fire spends a charge only when the window answers fire; the store says so. */
    @Test
    void w2_aFireIsAnsweredOnlyInTheAirFromALaunch() {
        open();
        assertFalse(windows.fire(ben), "on the ground");
        windows.launched(ben);
        assertTrue(windows.canFire(ben));
        assertTrue(windows.fire(ben));
        assertFalse(windows.fire(ben), "an attack is under way");
        assertEquals(1, windows.window(ben).orElseThrow().chargesLeft());
        assertFalse(windows.fire(UUID.randomUUID()), "nobody's window");
    }

    /** W3: a hold that throws on close does not leave the others open. */
    @Test
    void w3_oneHoldFailingToCloseLeavesNoOtherOpen() {
        WindowHold broken = new WindowHold() {
            @Override public void open(UUID who, WindowContext c) { }
            @Override public void close(UUID who, End why) { throw new IllegalStateException("boom"); }
        };
        windows = new UltimateWindows(List.of(new ReductionHold(reductions), broken, bars), trace::add);
        open();
        assertThrows(IllegalStateException.class, () -> windows.exit(ben, End.QUIT));
        assertFalse(windows.isOpen(ben));
        assertEquals(OptionalDouble.empty(), reductions.live(ben));
        assertFalse(bars.shows(ben));
    }

    /** W6: one line when it opens, one when it ends, naming the player, the charges left and the reason. */
    @Test
    void w6_theTraceLines() {
        open();
        windows.exit(ben, End.DEATH);
        assertEquals(List.of("WINDOW open player=Ben ability=fixture_window charges=2",
                "WINDOW end player=Ben ability=fixture_window charges=2 reason=death"), trace);
    }

    /** W4: the takeover. LEFT and the ultimate key are swallowed; RIGHT fires only when the window answers fire. */
    @Test
    void w4_theTakeover() {
        for (LoadoutSlot slot : LoadoutSlot.values()) {
            assertEquals(WindowTakeover.Verdict.PASS, WindowTakeover.decide(false, slot, true), slot + ": no window");
        }
        assertEquals(WindowTakeover.Verdict.SWALLOW, WindowTakeover.decide(true, LoadoutSlot.ACTIVE_1, true), "LEFT");
        assertEquals(WindowTakeover.Verdict.SWALLOW, WindowTakeover.decide(true, LoadoutSlot.ULTIMATE, true), "the ultimate key");
        assertEquals(WindowTakeover.Verdict.FIRE, WindowTakeover.decide(true, LoadoutSlot.ACTIVE_2, true), "RIGHT, may fire");
        assertEquals(WindowTakeover.Verdict.SWALLOW, WindowTakeover.decide(true, LoadoutSlot.ACTIVE_2, false), "RIGHT, may not");
    }

    @Test
    void anUnknownPlayersEventsAreNothing() {
        UUID nobody = UUID.randomUUID();
        windows.tick(nobody);
        windows.launched(nobody);
        windows.landed(nobody);
        windows.exit(nobody, End.QUIT);
        assertEquals(Optional.empty(), windows.window(nobody));
        assertTrue(sink.calls.isEmpty());
    }
}
