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
import io.github.butterflysmp.rpg.core.summon.SummonWatcher;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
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
import java.util.Set;
import java.util.UUID;

/**
 * THE WATCHER'S ONE GOAL (the seat's brief R2 and its rulings on R2's STOP, 2026-12-18): the Voidren Eye. It only GATHERS;
 * every rule is {@link SummonWatcher}'s. On each tick the goal runs (every other server tick, READ for the sentry) it:
 * puts the Eye back on its orbit point when it is beyond {@code teleport_back} of him; builds the bodies near HIM; asks
 * {@link SummonWatcher#pick} and {@link SummonWatcher#fires}; on a beam, draws it, deals its damage and pushes; and sets
 * its velocity toward its orbit point.
 *
 * <p><b>THE DEFENDED (the seat's ruling 3):</b> exactly the wolf's and the golem's: him and his online party members in
 * this world ({@link SummonCandidates#defended}), "damaged" read from the same feed ({@link SummonFeeds#damagedAnyAt}),
 * "targets" a vanilla target among them. Every distance is from HIM.
 *
 * <p><b>THE BEAM:</b> instant, no travelling body. From the Eye's SCALED eye ({@link SummonBolt#eye}, S1) to the target's
 * {@code bodyAimPoint()}: the visual drawn along it, the sound visual presented at the eye, then the hit through the door
 * every summon hit uses, {@code applyDamageAs(SUMMON, summon.damage(), owner, NORMAL, APPLIES, the weapon's element,
 * HitAccrual.weapon())} (authored x the cast score x Empower, {@code SummonStore.Summon.cast}), written as the unchanged
 * {@code SUMMON hit} line after the {@code SUMMON beam} line. The beam strikes its target only: it is not traced through
 * the world, so a body between them is not struck (the pick asked the Eye's line of sight this same tick).
 *
 * <p><b>THE PUSH (the seat's ruling 2):</b> {@link SummonWatcher#push} from HIS feet, through the existing
 * {@code applyKnockback} (it ADDS to the victim's velocity and reads no knockback resistance, as every knockback here),
 * as direction = the push vector and strength = its length, so the velocity added is the vector exactly
 * ({@code KnockbackPush.added}: direction normalised x strength). An immovable mob gets none ({@link #immovable}).
 *
 * <p><b>ITS MOTION:</b> gravity off at spawn ({@code SummonService}); {@code setVelocity} toward the orbit point on each
 * goal tick, {@code teleport} for the snap back; never {@code Mob#setTarget}, so no vanilla behaviour is woken. READ
 * (javap, 26.3 jar, {@code Guardian.aiStep}): out of water and {@code onGround()} a guardian adds a random hop to its
 * velocity; the next goal tick's {@code setVelocity} overwrites it, so a hop lasts at most until then.
 */
public final class SummonWatcherGoal implements Goal<Mob> {

    private final AdapterContext ctx;
    private final SummonFeeds feeds;
    private final SummonStore.Summon summon;
    private final SummonDefinition.Watcher def;
    private final Mob body;
    private final GoalKey<Mob> key;
    /** S1: the eye height the beam leaves from, above its feet: the unscaled eye read at the spawn x the declared scale. */
    private final double scaledEye;
    private long lastBeam = SummonWatcher.NEVER;

    SummonWatcherGoal(AdapterContext ctx, SummonFeeds feeds, SummonStore.Summon summon, SummonDefinition.Watcher def,
                      Mob body, double scaledEye) {
        this.ctx = ctx;
        this.feeds = feeds;
        this.summon = summon;
        this.def = def;
        this.body = body;
        this.scaledEye = scaledEye;
        this.key = GoalKey.of(Mob.class, goalKey(ctx));
    }

    /** O3: keyed in our namespace, so the backstop never counts it as foreign. */
    static NamespacedKey goalKey(AdapterContext ctx) {
        return NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + ":summon_watcher");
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
        if (SummonWatcher.teleport(def, him, at)) {
            Vec3 to = SummonWatcher.orbitPoint(def, him, now);
            body.teleport(new Location(body.getWorld(), to.x(), to.y(), to.z(), body.getLocation().getYaw(), 0));
            body.setVelocity(new Vector());
            ctx.log().info(SummonTrace.teleport(summon, vec(body.getLocation()), at));
        }
        Optional<SummonWatcher.Pick> pick = SummonWatcher.pick(def, him, candidates(owner), now);
        // The probe reads the target through the guard's slot, as the sentry's does: NONE, for a pick of its own.
        ctx.summons().setCurrent(body.getUniqueId(), pick.map(p -> new SummonGuard.Held(p.id(), SummonGuard.Why.NONE, false)));
        Entity target = pick.map(p -> Bukkit.getEntity(p.id())).orElse(null);
        if (SummonWatcher.fires(def, lastBeam, pick.isPresent(), now) && target instanceof LivingEntity victim) {
            lastBeam = now;
            beam(victim, pick.get(), him, now);
        }
        Vec3 v = SummonWatcher.orbitVelocity(def, him, vec(body.getLocation()), now);
        body.setVelocity(new Vector(v.x(), v.y(), v.z()));
        if (target != null) body.lookAt(target); else body.lookAt(owner);
    }

    /** One beam: drawn, its sound, its hit, its push; each line written as it happens. */
    private void beam(LivingEntity victim, SummonWatcher.Pick pick, Vec3 him, long now) {
        Vec3 from = SummonBolt.eye(body, scaledEye);
        Vec3 to = BukkitCombatant.of(victim, ctx).state().bodyAimPoint();
        Vec3 feet = vec(body.getLocation());
        ctx.log().info(SummonTrace.beam(summon, feet, victim.getUniqueId(), pick.why(), pick.distHim(), now));
        PaperCombatWorld world = new PaperCombatWorld(body.getWorld(), ctx);
        world.presentAlong(from, to, def.beamVisual());
        world.present(from, def.beamSound());
        // MARK (2026-12-21, M3): a set's summon is AtCast.NONE, so this is summon.damage() unchanged; routed so no hit skips it
        double sent = SummonMarks.sent(ctx, summon, body.getUniqueId(), victim.getUniqueId(), summon.damage(), feet, now);
        BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,
                summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
        ctx.log().info(SummonTrace.hit(summon, feet, victim.getUniqueId(), summon.authoredDamage(), sent, summon.element(), now));
        Optional<Vec3> push = SummonWatcher.push(def, him, vec(victim.getLocation()), immovable(victim));
        push.ifPresent(p -> BukkitCombatant.of(victim, ctx).handle().applyKnockback(p, p.length()));
        ctx.log().info(SummonTrace.push(summon, feet, victim.getUniqueId(), push, now));
    }

    /**
     * Never pushed: a body whose mob file says {@code immovable: true} (R1's amendment 1: {@code ender_dragon.yml} and
     * {@code dark_mage.yml} only), by the one reader that key has, {@link CombatSides#immovable}. A vanilla-spawned dragon
     * carries no stamp, so it IS pushed (OPEN FOR BEN, as for the pull).
     */
    private boolean immovable(LivingEntity victim) {
        return CombatSides.immovable(victim, ctx.keys());
    }

    /**
     * The bodies near HIM within the range, read on this thread: the guard's facts ({@link SummonCandidates}), the
     * sentry's passive and the Eye's sight. A body in another world is left out.
     */
    private List<SummonWatcher.Candidate> candidates(Player owner) {
        Set<UUID> defended = SummonCandidates.defended(ctx, owner, body);
        List<SummonWatcher.Candidate> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        double r = def.range();
        for (Entity e : owner.getNearbyEntities(r, r, r)) {
            if (!(e instanceof LivingEntity l) || l.equals(body) || l.equals(owner) || !seen.add(l.getUniqueId())) continue;
            if (!l.getWorld().equals(owner.getWorld())) continue;
            out.add(new SummonWatcher.Candidate(l.getUniqueId(), CombatSides.of(l, ctx.keys()), vec(l.getLocation()),
                    LiveTargets.isLive(l), CombatSides.passive(l, ctx.keys()), body.hasLineOfSight(l),
                    l instanceof Mob m && m.getTarget() != null && defended.contains(m.getTarget().getUniqueId()),
                    feeds.damagedAnyAt(defended, l.getUniqueId())));
        }
        return out;
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
