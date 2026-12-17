package io.github.butterflysmp.rpg.core.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * H2 and H3 of the notice-holds brief (the seat, 2026-12-12), for Ben's "all cooldown messages showing up at the action
 * bar ... the action bar stats ... override the cooldowns almost instantly and they become unreadable".
 *
 * <p>Staging: the remainders 100, 31, 30, 29, 8, 1, 0, -1 and a long past {@code int} straddle both edges of the cap
 * (30) and the floor (1), so a {@code min}/{@code max} swap, a dropped floor or an off-by-one at either edge has
 * nowhere to hide.
 */
class NoticeHoldsTest {

    @Test
    void h2_aNoticeHoldsTheBarForThirtyTicks() {
        // SEAT PLACEHOLDER 2026-12-12 following Ben's 1.5 s for the pickaxe, OPEN FOR BEN.
        assertEquals(30, NoticeHolds.HOLD_TICKS);
    }

    // RESTATED 2026-12-12 (the cooldown-lines brief, L2): h3_aCooldownLineNeverOutlastsItsCooldown pinned
    // NoticeHolds.forCooldown, min(30, remaining) at least 1 (100 -> 30, 8 -> 8, 0 -> 1). It is retired: a cooldown line
    // holds min(10, remaining) at least 1, pinned by CooldownLineTest.l2_aCooldownLineHoldsTenOrWhatRemains_andAtLeastOne
    // (100 -> 10, 6 -> 6, 0 -> 1).
}
