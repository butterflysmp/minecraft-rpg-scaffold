package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * R5 and E (Ben's regeneration bug, 2026-12-19): {@code EntityTaskTarget.stoppedInactive} writes ONE
 * {@code LOOP stopped} line for an ONLINE player and nothing for a mob or a player who is gone, and the loop it reports
 * on stops exactly as it did before: at the same step, {@code onStop} once, nothing left armed. Driven through the REAL
 * {@code RepeatingTask} on the REAL {@code EntityTaskTarget}, over stand-in entities and a clock standing in for the
 * entity scheduler.
 */
class EntityTaskTargetStoppedTest {

    /** The stand-in's answers, flipped by a row. */
    static final class State {
        boolean dead;
        boolean valid = true;
        boolean online = true;
        double health = 20.0;
    }

    private static Object answer(Object proxy, String name, Object[] args, State s, String entityName, UUID id) {
        return switch (name) {
            case "isDead" -> s.dead;
            case "isValid" -> s.valid;
            case "isOnline" -> s.online;
            case "getHealth" -> s.health;
            case "getGameMode" -> GameMode.ADVENTURE;
            case "getWorld" -> Proxy.newProxyInstance(EntityTaskTargetStoppedTest.class.getClassLoader(),
                    new Class<?>[]{World.class}, (p, m, a) -> switch (m.getName()) {
                        case "getName" -> "world_nether";
                        default -> throw new UnsupportedOperationException("World." + m.getName());
                    });
            case "getName" -> entityName;
            case "getUniqueId" -> id;
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == (args == null ? null : args[0]);
            case "toString" -> entityName;
            default -> throw new UnsupportedOperationException(name);
        };
    }

    private static Player player(State s) {
        UUID id = new UUID(0, 0x51);
        return (Player) Proxy.newProxyInstance(EntityTaskTargetStoppedTest.class.getClassLoader(),
                new Class<?>[]{Player.class}, (proxy, m, args) -> answer(proxy, m.getName(), args, s, "Tester", id));
    }

    private static Zombie zombie(State s) {
        UUID id = new UUID(0, 0x52);
        return (Zombie) Proxy.newProxyInstance(EntityTaskTargetStoppedTest.class.getClassLoader(),
                new Class<?>[]{Zombie.class}, (proxy, m, args) -> answer(proxy, m.getName(), args, s, "Zombie", id));
    }

    /** The entity scheduler as a CLOCK. */
    static final class Clock implements Scheduler {
        private record Due(long at, long seq, Runnable run) {}
        private final PriorityQueue<Due> queue = new PriorityQueue<>(Comparator.comparingLong(Due::at).thenComparingLong(Due::seq));
        long now;
        long seq;

        @Override public void onEntityLater(Entity entity, Runnable task, long delayTicks) {
            queue.add(new Due(now + Math.max(1L, delayTicks), seq++, task));
        }
        void advance(int ticks) {
            long to = now + ticks;
            while (!queue.isEmpty() && queue.peek().at() <= to) {
                Due d = queue.poll();
                now = d.at();
                d.run().run();
            }
            now = to;
        }
        int pending() { return queue.size(); }

        @Override public void onEntity(Entity entity, Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onRegion(Location location, Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onRegionLater(Location location, Runnable task, long delayTicks) { throw new UnsupportedOperationException(); }
        @Override public void onGlobal(Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onGlobalLater(Runnable task, long delayTicks) { throw new UnsupportedOperationException(); }
        @Override public void async(Runnable task) { throw new UnsupportedOperationException(); }
    }

    private final List<LogRecord> records = new ArrayList<>();
    private Logger log;
    private Clock clock;

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("EntityTaskTargetStoppedTest." + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.ALL);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        clock = new Clock();
    }

    /** Runs a 10-tick loop on {@code entity} until {@code kill} makes it inactive; returns [body runs, onStop runs]. */
    private int[] runUntilInactive(LivingEntity entity, Runnable kill) {
        int[] counts = {0, 0};
        TaskHandle task = RepeatingTask.start(new EntityTaskTarget(entity, clock, log, () -> clock.now), 10, "stats-bar",
                () -> { counts[0]++; return true; }, () -> counts[1]++);
        clock.advance(20);
        kill.run();
        clock.advance(50);
        assertFalse(task.isRunning());
        assertEquals(0, clock.pending(), "nothing armed: stopped for good");
        return counts;
    }

    /** E: a mob's loop stops exactly as before (two bodies, then stopped at the third step) and NOTHING is logged. */
    @Test
    void aMobsLoopStopsAsBeforeAndLogsNothing() {
        State s = new State();
        int[] counts = runUntilInactive(zombie(s), () -> s.dead = true);
        assertEquals(2, counts[0], "the body ran at 10 and 20, not at 30");
        assertEquals(1, counts[1], "onStop once");
        assertEquals(List.of(), records.stream().map(LogRecord::getMessage).toList(), "a mob writes nothing");
    }

    /** R5: an ONLINE player's loop stops the same way and writes ONE line, word for word. */
    @Test
    void anOnlinePlayersLoopStopsTheSameWayAndWritesOneLine() {
        State s = new State();
        int[] counts = runUntilInactive(player(s), () -> { s.dead = true; s.valid = false; s.health = 0.0; });
        assertEquals(2, counts[0], "the same stop as the mob's");
        assertEquals(1, counts[1]);
        assertEquals(List.of("LOOP stopped name=stats-bar player=Tester dead=true valid=false health=0.000"
                + " mode=adventure world=world_nether tick=30"), records.stream().map(LogRecord::getMessage).toList());
        assertEquals(Level.INFO, records.getFirst().getLevel());
    }

    /** A player no longer online (his quit) writes nothing: the line is only for a loop that ended while he played. */
    @Test
    void aPlayerWhoIsGoneWritesNothing() {
        State s = new State();
        int[] counts = runUntilInactive(player(s), () -> { s.online = false; s.valid = false; });
        assertEquals(1, counts[1]);
        assertEquals(List.of(), records.stream().map(LogRecord::getMessage).toList());
    }

    /** The line's text, built from plain values: a not-valid moment that is not a death. */
    @Test
    void theLineWordForWord() {
        assertEquals("LOOP stopped name=nameplates player=Tester dead=false valid=false health=17.500 mode=survival"
                        + " world=world tick=123456",
                EntityTaskTarget.stoppedLine("nameplates", "Tester", false, false, 17.5, "survival", "world", 123456L));
    }
}
