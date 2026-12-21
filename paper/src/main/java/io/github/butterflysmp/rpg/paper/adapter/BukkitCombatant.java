package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.HitOrigin;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantHandle;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Wraps a Bukkit LivingEntity as the two halves of the core port.
 *
 * The snapshot is read HERE, on the thread that owns the entity, and frozen. The handle
 * only dispatches: every mutator hops onto the entity's own thread and returns nothing.
 * That asymmetry is why the port is two types -- a reader must return a value, and you
 * cannot hop a thread and still return synchronously.
 */
public final class BukkitCombatant {

    private BukkitCombatant() {}

    /** State to read plus a handle to act on. MUST be called on the thread owning {@code entity}. */
    public static Combatant of(LivingEntity entity, AdapterContext ctx) {
        return new Combatant(snapshot(entity, ctx.stats(), ctx.keys()), new Handle(entity, ctx));
    }

    /**
     * The body's type as the PLAYERHIT trace names it ("zombie", "player"), read from the entity {@link #of} wrapped
     * (T10, 2026-12-20): for a trace line about a body the caller was handed. "?" for a combatant this class did not
     * build. An entity's type never changes, so this reads no state a thread could race on.
     */
    static String typeOf(Combatant combatant) {
        // `instanceof Handle h` is a pattern match: it tests the type and names the cast value `h` in one step.
        return combatant.handle() instanceof Handle h ? h.entity().getType().key().value() : "?";
    }

    /**
     * ONE VOID TICK ON {@code entity} (S7, Soul Bond, 2026-12-08): the same hit {@code RpgListeners.onPlayerVoidTick} dealt
     * through {@code applyDamage(amount, himself, crit, defense)}, told to the seam as the void, so it stays his while he rides.
     */
    public static void applyVoidTick(LivingEntity entity, AdapterContext ctx, double amount, CritState crit, DefenseRule defense) {
        new Handle(entity, ctx).applyVoidTick(amount, crit, defense);
    }

    /**
     * Freeze everything core needs to know. MUST be called on the thread owning
     * {@code entity} -- enforced, not merely asked for.
     *
     * Takes the stat store rather than defaulting the stats to neutral, deliberately. An
     * overload that quietly used 1.0 would compile everywhere and look identical to a working one
     * while silently ignoring every modifier a caster had -- the failure mode that only shows up as
     * "the buff item does nothing" long after the fact. Making it a parameter turns each call site
     * into a decision the compiler forces.
     *
     * The stat read sits after {@link Regions#requireOwned}, so it happens on the thread that owns
     * this entity's state. That is what makes the values safe to carry across the region hop that
     * follows -- and it is the ONLY place they are read, now that
     * {@code CombatWorld.attackDamage} has been retired. There is no longer a hit-time route to a
     * caster's attack damage, only this cast-time freeze.
     *
     * <b>THE THREE DAMAGE SUMMANDS BELOW ARE READ BY {@code /rpg stats} TOO, and they must stay
     * STRAIGHT READS.</b>
     *
     * <p>{@code attackValue}, {@code classDamageValue} and {@code enchantDamagePercentValue} are
     * projected here with no transform, and {@code Caster.of} copies all three through unchanged.
     * The stat sheet reads the same three accessors live and feeds them to the same
     * {@code HitDamage.hitBase} the damage arms use, which is what makes its Damage line a real swing
     * rather than a lookalike.
     *
     * <p>Sharing the FORMULA is guaranteed by {@code HitDamage}. Sharing the INPUTS is guaranteed only
     * by this method staying a straight read. If a transform is ever added to one of the three,
     * the sheet drifts from the swing and <b>no unit test can catch it</b> -- the formula would still
     * be shared, and both callers would still be correct in isolation. Transform them at the STAT if
     * they must be transformed, so both sides move together.
     */
    public static CombatantSnapshot snapshot(LivingEntity entity, CombatantStats stats, Keys keys) {
        return snapshot(entity, stats, keys, 0.0);
    }

    /**
     * THE SAME SNAPSHOT, WITH A TERM ADDED TO THE CRIT CHANCE FOR THIS ONE CAST (the Bone Club's M6, 2026-11-26: Drumming
     * Beat's streak bonus, {@code DrumBeats.Decision.bonus}). It is added to the resolved {@code critChanceValue} right
     * before the one roll below, and never written to the stat (which the 5-tick reconcile owns, and which would lag the
     * streak). {@code Crit.multiplier} clamps the sum at the roll, so a bonus taking it past 1 always crits (no ceiling).
     * 0.0 is the identity: every other caller is the three-argument form.
     */
    public static CombatantSnapshot snapshot(LivingEntity entity, CombatantStats stats, Keys keys, double critBonus) {
        return snapshot(entity, stats, keys, critBonus, 0.0);
    }

    /**
     * THE SAME SNAPSHOT, WITH A TERM ADDED TO THE FROZEN ATTACK DAMAGE FOR THIS ONE CAST (the Slingshot's S5, 2026-12-06):
     * the spent ammunition's damage, already scaled by the slingshot's gear score ({@code SlingshotShot.attackBonus}).
     * Added beside {@code attackValue}, which is the slingshot's own base already scaled by the same score, so the shot's
     * amount is (base + ammunition) x score / 100 (Ben: "1. Yes"). Never written to the stat. 0.0 is the identity.
     */
    public static CombatantSnapshot snapshot(LivingEntity entity, CombatantStats stats, Keys keys, double critBonus,
                                             double attackBonus) {
        Regions.requireOwned(entity);
        var location = entity.getLocation();
        // ONE draw, held in a local. It is read once, by the multiplier below. This was two draws
        // during the witness boot -- one to decide and one to log -- until that was caught: the
        // logged rate would have been statistically right and causally unrelated to the crits
        // actually dealt, printing crit=false on the tick a yellow number appeared. The locals stay
        // because the three values are read together and naming them beats three store lookups
        // buried in an argument list.
        double critRoll = ThreadLocalRandom.current().nextDouble();
        double critChance = stats.critChanceValue(entity.getUniqueId()) + critBonus;
        double critDamage = stats.critDamageValue(entity.getUniqueId());
        return new CombatantSnapshot(
                entity.getUniqueId(),
                new Vec3(location.getX(), location.getY(), location.getZ()),
                // The eye, as an offset above those feet. A legal read on this thread like every
                // other here, and the point CastExecutor traces a melee sight line TO -- vanilla's
                // own hasLineOfSight goes eye to the target's eye, not eye to its feet. Per-entity,
                // so it is right for a chicken and an enderman without core knowing either exists.
                entity.getEyeHeight(),
                !entity.isDead(),
                CombatSides.of(entity, keys),   // 2b: the one classifier
                stats.attackSpeedValue(entity.getUniqueId()),
                // Frozen for the SAME reason, one pass later: a WeaponDamage payload delivered by a
                // projectile resolves on the target's region, so it cannot read this store at impact.
                // 0.0 when untracked -- attack damage is a summand, so 0 means "deals nothing".
                stats.attackValue(entity.getUniqueId()) + attackBonus,
                // And the class-damage bonus, frozen for the same reason again: EffectApplier adds it
                // to BOTH damage arms, and a projectile's payload resolves on the target's region.
                // 0.0 when untracked -- a summand, like attack damage.
                stats.classDamageValue(entity.getUniqueId()),
                // And the enchant-damage percent, frozen for the same reason a fourth time. A
                // Sharpness III arrow is a 15% arrow for its whole flight, even if the bow leaves
                // the hand before impact -- the shot was paid for when it was taken.
                //
                // 0.0 when untracked, and 0.0 is NEUTRAL here because the value is a PERCENT:
                // DamageEnchants.multiplier(0.0) is exactly 1.0. That is why the stat carries a
                // percent rather than a multiplier -- it keeps one absent-value convention across
                // every summand on this record instead of adding a second beside attackSpeed's 1.0.
                stats.enchantDamagePercentValue(entity.getUniqueId()),
                // THE CRIT ROLL, drawn HERE and frozen -- once per cast, never per damage arm.
                //
                // This is the impure half of the Unbreaking/jitter split: the draw lives at the call
                // site and the decision lives in core, so Crit.multiplier is testable at exact
                // boundaries with no seeded random. ThreadLocalRandom, not Math.random(): a snapshot
                // is taken on many region threads at once and Math.random() is a synchronized global
                // -- the same reason DamagePopupManager gives for its jitter draws.
                //
                // Frozen for the same reason as the four values above it, with one extra consequence:
                // one roll per cast means a payload with two damage effects crits as a unit, and a
                // swept mob inherits the primary swing's crit rather than rolling its own. Rolling at
                // the damage arm instead would quietly give a Burst catching five bodies five
                // independent crits.
                //
                // A MOB resolves critChance 0 (HealthState bases it on faction), so this is exactly
                // Crit.NO_CRIT for every mob without a check here -- and exactly NO_CRIT for an
                // untracked entity too, since CombatantStats returns 0 chance for one.
                Crit.multiplier(critChance, critDamage, critRoll),
                // CHRONOS (the seat's T3, 2026-11-28): the cooldown-reduction percent, frozen HERE, at the press, on the
                // caster's own thread, so the cooldown this cast starts is priced at what he wears now and never again.
                // Unclamped; CooldownReduction clamps it where it is read. 0.0 for a mob or an untracked entity.
                stats.cooldownReductionValue(entity.getUniqueId()),
                // U1 (the seat, 2026-11-29): passive, read HERE on the body's own thread, for the sides table's area arm.
                CombatSides.passive(entity, keys),
                // U4 (the seat, 2026-11-29): the CUSTOM max, read here at the capture; NaN for a body the store does not
                // track (stats.max throws for one), so Hunger decides nothing on it.
                stats.tracks(entity.getUniqueId()) ? stats.max(entity.getUniqueId()) : Double.NaN,
                // H1 (the seat, 2026-11-29): the body's HEIGHT, from its bounding box, read here on its own thread. Only
                // CombatantSnapshot.bodyAimPoint asks for it: a homing shot steers at feet + height x AIM_FRACTION.
                entity.getBoundingBox().getHeight(),
                // B1 (amendment 1 to R1, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): its mob file says immovable, read
                // here on its own thread by the one reader, so a pull never moves the dragon or the Mage.
                CombatSides.immovable(entity, keys));
    }

    /** Dispatches onto the entity's own thread. Never reads the world, never returns state. */
    private record Handle(LivingEntity entity, AdapterContext ctx) implements CombatantHandle {

        @Override public UUID id() { return entity.getUniqueId(); }

        /**
         * The one custom-damage path -- BOTH basic attacks (weapon swings) and ability payloads
         * (Shatter Step and its Ember Step trail, Ember Cache's embers) land here (via EffectApplier). It drains CUSTOM HP, the source of
         * truth, and fires the {@code HealthChange} seam that drives the nameplate / hearts / (later)
         * the popup and death. It does NOT deal vanilla damage: vanilla health is a puppet, not truth.
         *
         * <p>Flash is ABILITY-PATH ONLY here, and gated so it never overlaps melee. A weapon swing
         * fires a vanilla event that flashes the mob (see {@code RpgListeners}' player-melee handler,
         * which TOKENS it and LETS ITS KNOCKBACK THROUGH); that event sets vanilla i-frames as a side
         * effect, and it runs BEFORE this deferred call. So when {@code noDamageTicks > 0} a vanilla
         * event just flashed this target -- skip the manual flash, no double. When it is 0 (an
         * ability, which fires no vanilla event) play the hurt animation ourselves. Do NOT reset
         * i-frames here: that reset is exactly what would defeat the gate.
         *
         * <p><b>THAT PARENTHESIS SAID "cancels its knockback" UNTIL 2026-09-13, AND IT DESCRIBED A
         * DESIGN THAT HAD ALREADY BEEN REPLACED.</b> {@code RpgListeners.onCombatKnockback} RETURNS
         * EARLY -- it does not cancel -- for the hit that claimed the {@code MeleeHits} window, and
         * that handler's own javadoc records the supersession: the older <i>"always cancel vanilla
         * KB, then apply the declared one"</i> left melee pushing nothing at all, because no shipped
         * weapon declares a knockback. <b>Vanilla owns melee knockback now</b>, gated to the hit that
         * earned it.
         *
         * <p>Corrected rather than deleted because the flash gate's argument is UNAFFECTED -- the
         * event is tokened either way, and tokening is what sets the i-frames this gate reads. Only
         * the knockback clause was false, and it was false in the direction that matters: melee is
         * the ONLY path in the game that produces a push, and the comment said it was the one path
         * that did not.
         *
         * <p><b>This paragraph was a STORY until 2026-08-28, and is now true.</b> While the melee
         * suppressor brought a held weapon's vanilla attack damage to a flat 0, vanilla skipped its
         * whole attack path, so a weapon swing fired NO vanilla event, set NO i-frames, and every
         * melee hit reached the manual flash below with {@code noDamageTicks == 0} -- the gate never
         * gated anything. Measured: nine ironblade (deleted 2026-11; preserved reading) swings across three Step 0 sessions produced zero
         * EntityDamageByEntityEvents, against a bare fist that produced one per swing. Stage 1 made
         * vanilla attack for real, which is the first time this gate has had a double to prevent.
         *
         * <p>The amount arrives already multiplied by whatever the payload resolved; EffectApplier did
         * that against the snapshot. This port carries a number, a culprit, the crit bit and -- since
         * elements gained an accrued status and a damage glyph -- the ELEMENT the hit wore. None of
         * those four is a factor: the element multiplies nothing here or anywhere.
         *
         * <p><b>{@code element} may be null, and that is the loop guard rather than an unconverted
         * caller.</b> Scorch{@code Sink} deals its burn through the four-argument arity, so a burn tick
         * has no element to pass and cannot accrue more scorch. See {@code CombatantHandle}.
         */
        @Override public void applyDamage(double amount, UUID sourceId, CritState crit,
                                          DefenseRule defense, String element,
                                          HitAccrual accrual) {
            ctx.scheduler().onEntity(entity, () -> applyNow(null, amount, sourceId, crit, defense, element, accrual, HitOrigin.SORTED, false));
        }

        /** Q1: the attacker's side given explicitly (a summon's hit: SUMMON), the credit to {@code creditId} (its owner). */
        @Override public void applyDamageAs(io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker, double amount,
                                            UUID creditId, CritState crit, DefenseRule defense, String element,
                                            HitAccrual accrual) {
            ctx.scheduler().onEntity(entity, () -> applyNow(attacker, amount, creditId, crit, defense, element, accrual, HitOrigin.SORTED, false));
        }

        /**
         * F9b, fix B: the condition is asked HERE, inside the deferral, on the entity's own thread, and the damage is
         * applied in the same task: no tick lies between the question and the damage.
         *
         * <p>The groundwork brief's A3 (2026-12-15): the ONE override, the origin-carrying form. The six-argument form is
         * core's default and passes {@code HitOrigin.SORTED} here; the Storm passes {@code DECLARED_ENVIRONMENT}.
         */
        @Override public void applyDamageIf(java.util.function.BooleanSupplier applies, Runnable refused,
                                            double amount, UUID sourceId, CritState crit, DefenseRule defense,
                                            HitOrigin origin) {
            ctx.scheduler().onEntity(entity, () -> {
                if (!applies.getAsBoolean()) {
                    refused.run();
                    return;
                }
                applyNow(null, amount, sourceId, crit, defense, null, HitAccrual.weapon(), origin, false);
            });
        }

        /**
         * The damage itself, on the entity's own thread (F9b fix B: split out of {@link #applyDamage} so that
         * {@link #applyDamageIf} can ask its condition and apply in the SAME task, with no tick between).
         */
        /**
         * THE SIDES GUARD (the Summoner slice, 2b; the seat's H3 and P4): refuses ONLY the three summon cells that are
         * a "no" in the one table (PLAYER -> SUMMON, SUMMON -> PLAYER, SUMMON -> SUMMON), read through
         * {@link CombatSides#refused}. Every cell without a summon passes untouched, so no player-to-player damage that
         * happens today is switched off. On this entity's own thread; logs one line per refusal.
         */
        private boolean refusedBySides(UUID sourceId, io.github.butterflysmp.rpg.core.mob.MobHostility.Side explicit, String what) {
            io.github.butterflysmp.rpg.core.mob.MobHostility.Side source = CombatSides.attackerOf(explicit, () -> CombatSides.ofSource(sourceId, ctx.keys()));   // Q1
            io.github.butterflysmp.rpg.core.mob.MobHostility.Side victim = CombatSides.of(entity, ctx.keys());
            if (!CombatSides.refused(source, victim)) return false;
            ctx.log().info("SIDES refused " + source + "->" + victim + " " + what + " source=" + sourceId
                    + " victim=" + entity.getUniqueId());
            return true;
        }

        /**
         * THE CREATIVE DOOR (brief M, M1; Ben, 2026-12-17: "there shouldn't be any way to damage someone in creative
         * mode"): refuses a hit on a player in creative or spectator, whoever threw it, except a void tick, through core's
         * {@link io.github.butterflysmp.rpg.core.mob.CreativeExemption}. On this entity's own thread, at the moment of the
         * hit; one {@code EXEMPT refused damage} line per refusal, unconditionally, as the SIDES line is.
         */
        private boolean refusedByMode(UUID sourceId, double amount, String element, boolean voidTick) {
            io.github.butterflysmp.rpg.core.mob.CreativeExemption.Mode mode = ExemptModes.of(entity);
            if (!io.github.butterflysmp.rpg.core.mob.CreativeExemption.refusesHit(entity instanceof Player, mode, voidTick)) {
                return false;
            }
            ctx.log().info(io.github.butterflysmp.rpg.core.mob.CreativeExemption.hitLine(
                    entity.getName(), entity.getUniqueId(), mode, sourceId, amount, element));
            return true;
        }

        /**
         * THE SAME DOOR FOR A STATUS (brief M, M6): a status put on a creative or spectator player by anyone but himself
         * (another player, a mob, a summon, no source) is refused: no fire ticks, no potion effect, nothing stored. One
         * {@code EXEMPT refused status=} line per refusal.
         */
        private boolean refusedStatusByMode(UUID applierId, String statusId) {
            io.github.butterflysmp.rpg.core.mob.CreativeExemption.Mode mode = ExemptModes.of(entity);
            if (!io.github.butterflysmp.rpg.core.mob.CreativeExemption.refusesStatus(entity instanceof Player, mode,
                    entity.getUniqueId().equals(applierId))) {
                return false;
            }
            ctx.log().info(io.github.butterflysmp.rpg.core.mob.CreativeExemption.statusLine(
                    entity.getName(), entity.getUniqueId(), mode, applierId, statusId));
            return true;
        }

        /**
         * THE SAME DOOR FOR A KNOCKBACK (the seat's M7, amendment 2): a creative or spectator player is not pushed by a
         * knockback. The port carries no source; every caller's target is a struck victim, never the caster, so the rule is
         * {@code exempt} alone. One {@code EXEMPT refused knockback} line per refusal.
         */
        private boolean refusedKnockbackByMode(double strength) {
            io.github.butterflysmp.rpg.core.mob.CreativeExemption.Mode mode = ExemptModes.of(entity);
            if (!io.github.butterflysmp.rpg.core.mob.CreativeExemption.exempt(entity instanceof Player, mode)) return false;
            ctx.log().info(io.github.butterflysmp.rpg.core.mob.CreativeExemption.knockbackLine(
                    entity.getName(), entity.getUniqueId(), mode, strength));
            return true;
        }

        /** V5 (2026-12-19): is this entity a summon that cannot be hurt? Read on its own thread, at the moment of the act. */
        private boolean unhurtable() {
            return io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(ctx.summons().of(entity.getUniqueId()));
        }

        private DamageOutcome applyNow(io.github.butterflysmp.rpg.core.mob.MobHostility.Side attackerSide, double amount, UUID sourceId,
                              CritState crit, DefenseRule defense, String element,
                              HitAccrual accrual, HitOrigin origin, boolean voidTick) {
                // THE SIDES GUARD (2b), before anything else: a refused summon cell reaches nothing below.
                if (refusedBySides(sourceId, attackerSide, "damage")) return null;
                // NOBODY IN CREATIVE TAKES DAMAGE (Ben, 2026-12-17; brief M, M1): a creative or spectator player's hit is
                // refused HERE, before anything below can act for him: no shot, shield, gate, reduction, Soul Bond redirect,
                // store, accrual, Ignite, number, flash or aggro. Every attacker and every path; the void tick excepted
                // (amendment 1). His mode is read now, on his own thread, inside the deferred task. After the sides guard,
                // CC'S CALL: a summon's hit on him keeps its existing SIDES line, and neither guard acts for him.
                if (refusedByMode(sourceId, amount, element, voidTick)) return null;
                // THE PHALANX'S SHOT (dragon-mobs step R7a, the seat's ruling 2): ANY damage that reaches a shot
                // destroys it, whatever the amount, and nothing below runs for it: no store, no status, no accrual,
                // no Ignite, no aggro, no flash. FIRST, so no later line can be reached by a shot.
                if (ctx.shots().strike(entity, String.format(java.util.Locale.ROOT,
                        "ability dealer=%s element=%s amount=%.3f", sourceId, element, amount))) {
                    return null;
                }
                // THE ONE-HIT SHIELD (step R7b, the seat's ruling 5): the ONE point every damage path passes. A shielded
                // mob's first hit of any positive amount is absorbed WHOLE: nothing below runs for it, so no health, no
                // accrual, no Ignite, no aggro and no flash; its look and its line are the shield's own.
                if (ctx.shields().absorb(entity, amount, String.format(java.util.Locale.ROOT,
                        "dealer=%s element=%s amount=%.3f", sourceId, element, amount))) {
                    return null;
                }
                // A SUMMON THAT CANNOT BE HURT (the Voidren set's V5, 2026-12-19; Ben: "Cannot be hurt"): every hit that
                // reaches its custom health (a weapon, an ability, a status tick, a blast, a rerouted vanilla hit) is refused
                // here, before anything below: no store, no number, no accrual, no aggro, no flash. By its record's flag
                // (SetSummon.refusesHurt), never by an id; a weapon's summon always passes. After the shot and the one-hit
                // shield (neither is ever one of ours), so they stay the first acts on a hit.
                if (unhurtable()) return null;
                // THE MAGE'S GATE (the dragon fight's step F6): while the fight says he cannot be hurt, EVERY damage that
                // reaches a mob's custom health (weapon, ability, status tick, blast, a rerouted vanilla hit) is refused
                // here, before the store: no health change, no number, no accrual, no aggro, no flash. The rule logs the
                // MAGEGATE line and plays the cue. A vanilla hit on him is cancelled earlier (RpgListeners.onGatedDamage).
                if (ctx.gate().refuses(entity.getUniqueId(), amount,
                        element == null ? "hit" : "hit/" + element)) {
                    return null;
                }
                // THE MELEE ULTIMATE'S REDUCTION (the seat's groundwork brief, 2026-12-15, A2 to A5, A8): while HE carries a
                // live reduction, a hit sorted MOB or OTHER_PLAYER by Soul Bond's own sort (A1: one sort) lands on him cut,
                // HERE: after the sides guard; after the listener's shield exchange, which runs before this seam (order 1, so
                // Thorns still reflects the hit as thrown); and BEFORE Soul Bond's redirect, so a bonded wolf he rides takes
                // the cut hit. A hit declared environmental (the Storm) is never cut, whoever its dealer (A3). One REDUCTION
                // line per cut hit while the trace is on (A8).
                if (entity instanceof Player victim) {
                    java.util.OptionalDouble live = ctx.reductions().live(victim.getUniqueId());
                    if (live.isPresent()) {
                        io.github.butterflysmp.rpg.core.summon.SoulBond.Source sort = io.github.butterflysmp.rpg.core.summon.SoulBond.classify(
                                voidTick, CombatSides.attackerOf(attackerSide, () -> CombatSides.ofSource(sourceId, ctx.keys())),
                                victim.getUniqueId().equals(sourceId), sourceId == null);
                        if (io.github.butterflysmp.rpg.core.combat.DamageReduction.cuts(sort, origin)) {
                            double in = amount;
                            amount = io.github.butterflysmp.rpg.core.combat.DamageReduction.cut(live.getAsDouble(), sort, origin, in);
                            if (ctx.mobTrace().getAsBoolean()) {
                                ctx.log().info(io.github.butterflysmp.rpg.core.combat.DamageReduction.traceLine(
                                        victim.getName(), sort, in, amount));
                            }
                        }
                    }
                }
                // SOUL BOND, S4 to S6 (the seat's brief of 2026-12-08): a hit on HIM while he sits on his own bonded summon,
                // from a mob or from no attacker but himself or the world, is applied to the SUMMON instead, AFTER the sides
                // guard (his own cell passed) and BEFORE his health is touched; after the shot, the one-hit shield and the
                // mage's gate too, none of which ever acts on a player (a shot, a shielded mob and the mage are mobs).
                // Nothing below runs for him: no store, no HURT line, no accrual on him.
                // The vanilla flash was the token's, upstream, and stays.
                // 2026-12-18 (Ben's bug): a FALL while he rides a summon never arrives here. RpgListeners.onSummonDamaged
                // cancels his, and the summon's own fall is rerouted into its HP (SummonWorldDamage.RIDDEN_FALL).
                if (entity instanceof Player rider
                        && takenByBond(rider, attackerSide, amount, sourceId, crit, defense, element, accrual, voidTick)) {
                    return null;
                }
                // SOUL BOND, S3 (the seat's brief of 2026-12-08): ANY hit that reaches a bonded summon's health is reduced,
                // once, here, before the store, ridden or not, redirected or not; everything below sees the reduced hit.
                java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonStore.Summon> bonded = ctx.summons()
                        .of(entity.getUniqueId()).filter(s -> s.enchants().bonded());
                if (bonded.isPresent()) {
                    double in = amount;
                    amount = io.github.butterflysmp.rpg.core.summon.SoulBond.reduced(in, bonded.get().enchants().bond());
                    Location at = entity.getLocation();
                    ctx.log().info(io.github.butterflysmp.rpg.core.summon.SummonTrace.bondReduced(bonded.get(),
                            new Vec3(at.getX(), at.getY(), at.getZ()), in, amount, Bukkit.getCurrentTick()));
                }
                // Drain custom HP + fire the seam. dealerIsPlayer reuses the source's faction bit;
                // the nameplate ignores the dealer this phase, the popup (1b) will need it.
                Entity source = Attribution.attributableSource(
                        sourceId, entity.getWorld()::getEntity, Bukkit::isOwnedByCurrentRegion);
                boolean dealerIsPlayer = source instanceof Player;

                // READ BEFORE THE HIT, USED AFTER IT, AND THE ORDER IS THE WHOLE MECHANISM.
                //
                // ctx.stats().damage below fires the ENTIRE death chain synchronously -- seam ->
                // MobDeathSystem.onChange -> setHealth(0) -> EntityDeathEvent -> RpgListeners
                // .onEntityDeath -- and only then returns. So by the time the next line finishes,
                // the death listener has already run, already read the scorch, and already
                // forgotten it. Reading isScorched AFTER would always see false and this flag would
                // never suppress anything: every scorched mob killed by fire would blast TWICE.
                //
                // Ignite's trigger deliberately lives in two places because the DOMAINS ARE
                // DISJOINT, not because the question is: this adapter cannot see a /kill or a
                // drowning, and the listener cannot see what the killing blow was made of. One
                // question, two reaches. This flag is what keeps them from overlapping.
                boolean wasScorched = ctx.scorch().isScorched(entity.getUniqueId());

                // S4 (the seat, 2026-11-28): a SUMMON-side hit marks its victim for exactly this store call, inside which
                // the whole death chain runs, so the souls rule can tell "his summon's kill" from his own (the credit is
                // the owner's either way). Nothing else reads the mark; the hit itself is unchanged.
                boolean summonBlow = attackerSide == io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON;
                if (summonBlow) ctx.summons().blowStarted(entity.getUniqueId());
                // R6 (the burn pool, 2026-12-20): A FIRE HIT MARKS ITS VICTIM for exactly this store call, inside which the
                // death chain runs, so a scorched death is HELD for this hit to price (see ScorchStatus, R6). The victim's
                // max health is read now, for the blast's floor, while it is certainly still tracked.
                //
                // A1 (the seat, 2026-12-20): A CORPSE IGNITES NOTHING. aliveBefore is read now, before the store call: the
                // store's current health above 0 (its entry outlives the death until EntityRemoveEvent, at 0) AND not
                // entity.isDead() (READ by javap on the pinned 26.3 server: CraftEntity.isDead is !Entity.isAlive, and
                // LivingEntity.isAlive is !isRemoved && getHealth() > 0 && !dead -- so it also catches a body vanilla
                // killed that our store still holds above 0). A hit on a body that was not alive sets no mark.
                boolean aliveBefore = ctx.stats().tracks(entity.getUniqueId())
                        && ctx.stats().current(entity.getUniqueId()) > 0 && !entity.isDead();
                boolean fireBlow = ElementAccrual.accruesScorch(ctx.elements(), ctx.statuses(), element, accrual.rule());
                double maxBefore = fireBlow && ctx.stats().tracks(entity.getUniqueId())
                        ? ctx.stats().max(entity.getUniqueId()) : 0.0;
                boolean marked = fireBlow && aliveBefore;
                if (marked) ctx.scorch().fireBlowStarted(entity.getUniqueId());
                DamageOutcome outcome;
                ScorchStatus.Held held = null;
                try {
                    outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,
                            dealerIsPlayer, crit, defense, element);
                } finally {
                    // A2: THE MARK IS CLEARED FIRST, and each in its own finally, so a throw from one cannot leave the
                    // other set (a leaked fire mark would make this mob's later death hold and never blast).
                    try {
                        if (marked) held = ctx.scorch().fireBlowEnded(entity.getUniqueId());
                    } finally {
                        if (summonBlow) ctx.summons().blowEnded(entity.getUniqueId());
                    }
                }

                // STACK ACCRUAL. This is the one site where the hit's PRE-mitigation magnitude and
                // the POST-mitigation figure that actually landed are both in scope -- the applier
                // upstream has only the first, and the seam listeners downstream only the second.
                // The decision is ElementAccrual's and is pure; this only performs it.
                // THE CAP BASIS IS THE HIT WITHOUT ITS CRIT, AND IT IS RECOVERED RATHER THAN
                // REPORTED. `amount` arrives post-charge and post-crit from HitDamage.dealt; the
                // declared magnitude is what it was before the crit multiplied it, and dividing is
                // how we get back to it. Exact to floating-point noise, not handed to us -- weaker
                // than being told, which is why it is said here rather than assumed.
                //
                // ONE RULE DECIDES BOTH HALVES OF THE CRIT QUESTION, and there is no crit special
                // case anywhere: STACKS MEASURE WHAT LANDED, THE CAP MEASURES WHAT WAS DECLARED. A
                // crit changes what lands, so stacks move with it -- the same reason scorch.yml
                // gives for armour slowing accrual, "stacks come from damage actually landed". A crit
                // does not change what was declared, so the ceiling does not move.
                //
                // UPGRADE TRIGGER: the day a SECOND consumer needs a crit-free magnitude, this stops
                // being a local convenience and a HitAmount(total, preCrit) record is owed -- the
                // symmetric twin of DamageOutcome, two facts in as two facts come out.
                //
                // SUPERSEDED 2026-12-20 (the burn pool): the cap basis above, `amount / crit.multiplier()`, is gone with the
                // cap. What goes into the pool is share x outcome.dealt() -- after Defense, crit included, not clamped --
                // which is Ben's "the hit's damage after Defense and including crits" exactly.
                ElementAccrual.forHit(ctx.elements(), ctx.statuses(), element, accrual, outcome)
                        .ifPresent(accrued -> {
                            // IMMUNITY (Q-W6): a listed entity type is never accrued onto. Empty for
                            // scorch; wither's list is withering.yml's.
                            if (accrued.immune().contains(entity.getType().key().value())) return;
                            switch (accrued.kind()) {
                                case SCORCH -> {
                                    // The vanilla flame is the same visual the explicit path sets, and
                                    // this is now the THIRD end of that coupling: the other two are
                                    // applyStatus's Scorch arm and RpgListeners' FIRE_TICK suppression,
                                    // which reads isScorched to token the vanilla burn away. All three
                                    // have to move together.
                                    //
                                    // THE FLAME FOLLOWS THE APPLICATION (the seat's A4 and Y3, 2026-11-27): a wet
                                    // body's application is refused inside apply, and a refusal sets no flame.
                                    if (ctx.scorch().apply(entity.getUniqueId(),
                                            new EntityTaskTarget(entity, ctx.scheduler(), ctx.log()),
                                            new EntityScorchSink(entity, ctx),
                                            accrued.dealt(), accrued.effectiveShare(), accrued.ticks(), sourceId,
                                            element, accrual.depth() + 1,
                                            // MANA BURN (F1, 2026-11-24; R8 2026-12-20): the hit decides the stored percent
                                            accrual)) {
                                        entity.setFireTicks(
                                                Math.max(entity.getFireTicks(), accrued.durationTicks()));
                                    }
                                }
                                // NO FIRE AND NO DEPTH: wither is not Ignite's (WS2, S2). The look is the
                                // vanilla potion, whose own damage RpgListeners tokens (Q-W7 a).
                                case WITHER -> {
                                    witherLook(accrued.durationTicks());
                                    ctx.wither().apply(entity.getUniqueId(),
                                            new EntityTaskTarget(entity, ctx.scheduler(), ctx.log()),
                                            new EntityScorchSink(entity, ctx),
                                            accrued.dealt(), accrued.effectiveShare(), accrued.ticks(), sourceId,
                                            element);
                                }
                            }
                        });

                // IGNITE'S SECOND CLAUSE: a fire hit that KILLS ignites what it killed, even though
                // the kill itself accrued nothing. The operator's rule -- "a mob killed by a fire
                // weapon should ignite even though it hasn't had time to scorch yet."
                //
                // THE ACCRUAL GATE IS NOT TOUCHED, DELIBERATELY. Widening `newCurrent > 0` to let a
                // lethal hit accrue would register a RepeatingTask AFTER the cleanup meant to cancel
                // it -- see forHit's javadoc, the ordering inversion. So the IGNITE trigger widens
                // and ACCRUAL does not: no stacks are granted, no ScorchStatus entry is created,
                // nothing is left to leak. The same predicate answers both, with the lethal
                // condition inverted rather than removed.
                //
                // `dealt > 0` IS NOT REDUNDANT WITH `newCurrent <= 0`, AND THIS IS THE SUBTLE ONE.
                // DamageOutcome.UNTRACKED is (0.0, 0.0), so an UNTRACKED target reads as
                // newCurrent <= 0 -- "dead" -- when there was never anything to kill. Accrual is
                // immune because it asks "is it still standing" and both readings agree on "no";
                // this clause asks "did this blow kill it", where they do NOT agree. dealt > 0 is
                // what separates "killed it" from "there was nothing there". See DamageOutcome's
                // KNOWN LIMITATION, which named this consumer before it existed.
                //
                // wasScorched: if it was already alight the listener owns this death and has
                // already blasted (or, since R6, HELD it for the arm above). Without this the two clauses would BOTH
                // fire and a neighbour would take two blasts.
                //
                // R6 (the burn pool, 2026-12-20): A FIRE HIT THAT KILLS ADDS ITS SHARE BEFORE THE BLAST IS PRICED, on both
                // clauses, once. A scorched mob that died inside this hit's store call was captured, forgotten and HELD by
                // RpgListeners.onEntityDeath (after its wet check), not blasted: it is blasted HERE, its unspent pool plus
                // this hit's share, credited and deepened exactly as clause 1 would have (CC'S CALL: the killing hit moves
                // the pool and the stored Mana Burn percent, which price the blast; it does not move the credit or the
                // depth, which clause 1 owned before the pool). `held` is non-null only when that happened.
                // A1: the decision is core's (Ignite.onHit), pure and tested; this only performs it.
                io.github.butterflysmp.rpg.core.combat.Ignite.OnHit ignites = io.github.butterflysmp.rpg.core.combat.Ignite.onHit(
                        aliveBefore, wasScorched, held != null, fireBlow, outcome.dealt(), outcome.newCurrent());
                double killShare = ignites == io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.NONE ? 0.0
                        : ElementAccrual.scorchAddedOnKill(ctx.elements(), ctx.statuses(), element, accrual, outcome);
                if (ignites == io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.HELD) {
                    IgniteBlasts.blast(ctx, entity, held.applier(), held.depth() + 1, held.pool() + killShare,
                            accrual.storedStampAfter(held.stamp()), maxBefore);
                }
                if (ignites == io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.FRESH) {
                    // ATTRIBUTION HERE IS NOT AN EXCEPTION TO "THE IGNITION IS THE FIRE'S DOING,
                    // NOT THE KILLING BLOW'S". A mob that was never scorched has no lighter, so
                    // there is no competing candidate -- and in this case THE KILLING BLOW IS THE
                    // FIRE. Crediting sourceId is that same rule reaching its only answer, not a
                    // second rule sitting beside it.
                    //
                    // A WET BODY DOES NOT IGNITE (the seat's E1, 2026-11-27, Ben: "Water should be able to put out
                    // every fire ability that scorches and ignites"): the same wet reading the application and the
                    // burn tick use, through E1's one table. Clause 1's twin is RpgListeners.onEntityDeath.
                    java.util.Optional<io.github.butterflysmp.rpg.core.combat.Douse.Cause> wet =
                            EntityScorchSink.wetness(entity);
                    if (io.github.butterflysmp.rpg.core.combat.Douse.atDeath(false, true, wet)
                            == io.github.butterflysmp.rpg.core.combat.Douse.Ignition.REFUSED) {
                        ctx.scorch().igniteRefused(entity.getUniqueId(), entity.getType().key().value(), wet.get());
                    } else {
                        // The pool is this hit's share alone (the mob had none); the stored percent is this hit's (R8).
                        IgniteBlasts.blast(ctx, entity, sourceId, accrual.depth() + 1, killShare,
                                accrual.storedStampAfter(0.0), maxBefore);
                    }
                }

                // Aggro-on-hit: the target turns on its attacker -- vanilla's expected default.
                // Ability damage flashes without a vanilla hit, so it would otherwise provoke
                // nothing (mobs wander off while you whittle them); a mob caught in an ember's burst
                // must turn on the caster, who has already dashed away -- correct for a kite tool.
                // Melee already aggros via its tokened vanilla event, so re-targeting the same player
                // here is harmless. Unresolvable/cross-region sources (null) simply don't aggro.
                //
                // A SELF-ATTRIBUTED HIT MUST NOT AGGRO ITS TARGET ONTO ITSELF, and that became
                // reachable the day the vanilla damage boundary landed: environmental damage names no
                // dealer, so RpgListeners.attributableId falls back to the target's own id, and a mob
                // taking fall damage would otherwise call setTarget(itself) -- dropping whatever it
                // was actually chasing. Nothing before that could reach this line with source ==
                // entity, which is why the guard was not needed until now.
                if (entity instanceof Mob mob && source instanceof LivingEntity attacker
                        && !entity.equals(attacker)) {
                    // Through the engine's one targeting seam (the Blink Tome's K7): a blinked attacker is hidden, so a
                    // hit credited to him (his summon's, his burning ground's) does not turn the mob back onto him.
                    MobTargets.set(mob, attacker, ctx.targetGuard(), ctx.provocation());
                }

                // Manual red hurt flash for the ability path (no vanilla event fired). The i-frame
                // gate keeps melee (flashed by its own vanilla event) from flashing twice.
                if (entity.getNoDamageTicks() == 0) {
                    entity.playHurtAnimation(0f);
                }
                // THE HURT SOUND (Ben, 2026-12-18: "Bug, when a knell hits a player, there is no hit sound"; SEAT
                // PLACEHOLDER 2026-12-18, OPEN FOR BEN): a PLAYER whose hit passed the flash's own gate and dealt more than
                // zero hears vanilla's hurt sound, and so do those near him. The flash above is not changed. See
                // PlayerHurtSound (the rule) and PlayerHurtSounds (the call).
                if (io.github.butterflysmp.rpg.core.combat.PlayerHurtSound.sounds(
                        entity instanceof Player, entity.getNoDamageTicks() == 0, outcome.dealt())) {
                    PlayerHurtSounds.play(entity, PlayerHurtSounds.REGISTRY_KEY, ctx.mobTrace(), ctx.log()::info,
                            Bukkit::getCurrentTick);
                }
                return outcome;
        }

        /**
         * SOUL BOND, S4 to S6 (the seat's brief of 2026-12-08): is this hit on {@code rider} taken by the summon he sits on?
         * If so, it is applied to it HERE, now, as a MOB-side hit with the hit's own amount, crit, defence rule, element and
         * accrual (S5); the summon's {@code applyNow} reduces it once (S3) and its own defence prices it, never his. The hit
         * that empties it is absorbed whole and kills it, and the death's removal dismounts him in the same call (S6). One
         * {@code RIDE bond} line per hit taken (S8).
         *
         * <p><b>The credit</b> is the hit's own, except a hit whose credit was HIMSELF or nobody (a fall, fire, drowning: the
         * reroute credits its victim): that hit credits the BODY, the same convention moved to the new victim. CC'S CALL
         * (2026-12-08): credited to him, the aggro line below would turn his own summon onto its rider. Nothing is lost: a
         * summon's death gives no souls ({@code SoulKills}), no drops and no XP (ruling D).
         *
         * <p><b>The thread.</b> A rider and his vehicle are one passenger stack, so on the rider's thread the body is owned too;
         * the check below is Folia's belt, and on Paper it always holds. If it ever fails, the hit stays HIS, never lost.
         */
        private boolean takenByBond(Player rider, io.github.butterflysmp.rpg.core.mob.MobHostility.Side attackerSide,
                                    double amount, UUID sourceId, CritState crit, DefenseRule defense, String element,
                                    HitAccrual accrual, boolean voidTick) {
            UUID him = rider.getUniqueId();
            java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonStore.Riding> riding = ctx.summons().riding(him);
            if (riding.isEmpty()) return false;
            UUID bodyId = riding.get().body();
            if (!(rider.getVehicle() instanceof LivingEntity body) || !body.getUniqueId().equals(bodyId)) return false;
            java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonStore.Summon> summon = ctx.summons().of(bodyId);
            boolean seatedOnOwn = summon.isPresent() && summon.get().owner().equals(him);
            double bond = summon.map(s -> s.enchants().bond()).orElse(0.0);
            io.github.butterflysmp.rpg.core.summon.SoulBond.Source source = io.github.butterflysmp.rpg.core.summon.SoulBond.classify(
                    voidTick, CombatSides.attackerOf(attackerSide, () -> CombatSides.ofSource(sourceId, ctx.keys())),
                    him.equals(sourceId), sourceId == null);
            if (!io.github.butterflysmp.rpg.core.summon.SoulBond.takenBySummon(seatedOnOwn, bond, source, amount)) return false;
            if (!Bukkit.isOwnedByCurrentRegion(body)) return false;
            UUID credit = source == io.github.butterflysmp.rpg.core.summon.SoulBond.Source.WORLD_OR_SELF ? bodyId : sourceId;
            DamageOutcome took = new Handle(body, ctx).applyNow(io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB,
                    amount, credit, crit, defense, element, accrual, HitOrigin.SORTED, false);
            ctx.log().info(io.github.butterflysmp.rpg.core.summon.SummonTrace.rideBond(him, bodyId, amount,
                    took == null ? 0.0 : took.dealt(), source, Bukkit.getCurrentTick()));
            return true;
        }

        /**
         * S7 (Soul Bond, 2026-12-08): ONE VOID TICK, which is HIS whatever he sits on. The void tick names him as its own
         * source, as a fall does, so the seam is told which one it is rather than guessing from the figures.
         */
        void applyVoidTick(double amount, CritState crit, DefenseRule defense) {
            ctx.scheduler().onEntity(entity, () -> applyNow(null, amount, entity.getUniqueId(), crit, defense, null,
                    HitAccrual.weapon(), HitOrigin.SORTED, true));
        }

        /**
         * Raise the target's CUSTOM health, through the same store seam {@link #applyDamage} drains.
         *
         * <p><b>This wrote vanilla health until Stats Slice 1, and that made every content
         * {@code heal:} effect a silent no-op.</b> It called {@code entity.setHealth} against the
         * vanilla MAX_HEALTH attribute -- but for a player that attribute is a DISPLAY, written by
         * {@code HeartBarRenderer} from the custom numbers on the next HealthChange or the next
         * reconcile tick. So {@code rekindle.yml}'s heal (Rekindle, since renamed Recall) moved the bar
         * for a fraction of a second
         * and was then overwritten back, healing exactly zero of the health that combat actually
         * uses. Nothing errored; the effect simply did nothing, which is why it survived.
         *
         * <p>The gap was known and recorded -- {@code /rpg mobheal} calls {@code CombatantStats.heal}
         * directly with a comment saying this port is vanilla-only -- and it is closed here rather
         * than in a slice of its own because this is the slice that makes healing a real mechanism.
         *
         * <p>No clamp and no max read: {@code CombatantStats.heal} caps at the combatant's own custom
         * max, so there is nothing left here to get wrong. A no-op on an untracked combatant, like
         * every other call into that store.
         *
         * <p><b>Attributed to the TARGET, because the port carries no source.</b>
         * {@code CombatantHandle.applyHeal} takes only an amount, unlike {@code applyDamage} which
         * takes a {@code sourceId}, so there is no caster to credit without widening the port -- and
         * nothing reads a HEAL's dealer today ({@code DamagePopupManager} filters to DAMAGE). Self-
         * attribution is the honest placeholder rather than a null that would read as "unknown", and
         * it matches what {@code /rpg heal} and the regeneration loop already pass. The faction bit
         * is derived rather than hardcoded, so the seam never claims a player heal came from a mob.
         */
        @Override public void applyHeal(double amount) {
            ctx.scheduler().onEntity(entity, () -> {
                // A shot is never healed (it has no health): a heal is not an attack, so it does not destroy one.
                if (entity.getPersistentDataContainer().has(ctx.keys().mobShot)) return;
                ctx.stats().heal(entity.getUniqueId(), amount,
                        entity.getUniqueId(), entity instanceof Player);
            });
        }

        /**
         * PURIFY'S CLEANSE (Update 6, 2026-12-20; Ben: "Ours and the normal game's", and "Fire on the player is put out"),
         * on this body's own thread. In order, each named in the line only if it was there:
         * <ol>
         *   <li>{@code scorch}: the burn forgotten and its flame cleared, as a splash douses it ({@code ScorchStatus.douse}'s
         *       two steps, without its douse line);</li>
         *   <li>{@code withering}: forgotten, and its WITHER potion (its look) stripped ({@link WitherPotion});</li>
         *   <li>{@code freeze}, {@code rooted}, {@code soaked}: ended ({@code ImmobilizeStatus.end},
         *       {@code SoakedStatus.end}); each releases its speed modifier at its next tick, on this thread, as an
         *       expiry does;</li>
         *   <li>every vanilla effect the server classes HARMFUL ({@code PotionEffectType#getEffectCategory}, read from the
         *       pinned paper-api jar; the server's own list, not a hand-written one), by its key;</li>
         *   <li>{@code fire}: fire ticks set to 0.</li>
         * </ol>
         * {@code PURIFY cleanse player=<caster> target=<body> removed=[...] tick=<n>} under the mob trace switch.
         */
        @Override public void cleanse(UUID casterId) {
            ctx.scheduler().onEntity(entity, () -> {
                UUID id = entity.getUniqueId();
                java.util.List<String> removed = new java.util.ArrayList<>();
                if (ctx.scorch().isScorched(id)) {
                    ctx.scorch().forget(id);
                    new EntityScorchSink(entity, ctx).clearFlame();
                    removed.add("scorch");
                }
                if (ctx.wither().isActive(id)) {
                    WitherPotion.forgetAndStrip(ctx.wither(), entity);
                    removed.add("withering");
                }
                if (ctx.freeze().end(id)) removed.add("freeze");
                if (ctx.immobilize().end(id)) removed.add("rooted");
                if (ctx.soaked().end(id)) removed.add("soaked");
                for (PotionEffect effect : java.util.List.copyOf(entity.getActivePotionEffects())) {
                    if (effect.getType().getEffectCategory() != PotionEffectType.Category.HARMFUL) continue;
                    entity.removePotionEffect(effect.getType());
                    removed.add(effect.getType().getKey().value());
                }
                if (entity.getFireTicks() > 0) {
                    entity.setFireTicks(0);
                    removed.add("fire");
                }
                if (ctx.mobTrace().getAsBoolean()) {
                    Player caster = Bukkit.getPlayer(casterId);
                    String target = entity instanceof Player p ? p.getName() : entity.getType().key().value();
                    ctx.log().info("PURIFY cleanse player=" + (caster == null ? casterId.toString() : caster.getName())
                            + " target=" + target + " removed=" + removed + " tick=" + Bukkit.getCurrentTick());
                }
            });
        }

        @Override public void applyKnockback(Vec3 direction, double strength) {
            ctx.scheduler().onEntity(entity, () -> {
                // A push is part of an attack: on a shot it destroys it (step R7a), and the shot is never moved.
                if (ctx.shots().strike(entity, String.format(java.util.Locale.ROOT, "ability knockback=%.3f", strength))) {
                    return;
                }
                if (ctx.shields().suppressRider(entity, String.format(java.util.Locale.ROOT, "knockback=%.3f", strength))) return;
                // M7 (amendment 2, SEAT PLACEHOLDER 2026-12-17): a creative or spectator player is not pushed. Every caller
                // pushes a struck victim, never the caster. After the shot and the shield, which only act on mobs, as the
                // pull's ImplosionFooting.exempt comes after its shot check.
                if (refusedKnockbackByMode(strength)) return;
                if (unhurtable()) return;   // V5 (2026-12-19): a summon that cannot be hurt is not pushed by a hit
                // K2 (2026-12-09): the sum moved to core unchanged, so a test executes it beside vanilla's.
                Vector now = entity.getVelocity();
                Vec3 after = io.github.butterflysmp.rpg.core.combat.KnockbackPush.added(
                        new Vec3(now.getX(), now.getY(), now.getZ()), direction, strength);
                entity.setVelocity(new Vector(after.x(), after.y(), after.z()));
            });
        }

        /**
         * The dash impulse. REPLACES velocity rather than adding to it (unlike knockback), so a
         * dash covers its intended distance no matter what momentum the caster was already
         * carrying -- direction*speed is a whole velocity, computed core-side. Vanilla physics
         * takes it from here: walls stop them, ledges drop them.
         */
        @Override public void applyImpulse(Vec3 velocity) {
            ctx.scheduler().onEntity(entity, () -> {
                if (ctx.shots().strike(entity, "ability impulse")) return;   // step R7a: a shot is never moved by us
                if (ctx.shields().suppressRider(entity, "impulse")) return;   // step R7b: nothing rides an absorbed hit
                entity.setVelocity(new Vector(velocity.x(), velocity.y(), velocity.z()));
            });
        }

        /**
         * THE VOID IMPLOSION'S PULL, an ability's use of the shape (2026-11-17). On this entity's own thread: a shot's
         * carrier is never moved (a pull is not an attack, so unlike a knockback it does not destroy the shot either), a
         * creative or spectator player is exempt, and everyone else is asked of core's shape with its own footing
         * ({@link ImplosionFooting}, the reader the Phage's blast uses) and the capped impulse ADDED to its velocity.
         * One {@code PULL} line per victim: the footing is readable only here, on the victim's thread, so an ability's
         * implosion cannot print one line for all its victims as the Phage's blast does.
         */
        @Override public void applyPull(Vec3 origin, Implosion shape) {
            ctx.scheduler().onEntity(entity, () -> {
                if (entity.getPersistentDataContainer().has(ctx.keys().mobShot)) return;
                if (ImplosionFooting.exempt(entity)) return;
                if (unhurtable()) return;   // V5 (2026-12-19): nor pulled
                Implosion.Pull pull = shape.pull(origin, ImplosionFooting.of(entity, shape.resistance())).orElse(null);
                if (pull == null) return;   // beyond the reach by now
                ctx.log().info(String.format(java.util.Locale.ROOT,
                        "PULL id=%s d=%.3f h=%.3f ground=%b tf=%.6f strength=%.6f cap=%.6f pull=%.6f capped=%b"
                                + " lift=%.6f apex=%.3f rest=%.3f safe=%b",
                        entity.getUniqueId(), pull.distance(), pull.horizontal(), pull.onGround(), pull.travelFactor(),
                        pull.strength(), pull.capSpeed(), pull.applied(), pull.capped(), pull.vertical(), pull.apex(),
                        pull.travel(), pull.safeLanding()));
                Vec3 i = pull.impulse();
                if (i.x() == 0 && i.y() == 0 && i.z() == 0) return;
                // The lift can carry a victim near the origin above the safe fall (Implosion.SAFE_FALL_MARGIN): the
                // dash's mark (ruling 31) covers that landing, armed in the same task, before the take-off.
                if (pull.safeLanding()) ctx.safeLandings().arm(entity, ctx.scheduler());
                entity.setVelocity(entity.getVelocity().add(new Vector(i.x(), i.y(), i.z())));
            });
        }

        /**
         * Ruling 31 (section 7.6): no fall damage from this entity's next landing. Queued on the entity's scheduler
         * AFTER the impulse's own task, so the mark exists before the take-off.
         */
        @Override public void armSafeLanding() {
            ctx.scheduler().onEntity(entity, () -> ctx.safeLandings().arm(entity, ctx.scheduler()));
        }

        /** The same mark, carrying Sunder's slam (S1, the seat's ruling 5). Queued the same way, for the same reason. */
        @Override public void armLanding(io.github.butterflysmp.rpg.core.build.LandingHook hook) {
            ctx.scheduler().onEntity(entity, () -> ctx.safeLandings().arm(entity, ctx.scheduler(), hook));
        }

        /**
         * duration and amplifier come from the ability; the status definition only says
         * what kind of thing a "scorch" is. An unknown id is a content mistake, not a
         * programming error: warn once and let the rest of the detonation land.
         */
        @Override public void applyStatus(String statusId, int durationTicks, int amplifier,
                                          UUID applierId, double sourceDamage) {
            StatusDefinition def = ctx.statuses().find(statusId).orElse(null);
            if (def == null) {
                ctx.warnOnce("Unknown status_id '" + statusId + "'; no status applied");
                return;
            }
            ctx.scheduler().onEntity(entity, () -> {
                // STATUSES NEVER ATTACH TO A SHOT (step R7a, the seat's ruling 2): a hit that would apply one destroys
                // it instead. Wither, Ignite's scorch, Freeze, Rooted, Soaked: every status lands here or in
                // applyDamage's accrual, and both ask first.
                if (refusedBySides(applierId, null, "status=" + statusId)) return;   // 2b: the same guard, for a status
                if (refusedStatusByMode(applierId, statusId)) return;   // brief M, M6: not on him in creative, unless his own
                if (unhurtable()) return;   // V5 (2026-12-19): no status lands on a summon that cannot be hurt
                if (ctx.shots().strike(entity, "ability status=" + statusId)) return;
                if (ctx.shields().suppressRider(entity, "status=" + statusId)) return;   // step R7b
                switch (def) {
                    // Extend a burn, never shorten it. A 2s scorch pulse must not stomp
                    // the 10s burn someone already took from flint and steel.
                    case StatusDefinition.Fire ignored ->
                            entity.setFireTicks(Math.max(entity.getFireTicks(), durationTicks));

                    // Scorch: the burn's LOOK from vanilla, the burn's DAMAGE from us.
                    //
                    // setFireTicks stays, because the operator asked to keep the visual -- and it is
                    // the same Math.max as Fire's, for the same reason. What does NOT stay is
                    // vanilla's damage: RpgListeners.onEnvironmentalDamage suppresses the FIRE_TICK
                    // of a victim with live stacks, so the bar burns on OUR 20-tick clock, capped and
                    // credited, instead of on vanilla's uncapped one credited to the victim.
                    //
                    // A SHARED VISUAL IS A COUPLING. Here the coupling is deliberate and both ends
                    // are named: this line and the suppression gate. Delete either and the burn
                    // either doubles or goes invisible.
                    case StatusDefinition.Scorch scorchDef -> {

                        // R10 (the burn pool, 2026-12-20): the pool gains share x the declared damage. Non-positive means
                        // the payload declared no damage, so there is no BASIS: fall back to today's figure, LOUDLY. See
                        // Scorch.UNDECLARED_DAMAGE. No Mana Burn on this route (no weapon's hit is behind it).
                        double basis = sourceDamage;
                        if (basis <= 0) {
                            ctx.warnOnce("Status '" + statusId + "' was applied by a payload declaring"
                                    + " no damage, so it has no basis for its burn; falling back to "
                                    + Scorch.UNDECLARED_DAMAGE + ". Give the payload a damage effect.");
                            basis = Scorch.UNDECLARED_DAMAGE;
                        }
                        // FORWARD COVER, AND THE REASON THIS ARM HAS NO CONTENT CALLERS TODAY.
                        // The content pass stripped every `type: status, status_id: scorch`, so only
                        // the dev apply command reaches this. THE SCHEMA STILL PERMITS ONE, though --
                        // and if explicit scorch is ever authored again, ITS BASIS IS THE CAST'S HEADLINE
                        // (caster.payloadDamage(), before Defense, with no crit) while accrual's is the hit's
                        // dealt, after Defense. On a fire hit both would add to one pool. Do not author one.
                        // (Until 2026-12-20 this warned that the two CAPS would disagree by a factor of two.)
                        // THE FLAME FOLLOWS THE APPLICATION (A4, Y3), as the accrual arm: a wet body is refused
                        // inside apply and gets no flame. The flame used to be set first, before the cap.
                        boolean applied = ctx.scorch().apply(entity.getUniqueId(),
                                new EntityTaskTarget(entity, ctx.scheduler(), ctx.log()),
                                new EntityScorchSink(entity, ctx),
                                // THE WINDOW: this route's own duration, in whole periods rounded up (CC'S CALL: the dev
                                // command's operator-chosen duration is kept, as before the pool; content cannot reach here)
                                basis, scorchDef.share(),
                                io.github.butterflysmp.rpg.core.combat.BurnPool.ticksFor(durationTicks, Scorch.PERIOD_TICKS),
                                applierId,
                                // NO ELEMENT: a dev-applied scorch has no element behind it, so its
                                // burn draws an unmarked number. Honest rather than tidy -- inventing
                                // "fire" here would mark a burn nothing elemental lit.
                                null,
                                // DEPTH 0: no blast caused a dev application, so a mob scorched this
                                // way ignites at depth 1 -- identical to a player weapon kill, which
                                // is the same 0 arriving through HitAccrual.weapon().
                                0, HitAccrual.weapon());
                        if (applied) entity.setFireTicks(Math.max(entity.getFireTicks(), durationTicks));
                    }

                    // Wither (WITHER-STATUS): the explicit route, which only the dev apply command
                    // reaches -- no content authors `type: status, status_id: withering`; the bow's
                    // wither comes from its element. Immunity first (Q-W6), then the Scorch arm's
                    // undeclared-damage fallback, SHARED rather than copied into a second constant: it
                    // belongs to this apply path, not to a status. WS2b's rows read it (as cap 2.0, before the pool).
                    case StatusDefinition.Wither wither -> {
                        if (wither.isImmune(entity.getType().key().value())) return;
                        double basis = sourceDamage;   // R10, as the Scorch arm
                        if (basis <= 0) {
                            ctx.warnOnce("Status '" + statusId + "' was applied by a payload declaring"
                                    + " no damage, so it has no basis for its burn; falling back to "
                                    + Scorch.UNDECLARED_DAMAGE + ". Give the payload a damage effect.");
                            basis = Scorch.UNDECLARED_DAMAGE;
                        }
                        witherLook(durationTicks);
                        // NO ELEMENT, as the Scorch arm: nothing elemental applied a dev wither.
                        ctx.wither().apply(entity.getUniqueId(),
                                new EntityTaskTarget(entity, ctx.scheduler(), ctx.log()),
                                new EntityScorchSink(entity, ctx),
                                basis, wither.share(),
                                io.github.butterflysmp.rpg.core.combat.BurnPool.ticksFor(durationTicks,
                                        io.github.butterflysmp.rpg.core.combat.Wither.PERIOD_TICKS),
                                applierId, null);
                    }

                    case StatusDefinition.Potion potion -> {
                        PotionEffectType type = potionEffect(potion.potionType());
                        if (type == null) {
                            ctx.warnOnce("Unknown potion_type '" + potion.potionType()
                                    + "' for status '" + statusId + "'; no status applied");
                            return;
                        }
                        // PotionEffect's amplifier is 0-based: 0 is level I.
                        entity.addPotionEffect(new PotionEffect(type, durationTicks, amplifier));
                    }

                    // Mob-only for now. A player would fight the client's own movement
                    // prediction and get a broken half-immobilize; skip rather than half-work.
                    // MOVEMENT_SPEED=0 kills the AI drive; velocity-zero kills knockback/jumps.
                    // Rooted and Freeze are the two configurations: Freeze uses its own instance
                    // and key (so all three movement modifiers coexist) and adds attack
                    // suppression -- the RpgListeners cancel a frozen mob's attacks while
                    // ctx.freeze().isImmobilized(id) holds.
                    case StatusDefinition.Immobilize immobilize -> {
                        if (entity instanceof Player) return;
                        RepeatingTaskTarget target = new EntityTaskTarget(entity, ctx.scheduler(), ctx.log());
                        // Captured ONCE here, on the entity thread. A refresh (re-apply) reuses the
                        // running task and its original anchor -- the mob is already pinned there, so
                        // it can't have walked between casts. holdInPlace pins position while the AI
                        // keeps running (so a rooted archer still shoots and tracks you).
                        Location anchor = entity.getLocation().clone();
                        if (immobilize.suppressAttacks()) {
                            SpeedAttribute speed = new EntitySpeedAttribute(entity, ctx.keys().freeze);
                            ctx.freeze().apply(entity.getUniqueId(), target, speed, durationTicks, () -> {
                                holdInPlace(entity, anchor, ctx.anchorDrift());
                                // A frozen creeper does not explode: pause its swell each tick so it
                                // never sits primed and detonates the instant it unfreezes. The
                                // ExplosionPrimeEvent cancel in RpgListeners is the guaranteed backstop.
                                if (entity instanceof Creeper creeper) {
                                    creeper.setIgnited(false);
                                    creeper.setFuseTicks(creeper.getMaxFuseTicks());
                                }
                            });
                        } else {
                            SpeedAttribute speed = new EntitySpeedAttribute(entity, ctx.keys().rooted);
                            ctx.immobilize().apply(entity.getUniqueId(), target, speed, durationTicks,
                                    () -> holdInPlace(entity, anchor, ctx.anchorDrift()));
                        }
                    }

                    // Stacking slow. Mob-only for the same reason as Immobilize. The stack +
                    // cleanup logic lives in SoakedStatus; here we only bind the two seams.
                    case StatusDefinition.Soaked ignored -> {
                        if (entity instanceof Player) return;
                        RepeatingTaskTarget target = new EntityTaskTarget(entity, ctx.scheduler(), ctx.log());
                        SpeedAttribute speed = new EntitySpeedAttribute(entity, ctx.keys().soaked);
                        ctx.soaked().apply(entity.getUniqueId(), target, speed, durationTicks);
                    }
                }
            });
        }

        /**
         * The key's syntax was validated at load, so this cannot throw. A null means the
         * key is well-formed but names no effect -- which ContentValidator already warned
         * about at startup. MOB_EFFECT, not the obsolete EFFECT alias.
         */
        private static PotionEffectType potionEffect(NamespacedKey key) {
            return Registry.MOB_EFFECT.get(key);
        }

        /**
         * WITHER'S LOOK IS THE VANILLA POTION, AND ITS DAMAGE IS NOT OURS TO TAKE (Q-W7 a, the seat's
         * fill, 2026-09-30). Wither I for the window: the dark swirl on anything, black hearts and the
         * HUD icon on a player (client-side, UNVERIFIED). Its amplifier 0 is vanilla's 40-tick cadence,
         * our own clock's too, but the two clocks are NOT phase-locked and need not be.
         *
         * <p><b>A SHARED VISUAL IS A COUPLING, WITH THREE ENDS, as Scorch's fire ticks are:</b> this line,
         * the WITHER gate in {@code RpgListeners.onEnvironmentalDamage} (which tokens the potion's own
         * 1.0 damage while {@code wither().isActive}), and the potion's expiry on vanilla's clock. Delete
         * the gate and every tick lands twice -- ours, plus vanilla's rerouted into custom HP uncredited.
         *
         * <p>A refresh re-adds it at the full window, and vanilla keeps the longer of the two. The
         * immune types are exactly the ones Paper refuses this potion on
         * ({@code immune-to-wither-effect}), and they never reach this line.
         */
        private void witherLook(int durationTicks) {
            entity.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, durationTicks, 0));
        }

        /**
         * Pin an immobilized mob to its anchor each tick: lock X/Z (walk, strafe), cap Y (slime
         * hop, climb; falling still allowed), then zero velocity (knockback). The teleport keeps
         * the mob's CURRENT yaw/pitch -- live facing, not the anchor's -- so a rooted archer keeps
         * tracking and can still shoot you. The pure decision is ImmobilizePhysics.correction; this
         * is its Bukkit binding, run on the entity's own thread from the immobilize's per-tick.
         * (Fliers are not specially handled -- an accepted compromise; see DESIGN-status-effects.md.)
         *
         * <p>These are the per-tick belts behind immobilization. DO NOT delete them as "redundant"
         * with the EntityMoveEvent veto (RpgListeners.onImmobilizedMove) -- that veto is the PRIMARY
         * stop, but it fires for every entity (a cost) and could miss an edge case; these are the
         * defense that keeps a mob still if the veto ever doesn't fire, and each stops a DIFFERENT
         * motion source. Delete them and the strafe creep comes back. The layers, and why each exists:
         *
         * <ul>
         *   <li>EntityMoveEvent veto (elsewhere): vetoes AI-committed translation before it commits.
         *   <li>MOVEMENT_SPEED=0 (the speed modifier, in ImmobilizeStatus): kills the AI's movement DRIVE.
         *   <li>stopPathfinding (here): cancels the navigation approach path so there's less to veto.
         *   <li>velocity-zero (here): stops momentum/knockback velocity ACCUMULATING behind the veto,
         *       so a mob doesn't lurch when it unfreezes or if one move slips.
         *   <li>the position anchor (here): the SAFETY NET -- if a move ever slips the event, snap
         *       back. With the veto working it never triggers (the mob never drifts), so it stays
         *       dormant.
         * </ul>
         */
        private static void holdInPlace(LivingEntity entity, Location anchor, double drift) {
            if (entity instanceof Mob mob) mob.getPathfinder().stopPathfinding();
            Location cur = entity.getLocation();
            double[] fix = ImmobilizePhysics.correction(cur.getX(), cur.getY(), cur.getZ(),
                    anchor.getX(), anchor.getY(), anchor.getZ(), drift * drift);
            if (fix != null) {
                entity.teleport(new Location(cur.getWorld(), fix[0], fix[1], fix[2],
                        cur.getYaw(), cur.getPitch()));
            }
            entity.setVelocity(new Vector(0, 0, 0));
        }
    }
}
