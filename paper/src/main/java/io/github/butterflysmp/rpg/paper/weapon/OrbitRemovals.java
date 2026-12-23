package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.OrbitRing;
import io.github.butterflysmp.rpg.core.combat.OrbitRuns;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/**
 * EVERY END OF A RING THAT IS NOT THE ENGINE'S OWN (Inferno, the seat's I9, 2026-12-22): his death, his quit, a world
 * change, the plugin's disable, and the selftest's clear. One path, on {@code PulseRemovals}' pattern, so every cause ends
 * a ring the same four ways: the next tick's pending link is taken out of {@code PendingWork} (so no further tick, and no
 * further damage tick, ever runs), the bodies are removed, his bar is hidden, and the {@code <LABEL> end ... cause=} line
 * is written while {@code /rpg mobtrace} is on. The duration, a caster gone and a newer ring are {@code CastExecutor}'s.
 *
 * <p>A teleport within his world ends nothing: the ring is drawn about where he stands each tick, so it follows him.
 *
 * <p>The bodies are never saved ({@code PaperCombatWorld.spawnOrbitBody}: {@code setPersistent(false)}), so a crash leaves
 * none in any save; {@link #sweepAppeared} is the backstop for a tagged body that appears anyway with no ring to own it.
 */
public final class OrbitRemovals {

    private OrbitRemovals() {}

    /** What an end does, as four acts: the production one is {@link #live}; a unit test records them. */
    public interface Sink {
        void cancel(long pendingHandle);

        void removeBody(UUID body);

        void hideBar(UUID who);

        void line(OrbitRuns.Ended ended, String cause);
    }

    /** End {@code caster}'s ring, if he has one, for {@code cause}. Called on the server thread. True when one ended. */
    public static boolean end(AdapterContext ctx, UUID caster, String cause) {
        return end(ctx.orbitRuns(), caster, cause, live(ctx));
    }

    /** The disable: every ring, cause {@code stop}. */
    public static void endAll(AdapterContext ctx) {
        endAll(ctx.orbitRuns(), live(ctx));
    }

    /** {@link #end(AdapterContext, UUID, String)} over any store and sink. */
    public static boolean end(OrbitRuns runs, UUID caster, String cause, Sink sink) {
        return runs.end(caster).map(ended -> {
            discard(ended, cause, sink);
            return true;
        }).orElse(false);
    }

    /** {@link #endAll(AdapterContext)} over any store and sink. */
    public static void endAll(OrbitRuns runs, Sink sink) {
        for (OrbitRuns.Ended ended : runs.endAll()) discard(ended, "stop", sink);
    }

    private static void discard(OrbitRuns.Ended ended, String cause, Sink sink) {
        if (ended.pendingHandle() >= 0) sink.cancel(ended.pendingHandle());
        for (UUID body : ended.bodies()) sink.removeBody(body);
        sink.hideBar(ended.run().caster());
        sink.line(ended, cause);
    }

    /** The production sink: the work book, the bodies by id wherever they are, the ring's bar, the trace switch. */
    static Sink live(AdapterContext ctx) {
        return new Sink() {
            @Override public void cancel(long pendingHandle) {
                ctx.work().take(pendingHandle);
            }

            @Override public void removeBody(UUID body) {
                Entity e = Bukkit.getEntity(body);
                if (e != null) e.remove();
            }

            @Override public void hideBar(UUID who) {
                ctx.orbitBars().hide(who);
            }

            @Override public void line(OrbitRuns.Ended ended, String cause) {
                if (!ctx.mobTrace().getAsBoolean()) return;
                UUID who = ended.run().caster();
                org.bukkit.entity.Player p = Bukkit.getPlayer(who);
                ctx.log().info(OrbitRing.endLine(ended.run().label(), OrbitRing.nameOr(p == null ? null : p.getName(), who),
                        ended.tick(), cause, Bukkit.getCurrentTick()));
            }
        };
    }

    /**
     * THE SWEEP WHERE A BODY APPEARS, ONE TICK LATER (the orb's, {@code OrbRemovals.sweepAppeared}, READ there: a removal
     * at the add is refused by the server). A body tagged {@code orbitBody} that no live ring owns is removed.
     */
    public static void sweepAppeared(AdapterContext ctx, Entity entity) {
        if (!orphan(ctx, entity)) return;
        ctx.scheduler().onEntityLater(entity, () -> {
            if (orphan(ctx, entity)) entity.remove();
        }, 1);
    }

    private static boolean orphan(AdapterContext ctx, Entity entity) {
        Byte tag = entity.getPersistentDataContainer().get(ctx.keys().orbitBody, PersistentDataType.BYTE);
        return tag != null && !ctx.orbitRuns().ownsBody(entity.getUniqueId());
    }
}
