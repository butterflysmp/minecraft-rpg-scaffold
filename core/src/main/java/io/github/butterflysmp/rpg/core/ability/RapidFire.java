package io.github.butterflysmp.rpg.core.ability;

import java.util.Locale;

/**
 * FASTER RANGED WEAPONS FOR A TIME, the pure half (Gunslinger, update 8 piece l, 2026-12-24). BEN: "Increases rate of fire of all
 * ranged weapons by 50%"; "lasts 6 seconds"; asked what it speeds up, "Bow and slingshot draw speed, crossbow rate of fire".
 *
 * <p>A RATE of 1.5 is "+50%": a draw counts each held tick 1.5 times, and a shot's cooldown is divided by 1.5. The numbers
 * are the ability file's ({@link CastSpec.RapidFire}); {@link RapidFires} holds who has it on.
 */
public final class RapidFire {

    private RapidFire() {}

    /** Nobody's rate but a player's with it on: every draw and every cooldown exactly as authored. */
    public static final double NORMAL = 1.0;

    /**
     * ONE PLAYER'S RUN: on from {@code startTick} (the cast's own tick) for {@code endTick - startTick} ticks, so
     * {@code endTick} itself is already off. It is read against the clock, so it ends on time whether or not the task that
     * takes it down has run yet.
     */
    public record State(long startTick, long endTick, double rate) {
        public boolean on(long tick) {
            return tick >= startTick && tick < endTick;
        }
    }

    public static State start(long tick, CastSpec.RapidFire spec) {
        return new State(tick, tick + spec.durationTicks(), NORMAL + spec.bonus());
    }

    /**
     * What {@code heldTicks} of a draw COUNT as at {@code rate}, against the weapon's unchanged draw_ticks or wind_ticks.
     * Never rounded: 5 held ticks at 1.5 are 7.5, and the draw's own arithmetic takes the 7.5.
     */
    public static double counted(int heldTicks, double rate) {
        return heldTicks * rate;
    }

    /**
     * A shot's cooldown at {@code rate}: divided by it, to the nearest whole tick, a half UP (at 1.5 no whole cooldown ever
     * lands on a half). Never below 1, never below {@code castFloor} (the cast shape's own minimum), and never longer than it
     * was. A cooldown of 0 is a weapon with no interval (every draw), and stays 0.
     */
    public static int cooldownTicks(int cooldownTicks, double rate, int castFloor) {
        if (!(rate >= NORMAL)) throw new IllegalArgumentException("a rate of fire must be 1 or more, was " + rate);
        if (cooldownTicks <= 0 || rate == NORMAL) return cooldownTicks;
        long faster = Math.max(Math.round(cooldownTicks / rate), Math.max(1, castFloor));
        return (int) Math.min(cooldownTicks, faster);
    }

    /** What a release's trace line says of the rate it was counted at: nothing at {@link #NORMAL}, so those lines never moved. */
    public static String traced(double rate) {
        return rate == NORMAL ? "" : String.format(Locale.ROOT, " rate=%.3f", rate);
    }

    public static String startLine(String player, State state) {
        return String.format(Locale.ROOT, "RAPIDFIRE start player=%s t=%d until=%d rate=%.3f", player, state.startTick(),
                state.endTick(), state.rate());
    }

    public static String endLine(String player, long tick, String why) {
        return "RAPIDFIRE end player=" + player + " t=" + tick + " why=" + why;
    }
}
