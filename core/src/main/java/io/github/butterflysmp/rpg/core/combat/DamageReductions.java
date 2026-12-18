package io.github.butterflysmp.rpg.core.combat;

import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WHO CARRIES A LIVE REDUCTION, AND OF WHAT (the seat's groundwork brief, 2026-12-15, A7). Per player, in memory, never
 * saved. One per server ({@code AdapterContext.reductions}).
 *
 * <p><b>THE ONE DOOR.</b> {@link #openUltimate} and {@link #close}. The fraction is not the caller's to give: it is the
 * one bound at enable from melee.yml ({@link #bindUltimate}), so no ability file and no caller can carry the number (A6).
 * <b>Nothing opens it in play yet</b>: the window that will call the door is a later PR.
 *
 * <p>Read on the victim's own thread at the damage seam; opened and closed from the window's and the listeners' threads.
 * A concurrent map and a volatile binding, so each read sees a whole value.
 */
public final class DamageReductions {

    private final Map<UUID, Double> live = new ConcurrentHashMap<>();
    private volatile OptionalDouble ultimate = OptionalDouble.empty();

    /** Bound once at enable, from melee.yml's {@code ultimate_damage_reduction}; empty when the key is absent. */
    public void bindUltimate(OptionalDouble fraction) {
        if (fraction.isPresent()) DamageReduction.fraction(fraction.getAsDouble());
        this.ultimate = fraction;
    }

    /** THE DOOR, opening: his reduction is the bound fraction. False, and nothing opened, when none is bound. */
    public boolean openUltimate(UUID player) {
        OptionalDouble f = ultimate;
        if (f.isEmpty()) return false;
        live.put(player, f.getAsDouble());
        return true;
    }

    /** THE DOOR, closing: the window's end, his death and his quit. Closing what is not open is a no-op. */
    public void close(UUID player) {
        live.remove(player);
    }

    /** His live fraction, or empty. */
    public OptionalDouble live(UUID player) {
        Double f = live.get(player);
        return f == null ? OptionalDouble.empty() : OptionalDouble.of(f);
    }
}
