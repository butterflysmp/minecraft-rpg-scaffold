package io.github.butterflysmp.rpg.paper.summon;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonFeeds;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * THE SUMMON'S ONE GOAL (the seat's 4b, 2026-11-24): the guard on the server. On each tick it runs, on the body's own
 * thread (a Paper goal ticks with its mob), it builds the candidates near HIM, asks {@link SummonGuard#decide}, and executes:
 * paths to the target and, in reach, applies OUR hit every {@code attack_cadence_ticks}; idle, walks back within the guard
 * radius; beyond the teleport distance, teleports to him. No vanilla attack exists to fire (every vanilla goal is gone and
 * its attack attribute is 0); the swing is a visual only.
 *
 * <p><b>IT RUNS EVERY OTHER SERVER TICK, NOT EVERY TICK</b> (READ 2026-12-01, javap on the pinned 26.1.2 build 74 server
 * jar; corrected from "every tick", the seat's addendum 1 to the Blaze Lantern brief): {@code PaperCustomGoal} never
 * overrides {@code requiresUpdateEveryTick} (default false), and {@code Mob.serverAiStep} calls
 * {@code tickRunningGoals(false)}, which skips such a goal, whenever {@code (tickCount + getId()) % 2 != 0}. The cadence
 * of 20 is even, so the hits still land 20 apart; this corrects the words only.
 *
 * <p><b>THE HIT (D3):</b> {@code applyDamageAs(SUMMON, damage, owner, NORMAL, APPLIES, weapon element, weapon accrual)}:
 * the authored damage x the score it was cast at / 100, fixed; the weapon's element; the victim's defence applies; the
 * credit is the owner's; the attacker side is SUMMON, given explicitly (Q1); no crit (NORMAL), no class or level bonus
 * (none is added), and never a "hit" for an enchant (the engine's {@code primaryHit} is never called here, B4).
 *
 * <p>Server calls, each READ in paper-api by javap: {@code Goal} ({@code shouldActivate}, {@code tick}, {@code getKey},
 * {@code getTypes}); {@code GoalKey.of(Class, NamespacedKey)}; {@code Mob.getPathfinder().moveTo(Entity, double)} and
 * {@code stopPathfinding()}; {@code LivingEntity.swingMainHand()}; {@code Mob.getTarget()}.
 */
public final class SummonGoal implements Goal<Mob> {

    /** CC'S CALL: the pathing speed multiplier (1.0 = the mob's own). Alternative: a YAML number. */
    static final double SPEED = 1.0;
    /** CC'S CALL: in reach at 2.0 blocks, centre to centre. Alternative: vanilla's attack bounding box. */
    static final double REACH = 2.0;

    private final AdapterContext ctx;
    private final SummonFeeds feeds;
    private final SummonStore.Summon summon;
    private final SummonDefinition def;
    private final Mob body;
    private final GoalKey<Mob> key;
    private Optional<SummonGuard.Held> current = Optional.empty();   // G1, G2: the held target and its tier
    private long lastAttackTick = Long.MIN_VALUE / 2;
    /** S1: the scaled eye height the spawn computed; the bite's cone is aimed from feet + this (B2). */
    private final double scaledEye;

    SummonGoal(AdapterContext ctx, SummonFeeds feeds, SummonStore.Summon summon, SummonDefinition def, Mob body,
               double scaledEye) {
        this.ctx = ctx;
        this.feeds = feeds;
        this.summon = summon;
        this.def = def;
        this.body = body;
        this.scaledEye = scaledEye;
        this.key = GoalKey.of(Mob.class, goalKey(ctx));
    }

    /** O3: OUR goals are keyed in our namespace, so the backstop never counts them as foreign. */
    static NamespacedKey goalKey(AdapterContext ctx) {
        return NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + ":summon_guard");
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

    @Override public void tick() {
        if (ctx.summons().riderOf(body.getUniqueId()).isPresent()) {   // R4: ridden, it yields entirely, before decide
            current = Optional.empty();   // R3: its held target is dropped (the store's was cleared at the mount)
            return;
        }
        Player owner = Bukkit.getPlayer(summon.owner());
        if (owner == null || !owner.isOnline() || !owner.getWorld().equals(body.getWorld())) return;   // the backstop's
        long now = Bukkit.getCurrentTick();
        Vec3 him = vec(owner);
        Vec3 at = vec(body);
        Optional<UUID> directed = ctx.summons().directed(body.getUniqueId());
        SummonGuard.Decision d = SummonGuard.decide(def, him, at, directed, current, candidates(owner, directed), now);
        if (d.clearDirected()) ctx.summons().clearDirected(body.getUniqueId());
        if (d.teleport()) {
            body.teleport(owner.getLocation());
            ctx.log().info(SummonTrace.teleport(summon, vec(body), at));
        }
        if (d.change() != SummonGuard.Change.NONE || d.dropped().isPresent()) {   // G7: once, with its reason
            ctx.log().info(SummonTrace.target(summon, vec(body), d, now));   // V7 (d): the tick it was decided on
        }
        current = d.held();
        ctx.summons().setCurrent(body.getUniqueId(), current);   // R3: the probe reads OUR target
        if (ctx.summons().inFlight(body.getUniqueId())) return;   // L5: in a leap's flight it neither paths nor bites
        Entity target = current.map(SummonGuard.Held::id).map(Bukkit::getEntity).orElse(null);
        if (target instanceof LivingEntity victim) {
            if (def.leap().isPresent() && leapAt(def.leap().get(), victim, now)) return;   // L5: pathing stopped at the launch
            body.getPathfinder().moveTo(victim, SPEED);
            double distance = body.getLocation().distance(victim.getLocation());
            long biteRemaining = ctx.summons().biteRemaining(body.getUniqueId(), now, def.attackCadenceTicks());
            switch (SummonBite.goalAct(def, distance, REACH, now, lastAttackTick, biteRemaining)) {
                // B4: a guard with a bite bites along the level line to its target, instead of the single hit;
                // A1: aimed at it, so it is bitten even when passive (his Sic on a cow), as the single hit landed
                case BITE -> SummonBites.bite(ctx, summon, def.bite().orElseThrow(), body, scaledEye,
                        SummonBite.yawToward(vec(body), vec(victim)), victim.getUniqueId(), false, now);
                case HIT -> {
                    lastAttackTick = now;
                    body.swingMainHand();   // the visual; the damage is ours, below
                    // MARK (2026-12-21, M3): priced at the hit; unmarked it is summon.damage() unchanged
                    double sent = SummonMarks.sent(ctx, summon, body.getUniqueId(), victim.getUniqueId(), summon.damage(),
                            vec(body), now);
                    BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,
                            summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
                    ctx.log().info(SummonTrace.hit(summon, vec(body), victim.getUniqueId(), summon.authoredDamage(),
                            sent, summon.element(), now));   // X2: the tick the hit landed on
                }
                case NONE -> { }
            }
        } else if (SummonGuard.needsReturn(def, him, at)) {
            body.getPathfinder().moveTo(owner, SPEED);
        } else {
            body.getPathfinder().stopPathfinding();
        }
    }

    /**
     * The bodies near HIM within the give-up range, read on this thread; the directed and held ones by id too (a held one
     * beyond the range is found by id and dropped for range). G1: a body in ANOTHER WORLD is left out, so the guard reads
     * it as gone (CC'S CALL: reported as {@code dropped:gone}).
     */
    private List<SummonGuard.Candidate> candidates(Player owner, Optional<UUID> directed) {
        // A6: the ONE builder, shared with the other guarding summon; the radius is still measured from HIM.
        return SummonCandidates.guard(ctx, feeds, body, owner, def.giveUpRange(), directed, current.map(SummonGuard.Held::id));
    }

    /**
     * L5, ON ITS OWN: leap at the held target when core's rule gives a travel ({@link SummonLeap#autoTravel}: not ridden, in
     * the band, level enough, seen from its eye to the target's) and it may launch ({@link SummonLeap#mayLaunch}). The line
     * is the level one from its feet to the target's at the launch. True when it launched.
     */
    private boolean leapAt(SummonDefinition.Leap leap, LivingEntity victim, long now) {
        UUID id = body.getUniqueId();
        Vec3 at = vec(body);
        Vec3 to = vec(victim);
        double d = Math.hypot(to.x() - at.x(), to.z() - at.z());
        java.util.OptionalDouble travel = SummonLeap.autoTravel(leap, false, d, to.y() - at.y(),
                () -> new PaperCombatWorld(body.getWorld(), ctx).lineOfSightClear(SummonBite.eye(at, scaledEye),
                        new Vec3(victim.getEyeLocation().getX(), victim.getEyeLocation().getY(), victim.getEyeLocation().getZ())));
        if (travel.isEmpty()) return false;
        if (SummonLeap.mayLaunch(body.isOnGround(), ctx.summons().leapRemaining(id, now, leap.cooldownTicks()),
                ctx.summons().inFlight(id)).isPresent()) return false;
        SummonLeaps.launch(ctx, summon, leap, body, SummonBite.yawToward(at, to), travel.getAsDouble(), false, now);
        return true;
    }

    private static Vec3 vec(Entity e) {
        return new Vec3(e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ());
    }
}
