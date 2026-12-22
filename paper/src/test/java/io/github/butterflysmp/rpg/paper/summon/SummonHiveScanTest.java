package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.entity.Entity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A7 (the seat's Beehive amendment 1, 2026-12-22): A HIVE'S BEES SHARE ONE SCAN, AND USE THE WOLF'S RULE. READ: the wolf's
 * guard scan is {@code owner.getNearbyEntities(72, 72, 72)} (its {@code give_up_range}, {@code SummonGoal} through
 * {@code SummonCandidates.guard}) once per goal tick, every other server tick. Before this, each hive-phase bee searched
 * {@code hive.getNearbyEntities(72, 72, 72)} on each of its own goal ticks: N bees, N searches per two ticks.
 */
class SummonHiveScanTest {

    /** A hive whose search is counted, at the radius asked. */
    private static Entity hive(List<Double> asked) {
        return (Entity) Proxy.newProxyInstance(SummonHiveScanTest.class.getClassLoader(), new Class<?>[] {Entity.class},
                (p, m, a) -> {
                    if (m.getName().equals("getNearbyEntities")) {
                        asked.add((Double) a[0]);
                        return new ArrayList<Entity>();
                    }
                    if (m.getName().equals("equals")) return p == a[0];
                    if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                    throw new UnsupportedOperationException(m.getName());
                });
    }

    /**
     * Eight bees on alternating parities over 100 ticks (each asks every other tick, half on even ticks and half on odd):
     * the hive is searched once per two ticks (50 searches), never once per bee (400), and always at the radius asked.
     */
    @Test
    void a7_eightBeesShareOneSearchPerTwoTicks_atTheWolfsRadius() {
        List<Double> asked = new ArrayList<>();
        Entity hive = hive(asked);
        SummonCandidates.HiveScan scan = new SummonCandidates.HiveScan();
        int calls = 0;
        for (long tick = 1000; tick < 1100; tick++) {
            for (int bee = 0; bee < 8; bee++) {
                if ((tick + bee) % 2 != 0) continue;   // a bee's goal runs every other tick, on its own parity
                scan.near(hive, 72, tick);
                calls++;
            }
        }
        assertEquals(400, calls, "CONTROL: every bee asked on each of its own goal ticks");
        assertEquals(50, scan.scans());
        assertEquals(50, asked.size());
        assertTrue(asked.stream().allMatch(r -> r == 72.0), "the wolf's radius, never wider: " + asked);
    }

    private static List<String> lines(String file) throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon", file),
                StandardCharsets.UTF_8).stream().map(String::trim).toList();
    }

    /**
     * A7 (a): one rule. The wolf's guard is the shared rule over HIS surroundings with no guarded body and no extra
     * reason, so it is exactly what it was; the bee's hive phase is the same rule over its hive's one scan. The bee's goal
     * searches nothing itself.
     */
    @Test
    void a7_theBeeUsesTheWolfsRule_andSearchesNothingItself() throws IOException {
        List<String> c = lines("SummonCandidates.java");
        assertTrue(c.contains("return around(ctx, feeds, body, owner, null, owner.getNearbyEntities(range, range, range), directed, held, l -> false);"));
        List<String> g = lines("SummonBeeGoal.java");
        assertTrue(g.contains("return SummonCandidates.around(ctx, feeds, body, owner, hive, scan.near(hive, range, now), directed,"));
        assertEquals(0, g.stream().filter(l -> !l.startsWith("*") && !l.startsWith("//") && l.contains("getNearbyEntities")).count(),
                "the bee's goal searches nothing itself");
        assertTrue(lines("SummonBees.java").contains("SummonCandidates.HiveScan scan = new SummonCandidates.HiveScan();"),
                "one scan per hive, made once by the hive's bee maker");
    }
}
