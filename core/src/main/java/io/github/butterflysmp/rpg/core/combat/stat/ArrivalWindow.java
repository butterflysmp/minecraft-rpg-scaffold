package io.github.butterflysmp.rpg.core.combat.stat;

/**
 * THE WINDOW between a player's register and his restore (the seat's H2 and H3, 2026-12-03): what his health did while
 * his max was not yet known. One per pending restore; touched only on his own thread (the store emits on the thread
 * that mutates him, and the reconcile loop runs there).
 *
 * <p><b>THE NET IS READ FROM {@code newCurrent}, NEVER FROM {@code amount}.</b> A HEAL's amount is what was ASKED
 * ({@code CombatantStats.heal} emits it uncapped), so summing amounts would carry health he never got. And a
 * {@code MAX_CHANGE} moves {@code last} without counting: a max that fell clamped him, which is not a change he TOOK,
 * and the restore's own cap at his max does that job again.
 */
public final class ArrivalWindow {

    private final HealthArrival.Cause cause;
    private double last;
    private double net;
    private boolean died;

    /** @param registeredCurrent his current health just after the register */
    public ArrivalWindow(HealthArrival.Cause cause, double registeredCurrent) {
        this.cause = cause;
        this.last = registeredCurrent;
    }

    /** One change the store emitted for him while the window was open. */
    public void observe(HealthChange change) {
        double now = change.newCurrent();
        if (change.kind() != HealthChange.Kind.MAX_CHANGE) net += now - last;
        last = now;
        if (change.reachedZero()) died = true;
    }

    public HealthArrival.Cause cause() {
        return cause;
    }

    public double net() {
        return net;
    }

    public boolean died() {
        return died;
    }
}
