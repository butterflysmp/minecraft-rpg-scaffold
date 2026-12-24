package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * WHO HAS A RAPID FIRE ON, one per player (Gunslinger, 2026-12-24): the one holder every draw and every crossbow shot asks. In
 * memory only and never saved; the paper side takes a run down at its end, his death, his quit and the server's stop. The
 * clock is the server's tick.
 */
public final class RapidFires {

    private final LongSupplier clock;
    private final Map<UUID, RapidFire.State> states = new ConcurrentHashMap<>();

    public RapidFires(LongSupplier clock) {
        this.clock = clock;
    }

    /** On from this tick. A run already on is REPLACED, never added to. */
    public RapidFire.State start(UUID player, CastSpec.RapidFire spec) {
        RapidFire.State state = RapidFire.start(clock.getAsLong(), spec);
        states.put(player, state);
        return state;
    }

    /** His rate NOW: the ability's while it is on, {@link RapidFire#NORMAL} otherwise. A draw asks it AT THE RELEASE. */
    public double rate(UUID player) {
        RapidFire.State state = player == null ? null : states.get(player);
        return state != null && state.on(clock.getAsLong()) ? state.rate() : RapidFire.NORMAL;
    }

    /**
     * The rate the cooldown of {@code weapon}'s {@code input} is stamped at NOW: his rate for a Ranger weapon's own shot
     * ({@link WeaponDefinition#isRangerShot}), {@link RapidFire#NORMAL} for every other press.
     */
    public double shotRate(UUID player, WeaponDefinition weapon, String input) {
        return weapon.isRangerShot(input) ? rate(player) : RapidFire.NORMAL;
    }

    public Optional<RapidFire.State> end(UUID player) {
        return player == null ? Optional.empty() : Optional.ofNullable(states.remove(player));
    }

    /** End the run that began at {@code startTick}, and no other: a timer never takes down a later run. */
    public Optional<RapidFire.State> endIfStarted(UUID player, long startTick) {
        RapidFire.State state = states.get(player);
        if (state == null || state.startTick() != startTick || !states.remove(player, state)) return Optional.empty();
        return Optional.of(state);
    }

    public void clear() {
        states.clear();
    }
}
