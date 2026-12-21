package io.github.butterflysmp.rpg.core.combat;

/**
 * THE BURN POOL (Ben, 2026-12-20): the damage a Scorch or a Wither still owes its victim, and how many ticks are left
 * to pay it in. Scorch and Wither run this one rule, each with its own share, period and duration.
 *
 * <pre>
 *   a hit adds     share x (1 + Mana Burn percent / 100) x the hit's damage after Defense   ({@link #added})
 *                  and sets the ticks left back to duration / period                       ({@link #add})
 *   a tick deals   pool / ticks left, and takes it off the pool                            ({@link #nextTick})
 *   the last tick  deals everything that is left, so the pool is empty when the burn ends
 * </pre>
 *
 * <p>Ben's words: <i>"Each fire-element hit adds 30% of its damage to a burn pool on the victim. Use the hit's damage
 * after Defense and including crits, not clamped to the victim's remaining health. Once a second, deal (pool / seconds
 * remaining) and subtract it from the pool. Duration is 6 seconds; first tick 1 second after the hit. A new fire hit
 * adds to the pool and resets the duration to 6 seconds."</i> And for Wither: <i>"Same pool rule: 40% of the hit, paid
 * every 2 seconds over 10 seconds (5 ticks)."</i>
 *
 * <p>Pure and immutable: every method returns a NEW pool. The STATE (one pool per victim, the clock, the credit) lives
 * in {@code paper/adapter/DotStatus}; this is only the arithmetic, so it is testable without a server.
 *
 * <p>For Ben: a "record" is a small Java class that only holds values, declared in one line; this one holds two.
 *
 * @param pool      the damage still owed
 * @param ticksLeft how many ticks are left to pay it in; 0 means the burn is over
 */
public record BurnPool(double pool, int ticksLeft) {

    /** No burn at all. */
    public static final BurnPool EMPTY = new BurnPool(0.0, 0);

    /**
     * What a hit that dealt {@code dealt} adds to a pool: {@code share x (1 + manaBurnPercent / 100) x dealt}, or 0 for a
     * hit that dealt nothing (a heal, an absorbed hit). {@code dealt} is the hit's damage AFTER Defense, crit included,
     * NOT clamped to the victim's remaining health ({@code DamageOutcome.dealt()}). Mana Burn's percent is 0 for every
     * hit but a player's with the enchant, and always 0 for Wither.
     */
    public static double added(double share, double manaBurnPercent, double dealt) {
        if (!(dealt > 0)) return 0.0;
        return share * (1 + manaBurnPercent / 100.0) * dealt;
    }

    /**
     * How many ticks a window of {@code durationTicks} pays in, at one tick every {@code periodTicks}: rounded UP, so a
     * window that is not a whole number of periods still pays (the loader refuses such a window in content; only the
     * dev {@code /rpg apply} can author one). 6 for Scorch's 120 at 20; 5 for Wither's 200 at 40. 0 for no window.
     */
    public static int ticksFor(int durationTicks, int periodTicks) {
        if (periodTicks <= 0) throw new IllegalArgumentException("a burn's period must be positive, was " + periodTicks);
        if (durationTicks <= 0) return 0;
        return (durationTicks + periodTicks - 1) / periodTicks;
    }

    /** This pool with {@code amount} added and its ticks left set back to {@code ticksPerWindow} (a re-hit, R3). */
    public BurnPool add(double amount, int ticksPerWindow) {
        return new BurnPool(pool + amount, ticksPerWindow);
    }

    /** What the next tick deals: {@code pool / ticksLeft}, and the WHOLE pool on the last tick. 0 when it is over. */
    public double nextTick() {
        if (ticksLeft <= 0) return 0.0;
        return ticksLeft == 1 ? pool : pool / ticksLeft;
    }

    /** The pool after the next tick has been paid: its deal taken off and one tick fewer; empty after the last. */
    public BurnPool afterTick() {
        if (ticksLeft <= 1) return EMPTY;
        return new BurnPool(pool - nextTick(), ticksLeft - 1);
    }

    /** True when there are no ticks left to pay. */
    public boolean spent() {
        return ticksLeft <= 0;
    }
}
