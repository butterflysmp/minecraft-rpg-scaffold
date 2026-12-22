package io.github.butterflysmp.rpg.paper.health;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * MORE THAN ONE CREDITED-KILL HOOK, IN A FIXED ORDER (the seat's brief of 2026-12-22, M4). {@link MobDeathSystem} binds ONE
 * {@link MobDeathSystem.CreditedKill}; this is that one, built once in {@code RpgPlugin} over the hooks in the order given
 * (the souls' first, Mana Siphon's second). Each is called on the SAME thread the death system calls this on (the mob's),
 * with the same killer and victim, one after the other: nothing is scheduled, so the souls' gain is reached exactly when it
 * was before this existed.
 *
 * <p>ONE HOOK'S EXCEPTION DOES NOT STARVE THE NEXT: it is caught here, and the next hook still runs. The FIRST exception of
 * each hook is logged at WARNING with its stack; later ones of the same hook are not logged again (CC's reading of the
 * brief's "WARNING, once", so a hook that fails on every kill cannot flood the log). The death itself is unaffected.
 */
public final class CreditedKills implements MobDeathSystem.CreditedKill {

    private final Logger log;
    private final List<MobDeathSystem.CreditedKill> hooks;
    private final List<AtomicBoolean> warned;
    private final List<String> names;

    private CreditedKills(Logger log, List<MobDeathSystem.CreditedKill> hooks) {
        this.log = java.util.Objects.requireNonNull(log);
        this.hooks = List.copyOf(hooks);
        this.warned = this.hooks.stream().map(h -> new AtomicBoolean()).toList();
        this.names = this.hooks.stream().map(h -> h.getClass().getSimpleName()).toList();
    }

    /** The hooks, called in this order. */
    public static CreditedKills inOrder(Logger log, MobDeathSystem.CreditedKill... hooks) {
        for (MobDeathSystem.CreditedKill h : hooks) java.util.Objects.requireNonNull(h, "a credited-kill hook");
        return new CreditedKills(log, List.of(hooks));
    }

    /** How many hooks this calls (a wiring test reads it). */
    public int size() {
        return hooks.size();
    }

    @Override
    public void onCreditedKill(Player killer, LivingEntity victim) {
        for (int i = 0; i < hooks.size(); i++) {
            try {
                hooks.get(i).onCreditedKill(killer, victim);
            } catch (RuntimeException ex) {
                if (warned.get(i).compareAndSet(false, true)) {
                    log.log(Level.WARNING, "credited-kill hook " + names.get(i) + " threw; the next hooks still run"
                            + " (logged once per hook)", ex);
                }
            }
        }
    }
}
