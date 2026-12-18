package io.github.butterflysmp.rpg.paper.summon;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * THE SENTRY'S ONE GOAL (the Blaze Lantern brief's M3 to M6; the seat's addendum 1, 2026-12-01). The guard's sibling:
 * {@link SummonGoal} is untouched. On each tick the goal runs (EVERY OTHER server tick, READ, addendum 1; every rule is
 * time-based against {@code now}, so nothing here counts calls) it builds the bodies near THE BLAZE, asks
 * {@link SummonSentry#decide}, runs the burst ({@link SummonSentry#burst}) and steers to its hover point. It NEVER
 * chases: its only movement is toward the point beside HIM.
 *
 * <p><b>THE BODY'S MOTION (M4, READ and chosen; the seat accepted it in addendum 1).</b> READ, javap on the pinned 26.1.2
 * build 74 server jar: a Blaze is a {@code Monster} with ground navigation, its only lift is in
 * {@code customServerAiStep} and needs {@code getTarget() != null}, so a Blaze with no goals SINKS (and is fall-damage
 * immune, {@code fall_damage_immune.json}). So: gravity OFF at spawn ({@code SummonService}), and here
 * {@code Entity#setVelocity} toward the hover point on every goal tick; {@code Entity#teleport} for the snap back. Never
 * {@code Mob#setTarget}: a target would switch the vanilla lift back on (READ), and there is no vanilla fireball to start
 * (every {@code SmallFireball} is in {@code Blaze$BlazeAttackGoal}, which {@code removeAllGoals} removes; READ).
 *
 * <p><b>THE BOLT (M5):</b> OURS, flown by the shared {@link SummonBolt} (moved there for the Mini Golem Seeds brief's G5,
 * 2026-12-01, so the golem's bolt is not a second copy; its origin is the SCALED eye, S1). The pure
 * {@code ProjectileFlight}, flown as {@code SUMMON} (the attacker overload): no
 * vanilla entity, no gravity, no homing, a straight line from the Blaze's eye to the target's {@code bodyAimPoint()} as it
 * leaves, stopped by blocks, ended after {@code range} blocks ({@link SummonDefinition.Sentry#boltLifetimeTicks}). It
 * passes through players and summons (the one table, Q3) and strikes the first mob on its path, a passive one included
 * (READ: {@code harms(SUMMON, MOB)} ignores passive; unchanged, reported, OPEN FOR BEN). CC'S CALL: a bolt in flight ends
 * when its Blaze is no longer owned (removed, replaced), as Solar Flare's shots end with their run (F8). Alternative:
 * let it fly on.
 *
 * <p><b>THE HIT (M6) IS THE WOLF'S HIT, the same call:</b> {@code applyDamageAs(SUMMON, summon.damage(), owner, NORMAL,
 * APPLIES, the weapon's element, HitAccrual.weapon())}: 30 x the cast score / 100, the owner credited, no crit, never an
 * enchant "hit". SCORCH needs no argument: READ, {@code BukkitCombatant.applyNow} accrues the element's status through
 * {@code ElementAccrual.forHit} on the hit's element, so a FIRE weapon's summon scorches by the same route every fire hit
 * does (its numbers are the element's: {@code Scorch.CAP_FRACTION} 0.5, {@code DEFAULT_DURATION_TICKS} 120).
 *
 * <p>Server calls, each READ in paper-api by javap: {@code Entity#getNearbyEntities}, {@code LivingEntity#hasLineOfSight(Entity)}
 * (from this body's eye to the other's eye, blocks by their collision shape, fluids ignored, false beyond 128),
 * {@code Entity#setVelocity}, {@code Entity#teleport}, {@code Mob#lookAt(Entity)}, {@code LivingEntity#getEyeLocation}.
 */
public final class SummonSentryGoal implements Goal<Mob> {

    private final AdapterContext ctx;
    private final SummonStore.Summon summon;
    private final SummonDefinition.Sentry def;
    private final Mob body;
    private final GoalKey<Mob> key;
    /** S1: the eye height a bolt leaves from, above its feet: the unscaled eye read at the spawn x the declared scale. */
    private final double scaledEye;
    private Optional<SummonSentry.Held> held = Optional.empty();
    private Optional<SummonSentry.Burst> burst = Optional.empty();
    // K3 (the seat's brief "K", 2026-12-17): the burst clock is no longer a field here. It is the store's ONE per body
    // (SummonStore.lastBurst), shared with the saddle's burst, read and written on each tick below.

    SummonSentryGoal(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Sentry def, Mob body,
                     double scaledEye) {
        this.ctx = ctx;
        this.summon = summon;
        this.def = def;
        this.body = body;
        this.scaledEye = scaledEye;
        this.key = GoalKey.of(Mob.class, goalKey(ctx));
    }

    /** O3: keyed in our namespace, so the backstop never counts it as foreign. */
    static NamespacedKey goalKey(AdapterContext ctx) {
        return NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + ":summon_sentry");
    }

    @Override public boolean shouldActivate() {
        return ctx.summons().owns(body.getUniqueId());
    }

    @Override public boolean shouldStayActive() {
        return shouldActivate();
    }

    @Override public GoalKey<Mob> getKey() {
        return key;
    }

    @Override public EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
    }

    /**
     * J3 (the seat's brief "J", 2026-12-17): RIDDEN, IT STANDS DOWN WHOLE, as the wolf's goal does (R4): no decision, no
     * teleport back, no target held, no burst begun or continued, no hover velocity and no {@code lookAt}; the ride loop
     * alone moves the body. A burst in progress at the mount ends here, silently (no {@code burst-end} line). The burst
     * clock is KEPT across the ride (J3's CC'S CALL), and since K3 (2026-12-17) it is the store's ONE clock per body, which
     * the saddle's burst also starts: after he gets off, the goal's next burst waits out {@code burst_every_ticks} from the
     * last burst of EITHER kind. Off, the goal carries on as before on its next tick.
     */
    @Override public void tick() {
        if (ctx.summons().riderOf(body.getUniqueId()).isPresent()) {   // J3: ridden, it stands down whole, before decide
            held = Optional.empty();   // no target held
            burst = Optional.empty();   // a burst in progress ends; the store's burst clock is kept (K3)
            return;
        }
        Player owner = Bukkit.getPlayer(summon.owner());
        if (owner == null || !owner.isOnline() || !owner.getWorld().equals(body.getWorld())) return;   // the backstop's
        long now = Bukkit.getCurrentTick();
        Vec3 him = vec(owner.getLocation());
        Vec3 at = vec(body.getLocation());
        Optional<UUID> directed = ctx.summons().directed(body.getUniqueId());
        List<SummonSentry.Candidate> candidates = candidates(owner, directed);
        SummonSentry.Decision d = SummonSentry.decide(def, him, at, directed, held, candidates, now);
        if (d.clearDirected()) ctx.summons().clearDirected(body.getUniqueId());
        if (d.teleport()) {
            Vec3 to = SummonSentry.hoverPoint(def, him, at);
            body.teleport(new Location(body.getWorld(), to.x(), to.y(), to.z(), body.getLocation().getYaw(), 0));
            body.setVelocity(new Vector());
            ctx.log().info(SummonTrace.teleport(summon, vec(body.getLocation()), at));
        }
        if (d.traced()) {   // M3: one line per change, with its reason and the tick it was decided on
            OptionalDouble dist = d.target().flatMap(id -> find(id, candidates))
                    .map(c -> OptionalDouble.of(Math.sqrt(c.position().distanceSquared(at)))).orElse(OptionalDouble.empty());
            ctx.log().info(SummonTrace.sentry(summon, at, d, dist, now));
        }
        held = d.held();
        // The probe reads OUR held target (addendum 1), through the guard's slot: DIRECTED for his order, NONE for a pick
        // of the sentry's own (the guard's tiers are not the sentry's reasons; the SUMMON sentry line carries those).
        ctx.summons().setCurrent(body.getUniqueId(), held.map(h -> new SummonGuard.Held(h.id(),
                h.directed() ? SummonGuard.Why.DIRECTED : SummonGuard.Why.NONE, false)));

        boolean heldInSight = d.target().flatMap(id -> find(id, candidates))
                .map(SummonSentry.Candidate::inSight).orElse(false);
        long lastStart = ctx.summons().lastBurst(body.getUniqueId());   // K3: the ONE clock, either kind's last start
        SummonSentry.BurstStep step = SummonSentry.burst(def, burst, lastStart, d.target(), heldInSight, now);
        step.ended().ifPresent(b -> ctx.log().info(SummonTrace.burstEnd(summon, at, b, def.shots(), now)));
        burst = step.burst();
        if (step.lastStart() != lastStart) ctx.summons().burstBegan(body.getUniqueId(), step.lastStart());   // K3: a goal burst began
        Entity target = d.target().map(Bukkit::getEntity).orElse(null);
        if (step.fire().isPresent() && target instanceof LivingEntity victim) {
            shoot(owner, victim, step.fire().get(), step.lastStart(), now);
        }

        // M4: the hover, target or not. Never toward the target.
        if (!d.teleport()) {
            Vec3 v = SummonSentry.hoverVelocity(def, him, vec(body.getLocation()));
            body.setVelocity(new Vector(v.x(), v.y(), v.z()));
        }
        if (target != null) body.lookAt(target); else body.lookAt(owner);
    }

    /**
     * One bolt (M5), and its hit (M6): the shared {@link SummonBolt}, from the SCALED eye (S1, the Mini Golem Seeds brief,
     * 2026-12-01: the first bolt of the boot of 6c024c70 left from the unscaled eye of the body's first tick).
     */
    private void shoot(Player owner, LivingEntity victim, int n, long burstStart, long now) {
        Vec3 from = SummonBolt.eye(body, scaledEye);
        Vec3 aim = BukkitCombatant.of(victim, ctx).state().bodyAimPoint();
        if (aim.subtract(from).lengthSquared() < 1e-12) return;
        ctx.log().info(SummonTrace.shot(summon, from, victim.getUniqueId(), n, def.shots(), burstStart, aim, now));
        SummonBolt.launch(ctx, summon, body, from, aim, def.boltSpeed(), def.boltLifetimeTicks(), def.boltTrail(),
                def.shotVisual(), summon.damage(), summon.authoredDamage());
    }

    /**
     * The bodies near THE BLAZE within its range, read on this thread; the directed and held ones by id too (one beyond
     * the range is found by id and dropped or refused for range). A body in another world is left out, so it reads gone.
     */
    private List<SummonSentry.Candidate> candidates(Player owner, Optional<UUID> directed) {
        List<SummonSentry.Candidate> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        double r = def.range();
        List<Entity> near = new ArrayList<>(body.getNearbyEntities(r, r, r));
        directed.map(Bukkit::getEntity).ifPresent(near::add);
        held.map(SummonSentry.Held::id).map(Bukkit::getEntity).ifPresent(near::add);
        for (Entity e : near) {
            if (!(e instanceof LivingEntity l) || l.equals(body) || l.equals(owner) || !seen.add(l.getUniqueId())) continue;
            if (!l.getWorld().equals(body.getWorld())) continue;
            out.add(new SummonSentry.Candidate(l.getUniqueId(), CombatSides.of(l, ctx.keys()), vec(l.getLocation()),
                    LiveTargets.isLive(l), CombatSides.passive(l, ctx.keys()), body.hasLineOfSight(l)));
        }
        return out;
    }

    private static Optional<SummonSentry.Candidate> find(UUID id, List<SummonSentry.Candidate> cs) {
        return cs.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
