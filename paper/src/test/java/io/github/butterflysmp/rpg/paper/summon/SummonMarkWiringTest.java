package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MARK'S WIRING, read from the source (the seat's brief of 2026-12-21, M3): EVERY hit a summon lands in {@code paper/}
 * passes through {@link SummonMarks#sent} and sends what it returns. Counted over the WHOLE main source tree, so a sixth
 * site added anywhere without Mark is red here.
 */
class SummonMarkWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java");
    private static final String SUMMON_HIT = "applyDamageAs(MobHostility.Side.SUMMON, ";

    private static String flat(Path file) throws IOException {
        return String.join(" ", Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList()).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    /** Per file: how many summon hits, and how many of them send Mark's price. */
    private static Map<String, int[]> sites() throws IOException {
        Map<String, int[]> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String code = flat(f);
                int hits = count(code, SUMMON_HIT);
                if (hits == 0) continue;
                out.put(f.getFileName().toString(), new int[] {hits, count(code, SUMMON_HIT + "sent,"),
                        count(code, "double sent = SummonMarks.sent(")});
            }
        }
        return out;
    }

    @Test
    void m3_everySummonHitSendsMarksPrice() throws IOException {
        Map<String, int[]> sites = sites();
        StringBuilder seen = new StringBuilder();
        sites.forEach((f, n) -> seen.append(f).append('=').append(n[0]).append('/').append(n[1]).append('/').append(n[2]).append(' '));
        // the five kinds of hit: the wolf's single hit, every bite (its own and the saddle's), every bolt and the ridden
        // fireball's burst (one shared call), the golem's strike, the Watcher's beam
        assertEquals("SummonBeeGoal.java=1/1/1 SummonBites.java=1/1/1 SummonBolt.java=1/1/1 SummonGoal.java=1/1/1 SummonVanguardGoal.java=1/1/1 "
                + "SummonWatcherGoal.java=1/1/1 ", seen.toString());
        int total = sites.values().stream().mapToInt(n -> n[0]).sum();
        assertEquals(6, total, "CONTROL: the scan found the six summon hits");   // RESTATED 2026-12-22 (u7/be-bees): + the bee's sting (5 -> 6)
    }

    @Test
    void m3_noSummonHitSendsTheStoredDamageDirectly() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                assertEquals(0, count(flat(f), SUMMON_HIT + "summon.damage()"), f.toString());
                assertEquals(0, count(flat(f), SUMMON_HIT + "amount,"), f.toString());
            }
        }
    }

    @Test
    void m3_theOrderIsReadAsTheHitLands_andTheRuleIsCores() throws IOException {
        String marks = flat(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon",
                "SummonMarks.java"));
        assertEquals(1, count(marks, "SummonEnchants.marked(amount, summon.enchants(), ctx.summons().directed(bodyId), victim)"));
        assertEquals(1, count(marks, "if (hit.marked()) ctx.log().info(SummonTrace.mark(summon, at, victim, amount, hit.sent(), tick));"));
        assertTrue(marks.contains("return hit.sent();"));
    }

    @Test
    void c3_theMarkIsReadOffTheWeaponAtTheCast() throws IOException {
        String items = flat(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon",
                "SummonEnchantItems.java"));
        assertEquals(1, count(items, "EnchantValues.totalFor(state, enchants, EnchantEffect.SUMMON_MARK)"));
        // the cast that fixes it on the summon is SummonEnchantsWiringTest's c2 tests, unchanged
    }
}
