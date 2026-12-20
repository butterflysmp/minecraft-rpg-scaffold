package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INSTANT BEAMS (2026-12-20): {@code PaperCombatWorld.continueAt}, EXECUTED on the real adapter with a scheduler that
 * answers {@code ownsChunk} as told. Owned: the task runs inline and nothing is registered in {@code PendingWork} or
 * handed to the region scheduler. Not owned: exactly {@code schedule(near, 1, task)}, registered at {@code near}.
 * And the column asked is {@code columnOf} of {@code near}'s x and z, negative coordinates included.
 *
 * <p>What this cannot see: whether {@code PaperScheduler.ownsChunk} really asks {@code Bukkit.isOwnedByCurrentRegion}
 * (no server in a unit test). That one line is READ, not executed.
 */
class PaperContinueAtTest {

    private static final UUID WORLD_ID = UUID.randomUUID();

    /** A World that answers getUID and nothing else: all the adapter's continueAt touches. */
    private static World world() {
        return (World) java.lang.reflect.Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> WORLD_ID;
                    case "hashCode" -> 1;
                    case "equals" -> proxy == args[0];
                    case "toString" -> "world";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class Owning implements Scheduler {
        final java.util.function.BiPredicate<Integer, Integer> owns;
        final List<String> asked = new ArrayList<>();
        final List<Runnable> later = new ArrayList<>();
        final List<Long> delays = new ArrayList<>();

        Owning(java.util.function.BiPredicate<Integer, Integer> owns) {
            this.owns = owns;
        }

        @Override public boolean ownsChunk(World world, int chunkX, int chunkZ) {
            asked.add(chunkX + "," + chunkZ);
            return owns.test(chunkX, chunkZ);
        }
        @Override public void onRegionLater(Location location, Runnable task, long delayTicks) {
            later.add(task);
            delays.add(delayTicks);
        }
        @Override public void onEntity(Entity entity, Runnable task) { throw new AssertionError("onEntity"); }
        @Override public void onEntityLater(Entity entity, Runnable task, long delayTicks) { throw new AssertionError(); }
        @Override public void onRegion(Location location, Runnable task) { throw new AssertionError("onRegion"); }
        @Override public void onGlobal(Runnable task) { throw new AssertionError("onGlobal"); }
        @Override public void onGlobalLater(Runnable task, long delayTicks) { throw new AssertionError(); }
        @Override public void async(Runnable task) { throw new AssertionError("async"); }
    }

    private static AdapterContext ctx(Scheduler scheduler) {
        return new AdapterContext(scheduler, null, null, null, null, null, null, null, 0.0, null, null, null,
                null, null, () -> false, null, null);
    }

    @Test
    void anOwnedColumnRunsTheTaskInlineAndRegistersNothing() {
        var scheduler = new Owning((x, z) -> true);
        var ctx = ctx(scheduler);
        int[] ran = {0};
        new PaperCombatWorld(world(), ctx).continueAt(new Vec3(24, 64, -8), () -> ran[0]++);
        assertEquals(1, ran[0], "ran inline, before continueAt returned");
        assertEquals(List.of("1,-1"), scheduler.asked, "column (1, -1): columnOf 24 and of -8");
        assertTrue(scheduler.later.isEmpty(), "nothing handed to the region scheduler");
        assertEquals(0, ctx.work().size(), "and nothing in PendingWork for a clean to find");
    }

    @Test
    void anUnownedColumnIsScheduledOneTickLaterAtNear() {
        var scheduler = new Owning((x, z) -> x != 2);
        var ctx = ctx(scheduler);
        int[] ran = {0};
        new PaperCombatWorld(world(), ctx).continueAt(new Vec3(40, 64, 0), () -> ran[0]++);
        assertEquals(0, ran[0], "not run now");
        assertEquals(List.of("2,0"), scheduler.asked);
        assertEquals(List.of(1L), scheduler.delays, "one tick, as schedule(near, 1, task)");
        assertEquals(1, ctx.work().size(), "registered in PendingWork, as every schedule is");
        assertEquals(1, ctx.work().cancelNear(WORLD_ID, 40, 64, 0, 0.5), "at near, so a clean there ends it");
        scheduler.later.get(0).run();
        assertEquals(0, ran[0], "a cancelled hand-off does not run");
    }
}
