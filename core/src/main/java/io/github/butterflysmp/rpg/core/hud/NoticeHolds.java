package io.github.butterflysmp.rpg.core.hud;

/**
 * How long an action-bar notice owns the bar ({@link ActionBarHolds}), for every notice that did not hold it before
 * 2026-12-12. Ben, 2026-12-12: "The next thing we can do is all cooldown messages showing up at the action bar. A big
 * problem currently is the action bar stats (hp defense etc) all override the cooldowns almost instantly and they become
 * unreadable." It follows his ruling of 2026-11-14 for the pickaxe: "Is it possible to have the pickaxe message over ride
 * the action bar for 1.5s".
 *
 * <p>The four notices that held the bar before this (the pickaxe's DENIED, {@code MiningNotices.DENIED_HOLD_TICKS}; the
 * ride's "Press Shift to dismount", {@code ride.notice_ticks}; the waypoint channel line; the dev fight's revive line)
 * keep their own authored times. Ticks are SERVER ticks: 30 is 1.5 s at 20 TPS.
 */
public final class NoticeHolds {

    private NoticeHolds() { }

    /**
     * H2: ticks a notice holds the bar. SEAT PLACEHOLDER 2026-12-12 following Ben's 1.5s for the pickaxe, OPEN FOR BEN.
     */
    public static final int HOLD_TICKS = 30;

    /**
     * H3: A COOLDOWN LINE NEVER OUTLASTS ITS COOLDOWN. A notice saying an ability is ready in {@code remaining} ticks holds
     * the smaller of {@link #HOLD_TICKS} and {@code remaining}, and at least 1 (a hold needs a tick). Its text is fixed
     * when it is sent; it does not count down while held.
     */
    public static int forCooldown(long remaining) {
        return (int) Math.max(1, Math.min(HOLD_TICKS, remaining));
    }
}
