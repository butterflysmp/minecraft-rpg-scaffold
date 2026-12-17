package io.github.butterflysmp.rpg.core.hud;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A HELD PRESS (update 3, PR "B", the seat's R1 and R2, 2026-12-17), executed over a real {@link CooldownTracker} on a
 * clock the test drives. Ben chose to have "a held fast staff keeps its cooldown line on screen" fixed; the rule and the
 * 6 are the seat's dated placeholders, OPEN FOR BEN.
 *
 * <p>Staging: the first press is at tick 1000. Each gap is a distinct number of ticks (4, 6, 7), so no two readings are
 * staged equal.
 */
class HeldPressTest {

    private static final UUID BEN = new UUID(7, 7);
    private static final UUID ANN = new UUID(8, 8);

    private long clock = 1000;
    private final CooldownTracker cooldowns = new CooldownTracker(() -> clock);

    @Test
    void theGapIsSixTicks_aSeatPlaceholder() {
        assertEquals(6, HeldPress.HELD_GAP_TICKS);
    }

    @Test
    void isHeld_atMostSixTicksIsHeld_sevenIsNot_noPreviousIsNot() {
        assertTrue(HeldPress.isHeld(0), "two presses in one tick");
        assertTrue(HeldPress.isHeld(4), "the 4-tick grid");
        assertTrue(HeldPress.isHeld(6), "exactly HELD_GAP_TICKS");
        assertFalse(HeldPress.isHeld(7), "one tick more");
        assertFalse(HeldPress.isHeld(HeldPress.NO_PREVIOUS), "no previous press");
    }

    @Test
    void aFreshPress_withNoPreviousPress_isNotHeld() {
        assertFalse(HeldPress.press(cooldowns, BEN));
    }

    @Test
    void aPressFourTicksAfterThePrevious_isHeld() {
        HeldPress.press(cooldowns, BEN);
        clock = 1004;
        assertTrue(HeldPress.press(cooldowns, BEN));
    }

    @Test
    void aPressExactlySixTicksAfterThePrevious_isHeld() {
        HeldPress.press(cooldowns, BEN);
        clock = 1006;
        assertTrue(HeldPress.press(cooldowns, BEN));
    }

    @Test
    void aPressSevenTicksAfterThePrevious_isNotHeld() {
        HeldPress.press(cooldowns, BEN);
        clock = 1007;
        assertFalse(HeldPress.press(cooldowns, BEN));
    }

    @Test
    void everyPressIsRecorded_soAStreamStaysHeld_andAPauseEndsIt() {
        assertFalse(HeldPress.press(cooldowns, BEN), "1000: fresh");
        for (long t = 1004; t <= 1032; t += 4) {
            clock = t;
            assertTrue(HeldPress.press(cooldowns, BEN), t + ": held, 4 after the last");
        }
        clock = 1032 + 7;
        assertFalse(HeldPress.press(cooldowns, BEN), "7 after the last: a fresh click");
    }

    @Test
    void anotherPlayersPress_doesNotMakeHisHeld() {
        HeldPress.press(cooldowns, ANN);
        clock = 1004;
        assertFalse(HeldPress.press(cooldowns, BEN), "Ann pressed 4 ticks ago; Ben never did");
        clock = 1008;
        assertTrue(HeldPress.press(cooldowns, BEN), "Ben's own press 4 ticks ago");
        clock = 1013;
        assertFalse(HeldPress.press(cooldowns, ANN), "Ann's last press was 13 ago: Ben's at 1004 and 1008 are not hers");
    }

    @Test
    void theRecordIsBoundedByTheTrackersQuitSweep() {
        HeldPress.press(cooldowns, BEN);
        assertEquals(1, cooldowns.trackedCooldowns(BEN));
        clock = 1000 + HeldPress.HELD_GAP_TICKS + 1;
        cooldowns.onQuit(BEN, id -> true);
        assertEquals(0, cooldowns.trackedPlayers(), "over by his quit: dropped with his other over entries");
    }
}
