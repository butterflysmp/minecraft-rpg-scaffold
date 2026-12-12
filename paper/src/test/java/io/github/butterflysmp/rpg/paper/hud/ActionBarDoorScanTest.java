package io.github.butterflysmp.rpg.paper.hud;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * H1 of the notice-holds brief (the seat, 2026-12-12): AFTER THIS PR NO CODE CALLS {@code sendActionBar} BUT
 * {@code StatsBarSystem} AND THE ONE DOOR, {@code ActionBarNotices}. A scan of every main source file of both modules,
 * comments stripped (several javadocs name the method while explaining the rule).
 *
 * <p><b>The control</b> ({@link #theScanSeesADirectCallAndIgnoresOneInAComment}) feeds the same counting function a
 * direct call put back into a notice's text and requires the hit, and a comment naming the call and requires none. The
 * walk itself must find the three sends it permits, and more than a hundred files, or it fails as blind.
 */
class ActionBarDoorScanTest {

    private static final List<Path> ROOTS = List.of(
            Path.of("src", "main", "java"),
            Path.of("..", "core", "src", "main", "java"));

    /** The only senders, and how many sends each holds: the door's one, and the stats bar's re-send and stats line. */
    private static final Map<String, Integer> ALLOWED = Map.of("ActionBarNotices.java", 1, "StatsBarSystem.java", 2);

    static String code(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }

    static int sends(String source) {
        String c = code(source);
        int n = 0;
        for (int at = c.indexOf("sendActionBar("); at >= 0; at = c.indexOf("sendActionBar(", at + 1)) n++;
        return n;
    }

    @Test
    void onlyTheDoorAndTheStatsBarCallSendActionBar() throws IOException {
        Map<String, Integer> found = new TreeMap<>();
        int files = 0;
        for (Path root : ROOTS) {
            assertTrue(Files.isDirectory(root), "no source root at " + root.toAbsolutePath());
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".java")).toList()) {
                    files++;
                    int n = sends(Files.readString(p, StandardCharsets.UTF_8));
                    if (n > 0) found.merge(p.getFileName().toString(), n, Integer::sum);
                }
            }
        }
        assertTrue(files > 100, "the walk read " + files + " files: blind");
        assertEquals(new TreeMap<>(ALLOWED), found,
                "an action-bar send outside the one door. Send it through ActionBarNotices (adapters.notices()), "
                        + "which holds it so the stats bar cannot draw over it.");
    }

    @Test
    void theScanSeesADirectCallAndIgnoresOneInAComment() throws IOException {
        String slingshot = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "weapon", "SlingshotNotice.java"), StandardCharsets.UTF_8);
        assertEquals(0, sends(slingshot), "the notice as shipped");
        String direct = slingshot.replace(
                "bar.notice(player, Component.text(NO_AMMO_TEXT, NamedTextColor.GRAY), \"slingshot_no_ammo\");",
                "player.sendActionBar(Component.text(NO_AMMO_TEXT, NamedTextColor.GRAY));");
        assertTrue(!direct.equals(slingshot), "the control's needle is in the file");
        assertEquals(1, sends(direct), "a direct call put back is seen");
        assertEquals(0, sends("// player.sendActionBar(x);\n/** {@code sendActionBar(x)} */ class X { }"),
                "a comment naming the call is not a call");
    }
}
