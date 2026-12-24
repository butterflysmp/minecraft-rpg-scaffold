package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;

import java.util.Set;

/**
 * Casting an ability, end to end, with zero knowledge of Minecraft.
 * Everything here is exercised by unit tests, not by restarting a server.
 *
 * cast() DECIDES; it does not EXECUTE. It resolves the ability, checks and
 * consumes the cooldown and the resource cost, and hands back a description of
 * what should happen. The caller passes the Success to a CastExecutor.
 *
 * This split exists because resolving where a cast lands reads the world:
 * combatantsNear and castRay are backed by World#getNearbyEntities and
 * World#rayTrace, which are only legal on the region thread owning that chunk.
 * Resolving inline would run them on whatever thread called cast().
 *
 * On which thread, exactly? Today: the one owning the caster's AIM ORIGIN -- their
 * eye. See RpgCommand, which wraps the CastExecutor in onRegion(eye, ...).
 *
 * That is correct for Self and for Melee, whose reach is a few blocks. It is NOT
 * correct for Ray, whose 30-block range can cross into another region, nor for any
 * Burst or Area whose origin is that distant impact. An earlier version of this
 * javadoc claimed the caller hops to "the thread that owns the impact point". That
 * is unimplementable: the impact point is what CastExecutor computes. You cannot hop
 * to the region owning a location you have not yet resolved.
 *
 * The consequence is a Folia-only defect -- on Paper every region scheduler runs on
 * the main thread, so it cannot be reproduced here. Fixing it means stepping a ray
 * across regions the way CastExecutor.step already steps a projectile. See NEXT.md,
 * Commit C.
 */
public final class AbilityService {
    private final AbilityRegistry registry;
    private final CooldownTracker cooldowns;
    private final ResourcePool resources;

    public AbilityService(AbilityRegistry registry, CooldownTracker cooldowns, ResourcePool resources) {
        this.registry = registry;
        this.cooldowns = cooldowns;
        this.resources = resources;
    }

    /**
     * T8 (the seat, 2026-11-28): told of EVERY cooldown this service starts, reduced or not, with the key it is stored
     * under and the {@link io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start} it was started from. Called on
     * the caster's own thread, inside {@link #resolve}, after the tracker is written. The paper side writes the
     * {@code COOLDOWN start} trace line from it. Java note: a functional interface is one with a single method, so a
     * lambda can stand in for it.
     */
    @FunctionalInterface
    public interface CooldownStarts {
        void started(java.util.UUID caster, String key, io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start start);
    }

    private volatile CooldownStarts cooldownStarts = (caster, key, start) -> { };

    /** Bind the T8 listener (once, at enable). */
    public void onCooldownStart(CooldownStarts listener) {
        this.cooldownStarts = listener == null ? (caster, key, start) -> { } : listener;
    }

    /**
     * THE BLINK'S B4 (the seat, 2026-12-01): told of EVERY cast this service ACCEPTS, a weapon trigger or a stone's cast,
     * active or ultimate, and a recast's follow-up through {@link #castUnchecked}; never of a refused one (on cooldown,
     * no mana, no souls, locked, unknown). Called on the caster's own thread after the cooldown and the cost are taken,
     * before the {@code Success} is returned. The paper side ends a blinked state from it when the cast's
     * {@code CastSpec.endsBlink()}: the ONE place a cast ends the invisibility.
     */
    @FunctionalInterface
    public interface CastAccepted {
        void accepted(java.util.UUID caster, AbilityDefinition ability);
    }

    private volatile CastAccepted castAccepted = (caster, ability) -> { };

    /** Bind the B4 listener (once, at enable). */
    public void onCastAccepted(CastAccepted listener) {
        this.castAccepted = listener == null ? (caster, ability) -> { } : listener;
    }

    /**
     * THE DECOY'S O8 (update 7's Levitate, 2026-12-21; BEN: "Everything except summoner weapons ends it early"): told of
     * EVERY accepted cast at the same three points as {@link CastAccepted}, and also whether it was a WEAPON trigger
     * ({@link #fireTrigger}) rather than a stone's cast, a recast's follow-up or a repeat, so the paper side can spare a
     * Summoner weapon's trigger and nothing else. A second listener rather than a changed {@link CastAccepted}, so the
     * Blink's one wiring is untouched.
     */
    @FunctionalInterface
    public interface CastAcceptedBy {
        void accepted(java.util.UUID caster, AbilityDefinition ability, boolean weaponTrigger);
    }

    private volatile CastAcceptedBy castAcceptedBy = (caster, ability, weaponTrigger) -> { };

    /** Bind the O8 listener (once, at enable). */
    public void onCastAcceptedBy(CastAcceptedBy listener) {
        this.castAcceptedBy = listener == null ? (caster, ability, weaponTrigger) -> { } : listener;
    }

    /**
     * A sealed interface lists exactly which types may implement it, so a switch
     * over a CastResult is checked for exhaustiveness by the compiler.
     */
    public sealed interface CastResult {
        /**
         * Carries a SNAPSHOT of the caster, never the caster. RpgCommand closes over a
         * Success in the lambda it hands to onRegion(...), and RegionScheduler.execute
         * promises only to run the task on the owning region -- not to run it inline, this
         * tick. A live handle crossing that boundary would be an entity outliving its tick.
         * An immutable record crossing it is merely a photograph.
         *
         * The snapshot rather than a bare UUID, because a Self cast detonates at the
         * caster's feet, and a UUID cannot say where those are.
         *
         * Note it carries the AIM, not a resolved target: nothing has looked at
         * the world yet, because nothing here is on the right thread to do so.
         */
        /**
         * {@code weaponTrigger}: was this a WEAPON trigger ({@link AbilityService#fireTrigger}) rather than an
         * ability cast? The one fact the two paths still differ on here, carried so {@code CastExecutor} can mark the
         * {@code Caster} a weapon hit ({@code Caster.withWeaponHit}), which re-attaches a volley's behaviours (it carried
         * the level damage bonus too until 2026-12-12, when Ben removed that bonus). A copy of a Success must carry it: see {@code DashAim}.
         *
         * <p>{@code consumed} (the seat's U3, 2026-11-29): what the cost took. For a cost of ALL it is N, the amount the
         * one atomic spend took, FROZEN at the cast and read by the cast ({@code CastSpec.ConsumedBurst}); for a fixed
         * cost it is the amount; for a copy (DashAim) it is carried.
         */
        record Success(AbilityDefinition ability, CombatantSnapshot caster, Aim aim, boolean weaponTrigger,
                       double consumed) implements CastResult {

            /** A Success that spent nothing the cast reads: every construction before U3. */
            public Success(AbilityDefinition ability, CombatantSnapshot caster, Aim aim, boolean weaponTrigger) {
                this(ability, caster, aim, weaponTrigger, 0);
            }
        }

        record OnCooldown(long ticksRemaining) implements CastResult {}

        record InsufficientResource(String resourceId, double required, double available)
                implements CastResult {}

        record UnknownAbility(String id) implements CastResult {}

        /**
         * The ability exists, but this caster is not permitted to cast it -- it is not
         * in their granted set. core is handed that set; it never learns what an
         * archetype is. Returned BEFORE the cooldown and mana checks, so a caster
         * who cannot cast never trips a cooldown or spends mana.
         */
        record Locked(String id) implements CastResult {}

        /**
         * The weapon binds this trigger, but the weapon is BROKEN -- worn to its floor and inert
         * until repaired. An RPG weapon is never destroyed, so "broken" is a state a gate reads
         * rather than an item that is gone; see {@code core.weapon.Durability}.
         *
         * The only arm minted OUTSIDE this class. {@code AbilityService} never returns it: deciding
         * it needs the held item's durability, and core cannot read an ItemStack. Paper's
         * {@code WeaponFire.attempt} mints it, after resolving that the weapon binds the input and
         * BEFORE any cooldown or resource is touched -- same standing as {@link Locked}, so a broken
         * weapon spends nothing and trips no cooldown.
         *
         * It lives in this sealed interface anyway, rather than being a paper-local signal, so the
         * two exhaustive switches over CastResult must handle it or fail to compile. A refusal the
         * caller can forget to render is a weapon that silently does nothing.
         */
        record Broken() implements CastResult {}

        /**
         * A SUMMON CAST REFUSED BEFORE IT WAS CHARGED (the Summoner slice, 3b; D6): the cap is full, or his
         * max_summons has no reading. No mana spent, no cooldown started; {@code notice} is the one line he is shown
         * (SEAT PLACEHOLDER wording). Produced only by the summon service, never by {@link #fireTrigger}.
         */
        record SummonRefused(String notice) implements CastResult {}

        /**
         * The weapon binds this trigger and works, but its quiver is EMPTY -- reload it.
         *
         * <p>A separate arm rather than a reuse of {@link Broken}, and the difference is not
         * cosmetic. {@code Broken} means "worn to its floor and inert until repaired", and
         * {@code BrokenNotice} says <i>"Your weapon is broken -- repair it before using it."</i> A
         * full-durability Boltor with an empty magazine is neither broken nor repairable, and
         * shipping that string for this state would be a falsified line shown to a player -- who,
         * unlike a developer reading a stale comment, has no way to check it. The MECHANISM is
         * reused (minted in paper, throttled notice, same sealed type); the message is not.
         *
         * <p>Minted where {@link Broken} is -- {@code WeaponFire.attempt}, after the binding
         * resolves and BEFORE any cooldown or resource is touched -- so an empty weapon spends
         * nothing and trips no cooldown. Same reason, too: deciding it needs the held item's own
         * data, and core cannot read an ItemStack.
         */
        record Empty() implements CastResult {}

        /**
         * The weapon is mid-reload and cannot fire yet. {@code ticksRemaining} is what the notice
         * counts down.
         *
         * <p>Carries its remaining time for {@link OnCooldown}'s reason: a refusal a player can see
         * the end of is a different experience from one that just says no. Read from the item's own
         * stamped deadline rather than from a timer, so it survives a weapon swap, a relog, and a
         * server restart -- see {@code core.weapon.Quiver.reloadComplete}.
         */
        record Reloading(long ticksRemaining) implements CastResult {}
    }

    /**
     * @param castable the ability ids this caster may cast (resolved from their class,
     *                 in paper). An id absent from this set is refused with Locked,
     *                 before any cooldown or resource is touched.
     */
    public CastResult cast(CombatantSnapshot caster, String abilityId, Aim aim, Set<String> castable) {
        return cast(caster, abilityId, aim, castable, java.util.function.UnaryOperator.identity());
    }

    /**
     * {@link #cast}, with the ability DERIVED for this caster first -- the build system's aspects (slice 5,
     * {@code AspectApplication}). The derive runs after the lookup and the castable gate and BEFORE
     * {@link #resolve}, so the cost checked and spent and the cooldown started are the DERIVED ones; the
     * derived definition keeps the id, so the cooldown key is the ability's. The registry is never touched:
     * another caster gets the base.
     */
    public CastResult cast(CombatantSnapshot caster, String abilityId, Aim aim, Set<String> castable,
                           java.util.function.UnaryOperator<AbilityDefinition> derive) {
        return cast(caster, abilityId, aim, castable, derive, io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.OTHER);
    }

    /**
     * {@link #cast(CombatantSnapshot, String, Aim, Set, java.util.function.UnaryOperator)}, naming the KIND of the cooldown
     * it starts (T4, 2026-11-28): the caller knows the slot the cast came from ({@code StoneCaster}: Left and Right are
     * {@code ACTIVE}, Q is {@code ULTIMATE}). Decided by the slot, never by the ability id. The forms without a kind
     * start {@code OTHER}, which Chronos never reduces.
     */
    public CastResult cast(CombatantSnapshot caster, String abilityId, Aim aim, Set<String> castable,
                           java.util.function.UnaryOperator<AbilityDefinition> derive,
                           io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind kind) {
        AbilityDefinition def = registry.find(abilityId).orElse(null);
        if (def == null) return new CastResult.UnknownAbility(abilityId);

        // Access before cost. A locked cast must leave the cooldown ready and the
        // mana untouched, so this precedes both checks below -- and a reorder that
        // moved it after them is what AbilityServiceTest's order-pinning test guards.
        if (!castable.contains(abilityId)) return new CastResult.Locked(abilityId);

        return resolve(caster, derive.apply(def), aim, false, java.util.List.of(), kind, 0, RapidFire.NORMAL);
    }

    /**
     * {@link #cast(CombatantSnapshot, String, Aim, Set, java.util.function.UnaryOperator, io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind)},
     * with the cooldown HELD {@code cooldownHoldTicks} longer (Update 6, 2026-12-20): a REPEAT recast's window
     * ({@code AspectDefinition.Recast#cooldownHoldTicks}), so the cooldown starts when the window runs out unless
     * {@link #recastRepeat} starts it sooner. 0 holds nothing and is every other cast.
     */
    public CastResult cast(CombatantSnapshot caster, String abilityId, Aim aim, Set<String> castable,
                           java.util.function.UnaryOperator<AbilityDefinition> derive,
                           io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind kind, int cooldownHoldTicks) {
        if (cooldownHoldTicks < 0) throw new IllegalArgumentException("cooldown hold must be >= 0, got " + cooldownHoldTicks);
        AbilityDefinition def = registry.find(abilityId).orElse(null);
        if (def == null) return new CastResult.UnknownAbility(abilityId);
        if (!castable.contains(abilityId)) return new CastResult.Locked(abilityId);   // access before cost, as above
        return resolve(caster, derive.apply(def), aim, false, java.util.List.of(), kind, cooldownHoldTicks, RapidFire.NORMAL);
    }

    /**
     * THE REPEAT (Update 6, 2026-12-20; Ben, of Second Step: "within 3 seconds, free, one recast", and "the cooldown starts
     * after the second dash, or when the window expires"): the ability cast AGAIN, derived as an ordinary cast is (so its
     * fragments and aspects apply), at NO cost and with NO cooldown check (the first cast's cooldown is still running:
     * that is what the window is), and its cooldown STARTED AGAIN from now, at the length an ordinary cast would stamp. The
     * caller has already decided this input is the window's one recast ({@code RecastTracker}).
     */
    public CastResult recastRepeat(CombatantSnapshot caster, String abilityId, Aim aim,
                                   java.util.function.UnaryOperator<AbilityDefinition> derive,
                                   io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind kind) {
        AbilityDefinition base = registry.find(abilityId).orElse(null);
        if (base == null) return new CastResult.UnknownAbility(abilityId);
        AbilityDefinition def = derive.apply(base);
        io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start start =
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.start(
                        stampedCooldownTicks(def, java.util.List.of(), caster.attackSpeed()),
                        caster.cooldownReductionPercent(), kind, CastSpec.minimumCooldownTicks(def.cast()));
        cooldowns.trigger(caster.id(), def.id(), start.ticks());
        cooldownStarts.started(caster.id(), def.id(), start);
        castAccepted.accepted(caster.id(), def);
        castAcceptedBy.accepted(caster.id(), def, false);   // O8: a repeat is a stone's cast
        return new CastResult.Success(def, caster, aim, false, 0.0);
    }

    /**
     * Fire a pre-resolved cast that is NOT a registered, granted ability -- a weapon
     * trigger. Skips the registry lookup and the castable gate cast() applies, because
     * a weapon is obtained and swung, not unlocked by a class. Everything past the gate
     * is identical: it checks and commits the cooldown and mana atomically here, so
     * there is no check-then-commit window a fast second swing could slip through.
     *
     * The trigger's own id (weaponId/input) is what keys its cooldown, so a weapon's
     * triggers cooldown independently and do not share a timer with any ability.
     */
    public CastResult fireTrigger(CombatantSnapshot caster, AbilityDefinition trigger, Aim aim) {
        return fireTrigger(caster, trigger, aim, java.util.List.of());
    }

    /**
     * {@link #fireTrigger(CombatantSnapshot, AbilityDefinition, Aim)} with the ACTIVE behaviours of the weapon in hand AT
     * THE PRESS (B2), so a cooldown tune (Fast and Fungal, F7, 2026-11-26; replaced 2026-12-22 by Rapid Growth, so none ships now) sets the length this press stamps. The cast
     * the Success carries is the UNTUNED one: {@code CastExecutor} tunes it again at the commit, as it always has.
     */
    public CastResult fireTrigger(CombatantSnapshot caster, AbilityDefinition trigger, Aim aim,
                                  java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours) {
        return fireTrigger(caster, trigger, aim, behaviours, RapidFire.NORMAL);
    }

    /**
     * {@link #fireTrigger(CombatantSnapshot, AbilityDefinition, Aim, java.util.List)} at a RATE OF FIRE (Gunslinger, 2026-12-24;
     * {@code RapidFires.shotRate}, read at this press): the cooldown this press stamps is divided by it. A cooldown already
     * running is never changed by it.
     */
    public CastResult fireTrigger(CombatantSnapshot caster, AbilityDefinition trigger, Aim aim,
                                  java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours,
                                  double shotRate) {
        // T4 (i): every weapon trigger is a WEAPON cooldown, whatever its class or cast shape (a summon's charge included).
        return resolve(caster, trigger, aim, true, behaviours,
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.WEAPON, 0, shotRate);
    }

    /**
     * THE OPERATOR'S DEV CAST (PLAN-build-system.md ruling 10): any registered ability, at any time,
     * with NO cost and NO cooldown.
     *
     * <p>It skips {@link #resolve} entirely -- that is the whole of "no cost, no cooldown", because the
     * cooldown check, {@code tryConsume} and {@code cooldowns.trigger} live only there. So a dev cast
     * leaves the caster's mana and cooldowns exactly as they were, and a normal cast of the same
     * ability right after it is not refused as on cooldown. No castable gate either: the caller has
     * already decided this caster is an operator.
     */
    public CastResult castUnchecked(CombatantSnapshot caster, String abilityId, Aim aim) {
        AbilityDefinition def = registry.find(abilityId).orElse(null);
        if (def == null) return new CastResult.UnknownAbility(abilityId);
        castAccepted.accepted(caster.id(), def);   // B4: a stone's recast follow-up is an accepted cast too
        castAcceptedBy.accepted(caster.id(), def, false);   // O8: a stone's follow-up, never a weapon trigger
        return new CastResult.Success(def, caster, aim, false);
    }

    /**
     * The shared tail of cast() and fireTrigger(): cooldown check -> mana spend ->
     * cooldown trigger -> Success, all before returning. One code path, so the
     * order-pinning mutation test guards both callers.
     */
    private CastResult resolve(CombatantSnapshot caster, AbilityDefinition def, Aim aim, boolean weaponTrigger,
                               java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours,
                               io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind kind, int cooldownHoldTicks,
                               double shotRate) {
        String id = def.id();
        if (!cooldowns.isReady(caster.id(), id)) {
            return new CastResult.OnCooldown(cooldowns.ticksRemaining(caster.id(), id));
        }

        // Mana before cooldown, and both before returning Success. tryConsume is
        // all-or-nothing, so a refusal here leaves the cooldown untouched and the
        // player can immediately try again -- rather than eating the cooldown for
        // an ability that never fired.
        ResourceCost cost = def.cost();
        double consumed;
        if (cost.all()) {
            // U3 (the seat, 2026-11-29): a cost of ALL, one atomic step; N is what was taken, frozen here for the cast.
            // Holding none it is refused as any unaffordable cast is: no cooldown, nothing consumed. The refusal names a
            // requirement of 1, the least that would have cast.
            consumed = resources.consumeAll(caster.id(), cost.resourceId());
            if (!(consumed > 0)) {
                return new CastResult.InsufficientResource(cost.resourceId(), 1,
                        resources.current(caster.id(), cost.resourceId()));
            }
        } else {
            if (!resources.tryConsume(caster.id(), cost.resourceId(), cost.amount())) {
                return new CastResult.InsufficientResource(cost.resourceId(), cost.amount(),
                        resources.current(caster.id(), cost.resourceId()));
            }
            consumed = Math.max(0, cost.amount());
        }

        // A BASIC ATTACK's cadence is scaled by the caster's attack-speed stat; an ability's declared
        // cooldown is its balance, not a swing rate, and is left exactly as authored. Same
        // discriminator the tooltip uses (DamagePayload), so a weapon cannot render as one thing and
        // behave as the other.
        //
        // The speed comes off the SNAPSHOT, frozen on the caster's own thread -- never a live store
        // read here, which would be cross-thread for a caster who has since hopped regions.
        //
        // Note this scales only what the cooldown is SET to. The isReady/ticksRemaining checks above
        // read whatever was already stored, so gaining or losing attack speed mid-cooldown does not
        // retroactively lengthen or shorten a timer already running. Deliberate: the swing you have
        // already committed to keeps the cadence it was committed at.
        //
        // F7 (2026-11-26): the cooldown is the TUNED one (Fast and Fungal, replaced 2026-12-22 by Rapid Growth: no shipped cooldown tune now), and the whole computation, the floor below
        // included, is stampedCooldownTicks: ONE function, which the tooltip's consistency test also calls.

        // AND THE CAST SHAPE MAY RAISE A FLOOR UNDER THAT, WHICH IS THE IN-FLIGHT GUARD. A volley
        // runs for windup + (shots - 1) * interval ticks; letting it be re-pressed before then
        // overlaps two bursts on one caster. The derivation lives on CastSpec.Volley, which owns all
        // three numbers, so it cannot drift from them -- see CastSpec.minimumCooldownTicks.
        //
        // LAST, after the attack-speed scaling, and that ordering is load-bearing rather than
        // stylistic: a volley whose on_hit carried weapon_damage would be scaled by the caster's
        // attack speed, and a fast enough caster would be scaled BELOW the floor. max() applied
        // afterwards is what makes an under-length cooldown unrepresentable rather than unlikely.
        // GUNSLINGER (2026-12-24): then the rate of fire, before Chronos's percent, which stays last. NORMAL on everything but a
        // Ranger weapon's shot, so an ability's cooldown never meets it.
        int cooldownTicks = RapidFire.cooldownTicks(stampedCooldownTicks(def, behaviours, caster.attackSpeed()), shotRate,
                CastSpec.minimumCooldownTicks(def.cast()));

        // CHRONOS (the seat's T3 and T5, 2026-11-28): the percent LAST, after every flat change above (the tune, an
        // aspect's change applied by the derive, attack speed, the in-flight floor), through the ONE seam, and only for a
        // kind it reduces. The percent is the snapshot's, frozen at the press: read once, at the start. The in-flight
        // floor is raised again after it, so a volley can never be re-pressed mid-burst (CC'S CALL).
        io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start start =
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.start(cooldownTicks,
                        caster.cooldownReductionPercent(), kind, CastSpec.minimumCooldownTicks(def.cast()));

        // Consumed here, at call time -- not when the effects finally run. If it
        // were consumed at execution time, a player could spam-cast during the
        // hop onto the region thread.
        // A REPEAT recast's window (Update 6, 2026-12-20) HOLDS the cooldown: it is stamped the window longer, so it starts
        // when the window runs out; recastRepeat stamps it afresh if the repeat comes. Added AFTER the reduction, so Chronos
        // shortens the cooldown and never the window. The start reported is the one stamped.
        if (cooldownHoldTicks > 0) {
            start = new io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start(start.base(), start.reduction(),
                    start.ticks() + cooldownHoldTicks, start.kind());
        }
        cooldowns.trigger(caster.id(), id, start.ticks());
        cooldownStarts.started(caster.id(), id, start);
        castAccepted.accepted(caster.id(), def);   // B4: after every gate, before the Success leaves
        castAcceptedBy.accepted(caster.id(), def, weaponTrigger);   // O8: the same accept, saying whether a weapon fired it
        return new CastResult.Success(def, caster, aim, weaponTrigger, consumed);
    }

    /**
     * THE LENGTH A PRESS STAMPS, as {@link #resolve} computes it, for a caller that must agree with the stamp without
     * firing (the tooltip's consistency test, T13): the cast's cooldown with its active cooldown tunes applied
     * ({@link CastTunes}, the one place), scaled by attack speed for a basic attack, then raised to the cast shape's floor.
     * The floor is the UNTUNED cast's, exactly as it was before F7 (a wind-up or shot tune does not move it; no ruling
     * covers that change).
     */
    public static int stampedCooldownTicks(AbilityDefinition def,
                                           java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours,
                                           double attackSpeed) {
        int ticks = DamagePayload.isBasicAttack(def.onHit())
                ? AttackSpeed.effectiveCooldownTicks(tunedCooldown(def, behaviours), attackSpeed)
                : tunedCooldown(def, behaviours);
        return Math.max(ticks, CastSpec.minimumCooldownTicks(def.cast()));
    }

    /** F7: the cooldown after every active cooldown tune ({@link CastTunes#tune}, the one arm). */
    private static int tunedCooldown(AbilityDefinition def,
                                     java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours) {
        return CastTunes.tune(def, behaviours).cooldownTicks();
    }
}
