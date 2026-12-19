package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Q4 (the seat's ruling, 2026-11-24; SEAT PLACEHOLDER, OPEN FOR BEN): WHAT A SUMMON TAKES FROM A VANILLA DAMAGE EVENT.
 * Today a tracked mob takes every world cause into its custom HP ({@code VanillaDamagePolicy} REROUTE) and passes KILL
 * and VOID. A summon takes NONE of the world causes. VOID removes it ({@code cause=void}), KILL removes it
 * ({@code cause=killed}). The ONE cause it still takes is a MOB's hit, as the one table says (MOB -> SUMMON: yes), priced
 * as a mob's hit on a player is ({@code MobDamagePricing}). Everything else is refused: nothing reaches its HP.
 *
 * <p><b>ONE EXCEPTION SINCE 2026-12-18: A RIDDEN SUMMON'S FALL.</b> Ben (verbatim): "Bug, when falling while riding a summon
 * (Bone Whistle) fall damage is delt to the player not the summon". The rule, Ben's: while a player rides his summon, a
 * fall is the summon's and not the rider's. The details are SEAT PLACEHOLDERS (2026-12-18), OPEN FOR BEN: the rider's
 * FALL is cancelled ({@link #cancelsRiderFall}); the summon's own FALL, while it carries a player, is {@link
 * Outcome#RIDDEN_FALL}, taken into its custom HP by {@code RpgListeners.onEnvironmentalDamage}'s reroute, priced on a
 * PLAYER's share of the fall ({@link #isRiddenFall}; amendment 1, Ben: "Same share as a player"). An unridden summon
 * still takes no world cause, and a ridden one takes no other.
 * READ (javap, the 26.3 jar): {@code LivingEntity.causeFallDamage} calls {@code Entity.causeFallDamage} first, which hands
 * the SAME distance to each passenger ({@code propagateFallToPassengers}), and only then prices its own
 * ({@code calculateFallDamage}, {@code hurtServer}); so one landing raises the rider's FALL and then the summon's.
 */
public final class SummonWorldDamage {

    private SummonWorldDamage() {}

    /** What a vanilla damage event does to a summon. */
    public enum Outcome { MOB_HIT, REFUSED, REMOVE_VOID, REMOVE_KILLED, RIDDEN_FALL }

    /**
     * @param cause      the event's cause
     * @param mobSourced the hit has a mob behind it (the listener's {@code MobDamagePricing.resolve}, non-empty)
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced) {
        return decide(cause, mobSourced, false);
    }

    /**
     * As above, and whether the summon CARRIES A PLAYER at the moment of the event (2026-12-18, SEAT PLACEHOLDER, OPEN FOR
     * BEN): a ridden summon's FALL is {@link Outcome#RIDDEN_FALL}; every other cause decides as on an unridden one.
     *
     * @param carriesPlayer a player is among the body's passengers
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced, boolean carriesPlayer) {
        if (cause == DamageCause.VOID) return Outcome.REMOVE_VOID;
        if (cause == DamageCause.KILL) return Outcome.REMOVE_KILLED;
        if (cause == DamageCause.FALL && carriesPlayer) return Outcome.RIDDEN_FALL;
        return mobSourced ? Outcome.MOB_HIT : Outcome.REFUSED;
    }

    /**
     * THE RIDER'S HALF (2026-12-18, SEAT PLACEHOLDER, OPEN FOR BEN): is this damage on a PLAYER cancelled because it is a
     * fall taken on a summon? True only for a FALL while his vehicle, at the moment of the event, is a summon body,
     * whoever owns it. A fall with no vehicle (Ben's "Normal fall damage" for getting off in the air) is untouched.
     *
     * @param vehicleIsSummon the player's vehicle is a summon body
     */
    public static boolean cancelsRiderFall(DamageCause cause, boolean vehicleIsSummon) {
        return vehicleIsSummon && cause == DamageCause.FALL;
    }

    /**
     * AMENDMENT 1 (R1, R3; 2026-12-18): THE REROUTE'S KEY for a ridden fall: a FALL on a summon body that carries a
     * player. {@code RpgListeners.onEnvironmentalDamage} prices it on a PLAYER's share (Ben, verbatim: "Same share as a
     * player (Recommended)": the vanilla amount over a player's vanilla max, 20, times the summon's own max) and lands it
     * as a MOB-side hit credited to the body. Keyed on the fall, never on the summon tag alone, so no other event on a
     * summon that ever reaches the reroute uncancelled is priced or landed this way.
     */
    public static boolean isRiddenFall(DamageCause cause, boolean summon, boolean carriesPlayer) {
        return cause == DamageCause.FALL && summon && carriesPlayer;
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
