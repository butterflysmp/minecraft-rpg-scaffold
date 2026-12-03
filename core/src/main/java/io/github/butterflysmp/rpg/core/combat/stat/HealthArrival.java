package io.github.butterflysmp.rpg.core.combat.stat;

import java.util.Locale;
import java.util.OptionalDouble;

/**
 * WHAT A PLAYER ARRIVES WITH, at a join or a respawn (the seat's H2, 2026-12-03). BEN, asked whether login health should
 * be full or what he logged out with: <i>"B, what you log out with."</i> The seat's assumption, not objected to: a
 * respawn after death is at full.
 *
 * <p>ONE PURE FUNCTION, {@link #arrival}: the target ({@code OptionalDouble.empty()} meaning FULL, which is his max,
 * whatever his max is), capped at his max, then the net change his health took between the register and the restore,
 * clamped to 0..max. <b>100 is not special anywhere in it</b>: {@code CombatantStats.DEFAULT_PLAYER_BASE} is only what
 * the register starts him at before his max is known.
 *
 * <p>{@code OptionalDouble} is a box that holds one {@code double} or nothing; here "nothing" means FULL.
 */
public final class HealthArrival {

    private HealthArrival() {}

    /** Why he is being restored. Its lower-case name is the line's {@code cause=} field. */
    public enum Cause {
        /** A login. The target is his saved health, or FULL if none was saved. */
        JOIN,
        /** A respawn after death. The target is always FULL. */
        RESPAWN;

        public String field() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * {@code min(target, max)}, FULL meaning {@code max}; then {@code net} carried onto it; then clamped to 0..max.
     *
     * <p>A target that is not a finite number reads as FULL: the profile file is hand-editable, and a NaN carried into
     * {@code CombatantStats.setCurrent} would survive its clamp ({@code Math.min} of NaN is NaN).
     */
    public static double arrival(OptionalDouble target, double max, double netChangeSinceRegister) {
        double base = target.isPresent() && Double.isFinite(target.getAsDouble())
                ? Math.min(target.getAsDouble(), max)
                : max;
        return Math.max(0.0, Math.min(max, base + netChangeSinceRegister));
    }

    /** {@link #arrival} of the window's net, except that a man who died in the window stays dead: 0. */
    public static double resolve(OptionalDouble target, double max, ArrivalWindow window) {
        if (window.died()) return 0.0;
        return arrival(target, max, window.net());
    }

    /**
     * The ONE line a restore writes, by named fields:
     * {@code HEALTH ARRIVAL player=<name> cause=<join|respawn> target=<v|full> max=<m> net=<n> result=<r> tick=<t>}.
     * Numbers to three places, the selftest's {@code HEALTH} line's format.
     */
    public static String line(String player, Cause cause, OptionalDouble target, double max, double net, double result,
                              long tick) {
        return "HEALTH ARRIVAL player=" + player + " cause=" + cause.field()
                + " target=" + (target.isPresent() ? fmt(target.getAsDouble()) : "full")
                + " max=" + fmt(max) + " net=" + fmt(net) + " result=" + fmt(result) + " tick=" + tick;
    }

    /**
     * The line that reads back the hearts the restore rendered, by named fields:
     * {@code HEALTH ARRIVAL RENDER player=<name> current=<c> max=<m> vanillaHealth=<h> vanillaMax=<vm> tick=<t>}. The
     * vanilla pair is READ off the player after the render, never computed here.
     */
    public static String renderLine(String player, double current, double max, double vanillaHealth, double vanillaMax,
                                    long tick) {
        return "HEALTH ARRIVAL RENDER player=" + player + " current=" + fmt(current) + " max=" + fmt(max)
                + " vanillaHealth=" + fmt(vanillaHealth) + " vanillaMax=" + fmt(vanillaMax) + " tick=" + tick;
    }

    public static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }
}
