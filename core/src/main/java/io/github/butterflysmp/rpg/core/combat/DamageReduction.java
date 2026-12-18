package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.summon.SoulBond;

import java.util.Locale;

/**
 * THE MELEE ULTIMATE'S REDUCTION, the rule (the seat's groundwork brief, 2026-12-15, A1 to A4 and A8). Pure.
 *
 * <p>Ben: <i>"a flat 80% damage reduction to non environmental damage ... this will be the case for ever Melee ultimate we
 * make in the future"</i>, and later, which wins: <i>"The 80% damage reduction should not work on the storm."</i>
 *
 * <p><b>ONE SORT, NOT TWO (A1).</b> The source is {@link SoulBond#classify}'s, the same sort Soul Bond's redirect reads,
 * left where it is: the rule reads it, and nothing here re-derives who dealt a hit.
 *
 * <p>The fraction is never a constant here: it is melee.yml's {@code ultimate_damage_reduction} (A6), carried by the live
 * state ({@link DamageReductions}).
 */
public final class DamageReduction {

    private DamageReduction() {}

    /** The content key, named in every refusal. */
    public static final String KEY = "ultimate_damage_reduction";

    /**
     * A2 and A3: is a hit of this sort and origin cut? MOB and OTHER_PLAYER only, and never a hit declared environmental
     * (the Storm), whoever its dealer is.
     */
    public static boolean cuts(SoulBond.Source source, HitOrigin origin) {
        if (origin == HitOrigin.DECLARED_ENVIRONMENT) return false;
        return source == SoulBond.Source.MOB || source == SoulBond.Source.OTHER_PLAYER;
    }

    /** A2: the hit as it lands on him while a reduction of {@code fraction} is live: {@code amount x (1 - fraction)}, or unchanged. */
    public static double cut(double fraction, SoulBond.Source source, HitOrigin origin, double amount) {
        return cuts(source, origin) ? amount * (1.0 - fraction) : amount;
    }

    /** A6: a fraction is 0 to 1 inclusive; anything else (NaN and the infinities included) is refused by name. */
    public static double fraction(double value) {
        if (!(value >= 0.0 && value <= 1.0)) {
            throw new IllegalArgumentException(KEY + " is a fraction from 0 to 1, was " + value);
        }
        return value;
    }

    /** A8: {@code REDUCTION victim=<name> source=<sort> in=<before> out=<after>}, one per cut hit, no tick. */
    public static String traceLine(String victim, SoulBond.Source source, double in, double out) {
        return String.format(Locale.ROOT, "REDUCTION victim=%s source=%s in=%.3f out=%.3f", victim, source.token(), in, out);
    }
}
