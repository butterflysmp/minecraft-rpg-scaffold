package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;

import java.util.OptionalLong;

/**
 * THE PLAYER'S QUIVER (the seat's Q4, Q8 and Q9, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the
 * player"). The arrows every bow he holds spends from ({@link RoundStore#PLAYER_QUIVER}), and the reload running into
 * it. Pure and immutable: every change returns a new value, and the paper service that owns one per player holds it in
 * memory and saves only {@link #count} (Q5).
 *
 * <p><b>A {@code final class} with a private constructor, not a record</b>, on {@link QuiverState}'s precedent: a
 * record's constructor is public, and a public constructor is a way to build a half-written reload.
 *
 * <h2>THE ONE READ (Q8)</h2>
 *
 * <p>Every DECISION reads {@link #read}, which settles a matured reload first. The count, the reload state and the
 * verdicts below are asked of what it returns, never of a value held across a tick.
 *
 * <h2>THE CLAMP (Q9; SEAT PLACEHOLDER 2026-12-07, OPEN FOR BEN)</h2>
 *
 * <p>A capacity that falls below the count (he takes off the leggings) clamps the count <b>at the next WRITE</b>: a
 * spend, a reload completing, {@code /rpg rounds}. Never at a read, and never in the reconcile loop: until he next writes
 * it, the count he had is the count he has. A JOIN reads the saved count UNCLAMPED ({@link #of}), and
 * {@link #settleInFull} does not clamp either: its pending arrows were at most what the capacity lacked when the reload
 * began.
 */
public final class PlayerQuiver {

    /** Ben's "24 arrows" (Q1): {@link QuiverSize#PLAYER_BASE}, which is where the number lives. Named here for readers. */
    public static final int BASE = QuiverSize.PLAYER_BASE;

    private final int count;
    private final OptionalLong startedAt;
    private final OptionalLong completesAt;
    private final int pending;

    private PlayerQuiver(int count, OptionalLong startedAt, OptionalLong completesAt, int pending) {
        this.count = Math.max(0, count);
        this.startedAt = startedAt;
        this.completesAt = completesAt;
        this.pending = Math.max(0, pending);
    }

    /** HIS CAPACITY (Q4): {@code QuiverSize.resolve(BASE, flat, percent)}: Ben's ".5s round up" and its floor, unchanged. */
    public static int capacity(double flatStat, double percentStat) {
        return QuiverSize.resolve(BASE, flatStat, percentStat);
    }

    /** A quiver holding {@code count} arrows and no reload: a join's seed. UNCLAMPED (Q6); a negative reads 0. */
    public static PlayerQuiver of(int count) {
        return new PlayerQuiver(count, OptionalLong.empty(), OptionalLong.empty(), 0);
    }

    /** The arrows in it now, as held. A DECISION reads {@link #read} first. */
    public int count() {
        return count;
    }

    /** The arrows a running reload will add when it completes, 0 when none is running. Never saved. */
    public int pending() {
        return startedAt.isPresent() ? pending : 0;
    }

    public boolean isReloading(long now) {
        return startedAt.isPresent() && !Quiver.reloadComplete(now, startedAt.getAsLong(), completesAt.getAsLong());
    }

    public long reloadTicksRemaining(long now) {
        if (startedAt.isEmpty()) return 0L;
        return Quiver.reloadTicksRemaining(now, startedAt.getAsLong(), completesAt.getAsLong());
    }

    /** The tick a running reload completes at, empty when none is running. */
    public OptionalLong completesAt() {
        return completesAt;
    }

    /**
     * THE ONE READ (Q8). A reload that has matured by {@code now} is settled into the count (a WRITE, so clamped to the
     * capacity: Q9); anything else is returned as it is. It completes BY TIME, whatever he holds (Q7).
     */
    public PlayerQuiver read(long now, int capacity) {
        if (startedAt.isEmpty() || isReloading(now)) return this;
        return new PlayerQuiver(Quiver.reload(count, pending, capacity), OptionalLong.empty(), OptionalLong.empty(), 0);
    }

    /** Whether a bow may shoot, asked of a value {@link #read} returned. */
    public QuiverState.Fire fireVerdict(long now) {
        if (isReloading(now)) return QuiverState.Fire.RELOADING;
        if (startedAt.isPresent()) return QuiverState.Fire.RELOAD_MATURED;
        return Quiver.isEmpty(count) ? QuiverState.Fire.EMPTY : QuiverState.Fire.FIRE;
    }

    /** What a left-click with a bow does, asked of a value {@link #read} returned. Same verdicts as a magazine's. */
    public QuiverState.Reload reloadVerdict(long now, int capacity, int roundsAvailable) {
        if (isReloading(now)) return QuiverState.Reload.ALREADY_RELOADING;
        if (startedAt.isPresent()) return QuiverState.Reload.RELOAD_MATURED;
        if (count >= Quiver.clamp(capacity, capacity)) return QuiverState.Reload.ALREADY_FULL;
        if (roundsAvailable <= 0) return QuiverState.Reload.NO_AMMO;
        return QuiverState.Reload.BEGIN;
    }

    /** What a reload asks of his inventory (Q7): {@code capacity - count}, never below 0. */
    public int roundsNeeded(int capacity) {
        return Quiver.roundsNeeded(count, capacity);
    }

    /** The arrows a shot may spend (the Plume's cap, Q9): the count. */
    public int roundsRemaining() {
        return count;
    }

    /**
     * A reload begins (Q7): {@code taken} arrows are pending until {@code now + reloadTicks}. Its start, completion and
     * pending count live in memory only.
     *
     * @param reloadTicks the HELD bow's {@code reload_ticks}, already through {@code ReloadTime.resolve}
     */
    public PlayerQuiver beginReload(long now, int reloadTicks, int taken) {
        return new PlayerQuiver(count, OptionalLong.of(now), OptionalLong.of(Quiver.reloadCompletesAt(now, reloadTicks)),
                taken);
    }

    /** A shot spends {@code rounds} (Q9): a WRITE, so the result is clamped to the capacity too. */
    public PlayerQuiver spend(int rounds, int capacity) {
        return new PlayerQuiver(Quiver.clamp(Quiver.spend(count, rounds), capacity), startedAt, completesAt, pending);
    }

    /** {@code /rpg rounds <count>} with a bow (Q12): a WRITE, clamped to {@code [0, capacity]}. A running reload is kept. */
    public PlayerQuiver set(int arrows, int capacity) {
        return new PlayerQuiver(Quiver.clamp(arrows, capacity), startedAt, completesAt, pending);
    }

    /**
     * A QUIT OR A STOP (Q6): a running reload is settled IN FULL into the count, whatever its time, so the arrows it took
     * from his inventory are never lost with it. NOT CLAMPED: see the class javadoc.
     */
    public PlayerQuiver settleInFull() {
        return new PlayerQuiver(count + pending(), OptionalLong.empty(), OptionalLong.empty(), 0);
    }

    @Override
    public String toString() {
        return "PlayerQuiver[count=" + count + (startedAt.isPresent()
                ? ", reloading " + startedAt.getAsLong() + "->" + completesAt.getAsLong() + " +" + pending : "") + "]";
    }
}
