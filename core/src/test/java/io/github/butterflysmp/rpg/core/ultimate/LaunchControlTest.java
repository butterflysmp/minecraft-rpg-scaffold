package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ultimate.LaunchControl.Mod;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.End;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.Phase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L2 to L8 (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15): the launch and the float, driven through
 * the real window store with a recording {@link LaunchControl.Body}. Ben's launch: 8 blocks, a 30-tick float, 2 and 2;
 * its plan rises for 14 ticks (LaunchPhysicsTest).
 */
class LaunchControlTest {

    /** Him, as a map of the modifiers on him now, and a count of safe landings armed. */
    static final class FakeBody implements LaunchControl.Body {
        final Map<Mod, Double> on = new EnumMap<>(Mod.class);
        int added;
        int safeLandings;

        @Override public void add(UUID who, Mod mod, double amount) {
            on.put(mod, amount);
            added++;
        }

        @Override public void remove(UUID who, Mod mod) {
            on.remove(mod);
        }

        @Override public void armSafeLanding(UUID who) {
            safeLandings++;
        }

        @Override public String name(UUID who) {
            return "Ben";
        }
    }

    private static final CastSpec.Window.Launch BENS = new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0);
    private static final int RISE = 14;

    private final UUID ben = UUID.randomUUID();
    private FakeBody body;
    private List<String> trace;
    private LaunchControl control;
    private UltimateWindows windows;

    @BeforeEach
    void setUp() {
        body = new FakeBody();
        trace = new ArrayList<>();
        control = new LaunchControl(body, trace::add);
        windows = new UltimateWindows(List.of(control), trace::add);
        control.bindWindows(windows);
    }

    private void open(CastSpec.Window.Launch launch) {
        assertTrue(windows.open(ben, "Ben", new WindowContext("fixture", "fire", new CastSpec.Window(200, 3, "red", launch))));
    }

    private long launch() {
        long id = control.onJump(ben, 64.0, true);
        assertTrue(id >= 0, "a launch");
        return id;
    }

    /** Steps the rise to its last tick before the apex: y climbing each tick. */
    private void riseToJustBeforeTheApex(long id) {
        for (int t = 1; t < RISE; t++) assertTrue(control.step(ben, id, false, 64.0 + t * 0.5));
    }

    /** L2: the window opens with the launch modifier on him: 1.1848 - 0.42 over the default. */
    @Test
    void l2_theLaunchModifierIsOnForTheWindow() {
        open(BENS);
        assertEquals(Map.of(Mod.LAUNCH, LaunchPlan.of(BENS).jumpStrength() - LaunchPhysics.VANILLA_JUMP_STRENGTH), body.on);
        assertEquals(0.7648, body.on.get(Mod.LAUNCH), 0.0001);
    }

    @Test
    void aWindowWithNoLaunchPutsNothingOnHim() {
        open(null);
        assertTrue(body.on.isEmpty());
        assertEquals(-1, control.onJump(ben, 64.0, true), "and a jump is only a jump");
    }

    /** L3: a jump with the window shut is nothing. */
    @Test
    void l3_aJumpWithTheWindowShutIsNothing() {
        assertEquals(-1, control.onJump(ben, 64.0, true));
        assertEquals(0, body.safeLandings);
        assertTrue(control.flight(ben).isEmpty());
        assertTrue(trace.isEmpty());
    }

    /** L3: ...and so is a jump after his window has ended. */
    @Test
    void l3_aJumpAfterTheWindowEndedIsNothing() {
        open(BENS);
        windows.exit(ben, End.QUIT);
        assertEquals(-1, control.onJump(ben, 64.0, true));
        assertEquals(0, body.safeLandings);
        assertTrue(control.flight(ben).isEmpty());
    }

    /** L3: a jump without his jump input held is nothing. */
    @Test
    void l3_aJumpWithoutHisJumpKeyHeldIsNothing() {
        open(BENS);
        assertEquals(-1, control.onJump(ben, 64.0, false));
        assertEquals(Phase.GROUND, windows.window(ben).orElseThrow().phase());
        assertEquals(0, body.safeLandings);
    }

    /** L3, L8: a launch tells the window, arms a bare safe landing, and says so. */
    @Test
    void l3_aLaunchTellsTheWindowAndArmsTheLanding() {
        open(BENS);
        launch();
        assertEquals(Phase.AIRBORNE, windows.window(ben).orElseThrow().phase());
        assertEquals(3, windows.window(ben).orElseThrow().chargesLeft(), "a launch spends nothing");
        assertEquals(1, body.safeLandings);
        assertEquals("LAUNCH player=Ben strength=1.1848 apex_ticks=14 charges=3", trace.get(trace.size() - 1));
    }

    /** L4: the float begins at the apex tick, not at the launch. */
    @Test
    void l4_theFloatBeginsAtTheApex() {
        open(BENS);
        long id = launch();
        riseToJustBeforeTheApex(id);
        assertFalse(body.on.containsKey(Mod.FLOAT_GRAVITY), "not while he rises");
        assertTrue(control.step(ben, id, false, 72.0));
        assertTrue(body.on.containsKey(Mod.FLOAT_GRAVITY) && body.on.containsKey(Mod.FLOAT_DRAG), "at the apex tick");
        LaunchPlan plan = LaunchPlan.of(BENS);
        assertEquals(plan.floatGravity() - 0.08, body.on.get(Mod.FLOAT_GRAVITY), 1e-12);
        assertEquals(plan.floatAirDrag() - 1.0, body.on.get(Mod.FLOAT_DRAG), 1e-12);
        assertEquals("FLOAT begin player=Ben t=14 gravity=0.00386 air_drag=2.968 ticks=30", trace.get(trace.size() - 1));
    }

    /** L5: the float lasts float_ticks; then both come off, he falls normally, and his landing reaches the window. */
    @Test
    void l5_theFloatLastsFloatTicks_l6_andTheLandingReachesTheWindow() {
        open(BENS);
        long id = launch();
        riseToJustBeforeTheApex(id);
        control.step(ben, id, false, 72.0);
        for (int i = 1; i < 30; i++) {
            assertTrue(control.step(ben, id, false, 72.0 - i * 0.06));
            assertTrue(body.on.containsKey(Mod.FLOAT_GRAVITY), "float tick " + i);
        }
        assertTrue(control.step(ben, id, false, 70.0));
        assertEquals(Map.of(Mod.LAUNCH, body.on.get(Mod.LAUNCH)), body.on, "the float is off; the launch stays");
        assertEquals("FLOAT end player=Ben t=44 float_ticks=30 reason=float_ticks", trace.get(trace.size() - 1));
        assertTrue(control.step(ben, id, false, 66.0));
        assertFalse(control.step(ben, id, true, 64.0), "landed: stop stepping");
        assertEquals(Phase.GROUND, windows.window(ben).orElseThrow().phase(), "L6");
        assertTrue(control.flight(ben).isEmpty());
    }

    /** L5: a landing during the float ends it at once. */
    @Test
    void l5_aLandingEndsTheFloat() {
        open(BENS);
        long id = launch();
        riseToJustBeforeTheApex(id);
        control.step(ben, id, false, 72.0);
        assertFalse(control.step(ben, id, true, 72.0));
        assertFalse(body.on.containsKey(Mod.FLOAT_GRAVITY));
        assertEquals("FLOAT end player=Ben t=15 float_ticks=0 reason=landed", trace.get(trace.size() - 1));
        assertEquals(Phase.GROUND, windows.window(ben).orElseThrow().phase());
    }

    /** L5, R5: a teleport (and a world change, a glide) ends the float; he falls normally; the landing still counts. */
    @Test
    void l5_aTeleportEndsTheFloat_andTheLandingStillCounts() {
        for (LaunchFlight.End why : new LaunchFlight.End[]{LaunchFlight.End.TELEPORT, LaunchFlight.End.WORLD_CHANGE,
                LaunchFlight.End.GLIDE}) {
            setUp();
            open(BENS);
            long id = launch();
            riseToJustBeforeTheApex(id);
            control.step(ben, id, false, 72.0);
            control.interrupt(ben, why);
            assertFalse(body.on.containsKey(Mod.FLOAT_GRAVITY), why + ": the float is off");
            assertFalse(body.on.containsKey(Mod.FLOAT_DRAG), why.toString());
            assertTrue(trace.get(trace.size() - 1).endsWith("reason=" + why.token()), trace.toString());
            assertTrue(windows.isOpen(ben), why + ": R5, the window goes on");
            assertTrue(control.step(ben, id, false, 50.0));
            assertFalse(body.on.containsKey(Mod.FLOAT_GRAVITY), why + ": it does not come back");
            assertFalse(control.step(ben, id, true, 40.0));
            assertEquals(Phase.GROUND, windows.window(ben).orElseThrow().phase(), why + ": the landing still counts");
        }
    }

    /** L5, L7: every end of the window takes every modifier off, mid-float included, and the trace names the reason. */
    @Test
    void l7_everyEndOfTheWindowLeavesNothingOnHim() {
        for (End end : new End[]{End.DURATION, End.DEATH, End.QUIT, End.DISABLED}) {
            setUp();
            open(BENS);
            long id = launch();
            riseToJustBeforeTheApex(id);
            control.step(ben, id, false, 72.0);
            assertEquals(3, body.on.size(), "the launch and both float modifiers");
            switch (end) {
                case DURATION -> { for (int i = 0; i < 200; i++) windows.tick(ben); }
                case DISABLED -> windows.exitAll(End.DISABLED);
                default -> windows.exit(ben, end);
            }
            assertFalse(windows.isOpen(ben), end.toString());
            assertTrue(body.on.isEmpty(), end + ": nothing of ours on him, was " + body.on);
            assertTrue(trace.stream().anyMatch(l -> l.startsWith("FLOAT end") && l.endsWith("reason=" + end.token())),
                    end + " " + trace);
            assertFalse(control.step(ben, id, false, 70.0), end + ": the loop stops");
        }
    }

    /** L7: a join takes every one of our modifiers off. */
    @Test
    void l7_aJoinStripsEverything() {
        body.on.put(Mod.LAUNCH, 1.0);
        body.on.put(Mod.FLOAT_GRAVITY, 1.0);
        body.on.put(Mod.FLOAT_DRAG, 1.0);
        control.onJoin(ben);
        assertTrue(body.on.isEmpty());
    }

    /** R1: a held Space on landing launches again; the jump is his landing, then the launch. A stale loop stops. */
    @Test
    void r1_aHeldSpaceOnLandingLaunchesAgain() {
        open(BENS);
        long first = launch();
        control.step(ben, first, false, 65.0);
        long second = control.onJump(ben, 64.0, true);
        assertTrue(second > first);
        assertEquals(Phase.AIRBORNE, windows.window(ben).orElseThrow().phase());
        assertFalse(control.step(ben, first, false, 66.0), "the first launch's loop is stale");
        assertTrue(control.step(ben, second, false, 66.0));
        assertEquals(2, body.safeLandings);
    }

    /** A jump while an attack is under way is not a launch (R4's state: the window refuses it). */
    @Test
    void aJumpDuringAnAttackIsNotALaunch() {
        open(BENS);
        launch();
        assertTrue(windows.fire(ben));
        assertEquals(-1, control.onJump(ben, 64.0, true));
        assertEquals(Phase.ATTACK, windows.window(ben).orElseThrow().phase());
    }
}
