package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.summon.SummonTrain;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * THE BLAZE TRAIN, ON THE SERVER (the seat's brief of 2026-12-22, X4 to X10). Core decides ({@link SummonTrain}); this
 * reads the world and acts, on the BODY's thread: {@link #tick} is called by the ride loop ({@code SummonRides.loop}) every
 * tick of a ridden blaze that has a run, and {@link #end} is the ONE door every end goes through (X9).
 *
 * <p><b>WHO ENDS A RUN (X9), each through {@link #end}:</b> the run's own end ({@code complete}); his dismount, of any kind,
 * and every removal of ours, which ejects him first (R12), so the dismount listener ends it with the dismount's reason
 * ({@code dismount:<reason>}: sneak, death, replace, removed, quit, teleport, mount, bed, other); and the ride loop's
 * stop for any other reason ({@code ride-ended}: the body invalid or dead, a newer ride). The plugin's disable clears the
 * store ({@code SummonStore.removeAll}), so no run outlives it. Nothing else holds a run: no task of its own, and the
 * burst's hold is read from the run each tick ({@link SummonTrain#burstOnHold}), so it ends with it.
 */
final class SummonTrains {

    private SummonTrains() {}

    /**
     * X5 TO X7, ONE TICK OF A RUN on a ridden body. CHARGE: empty (he rides and steers as normal). DASH: the dash's
     * velocity along his full look ({@link SummonTrain#dashVelocity}), which the loop writes through the headroom guard
     * instead of his steering; on its first tick the dash begins (one visual, one line); on every later tick each mob the
     * segment the body moved since the last tick touches is hit once. DONE: the last segment's touches, then {@link #end}
     * with {@code complete}; empty.
     */
    static Optional<Vec3> tick(AdapterContext ctx, SummonStore.Summon summon, Player him, Mob body,
                               SummonDefinition.Train train, SummonTrain.Run run, long now) {
        UUID id = body.getUniqueId();
        Vec3 at = vec(body.getLocation());
        SummonTrain.Phase phase = SummonTrain.phase(run, now);
        if (phase == SummonTrain.Phase.CHARGE) return Optional.empty();
        if (phase == SummonTrain.Phase.DONE) {
            if (run.dashBegun()) touch(ctx, summon, body, train, run, at, now);
            end(ctx, id, "complete", now);
            return Optional.empty();
        }
        if (!run.dashBegun()) {
            new PaperCombatWorld(body.getWorld(), ctx).present(at, train.dashVisual());
            ctx.log().info(SummonTrace.trainDash(summon, at, now));
            ctx.summons().trainMoved(id, run.dashFrom(at));
        } else {
            touch(ctx, summon, body, train, run, at, now);
        }
        Location look = him.getLocation();
        return Optional.of(SummonTrain.dashVelocity(look.getYaw(), look.getPitch(), train.speed()));
    }

    /** X7: the segment from the run's last point to {@code at}: who it touches, each hit once, and the run moved on. */
    private static void touch(AdapterContext ctx, SummonStore.Summon summon, Mob body, SummonDefinition.Train train,
                              SummonTrain.Run run, Vec3 at, long now) {
        Vec3 from = run.last();
        Vec3 middle = from.add(at).scale(0.5);
        double reach = Math.sqrt(from.distanceSquared(at)) / 2 + train.touchRadius();
        List<Combatant> touched = SummonTrain.touched(from, at, train.touchRadius(),
                new PaperCombatWorld(body.getWorld(), ctx).combatantsNear(middle, reach), body.getUniqueId(), run.struck());
        ctx.summons().trainMoved(body.getUniqueId(), run.moved(at, touched.stream().map(Combatant::id).toList()));
        double amount = SummonTrain.damage(summon);
        for (Combatant victim : touched) {
            double sent = SummonBolt.hit(ctx, summon, body.getUniqueId(), victim, amount, summon.enchants().train());
            ctx.log().info(SummonTrace.trainHit(summon, at, victim.id(), amount, sent, now));
        }
    }

    /**
     * X9, THE ONE DOOR: the body's run, if one is running, ends now with {@code cause}: dropped from the store (its clock
     * stands) and one {@code SUMMON train-end} line. Nothing when none is running, so a second caller writes nothing.
     * Returns the run it ended (A2: the dismount reads whether it was dashing), empty when none was running.
     */
    static Optional<SummonTrain.Run> end(AdapterContext ctx, UUID body, String cause, long now) {
        Optional<SummonTrain.Run> run = ctx.summons().trainEnded(body);
        if (run.isEmpty()) return run;
        Optional<SummonStore.Summon> summon = ctx.summons().of(body);
        if (summon.isEmpty()) return run;
        Vec3 at = run.get().last();
        ctx.log().info(SummonTrace.trainEnd(summon.get(), at, cause, run.get().struck().size(), now));
        return run;
    }

    /**
     * A1 (the seat's amendment 1, 2026-12-22), A REMOVAL'S END: the run the store dropped with the body (it forgets every
     * entry of a removed body at once) is taken here, once, and writes one {@code SUMMON train-end} line whose cause is the
     * removal's own token, when it was charging or dashing ({@link SummonTrain#writesOnRemoval}). Called by
     * {@code SummonRemovals.discard} before it ejects him, so the dismount that follows finds no run and writes nothing.
     */
    static void removed(AdapterContext ctx, SummonStore.Summon s, io.github.butterflysmp.rpg.core.summon.SummonRemoval cause,
                        long now) {
        Optional<SummonTrain.Run> run = ctx.summons().takeDroppedTrain(s.body());
        if (!SummonTrain.writesOnRemoval(run, now)) return;
        ctx.log().info(SummonTrace.trainEnd(s, run.get().last(), cause.token(), run.get().struck().size(), now));
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
