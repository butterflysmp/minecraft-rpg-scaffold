package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ARCANE BATTERY'S WIRING, read from the source (the seat's brief of 2026-12-21, A4): the step starts from the one spawn
 * path, runs on the summon's own thread through the {@code Scheduler} (a {@code RepeatingTask} on an
 * {@code EntityTaskTarget}), ends when the store no longer owns the body, reads the pool's discarded mana, and heals through
 * the heal port. Its arithmetic is core's ({@code ArcaneBatteryTest}); its timing needs a running server.
 */
class SummonBatteryWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String flat(String relative) throws IOException {
        return String.join(" ", Files.readAllLines(MAIN.resolve(relative), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList()).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void a4_theStepStartsOnceFromTheSpawn_afterTheGoal() throws IOException {
        String service = flat("summon/SummonService.java");
        assertEquals(1, count(service, "SummonBatteries.start(ctx, mana, placed[0], body);"));
        assertTrue(service.indexOf("SummonBatteries.start(") > service.indexOf("case SummonDefinition.Watcher w ->"),
                "after the goal is added");
        // and nowhere else in paper/ starts one
        int starts = 0;
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                starts += count(flat(MAIN.relativize(f).toString()), "SummonBatteries.start(");
            }
        }
        assertEquals(2, starts);   // RESTATED 2026-12-22 (u7/be-bees, B8): + SummonBees.spawn, each bee its own step (1 -> 2)
        String plugin = flat("RpgPlugin.java");
        assertTrue(plugin.contains("summonFeeds, resources);"), "the plugin hands the service its mana pool");
    }

    @Test
    void a4_onlyABatterySummonGetsAStep_onItsOwnThread_everyStep() throws IOException {
        String b = flat("summon/SummonBatteries.java");
        assertEquals(1, count(b, "if (mana == null || !(summon.enchants().battery() > 0.0)) return;"));
        assertEquals(1, count(b, "RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), "
                + "SummonEnchants.BATTERY_STEP_TICKS,"));
        assertEquals(0, count(b, "BukkitRunnable"));
        assertEquals(0, count(b, "getScheduler()"));
        assertEquals(0, count(b, "static final java.util.Map") + count(b, "new HashMap") + count(b, "new java.util.HashMap"),
                "no state of its own");
    }

    @Test
    void a4_theStepEndsWhenTheStoreLetsTheBodyGo_andSkipsAnAbsentOrDeadOwner() throws IOException {
        String b = flat("summon/SummonBatteries.java");
        assertEquals(1, count(b, "Optional<SummonStore.Summon> held = ctx.summons().of(id); if (held.isEmpty()) return false;"));
        assertEquals(1, count(b, "if (owner == null || !owner.isOnline() || owner.isDead()) return true;"));
    }

    @Test
    void a2_a3_theHealIsThePoolsDiscardedManaThroughCore_sentThroughTheHealPort() throws IOException {
        String b = flat("summon/SummonBatteries.java");
        assertEquals(1, count(b, "mana.discardedSince(s.owner(), ResourceCost.DEFAULT_RESOURCE, now - "
                + "SummonEnchants.BATTERY_STEP_TICKS);"));
        assertEquals(1, count(b, "SummonEnchants.battery(discarded, s.enchants().battery(), s.score());"));
        assertEquals(1, count(b, "double sent = Math.min(heal, max - before);"));
        assertEquals(1, count(b, "if (!(sent > 0.0)) return true;"), "at full health: nothing");
        assertEquals(1, count(b, "BukkitCombatant.of(body, ctx).handle().applyHeal(sent);"));
        assertEquals(0, count(b, "stats().heal("), "through the port, never the store directly");
        assertEquals(1, count(b, "SummonTrace.battery("));
        String items = flat("summon/SummonEnchantItems.java");
        assertEquals(1, count(items, "EnchantEffect.SUMMON_BATTERY"), "read once, at the cast");
    }
}
