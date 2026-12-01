package io.github.butterflysmp.rpg.core.accessory;

import java.util.ArrayList;
import java.util.List;

/**
 * THE BLINK'S CHARGES, AS ONE PURE STATE MACHINE (the seat's B2, 2026-12-01; Ben: "Levels 2 and 3 add one extra charge to it
 * for a total of 3"). {@code BlinkChargesTest} pins it as a table over ticks.
 *
 * <ul>
 *   <li><b>max</b> = Blink's level. A blink spends ONE charge; with none, no blink.
 *   <li><b>RECHARGE</b> (SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN): while below max, ONE recharge runs for
 *       {@code rechargeTicks} and returns ONE charge, and if still below max the next starts at the tick it returned. So
 *       charges come back one at a time; a recharge in progress is never restarted by a further blink.
 *   <li><b>max falls</b> below his charges: they are lowered to max. <b>max rises</b>: no jump, a recharge starts.
 * </ul>
 *
 * <p>LAZY: nothing is scheduled. Each read {@link #settle}s the state at the tick it is read, and reports the tick each charge
 * came back ({@link Settled#returnedAt}), so a returned charge is stamped with its own tick whenever it is first observed.
 * At level I this is exactly the old cooldown rule (one blink, held 1200 ticks): {@code b2_levelI_isTheOldCooldownRule}.
 *
 * <p>The state belongs to the PLAYER, held where the old cooldown was and for its lifetime (paper's {@code BlinkTomes}: cleared
 * on quit and by the selftest's clears, kept through death, unequip and re-equip). No persistence.
 */
public final class BlinkCharges {

    private BlinkCharges() {}

    /** No recharge running. */
    public static final long NONE = -1;

    /** His charges now, and the tick the running recharge ends ({@link #NONE} when none runs). */
    public record State(int charges, long rechargeEnd) {}

    /** A settled state and the tick each charge that came back did. */
    public record Settled(State state, List<Long> returnedAt) {
        public Settled {
            returnedAt = List.copyOf(returnedAt);
        }
    }

    /** A player never seen: full, nothing recharging. */
    public static State fresh(int max) {
        return new State(Math.max(0, max), NONE);
    }

    /** The state at tick {@code now}: charges lowered to {@code max}, every recharge ended by now returned, one started if owed. */
    public static Settled settle(State s, int max, int rechargeTicks, long now) {
        if (max < 1) throw new IllegalArgumentException("max charges must be 1 or more, was " + max);
        if (rechargeTicks < 1) throw new IllegalArgumentException("recharge_ticks must be 1 or more, was " + rechargeTicks);
        int charges = Math.min(s.charges(), max);
        long end = charges >= max ? NONE : s.rechargeEnd();
        List<Long> back = new ArrayList<>();
        while (charges < max && end != NONE && end <= now) {
            charges++;
            back.add(end);
            end = charges < max ? end + rechargeTicks : NONE;
        }
        if (charges < max && end == NONE) end = now + rechargeTicks;   // max rose: recharge, never jump
        return new Settled(new State(charges, end), back);
    }

    /** One blink at {@code now}, on a SETTLED state: one charge spent; a recharge starts only if none runs. */
    public static State spend(State settled, int max, int rechargeTicks, long now) {
        if (settled.charges() < 1) throw new IllegalStateException("no charge to spend");
        int charges = settled.charges() - 1;
        long end = settled.rechargeEnd() == NONE ? now + rechargeTicks : settled.rechargeEnd();
        return new State(charges, charges >= max ? NONE : end);
    }
}
