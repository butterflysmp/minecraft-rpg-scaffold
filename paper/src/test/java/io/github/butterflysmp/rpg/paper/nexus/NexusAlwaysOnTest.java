package io.github.butterflysmp.rpg.paper.nexus;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S9, THE NEXUS ALWAYS ON (Ben, 2026-12-06: "2. Yes, there's no live server yet so it doesn't matter"), READ FROM SOURCE.
 *
 * <p>The rule is an ABSENCE: no gameplay code reads the stored {@code starEnabled} field, so a stored {@code false} reads
 * as on. An absence can only be held by a scan, so the scan carries its own positive control (it must find the one
 * WRITER that remains, {@code setStarEnabled}, or it is blind). The behaviour on a server (a profile staged
 * {@code starEnabled=false} gets its star back and the slot's occupant moved) is GATE-slingshot's row, not this test's.
 */
class NexusAlwaysOnTest {

    private static final Path MAIN = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static List<Path> sources() throws IOException {
        try (Stream<Path> walk = Files.walk(MAIN)) {
            return walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    private static String read(Path p) throws IOException {
        return Files.readString(p, StandardCharsets.UTF_8).replace("\r", "");
    }

    /** No main source in paper reads the star field: not the record's accessor, not a service reader. */
    @Test
    void noGameplayCodeReadsTheStoredStarField() throws IOException {
        List<Path> all = sources();
        assertTrue(all.size() > 100, "the walk found " + all.size() + " files: it is blind");
        List<String> readers = new ArrayList<>();
        int writers = 0;
        for (Path p : all) {
            String src = read(p);
            // A READ is the accessor (PlayerProfile::starEnabled or .starEnabled()) or a service reader. The
            // writer, setStarEnabled( / withStarEnabled(, contains "StarEnabled(" with a capital S, so the
            // lower-case needle below cannot match it.
            if (src.contains("::starEnabled") || src.contains(".starEnabled(")) readers.add(p.getFileName().toString());
            if (src.contains("setStarEnabled(")) writers++;
        }
        assertEquals(List.of(), readers, "S9: these still read the star field");
        // POSITIVE CONTROL: the scan sees the writer that remains (ProfileService's definition and the selftest's
        // STAR_FIELD staging), so silence above is a reading, not a blind scan.
        assertTrue(writers >= 1, "CONTROL: setStarEnabled was not found, so the scan cannot see this text");
    }

    /** The join and respawn paths converge the star with no condition in front of the call. */
    @Test
    void joinAndRespawnConvergeTheStarUnconditionally() throws IOException {
        String l = read(MAIN.resolve("listener/RpgListeners.java"));
        String join = body(l, "public void onJoin(PlayerJoinEvent event) {");
        int at = join.indexOf("NexusSlots.converge(joined, adapters.keys(),");
        assertTrue(at > 0, "the join's converge is not found");
        String online = "if (!joined.isOnline()) return;";
        assertTrue(join.indexOf(online) > 0, "the online check is not found");
        assertFalse(join.substring(join.indexOf(online) + online.length(), at).contains("if ("),
                "S9: no condition between the online check and the join's converge");

        String respawn = body(l, "public void onPlayerRespawn(PlayerRespawnEvent event) {");
        int r = respawn.indexOf("NexusSlots.converge(event.getPlayer(), adapters.keys(),");
        assertTrue(r > 0, "the respawn's converge is not found");
        String before = respawn.substring(0, r);
        assertFalse(before.substring(before.lastIndexOf(';') + 1).contains("if ("),
                "S9: the statement before the respawn's converge is not a condition around it");
    }

    /** The lock protects the chosen slot, with no star gate in front. */
    @Test
    void theLockedSlotIsTheChosenSlot() throws IOException {
        String slots = read(MAIN.resolve("nexus/NexusSlots.java"));
        String locked = body(slots, "public static int lockedSlotOf(Player player, ProfileService profiles) {");
        assertTrue(locked.contains("return chosenSlotOf(player, profiles);"), locked);
        assertFalse(locked.contains("NO_LOCKED_SLOT"), "S9: no early return of 'no lock'");
    }

    /** The warning that told him the star was off has no class left to send it. */
    @Test
    void theStarOffWarningIsGone() {
        assertFalse(Files.exists(MAIN.resolve("nexus/QuiverWarning.java")), "S9: QuiverWarning is deleted");
        assertTrue(Files.exists(MAIN.resolve("nexus/NexusMirror.java")), "CONTROL: the path resolves");
    }

    private static String body(String src, String signature) {
        int at = src.indexOf(signature);
        assertTrue(at > 0, "'" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, "no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }
}
