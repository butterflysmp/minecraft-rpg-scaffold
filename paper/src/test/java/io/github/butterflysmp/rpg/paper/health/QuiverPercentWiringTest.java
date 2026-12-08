package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Q1 and Q5 (the seat, 2026-11-25), by reading the source: the percent term is reconciled ONCE per pass in the same loop
 * as the additive one, from the set; and every main-code caller of {@code QuiverSize.resolve} passes the percent (the
 * two-argument form survives only for the untouched {@code QuiverSizeTest}).
 */
class QuiverPercentWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    @Test
    void thePercentTermIsReconciledOnceInTheLoopFromTheSet() throws IOException {
        List<String> c = code(Path.of("health", "PlayerHealthSystem.java"));
        assertEquals(1, c.stream().filter(l -> l.contains("stats.reconcileQuiverSizePercentModifiers(id, fromSet.quiverPercent());")).count());
        int additive = -1, percent = -1;
        for (int i = 0; i < c.size(); i++) {
            if (c.get(i).contains("stats.reconcileQuiverSizeModifiers(id, ExpandedQuiverModifierItems.mergedSources(")) additive = i;
            if (c.get(i).contains("stats.reconcileQuiverSizePercentModifiers(")) percent = i;
        }
        assertTrue(additive > 0 && percent > additive, "beside the additive term, in the same pass");
    }

    /**
     * SINCE THE SEAT'S E3 (2026-12-07): the player's percent stat reaches exactly ONE resolver, HIS quiver's. No paper code
     * calls {@code QuiverSize.resolve} any more: a bow's capacity is {@code PlayerQuiver.capacity(flat, percent)}, bound in
     * {@code AdapterContext} to both of his stats, and a crossbow's is {@code QuiverSize.magazine}, which reads neither.
     * Until then this row read "every main caller of resolve passes the percent", over three callers.
     */
    @Test
    void thePercentStatReachesHisQuiverAndNoMagazine() throws IOException {
        List<String> resolveCalls = new java.util.ArrayList<>();
        List<String> percentReaders = new java.util.ArrayList<>();
        int scanned = 0;
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                scanned++;
                for (String l : code(MAIN.relativize(f))) {
                    if (l.contains("QuiverSize.resolve(")) resolveCalls.add(f.getFileName().toString());
                    if (l.contains("quiverSizePercentValue(")) percentReaders.add(f.getFileName() + ": " + l.trim());
                }
            }
        }
        assertTrue(scanned > 100, "the control: the source was walked (" + scanned + ")");
        assertEquals(List.of(), resolveCalls, "no paper code resolves a capacity inline");
        assertEquals(2, percentReaders.size(), percentReaders.toString());
        assertTrue(percentReaders.get(0).startsWith("AdapterContext.java: id -> stats.quiverSizePercentValue(id)")
                || percentReaders.get(1).startsWith("AdapterContext.java: id -> stats.quiverSizePercentValue(id)"),
                "bound to his quiver: " + percentReaders);
        assertTrue(percentReaders.stream().anyMatch(r -> r.startsWith("RpgCommand.java:")), "the boost message's bow branch");
    }
}
