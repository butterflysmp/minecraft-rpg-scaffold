package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Q4 (the seat's ruling, 2026-11-24; SEAT PLACEHOLDER, OPEN FOR BEN): WHAT A SUMMON TAKES FROM A VANILLA DAMAGE EVENT.
 * Today a tracked mob takes every world cause into its custom HP ({@code VanillaDamagePolicy} REROUTE) and passes KILL
 * and VOID. A summon takes NONE of the world causes. VOID removes it ({@code cause=void}), KILL removes it
 * ({@code cause=killed}). The ONE cause it still takes is a MOB's hit, as the one table says (MOB -> SUMMON: yes), priced
 * as a mob's hit on a player is ({@code MobDamagePricing}). Everything else is refused: nothing reaches its HP.
 */
public final class SummonWorldDamage {

    private SummonWorldDamage() {}

    /** What a vanilla damage event does to a summon. */
    public enum Outcome { MOB_HIT, REFUSED, REMOVE_VOID, REMOVE_KILLED }

    /**
     * @param cause      the event's cause
     * @param mobSourced the hit has a mob behind it (the listener's {@code MobDamagePricing.resolve}, non-empty)
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced) {
        if (cause == DamageCause.VOID) return Outcome.REMOVE_VOID;
        if (cause == DamageCause.KILL) return Outcome.REMOVE_KILLED;
        return mobSourced ? Outcome.MOB_HIT : Outcome.REFUSED;
    }

    /**
     * THE SEAT'S RULING ON R2'S STOP (2026-12-18): A SUMMON BODY DEALS NO VANILLA DAMAGE OF ITS OWN. The spawn sets its
     * attack damage to 0 for melee; the one vanilla route that ignores that is a guardian's THORNS. READ (javap, 26.3 jar):
     * {@code Guardian.hurtServer}, while {@code !isMoving()} (always, for a summon with no goals: only
     * {@code GuardianMoveControl.tick} sets it, and with nothing to move to it sets false), hurts a melee attacker for 2.0
     * with {@code damageSources().thorns(this)}, BEFORE it calls {@code Monster.hurtServer}, so cancelling the hit ON the
     * summon does not stop it. That source is {@code DamageSource(THORNS, guardian, guardian)}, so the attacker's
     * {@code EntityDamageByEntityEvent} has cause {@code THORNS} and the summon body as its damager
     * ({@code CraftEventFactory.handleEntityDamageEvent}: {@code eventEntityDamager()}, null here, else
     * {@code getDirectEntity()}). Refused: that event is cancelled before {@code VanillaDamagePolicy} could reroute it.
     * Keyed on the cause and the summon tag, never on the entity type. Every other cause, and any non-summon damager, passes.
     */
    public static boolean refusesDealt(DamageCause cause, boolean damagerIsSummon) {
        return damagerIsSummon && cause == DamageCause.THORNS;
    }
}
