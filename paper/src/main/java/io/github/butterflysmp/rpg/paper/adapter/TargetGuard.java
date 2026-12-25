package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

/**
 * WHO A MOB MAY NOT TAKE AS A TARGET (the Blink Tome's K7, 2026-11-26): a player in the blinked state is HIDDEN. Asked at
 * the three places a target or a victim is chosen:
 *
 * <ul>
 *   <li>the engine's one targeting seam, {@link MobTargets#set} (the aggro-on-hit in {@code BukkitCombatant} and the
 *       selftest's {@code mob_target}): READ, {@code CraftMob#setTarget} passes a NULL reason, and
 *       {@code Mob.setTarget(target, null)} skips {@code callEntityTargetLivingEvent}, so vanilla's target event never
 *       sees these two;</li>
 *   <li>vanilla's target event ({@code RpgListeners.onHiddenTarget}): every goal and brain behaviour that calls the event
 *       (READ: {@code Mob.setTarget(target, reason)} with a reason, and {@code StartAttacking});</li>
 *   <li>our own mob abilities' victim choice ({@code MobBeamer}, {@code MobShooter}, {@code MobPouncer}), through
 *       {@link #hides}.</li>
 * </ul>
 *
 * He is HIDDEN, NOT INVULNERABLE: nothing here touches damage.
 */
public interface TargetGuard {

    /** Is this entity hidden from every mob now? No side effect: a victim choice asks it per candidate. */
    boolean hides(Entity entity);

    /** Refuse {@code mob} taking {@code target}: true when refused, and the refusal is logged (once per mob per blink). */
    boolean refuses(Entity mob, LivingEntity target);

    /**
     * THE NAMED RULES, ASKED AS ONE (the seat's G2a, 2026-11-30: "extend it by a named rule; do not add a second listener
     * for the same event"): hidden when any rule hides, refused when any rule refuses, in order. Each rule logs its own
     * refusal. Bound at enable as {@code all(blinkTomes, oneOfUs)}.
     */
    static TargetGuard all(TargetGuard... rules) {
        java.util.List<TargetGuard> list = java.util.List.of(rules);
        return new TargetGuard() {
            @Override
            public boolean hides(Entity entity) {
                for (TargetGuard g : list) if (g.hides(entity)) return true;
                return false;
            }

            @Override
            public boolean refuses(Entity mob, LivingEntity target) {
                for (TargetGuard g : list) if (g.refuses(mob, target)) return true;
                return false;
            }
        };
    }

    /**
     * THE THIRD NAMED RULE (the Voidren set's V5, 2026-12-19; Ben: "Cannot be hurt"): a summon body whose record says it
     * cannot be hurt ({@code SetSummon.refusesHurt}) is HIDDEN from every mob, so no mob takes it as a target at vanilla's
     * event, at {@link MobTargets#set}, or in our mob abilities' victim choice. Before it, a mob could target any summon
     * (the one table's MOB -> SUMMON, H5), and that is unchanged for every summon that can be hurt. It logs nothing (CC'S
     * CALL: the refusal changes no number a reading needs; the alternative is a once-per-mob line, as the blink's).
     */
    static TargetGuard unhurtableSummons(io.github.butterflysmp.rpg.core.summon.SummonStore store) {
        return new TargetGuard() {
            @Override
            public boolean hides(Entity entity) {
                return entity != null && io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(
                        store.of(entity.getUniqueId()));
            }

            @Override
            public boolean refuses(Entity mob, LivingEntity target) {
                return hides(target);
            }
        };
    }

    /** Bound once at enable (the guard needs the context); until then, and in a unit test, nothing is hidden. */
    final class Late implements TargetGuard {
        private volatile TargetGuard to;

        public void bind(TargetGuard guard) {
            this.to = guard;
        }

        /**
         * ONE MORE NAMED RULE of the same guard, asked after those already bound, through {@link TargetGuard#all} (Haze, the
         * seat's H3, 2026-12-23). After {@link #bind}, which would overwrite one added earlier: with nothing bound this throws
         * (A1.8).
         */
        public void also(TargetGuard rule) {
            TargetGuard bound = to;
            if (bound == null) {
                throw new IllegalStateException("TargetGuard: bind first, then also(...): a rule added before the bind would be lost");
            }
            this.to = all(bound, rule);
        }

        @Override
        public boolean hides(Entity entity) {
            TargetGuard g = to;
            return g != null && g.hides(entity);
        }

        @Override
        public boolean refuses(Entity mob, LivingEntity target) {
            TargetGuard g = to;
            return g != null && g.refuses(mob, target);
        }
    }
}
