package io.github.butterflysmp.rpg.core.hud;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;

import java.util.UUID;

/**
 * A HELD PRESS (update 3, PR "B", 2026-12-17). Ben chose, from a list, to have this fixed: "a held fast staff keeps its
 * cooldown line on screen". A held right click reaches the server as a stream of presses about 4 ticks apart, so on a
 * 16-tick staff the press refused at 4 started the weapon cooldown line, it held 10 ticks, and it started again 4 ticks
 * after the next fire: the line covered the stats line for most of every shot.
 *
 * <p><b>THE RULE IS A SEAT PLACEHOLDER, 2026-12-17, OPEN FOR BEN</b> (the seat's R1; HOW it is fixed is not Ben's words):
 * a refused weapon press that is part of a HELD stream starts no weapon cooldown line; a fresh click does, as before. A
 * press is HELD when the same player's previous weapon-trigger press, fired or refused, was at most
 * {@link #HELD_GAP_TICKS} server ticks before it. Every press is recorded, a fired one too: the fire at tick 0 is what
 * makes the refused press at tick 4 a held one.
 *
 * <p>WHERE THE LAST PRESS IS KEPT: in the shared {@link CooldownTracker}, under {@link #KEY}, as the notice throttles are.
 * Each press triggers the key for {@code HELD_GAP_TICKS + 1} ticks, so the key is still live exactly when the previous
 * press was at most {@code HELD_GAP_TICKS} ago. That bounds it by the tracker's own quit sweep (an over entry is dropped
 * at a quit), and it is never saved: a restart forgets it, which is "no previous press".
 */
public final class HeldPress {

    private HeldPress() { }

    /**
     * The longest gap, in SERVER ticks, between two presses of one held stream. SEAT PLACEHOLDER, 2026-12-17, OPEN FOR
     * BEN. The held right-click streams this repo recorded with {@code /rpg firerate} (GATE-boltor, GATE-breacher,
     * GATE-living-lantern) read every gap at 4 ticks: count, window and a 4.00 mean agree. A clicking hand can also press
     * 3 ticks apart (GATE-knell-beam's mixed sample), and such a press also counts as held.
     */
    public static final int HELD_GAP_TICKS = 6;

    /** The tracker key the last press is kept under. Its own key: no ability id starts with two underscores. */
    public static final String KEY = "__weapon_last_press";

    /** A gap that stands for "no previous press": larger than any real gap, so never held. */
    public static final long NO_PREVIOUS = Long.MAX_VALUE;

    /** How long the key lives after a press: one tick more than the gap, so a gap of exactly HELD_GAP_TICKS reads live. */
    static final int MEMORY_TICKS = HELD_GAP_TICKS + 1;

    /** THE DECISION, a pure function: is a press {@code gapTicks} after the same player's previous one part of a hold? */
    public static boolean isHeld(long gapTicks) {
        return gapTicks <= HELD_GAP_TICKS;
    }

    /**
     * Record this press for {@code player} and answer whether it is HELD, from the press before it. Call it ONCE per
     * weapon-trigger press, fired or refused, before the cooldown line is decided.
     */
    public static boolean press(CooldownTracker cooldowns, UUID player) {
        long remaining = cooldowns.ticksRemaining(player, KEY);   // 0 when absent or over
        // The key was set MEMORY_TICKS long at the previous press, so what remains of it says how long ago that was.
        long gap = remaining > 0 ? MEMORY_TICKS - remaining : NO_PREVIOUS;
        cooldowns.trigger(player, KEY, MEMORY_TICKS);
        return isHeld(gap);
    }
}
