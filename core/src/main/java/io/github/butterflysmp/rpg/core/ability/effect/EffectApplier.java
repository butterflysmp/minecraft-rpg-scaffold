package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.BurstSight;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.CombatWorld;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.TracedHit;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import java.util.List;

import java.util.UUID;

/**
 * Interprets EffectSpec against the world. This is the beating heart of the
 * combat system and it is 100% unit-testable -- no server required.
 *
 * Nothing here may retain a Combatant beyond the tick it was handed: its handle wraps a
 * live entity. A lingering area outlives its caster, who can die, log out, or unload with
 * their chunk. Areas therefore carry a {@link Caster} -- a frozen value, an id plus the stats
 * captured on the caster's own thread at cast time -- never the Combatant itself, and never the
 * full CombatantSnapshot, whose position and liveness would be stale by the time a fuse burns
 * down. That same id is what attributes the damage.
 *
 * Reads come off the snapshot, writes go to the handle. Neither is interchangeable, and
 * the types enforce it: you cannot ask a handle a question, and you cannot hit a snapshot.
 */
public final class EffectApplier {
    private final CombatWorld world;

    /**
     * Notified with the amount of every DIRECT damage effect this applier lands, at the moment it
     * lands it. Default no-op, so every existing caller -- an ability cast, a projectile impact, an
     * area pulse, every existing test -- needs no listener and no change.
     *
     * <p>It exists for ONE reader: the sweep rider needs the number the primary target was hit for,
     * and that number is built here and nowhere else. Reporting it from the point it is dealt, rather
     * than recomputing it from the caster at sweep time, is what makes the two impossible to
     * disagree -- a second site would have to re-derive the enchant multiplier, the class bonus, the
     * charge AND this arm's liveness gate, and would silently drift the day any of them moved.
     *
     * <p><b>Reported INSIDE the gate, never beside it.</b> Both arms fire this only where they
     * actually call {@code applyDamage}, so a refused hit -- a non-positive amount, a target already
     * dead -- reports nothing at all. The sweep rider fails closed on nothing reported, so that
     * placement is what makes "a swing that dealt nothing sweeps nothing" true rather than hoped for.
     *
     * <p><b>THREADING -- do not move either call site.</b> This runs SYNCHRONOUSLY inside the damage
     * arm, on whichever thread entered the applier. For the basic melee hit that is the attacker's
     * own thread, where the vanilla damage event fires and where the listener's stash is written.
     * Same standing as {@code CastExecutor}'s use listener: a scheduled continuation is NOT the
     * caster's thread, and reporting from one would hand a foreign thread the stash.
     */
    private final DirectDamage onDirectDamage;

    public EffectApplier(CombatWorld world) {
        this(world, (amount, element) -> {});
    }

    /** With a listener for direct damage dealt. See {@link #onDirectDamage}. */
    public EffectApplier(CombatWorld world, DirectDamage onDirectDamage) {
        this.world = world;
        this.onDirectDamage = onDirectDamage;
    }

    /**
     * The caster is carried as a frozen value, never held. Callers already have no live handle by
     * the time an effect lands: a projectile in flight, a lingering area, a ray mid-walk.
     */
    public void applyAll(List<? extends EffectSpec> specs, Caster caster,
                         Combatant target, Vec3 origin) {
        applyAll(specs, caster, target, origin, Vec3.ZERO, null);
    }

    /**
     * K1 (the seat's ruling on FR3, 2026-12-09): the same, for a hit landed by a VANILLA-DRIVEN MELEE swing
     * ({@code CastExecutor.landBasicMelee}, its only caller). Every effect lands exactly as {@link #applyAll} lands it,
     * at {@code origin}, the victim's position, with ONE difference: a {@code Knockback} on THIS target pushes along
     * {@code knockbackDirection} ({@code MeleeKnockback.direction}) instead of position minus origin, which is zero
     * here. A knockback on anyone else (a burst's bystanders, an area's later pulses) keeps position minus origin.
     */
    public void applyAllLandedByMelee(List<? extends EffectSpec> specs, Caster caster,
                                      Combatant target, Vec3 origin, Vec3 knockbackDirection) {
        applyAll(specs, caster, target, origin, Vec3.ZERO, knockbackDirection);
    }

    /**
     * With a facing {@code direction} for the untargeted effects that need one (an ember fan
     * points where the caster faces). Most effects ignore it; the plain four-arg entry point
     * passes {@link Vec3#ZERO}, since a self/melee/ray/projectile impact has no fan to aim.
     * {@code knockbackDirection} is null except from {@link #applyAllLandedByMelee}.
     */
    private void applyAll(List<? extends EffectSpec> specs, Caster caster,
                          Combatant target, Vec3 origin, Vec3 direction, Vec3 knockbackDirection) {
        for (EffectSpec spec : specs) {
            apply(spec, caster, target, origin, direction, knockbackDirection);
        }
    }

    /**
     * The one place a missing target is handled. Everything below this point
     * may assume a live target, because the type says so.
     */
    private void apply(EffectSpec spec, Caster caster, Combatant target, Vec3 origin, Vec3 direction,
                       Vec3 knockbackDirection) {
        switch (spec) {
            case EffectSpec.Targeted t -> {
                if (target != null) applyTargeted(t, caster, target, origin, knockbackDirection);
            }
            // S6 (2026-12-06): the one untargeted effect that is handed the target too, when there is one (a dyed
            // sheep); on a block impact it runs with none (a hatched egg). Before the general arm, which never sees it.
            case EffectSpec.AmmoImpact a -> world.ammoImpact(caster, target, a.effect(), a.item(), origin);
            case EffectSpec.Untargeted u -> applyUntargeted(u, caster, origin, direction);
        }
    }

    private void applyTargeted(EffectSpec.Targeted spec, Caster caster,
                               Combatant target, Vec3 origin) {
        applyTargeted(spec, caster, target, origin, null);
    }

    /** {@code knockbackDirection}: null means position minus origin; see {@link #applyAllLandedByMelee}. */
    private void applyTargeted(EffectSpec.Targeted spec, Caster caster,
                               Combatant target, Vec3 origin, Vec3 knockbackDirection) {
        switch (spec) {
            // Both direct-damage arms add the caster's CLASS DAMAGE BONUS -- the sum of their equipped
            // "+N <Class> Damage" gear whose class matches the class of the weapon they hold, frozen
            // at cast time on the Caster. The bonus is SEPARATE from the weapon's inherent damage: the
            // sword's 8 and the bow's 6 stay where they are, and this adds on top. That is why the
            // emberblade's (deleted 2026-11) fireball can take +Melee without inheriting the swing's 8.
            //
            // Note the gate is the HELD WEAPON'S CLASS, resolved when the desired modifier set was
            // built -- NOT DamagePayload.isBasicAttack. Keying on the payload would have reached only
            // stat-reading effects, which is precisely why a "+Magic Damage" modifier used to have
            // nothing to grip: ember_staff (deleted 2026-11) carries a LITERAL amount and declares attack_damage 0.
            //
            // Both arms also MULTIPLY their base by the caster's enchant-damage percent -- the damage
            // enchants (Sharpness/Power/Attunement) active on the weapon they hold, gated on that
            // weapon's own class, likewise frozen at cast time.
            //
            // THE COMPOSITION ITSELF IS NOT WRITTEN HERE ANY MORE. Both arms call HitDamage, which is
            // its one home -- including the ordering rule (percent on the weapon's base, flat gear
            // bonus on top) and the 8*1.15+5 = 14.2 vs (8+5)*1.15 = 14.95 worked example that tells
            // the two designs apart. That example used to appear in THIS comment, in Caster's javadoc
            // and in AttackCharge's, which was three chances to drift from the code.
            //
            // It was extracted because a stat sheet showing "what a swing hits for" would have been
            // the third COPY of the formula, not merely the third description of it.
            case EffectSpec.Damage d -> {
                // Element is identity, not math -- it flavors the hit and names a pool's cell, but never
                // multiplies the number. It DOES now travel: the port downstream carries the amount,
                // a culprit, the crit bit and the element. "Not math" was always the true claim;
                // "goes no further" was a stronger one read into it, and accrual falsified it.
                //
                // The ENCHANT multiplier reaches a literal too, and that is the point of applying it
                // here rather than pre-baking it at projection: d.amount() is not known until the
                // effect fires, so a multiplier folded into the Caster's attackDamage could never
                // have touched the staff's authored bolt. This is what makes Attunement work.
                //
                // *** THE GEAR SCORE REACHES THE LITERAL HERE, AND THE ENCHANT NOTE ABOVE IS THE
                // ARGUMENT FOR IT, UNCHANGED. *** d.amount() is not known until the effect fires, so
                // a score folded into the Caster's attackDamage could never have touched the staff's
                // bolt either. Ben ruled trigger damage scales; this is the one place it can.
                //
                // *** IT IS INSIDE hitBase's FIRST ARGUMENT, NOT AROUND THE WHOLE CALL, AND THAT IS
                // ARITHMETIC RATHER THAN STYLE. *** hitBase ADDS classDamageBonus, so scaling outside
                // would multiply the player's +Melee gear grant by the weapon's score as well. That is
                // the 14.2-vs-14.95 hazard HitDamage exists to own, one factor further out. Nothing in
                // this chain truncates -- it is double end to end -- so the ADDEND is the only thing
                // that makes the order matter, along with clamp() being non-linear.
                //
                // *** AND IT MUST NOT BE COPIED INTO THE WeaponDamage ARM BELOW. *** That arm reads
                // caster.attackDamage(), which IS the ATTACK_DAMAGE stat -- and WeaponAttackItems has
                // ALREADY scaled the score into that stat. Applying it again there makes a
                // score-400 weapon deal 16x instead of 4x, and NOTHING IN THE SUITE WOULD LOOK WRONG:
                // both factors are individually correct and each has its own passing test.
                //
                // *** THIS SAID "at mint" UNTIL 2026-09-21 AND THAT WAS THE WRONG MECHANISM. ***
                // The warning above is correct and unchanged; only the explanation of WHERE the
                // scaling happens was wrong, which is the more dangerous half to get wrong because
                // nothing contradicts it. NOTHING WRITES THAT STAT AT MINT. It is reconciled by
                // PlayerHealthSystem's repeating task every RECONCILE_PERIOD_TICKS = 5, from the
                // gear-score stamp on the stack currently in hand -- one writer, one clock, no
                // cache. See CombatantStats.reconcileAttackModifiers, which now records that as an
                // architectural fact rather than an incidental one.
                //
                // The cost of the wrong mechanism was not a bug: this phrasing was inherited into a
                // commit body and then into a slice plan, where it implied a freshly given weapon
                // must carry an unscaled attribute, and very nearly bought a re-scoping of 12c to
                // fix a defect that does not exist.
                double amount = HitDamage.dealt(
                        HitDamage.hitBase(GearScore.scaledDamage(d.amount(), d.scoredBy().scoreOf(caster)),
                                caster.enchantDamagePercent(), caster.classDamageBonus()),
                        caster.chargeScale(), caster.critMultiplier());
                if (amount > 0 && target.state().alive()) {
                    // WILDFIRE (2026-11-24): the chain's factor, its own term, multiplying the WHOLE dealt amount (after
                    // charge and crit, the flat class and level bonuses included), recorded on the chain. 1.0 for any other hit.
                    amount *= world.hitChainFactor(caster, target);
                    // MANA BURN (F1, 2026-11-24): the scorch this hit applies carries the stamp; 0 for any other hit.
                    target.handle().applyDamage(amount, caster.id(), CritState.of(caster.critMultiplier()),
                            DefenseRule.APPLIES, d.element(),
                            HitAccrual.weapon().withScorchStamp(BehaviourHits.scorchStamp(caster, target)));
                    onDirectDamage.accept(amount, d.element());   // inside the gate: a refused hit reports nothing
                    trace(caster, target, amount, d.element());
                    world.primaryHit(caster, target);   // B2-B4: a HIT a behavioural enchant may count; the port decides
                }
            }
            // TIME BOMB (update 7, P2, 2026-12-21): RecordedDamages owns the amount, the floor by his OWN score and the body's
            // sum as recorded. None of the Damage arm's further terms (enchant, class, charge, crit, chain) apply: SEAT
            // PLACEHOLDER 2026-12-21. The victim's defence does (DefenseRule.APPLIES), and the element travels as any hit's.
            case EffectSpec.RecordedDamage rd -> {
                // Outside a decoy's end its sum was never filled (NaN): it deals nothing, so no other list can fire one.
                if (Double.isNaN(rd.recorded())) break;
                double amount = RecordedDamages.dealt(rd.floor(), caster.ownScore(), rd.recorded());
                if (amount > 0 && target.state().alive()) {
                    target.handle().applyDamage(amount, caster.id(), CritState.of(1.0), DefenseRule.APPLIES, rd.element(),
                            HitAccrual.weapon());
                    onDirectDamage.accept(amount, rd.element());
                    trace(caster, target, amount, rd.element());
                }
            }
            case EffectSpec.WeaponDamage wd -> {
                // The basic attack: the caster's attack damage, FROZEN AT CAST TIME. Melee and
                // projectile read the identical value here. For melee, cast is effectively hit --
                // the caster is within reach -- so freezing costs nothing. For a projectile it is
                // the only legal reading: impact resolves on the TARGET'S region, which on Folia is
                // not the caster's, so asking the store for the caster's stat here would be an
                // off-thread read. There is no longer a world method that could perform one.
                //
                // A resolved 0 means unarmed (or untracked) -- deal nothing rather than fire a
                // spurious 0-damage seam. (A PUNCH never reaches this arm: since 2026-12-12, BEN: "Yes punching should
                // do 5", it is its own flat amount, landed by the melee listener through core's Punch.) Unarmed STAYS
                // 0 HERE structurally, not by convention: no held
                // weapon means no weapon class means no matching grant means a bonus of 0, so
                // weapon-only melee cannot be resurrected by gear. Element travels here too, and is
                // still not math -- a basic attack is the arm accrual most depends on, because a
                // weapon swinging faster than the burn lasts is what makes the refresh path routine.
                double amount = HitDamage.dealt(
                        HitDamage.hitBase(caster.attackDamage(), caster.enchantDamagePercent(),
                                caster.classDamageBonus()),
                        caster.chargeScale(), caster.critMultiplier());
                if (amount > 0 && target.state().alive()) {
                    amount *= world.hitChainFactor(caster, target);   // WILDFIRE, the same term for the stat-reading arm
                    // FR2 (2026-12-08): the authored multiplier, one factor on the whole hit (Fracture's 1.5). 1.0 for
                    // every weapon_damage that authors none, and x * 1.0 == x.
                    amount *= wd.multiplier();
                    target.handle().applyDamage(amount, caster.id(), CritState.of(caster.critMultiplier()),
                            DefenseRule.APPLIES, wd.element(),   // MANA BURN's stamp, the same for this arm
                            HitAccrual.weapon().withScorchStamp(BehaviourHits.scorchStamp(caster, target)));
                    onDirectDamage.accept(amount, wd.element());   // inside the gate: a refused hit reports nothing
                    trace(caster, target, amount, wd.element());
                    world.primaryHit(caster, target);   // the same, for the stat-reading arm
                }
            }
            case EffectSpec.Heal h -> target.handle().applyHeal(h.amount());
            case EffectSpec.Knockback k -> {
                Vec3 position = target.state().position();
                // K1: a melee hit hands its own direction (attacker's feet to victim's, on the level); every other
                // knockback keeps position minus origin, as it always has.
                Vec3 dir = knockbackDirection != null ? knockbackDirection : new Vec3(
                        position.x() - origin.x(),
                        position.y() - origin.y(),
                        position.z() - origin.z());
                target.handle().applyKnockback(dir, k.strength());
            }
            // The caster and the payload's headline damage both ride the Caster, so a status that
            // needs to credit someone (scorch's kill credit) or to cap itself against the hit that
            // carried it (scorch's cap) can, without this arm knowing which status does either.
            // Element stays out of THIS arm, deliberately, and it is the one place that is still
            // true: a status names ITSELF, so it needs no element to say which one it is. Threading
            // one here is how a burn would begin re-applying itself -- see EffectApplierTest.
            case EffectSpec.Status s ->
                    target.handle().applyStatus(s.statusId(), s.durationTicks(), s.amplifier(),
                            caster.id(), caster.payloadDamage());
            // THE WHISPER OF THE VOID'S PULL (brief R1, 2026-12-18): NOTHING HERE. Which arrow carries it is the SHOT's
            // decision (CastExecutor, the player's count on the shot's frame); the shot places it through placeShotPull.
            // An arm that acted here would place one on every arrow.
            case EffectSpec.ShotPull ignored -> { }
        }
    }

    /**
     * PLACE THE WHISPER OF THE VOID'S PULL (brief R1, 2026-12-18; Ben: "targets that are hit have the Phage's void pull
     * placed at their feet"), centred on {@code centre}, which the shot passes as the struck body's FEET
     * ({@code CombatantSnapshot.position}), never the impact point. The pull at {@code reach} (the row in force,
     * {@code VoidPulls.inForce}), as the void implosion every ability names ({@link #implode}): its visual once at the
     * centre at that reach, NO damage (Ben: "Pull only"), and its drag handed to the world on {@code affects: mobs}, whose
     * victims are {@link DragVictims}'s.
     */
    public void placeShotPull(EffectSpec.ShotPull pull, double reach, Caster caster, Vec3 centre) {
        implode(new EffectSpec.Implosion(pull.shapeAt(reach), EffectSpec.Affects.MOBS, pull.visual(), null), caster, centre);
    }

    private void applyUntargeted(EffectSpec.Untargeted spec, Caster caster, Vec3 origin, Vec3 direction) {
        switch (spec) {
            case EffectSpec.Visual v -> world.present(origin, v.visualId());
            // Never reached: apply() hands an AmmoImpact the target before this arm (S6). Here for the compiler's sake,
            // and correct if it ever were reached: an impact with no body.
            case EffectSpec.AmmoImpact a -> world.ammoImpact(caster, null, a.effect(), a.item(), origin);

            // Inline, on this very frame. Scheduling it -- even at delay 0 -- would put
            // the splash a tick behind the visual, because Paper clamps 0 up to 1.
            case EffectSpec.Burst b -> applyToNearby(b.effects(), caster, origin, b.radius(), MobHostility.PvpPath.BURST,
                    b.needsSight());

            // A field, not a blast. Its first pulse lands one interval in; anything that
            // should happen at the moment of impact belongs in a Burst.
            case EffectSpec.Area a -> world.schedule(origin, a.tickInterval(),
                    () -> tickArea(a, caster, origin, a.tickInterval()));

            // A fan of REAL thrown items, each tracked by its own per-tick loop: draw the trail
            // at the live position, count the fuse, detonate mob-only where it lies. No landing
            // detection, no separate marker -- the thrown item IS the marker.
            case EffectSpec.ThrowEmbers te -> throwEmbers(te, caster, origin, direction);

            // The void implosion, named from content: inline on this frame, like a Burst. See implode().
            case EffectSpec.Implosion im -> implode(im, caster, origin);

            // The Ember Step trail (Update 6, 2026-12-20): followed on the caster's thread, burned at each mark's own place.
            case EffectSpec.Trail t -> startTrail(t, caster, origin);

            // Purify (Update 6, 2026-12-20): cleanse and heal him and his allies, read here on his thread.
            case EffectSpec.Purify p -> purify(p, caster, origin);
        }
    }

    /**
     * PURIFY (Update 6, 2026-12-20; {@link Purification}). Runs on the caster's thread at the cast. He is reached first,
     * then every body {@link CombatWorld#combatantsNear} finds within the radius that {@link Purification#isAlly} admits,
     * each once. Each is cleansed (its own handle, which hops to its own thread), shown {@code visual}, and given a fresh
     * heal chain. One {@code PURIFY cast} line names how many and of which kinds.
     */
    private void purify(EffectSpec.Purify p, Caster caster, Vec3 origin) {
        UUID casterId = caster.id();
        Vec3 feet = world.combatant(casterId).map(c -> c.state().position()).orElse(origin);
        java.util.List<Combatant> reached = new java.util.ArrayList<>();
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        world.combatant(casterId).ifPresent(self -> {
            if (Purification.isAlly(casterId, feet, p.radius(), self, true) && seen.add(casterId)) reached.add(self);
        });
        for (Combatant c : world.combatantsNear(feet, p.radius())) {
            if (seen.contains(c.id())) continue;
            if (!Purification.isAlly(casterId, feet, p.radius(), c, world.allegiance().allied(casterId, c.id()))) continue;
            seen.add(c.id());
            reached.add(c);
        }
        java.util.List<Purification.AllyKind> kinds = reached.stream().map(c -> Purification.kindOf(casterId, c)).toList();
        world.traceNamed(casterId, (name, tick) -> Purification.castLine(name, kinds, tick));
        for (Combatant c : reached) {
            c.handle().cleanse(casterId);
            if (p.visual() != null) world.present(c.state().position(), p.visual());
            long chain = world.purifyRegimens().start(c.id());
            UUID bodyId = c.id();
            java.util.concurrent.atomic.AtomicInteger landed = new java.util.concurrent.atomic.AtomicInteger();
            // P-A1 and P-A2 (2026-12-20): the chain FOLLOWS the body (any world), and leaves Regimens if the body goes.
            world.followBody(bodyId, p.intervalTicks(),
                    body -> purifyHeal(p, casterId, bodyId, chain, landed, body),
                    () -> purifyGone(p, casterId, bodyId, chain, landed.get()));
        }
    }

    /**
     * One link of a Purify chain, on the healed body's own thread, handed the body where it NOW is ({@link
     * CombatWorld#followBody}: another world included). Returns whether the chain goes on. A chain a later Purify
     * replaced stops here, unhealed and silent (the new chain's lines say it). A body that is dead, or that DIED since the
     * chain began ({@link Purification.Regimens#died}: a respawn inside one interval does not bring the chain back), ends
     * it with a {@code PURIFY heal-ended ... reason=dead} line.
     *
     * <p>Both lines name the target from {@code body}, the combatant this link was handed (T10, 2026-12-20), not by a
     * lookup of {@code bodyId} in the cast's world: in another world that lookup finds nobody and printed
     * {@code target=gone} beside a heal that had just landed. {@link #purifyGone} has no body, and keeps the id form.
     */
    private boolean purifyHeal(EffectSpec.Purify p, UUID casterId, UUID bodyId, long chain,
                               java.util.concurrent.atomic.AtomicInteger landed, Combatant body) {
        Purification.Regimens regimens = world.purifyRegimens();
        if (!regimens.current(bodyId, chain)) return false;
        if (!body.state().alive() || regimens.diedDuring(bodyId, chain)) {
            regimens.end(bodyId, chain);
            int n = landed.get();
            world.traceNamed(casterId, body, (caster, target, tick) ->
                    Purification.endedLine(caster, target, n, p.heals(), "dead", tick));
            return false;
        }
        body.handle().applyHeal(p.heal());
        int n = landed.incrementAndGet();
        world.traceNamed(casterId, body, (caster, target, tick) ->
                Purification.healLine(caster, target, n, p.heals(), p.heal(), tick));
        if (n < p.heals()) return true;
        regimens.end(bodyId, chain);
        return false;
    }

    /**
     * The body can no longer receive the chain's next link (removed before it, or not in this world at the first): the
     * seat's P-A2. Its {@link Purification.Regimens} entry is forgotten, unless a later Purify replaced the chain (then
     * the entry is the new chain's, and nothing is written), with a {@code PURIFY heal-ended ... reason=gone} line.
     */
    private void purifyGone(EffectSpec.Purify p, UUID casterId, UUID bodyId, long chain, int landed) {
        Purification.Regimens regimens = world.purifyRegimens();
        if (!regimens.current(bodyId, chain)) return;
        regimens.end(bodyId, chain);
        world.traceNamed(casterId, bodyId, (caster, target, tick) ->
                Purification.endedLine(caster, target, landed, p.heals(), "gone", tick));
    }

    /**
     * THE VOID IMPLOSION AS AN ABILITY'S EFFECT (PLAN-dragon-mobs.md, the 2026-11-17 brief's Part D). The visual first,
     * once, at the origin and at the shape's reach. Then each combatant inside the reach that the use's {@code affects}
     * names, never the caster: the authored damage (if any) x the shape's falloff at its feet-to-feet distance, through
     * the same Damage arm every literal takes; then the pull, handed to its own handle, which reads its footing on its own
     * thread and asks the shape for the capped impulse. A creative or spectator player is exempted there.
     *
     * <p><b>A SHAPE THAT DRAGS</b> (2026-11-18, {@code duration_ticks} above 1) deals its damage here, once, exactly
     * as above, and is not pulled here at all: the drag is handed to the world ({@link CombatWorld#startDrag}), which
     * finds the victims afresh every tick of its duration, so one who walks in during it is dragged too.
     */
    private void implode(EffectSpec.Implosion im, Caster caster, Vec3 origin) {
        double reach = im.shape().reach();
        if (im.visual() != null) world.present(origin, im.visual(), reach);
        for (Combatant c : world.combatantsNear(origin, reach)) {
            if (c.id().equals(caster.id())) continue;
            // affects: is the CONTENT's choice of victims, applied first: MOBS admits mobs; PLAYERS admits the player
            // side, players and the summons a mob's attack treats as players. Then the one table (2a).
            MobHostility.Side side = c.state().side();
            if (im.affects() == EffectSpec.Affects.MOBS ? side != MobHostility.Side.MOB : side == MobHostility.Side.MOB) {
                continue;
            }
            if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, side, false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()), MobHostility.PvpPath.IMPLOSION)) continue;
            if (!im.shape().inReach(origin, c.state().position())) continue;   // the port may hand back a cube
            if (im.damage() != null) {
                double share = im.shape().share(Math.sqrt(origin.distanceSquared(c.state().position())));
                if (share > 0) {
                    applyTargeted(im.damage().withAmount(im.damage().amount() * share),
                            caster, c, origin);
                }
            }
            // B1 (amendment 1 to R1, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): a body whose mob file says immovable (the
            // dragon, the Mage) is never moved by a pull; it took the damage above all the same. The drag asks it in DragVictims.
            if (!im.shape().drags() && !c.state().immovable()) c.handle().applyPull(origin, im.shape());
        }
        if (im.shape().drags()) world.startDrag(origin, im.shape(), im.affects(), caster.id());
    }

    private void throwEmbers(EffectSpec.ThrowEmbers te, Caster caster, Vec3 origin, Vec3 facing) {
        List<Vec3> directions = EffectSpec.ThrowEmbers.fan(facing, te.anglesDegrees());
        for (Vec3 direction : directions) {
            Vec3 velocity = direction.scale(te.speed()).add(new Vec3(0, te.launchLift(), 0));
            UUID itemId = world.throwMarker(origin, velocity, te.itemId());
            // First tick runs inline on the launch frame -- the same shape as ProjectileFlight,
            // which draws its trail and steps inline before scheduling the next tick.
            trackEmber(te, caster, itemId, origin, te.fuseTicks());
        }
    }

    /**
     * One tick of a thrown ember. Reads where the item IS now, draws the trail there, and then
     * either detonates (fuse spent) or schedules the next tick AT that live position.
     *
     * Scheduling the next tick at the item's current position is what re-enters the region that
     * owns the item, so every read, particle, and the eventual burst run on the correct region
     * thread -- the same per-tick region re-entry ProjectileFlight uses for the grenade, which is
     * why the detonation is region-correct on Folia and needs no caveat. {@code lastKnown} is
     * only the fallback if the item has already vanished (removed / unloaded).
     */
    private void trackEmber(EffectSpec.ThrowEmbers te, Caster caster, UUID itemId,
                            Vec3 lastKnown, int fuseLeft) {
        Vec3 at = world.markerLocation(itemId).orElse(lastKnown);
        // One clean flame at the live position; the item's motion between ticks draws the line.
        if (te.trail() != null) world.present(at, te.trail());

        if (fuseLeft <= 0) {
            // The boom lands with the blast: same tick, same place, so they cannot diverge.
            if (te.visual() != null) world.present(at, te.visual());
            // Mob-only, like a dash's payload: a denial zone burns mobs, not players.
            applyToNearbyMobs(te.burst().effects(), caster, at, te.burst().radius());
            world.removeMarker(itemId);
            return;
        }
        world.schedule(at, 1, () -> trackEmber(te, caster, itemId, at, fuseLeft - 1));
    }

    /**
     * Report one landed direct hit to the {@code PLAYERHIT} trace ({@link TracedHit}). Called only from
     * inside a damage arm's gate, after {@code applyDamage}, so a refused hit reports nothing. A PLAYER
     * target is skipped here rather than in the adapter, so the unit tests can see the rule.
     */
    private void trace(Caster caster, Combatant target, double sent, String element) {
        if (!MobHostility.countsAsAMobHit(target.state().side())) return;
        world.traceHit(new TracedHit(caster.id(), caster.source(), target.state().id(), element, sent,
                caster.crit(), caster.triggerScore()));
    }

    /**
     * Everything in radius except the caster. You do not scorch yourself with your own
     * grenade, and once the caster is gone it is no longer near anything, so the check
     * simply stops matching -- no need to resolve the UUID back to a Combatant.
     */
    /**
     * A FUSED CHUNK GOES OFF AT {@code at} (the seat's F3 and F4, 2026-11-26, the Blast Fungus). Its on_hit is a detonation
     * ({@code FusedPayload} refuses anything else at load): each visual plays at {@code at}; each burst lands, through
     * the same per-target loop and the same Damage arm as every burst (so a mob's defences apply, the kill is the
     * caster's, the gear score scales it, and each damage counts as one primary hit, as a burst's does), on every body
     * in its radius that the sides table admits on {@link MobHostility.PvpPath#FUSED_BURST}: mobs; never the caster
     * (excluded by id in {@link #applyToEach}, and a PLAYER besides), never another player (FUSED_BURST is spared), never a
     * summon (the table's SUMMON cell). Nothing here breaks or lights a block: no port this calls writes one.
     */
    public void detonateFused(List<EffectSpec> onHit, Caster caster, Vec3 at) {
        for (EffectSpec spec : onHit) {
            switch (spec) {
                case EffectSpec.Visual v -> world.present(at, v.visualId());
                // needs_sight (Ben, 2026-12-20: "Yes, walls block it"): the Blast Fungus's chunks and Cluster Bombs' big and
                // split blasts all arrive here, and each burst says for itself whether a wall stops it.
                case EffectSpec.Burst b -> applyToNearby(b.effects(), caster, at, b.radius(), MobHostility.PvpPath.FUSED_BURST,
                        b.needsSight());
                default -> throw new IllegalStateException("a fused detonation carries visuals and bursts only (FusedPayload),"
                        + " got " + spec.getClass().getSimpleName());
            }
        }
    }

    private void applyToNearby(List<EffectSpec.Targeted> effects, Caster caster,
                               Vec3 origin, double radius, MobHostility.PvpPath path) {
        applyToNearby(effects, caster, origin, radius, path, false);
    }

    /**
     * {@code needsSight} (a burst's {@code needs_sight}, 2026-12-20): a body the sides table admits is hit only if
     * {@link BurstSight#reaches} finds one clear line to it from {@code origin}, asked here, on the thread that ran the
     * search. False asks nothing, and every body in the radius is hit as before.
     */
    private void applyToNearby(List<EffectSpec.Targeted> effects, Caster caster,
                               Vec3 origin, double radius, MobHostility.PvpPath path, boolean needsSight) {
        applyToEach(effects, caster, world.combatantsNear(origin, radius).stream()
                .filter(c -> MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()), path))
                .filter(c -> !needsSight || BurstSight.reaches(world, origin, c.state())).toList(), origin);
    }

    /**
     * A payload against a PRE-RESOLVED set of targets -- the seam a Burst (radius set) and a
     * Dash (swept-line set) share. They differ only in who is in the set; the per-target
     * application, and the caster-exclusion that goes with it, is one loop, here.
     *
     * Targeted effects land on each target; Untargeted effects (a visual, a lingering field)
     * fire ONCE at {@code origin}, hit or miss -- a dash still flashes its flame when it
     * catches no one. Callers pass their whole {@code onHit} list; the split is made here so a
     * cast arm never re-implements it.
     */
    public void applyToSet(List<? extends EffectSpec> specs, Caster caster,
                           Iterable<Combatant> targets, Vec3 origin, Vec3 direction) {
        for (EffectSpec spec : specs) {
            if (spec instanceof EffectSpec.Untargeted u) applyUntargeted(u, caster, origin, direction);
        }
        for (Combatant c : targets) {
            if (c.id().equals(caster.id())) continue;
            for (EffectSpec spec : specs) {
                if (spec instanceof EffectSpec.Targeted t) applyTargeted(t, caster, c, origin);
            }
        }
    }

    private void applyToEach(List<EffectSpec.Targeted> effects, Caster caster,
                             Iterable<Combatant> targets, Vec3 origin) {
        for (Combatant c : targets) {
            if (c.id().equals(caster.id())) continue;
            for (EffectSpec.Targeted t : effects) {
                applyTargeted(t, caster, c, origin);
            }
        }
    }

    /**
     * Everything in radius except the caster AND players -- a mob-only blast. The player skip
     * is the same rule SweptLine applies to a dash's payload, read off the frozen snapshot so
     * a core test can guard it: delete the skip and an in-radius player is wrongly burned.
     */
    private void applyToNearbyMobs(List<EffectSpec.Targeted> effects, Caster caster,
                                   Vec3 origin, double radius) {
        for (Combatant c : world.combatantsNear(origin, radius)) {
            if (c.id().equals(caster.id())) continue;
            if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()), MobHostility.PvpPath.TRAVEL_END_BURST)) continue;
            for (EffectSpec.Targeted t : effects) {
                applyTargeted(t, caster, c, origin);
            }
        }
    }

    private void tickArea(EffectSpec.Area area, Caster caster, Vec3 origin, int elapsed) {
        // A LINGERING AREA'S TICK IS DAMAGE OVER TIME, NOT A HIT (the seat's rule for Kinetic Tremors, 2026-11-23).
        applyToNearby(area.effects(), caster.asNotAHit(), origin, area.radius(), MobHostility.PvpPath.AREA);

        int next = elapsed + area.tickInterval();
        if (next <= area.durationTicks()) {
            world.schedule(origin, area.tickInterval(),
                    () -> tickArea(area, caster, origin, next));
        }
    }

    /** How far below a trail's mark its look and its burn search for the ground (blocks). CC'S CALL, 2026-12-20. */
    public static final double TRAIL_GROUND_DROP = 3.0;

    /**
     * THE EMBER STEP TRAIL ({@link EffectSpec.Trail}; Update 6, 2026-12-20). The origin's mark is laid now; the rest of
     * the path is FOLLOWED, one step a tick, by a task on the CASTER's own thread (the only thread that may read where he
     * is), until {@link TrailPath} says it ended. Every mark is then its own task scheduled AT the mark, so each read of
     * the blocks and bodies there runs on the region that owns them, a mark across a chunk border included (the seat's A3
     * (3)). The {@code Caster} is the one frozen at the cast, its own score included, so every tick is priced by the cast.
     * A tick is damage over time, not a hit ({@link Caster#asNotAHit}, as an area's is).
     */
    private void startTrail(EffectSpec.Trail trail, Caster caster, Vec3 origin) {
        TrailPath path = new TrailPath(origin, trail.width());
        TrailGuard guard = new TrailGuard(trail.tickInterval());
        Caster burn = caster.asNotAHit();
        layMarks(path.start(), trail, burn, guard);
        world.scheduleOn(burn.id(), 1, () -> followTrail(path, trail, burn, guard));
    }

    /** One step of the path, on the caster's thread. A caster who has gone ends it: the task does not run. */
    private void followTrail(TrailPath path, EffectSpec.Trail trail, Caster burn, TrailGuard guard) {
        Combatant self = world.combatant(burn.id()).orElse(null);
        if (self == null) return;
        layMarks(path.step(self.state().position()), trail, burn, guard);
        if (!path.done()) world.scheduleOn(burn.id(), 1, () -> followTrail(path, trail, burn, guard));
    }

    private void layMarks(List<TrailPath.Mark> marks, EffectSpec.Trail trail, Caster burn, TrailGuard guard) {
        int beat = trail.beatTicks();
        for (TrailPath.Mark mark : marks) {
            world.schedule(mark.at(), beat, () -> burnMark(mark, null, trail, burn, guard, beat));
        }
    }

    /**
     * One beat of one mark, on the region that owns it. The ground is found on its first beat and kept. The look is
     * drawn once per beat whoever stands there; a burning mark, on a damage beat, strikes each body in its box that the
     * dash line's sides admit (mobs; never a player, a summon or the caster) and that the cast's guard lets through.
     */
    private void burnMark(TrailPath.Mark mark, Vec3 ground, EffectSpec.Trail trail, Caster burn, TrailGuard guard,
                          int elapsed) {
        Vec3 at = ground != null ? ground : world.groundBelow(mark.at(), TRAIL_GROUND_DROP);
        if (trail.visual() != null) world.present(at, trail.visual());
        if (mark.burns() && elapsed % trail.tickInterval() == 0) {
            long tick = world.currentTick();
            for (Combatant c : world.combatantsNear(at, trail.width() / 2)) {
                if (c.id().equals(burn.id())) continue;
                if (!MobHostility.harms(MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(),
                        world.allegiance().allied(burn.id(), c.id()), world.friendship().friends(burn.id(), c.id()), MobHostility.PvpPath.DASH_LINE)) continue;
                if (!guard.claim(c.id(), tick)) continue;
                for (EffectSpec.Targeted t : trail.effects()) applyTargeted(t, burn, c, at);
            }
        }
        int next = elapsed + trail.beatTicks();
        if (next <= trail.durationTicks()) {
            world.schedule(mark.at(), trail.beatTicks(), () -> burnMark(mark, at, trail, burn, guard, next));
        }
    }
}
