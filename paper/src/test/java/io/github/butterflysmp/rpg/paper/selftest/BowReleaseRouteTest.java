package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

/**
 * N6 OF THE RANGER REWORK (the seat, 2026-12-05): the selftest's RELEASE enters at the SAME method the
 * {@code PlayerStopUsingItemEvent} handler calls once it has read the ticks, and the handler passes
 * {@code getTicksHeldFor()} to it UNCHANGED, so a driven release and a real one cannot differ past that point.
 *
 * <p>The route is pinned from SOURCE, comments stripped: the handler needs a live event and the driver a live player.
 * UNGUARDABLE, NOT UNGUARDED, beyond these lines; the gate's real-hands row reads the real path.
 */
class BowReleaseRouteTest {

    private static String code(String rel) throws IOException {
        String raw = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper").resolve(rel));
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing in " + rel);
        return code.replaceAll("\\s+", " ");
    }

    @Test
    void theHandlerPassesTheEventsTicksUnchangedToTheOneMethod() throws IOException {
        String listeners = code("listener/RpgListeners.java");
        assertTrue(listeners.contains("public void onStopUsingItem(PlayerStopUsingItemEvent event) { "
                + "releaseBow(event.getPlayer(), event.getItem(), event.getTicksHeldFor()); }"),
                "the handler is one line, the event's own ticks, into releaseBow");
        assertTrue(listeners.contains("int ticksHeldFor) { if (slingshotDraw.onRelease(player, released, ticksHeldFor)) return; plumeDraw.onRelease(player, released, ticksHeldFor); }"),
                "releaseBow hands the ticks to the engine unchanged");
    }

    @Test
    void theDriverEntersAtThatMethod() throws IOException {
        assertTrue(code("RpgPlugin.java").contains("selfTest.bindRelease(listeners::releaseBow);"));
        String drivers = code("selftest/SelfTestDrivers.java");
        assertTrue(drivers.contains("case RELEASE -> { int ticks = Integer.parseInt(a.trim()); "
                + "ItemStack held = p.getInventory().getItemInMainHand(); "
                + "run.log(SelfTestStaging.releaseLine(itemId(held), ticks)); "
                + "run.release().release(p, held, ticks); yield Optional.empty(); }"), "the driver: log, then the one method");
        assertFalse(drivers.contains("startUsingItem"), "it never starts vanilla's use");
    }

    @Test
    void itsArgumentAndItsLine() {
        assertEquals(OptionalInt.of(12), SelfTestStaging.releaseTicks(" 12 "));
        assertEquals(OptionalInt.of(0), SelfTestStaging.releaseTicks("0"));
        assertEquals(OptionalInt.of(200), SelfTestStaging.releaseTicks("200"));
        assertEquals(OptionalInt.empty(), SelfTestStaging.releaseTicks("201"));
        assertEquals(OptionalInt.empty(), SelfTestStaging.releaseTicks("-1"));
        assertEquals(OptionalInt.empty(), SelfTestStaging.releaseTicks("twelve"));
        assertEquals("DRIVE release weapon=short_bow ticks=12", SelfTestStaging.releaseLine("short_bow", 12));
        assertTrue(ScenarioLint.presses(Scenario.Verb.RELEASE), "a release fires along his look: the view rule applies");
    }
}
