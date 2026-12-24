package io.github.butterflysmp.rpg.core.combat;

/**
 * THE BOW ENGINE'S FORCE (the Ranger rework, step 2, T4; the seat's F1 (a), F2 (b) and F4 (c), 2026-12-05).
 *
 * <p>Every bow authors {@code draw_ticks} N. At release with h ticks held, the force is vanilla's own power curve at
 * {@code h x 20 / N}: so a bow of N ticks reaches full force at N, and every bow's partial draw is the same fraction of
 * its own full draw that vanilla's bow would be. Ben, 2026-12-05, on per-bow draw times: <i>"1. We'll see if i like
 * A"</i>.
 *
 * <h2>THE CURVE IS READ, AND TRANSCRIBED IN ITS OWN ARITHMETIC</h2>
 *
 * <p>READ, javap, {@code BowItem.getPowerForTime(int)} on the 26.3 server jar ({@code 26.3-273-f9a9898}):
 *
 * <pre>
 *  0: iload_0; i2f; ldc 20.0f; fdiv; fstore_1        f = ticks / 20f
 *  6: fload_1; fload_1; fmul; fload_1; fconst_2; fmul; fadd; ldc 3.0f; fdiv; fstore_1   f = (f*f + f*2) / 3
 * 17: fload_1; fconst_1; fcmpl; ifle 25; fconst_1; fstore_1                              f = min(f, 1)
 * </pre>
 *
 * <p>{@link #powerForTime} is that, in {@code float}, taking the (possibly fractional) scaled time where vanilla takes an
 * int. At N = 20 the scaled time IS h, exactly, so this force equals vanilla's at every h ({@code BowForceTest} asserts
 * the equality bit for bit, h = 0 to 60).
 *
 * <h2>THE THRESHOLD IS READ TOO</h2>
 *
 * <p>READ, the same jar, {@code BowItem.releaseUsing} offsets 44 to 60: {@code getPowerForTime; fstore 8; fload 8; f2d;
 * ldc2_w 0.1d; dcmpg; ifge 61; iconst_0; ireturn}. So a release fires when {@code (double) force >= 0.1} and is NOTHING
 * below it: no shot, no round, nothing consumed. {@link #fires} is that comparison, in that order of widening.
 *
 * <p><b>A TRANSCRIPTION AGES LIKE ONE.</b> Our release clears the active item (the Plume's lever, now every bow's), so
 * {@code BowItem.releaseUsing} never runs and neither does vanilla's own gate. If a Paper update moves the curve or the
 * 0.1, this file does not move with it and no test here fails: the upgrade procedure's re-read is what would notice.
 */
public final class BowForce {

    private BowForce() {}

    /** Vanilla's full draw, {@code BowItem.MAX_DRAW_DURATION} and the {@code 20.0f} in getPowerForTime (READ). */
    public static final int VANILLA_DRAW_TICKS = 20;

    /** The force below which {@code BowItem.releaseUsing} fires nothing: {@code ldc2_w 0.1d} (READ). */
    public static final double MIN_FORCE = 0.1d;

    /**
     * The force of a release after {@code heldTicks} on a bow whose full draw is {@code drawTicks}: vanilla's curve at
     * {@code heldTicks x 20 / drawTicks}, clamped at 1. Zero for a hold of zero or less.
     *
     * <p>{@code heldTicks} is a double since 2026-12-24 (Gunslinger): a faster draw COUNTS each held tick more than once
     * ({@code RapidFire.counted}), and 5 ticks counted as 7.5 are priced as 7.5. A whole number gives the bits it always gave.
     */
    public static float force(double heldTicks, int drawTicks) {
        if (drawTicks <= 0) throw new IllegalArgumentException("draw_ticks must be > 0, got: " + drawTicks);
        if (heldTicks <= 0) return 0.0f;
        return powerForTime((float) heldTicks * (float) VANILLA_DRAW_TICKS / drawTicks);
    }

    /** {@code BowItem.getPowerForTime}, transcribed in float (the javadoc above), at a scaled tick count. */
    static float powerForTime(float ticks) {
        float f = ticks / 20.0f;
        f = (f * f + f * 2.0f) / 3.0f;
        if (f > 1.0f) f = 1.0f;
        return f;
    }

    /** Does a release at this force fire? {@code (double) force >= 0.1d}, as {@code releaseUsing} compares (READ). */
    public static boolean fires(float force) {
        return (double) force >= MIN_FORCE;
    }

    /** The fewest ticks held that fire on a bow of {@code drawTicks}. Computed from {@link #force}, never stored. */
    public static int thresholdTicks(int drawTicks) {
        int h = 0;
        while (!fires(force(h, drawTicks))) h++;
        return h;
    }
}
