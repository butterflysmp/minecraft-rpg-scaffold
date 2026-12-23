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
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * THE BEE'S ONE GOAL (u7/be-bees, the seat's brief of 2026-12-22, B2, B5, B6). Two phases, read off the store each tick:
 * <ul>
 *   <li><b>ITS HIVE STANDS</b> ({@link SummonStore#hiveOf} present): it guards the HIVE ({@link SummonHive#beeDecide}),
 *       over the mobs near the hive, each a reason when {@link SummonHive#beeReason} says so; idle, it flies back within the
 *       hover radius of the hive, and beyond its teleport-back it is put back above the hive.</li>
 *   <li><b>ITS HIVE HAS ENDED</b>: it guards HIM exactly as the wolf does ({@link SummonGuard#decide} with the bee's own
 *       numbers, over {@link SummonCandidates#guard}), and at its timer's tick ({@link SummonHive#lingerEnded}) it leaves,
 *       cause {@code expired}.</li>
 * </ul>
 * In reach it lands OUR hit every {@code attack_cadence_ticks} (Ben: "Every 2 seconds"), through the one door every summon
 * hit uses ({@link SummonMarks#sent}, then {@code applyDamageAs} as {@code SUMMON}, the weapon's element, the owner's
 * credit), exactly the wolf's single hit ({@link SummonGoal}). Movement is the bee's own pathfinder: a vanilla bee's
 * navigation is a FLYING one (READ, javap: {@code Bee.createNavigation} builds a {@code FlyingPathNavigation}), so
 * {@code moveTo} flies it. That it reaches and hits a target in the game is INFERRED; only a boot can show it.
 *
 * <p>Like every Paper custom goal it runs every OTHER server tick (READ, {@link SummonGoal}'s note); the cadence of 40 is
 * even, so the stings land 40 apart, and a bee's timer is read at most one tick late.
 */
final class SummonBeeGoal implements Goal<Mob> {

    /** CC'S CALL: the flying speed multiplier (1.0 = the bee's own). */
    static final double SPEED = 1.0;
    /** CC'S CALL: in reach at 2.0 blocks, centre to centre, the wolf's. */
    static final double REACH = 2.0;
    /** CC'S CALL: an idle bee hovers this far above the hive's feet. */
    static final double HOVER_UP = 1.5;

    private final AdapterContext ctx;
    private final SummonFeeds feeds;
    private final SummonStore.Summon summon;
    private final SummonDefinition.Bees bees;
    private final Mob body;
    private final GoalKey<Mob> key;
    private final SummonCandidates.HiveScan scan;   // A7 (b): its hive's one shared scan
    private Optional<SummonGuard.Held> current = Optional.empty();
    private long lastAttackTick = Long.MIN_VALUE / 2;

    SummonBeeGoal(AdapterContext ctx, SummonFeeds feeds, SummonStore.Summon summon, SummonDefinition.Bees bees, Mob body,
                  SummonCandidates.HiveScan scan) {
        this.ctx = ctx;
        this.scan = scan;
        this.feeds = feeds;
        this.summon = summon;
        this.bees = bees;
        this.body = body;
        this.key = GoalKey.of(Mob.class, NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + ":summon_bee"));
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
        UUID id = body.getUniqueId();
        long now = Bukkit.getCurrentTick();
        OptionalLong until = ctx.summons().lingerUntil(id);
        if (until.isPresent() && SummonHive.lingerEnded(until.getAsLong(), now)) {
            SummonRemovals.remove(ctx, id, SummonRemoval.EXPIRED);   // B6: its 30 s are up
            return;
        }
        Player owner = Bukkit.getPlayer(summon.owner());
        if (owner == null || !owner.isOnline() || !owner.getWorld().equals(body.getWorld())) return;   // the backstop's
        Optional<UUID> directed = ctx.summons().directed(id);
        Optional<Entity> hive = ctx.summons().hiveOf(id).map(Bukkit::getEntity).filter(Entity::isValid);
        Vec3 at = vec(body);
        SummonDefinition def;
        Vec3 centre;
        Location home;
        SummonGuard.Decision d;
        if (hive.isPresent()) {   // B5: its hive stands
            def = bees.hiveGuard();
            centre = vec(hive.get());
            home = hive.get().getLocation().clone().add(0, HOVER_UP, 0);
            d = SummonHive.beeDecide(bees, centre, at, directed, current, hiveCandidates(owner, hive.get(), directed, now), now);
        } else {   // B6: its hive has ended; it guards him, as the wolf does
            def = bees.bee();
            centre = vec(owner);
            home = owner.getLocation().clone().add(0, HOVER_UP, 0);
            d = SummonGuard.decide(def, centre, at, directed, current, SummonCandidates.guard(ctx, feeds, body, owner,
                    def.giveUpRange(), directed, current.map(SummonGuard.Held::id)), now);
        }
        if (d.clearDirected()) ctx.summons().clearDirected(id);
        if (d.teleport()) {
            body.teleport(home);
            ctx.log().info(SummonTrace.teleport(summon, vec(body), at));
        }
        if (d.change() != SummonGuard.Change.NONE || d.dropped().isPresent()) {
            ctx.log().info(SummonTrace.target(summon, vec(body), d, now));
        }
        current = d.held();
        ctx.summons().setCurrent(id, current);
        Entity target = current.map(SummonGuard.Held::id).map(Bukkit::getEntity).orElse(null);
        if (target instanceof LivingEntity victim) {
            body.getPathfinder().moveTo(victim, SPEED);
            double distance = body.getLocation().distance(victim.getLocation());
            if (SummonBite.goalAct(def, distance, REACH, now, lastAttackTick, 0) == SummonBite.Act.HIT) {
                lastAttackTick = now;
                body.swingMainHand();   // the visual; the damage is ours, below
                double sent = SummonMarks.sent(ctx, summon, id, victim.getUniqueId(), summon.damage(), vec(body), now);
                BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,
                        summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
                ctx.log().info(SummonTrace.hit(summon, vec(body), victim.getUniqueId(), summon.authoredDamage(),
                        sent, summon.element(), now));
            }
        } else if (SummonGuard.needsReturn(def, centre, at)) {
            body.getPathfinder().moveTo(home, SPEED);
        } else {
            body.getPathfinder().stopPathfinding();
        }
    }

    /**
     * B5, A7 (the Beehive's amendment 1, 2026-12-22): the candidates by THE WOLF'S OWN RULE ({@link SummonCandidates#around}),
     * centred on the HIVE: the bodies its one shared scan found within the bee's give-up range (72, the wolf's), his
     * party defended and the "damaged him" feed read as for the wolf, the hive guarded, and a hostile kind a reason too
     * ({@link SummonHive#beeReason}).
     */
    private List<SummonGuard.Candidate> hiveCandidates(Player owner, Entity hive, Optional<UUID> directed, long now) {
        double range = bees.bee().giveUpRange();
        return SummonCandidates.around(ctx, feeds, body, owner, hive, scan.near(hive, range, now), directed,
                current.map(SummonGuard.Held::id), l -> SummonHive.beeReason(l instanceof Enemy, false));
    }

    private static Vec3 vec(Entity e) {
        return new Vec3(e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ());
    }
}
