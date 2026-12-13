package io.github.butterflysmp.rpg.core.hud;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L2 and L6 of the cooldown-lines brief (the seat, 2026-12-12), executed over plain values and a clock the test drives.
 * Ben, 2026-12-12: "I want every cooldown to show no matter how long it has left but only show for 0.5s and the timer
 * should update while it occupies the action bar".
 *
 * <p>Staging: the line starts at tick 1000 with 100 ticks to go, so the thing is ready at 1100 and the hold ends at 1010.
 * The remaining figure is read from a real {@link CooldownTracker} on the test's clock, so "what really remains" is the
 * tracker's, never a count the hold keeps for itself. No two quantities a row reads are equal (start 1000, end 1010,
 * ready 1100; a fixed notice at 1004 held 30, to 1034).
 */
class CooldownLineTest {

    private static final UUID BEN = new UUID(7, 7);
    private static final String FIREBALL = "flint_staff/right_click";

    private long clock = 1000;
    private final CooldownTracker cooldowns = new CooldownTracker(() -> clock);
    private final ActionBarHolds<String> holds = new ActionBarHolds<>();

    /** The live line, as the paper side builds it: the tracker's remaining at the asked tick, drawn by CooldownLine. */
    private ActionBarHolds.Countdown<String> fireball() {
        return new ActionBarHolds.Countdown<>(t -> {
            assertEquals(clock, t, "the refresh asks at the clock's tick");
            return cooldowns.ticksRemaining(BEN, FIREBALL);
        }, r -> "Fireball" + CooldownLine.readyIn(r));
    }

    private String held(java.util.Optional<ActionBarHolds.Beat<String>> refresh) {
        assertTrue(refresh.isPresent(), "a cooldown line holds the bar: the refresh acts");
        return assertInstanceOf(ActionBarHolds.Beat.Held.class, refresh.get()).message().toString();
    }

    @Test
    void l2_aCooldownLineHoldsTenOrWhatRemains_andAtLeastOne() {
        // BEN 2026-12-12: "only show for 0.5s".
        assertEquals(10, CooldownLine.HOLD_TICKS);
        assertEquals(2, CooldownLine.REFRESH_TICKS);
        // The brief's three rows.
        assertEquals(10, CooldownLine.holdTicks(100), "100 remaining holds 10");
        assertEquals(6, CooldownLine.holdTicks(6), "6 remaining holds 6");
        assertEquals(1, CooldownLine.holdTicks(0), "0 remaining holds 1");
        assertEquals(1, CooldownLine.holdTicks(-1), "less than 0 holds 1");
        // The edges of the cap and the floor.
        assertEquals(10, CooldownLine.holdTicks(11));
        assertEquals(10, CooldownLine.holdTicks(10));
        assertEquals(9, CooldownLine.holdTicks(9));
        assertEquals(1, CooldownLine.holdTicks(1));
        assertEquals(10, CooldownLine.holdTicks(Long.MAX_VALUE), "a remainder past int is capped, never wrapped");
        assertEquals(1, CooldownLine.holdTicks(Long.MIN_VALUE));
        // And the hold the store starts is that long.
        cooldowns.trigger(BEN, FIREBALL, 100);
        assertEquals(1010, holds.holdCountdown(BEN, "x", 1000, fireball(), false).until(), "100 remaining: held to 1010");
        cooldowns.trigger(BEN, FIREBALL, 6);
        assertEquals(1006, holds.holdCountdown(BEN, "x", 1000, fireball(), false).until(), "6 remaining: held to 1006");
    }

    @Test
    void l2_itsTextAtEachTwoTickRefreshShowsWhatRemainsThen() {
        cooldowns.trigger(BEN, FIREBALL, 100);
        ActionBarHolds.Hold<String> first = holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        assertEquals("Fireball -- ready in 5.0s", first.message(), "sent at once, from 100 remaining");
        List<String> seen = new ArrayList<>();
        for (clock = 1002; clock < 1010; clock += CooldownLine.REFRESH_TICKS) seen.add(held(holds.refresh(BEN, clock)));
        assertEquals(List.of("Fireball -- ready in 4.9s", "Fireball -- ready in 4.8s", "Fireball -- ready in 4.7s",
                "Fireball -- ready in 4.6s"), seen, "98, 96, 94, 92 remaining");
        // The 10-tick beat inside the hold re-sends the text of ITS tick too, never the first send's.
        clock = 1007;
        assertEquals("Fireball -- ready in 4.7s",
                assertInstanceOf(ActionBarHolds.Beat.Held.class, holds.beat(BEN, clock)).message());
        // At 1010 the hold's time is up: released by the refresh, and the stats line is due at once.
        clock = 1010;
        assertInstanceOf(ActionBarHolds.Beat.Released.class, holds.refresh(BEN, clock).orElseThrow());
        assertInstanceOf(ActionBarHolds.Beat.Stats.class, holds.beat(BEN, clock), "and nothing holds the bar after");
    }

    @Test
    void l2_theThingComingReadyEarlyEndsTheHold_andTheStatsLineIsDueAtOnce() {
        cooldowns.trigger(BEN, FIREBALL, 100);
        holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        clock = 1002;
        assertEquals("Fireball -- ready in 4.9s", held(holds.refresh(BEN, clock)));
        // Ready early (a reset, as the selftest's row start does): the next refresh releases, well before 1010.
        cooldowns.reset(BEN, FIREBALL);
        clock = 1004;
        assertFalse(holds.isLive(BEN, clock), "a cooldown line for something ready is not live");
        ActionBarHolds.Beat<String> end = holds.refresh(BEN, clock).orElseThrow();
        assertEquals(1010, assertInstanceOf(ActionBarHolds.Beat.Released.class, end).hold().until(),
                "released at 1004, six ticks before its time was up");
        assertTrue(holds.refresh(BEN, clock + 2).isEmpty(), "nothing left to refresh: the task stops");

        // A short remainder: 6 to go is held 6, and released at the first refresh at or after it is ready.
        cooldowns.trigger(BEN, FIREBALL, 6);   // ready at 1010
        holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        clock = 1006;
        held(holds.refresh(BEN, clock));
        clock = 1008;
        held(holds.refresh(BEN, clock));
        clock = 1010;
        assertInstanceOf(ActionBarHolds.Beat.Released.class, holds.refresh(BEN, clock).orElseThrow());
    }

    @Test
    void l2_aSecondPressInsideTheThrottleNeitherRestartsTheHoldNorFreezesTheText() {
        // The press path's throttle, as StoneNotice runs it: a key of its own, 10 ticks.
        String key = "__stone_cooldown_notice";
        cooldowns.trigger(BEN, FIREBALL, 100);
        assertTrue(cooldowns.isReady(BEN, key));
        cooldowns.trigger(BEN, key, 10);
        ActionBarHolds.Hold<String> first = holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        clock = 1004;
        assertFalse(cooldowns.isReady(BEN, key), "the second press at 1004 is inside the throttle: nothing is sent");
        clock = 1006;
        assertEquals("Fireball -- ready in 4.7s", held(holds.refresh(BEN, clock)), "and the line goes on counting");
        assertEquals(1010, first.until(), "the hold was not restarted");
        clock = 1010;
        assertTrue(cooldowns.isReady(BEN, key), "a press at 1010 is past the throttle");
    }

    @Test
    void l2_aFixedNoticeReplacesALiveLine_andALiveLineReplacesAFixedOne() {
        cooldowns.trigger(BEN, FIREBALL, 100);
        holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        clock = 1004;
        holds.hold(BEN, "Nothing is equipped in that slot.", "stone_empty_slot", clock, NoticeHolds.HOLD_TICKS, false);
        assertTrue(holds.refresh(BEN, 1006).isEmpty(), "a fixed notice is not refreshed: the 2-tick task stops");
        ActionBarHolds.Beat<String> beat = holds.beat(BEN, 1020);
        assertEquals("Nothing is equipped in that slot.", assertInstanceOf(ActionBarHolds.Beat.Held.class, beat).message(),
                "the fixed notice holds, its text as sent");
        assertInstanceOf(ActionBarHolds.Beat.Held.class, holds.beat(BEN, 1033), "to the end of its 30 ticks");
        assertInstanceOf(ActionBarHolds.Beat.Released.class, holds.beat(BEN, 1034));

        // And the other way: a live line replaces a fixed notice at once.
        clock = 1040;
        holds.hold(BEN, "Reloading...", "quiver_reload_started", clock, NoticeHolds.HOLD_TICKS, false);
        clock = 1044;
        ActionBarHolds.Hold<String> live = holds.holdCountdown(BEN, "stone_cooldown", clock, fireball(), false);
        assertEquals("Fireball -- ready in 2.8s", live.message(), "56 remaining at 1044");
        clock = 1046;
        assertEquals("Fireball -- ready in 2.7s", held(holds.refresh(BEN, clock)));
        assertEquals(1054, live.until());
    }

    @Test
    void l1_theWordsAreTheOnesTheLinesHadBefore() {
        assertEquals(" -- ready in 5.0s", CooldownLine.readyIn(100));
        assertEquals(" -- ready in 0.3s", CooldownLine.readyIn(6));
        assertEquals("Reloading -- 2.4s", CooldownLine.reloading(48));
    }
}
