package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.End;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W2 (the seat's build brief, Solar Divergence part 2, 2026-12-15): THE WINDOW'S STATE MACHINE, whole. Ben: "The actual
 * ability has a 10 second duration ... The player can use this attack up to three times during the duration. Using all
 * three attacks before the end of the duration causes the timer to end early." The numbers here are FIXTURES (a 10-tick,
 * 2-charge window), deliberately not Ben's 200 and 3, so no constant of his can pass a row by coincidence.
 */
class UltimateWindowTest {

    private static final int D = 10;
    private static final int C = 2;

    private static UltimateWindow open() {
        return UltimateWindow.open(D, C);
    }

    private static UltimateWindow ticks(UltimateWindow w, int n) {
        for (int i = 0; i < n; i++) w = w.tick();
        return w;
    }

    @Test
    void theCastOpensItOnTheGround_withEveryChargeAndAFullClock() {
        UltimateWindow w = open();
        assertEquals(Phase.GROUND, w.phase());
        assertEquals(C, w.chargesLeft());
        assertEquals(0, w.elapsed());
        assertEquals(D, w.ticksLeft());
        assertNull(w.end());
    }

    @Test
    void aWindowNeedsAPositiveDurationAndCharges() {
        assertThrows(IllegalArgumentException.class, () -> UltimateWindow.open(0, C));
        assertThrows(IllegalArgumentException.class, () -> UltimateWindow.open(D, 0));
    }

    /** A launch puts him in the air, not yet fired; a landing puts him back on the ground. No charge moves. */
    @Test
    void aLaunchAndALandingMoveHimButSpendNothing() {
        UltimateWindow up = open().launched();
        assertEquals(Phase.AIRBORNE, up.phase());
        assertFalse(up.firedThisLaunch());
        assertEquals(C, up.chargesLeft(), "a launch spends no charge");
        UltimateWindow down = up.landed();
        assertEquals(Phase.GROUND, down.phase());
        assertEquals(C, down.chargesLeft());
    }

    /** A charge is spent when a fireball is FIRED: in the air from a launch, not yet fired, a charge left, no attack under way. */
    @Test
    void aFireInTheAirSpendsOneChargeAndStartsTheAttack() {
        UltimateWindow fired = open().launched().fire();
        assertEquals(Phase.ATTACK, fired.phase());
        assertEquals(C - 1, fired.chargesLeft());
        assertTrue(fired.firedThisLaunch());
    }

    /** R4: no fire on the ground, during an attack, or a second time in one launch. Each refusal leaves the state as it was. */
    @Test
    void r4_aFireIsSwallowedOnTheGround_duringAnAttack_andAfterThisLaunchFired() {
        UltimateWindow ground = open();
        assertFalse(ground.canFire());
        assertSame(ground, ground.fire());

        UltimateWindow attack = open().launched().fire();
        assertFalse(attack.canFire());
        assertSame(attack, attack.fire());

        UltimateWindow spentLaunch = attack.attackEnded(UltimateWindow.AttackEnd.BOUND);   // still in the air, this launch fired
        assertEquals(Phase.AIRBORNE, spentLaunch.phase());
        assertFalse(spentLaunch.canFire());
        assertSame(spentLaunch, spentLaunch.fire());
        assertTrue(spentLaunch.landed().launched().canFire(), "a new launch may fire again");
    }

    /** No charge left: no fire. */
    @Test
    void aFireNeedsACharge() {
        UltimateWindow one = UltimateWindow.open(D, 1).launched().fire().attackEnded(UltimateWindow.AttackEnd.CRASH_LANDED);
        assertEquals(End.CHARGES_SPENT, one.end(), "the last charge's attack ending ends the window at once");
    }

    /** The crash's landing ends the attack ON THE GROUND; its bound running out ends it in the air. */
    @Test
    void theAttackEndsOnTheCrashsLandingOrItsBound() {
        UltimateWindow landed = open().launched().fire().attackEnded(UltimateWindow.AttackEnd.CRASH_LANDED);
        assertEquals(Phase.GROUND, landed.phase());
        assertNull(landed.end());
        UltimateWindow bound = open().launched().fire().attackEnded(UltimateWindow.AttackEnd.BOUND);
        assertEquals(Phase.AIRBORNE, bound.phase());
        assertNull(bound.end());
    }

    /** It ends at duration_ticks when no attack is under way. */
    @Test
    void itEndsAtTheDuration() {
        UltimateWindow w = ticks(open(), D - 1);
        assertNull(w.end());
        assertEquals(1, w.ticksLeft());
        w = w.tick();
        assertEquals(End.DURATION, w.end());
        assertEquals(0, w.ticksLeft());
    }

    /** It ends at the duration in the air too: only an ATTACK holds it open. */
    @Test
    void itEndsAtTheDurationInTheAirBeforeAFire() {
        assertEquals(End.DURATION, ticks(open().launched(), D).end());
    }

    /** R3: an attack that overruns the duration finishes, and the window lasts until it ends. */
    @Test
    void r3_anAttackUnderWayOverrunsTheDuration_andTheWindowEndsWhenItEnds() {
        UltimateWindow w = ticks(open().launched().fire(), D + 5);
        assertNull(w.end(), "still open past the duration: an attack is under way");
        assertEquals(0, w.ticksLeft());
        assertTrue(w.overrun());
        UltimateWindow after = w.attackEnded(UltimateWindow.AttackEnd.CRASH_LANDED);
        assertEquals(End.DURATION, after.end(), "the overrun's attack ending ends it, as the duration");
    }

    /** Using every charge ends the window at once, before the duration. */
    @Test
    void theLastChargesAttackEndingEndsItEarly() {
        UltimateWindow w = open();
        for (int i = 0; i < C; i++) {
            assertNull(w.end());
            w = w.launched().fire().attackEnded(UltimateWindow.AttackEnd.CRASH_LANDED);
        }
        assertEquals(End.CHARGES_SPENT, w.end());
        assertTrue(w.elapsed() < D);
    }

    /** Each exit ends it at once, whatever it was doing. */
    @Test
    void anExitEndsItAtOnce() {
        for (End exit : new End[]{End.DEATH, End.QUIT, End.DISABLED}) {
            assertEquals(exit, open().launched().fire().exit(exit).end());
        }
        assertThrows(IllegalArgumentException.class, () -> open().exit(End.DURATION), "DURATION is the clock's, not an exit");
    }

    /** An ended window takes no more events. */
    @Test
    void anEndedWindowIsInert() {
        UltimateWindow ended = ticks(open(), D);
        assertSame(ended, ended.tick());
        assertSame(ended, ended.launched());
        assertSame(ended, ended.landed());
        assertSame(ended, ended.fire());
        assertFalse(ended.canFire());
    }

    /** W5's text: "<left>/<charges> Charges   <t>s", t the seconds left to one decimal, rounded UP to the tenth. */
    @Test
    void w5_theBarsTextAndFill() {
        UltimateWindow w = UltimateWindow.open(200, 3);
        assertEquals("3/3 Charges   10.0s", w.barText());
        assertEquals(1.0f, w.barProgress());
        w = ticks(w, 54).launched().fire();          // 146 ticks left
        assertEquals("2/3 Charges   7.3s", w.barText());
        assertEquals(146f / 200f, w.barProgress());
        assertEquals("2/3 Charges   7.3s", w.tick().barText(), "145 ticks is 7.25 s: up to 7.3");
        assertEquals("2/3 Charges   7.2s", w.tick().tick().barText());
        UltimateWindow overrun = ticks(w, 300);
        assertEquals("2/3 Charges   0.0s", overrun.barText(), "an overrun reads 0.0s");
        assertEquals(0f, overrun.barProgress(), "and stands empty");
        assertEquals("2/3 Charges   0.1s", ticks(UltimateWindow.open(200, 3).launched().fire(), 199).barText(),
                "one tick left reads 0.1s, never 0.0s while time is left");
    }
}
