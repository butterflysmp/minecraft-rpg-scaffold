package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;

import java.util.Locale;
import java.util.Map;

/**
 * SOULS (the seat's brief of 2026-11-28; Ben: "Let's start work on Souls and the Undead element"). A second resource bar
 * beside mana that some abilities cost ("1. Correct"), held by Undead players and by players wearing Soul Bank, gained
 * by kills while soul harvesting is above 0, never drained, kept on death and logout.
 *
 * <p>The constants and the pure rules every other souls class reads. <b>Whole numbers only</b> (S1): every figure a
 * player or a trace line sees goes through {@link #whole}.
 */
public final class Souls {

    private Souls() {}

    /** The pool id (S1): {@link ResourceCost#SOULS}, one constant, so the bar, the gain and a cost cannot drift apart. */
    public static final String RESOURCE = ResourceCost.SOULS;

    /** The element whose players hold a base of souls (BEN: "Undead element players have 20 base"). */
    public static final String UNDEAD = "undead";

    /** BEN: "Undead element players have 20 base and can be increased. Other element players have 0 to start". */
    public static final double UNDEAD_BASE = 20.0;

    /** The key of the element's base among the max-souls modifiers. Disjoint from Soul Bank's {@code soulbank:<SLOT>}. */
    public static final String ELEMENT_SOURCE = "element:" + UNDEAD;

    /**
     * S2: the max-souls source his profile's ELEMENT gives: {@code element:undead -> 20} for undead, and NOTHING (absent,
     * not 0) for every other element and for no element. Merged into the one max-souls reconcile with Soul Bank's map.
     */
    public static Map<String, Double> elementBaseSources(String elementId) {
        return UNDEAD.equals(elementId) ? Map.of(ELEMENT_SOURCE, UNDEAD_BASE) : Map.of();
    }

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

    /** The S2 trace line: his current lowered to a fallen max, once. */
    public static String clampLine(String player, double before, double after, double max, long tick) {
        return "SOULS clamp player=" + player + " before=" + whole(before) + " after=" + whole(after)
                + " max=" + whole(max) + " tick=" + tick;
    }
}
