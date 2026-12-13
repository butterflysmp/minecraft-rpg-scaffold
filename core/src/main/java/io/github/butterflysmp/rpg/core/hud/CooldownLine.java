package io.github.butterflysmp.rpg.core.hud;

/**
 * A COOLDOWN LINE: an action-bar line that tells the player how long until something is ready (the cooldown-lines brief,
 * the seat, 2026-12-12, L1 and L2). There are three: the Ability Stone's "ready in" line, a magazine's "Reloading -- Ns",
 * and a named weapon trigger's "ready in" line. Ben, 2026-12-12: "I want every cooldown to show no matter how long it has
 * left but only show for 0.5s and the timer should update while it occupies the action bar".
 *
 * <ul>
 *   <li>It holds the bar {@link #HOLD_TICKS}, or what remains if that is less, and at least 1 ({@link #holdTicks}).</li>
 *   <li>ITS TIMER IS LIVE: while it holds the bar it is redrawn every {@link #REFRESH_TICKS} from what really remains
 *       ({@link ActionBarHolds.Countdown}), and when it ends, by time or because the thing came ready, the stats line is
 *       drawn at the next refresh, not at the stats bar's next 10-tick beat.</li>
 * </ul>
 *
 * <p>Every other notice keeps {@link NoticeHolds#HOLD_TICKS} or its own time. Ticks are SERVER ticks: 10 is 0.5 s at 20
 * TPS. The words are the ones these lines had before; only how long they stay, and that they count, is new.
 */
public final class CooldownLine {

    private CooldownLine() { }

    /** L2: ticks a cooldown line holds the bar at most. BEN 2026-12-12: "only show for 0.5s". */
    public static final int HOLD_TICKS = 10;

    /** L2: a live cooldown line is redrawn at least this often while it holds the bar: "the timer should update". */
    public static final int REFRESH_TICKS = 2;

    /** L2: how long a cooldown line with {@code remaining} ticks to go holds the bar: the smaller of 10 and that, at least 1. */
    public static int holdTicks(long remaining) {
        return (int) Math.max(1, Math.min(HOLD_TICKS, remaining));
    }

    /** {@code " -- ready in 4.9s"}: the Ability Stone's line after the ability's name, and L3's after the trigger's. */
    public static String readyIn(long remaining) {
        return " -- ready in %.1fs".formatted(remaining / 20.0);
    }

    /** {@code "Reloading -- 2.4s"}: a magazine's line while a reload runs. */
    public static String reloading(long remaining) {
        return "Reloading -- %.1fs".formatted(remaining / 20.0);
    }
}
