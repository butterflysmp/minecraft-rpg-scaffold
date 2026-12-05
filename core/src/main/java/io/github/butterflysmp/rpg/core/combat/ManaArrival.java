package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;

import java.util.OptionalDouble;

/**
 * WHAT A PLAYER ARRIVES WITH, IN MANA, at a join or a respawn (the seat's M1 to M4, 2026-12-05). BEN, 2026-12-04, asked
 * a) what he logged out with, b) full, c) leave it: <i>"1. A but when you respawn I want mana and health to be full."</i>
 *
 * <p>ONE PURE FUNCTION, {@link #resolve}: the target ({@code OptionalDouble.empty()} meaning FULL, his max whatever it is),
 * capped at his max, then the net change of the window, clamped to 0..max. <b>The arithmetic IS
 * {@link HealthArrival#arrival}, unchanged</b>: it is resource-neutral. {@code HealthArrival.resolve} is not (it reads a
 * window of HEALTH changes and a death), so it is not bent; this class supplies mana's own window instead.
 *
 * <h2>THE WINDOW, AND WHY IT IS A DIFFERENCE RATHER THAN A SUM</h2>
 *
 * The pool emits no changes, so mana's window is two readings: his mana just after the register ({@code registered}) and
 * at the restore ({@code now}, after that pass's {@code ManaTransition}). What moves it in between is his own doing: a
 * cast, a Harvester's spend, a pylon, a dev set, regeneration. <b>A ceiling move is not</b>: a max that ROSE pinned his
 * amount ({@code ManaTransition}: headroom, never mana), and a max that FELL clamped it. So the registered value is read
 * against the max NOW ({@link #net}), and a clamp is never carried as a spend.
 *
 * <p><b>WHAT THIS DOES NOT SEE, STATED:</b> a max that fell and then rose again inside one window reads its clamp as a
 * spend; and a spend that takes him below a max which then falls is carried short by up to the fall (100, cast 40 to
 * 60, max falls to 80: read as 20 spent). Both need a gear change inside the window (five ticks when his stores load
 * fast), and both err by at most the size of the ceiling's move.
 *
 * <p><b>NOTHING REGENERATES OFFLINE (M4):</b> the function takes no clock. The target is the value at the save.
 */
public final class ManaArrival {

    private ManaArrival() {}

    /**
     * What his mana did in the window: {@code now - min(registered, max)}. The {@code min} is what keeps a ceiling move out
     * of it (see the class note).
     */
    public static double net(double registered, double now, double max) {
        return now - Math.min(registered, max);
    }

    /**
     * {@link HealthArrival#arrival} of the target, his max and the window's {@link #net}: never above max, never below 0.
     *
     * @param target     his saved mana at a join; EMPTY for none saved, and at every respawn (FULL)
     * @param max        his REAL max: the pool's ceiling after the pass that had his profile, accessories and build
     * @param registered his mana read just after the register
     * @param now        his mana read at the restore, before it is written
     */
    public static double resolve(OptionalDouble target, double max, double registered, double now) {
        return HealthArrival.arrival(target, max, net(registered, now, max));
    }

    /**
     * The ONE line a restore writes, by named fields, the twin of {@code HEALTH ARRIVAL}:
     * {@code MANA ARRIVAL player=<name> cause=<join|respawn> target=<v|full> max=<m> net=<n> result=<r> tick=<t>}.
     */
    public static String line(String player, HealthArrival.Cause cause, OptionalDouble target, double max, double net,
                              double result, long tick) {
        return "MANA ARRIVAL player=" + player + " cause=" + cause.field()
                + " target=" + (target.isPresent() ? HealthArrival.fmt(target.getAsDouble()) : "full")
                + " max=" + HealthArrival.fmt(max) + " net=" + HealthArrival.fmt(net)
                + " result=" + HealthArrival.fmt(result) + " tick=" + tick;
    }
}
