package io.github.butterflysmp.rpg.core.ultimate;

/**
 * VANILLA'S AIR STEP, FOR A PLAYER (the seat's build brief, Solar Divergence part 2, PR 2, L1 and L4, 2026-12-15). Pure:
 * it executes the step so Ben's blocks can be turned into attribute values, and so a test can run them back.
 *
 * <p><b>READ</b> (javap -c, 2026-12-15, the server jar {@code run/versions/26.3/paper-26.3.jar} and the client jar
 * {@code .minecraft/versions/26.3/26.3.jar}):
 * <ul>
 *   <li>{@code Attributes}: {@code jump_strength} default 0.41999998688697815, {@code gravity} 0.08 (range -1 to 1),
 *       {@code air_drag_modifier} 1.0 (range 0 to 2048); all three {@code setSyncable(true)}, so the client, which moves a
 *       player, is sent them.</li>
 *   <li>{@code LivingEntity.getJumpPower(float)}: {@code (float) JUMP_STRENGTH * 1 * blockJumpFactor + jumpBoostPower}, a
 *       FLOAT; {@code jumpFromGround} sets the vertical velocity to it.</li>
 *   <li>{@code LivingEntity.travelInAir}: the input is added ({@code moveRelative}), then he MOVES by the velocity, then
 *       {@code vy = (vy - gravity) * computeModifiedFriction(0.98f, airDrag)} and
 *       {@code vxz *= 1.0 * computeModifiedFriction(0.91f, airDrag)} (block friction is 1 off the ground).</li>
 *   <li>{@code computeModifiedFriction(base, m) = clamp(1 - (1 - base) * m, 0, 1)}, in float.</li>
 *   <li>The input: {@code Player.getFlyingSpeed()} is 0.02f off the ground at a walk (0.025999999f sprinting), and the
 *       client's {@code LocalPlayer.modifyInput} scales a held W to 0.98f, so a held W adds 0.98f * 0.02f a tick.</li>
 * </ul>
 */
public final class LaunchPhysics {

    private LaunchPhysics() {}

    /** READ: {@code Attributes.JUMP_STRENGTH}'s default. */
    public static final double VANILLA_JUMP_STRENGTH = 0.41999998688697815;
    /** READ: {@code Attributes.GRAVITY}'s default. */
    public static final double VANILLA_GRAVITY = 0.08;
    /** READ: {@code Attributes.AIR_DRAG_MODIFIER}'s default. */
    public static final double VANILLA_AIR_DRAG = 1.0;
    /** READ: the attributes' own ranges. */
    public static final double MAX_JUMP_STRENGTH = 32.0;
    public static final double MIN_GRAVITY = -1.0;
    public static final double MAX_GRAVITY = 1.0;
    public static final double MAX_AIR_DRAG = 2048.0;

    private static final float VERTICAL_DRAG = 0.98f;
    private static final float HORIZONTAL_DRAG = 0.91f;
    private static final double WALK_PUSH = (double) 0.98f * (double) 0.02f;

    /** READ: {@code computeModifiedFriction}, in float as vanilla computes it. */
    static double drag(float base, double airDrag) {
        float m = (float) airDrag;
        return (double) Math.max(0f, Math.min(1f, 1f - (1f - base) * m));
    }

    /** The height a jump of {@code strength} rises to, on vanilla's gravity: every tick's move while still rising. */
    public static double apexBlocks(double strength) {
        double v = (double) (float) strength;
        double h = 0;
        double d = drag(VERTICAL_DRAG, VANILLA_AIR_DRAG);
        while (v > 0) {
            h += v;
            v = (v - VANILLA_GRAVITY) * d;
        }
        return h;
    }

    /** How many ticks a jump of {@code strength} rises for: the solver's apex tick. */
    public static int risingTicks(double strength) {
        double v = (double) (float) strength;
        int t = 0;
        double d = drag(VERTICAL_DRAG, VANILLA_AIR_DRAG);
        while (v > 0) {
            v = (v - VANILLA_GRAVITY) * d;
            t++;
        }
        return t;
    }

    /** His vertical velocity once the rise ends: where the float takes him from (at or just below 0). */
    public static double apexVelocity(double strength) {
        double v = (double) (float) strength;
        double d = drag(VERTICAL_DRAG, VANILLA_AIR_DRAG);
        while (v > 0) v = (v - VANILLA_GRAVITY) * d;
        return v;
    }

    /** L1: the jump strength whose apex is {@code blocks}. Bisection: the apex rises with the strength. */
    public static double jumpStrengthFor(double blocks) {
        if (!(blocks > 0)) throw new IllegalArgumentException("a launch height must be above 0, was " + blocks);
        if (apexBlocks(MAX_JUMP_STRENGTH) < blocks) {
            throw new IllegalArgumentException("a launch of " + blocks + " blocks is past jump_strength's ceiling of "
                    + MAX_JUMP_STRENGTH);
        }
        double lo = 0, hi = MAX_JUMP_STRENGTH;
        for (int i = 0; i < 100; i++) {
            double mid = (lo + hi) / 2;
            if (apexBlocks(mid) < blocks) lo = mid; else hi = mid;
        }
        return hi;
    }

    /** The blocks he sinks over {@code ticks} of the float, from {@code vy0}. */
    public static double floatSink(double gravity, double airDrag, int ticks, double vy0) {
        double v = vy0;
        double y = 0;
        double d = drag(VERTICAL_DRAG, airDrag);
        for (int i = 0; i < ticks; i++) {
            y += v;
            v = (v - gravity) * d;
        }
        return -y;
    }

    /** The blocks he travels over {@code ticks} of the float, from rest, holding forward at a walk. */
    public static double floatSteer(double airDrag, int ticks) {
        double v = 0;
        double x = 0;
        double d = drag(HORIZONTAL_DRAG, airDrag);
        for (int i = 0; i < ticks; i++) {
            v += WALK_PUSH;
            x += v;
            v *= d;
        }
        return x;
    }

    /** L4: the air drag whose steer over {@code ticks} is {@code blocks}. The steer falls as the drag rises. */
    public static double airDragFor(double blocks, int ticks) {
        double most = floatSteer(0.0, ticks);
        double least = floatSteer(1.0 / (1.0 - HORIZONTAL_DRAG), ticks);   // all horizontal drag: one push a tick
        if (blocks > most || blocks < least) {
            throw new IllegalArgumentException(String.format(java.util.Locale.ROOT,
                    "a float of %d ticks steers between %.3f and %.3f blocks; %s cannot be reached", ticks, least, most, blocks));
        }
        double lo = 0, hi = 1.0 / (1.0 - HORIZONTAL_DRAG);
        for (int i = 0; i < 100; i++) {
            double mid = (lo + hi) / 2;
            if (floatSteer(mid, ticks) > blocks) lo = mid; else hi = mid;
        }
        return lo;
    }

    /** L4: the gravity whose sink over {@code ticks}, at {@code airDrag}, from {@code vy0}, is {@code blocks}. */
    public static double gravityFor(double blocks, double airDrag, int ticks, double vy0) {
        if (floatSink(MAX_GRAVITY, airDrag, ticks, vy0) < blocks || floatSink(MIN_GRAVITY, airDrag, ticks, vy0) > blocks) {
            throw new IllegalArgumentException("a float sink of " + blocks + " blocks over " + ticks
                    + " ticks is outside gravity's range");
        }
        double lo = MIN_GRAVITY, hi = MAX_GRAVITY;
        for (int i = 0; i < 100; i++) {
            double mid = (lo + hi) / 2;
            if (floatSink(mid, airDrag, ticks, vy0) < blocks) lo = mid; else hi = mid;
        }
        return lo;
    }
}
