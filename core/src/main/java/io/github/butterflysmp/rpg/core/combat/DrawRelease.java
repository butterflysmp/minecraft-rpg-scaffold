package io.github.butterflysmp.rpg.core.combat;

/**
 * WHAT LETTING GO OF A BOW DOES: nothing, or a shot at a force (the Ranger rework, step 2, T4, 2026-12-05).
 *
 * <p>Every bow's release, as arithmetic. {@code paper} reads a live player and dispatches; every DECISION is here, where
 * a test reaches it without a server.
 *
 * <pre>
 * Nothing   below vanilla's 0.1 force (silent), or a store that cannot pay for one round (a notice)
 * Shot      ONE release at {@link BowForce#force}: one arrow, or the Dragon's Plume's 1/3/5 past full draw
 * </pre>
 *
 * <h2>WHAT THIS REPLACED, ON THE RECORD</h2>
 *
 * <p>Until 2026-12-05 a release below 20 ticks was a TAP: one of three bands (R4''': 9 / 17 / 26 literal damage, no
 * homing, speeds 0.5 / 1.3 / 2.2), which Ben described as <i>"a way of making our arrows simulate the decreased damage
 * that comes from a less than full charge from a vanilla bow shot. If there's a way to make this more realistic i'd like
 * that too"</i>. The seat's F5 (2026-12-05): the tap bands, their speeds and their cooldowns GO, and the real force
 * replaces them. Its derivation, the floor margin against the taps and the band boundaries are in this file's history
 * at {@code 2a7baab4} and in {@code PLAN-dragons-plume.md}; they priced a mechanism that no longer exists.
 *
 * <h2>THE ORDER OF THE TWO REFUSALS IS KEPT</h2>
 *
 * <p>The threshold is checked FIRST, so a twitch below 0.1 on an empty store is silent rather than a notice about
 * ammunition for an input he may not know he made. Unchanged from the tap-era rule.
 */
public sealed interface DrawRelease {

    /** A release that fires nothing at all, and WHY: the two reasons want different handling. */
    record Nothing(Reason reason) implements DrawRelease {}

    /** Why a release fired nothing. */
    enum Reason {
        /** Below vanilla's 0.1 force ({@link BowForce#fires}). Silent: nothing happened, and nothing should be said. */
        BELOW_THRESHOLD,
        /** The store cannot pay for even one round. */
        NO_ROUNDS
    }

    /**
     * One release that fires.
     *
     * @param force  {@link BowForce#force} of the hold: the projectile's damage and speed are the authored values x this
     * @param step   the Dragon's Plume's charge step past full draw (1 to 3), 0 on any other release. Carried because it
     *               is what the charge-tick sound announced, for the tracker's comparison
     * @param arrows how many arrows, and so how many rounds: 1, or {@code DrawCharge.arrowsForStep(step)}
     */
    record Shot(float force, int step, int arrows) implements DrawRelease {}

    /**
     * THE WHOLE RELEASE DECISION.
     *
     * @param heldTicks       {@code PlayerStopUsingItemEvent.getTicksHeldFor()}, as it COUNTS for him ({@code
     *                        RapidFire.counted}: itself, or 1.5 times itself while Gunslinger is on)
     * @param drawTicks       the bow's authored {@code draw_ticks}
     * @param roundsRemaining the LIVE store, {@code QuiverState.roundsRemaining()}
     * @param chargeFan       does this bow author the 1/3/5 charge past full draw (only the Dragon's Plume does)
     */
    static DrawRelease decide(double heldTicks, int drawTicks, int roundsRemaining, boolean chargeFan) {
        float force = BowForce.force(heldTicks, drawTicks);
        if (!BowForce.fires(force)) return new Nothing(Reason.BELOW_THRESHOLD);
        if (roundsRemaining < 1) return new Nothing(Reason.NO_ROUNDS);
        if (!chargeFan) return new Shot(force, 0, 1);
        int step = DrawCharge.affordableStep(DrawCharge.stepsFor(heldTicks, drawTicks), roundsRemaining);
        if (step < 1) return new Shot(force, 0, 1);
        return new Shot(force, step, DrawCharge.arrowsForStep(step));
    }
}
