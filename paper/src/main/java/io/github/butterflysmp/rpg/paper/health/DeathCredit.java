package io.github.butterflysmp.rpg.paper.health;

import java.util.Optional;
import java.util.UUID;

/**
 * OUR KILL CREDIT, HANDED TO THE DEATH EVENT (the seat's loot brief, W3, 2026-12-15). {@link MobDeathSystem} resolves
 * the ONE credited killer and then calls {@code setHealth(0)}, which raises {@code EntityDeathEvent} inside that call
 * (READ, {@code CraftLivingEntity.setHealth}: health 0 calls {@code LivingEntity.die} directly). So the credit is held
 * for exactly the length of that call, on that thread, and a death handler asks for it by the victim's id.
 *
 * <p><b>Why not {@code getKiller()}:</b> vanilla's {@code lastHurtByPlayer} can name a player our credit does not (a
 * token melee hit 100 ticks before a fall, #556's Q1). The brief rules OUR credit. A death that did not come through
 * {@link MobDeathSystem} with a player credited (a {@code /kill}, the void, a fall our health names the mob for) finds
 * none.
 *
 * <p>Per thread, so two regions' deaths never see each other's credit; restored after the call, so a death raised
 * inside another death's handlers does not clear the outer one. (A {@code ThreadLocal} holds one value per thread.)
 *
 * @param <P> the killer's type: a {@code Player} in the plugin, anything in a test
 */
public final class DeathCredit<P> {

    private record Credit<P>(UUID victim, P killer) {}

    private final ThreadLocal<Credit<P>> inFlight = new ThreadLocal<>();

    /** Runs {@code death} with {@code killer} credited for {@code victim}; with a null killer, runs it uncredited. */
    public void during(UUID victim, P killer, Runnable death) {
        Credit<P> outer = inFlight.get();
        inFlight.set(killer == null ? null : new Credit<>(victim, killer));
        try {
            death.run();
        } finally {
            if (outer == null) inFlight.remove(); else inFlight.set(outer);
        }
    }

    /** The killer our credit names for this victim, only while its death is being raised on this thread. */
    public Optional<P> killerOf(UUID victim) {
        Credit<P> c = inFlight.get();
        return c != null && c.victim().equals(victim) ? Optional.of(c.killer()) : Optional.empty();
    }
}
