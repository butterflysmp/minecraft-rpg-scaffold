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
        private record Due(long at, long seq, Entity on, Runnable run) {}
        private final PriorityQueue<Due> queue = new PriorityQueue<>(Comparator.comparingLong(Due::at).thenComparingLong(Due::seq));
        final List<Entity> scheduledOn = new ArrayList<>();
        private final List<Entity> retired = new ArrayList<>();
        long now;
        long seq;

        @Override public void onEntityLater(Entity entity, Runnable task, long delayTicks) {
            scheduledOn.add(entity);
            if (retired.contains(entity)) return;   // Paper refuses a retired scheduler; PaperScheduler drops the answer
            queue.add(new Due(now + Math.max(1L, delayTicks), seq++, entity, task));
        }

        /** His scheduler retired (PlayerList.remove at his quit): his pending tasks never run, and new ones are refused. */
        void retire(Entity entity) {
            retired.add(entity);
            queue.removeIf(d -> d.on() == entity);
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

    /**
     * N1 (amendment 1, 2026-12-19): ALIVE BUT NOT VALID IS PAID. Only a dead player is unpaid. The stretch is named once
     * by {@code REGEN untracked} and closed once by {@code REGEN tracked}; a later death still writes the idle pair.
     */
    @Test
    void aliveButNotValidIsPaidAndNamedOncePerStretch() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        s.valid = false;               // alive, not valid: the moment nobody has found by reading
        s.mode = GameMode.CREATIVE;
        s.world = "world_the_end";
        double before = stats.current(HIM);
        double pay = oneWindow();
        clock.advance(20);
        assertEquals(before + pay, stats.current(HIM), "N1: paid while alive and not valid");
        double before2 = stats.current(HIM);
        double pay2 = oneWindow();
        clock.advance(20);
        assertEquals(before2 + pay2, stats.current(HIM), "and again: a stretch of two steps");
        s.valid = true;
        clock.advance(20);
        s.dead = true;
        clock.advance(40);
        s.dead = false;
        clock.advance(20);
        assertEquals(List.of(
                "REGEN untracked player=Tester health=20.000 mode=creative world=world_the_end tick=20",
                "REGEN tracked player=Tester untracked_steps=2 tick=60",
                "REGEN idle player=Tester dead=true valid=true health=20.000 mode=creative world=world_the_end tick=80",
                "REGEN resumed player=Tester idle_steps=2 tick=120"), lines());
    }

    /**
     * N2: a step that pays nothing to a hurt, living player says so ONCE per stretch, with the store's numbers; the first
     * paid step after it says so once. A step at full health writes nothing.
     */
    @Test
    void anUnpaidStretchIsNamedOnceAndClosedByTheFirstPaidStep() {
        stats.reconcileHealthRegenModifiers(HIM, java.util.Map.of("test-drain", -1.0));
        double rate = stats.healthRegenValue(HIM);
        assertTrue(rate <= 0, "the control: his rate reads nothing to pay: " + rate);
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        double held = stats.current(HIM);
        clock.advance(60);
        assertEquals(held, stats.current(HIM), "nothing paid");
        stats.reconcileHealthRegenModifiers(HIM, java.util.Map.of());
        double pay = oneWindow();
        clock.advance(20);
        assertEquals(held + pay, stats.current(HIM), "the control: paid once the rate is back");
        assertEquals(List.of(
                RegenLines.unpaid("Tester", true, rate, held, 100.0, true, 20),
                "REGEN paid player=Tester unpaid_steps=3 tick=80"), lines());
        assertEquals(String.format(java.util.Locale.ROOT,
                "REGEN unpaid player=Tester tracks=true rate=%.3f current=40.000 max=100.000 saturated=true tick=20", rate),
                lines().getFirst(), "word for word");
    }

    /**
     * Amendment 3, N4: an unpaid stretch that ends by ANOTHER route (a potion, a respawn's refill) is closed by the first
     * full-health step with {@code REGEN full}, so the NEXT unpaid stretch writes its own line instead of being
     * swallowed by one that never closed.
     */
    @Test
    void aFullHealthStepClosesAnOpenUnpaidStretchSoTheNextOneIsNamed() {
        stats.reconcileHealthRegenModifiers(HIM, java.util.Map.of("test-drain", -1.0));
        double rate = stats.healthRegenValue(HIM);
        assertTrue(rate <= 0, "the control: nothing to pay: " + rate);
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(40);                              // unpaid at 20 and 40
        stats.setCurrent(HIM, 100.0, HIM, true);        // topped up by another route
        clock.advance(20);                              // full at 60: closes the stretch
        stats.setCurrent(HIM, 40.0, HIM, true);         // hurt again, rate still nothing
        clock.advance(40);                              // unpaid at 80 and 100: a NEW stretch, named
        assertEquals(List.of(
                RegenLines.unpaid("Tester", true, rate, 40.0, 100.0, true, 20),
                "REGEN full player=Tester unpaid_steps=2 tick=60",
                RegenLines.unpaid("Tester", true, rate, 40.0, 100.0, true, 80)), lines());
        assertEquals(40.0, stats.current(HIM), "who is paid is unchanged: nothing paid at rate 0");
    }

    /**
     * Amendment 3, N5: a tracked store at ZERO while vanilla still reads him alive (the one-step gap before our queued
     * setHealth(0) lands) is not "hurt and unpaid": no line, no pay. A later ordinary unpaid step still writes its line.
     */
    @Test
    void aStoreAtZeroOpensNoUnpaidStretch() {
        stats.reconcileHealthRegenModifiers(HIM, java.util.Map.of("test-drain", -1.0));
        double rate = stats.healthRegenValue(HIM);
        stats.setCurrent(HIM, 0.0, HIM, true);
        assertEquals(0.0, stats.current(HIM), "the control: the store reads zero");
        State s = new State();                          // isDead() false: vanilla has not caught up
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(40);
        assertEquals(List.of(), lines(), "no line at zero");
        assertEquals(0.0, stats.current(HIM), "no pay at zero");
        stats.setCurrent(HIM, 40.0, HIM, true);
        clock.advance(20);
        assertEquals(List.of(RegenLines.unpaid("Tester", true, rate, 40.0, 100.0, true, 60)), lines(),
                "a later ordinary unpaid step is still named");
    }

    /** N2: when the store does not track him, the unpaid line reads NO store value (current and max throw). */
    @Test
    void anUntrackedStoreIsUnpaidWithZerosAndNoThrow() {
        stats.clear(HIM);
        assertTrue(!stats.tracks(HIM), "the control: not tracked");
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(40);
        assertEquals(List.of("REGEN unpaid player=Tester tracks=false rate=0.000 current=0.000 max=0.000 saturated=true"
                + " tick=20"), lines(), "once, and the loop did not throw");
        assertEquals(1, clock.pending(), "still armed");
    }

    /** N2: a step at full health is not unpaid and writes nothing. */
    @Test
    void aStepAtFullHealthWritesNothing() {
        stats.setCurrent(HIM, 100.0, HIM, true);
        assertEquals(stats.max(HIM), stats.current(HIM), "the control: full");
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(100);
        assertEquals(List.of(), lines());
    }

    /** D (log volume): an ordinary join, hurt or full, writes nothing; an ordinary death writes exactly two lines. */
    @Test
    void anOrdinaryJoinWritesNothingAndAnOrdinaryDeathWritesTwoLines() {
        State s = new State();
        regen.onJoin(player(HIM, "Tester", s));
        clock.advance(200);
        assertEquals(0, lines().size(), "an ordinary join: no line");
        s.dead = true;
        s.valid = false;
        s.health = 0.0;
        clock.advance(100);
        s.dead = false;
        s.valid = true;
        s.health = 20.0;
        stats.register(HIM, 100.0, true);   // PlayerHealthSystem.onRespawn: re-registered full
        regen.onRespawn(player(HIM, "Tester", s));   // N3 replaces the loop: the stretch must survive the replacement
        clock.advance(200);
        assertEquals(List.of(
                "REGEN idle player=Tester dead=true valid=false health=0.000 mode=survival world=world tick=220",
                "REGEN resumed player=Tester idle_steps=5 tick=320"), lines(), "one death: exactly one pair");
    }

    /** Steps the store makes over {@code ticks}, in windows of one period, as a count of paid windows. */
    private int paidWindowsOver(int periods) {
        int paid = 0;
        for (int i = 0; i < periods; i++) {
            double before = stats.current(HIM);
            double pay = oneWindow();
            clock.advance(HealthRegenSystem.REGEN_PERIOD_TICKS);
            double moved = stats.current(HIM) - before;
            if (moved == pay) paid++;
            else if (moved != 0.0) throw new AssertionError("moved " + moved + " in one period, one window is " + pay);
        }
        return paid;
    }

    /**
     * N3 and B: A REJOIN AFTER A SKIPPED QUIT. His quit handler threw above {@code healthRegen.onQuit}, so the old
     * handle is left in the map reading running, and his old scheduler is retired, so its step never comes. The rejoin
     * must still start exactly one loop.
     */
    @Test
    void aRejoinAfterASkippedQuitStartsExactlyOneLoop() {
        State first = new State();
        Player old = player(HIM, "Tester", first);
        regen.onJoin(old);
        clock.advance(25);
        first.online = false;
        clock.retire(old);            // PlayerList.remove retires his scheduler; onQuit never ran
        assertEquals(1, regen.running(), "the control: the stale handle is still in the map");

        State second = new State();
        regen.onJoin(player(HIM, "Tester", second));
        assertEquals(1, regen.running());
        assertEquals(5, paidWindowsOver(5), "exactly one loop pays, every period");
        assertEquals(1, clock.pending());
    }

    /** N3 and B: join, two respawns while alive, a join again: each replaces, and exactly one loop pays each period. */
    @Test
    void joinsAndRespawnsInAnyOrderLeaveExactlyOneLoop() {
        State s = new State();
        Player p = player(HIM, "Tester", s);
        regen.onJoin(p);
        clock.advance(7);
        regen.onRespawn(p);
        clock.advance(3);
        regen.onRespawn(p);
        regen.onJoin(p);
        regen.onJoin(p);
        assertEquals(1, regen.running());
        assertEquals(6, paidWindowsOver(6), "one window per period: never two loops");
        // A quit then removes it, and nothing pays afterwards.
        regen.onQuit(HIM);
        s.online = false;
        assertEquals(0, regen.running());
        assertEquals(0, paidWindowsOver(3));
    }

    /**
     * D: onQuit cancels the loop and removes the handle at once; a rejoin starts exactly ONE loop, which pays exactly
     * one window per period. The rejoin lands BEFORE the old loop's pending step, the ordering that would let a stale
     * handle refuse the new loop. Since amendment 1 (N3) each of the three starts at tick 25 REPLACES the one before, so
     * the surviving loop is the last one and its first step is at 45, as before: all three start on the same tick.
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
