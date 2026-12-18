package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 and L4 (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15): Ben's units turned into attribute values,
 * EXECUTED through vanilla's own air step (LaunchPhysics' javadoc carries the READ). Every figure here was executed with
 * jshell before it was written, and the test executes it again.
 */
class LaunchPhysicsTest {

    /** Ben: "jump very high (about 8 blocks)"; "1. 2 blocks 2. 2"; "7. 1.5 seconds works". */
    private static final CastSpec.Window.Launch BENS = new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0);

    /** THE CONTROL: vanilla's own jump strength reaches vanilla's own apex, 1.2522 blocks in 6 rising ticks. */
    @Test
    void control_vanillasJumpReachesVanillasApex() {
        assertEquals(1.2522, LaunchPhysics.apexBlocks(LaunchPhysics.VANILLA_JUMP_STRENGTH), 0.00005);
        assertEquals(6, LaunchPhysics.risingTicks(LaunchPhysics.VANILLA_JUMP_STRENGTH));
    }

    /** L1: 8 blocks is a jump strength of 1.1848, and it rises for 14 ticks. */
    @Test
    void l1_eightBlocksIsAJumpStrengthOf1_1848() {
        double s = LaunchPhysics.jumpStrengthFor(8.0);
        assertEquals(1.1848, s, 0.00005);
        assertEquals(8.0, LaunchPhysics.apexBlocks(s), 0.01, "it reaches his height");
        assertEquals(14, LaunchPhysics.risingTicks(s));
    }

    /** L1: the solver goes up as the height does, and vanilla's height gives vanilla's strength back. */
    @Test
    void l1_theSolverInvertsTheApex() {
        assertEquals(0.42, LaunchPhysics.jumpStrengthFor(1.2522), 0.0005);
        assertTrue(LaunchPhysics.jumpStrengthFor(4.0) < LaunchPhysics.jumpStrengthFor(8.0));
    }

    /**
     * L4: THE FLOAT, EXECUTED. The solved gravity and drag, run through vanilla's step from the apex the launch leaves him
     * at, sink about 2 blocks over 30 ticks and carry him about 2 blocks holding forward at a walk: each within 0.1.
     */
    @Test
    void l4_theFloatSinksAndSteersBensBlocks() {
        LaunchPlan plan = LaunchPlan.of(BENS);
        assertEquals(2.0, LaunchPhysics.floatSink(plan.floatGravity(), plan.floatAirDrag(), 30, plan.apexVelocity()), 0.1);
        assertEquals(2.0, LaunchPhysics.floatSteer(plan.floatAirDrag(), 30), 0.1);
        // The values themselves, as executed (jshell, 2026-12-15): within vanilla's attribute ranges.
        assertEquals(0.00386, plan.floatGravity(), 0.00001);
        assertEquals(2.968, plan.floatAirDrag(), 0.001);
        assertEquals(1.1848, plan.jumpStrength(), 0.00005);
        assertEquals(14, plan.risingTicks());
    }

    /** CONTROL for the float: with vanilla's own gravity and drag the same 30 ticks sink and steer far more. */
    @Test
    void control_vanillaAirDoesNotFloat() {
        LaunchPlan plan = LaunchPlan.of(BENS);
        assertTrue(LaunchPhysics.floatSink(0.08, 1.0, 30, plan.apexVelocity()) > 20, "a vanilla fall of 30 ticks");
        assertEquals(4.46, LaunchPhysics.floatSteer(1.0, 30), 0.01, "vanilla's own air steer over 30 ticks");
    }

    /** What his numbers cannot reach is refused by name, not clamped. */
    @Test
    void unreachableNumbersAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LaunchPlan.of(new CastSpec.Window.Launch(8.0, 30, 2.0, 9.5)),
                "no drag steers 9.5 in 30 ticks");
        assertThrows(IllegalArgumentException.class, () -> LaunchPlan.of(new CastSpec.Window.Launch(8.0, 30, 2.0, 0.5)),
                "even total drag steers 0.588");
        assertThrows(IllegalArgumentException.class, () -> LaunchPlan.of(new CastSpec.Window.Launch(8.0, 30, 500.0, 2.0)));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Window.Launch(0.0, 30, 2.0, 2.0));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Window.Launch(8.0, 0, 2.0, 2.0));
    }
}
