package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * C1 (the seat, 2026-12-07; Ben: full Chainmail set, "50% faster reloads"), wired: the shipped set declares the reload
 * percent and nothing else; it is reconciled once per pass, beside the quiver percent; and EVERY main-code reload resolve
 * passes it, so the duration a reload takes, the stats sheet's line and /rpg's message are one number.
 */
class ChainmailReloadWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(Path f) throws IOException {
        return Files.readString(f, StandardCharsets.UTF_8)
                .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ").replaceAll("\\s+", " ");
    }

    @Test
    void theShippedSetIsFiftyPercentOffTheReload() {
        Logger quiet = Logger.getLogger("ChainmailReloadWiringTest");
        quiet.setUseParentHandlers(false);
        var armor = new ArmorLoader(quiet).loadAll(Path.of("src", "main", "resources", "content", "armor").toFile());
        var chainmail = armor.all().stream().filter(a -> a.id().startsWith("chainmail")).toList();
        assertEquals(4, chainmail.size(), "the control: the four pieces loaded");
        for (var piece : chainmail) {
            assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)), piece.setBonus(), piece.id());
        }
    }

    @Test
    void itIsReconciledOnceBesideTheQuiverPercent() throws IOException {
        String c = code(MAIN.resolve(Path.of("health", "PlayerHealthSystem.java")));
        String line = "stats.reconcileReloadTimePercentModifiers(id, fromSet.reloadPercent());";
        assertEquals(1, c.split(java.util.regex.Pattern.quote(line), -1).length - 1);
        assertTrue(c.indexOf(line) > c.indexOf("stats.reconcileQuiverSizePercentModifiers(id, fromSet.quiverPercent());"));
    }

    @Test
    void everyReloadResolvePassesThePercent() throws IOException {
        List<String> calls = new ArrayList<>();
        int scanned = 0;
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                scanned++;
                String c = code(f);
                for (int at = c.indexOf("ReloadTime.resolve("); at >= 0; at = c.indexOf("ReloadTime.resolve(", at + 1)) {
                    int depth = 0, end = at + "ReloadTime.resolve".length();
                    for (; end < c.length(); end++) {
                        if (c.charAt(end) == '(') depth++;
                        if (c.charAt(end) == ')' && --depth == 0) break;
                    }
                    String call = c.substring(at, end + 1);
                    calls.add(f.getFileName() + ": " + (call.contains("reloadTimePercentValue(") ? "percent" : "NO PERCENT " + call));
                }
            }
        }
        assertTrue(scanned > 100, "the control: the source was walked (" + scanned + ")");
        // RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload."): 4 -> 3. The one gone is Quivers' second, the
        // player's own reload; the magazine's, the sheet's and /rpg's are the same three calls.
        assertEquals(3, calls.size(), "the control: Quivers, the stats sheet, /rpg's message " + calls);
        assertTrue(calls.stream().allMatch(s -> s.endsWith(": percent")), calls.toString());
    }
}
