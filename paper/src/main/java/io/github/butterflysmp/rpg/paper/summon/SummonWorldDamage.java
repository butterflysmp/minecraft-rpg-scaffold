package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Q4 (the seat's ruling, 2026-11-24; SEAT PLACEHOLDER, OPEN FOR BEN): WHAT A SUMMON TAKES FROM A VANILLA DAMAGE EVENT.
 * VOID removes it ({@code cause=void}), KILL removes it ({@code cause=killed}). A MOB's hit lands, as the one table says
 * (MOB -> SUMMON: yes), priced as a mob's hit on a player is ({@code MobDamagePricing}).
 *
 * <p><b>THE WORLD'S CAUSES, SINCE 2026-12-19.</b> Ben (verbatim): "Bug, Summons aren't taking damage to lava. Probably every
 * environmental damage too". Until then the seat's 2026-11-24 placeholder refused every world cause on a summon. Now every
 * constant of {@link DamageCause} is classified, by name, in {@link #treatment}:
 * <ul>
 *   <li>{@link Treatment#LANDS}, the environmental causes: taken into the summon's custom HP by
 *       {@code RpgListeners.onEnvironmentalDamage}'s reroute, on a PLAYER's share (the ridden fall's route of 2026-12-18,
 *       Ben: "Same share as a player", extended by the seat to every world cause on a summon: SEAT PLACEHOLDER
 *       2026-12-19, OPEN FOR BEN). No special case for the blaze: vanilla raises DROWNING for it in water and in rain,
 *       and DROWNING lands (Ben: "Both, as in the normal game").</li>
 *   <li>{@link Treatment#REFUSED}, SUFFOCATION and CRAMMING (S4, SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN): we size and
 *       place summons ourselves, so a body inside a block or a crowd may be our doing, not the world's.</li>
 *   <li>{@link Treatment#AS_BEFORE}, what an entity deals, the potion effects, CUSTOM, SUICIDE and the two removals:
 *       exactly as before 2026-12-19. With no mob behind it (a player's swing, arrow or potion) it is refused.</li>
 * </ul>
 *
 * <p><b>THE RIDDEN FALL (2026-12-18).</b> Ben (verbatim): "Bug, when falling while riding a summon (Bone Whistle) fall
 * damage is delt to the player not the summon". While a player rides his summon, a fall is the summon's and not the
 * rider's: the rider's FALL is cancelled ({@link #cancelsRiderFall}); the summon's own FALL, while it carries a player, is
 * {@link Outcome#RIDDEN_FALL}, priced exactly as a {@link Outcome#WORLD_HIT}.
 * READ (javap, the 26.3 jar): {@code LivingEntity.causeFallDamage} calls {@code Entity.causeFallDamage} first, which hands
 * the SAME distance to each passenger ({@code propagateFallToPassengers}), and only then prices its own
 * ({@code calculateFallDamage}, {@code hurtServer}); so one landing raises the rider's FALL and then the summon's.
 */
public final class SummonWorldDamage {

    private SummonWorldDamage() {}

    /** What a vanilla damage event does to a summon. */
    public enum Outcome { MOB_HIT, REFUSED, REMOVE_VOID, REMOVE_KILLED, RIDDEN_FALL, WORLD_HIT }

    /** How a summon treats one cause when no mob is behind it and no player rides it into a fall (see {@link #treatment}). */
    public enum Treatment { LANDS, REFUSED, AS_BEFORE }

    /**
     * EVERY CAUSE, BY NAME (2026-12-19). A {@code switch} written as an expression with no {@code default} arm: Java refuses
     * to compile it unless every constant of the enum has an arm, so a cause a future Paper adds stops the build here
     * instead of quietly taking a default.
     */
    @SuppressWarnings("deprecation")   // DRAGON_BREATH is deprecated in the pinned API; its arm is still required
    public static Treatment treatment(DamageCause cause) {
        return switch (cause) {
            // The world's own (Ben, 2026-12-19): they land.
            case LAVA, FIRE, FIRE_TICK, HOT_FLOOR, CAMPFIRE, DROWNING, FALL, CONTACT, FREEZE, LIGHTNING, BLOCK_EXPLOSION,
                 FALLING_BLOCK, DRYOUT, MELTING, WORLD_BORDER, FLY_INTO_WALL, STARVATION -> Treatment.LANDS;
            // S4, SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN: still refused.
            case SUFFOCATION, CRAMMING -> Treatment.REFUSED;
            // Dealt by an entity, a potion effect, CUSTOM, SUICIDE, and the two removals: as before.
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK, PROJECTILE, ENTITY_EXPLOSION, THORNS, SONIC_BOOM, DRAGON_BREATH,
                 MAGIC, POISON, WITHER, CUSTOM, SUICIDE, VOID, KILL -> Treatment.AS_BEFORE;
        };
    }

    /**
     * @param cause      the event's cause
     * @param mobSourced the hit has a mob behind it (the listener's {@code MobDamagePricing.resolve}, non-empty)
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced) {
        return decide(cause, mobSourced, false);
    }

    /**
     * As above, and whether the summon CARRIES A PLAYER at the moment of the event: a ridden summon's FALL is
     * {@link Outcome#RIDDEN_FALL} (2026-12-18). Then a mob's hit is {@link Outcome#MOB_HIT}, as before; then a
     * {@link Treatment#LANDS} cause is {@link Outcome#WORLD_HIT} (2026-12-19), and everything else is refused.
     *
     * @param carriesPlayer a player is among the body's passengers
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced, boolean carriesPlayer) {
        if (cause == DamageCause.VOID) return Outcome.REMOVE_VOID;
        if (cause == DamageCause.KILL) return Outcome.REMOVE_KILLED;
        if (cause == DamageCause.FALL && carriesPlayer) return Outcome.RIDDEN_FALL;
        if (mobSourced) return Outcome.MOB_HIT;
        return treatment(cause) == Treatment.LANDS ? Outcome.WORLD_HIT : Outcome.REFUSED;
    }

    /**
     * AMENDMENT 1, W1 (the lead, 2026-12-19): as above, and whether OUR HEALTH TRACKS the body. A world cause is left to
     * land ({@link Outcome#WORLD_HIT}, {@link Outcome#RIDDEN_FALL}) only on a tracked body: the reroute returns early for
     * an untracked one, before the token and the floor, so an uncancelled event there would land vanilla's raw amount on
     * its vanilla health. Untracked, those two are refused, as every world cause was before 2026-12-19. Every other
     * outcome is unchanged (VOID and KILL still remove it; a mob's hit is still MOB_HIT, cancelled, and our store's damage
     * on an untracked id does nothing). Tracked, this is exactly {@link #decide(DamageCause, boolean, boolean)}.
     *
     * @param tracked our health ({@code CombatantStats.tracks}) holds a record for the body
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced, boolean carriesPlayer, boolean tracked) {
        Outcome outcome = decide(cause, mobSourced, carriesPlayer);
        boolean leftForTheReroute = outcome == Outcome.WORLD_HIT || outcome == Outcome.RIDDEN_FALL;
        return !tracked && leftForTheReroute ? Outcome.REFUSED : outcome;
    }

    /**
     * THE VOIDREN SET'S V5 (2026-12-19; Ben: "Cannot be hurt"): as above, and whether the body CAN BE HURT
     * ({@code SummonStore.Summon.canBeHurt}). A body that cannot is {@link Outcome#REFUSED} for EVERY cause: a mob's hit, a
     * player's, every world cause (the 17 that land since 2026-12-19, SUFFOCATION and CRAMMING), and VOID and KILL too, so
     * neither {@code cause=void} nor {@code cause=killed} can arise from damage for it. The event is cancelled at LOWEST, so
     * it plays no hurt flash and takes no knockback. A body that can be hurt is exactly
     * {@link #decide(DamageCause, boolean, boolean, boolean)}, so no weapon's summon takes anything differently.
     *
     * @param canBeHurt the body's record says it can be hurt (every weapon's summon; true for a body with no record)
     */
    public static Outcome decide(DamageCause cause, boolean mobSourced, boolean carriesPlayer, boolean tracked,
                                 boolean canBeHurt) {
        if (!canBeHurt) return Outcome.REFUSED;
        return decide(cause, mobSourced, carriesPlayer, tracked);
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
     * THE REROUTE'S KEY for a world hit on a summon: a {@link Treatment#LANDS} cause on a summon body, ridden or not
     * (2026-12-19; until then only a FALL while it carried a player, amendment 1 of 2026-12-18).
     * {@code RpgListeners.onEnvironmentalDamage} prices it on a PLAYER's share (Ben, verbatim, for the ridden fall: "Same
     * share as a player (Recommended)": the vanilla amount over a player's vanilla max, 20, times the summon's own max) and
     * lands it as a MOB-side hit credited to the body. Keyed on the cause, never on the summon tag alone.
     */
    public static boolean isWorldHit(DamageCause cause, boolean summon) {
        return summon && treatment(cause) == Treatment.LANDS;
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
