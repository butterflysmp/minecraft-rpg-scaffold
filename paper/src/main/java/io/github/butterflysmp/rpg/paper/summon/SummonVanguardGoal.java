package io.github.butterflysmp.rpg.paper.summon;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonFeeds;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * THE VANGUARD'S ONE GOAL (the Mini Golem Seeds brief's G3 to G6, 2026-12-01). The third goal: {@link SummonGoal} and
 * {@link SummonSentryGoal} are untouched. On each tick it runs (EVERY OTHER server tick, READ; every rule is time-based
 * against {@code now}) it asks {@link SummonVanguard#decide} whom to hold (G3: {@link SummonGuard#decide} on
 * {@link SummonVanguard#guardView}, and for a vanguard with no bolt the one rule more of 2026-12-24), then
 * {@link SummonVanguard} what the body does (G4), and executes.
 *
 * <p><b>THE BODY.</b> It WALKS (the seat read Ben's "hovers" as walks; an iron golem does not fly): every move is the
 * pathfinder ({@code Mob.getPathfinder().moveTo}), READ: {@code Mob.serverAiStep} ticks {@code PathNavigation} and
 * {@code MoveControl} itself, not through a goal, the route the goal-less wolf already walks by. Never {@code setTarget}.
 *
 * <p><b>THE MELEE (G6) IS THE WOLF'S HIT, the same call:</b> {@code applyDamageAs(SUMMON, summon.damage(), owner, NORMAL,
 * APPLIES, the weapon's element, HitAccrual.weapon())}: 50 x the cast score / 100. Then THE KNOCK-UP, through the existing
 * {@code applyKnockback} (READ: it adds {@code direction.normalize() x strength} to the victim's velocity on its own
 * thread; straight up is {@code (0, 1, 0)}), its strength the file's {@code knock_up}. READ, the difference from vanilla:
 * vanilla's golem scales its 0.4 by {@code 1 - knockback resistance}; {@code applyKnockback} reads no resistance, as for
 * every knockback in this project. One {@code SUMMON knockup} line per knock-up. Then, only when the file authors
 * {@code knock_back} (the Overgrown Totem's brief, 2026-12-23, K2), THE PUSH AWAY, the same call again with the level
 * direction from it to the mob, and one {@code SUMMON knockback} line.
 *
 * <p><b>THE SWING.</b> READ: vanilla's golem attack broadcasts entity event 4, which sets its arms' attack animation;
 * {@code EntityEffect.ENTITY_ATTACK} is that event (data 4), applicable to an iron golem, and {@code playEffect} refuses
 * an entity it does not apply to (READ, {@code CraftEntity.playEffect}), so it is asked first and the hand swung
 * otherwise. CC'S CALL. Alternative: {@code swingMainHand} alone, as the wolf (UNVERIFIED that a golem's model shows it).
 *
 * <p><b>THE BOLT (G5)</b> is the Blaze's, by the shared {@link SummonBolt}: from the SCALED eye (S1), at the target's
 * {@code bodyAimPoint()} as it leaves, for {@code bolt_range} blocks; its hit sends the summon's damage x the bolt
 * fraction. In SCREEN only, in sight ({@code LivingEntity#hasLineOfSight}, the call the Blaze uses), 60 apart. A vanguard
 * whose file has no bolt never fires one ({@link SummonVanguard#bolt}).
 */
public final class SummonVanguardGoal implements Goal<Mob> {

    /** CC'S CALL: the pathing speed multiplier (1.0 = the mob's own), the wolf's. Alternative: a YAML number. */
    static final double SPEED = 1.0;
    /** Straight up: the knock-up's direction. */
    static final Vec3 UP = new Vec3(0, 1, 0);

    private final AdapterContext ctx;
    private final SummonFeeds feeds;
    private final SummonStore.Summon summon;
    private final SummonDefinition def;
    private final SummonDefinition.Vanguard v;
    private final SummonDefinition guardView;
    private final Mob body;
    private final GoalKey<Mob> key;
    /** S1: the eye height a bolt leaves from, above its feet: the unscaled eye read at the spawn x the declared scale. */
    private final double scaledEye;
    private Optional<SummonGuard.Held> current = Optional.empty();   // G3: the held target and its tier
    private SummonVanguard.Stance stance = SummonVanguard.Stance.IDLE;
    private Optional<UUID> stanceTarget = Optional.empty();
    private long lastBolt = SummonVanguard.NEVER;
    private long lastHit = SummonVanguard.NEVER;

    SummonVanguardGoal(AdapterContext ctx, SummonFeeds feeds, SummonStore.Summon summon, SummonDefinition def, Mob body,
                       double scaledEye) {
        this.ctx = ctx;
        this.feeds = feeds;
        this.summon = summon;
        this.def = def;
        this.v = def.vanguard();
        this.guardView = SummonVanguard.guardView(def);
        this.body = body;
        this.scaledEye = scaledEye;
        this.key = GoalKey.of(Mob.class, goalKey(ctx));
    }

    /** O3: keyed in our namespace, so the backstop never counts it as foreign. */
    static NamespacedKey goalKey(AdapterContext ctx) {
        return NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + ":summon_vanguard");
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
        Player owner = Bukkit.getPlayer(summon.owner());
        if (owner == null || !owner.isOnline() || !owner.getWorld().equals(body.getWorld())) return;   // the backstop's
        long now = Bukkit.getCurrentTick();
        Vec3 him = vec(owner.getLocation());
        Vec3 at = vec(body.getLocation());
        Optional<UUID> directed = ctx.summons().directed(body.getUniqueId());
        SummonGuard.Decision d = SummonVanguard.decide(v, guardView, him, at, directed, current, stance, stanceTarget,
                candidates(owner, directed), now);
        if (d.clearDirected()) ctx.summons().clearDirected(body.getUniqueId());
        if (d.teleport()) {   // the guard's G4: beyond teleport_back of him, with nothing held
            body.teleport(owner.getLocation());
            ctx.log().info(SummonTrace.teleport(summon, vec(body.getLocation()), at));
            at = vec(body.getLocation());
        }
        if (d.change() != SummonGuard.Change.NONE || d.dropped().isPresent()) {
            ctx.log().info(SummonTrace.target(summon, at, d, now));
        }
        current = d.held();
        ctx.summons().setCurrent(body.getUniqueId(), current);   // the probe reads OUR target
        Entity held = current.map(SummonGuard.Held::id).map(Bukkit::getEntity).orElse(null);
        LivingEntity victim = held instanceof LivingEntity l ? l : null;
        Optional<SummonVanguard.Target> target = victim == null ? Optional.empty()
                : Optional.of(new SummonVanguard.Target(victim.getUniqueId(), vec(victim.getLocation()),
                        d.why() == SummonGuard.Why.DIRECTED));

        SummonVanguard.Stance next = SummonVanguard.stance(v, him, target, stance, stanceTarget);
        if (next != stance) {   // G4: one line per stance change
            OptionalDouble distHim = target.map(t -> OptionalDouble.of(Math.sqrt(t.position().distanceSquared(him))))
                    .orElse(OptionalDouble.empty());
            ctx.log().info(SummonTrace.stance(summon, at, stance, next, target.map(SummonVanguard.Target::id),
                    target.map(SummonVanguard.Target::directed).orElse(false), distHim, now));
        }
        stance = next;
        stanceTarget = target.map(SummonVanguard.Target::id);

        SummonVanguard.Body move = SummonVanguard.body(v, him, at, target, stance);
        switch (move.move()) {
            case STAND -> body.getPathfinder().stopPathfinding();
            case RETURN -> body.getPathfinder().moveTo(owner, SPEED);
            case WALK -> {
                Vec3 p = move.point().orElseThrow();
                body.getPathfinder().moveTo(new Location(body.getWorld(), p.x(), p.y(), p.z()), SPEED);
            }
            case PATH -> body.getPathfinder().moveTo(victim, SPEED);
        }
        if (victim == null) return;
        body.lookAt(victim);
        double toTarget = Math.sqrt(vec(victim.getLocation()).distanceSquared(at));
        if (SummonVanguard.melee(v, stance, toTarget, lastHit, now)) {
            lastHit = now;
            strike(victim, now);
        } else if (SummonVanguard.bolt(v, stance, toTarget, stance == SummonVanguard.Stance.SCREEN && body.hasLineOfSight(victim),
                lastBolt, now)) {
            lastBolt = now;
            Vec3 from = SummonBolt.eye(body, scaledEye);
            Vec3 aim = BukkitCombatant.of(victim, ctx).state().bodyAimPoint();
            ctx.log().info(SummonTrace.bolt(summon, from, victim.getUniqueId(), aim, toTarget, now));
            SummonBolt.launch(ctx, summon, body, from, aim, v.boltSpeed(), v.boltLifetimeTicks(), v.boltTrail(),
                    v.shotVisual(), SummonVanguard.boltAmount(v, summon), SummonVanguard.boltAuthored(v, def));
        }
    }

    /** G6: the melee hit, the wolf's call, and then the knock ({@link #knock}). Package-private, so a test runs it. */
    void strike(LivingEntity victim, long now) {
        if (EntityEffect.ENTITY_ATTACK.isApplicableTo(body)) body.playEffect(EntityEffect.ENTITY_ATTACK);
        else body.swingMainHand();
        // MARK (2026-12-21, M3): priced at the strike; unmarked it is summon.damage() unchanged
        double sent = SummonMarks.sent(ctx, summon, body.getUniqueId(), victim.getUniqueId(), summon.damage(),
                vec(body.getLocation()), now);
        BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,
                summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
        ctx.log().info(SummonTrace.hit(summon, vec(body.getLocation()), victim.getUniqueId(), summon.authoredDamage(),
                sent, summon.element(), now));
        knock(ctx, summon, v, body, victim, now);
    }

    /** The hit's knock: straight up, then (K2, 2026-12-23) away from the body if the file authors it. Static, so a test runs it. */
    static void knock(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Vanguard v, LivingEntity body,
                      LivingEntity victim, long now) {
        Optional<Vec3> away = SummonVanguard.knockBackDirection(v, vec(body.getLocation()), vec(victim.getLocation()));
        BukkitCombatant.of(victim, ctx).handle().applyKnockback(UP, v.knockUp());
        ctx.log().info(SummonTrace.knockUp(summon, vec(body.getLocation()), victim.getUniqueId(), v.knockUp(), now));
        if (away.isEmpty()) return;
        double push = v.knockBack().getAsDouble();
        BukkitCombatant.of(victim, ctx).handle().applyKnockback(away.get(), push);
        ctx.log().info(SummonTrace.knockBack(summon, vec(body.getLocation()), victim.getUniqueId(), push, away.get(), now));
    }

    /**
     * The bodies near HIM within the give-up range, read on this thread; the directed and held ones by id too. The wolf's
     * candidates, on this summon's give-up range: a body in ANOTHER WORLD is left out, so the guard reads it as gone.
     */
    private List<SummonGuard.Candidate> candidates(Player owner, Optional<UUID> directed) {
        // A6: the ONE builder, shared with the other guarding summon; the radius is still measured from HIM.
        return SummonCandidates.guard(ctx, feeds, body, owner, guardView.giveUpRange(), directed, current.map(SummonGuard.Held::id));
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
