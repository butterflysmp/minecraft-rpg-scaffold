package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

/**
 * WHETHER A BLAST REACHES A BODY THROUGH THE BLOCKS BETWEEN THEM (Ben, 2026-12-20: "Yes, walls block it", for the Blast
 * Fungus and its Cluster Bombs). Asked only by a burst that says {@code needs_sight: true}
 * ({@code EffectSpec.Burst#needsSight}); every other burst never asks it.
 *
 * <p>THREE LINES, ANY ONE CLEAR (SEAT PLACEHOLDER 2026-12-20, OPEN FOR BEN): from the blast's centre to the body's feet
 * (a little above them, {@link #FEET_LIFT}), to the middle of its body, and to its eye. So a mob half behind a block is
 * still hit, and one wholly behind a wall is not. Each line is {@link CombatWorld#lineOfSightClear}: blocks only, as melee
 * asks it; a body standing between is never a wall.
 *
 * <p>Read on the thread that runs the burst's victim search ({@link CombatWorld#combatantsNear}); it adds no hop. At most
 * three traces per body in the radius, fewer when an earlier line is clear.
 */
public final class BurstSight {

    /** How far above the feet the lowest line ends, in blocks (CC'S CALL 2026-12-20: "a little above them"). */
    public static final double FEET_LIFT = 0.1;

    /** The middle of the body: half its height. */
    static final double MIDDLE = 0.5;

    private BurstSight() {}

    /** Whether any one of {@code body}'s three lines from {@code centre} is clear of blocks. */
    public static boolean reaches(CombatWorld world, Vec3 centre, CombatantSnapshot body) {
        // The eye first, then the middle, then the feet; the first clear line ends the asking.
        Vec3[] ends = {body.sightPoint(), middle(body), feet(body)};
        return java.util.Arrays.stream(ends).anyMatch(end -> world.lineOfSightClear(centre, end));
    }

    /** The lowest line's end: the feet, {@link #FEET_LIFT} up. */
    public static Vec3 feet(CombatantSnapshot body) {
        return body.position().add(new Vec3(0, FEET_LIFT, 0));
    }

    /**
     * The middle line's end: half the body's height above its feet. A snapshot that carries no body height (NaN, from an
     * older constructor; the server always carries one) takes half its eye height instead.
     */
    public static Vec3 middle(CombatantSnapshot body) {
        double h = body.bodyHeight() > 0 && Double.isFinite(body.bodyHeight()) ? body.bodyHeight() : body.eyeHeight();
        return body.position().add(new Vec3(0, h * MIDDLE, 0));
    }
}
