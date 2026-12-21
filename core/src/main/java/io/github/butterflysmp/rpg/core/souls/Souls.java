package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;

import java.util.Locale;

/**
 * SOULS (the seat's brief of 2026-11-28; Ben: "Let's start work on Souls and the Undead element"). A second resource bar
 * beside mana that some abilities cost ("1. Correct"), held by players wearing Soul Bank or slotting Soul Vessel (U2:
 * no element gives souls), gained by kills while soul harvesting is above 0, never drained, kept on death and logout.
 *
 * <p>The constants and the pure rules every other souls class reads. <b>Whole numbers only</b> (S1): every figure a
 * player or a trace line sees goes through {@link #whole}.
 */
public final class Souls {

    private Souls() {}

    /** The pool id (S1): {@link ResourceCost#SOULS}, one constant, so the bar, the gain and a cost cannot drift apart. */
    public static final String RESOURCE = ResourceCost.SOULS;

    /*
     * THE UNDEAD ELEMENT'S BASE IS DELETED (the seat's U2, 2026-11-29). BEN: "Being Undead should give you 1 Soul
     * Harvesting and 20 max Souls. Actually make these both Fragments", and "6. Yes" to "as fragments nothing about souls
     * is automatic and this replaces 'Undead players have 20 base'". So no element gives souls: an Undead player with
     * neither fragment has max 0 and harvesting 0. Max souls is Soul Bank and Soul Vessel; harvesting is the held weapon
     * and Reaper (PlayerHealthSystem's one souls reconcile). Deleted, not left dormant.
     */

    /**
     * S4: the souls one credited kill grants at this harvesting, {@code floor(harvesting)}; 0 at or below 0 and for a
     * non-finite value. BEN: "Kills while you have x>0 soul harvesting", "(Every kill grants 1 soul)".
     */
    public static int perKill(double harvesting) {
        if (!Double.isFinite(harvesting) || harvesting <= 0) return 0;
        return (int) Math.floor(harvesting);
    }

    /** A souls figure as the player and the trace see it: a whole number, rounded half up. */
    public static long whole(double souls) {
        return Math.round(souls);
    }

    /** A stat figure for a trace line: a whole number when it is one, else three places. */
    static String num(double v) {
        return v == Math.rint(v) && Math.abs(v) < 1e15 ? Long.toString((long) v) : String.format(Locale.ROOT, "%.3f", v);
    }

    /**
     * The S4 trace line, for every gain and every refusal that reached the harvesting check (a refusal reads
     * {@code after == before}).
     */
    public static String gainLine(String player, String victim, double harvesting, double before, double after,
                                  double max, long tick) {
        return "SOULS gain player=" + player + " victim=" + victim + " harvesting=" + num(harvesting)
                + " before=" + whole(before) + " after=" + whole(after) + " max=" + whole(max) + " tick=" + tick;
    }

    /**
     * SOUL SIPHON'S trace line (the seat's brief of 2026-12-20, F5), written for every roll, one that does not pay too, so a
     * gate can tell "did not proc" from "did not run". The pool's movement is the {@link #gainLine} that follows it.
     */
    public static String siphonLine(String player, SoulSiphon.Roll roll, long tick) {
        return "SOULS siphon player=" + player + " level=" + roll.level()
                + " roll=" + String.format(Locale.ROOT, "%.3f", roll.draw())
                + " chance=" + String.format(Locale.ROOT, "%.3f", roll.chance())
                + " paid=" + roll.paid() + " extra=" + roll.extra() + " tick=" + tick;
    }

    /** The S2 trace line: his current lowered to a fallen max, once. */
    public static String clampLine(String player, double before, double after, double max, long tick) {
        return "SOULS clamp player=" + player + " before=" + whole(before) + " after=" + whole(after)
                + " max=" + whole(max) + " tick=" + tick;
    }
}
