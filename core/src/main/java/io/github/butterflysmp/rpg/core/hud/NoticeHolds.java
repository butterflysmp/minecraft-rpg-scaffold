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

    // H3's forCooldown (the smaller of 30 and what remains, text fixed) was RETIRED 2026-12-12 by the cooldown-lines brief:
    // a COOLDOWN LINE now holds the smaller of 10 and what remains, and counts down while it holds ({@link CooldownLine}).
    // BEN 2026-12-12: "only show for 0.5s and the timer should update while it occupies the action bar".
}
