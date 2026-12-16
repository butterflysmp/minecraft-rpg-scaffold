package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * L4 to L6 (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15): ONE LAUNCH, from the jump to the landing.
 * Fixture plan: rises 5 ticks, floats 3. Heights are the server's reading of his feet, one per tick.
 */
class LaunchFlightTest {

    private static final int RISE = 5;
    private static final int FLOAT = 3;

    private static LaunchFlight rise(LaunchFlight f, int ticks, double from) {
        for (int i = 1; i <= ticks; i++) f = f.step(false, from + i, RISE, FLOAT);
        return f;
    }

    /** L4: the float begins at the solver's apex tick, not at the launch. */
    @Test
    void l4_theFloatBeginsAtTheApexTick_notAtTheLaunch() {
        LaunchFlight f = LaunchFlight.launched(64.0);
        assertEquals(Phase.RISING, f.phase());
        f = rise(f, RISE - 1, 64.0);
        assertEquals(Phase.RISING, f.phase(), "still rising one tick short of the apex");
        f = f.step(false, 70.0, RISE, FLOAT);
        assertEquals(Phase.FLOATING, f.phase(), "the apex tick");
        assertEquals(RISE, f.ticks());
    }

    /** L4: ...or as soon as he stops rising (a ceiling), whichever comes first. */
    @Test
    void l4_aCeilingBeginsTheFloatEarly() {
        LaunchFlight f = rise(LaunchFlight.launched(64.0), 2, 64.0);   // 65, 66
        f = f.step(false, 66.0, RISE, FLOAT);
        assertEquals(Phase.FLOATING, f.phase(), "no rise on tick 3: a ceiling");
        assertEquals(3, f.ticks());
    }

    /** L5: the float lasts float_ticks, then he falls normally. */
    @Test
    void l5_theFloatLastsFloatTicks_thenHeFalls() {
        LaunchFlight f = rise(LaunchFlight.launched(64.0), RISE, 64.0);
        assertEquals(Phase.FLOATING, f.phase());
        for (int i = 1; i < FLOAT; i++) {
            f = f.step(false, 69.0, RISE, FLOAT);
            assertEquals(Phase.FLOATING, f.phase(), "float tick " + i);
        }
        f = f.step(false, 68.9, RISE, FLOAT);
        assertEquals(Phase.FALLING, f.phase(), "float_ticks after it began");
        assertEquals(LaunchFlight.End.FLOAT_TICKS, f.floatEnd());
    }

    /** L5, L6: a landing ends the float at once and ends the flight. */
    @Test
    void l6_aLandingEndsTheFloatAndTheFlight() {
        LaunchFlight f = rise(LaunchFlight.launched(64.0), RISE, 64.0);
        f = f.step(true, 66.0, RISE, FLOAT);
        assertEquals(Phase.LANDED, f.phase());
        assertEquals(LaunchFlight.End.LANDED, f.floatEnd());
        assertSame(f, f.step(false, 70.0, RISE, FLOAT), "a landed flight is over");
    }

    /** L6: a landing from the fall after the float. */
    @Test
    void l6_aLandingFromTheFall() {
        LaunchFlight f = rise(LaunchFlight.launched(64.0), RISE, 64.0);
        for (int i = 0; i < FLOAT; i++) f = f.step(false, 69.0, RISE, FLOAT);
        assertEquals(Phase.FALLING, f.phase());
        f = f.step(false, 60.0, RISE, FLOAT);
        assertEquals(Phase.FALLING, f.phase());
        f = f.step(true, 64.0, RISE, FLOAT);
        assertEquals(Phase.LANDED, f.phase());
        assertEquals(LaunchFlight.End.FLOAT_TICKS, f.floatEnd(), "the float's own end is kept");
    }

    /** A ground reading before he was ever seen in the air is the take-off, not a landing (SafeLanding's 4 ticks). */
    @Test
    void theTakeOffIsNotALanding() {
        LaunchFlight f = LaunchFlight.launched(64.0).step(true, 64.0, RISE, FLOAT);
        assertEquals(Phase.RISING, f.phase());
        for (int i = 0; i < 3; i++) f = f.step(true, 64.0, RISE, FLOAT);
        assertEquals(Phase.RISING, f.phase(), "4 ticks on the ground: still the take-off");
        f = f.step(true, 64.0, RISE, FLOAT);
        assertEquals(Phase.LANDED, f.phase(), "on the ground past the take-off ticks: a jump that never left");
    }

    /** L5, R5: a teleport, a world change or a glide ends the float, and he falls normally; the landing is still read. */
    @Test
    void l5_anInterruptionEndsTheFloat_andTheLandingIsStillRead() {
        for (LaunchFlight.End why : new LaunchFlight.End[]{LaunchFlight.End.TELEPORT, LaunchFlight.End.WORLD_CHANGE,
                LaunchFlight.End.GLIDE}) {
            LaunchFlight floating = rise(LaunchFlight.launched(64.0), RISE, 64.0).interrupted(why);
            assertEquals(Phase.FALLING, floating.phase(), why + " while floating");
            assertEquals(why, floating.floatEnd());
            LaunchFlight rising = rise(LaunchFlight.launched(64.0), 2, 64.0).interrupted(why);
            assertEquals(Phase.FALLING, rising.phase(), why + " while rising: the float never begins");
            rising = rise(rising, RISE, 70.0);
            assertEquals(Phase.FALLING, rising.phase(), "a rise after it does not start a float");
            assertEquals(Phase.LANDED, rising.step(true, 64.0, RISE, FLOAT).phase());
        }
    }

    @Test
    void wasFloating() {
        LaunchFlight before = rise(LaunchFlight.launched(64.0), RISE - 1, 64.0);
        LaunchFlight after = before.step(false, 69.0, RISE, FLOAT);
        assertEquals(false, before.floating());
        assertEquals(true, after.floating());
    }
}
