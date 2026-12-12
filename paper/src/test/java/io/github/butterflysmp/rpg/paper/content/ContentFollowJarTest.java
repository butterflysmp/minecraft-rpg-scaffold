package io.github.butterflysmp.rpg.paper.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L3 (the seat's Playtest part 2, 2026-12-11): CONTENT FOLLOWS THE JAR, OFF A DEV SERVER. Executed on a temp folder: the
 * overwrite (a), the delete of what the old manifest lists and the jar no longer ships (b), the unknown file left and
 * named (c), the manifest rewritten (d), the line (e), and the refusals that delete nothing.
 */
class ContentFollowJarTest {

    private static final class Capture extends Handler {
        final List<LogRecord> records = new ArrayList<>();
        @Override public void publish(LogRecord r) { records.add(r); }
        @Override public void flush() {}
        @Override public void close() {}
        List<String> at(Level level) {
            return records.stream().filter(r -> r.getLevel() == level).map(LogRecord::getMessage).toList();
        }
    }

    private final Capture capture = new Capture();
    private final Logger log = logger();

    private Logger logger() {
        Logger l = Logger.getLogger("ContentFollowJarTest-" + System.nanoTime());
        l.setUseParentHandlers(false);
        l.addHandler(capture);
        return l;
    }

    /** The jar this test ships: three paths, each with its own bytes. */
    private static final Map<String, String> JAR = new TreeMap<>(Map.of(
            "abilities/fireball.yml", "id: fireball\n",
            "weapons/boltor.yml", "id: boltor\n",
            "world_damage.yml", "void: 0.1\n"));

    private static Function<String, InputStream> open(Map<String, String> jar) {
        return path -> jar.containsKey(path) ? new ByteArrayInputStream(jar.get(path).getBytes(StandardCharsets.UTF_8)) : null;
    }

    private Optional<ContentFollowJar.Result> follow(Path content, String buildId) throws IOException {
        return ContentFollowJar.follow(content, buildId, List.copyOf(JAR.keySet()), open(JAR), log);
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    private static String manifest(Path content) throws IOException {
        return Files.readString(content.resolve(ContentFollowJar.MANIFEST), StandardCharsets.UTF_8);
    }

    @Test
    void aFreshFolderIsWrittenWholeAndTheManifestNamesTheBuildThenTheSortedPaths(@TempDir Path content) throws IOException {
        Optional<ContentFollowJar.Result> r = follow(content, "abc1234");
        assertEquals(List.of("CONTENT follow-jar from=none to=abc1234 written=3 removed=0 kept=0"), capture.at(Level.INFO));
        assertTrue(r.isPresent());
        for (var e : JAR.entrySet()) assertEquals(e.getValue(), Files.readString(content.resolve(e.getKey())));
        assertEquals("abc1234\nabilities/fireball.yml\nweapons/boltor.yml\nworld_damage.yml\n", manifest(content));
        assertFalse(Files.exists(content.resolve(ContentFollowJar.MANIFEST + ".tmp")), "(d) no temporary file is left");
    }

    /** (a) EVERY SHIPPED PATH IS WRITTEN OVER: an operator's edit to a shipped file is replaced by the jar's bytes. */
    @Test
    void anEditedShippedFileIsWrittenOver(@TempDir Path content) throws IOException {
        follow(content, "older");
        write(content.resolve("weapons/boltor.yml"), "id: boltor\nattack_damage: 999\n");
        follow(content, "newer");
        assertEquals("id: boltor\n", Files.readString(content.resolve("weapons/boltor.yml")));
        assertEquals("CONTENT follow-jar from=older to=newer written=3 removed=0 kept=0", capture.at(Level.INFO).getLast());
    }

    /** (b) A PATH THE OLD MANIFEST LISTS AND THE JAR NO LONGER SHIPS IS DELETED, inside content/. */
    @Test
    void aPathTheOldManifestListsAndTheJarNoLongerShipsIsDeleted(@TempDir Path content) throws IOException {
        write(content.resolve("weapons/hunters_bow.yml"), "id: hunters_bow\n");
        write(content.resolve(ContentFollowJar.MANIFEST), "older\nweapons/boltor.yml\nweapons/hunters_bow.yml\n");
        follow(content, "newer");
        assertFalse(Files.exists(content.resolve("weapons/hunters_bow.yml")));
        assertTrue(Files.isDirectory(content.resolve("weapons")), "a folder is never deleted");
        assertEquals("CONTENT follow-jar from=older to=newer written=3 removed=1 kept=0", capture.at(Level.INFO).getLast());
        assertFalse(manifest(content).contains("hunters_bow"), "(d) the new manifest lists what this jar wrote");
    }

    /** (c) A FILE IN NEITHER LIST IS LEFT, AND NAMED. */
    @Test
    void aFileInNeitherListIsLeftAndNamed(@TempDir Path content) throws IOException {
        follow(content, "older");
        write(content.resolve("weapons/my_own_sword.yml"), "id: mine\n");
        follow(content, "newer");
        assertTrue(Files.exists(content.resolve("weapons/my_own_sword.yml")));
        List<String> info = capture.at(Level.INFO);
        assertTrue(info.contains("CONTENT kept unknown=weapons/my_own_sword.yml"), info.toString());
        assertEquals("CONTENT follow-jar from=older to=newer written=3 removed=0 kept=1", info.getLast());
    }

    /**
     * THE REFUSALS. A manifest line with {@code ..}, an absolute path, or a path resolving outside {@code content/} is
     * refused, named once, and deletes nothing; the line after it still works. The bait files exist, outside, so a
     * delete that skipped the check would remove them.
     */
    @Test
    void aManifestLineOutsideContentIsRefusedNamedOnceAndDeletesNothing(@TempDir Path root) throws IOException {
        Path content = root.resolve("plugins/Rpg/content");
        Path outside = root.resolve("plugins/Rpg/config.yml");
        write(outside, "keep: me\n");
        Path absolute = root.resolve("world/level.dat");
        write(absolute, "keep\n");
        write(content.resolve("weapons/old.yml"), "id: old\n");
        write(content.resolve(ContentFollowJar.MANIFEST), "older\n../config.yml\nweapons/../../config.yml\n"
                + absolute.toAbsolutePath() + "\nweapons/old.yml\n");

        follow(content, "newer");

        assertTrue(Files.exists(outside), "the config two folders up is untouched");
        assertTrue(Files.exists(absolute), "the absolute path is untouched");
        assertFalse(Files.exists(content.resolve("weapons/old.yml")), "the good line after the bad ones still deletes");
        List<String> warnings = capture.at(Level.WARNING);
        assertEquals(3, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).startsWith("CONTENT refused manifest line=../config.yml"), warnings.get(0));
        assertTrue(warnings.get(1).startsWith("CONTENT refused manifest line=weapons/../../config.yml"), warnings.get(1));
        assertTrue(warnings.get(2).startsWith("CONTENT refused manifest line=" + absolute.toAbsolutePath()), warnings.get(2));
        assertEquals("CONTENT follow-jar from=older to=newer written=3 removed=1 kept=0", capture.at(Level.INFO).getLast());
    }

    /** The resolve check alone, without the {@code ..} and absolute tests in front of it: what it refuses. */
    @Test
    void theInsideCheckRefusesWhatResolvesOutside(@TempDir Path root) {
        Path content = root.resolve("content");
        assertTrue(ContentFollowJar.refusal(content, "weapons/boltor.yml").isEmpty());
        assertTrue(ContentFollowJar.refusal(content, "../x.yml").isPresent());
        assertTrue(ContentFollowJar.refusal(content, root.resolve("x.yml").toAbsolutePath().toString()).isPresent());
        assertTrue(ContentFollowJar.insideOf(content, "weapons/boltor.yml"));
        assertFalse(ContentFollowJar.insideOf(content, "weapons/../../x.yml"));
        assertFalse(ContentFollowJar.insideOf(content, ""), "content/ itself is not a file inside it");
    }

    /** EQUAL BUILD IDS: nothing written, no line; an edit made since stays. */
    @Test
    void equalBuildIdsWriteNothingAndPrintNothing(@TempDir Path content) throws IOException {
        follow(content, "abc1234");
        write(content.resolve("weapons/boltor.yml"), "edited\n");
        int lines = capture.records.size();
        assertTrue(follow(content, "abc1234").isEmpty());
        assertEquals(lines, capture.records.size(), "no line");
        assertEquals("edited\n", Files.readString(content.resolve("weapons/boltor.yml")));
    }

    /** A JAR WHOSE BUILD ID IS "unknown" REFRESHES AT EVERY ENABLE, AND SAYS SO. */
    @Test
    void anUnknownBuildRefreshesEveryTimeAndSaysSo(@TempDir Path content) throws IOException {
        follow(content, "unknown");
        write(content.resolve("weapons/boltor.yml"), "edited\n");
        follow(content, "unknown");
        assertEquals("id: boltor\n", Files.readString(content.resolve("weapons/boltor.yml")));
        assertEquals("CONTENT follow-jar from=unknown to=unknown written=3 removed=0 kept=0"
                + " (this jar's build id is unknown, so content is refreshed at every enable)", capture.at(Level.INFO).getLast());
    }

    /**
     * A JAR THAT LISTS NOTHING TOUCHES NOTHING. The listing route has failed silently before (RpgPlugin's
     * saveDefaultContent javadoc: a zero-byte stream), and an empty list would read as "the jar ships none of the old
     * manifest's paths": every one deleted. Only this test reaches the arm.
     */
    @Test
    void aJarListingNothingTouchesNothing(@TempDir Path content) throws IOException {
        write(content.resolve("weapons/boltor.yml"), "id: boltor\n");
        write(content.resolve(ContentFollowJar.MANIFEST), "older\nweapons/boltor.yml\n");
        assertTrue(ContentFollowJar.follow(content, "newer", List.of(), open(JAR), log).isEmpty());
        assertTrue(Files.exists(content.resolve("weapons/boltor.yml")));
        assertEquals("older\nweapons/boltor.yml\n", manifest(content));
        assertEquals(1, capture.at(Level.WARNING).size());
    }

    @Test
    void absentIsTrueOffADevServer() {
        assertTrue(ContentFollowJar.enabled(null, false, log));
    }

    @Test
    void absentIsFalseOnADevServer() {
        assertFalse(ContentFollowJar.enabled(null, true, log));
    }

    @Test
    void aSetValueWinsEitherWayAndANonBooleanIsNamedAndTakesTheDefault() {
        assertTrue(ContentFollowJar.enabled(true, true, log));
        assertFalse(ContentFollowJar.enabled(false, false, log));
        assertTrue(ContentFollowJar.enabled("sometimes", false, log));
        assertFalse(ContentFollowJar.enabled("sometimes", true, log));
        assertEquals(2, capture.at(Level.WARNING).size());
    }

    /** The jar's listing: {@code content/**.yml} only, relative to {@code content/}, sorted. */
    @Test
    void theJarsListingIsItsContentYmlRelativeAndSorted(@TempDir Path dir) throws IOException {
        Path jar = dir.resolve("rpg.jar");
        try (OutputStream file = Files.newOutputStream(jar); JarOutputStream out = new JarOutputStream(file)) {
            for (String name : List.of("content/weapons/", "content/weapons/b.yml", "content/a.yml",
                    "content/readme.txt", "resourcepack/pack.mcmeta", "config.yml")) {
                out.putNextEntry(new JarEntry(name));
                out.closeEntry();
            }
        }
        assertEquals(List.of("a.yml", "weapons/b.yml"), ContentFollowJar.shippedPaths(jar.toFile()));
    }
}
