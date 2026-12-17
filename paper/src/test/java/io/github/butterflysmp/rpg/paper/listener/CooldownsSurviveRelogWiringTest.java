package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ABILITY COOLDOWNS SURVIVE A RELOG (update 3, PR A, 2026-12-17), the quit's wiring read from the source. A quit needs a
 * live player and a server, which no unit test here has: the RULE is core's {@code CooldownTracker.onQuit}
 * (CooldownTrackerTest), the WIRING is pinned here, UltimateReductionWiringTest's way.
 */
class CooldownsSurviveRelogWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (SoulBondWiringTest's flat). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    private static String quit() throws IOException {
        return body(flat(PAPER.resolve(Path.of("listener", "RpgListeners.java"))), "public void onQuit(PlayerQuitEvent event) {");
    }

    /** R1: the quit no longer clears his cooldowns. */
    @Test
    void theQuitNoLongerClearsHisCooldowns() throws IOException {
        String quit = quit();
        assertEquals(0, count(quit, "cooldowns.clear("), "a quit must not clear his live cooldowns");
    }

    /** R3: it bounds the tracker instead, once, with the server's own answer to "is this player online?". */
    @Test
    void theQuitBoundsTheTracker_once_withTheServersOnlineAnswer() throws IOException {
        String quit = quit();
        assertEquals(1, count(quit, "cooldowns.onQuit(playerId, id -> Bukkit.getPlayer(id) != null);"), "the bound, once");
    }

    /** R4: the selftest's row-start clean still clears every cooldown. */
    @Test
    void theSelftestsRowStartCleanStillClearsEveryCooldown() throws IOException {
        String drivers = flat(PAPER.resolve(Path.of("selftest", "SelfTestDrivers.java")));
        String clear = body(drivers, "private Optional<String> clearState(Player p) {");
        assertEquals(1, count(clear, "cooldowns.clear(id);"), "CLEAR_STATE is unchanged");
    }
}
