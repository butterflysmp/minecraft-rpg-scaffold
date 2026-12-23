package io.github.butterflysmp.rpg.core.ability;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import io.github.butterflysmp.rpg.core.combat.DamageWindow;
import io.github.butterflysmp.rpg.core.mob.MobDamagePricing;

/**
 * EVERY RUNNING DECOY (update 7's Levitate, O3): ONE per player at a time, the engine's own record, never a reading of a
 * potion effect or of the armour stand. In memory only (nothing is saved, section 7). One instance per server, held by the
 * paper decoy service.
 *
 * <p>Thread-safe: it is written on the caster's own thread and read on any mob's (a target event, a hit on the body), so
 * the maps are concurrent and a state's only mutable part, its {@link Tally}, is synchronised. {@link #end} removes and
 * returns in one step, so two ends racing for one state end it once.
 */
public final class DecoyStates {

    /**
     * What the body has recorded (O7): the hits that counted and their sum, in the order they came. AMENDMENT 3's D1
     * (2026-12-22): a hit counts as the player path would price and admit it ({@link Decoys#admitted}), through this body's
     * OWN {@link DamageWindow}, held here and gone with the decoy. (AMENDMENT 1's A7, a hurt window over every hit, was the
     * seat's, rested on a false premise, and is withdrawn.)
     */
    public static final class Tally {
        private final UUID body;
        private final DamageWindow window;
        private int hits;
        private double sum;

        /** {@code clock}: the server's tick, as the player path's own {@code DamageWindow} reads it. */
        public Tally(UUID body, LongSupplier clock) {
            this.body = body;
            this.window = new DamageWindow(clock);
        }

        /** One hit on the body (D1); returns what it recorded. Recording nothing is no hit. */
        public synchronized double record(Decoys.Hitter hitter, boolean melee, double meleeAttack, double rawAmount,
                                          Optional<MobDamagePricing.Resolved> source) {
            double counted = Decoys.admitted(hitter, melee, meleeAttack, rawAmount, source, window, body);
            if (!(counted > 0)) return 0.0;
            hits++;
            sum += counted;
            return counted;
        }

        public synchronized int hits() {
            return hits;
        }

        public synchronized double sum() {
            return sum;
        }
    }

    /**
     * One decoy: the tick it began and the tick it expires, its body's id and world, the cast's numbers, what it did to his
     * invisibility and his jump boost (so its end removes only that), and the body's tally.
     */
    public record State(long startTick, long endTick, UUID body, String world, CastSpec.Decoy spec,
                        Decoys.AtStart invisibility, Decoys.AtStart jump, Tally tally) {
        public State(long startTick, long endTick, UUID body, String world, CastSpec.Decoy spec,
                     Decoys.AtStart invisibility, Decoys.AtStart jump, LongSupplier clock) {
            this(startTick, endTick, body, world, spec, invisibility, jump, new Tally(body, clock));
        }
    }

    private final Map<UUID, State> states = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> ownerOfBody = new ConcurrentHashMap<>();

    /** Begin his decoy. Refused (false) while one runs: the caller ends the old one first. */
    public boolean begin(UUID player, State state) {
        if (states.putIfAbsent(player, state) != null) return false;
        ownerOfBody.put(state.body(), player);
        return true;
    }

    public boolean running(UUID player) {
        return player != null && states.containsKey(player);
    }

    public Optional<State> state(UUID player) {
        return player == null ? Optional.empty() : Optional.ofNullable(states.get(player));
    }

    /** Whose body is this entity? Empty for any entity that is no running decoy's body. */
    public Optional<UUID> ownerOf(UUID body) {
        return body == null ? Optional.empty() : Optional.ofNullable(ownerOfBody.get(body));
    }

    /** End his decoy: removed and returned, once. Empty when none was running. */
    public Optional<State> end(UUID player) {
        State s = player == null ? null : states.remove(player);
        if (s == null) return Optional.empty();
        ownerOfBody.remove(s.body(), player);
        return Optional.of(s);
    }

    /** End his decoy only if it is still the one that began at {@code startTick} (the expiry's own check). */
    public Optional<State> endIfStarted(UUID player, long startTick) {
        State s = states.get(player);
        if (s == null || s.startTick() != startTick) return Optional.empty();
        if (!states.remove(player, s)) return Optional.empty();
        ownerOfBody.remove(s.body(), player);
        return Optional.of(s);
    }

    /** Every player with a decoy running now (a copy), for the plugin's stop. */
    public List<UUID> players() {
        return List.copyOf(states.keySet());
    }
}
