package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ben's regeneration bug, 2026-12-19 ("players don't regenerate health at all"; the loop stops and never restarts).
 * The REAL {@link HealthRegenSystem}, its REAL target ({@code OnlinePlayerTaskTarget}) and the REAL {@code RepeatingTask},
 * driven by a clock standing in for his entity scheduler, over a stand-in {@link Player} whose dead, valid and online
 * answers the row flips, and a real {@link CombatantStats}.
 *
 * <p>C: the loop steps through a death and a respawn and pays again WITHOUT {@code onRespawn}. D: {@code onQuit}
 * cancels and removes the handle, and a rejoin starts exactly one loop. R3: a dead step pays nothing. R4: the two
 * {@code REGEN} lines, each once per stretch.
 */
class HealthRegenSystemTest {

    private static final UUID HIM = new UUID(0, 0x7e);

    /** The stand-in's answers, flipped by a row. */
    static final class State {
        boolean dead;
        boolean valid = true;
        boolean online = true;
        double health = 20.0;
        float saturation = 5.0f;
        GameMode mode = GameMode.SURVIVAL;
        String world = "world";
    }

    /** A {@link Player} whose only live answers are the ones the regeneration loop and its target read. */
    static Player player(UUID id, String name, State s) {
        World world = (World) Proxy.newProxyInstance(HealthRegenSystemTest.class.getClassLoader(), new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> s.world;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == (args == null ? null : args[0]);
                    case "toString" -> "World(" + s.world + ")";
                    default -> throw new UnsupportedOperationException("World." + method.getName());
                });
        return (Player) Proxy.newProxyInstance(HealthRegenSystemTest.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isDead" -> s.dead;
                    case "isValid" -> s.valid;
                    case "isOnline" -> s.online;
                    case "getHealth" -> s.health;
                    case "getSaturation" -> s.saturation;
                    case "getGameMode" -> s.mode;
                    case "getWorld" -> world;
                    case "getName" -> name;
                    case "getUniqueId" -> id;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == (args == null ? null : args[0]);
                    case "toString" -> "Player(" + name + ")";
                    default -> throw new UnsupportedOperationException("Player." + method.getName());
                });
    }

    /** His entity scheduler as a CLOCK: a task lands {@code delay} ticks ahead and fires only when the clock passes it. */
    static final class Clock implements Scheduler {
        private record Due(long at, long seq, Runnable run) {}
        private final PriorityQueue<Due> queue = new PriorityQueue<>(Comparator.comparingLong(Due::at).thenComparingLong(Due::seq));
        final List<Entity> scheduledOn = new ArrayList<>();
        long now;
        long seq;

        @Override public void onEntityLater(Entity entity, Runnable task, long delayTicks) {
            scheduledOn.add(entity);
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
    private Clock clock;
    private CombatantStats stats;
    private HealthRegenSystem regen;

    @BeforeEach
    void setUp() {
        Logger log = Logger.getLogger("HealthRegenSystemTest." + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.ALL);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { records.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        clock = new Clock();
        stats = new CombatantStats();
        regen = new HealthRegenSystem(clock, stats, log, () -> clock.now);
        stats.register(HIM, 100.0, true);
        stats.setCurrent(HIM, 40.0, HIM, true);
    }

    private List<String> lines() {
        return records.stream().map(LogRecord::getMessage).toList();
    }

    /** One window's pay at the current store values, saturated: computed by core, never predicted here. */
    private double oneWindow() {
        return HealthRegen.healAmount(stats.healthRegenValue(HIM), true, HealthRegenSystem.REGEN_PERIOD_TICKS,
                stats.current(HIM), stats.max(HIM));
    }

    /**
     * C: through a death and a respawn the loop keeps stepping, pays nothing while he is dead, and pays again after the
     * respawn WITHOUT onRespawn being called. The control: it pays before the death.
     */
    @Test
    void theLoopStepsThroughADeathAndPaysAgainAfterTheRespawnWithoutOnRespawn() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));

        double before = stats.current(HIM);
        double pay = oneWindow();
        assertTrue(pay > 0, "the control: a wounded, saturated player is owed a heal: " + pay);
        clock.advance(20);
        assertEquals(before + pay, stats.current(HIM), "the control: paid before the death");

        // He dies: the death screen is dead=true, valid=false (CraftEntity.isValid needs isAlive).
        s.dead = true;
        s.valid = false;
        s.health = 0.0;
        double atDeath = stats.current(HIM);
        clock.advance(60);
        assertEquals(atDeath, stats.current(HIM), "R3: nothing paid while he is dead");
        assertEquals(1, clock.pending(), "the loop is still armed through the death screen");
        assertEquals(1, regen.running(), "and its handle is still live");

        // He respawns. NO onRespawn call: the loop must carry on by itself.
        s.dead = false;
        s.valid = true;
        s.health = 20.0;
        double resumedPay = oneWindow();
        assertTrue(resumedPay > 0);
        clock.advance(20);
        assertEquals(atDeath + resumedPay, stats.current(HIM), "paid again after the respawn, without onRespawn");
        assertEquals(1, clock.pending());
    }

    /** R4: a death writes ONE idle line at its first skipped step and ONE resumed line after it, word for word. */
    @Test
    void aDeathWritesOneIdleLineAndOneResumedLine() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(20);
        assertEquals(List.of(), lines(), "a paying step writes nothing");

        s.dead = true;
        s.valid = false;
        s.health = 0.0;
        clock.advance(60);   // three skipped steps, at ticks 40, 60 and 80
        assertEquals(List.of("REGEN idle player=Tester dead=true valid=false health=0.000 mode=survival world=world tick=40"),
                lines(), "one idle line, at the FIRST skipped step only");

        s.dead = false;
        s.valid = true;
        s.health = 20.0;
        clock.advance(40);   // steps at 100 and 120
        assertEquals(List.of(
                "REGEN idle player=Tester dead=true valid=false health=0.000 mode=survival world=world tick=40",
                "REGEN resumed player=Tester idle_steps=3 tick=100"), lines(), "one resumed line, at the first step after");
        assertTrue(records.stream().allMatch(r -> r.getLevel() == Level.INFO), "logged at INFO, always");
    }

    /** R4: a second stretch writes a second pair; an idle line names a not-valid moment that is not a death. */
    @Test
    void aSecondStretchWritesASecondPairAndNamesANotValidMoment() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        s.valid = false;               // alive, not valid: the moment nobody has found by reading
        s.mode = GameMode.CREATIVE;
        s.world = "world_the_end";
        double held = stats.current(HIM);
        clock.advance(20);
        assertEquals(held, stats.current(HIM), "R3: nothing paid while he is not valid");
        s.valid = true;
        clock.advance(20);
        s.dead = true;
        clock.advance(40);
        s.dead = false;
        clock.advance(20);
        assertEquals(List.of(
                "REGEN idle player=Tester dead=false valid=false health=20.000 mode=creative world=world_the_end tick=20",
                "REGEN resumed player=Tester idle_steps=1 tick=40",
                "REGEN idle player=Tester dead=true valid=true health=20.000 mode=creative world=world_the_end tick=60",
                "REGEN resumed player=Tester idle_steps=2 tick=100"), lines());
    }

    /**
     * D: onQuit cancels the loop and removes the handle at once; a rejoin starts exactly ONE loop, which pays exactly
     * one window per period. The rejoin lands BEFORE the old loop's pending step, the ordering that would let a stale
     * handle refuse the new loop.
     */
    @Test
    void onQuitCancelsAndRemovesAndARejoinStartsExactlyOneLoop() {
        State first = new State();
        regen.onJoin(player(HIM, "Tester", first));
        clock.advance(20);
        assertEquals(1, regen.running());

        clock.advance(5);
        regen.onQuit(HIM);
        first.online = false;
        assertEquals(0, regen.running(), "the handle is removed at the quit");

        State second = new State();
        Player rejoined = player(HIM, "Tester", second);
        regen.onJoin(rejoined);
        regen.onJoin(rejoined);       // a second start for one player must not stack a second loop
        regen.onRespawn(rejoined);    // nor a respawn while it runs
        assertEquals(1, regen.running());

        // The old loop's step lands at 40 and must do nothing; the new loop's first step lands at 45.
        double before = stats.current(HIM);
        double pay = oneWindow();
        clock.advance(15);
        assertEquals(before, stats.current(HIM), "the cancelled loop paid nothing at its pending step");
        clock.advance(5);
        assertEquals(before + pay, stats.current(HIM), "exactly ONE window: one loop, not two");
        assertEquals(1, clock.pending(), "one loop armed");
        assertEquals(1, regen.running(), "and its handle kept");
    }

    /** After a quit nothing is armed: no loop runs after he quits. */
    @Test
    void afterAQuitNoLoopRuns() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(20);
        regen.onQuit(HIM);
        s.online = false;
        double held = stats.current(HIM);
        clock.advance(200);
        assertEquals(held, stats.current(HIM));
        assertEquals(0, clock.pending(), "nothing armed after the quit");
        assertEquals(0, regen.running());
    }

    /** The loop is scheduled on HIS entity scheduler, every 20 ticks. */
    @Test
    void theLoopIsOnHisEntitySchedulerEveryTwentyTicks() {
        State s = new State();
        Player p = player(HIM, "Tester", s);
        regen.onJoin(p);
        clock.advance(60);
        assertEquals(4, clock.scheduledOn.size(), "armed at join and re-armed at 20, 40 and 60");
        assertTrue(clock.scheduledOn.stream().allMatch(e -> e == p), "every arm on his own scheduler");
        assertEquals(20, HealthRegenSystem.REGEN_PERIOD_TICKS);
    }
}
