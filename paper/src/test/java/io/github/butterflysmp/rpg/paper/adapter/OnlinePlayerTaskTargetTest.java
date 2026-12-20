package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R1 (Ben's regeneration bug, 2026-12-19): {@code OnlinePlayerTaskTarget} is active while he is ONLINE, whatever his
 * dead and valid answers, schedules on his own entity scheduler, and reports a crashed loop with
 * {@code ProfileAutosave}'s text.
 */
class OnlinePlayerTaskTargetTest {

    private static final UUID ID = new UUID(0, 0x61);

    private static final class State {
        boolean dead;
        boolean valid = true;
        boolean online = true;
    }

    private static Player player(State s) {
        return (Player) Proxy.newProxyInstance(OnlinePlayerTaskTargetTest.class.getClassLoader(),
                new Class<?>[]{Player.class}, (proxy, m, args) -> switch (m.getName()) {
                    case "isDead" -> s.dead;
                    case "isValid" -> s.valid;
                    case "isOnline" -> s.online;
                    case "getName" -> "Tester";
                    case "getUniqueId" -> ID;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == (args == null ? null : args[0]);
                    case "toString" -> "Tester";
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    /** A loop on it steps through a death (dead, not valid) and ends only when he goes offline. */
    @Test
    void aLoopRunsThroughADeathAndEndsAtTheQuit() {
        EntityTaskTargetStoppedTest.Clock clock = new EntityTaskTargetStoppedTest.Clock();
        State s = new State();
        Logger log = Logger.getLogger("OnlinePlayerTaskTargetTest.a." + System.nanoTime());
        int[] bodies = {0};
        TaskHandle task = RepeatingTask.start(new OnlinePlayerTaskTarget(player(s), clock, log), 20, "health-regen",
                () -> { bodies[0]++; return true; }, () -> { });
        clock.advance(20);
        s.dead = true;
        s.valid = false;
        clock.advance(40);
        assertEquals(3, bodies[0], "dead and not valid: still active, the body still runs");
        assertTrue(task.isRunning());
        s.dead = false;
        s.valid = true;
        s.online = false;
        clock.advance(20);
        assertEquals(3, bodies[0], "offline: the step stopped it before its body");
        assertFalse(task.isRunning());
        assertEquals(0, clock.pending());
    }

    /** The crashed-loop report: SEVERE, ProfileAutosave's text, the cause attached. */
    @Test
    void aCrashedLoopIsReportedWithProfileAutosavesText() {
        List<LogRecord> records = new ArrayList<>();
        Logger log = Logger.getLogger("OnlinePlayerTaskTargetTest.b." + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        RuntimeException cause = new IllegalStateException("boom");
        new OnlinePlayerTaskTarget(player(new State()), null, log).loopFailed("health-regen", cause);
        assertEquals(1, records.size());
        assertEquals(Level.SEVERE, records.getFirst().getLevel());
        assertEquals("repeating loop 'health-regen' threw and has been STOPPED for Tester (" + ID + ")",
                records.getFirst().getMessage());
        assertSame(cause, records.getFirst().getThrown());
    }
}
