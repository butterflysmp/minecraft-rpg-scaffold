package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnd;
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.adapter.MobTargets;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * THE BEEHIVE'S HIVE, WIRED (the seat's brief of 2026-12-22, H3 to H8). The decisions are core's ({@link SummonHive}); this
 * class stands the hive on the ground, gives it its look, and runs its ONE step a tick on the hive's own thread.
 *
 * <h2>The body: two entities, a hit box and a look (H8, CC'S CALL, SEAT PLACEHOLDER 2026-12-22)</h2>
 * <ul>
 *   <li><b>THE HIT BOX</b> is the summon body itself, the store's record: an INVISIBLE {@code Mob} (the summon file's
 *       {@code entity}, a pig), spawned by the one spawn path ({@code SummonService.spawn}), so it is owned, tagged, priced
 *       and removed as every summon is: every vanilla goal gone, never saved, its health our customHP, a mob's hit priced
 *       onto it ({@code RpgListeners.onSummonDamaged}), a player's refused (the sides table), its drops cleared. Here it is
 *       set invisible (a tracking flag: every client still has it, so his left click reaches it and dismisses it), with no
 *       gravity and NO PHYSICS. READ, javap, the pinned 26.3 server jar: no class from {@code Entity} to {@code Pig} writes
 *       {@code noPhysics} back, and {@code Entity.push(Entity)} returns when either side has none, so no mob or player
 *       shoves it. A vanilla mob given it as a target attacks it as any {@code LivingEntity} target: it is not
 *       invulnerable and alive ({@code canBeSeenAsEnemy}), and invisibility is not read by a held target's goals.</li>
 *   <li><b>THE LOOK</b> is a block display of the file's {@code look_block}, centred on the same spot, not saved, tagged
 *       with {@link #LOOK_TAG} and the hive's id, so its removal finds it with no state kept here ({@link #removed}).</li>
 * </ul>
 * Both are put back every tick (the anchor, Levitate's shape), so no push the listeners do not cancel (a piston, water, an
 * explosion's knockback) moves them for longer than a tick.
 *
 * <h2>The step (one {@link RepeatingTask} per hive, every tick, on the hive's thread)</h2>
 * It ends as soon as the store no longer owns the hive (any removal) or the body is gone. Each tick: the anchor; then, at
 * {@code elapsed} ticks since the cast, the end ({@link SummonHive#expired}: removed, cause {@code expired}) or a lure pass
 * ({@link SummonHive#lurePass}).
 */
final class SummonHives {

    private SummonHives() {}

    /** The tag on every hive body, so a removal looks for a look only around a hive. */
    static final String HIVE_TAG = "rpg_summon_hive";

    /** The tag on every hive's look; a second tag names its hive's id ({@link #lookTagOf}). */
    static final String LOOK_TAG = "rpg_summon_hive_look";

    static String lookTagOf(UUID hive) {
        return LOOK_TAG + ":" + hive;
    }

    /**
     * H3: WHERE THE HIVE STANDS: on the first ground straight below his feet within {@code ground_drop} (Levitate's
     * {@link Decoys#standAt}, reused), else where he is. Facing his way, level.
     */
    static Location standAt(Player owner, SummonDefinition.Hive hive) {
        Location here = owner.getLocation();
        Vec3 stand = Decoys.standAt(new Vec3(here.getX(), here.getY(), here.getZ()), false, hive.groundDrop(),
                y -> topOf(here, y));
        return new Location(here.getWorld(), stand.x(), stand.y(), stand.z(), here.getYaw(), 0f);
    }

    /** The top of the block at {@code y} under {@code here} if it is solid; empty if not, or its chunk is not loaded. */
    private static java.util.OptionalDouble topOf(Location here, int y) {
        org.bukkit.World w = here.getWorld();
        int bx = here.getBlockX();
        int bz = here.getBlockZ();
        if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return java.util.OptionalDouble.empty();   // never load a chunk for this
        org.bukkit.block.Block b = w.getBlockAt(bx, y, bz);
        if (!b.getType().isSolid()) return java.util.OptionalDouble.empty();
        return java.util.OptionalDouble.of(b.getBoundingBox().getMaxY());
    }

    /** H3, H8: the hit box's own set-up, in the spawn's consumer (before it is added to the world). */
    static void prepare(Mob mob) {
        mob.setInvisible(true);
        mob.setGravity(false);
        mob.setNoPhysics(true);
        mob.setCanPickupItems(false);
        mob.addScoreboardTag(HIVE_TAG);
    }

    /**
     * The hive was spawned and is owned: its look, its first lure pass (at the cast), and its step. On its own thread.
     * {@code refused}: does one of our rules refuse this mob ANY target (Levitate's {@code DecoyService.refusesAnyTarget}).
     */
    static void start(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Hive hive, Mob body,
                      Predicate<Entity> refused, Runnable bee, java.util.function.IntConsumer release) {   // + release, T2 (u7/bg-territorial)
        Location at = body.getLocation().clone();
        BlockDisplay look = spawnLook(ctx, hive, body, at);
        long cast = Bukkit.getCurrentTick();
        int life = SummonHive.lifeTicks(hive, summon.enchants());   // S1 (u7/bf-swarm): read once, at the cast
        UUID id = body.getUniqueId();
        ctx.summons().clockHive(id, cast, life);   // A6: its clock, for its end (S1: its life as cast, with Swarm)
        // B1 (u7/be-bees): a hive with bees is marked, whatever its first lure does (A3); its first bee comes at the cast.
        boolean marked = bee != null && hive.bees().isPresent() && ctx.summons().markHive(id, hive.bees().get().lingerTicks(), release);
        // A3 (the Beehive's amendment 1, 2026-12-22): the task is made, and the hive clocked, whatever its first lure pass
        // does; a throw in the task's own step ends the hive through the ordinary removal (BACKSTOP), with one warning.
        RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, "summon-hive", SummonEnd.guarded(() -> {
            if (!ctx.summons().owns(id) || !body.isValid()) return false;
            hold(body, at);
            if (look != null && look.isValid()) hold(look, at);   // FOLIA DEBT: the look stands at the box's point, in its region
            long now = Bukkit.getCurrentTick();
            long elapsed = now - cast;
            if (SummonHive.expired(elapsed, life)) {
                SummonRemovals.remove(ctx, id, SummonRemoval.EXPIRED);   // H4: its time ran out
                return false;
            }
            if (SummonHive.lurePass(elapsed, hive.lurePeriodTicks())) lure(ctx, summon, hive, body, refused, now);
            if (bee != null && elapsed > 0 && hive.bees().isPresent()
                    && SummonHive.beeDue(elapsed, hive.bees().get().everyTicks(), life)) bee.run();   // B1
            return true;
        }, e -> stepFailed(ctx, id, e)), () -> removeLook(body.getWorld(), at, id));
        // H6: the first pass at the cast, not a period later; A3: a throw in it is logged, and the hive stands.
        for (SummonEnd.Failure f : SummonEnd.runEach(List.of(new SummonEnd.Step("first-lure", () -> lure(ctx, summon, hive, body, refused, cast))))) {
            ctx.log().warning(SummonEnd.startFailedLine(id, f));
        }
        for (SummonEnd.Failure f : SummonEnd.runEach(List.of(new SummonEnd.Step("first-bee", () -> { if (marked) bee.run(); })))) {   // B1, A3
            ctx.log().warning(SummonEnd.startFailedLine(id, f));
        }
    }

    /** A3: the hive's step threw. One warning, and the hive ends through the ordinary removal, so nothing of it stays. */
    private static void stepFailed(AdapterContext ctx, UUID id, RuntimeException e) {
        ctx.log().warning(SummonEnd.stepFailedLine(id, e));
        SummonRemovals.remove(ctx, id, SummonRemoval.BACKSTOP);
    }

    /**
     * A6 (the Beehive's amendment 1, 2026-12-22): why a summon ended, read when it is removed. A hive's clock is TAKEN
     * here (once), and core decides ({@link SummonHive#endCause}); any other summon has no clock, and its cause stands.
     */
    static SummonRemoval endCause(AdapterContext ctx, SummonStore.Summon s, SummonRemoval cause, long now) {
        return ctx.summons().takeHiveClock(s.body())
                .map(c -> SummonHive.endCause(cause, now - c.cast(), c.lifeTicks())).orElse(cause);
    }

    /** The look: a block display of {@code look_block}, centred on the hive's spot. A name that is no block shows none. */
    private static BlockDisplay spawnLook(AdapterContext ctx, SummonDefinition.Hive hive, Mob body, Location at) {
        Material block = Material.matchMaterial(hive.lookBlock());
        if (block == null || !block.isBlock()) {
            ctx.warnOnce("Hive look_block '" + hive.lookBlock() + "' is not a block; the hive stands with no look");
            return null;
        }
        Location spot = at.clone();
        spot.setYaw(0f);
        spot.setPitch(0f);
        UUID hiveId = body.getUniqueId();
        return at.getWorld().spawn(spot, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setBlock(block.createBlockData());
            // A block display draws its block from its own corner: shifted half a block so the block is centred on the spot.
            d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(-0.5f, 0f, -0.5f),
                    new org.joml.Quaternionf(), new org.joml.Vector3f(1f, 1f, 1f), new org.joml.Quaternionf()));
            d.addScoreboardTag(LOOK_TAG);
            d.addScoreboardTag(lookTagOf(hiveId));
            d.getPersistentDataContainer().set(ctx.keys().markerEntity, PersistentDataType.BYTE, (byte) 1);
        });
    }

    private static void hold(Entity e, Location at) {
        if (e.isInsideVehicle()) e.leaveVehicle();
        if (!e.getPassengers().isEmpty()) e.eject();
        if (e.getLocation().distanceSquared(at) > 1.0e-6) e.teleport(at);
        if (e.getVelocity().lengthSquared() > 0) e.setVelocity(new org.bukkit.util.Vector());
    }

    /**
     * H6: ONE LURE PASS, on the hive's thread: each mob within the radius that {@link SummonHive#lures} admits is given the
     * hive as its target, on its own thread, through the one seam ({@link MobTargets#set}, which raises no target event, so
     * the rules our target events apply are asked here as Levitate asks them).
     */
    private static void lure(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Hive hive, Mob body,
                             Predicate<Entity> refused, long now) {
        Location at = body.getLocation();
        double r = hive.lureRadius();
        int mobs = 0;
        for (Entity e : at.getWorld().getNearbyEntities(at, r, r, r)) {
            if (!(e instanceof Mob m) || m.equals(body) || !m.isValid() || m.isDead()) continue;
            LivingEntity t = m.getTarget();
            Decoys.Near near = new Decoys.Near(CombatSides.of(m, ctx.keys()), m instanceof Enemy,
                    m.getPersistentDataContainer().has(ctx.keys().mobId), isBoss(ctx, m),
                    refused.test(m) || m.getPersistentDataContainer().has(ctx.keys().mobStationary),
                    m.getLocation().distanceSquared(at),
                    SummonHive.holds(t == null ? null : t.getUniqueId(), summon.owner(), body.getUniqueId()));
            if (!SummonHive.lures(near, r)) continue;
            mobs++;
            ctx.scheduler().onEntity(m, () -> {
                if (m.isValid() && body.isValid()) MobTargets.set(m, body, ctx.targetGuard());
            });
        }
        if (ctx.mobTrace().getAsBoolean()) ctx.log().info(SummonHive.lureLine(summon, mobs, now));
    }

    /** A boss (Ben, for Levitate: "The dragon and the Mage ignore the body"): the Ender Dragon, or a fight's Mage. */
    static boolean isBoss(AdapterContext ctx, Entity mob) {
        return mob instanceof EnderDragon || mob.getPersistentDataContainer().has(ctx.keys().fightMage);
    }

    /**
     * A HIVE'S BODY LEFT ({@code SummonRemovals.discard}, every cause): its look goes with it. Found by its tag around the
     * body, so nothing is kept here; a body already gone (its chunk unloaded) took its non-persistent look with it.
     */
    static void removed(AdapterContext ctx, SummonStore.Summon s, Entity body) {
        if (body == null || !body.getScoreboardTags().contains(HIVE_TAG)) return;
        removeLook(body.getWorld(), body.getLocation(), s.body());
    }

    private static void removeLook(org.bukkit.World world, Location at, UUID hive) {
        String tag = lookTagOf(hive);
        for (Entity e : world.getNearbyEntities(at, 2, 2, 2)) {
            if (e instanceof BlockDisplay && e.getScoreboardTags().contains(tag) && e.isValid()) e.remove();
        }
    }
}
