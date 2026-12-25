package io.github.butterflysmp.rpg.core.weapon;

import java.util.Optional;

/**
 * WHAT LETTING GO OF A SLINGSHOT DOES (S4, the seat's brief, 2026-12-06; F14 (a)). Pure: {@code paper} reads the hold
 * and his slots, and every DECISION is here.
 *
 * <pre>
 * Nothing BELOW_WIND   held fewer than wind_ticks: silent, and nothing is consumed (Ben: "no shot at all")
 * Nothing NO_AMMO      wound up, and the pick found no ammunition: a notice, nothing consumed
 * Shot                 wound up, with ammunition: exactly one item of it is spent and one projectile flies
 * </pre>
 *
 * <p><b>No force curve.</b> A bow's partial draw fires weaker; a slingshot below its wind-up fires nothing, and at or
 * above it the shot is whole however long he held. <b>The wind-up is checked first</b>, so a twitch with nothing to
 * shoot is silent rather than a notice about ammunition for an input he may not know he made, the order the bow's
 * {@code DrawRelease} keeps for the same reason.
 *
 * <p>(A {@code sealed interface} lists every kind of answer it permits, so a {@code switch} over one is checked for
 * missing cases by the compiler.)
 */
public sealed interface SlingshotRelease {

    record Nothing(Reason reason) implements SlingshotRelease {}

    enum Reason { BELOW_WIND, NO_AMMO }

    /** One shot, of the ammunition the pick chose, from the slot it names. */
    record Shot(AmmoPick.Picked picked) implements SlingshotRelease {}

    /**
     * @param heldTicks {@code PlayerStopUsingItemEvent.getTicksHeldFor()}, or the selftest RELEASE's ticks, as it COUNTS for
     *                  him ({@code RapidFire.counted}: itself, or 1.5 times itself while Gunslinger is on)
     * @param windTicks the slingshot's authored {@code wind_ticks}
     * @param picked    {@link AmmoPick#pick} over his slots at the release
     */
    static SlingshotRelease decide(double heldTicks, int windTicks, Optional<AmmoPick.Picked> picked) {
        if (heldTicks < windTicks) return new Nothing(Reason.BELOW_WIND);
        if (picked == null || picked.isEmpty()) return new Nothing(Reason.NO_AMMO);
        return new Shot(picked.get());
    }
}
