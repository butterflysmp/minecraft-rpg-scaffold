package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.AngerLedger;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Player;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AN ABILITY HIT'S ANGER, the real component (the seat's P1 to P3 and P6, 2026-11-30). The mob, its brain memory and its
 * PDC are {@link Proxy} stand-ins that keep what is written; the scheduler keeps its tasks so a row runs one when it
 * chooses. The trace is ON and captured, so every row also reads its ANGER line.
 */
class AbilityAngerTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    /** A mob whose ANGRY_AT and PDC are plain maps. */
    private static final class FakeMob {
        final UUID id = UUID.randomUUID();
        final Map<MemoryKey<?>, Object> memory = new HashMap<>();
        final Map<NamespacedKey, Object> pdc = new HashMap<>();
        final Mob mob;

        FakeMob(Class<? extends Mob> type) {
            PersistentDataContainer container = (PersistentDataContainer) Proxy.newProxyInstance(
                    PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "set" -> { pdc.put((NamespacedKey) a[0], a[2]); yield null; }
                        case "get" -> pdc.get((NamespacedKey) a[0]);
                        case "remove" -> { pdc.remove((NamespacedKey) a[0]); yield null; }
                        case "has" -> pdc.containsKey((NamespacedKey) a[0]);
                        default -> null;
                    });
            mob = (Mob) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> id;
                case "isValid" -> true;
                case "getMemory" -> memory.get(a[0]);
                case "setMemory" -> { if (a[1] == null) memory.remove(a[0]); else memory.put((MemoryKey<?>) a[0], a[1]); yield null; }
                case "getPersistentDataContainer" -> container;
                case "getType" -> type == PiglinBrute.class ? org.bukkit.entity.EntityType.PIGLIN_BRUTE : org.bukkit.entity.EntityType.PIGLIN;
                case "equals" -> p == a[0];
                case "hashCode" -> System.identityHashCode(p);
                default -> m.getReturnType() == boolean.class ? false : null;
            });
        }
    }

    /** Keeps each later task and its delay; nothing runs until a row runs it. */
    private static final class FakeScheduler implements Scheduler {
        final List<Runnable> tasks = new ArrayList<>();
        final List<Long> delays = new ArrayList<>();
        @Override public void onEntity(Entity e, Runnable t) { t.run(); }
        @Override public void onEntityLater(Entity e, Runnable t, long d) { tasks.add(t); delays.add(d); }
        @Override public void onRegion(Location l, Runnable t) { t.run(); }
        @Override public void onRegionLater(Location l, Runnable t, long d) { tasks.add(t); delays.add(d); }
        @Override public void onGlobal(Runnable t) { t.run(); }
        @Override public void onGlobalLater(Runnable t, long d) { tasks.add(t); delays.add(d); }
        @Override public void async(Runnable t) { t.run(); }
    }

    private final List<String> lines = new ArrayList<>();
    private final FakeScheduler scheduler = new FakeScheduler();
    private int tick = 1000;
    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));

    private AbilityAnger anger() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return new AbilityAnger(scheduler, keys, log, () -> true, () -> tick);
    }

    private static Player player(UUID id) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> id.equals(HIM) ? "Ben" : "Other";
                    default -> null;
                });
    }

    @Test
    void p1_aHitWritesAngryAtHim_marksTheMob_andSchedulesTheClearAtVanillasLength() {
        AbilityAnger a = anger();
        FakeMob m = new FakeMob(Piglin.class);
        a.record(m.mob, player(HIM));
        assertEquals(HIM, m.memory.get(MemoryKey.ANGRY_AT));
        assertEquals(HIM.toString(), m.pdc.get(keys.angerMark), "the crash-path marker");
        assertEquals(List.of((long) AngerLedger.VANILLA_ANGER_DURATION_TICKS), scheduler.delays);
        assertEquals("ANGER set mob=" + m.id + " kind=piglin player=Ben until=1600", lines.get(0));
    }

    @Test
    void p2_atTheEnd_itIsClearedIfItStillNamesHim() {
        AbilityAnger a = anger();
        FakeMob m = new FakeMob(PiglinBrute.class);
        a.record(m.mob, player(HIM));
        tick = 1600;
        scheduler.tasks.get(0).run();
        assertNull(m.memory.get(MemoryKey.ANGRY_AT), "cleared");
        assertFalse(m.pdc.containsKey(keys.angerMark), "the marker goes with it");
        assertTrue(lines.get(1).startsWith("ANGER clear mob=" + m.id + " player=" + HIM + " reason=expired"), lines.get(1));
    }

    @Test
    void p2_aNewHitRestarts_andTheOldClearDoesNothing() {
        AbilityAnger a = anger();
        FakeMob m = new FakeMob(Piglin.class);
        a.record(m.mob, player(HIM));
        tick = 1300;
        a.record(m.mob, player(HIM));
        scheduler.tasks.get(0).run();   // the first hit's clear, due at 1600
        assertEquals(HIM, m.memory.get(MemoryKey.ANGRY_AT), "replaced, not stacked: the stale clear does nothing");
        scheduler.tasks.get(1).run();   // the second's, due at 1900
        assertNull(m.memory.get(MemoryKey.ANGRY_AT));
        assertEquals(1, lines.stream().filter(l -> l.startsWith("ANGER clear")).count());
    }

    @Test
    void p2_rewrittenMeanwhile_itIsLeftAlone() {
        AbilityAnger a = anger();
        FakeMob m = new FakeMob(Piglin.class);
        a.record(m.mob, player(HIM));
        m.memory.put(MemoryKey.ANGRY_AT, OTHER);   // another player's melee hit (vanilla) rewrote it
        scheduler.tasks.get(0).run();
        assertEquals(OTHER, m.memory.get(MemoryKey.ANGRY_AT), "left alone");
        assertTrue(lines.get(1).contains("reason=replaced-by-other"), lines.get(1));
    }

    @Test
    void p3_unloadAppliesTheClearNow_deathDropsIt_disableAppliesEvery() {
        AbilityAnger a = anger();
        FakeMob unloading = new FakeMob(Piglin.class);
        FakeMob dying = new FakeMob(Piglin.class);
        FakeMob atStop = new FakeMob(PiglinBrute.class);
        a.record(unloading.mob, player(HIM));
        a.record(dying.mob, player(HIM));
        a.record(atStop.mob, player(HIM));
        a.onRemoved(unloading.mob, true, false);
        assertNull(unloading.memory.get(MemoryKey.ANGRY_AT), "unload: cleared before it can be saved");
        a.onRemoved(dying.mob, false, true);
        assertEquals(1, a.ledger().size(), "death: dropped");
        a.onDisable(id -> id.equals(atStop.id) ? atStop.mob : null);
        assertNull(atStop.memory.get(MemoryKey.ANGRY_AT), "disable: cleared");
        assertEquals(0, a.ledger().size());
        assertTrue(lines.stream().anyMatch(l -> l.contains("reason=unload")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("reason=died")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("reason=disable")));
        scheduler.tasks.forEach(Runnable::run);   // the three scheduled clears come due later: each finds nothing
        assertEquals(3, lines.stream().filter(l -> l.startsWith("ANGER clear")).count(), "no second clear line");
        // Mutation: onRemoved ignores `unloading` (drops without clearing) -> the unload row reddens.
    }

    @Test
    void p3_theCrashPath_aMobLoadedMarkedWithNoPendingClearIsCleared() {
        AbilityAnger a = anger();
        FakeMob m = new FakeMob(Piglin.class);
        m.memory.put(MemoryKey.ANGRY_AT, HIM);
        m.pdc.put(keys.angerMark, HIM.toString());   // as an autosave left it before a crash
        a.onLoaded(m.mob);
        assertNull(m.memory.get(MemoryKey.ANGRY_AT));
        assertFalse(m.pdc.containsKey(keys.angerMark));
        assertTrue(lines.get(0).contains("reason=load"), lines.get(0));
        FakeMob plain = new FakeMob(Piglin.class);
        plain.memory.put(MemoryKey.ANGRY_AT, HIM);   // vanilla's own anger: no marker
        a.onLoaded(plain.mob);
        assertEquals(HIM, plain.memory.get(MemoryKey.ANGRY_AT), "control: vanilla's anger is never touched");
    }
}
