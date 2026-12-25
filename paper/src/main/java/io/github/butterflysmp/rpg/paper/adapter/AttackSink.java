package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.accessory.Blinks;
import org.bukkit.entity.Player;

/**
 * HIS ATTACK, AS THE BLINK SEES IT (the Blink Tome's K5, 2026-11-26; Ben: "Attacking cancels the invisibility", "Casting a
 * spell does, a summon whistle does not"). Told at the ONE place a weapon trigger fires past its cooldown and mana gates
 * ({@code WeaponFire.attempt}'s success, on any weapon whose class is not SUMMONER) and the ONE place his melee hit lands
 * ({@code RpgListeners.onPlayerMeleeAttack}). Never per weapon id.
 */
public interface AttackSink {

    void attacked(Player player, Blinks.EndReason reason);

    /** Every sink told of one attack, in this order (the Blink, then Haze; H3 and H4, 2026-12-23). */
    static AttackSink inOrder(AttackSink... sinks) {
        java.util.List<AttackSink> list = java.util.List.of(sinks);
        return (player, reason) -> {
            for (AttackSink s : list) s.attacked(player, reason);
        };
    }

    /** Bound once at enable; until then, and in a unit test, an attack ends nothing. */
    final class Late implements AttackSink {
        private volatile AttackSink to;

        public void bind(AttackSink sink) {
            this.to = sink;
        }

        /** ONE MORE SINK of the same attack, told after those already bound (Haze, 2026-12-23). After {@link #bind}, which would
         *  overwrite one added earlier: with nothing bound this throws (A1.8). */
        public void also(AttackSink sink) {
            AttackSink bound = to;
            if (bound == null) {
                throw new IllegalStateException("AttackSink: bind first, then also(...): a sink added before the bind would be lost");
            }
            this.to = inOrder(bound, sink);
        }

        @Override
        public void attacked(Player player, Blinks.EndReason reason) {
            AttackSink s = to;
            if (s != null) s.attacked(player, reason);
        }
    }
}
