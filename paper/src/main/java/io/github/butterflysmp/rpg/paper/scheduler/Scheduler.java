package io.github.butterflysmp.rpg.paper.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * The ONLY way anything in this project schedules work.
 *
 * Why this exists:
 *  1. PacketEvents listeners run on Netty I/O threads. Anything touching the
 *     Bukkit API must be bounced back onto the owning thread. This is the bounce.
 *  2. Folia executes regions on separate threads. Code written against these
 *     methods migrates to Folia unchanged; code written against BukkitRunnable
 *     does not.
 *
 * DO NOT use BukkitRunnable, Bukkit.getScheduler().runTask, or plain
 * synchronized blocks anywhere in this codebase.
 */
public interface Scheduler {

    /** Run on the thread that owns this entity. Use for anything entity-scoped. */
    void onEntity(Entity entity, Runnable task);

    /**
     * Run on the thread that owns this entity, {@code delayTicks} from now. The entity
     * counterpart of onRegionLater; a repeating entity task re-arms through this each tick.
     * If the entity is gone before the delay elapses, the task simply never runs.
     */
    void onEntityLater(Entity entity, Runnable task, long delayTicks);

    /**
     * {@link #onEntityLater} with a RETIRED callback (the seat's P-A2, 2026-12-20, for Purify's heal chain): when the
     * entity is removed before the delay ends, {@code retired} runs instead of {@code task}. Returns {@code false} when
     * the entity is already gone, and then NEITHER runs: the caller cleans up itself. The entity's own scheduler follows
     * it across worlds, so the task runs wherever the entity then is.
     *
     * <p>The default, for a test scheduler, defers to the three-argument form and never retires.
     */
    default boolean onEntityLater(Entity entity, Runnable task, Runnable retired, long delayTicks) {
        onEntityLater(entity, task, delayTicks);
        return true;
    }

    /** Run on the thread that owns this location's region. Use for block/world edits. */
    void onRegion(Location location, Runnable task);

    void onRegionLater(Location location, Runnable task, long delayTicks);

    /**
     * Whether the thread running NOW may touch chunk column ({@code chunkX}, {@code chunkZ}) of {@code world}: when it
     * may, work there can run inline instead of hopping (INSTANT BEAMS, 2026-12-20: the ray walk's
     * {@code PaperCombatWorld.continueAt}). On Paper the server's main thread owns every column; on Folia only that
     * column's region thread does.
     *
     * <p>The default is {@code false}, the safe answer: "not owned" only ever costs a hop, as every hop did before this
     * existed. {@link PaperScheduler} answers it for real; {@link InlineScheduler} and the test schedulers keep the
     * default.
     */
    default boolean ownsChunk(org.bukkit.World world, int chunkX, int chunkZ) {
        return false;
    }

    /** Global state not tied to a region: scoreboards, plugin-wide counters. */
    void onGlobal(Runnable task);

    /**
     * Global work {@code delayTicks} from now: a world's unload and its folder's delete, tried again later when a player
     * is still in it or a file is still held (the fight's worlds, step F8b). Not tied to a region, because the world
     * being unloaded has none to own it.
     */
    void onGlobalLater(Runnable task, long delayTicks);

    /** Off-thread work: database, HTTP. Never touch the Bukkit API from here. */
    void async(Runnable task);
}
