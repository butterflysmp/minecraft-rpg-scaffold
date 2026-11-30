package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * WHERE AN ABILITY HIT'S PROVOCATION IS RECORDED (the seat's P1, 2026-11-30): told by {@link MobTargets#set}, the engine's
 * one place a mob is turned on its attacker, when the attacker is a player. Bound to {@code AbilityAnger} at enable.
 */
public interface Provocation {

    void provoked(Mob mob, Player attacker);

    /** Bound once at enable; until then, and in a unit test, nothing is recorded. */
    final class Late implements Provocation {
        private volatile Provocation to;

        public void bind(Provocation p) {
            this.to = p;
        }

        @Override
        public void provoked(Mob mob, Player attacker) {
            Provocation p = to;
            if (p != null) p.provoked(mob, attacker);
        }
    }
}
