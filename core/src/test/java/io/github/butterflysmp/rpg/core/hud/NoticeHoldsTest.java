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

    @Test
    void h3_aCooldownLineNeverOutlastsItsCooldown() {
        // The brief's three executed rows.
        assertEquals(30, NoticeHolds.forCooldown(100), "remaining 100 holds 30");
        assertEquals(8, NoticeHolds.forCooldown(8), "remaining 8 holds 8");
        assertEquals(1, NoticeHolds.forCooldown(0), "remaining 0 holds 1");
        assertEquals(1, NoticeHolds.forCooldown(-1), "remaining less than 0 holds 1");
        // The edges.
        assertEquals(30, NoticeHolds.forCooldown(31));
        assertEquals(30, NoticeHolds.forCooldown(30));
        assertEquals(29, NoticeHolds.forCooldown(29));
        assertEquals(1, NoticeHolds.forCooldown(1));
        assertEquals(30, NoticeHolds.forCooldown(Long.MAX_VALUE), "a remainder past int is capped, never wrapped");
        assertEquals(1, NoticeHolds.forCooldown(Long.MIN_VALUE));
    }
}
