package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;

import java.util.OptionalInt;

/**
 * THE PLAYER'S QUIVER (the seat's Q4, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the player"). The
 * arrows every bow he holds spends from ({@link RoundStore#PLAYER_QUIVER}), and the credit towards the next one. Pure and
 * immutable: every change returns a new value, and the paper service that owns one per player holds it in memory and saves
 * only {@link #count} (Q5).
 *
 * <p><b>IT HAS NO RELOAD (u8/e-bow-refill).</b> Ben, 2026-12-23: <i>"Bows no longer reload. Left-click does nothing on a
 * bow. The quiver refills itself: 2 arrows a second."</i> Until then this class held a running reload (its start, its
 * completion and its pending arrows) and settled it at each read. {@link #tick} replaces all of it, by
 * {@link QuiverRefill}'s arithmetic.
 *
 * <h2>IT NEVER HOLDS MORE THAN ITS SIZE</h2>
 *
 * <p>Ben, 2026-12-23: <i>"The quiver never holds more than its size. Taking off Expanded Quiver leggings removes the extra
 * arrows at once."</i> {@link #tick} removes them, no later than the refill pass's next tick after his capacity fell, and
 * they are gone: putting the leggings back does not return them. (Until then they were kept until his next shot.) His
 * capacity itself is re-read from what he wears every 5 ticks ({@code PlayerHealthSystem.RECONCILE_PERIOD_TICKS}), so "at
 * once" is at most 5 ticks and 1, about 0.3 s (the seat's R3).
 *
 * <h2>THE HAZARD: A CAPACITY THAT IS NOT READY YET</h2>
 *
 * <p>A join and a respawn REGISTER him afresh, and a fresh register has no gear in it: for up to 5 ticks, until the
 * reconcile loop's first pass, his capacity reads the bare base, 24, whatever he wears. A clamp in that window would take
 * 18 arrows off a player who logged in with 42 and never took his leggings off. So a capacity is passed here as an
 * {@link OptionalInt}, EMPTY until that pass has run (the seat's B5a), and while it is empty nothing is clamped and nothing
 * is refilled. A shot still spends; {@link #spend} never clamps, in that window or out of it.
 */
public final class PlayerQuiver {

    /** Ben's "24 arrows" (Q1): {@link QuiverSize#PLAYER_BASE}, which is where the number lives. Named here for readers. */
    public static final int BASE = QuiverSize.PLAYER_BASE;

    private final int count;
    private final int credit;

    private PlayerQuiver(int count, int credit) {
        this.count = Math.max(0, count);
        this.credit = credit;
    }

    /** HIS CAPACITY (Q4): {@code QuiverSize.resolve(BASE, flat, percent)}: Ben's ".5s round up" and its floor, unchanged. */
    public static int capacity(double flatStat, double percentStat) {
        return QuiverSize.resolve(BASE, flatStat, percentStat);
    }

    /** A quiver holding {@code count} arrows and no credit: a join's seed. UNCLAMPED (Q6); a negative reads 0. */
    public static PlayerQuiver of(int count) {
        return new PlayerQuiver(count, 0);
    }

    /** The arrows in it now, and so what a shot may spend (the Plume's cap, Q9). */
    public int count() {
        return count;
    }

    /** The credit towards the next arrow ({@link QuiverRefill}). In memory only, never saved. */
    public int credit() {
        return credit;
    }

    /** Whether a bow is refused: there is nothing to spend. */
    public boolean isEmpty() {
        return Quiver.isEmpty(count);
    }

    /**
     * ONE TICK OF THE REFILL PASS ({@link QuiverRefill#tick}): the extra arrows removed, or some credit, or an arrow, or
     * nothing. The SAME object when nothing changed, so a caller can tell without comparing fields.
     */
    public PlayerQuiver tick(OptionalInt capacity, boolean drawing, int rate) {
        QuiverRefill.Step step = QuiverRefill.tick(count, credit, capacity, drawing, rate);
        if (step.count() == count && step.credit() == credit) return this;
        return new PlayerQuiver(step.count(), step.credit());
    }

    /** A shot spends {@code rounds} (Q9). It never clamps: {@link #tick} does that. The credit is kept. */
    public PlayerQuiver spend(int rounds) {
        return new PlayerQuiver(Quiver.spend(count, rounds), credit);
    }

    /** {@code /rpg rounds <count>} with a bow (Q12): clamped to his capacity, once that is ready. Never below 0. */
    public PlayerQuiver set(int arrows, OptionalInt capacity) {
        return new PlayerQuiver(capacity.isPresent() ? Quiver.clamp(arrows, capacity.getAsInt()) : arrows, credit);
    }

    @Override
    public String toString() {
        return "PlayerQuiver[count=" + count + ", credit=" + credit + "]";
    }
}
