package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ability.CastSpec;

/**
 * A LAUNCH, SOLVED (PR 2, L1 and L4, 2026-12-15): Ben's blocks and ticks ({@link CastSpec.Window.Launch}) turned into the
 * attribute values the server puts on him, by {@link LaunchPhysics}. Solved in core, never written in content (CC's call):
 * content carries only Ben's units. Refused by name when his numbers cannot be reached.
 *
 * @param jumpStrength JUMP_STRENGTH while the window is open (L2)
 * @param risingTicks  the solver's apex tick: the float begins here, or sooner at a ceiling (L4)
 * @param apexVelocity his vertical velocity when the rise ends, the float's start
 * @param floatGravity GRAVITY while he floats
 * @param floatAirDrag AIR_DRAG_MODIFIER while he floats
 * @param floatTicks   how long the float lasts at most
 */
public record LaunchPlan(double jumpStrength, int risingTicks, double apexVelocity, double floatGravity, double floatAirDrag,
                         int floatTicks) {

    public static LaunchPlan of(CastSpec.Window.Launch launch) {
        double s = LaunchPhysics.jumpStrengthFor(launch.heightBlocks());
        double vy0 = LaunchPhysics.apexVelocity(s);
        double drag = LaunchPhysics.airDragFor(launch.floatSteerBlocks(), launch.floatTicks());
        double gravity = LaunchPhysics.gravityFor(launch.floatSinkBlocks(), drag, launch.floatTicks(), vy0);
        return new LaunchPlan(s, LaunchPhysics.risingTicks(s), vy0, gravity, drag, launch.floatTicks());
    }
}
