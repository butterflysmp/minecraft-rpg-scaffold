package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Mob;
import org.bukkit.util.Vector;

import java.util.Optional;
import java.util.UUID;

/**
 * A SUMMON'S LEAP, FLOWN (the seat's L3, L6, L7, L8, 2026-12-08): the ONE place a leap launches, called by the goal on
 * its own (L5) and, from PR 4, by the saddle's jump (R9). Core decides ({@link SummonLeap}); this flies it.
 *
 * <p><b>THE FLIGHT, HELD</b> (fork 17 (a)), the Skreel's shape ({@code MobPouncer}): at the launch the velocity is the line
 * x the held speed, plus {@code launch_up} upward; then an EVERY-TICK task on the wolf's ENTITY SCHEDULER
 * ({@link RepeatingTask} on an {@link EntityTaskTarget}) sets the horizontal part again each tick and never writes the
 * vertical. The line is fixed at the launch. It ends at the first of: back on the ground after a run read it off the
 * ground ({@code landed}); its flight ticks elapsed ({@code time}); the body dead, removed or no longer owned
 * ({@code removed}, through the task's one stop path). The first two are core's {@link SummonLeap.Flight} (F1, the
 * seat's ruling 4, 2026-12-08); this holds one per launch and asks it with {@code isOnGround()} each run. The fall stays vanilla (fork 10): unlike the Skreel, its fall distance is never
 * reset. It deals no damage (L6).
 *
 * <p>The flight ticks are the wolf's own {@code GRAVITY} attribute read at the launch, through the Skreel's rule
 * ({@link SummonLeap#flightTicks}); vanilla's 0.08 when it carries none.
 */
final class SummonLeaps {

    private SummonLeaps() {}

    /** One launch along {@code yaw}, covering {@code travel} blocks horizontally. The caller has judged it may launch. */
    static void launch(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Leap leap, Mob body, double yaw,
                       double travel, boolean ridden, long now) {
        UUID id = body.getUniqueId();
        AttributeInstance g = body.getAttribute(Attribute.GRAVITY);
        double gravity = g == null ? SummonLeap.VANILLA_GRAVITY : g.getValue();
        int ticks = SummonLeap.flightTicks(leap, gravity);
        double speed = SummonLeap.heldSpeed(travel, ticks);
        ctx.summons().launched(id, now);
        body.getPathfinder().stopPathfinding();
        body.setRotation((float) yaw, 0f);
        Vec3 from = vec(body.getLocation());
        Vec3 v = SummonLeap.launchVelocity(yaw, speed, leap.launchUp());
        body.setVelocity(new Vector(v.x(), v.y(), v.z()));
        new PaperCombatWorld(body.getWorld(), ctx).present(from, leap.visual());
        ctx.log().info(SummonTrace.leap(summon, from, ridden, yaw, travel, ticks, speed, now));
        SummonLeap.Flight flight = new SummonLeap.Flight(ticks);   // F3: the rule is core's; this holds its state
        SummonLeap.End[] ended = {SummonLeap.End.REMOVED};
        RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, "summon-leap",
                () -> {
                    if (!ctx.summons().owns(id)) return false;   // removed: no longer ours
                    Optional<SummonLeap.End> end = flight.run(body.isOnGround());   // F1: landed only after it left the ground
                    if (end.isPresent()) {
                        ended[0] = end.get();
                        return false;
                    }
                    Vec3 held = SummonLeap.heldVelocity(yaw, speed, body.getVelocity().getY());
                    body.setVelocity(new Vector(held.x(), held.y(), held.z()));
                    return true;
                },
                () -> {
                    ctx.summons().landed(id);
                    Vec3 at = vec(body.getLocation());
                    double travelled = Math.hypot(at.x() - from.x(), at.z() - from.z());
                    ctx.log().info(SummonTrace.leapEnd(summon, at, travelled, ended[0], org.bukkit.Bukkit.getCurrentTick()));
                });
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
