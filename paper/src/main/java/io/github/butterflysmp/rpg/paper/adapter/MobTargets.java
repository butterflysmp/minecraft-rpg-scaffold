package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;

/**
 * THE ENGINE'S ONE TARGETING SEAM (the Blink Tome's K7, 2026-11-26). Every place OUR code makes a mob target something
 * goes through here: the aggro-on-hit in {@code BukkitCombatant.applyNow} and the selftest's {@code mob_target}
 * ({@code TargetSeamTest} forbids a bare {@code setTarget(} on a non-null target anywhere else in main code). Before this
 * those were the only two {@code setTarget} calls in main code, and neither raises vanilla's target event (READ:
 * {@code CraftMob#setTarget} passes a null reason, and {@code Mob.setTarget} fires the event only with a reason), so the
 * blink's refusal has to be asked here as well as at the event.
 *
 * <p>Clearing a target ({@code null}) is never refused and does not come through here.
 */
public final class MobTargets {

    private MobTargets() {}

    /** Make {@code mob} target {@code target} unless the guard refuses it. True when the target was set. */
    public static boolean set(Mob mob, LivingEntity target, TargetGuard guard) {
        if (target != null && guard.refuses(mob, target)) return false;
        mob.setTarget(target);
        return true;
    }

    /**
     * THE HIT'S FORM (the seat's P1, 2026-11-30): a mob turned on the player whose hit landed on it ALSO records vanilla's
     * provocation ({@code AbilityAnger}: {@code ANGRY_AT} on a piglin or brute, whose brain never reads
     * {@code setTarget}), FIRST, so the guard's reading of "provoked" sees it. A HIDDEN (blinked) attacker records none,
     * exactly as he turns no mob on himself (CC'S CALL). Every hit our damage path lands comes here
     * ({@code BukkitCombatant.applyNow}'s aggro): an ability hit, a summon's hit credited to him, and a Scorch or Ignite
     * tick he applied ({@code EntityScorchSink}). The selftest's {@code mob_target} stages a target, is not a hit, and uses
     * the form above.
     */
    public static boolean set(Mob mob, LivingEntity target, TargetGuard guard, Provocation provocation) {
        if (target instanceof org.bukkit.entity.Player p && !guard.hides(p)) provocation.provoked(mob, p);
        return set(mob, target, guard);
    }
}
