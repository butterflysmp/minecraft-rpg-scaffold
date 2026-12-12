package io.github.butterflysmp.rpg.paper.content;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * L3 (the seat's Playtest part 2, 2026-12-11): CONTENT FOLLOWS THE JAR, OFF A DEV SERVER.
 *
 * <p>{@code saveDefaultContent} copies each shipped file once and never overwrites (P9, READ), so a live server updated
 * by replacing the jar keeps the OLD content: dev-server.sh's {@code --refresh-content} is the only automation, and a
 * panel host has no such flag. With the config key {@code content.follow-jar} TRUE, the enable instead runs
 * {@link #follow} before any loader, against a manifest, {@code content/.shipped}: this jar's build id on the first line,
 * then the sorted paths it wrote. When the manifest is absent or names another build:
 * <ol type="a">
 *   <li>every content path the jar ships is written over;</li>
 *   <li>every path the OLD manifest lists that the jar no longer ships is deleted, but only a FILE that resolves inside
 *       {@code content/}: a line with {@code ..}, an absolute path or a path outside is refused, named once, and deletes
 *       nothing ({@link #refusal});</li>
 *   <li>a file under {@code content/} in neither list is left, and named: {@code CONTENT kept unknown=<path>};</li>
 *   <li>the manifest is rewritten through a temporary file and an atomic move;</li>
 *   <li>one line: {@code CONTENT follow-jar from=<old id|none> to=<new id> written=<n> removed=<m> kept=<k>}.</li>
 * </ol>
 * With equal build ids nothing is written and nothing is printed. A jar whose build id is {@code unknown} refreshes at
 * every enable and says so in the line.
 *
 * <p><b>Nothing outside {@code content/} is ever deleted, and nothing in it that the old manifest does not list.</b> No
 * folder is deleted, even one left empty.
 *
 * <p>FALSE (the default ON a dev server, where dev-server.sh owns the folder): this class is not called, and
 * {@code saveDefaultContent} runs exactly as before. JDK only, so it is executed on temp folders in
 * {@code ContentFollowJarTest}.
 */
public final class ContentFollowJar {

    /** The config key. Absent, it is TRUE off a dev server and FALSE on one. */
    public static final String KEY = "content.follow-jar";
    /** The manifest's file name, inside {@code content/}. */
    public static final String MANIFEST = ".shipped";
    static final String UNKNOWN = "unknown";
    private static final String CONTENT_PREFIX = "content/";

    private ContentFollowJar() {}

    /** What one refresh did: the {@code e.} line's fields. */
    public record Result(String from, String to, int written, int removed, int kept) {
        public String line() {
            return "CONTENT follow-jar from=" + from + " to=" + to + " written=" + written + " removed=" + removed
                    + " kept=" + kept
                    + (to.equals(UNKNOWN) ? " (this jar's build id is unknown, so content is refreshed at every enable)" : "");
        }
    }

    /**
     * Is content following the jar on this enable? {@code configured} is the key's raw value from the config, null when
     * absent. A value that is neither true nor false is named at WARNING and the default taken.
     */
    public static boolean enabled(Object configured, boolean devServer, Logger log) {
        boolean byDefault = !devServer;
        if (configured == null) return byDefault;
        if (configured instanceof Boolean set) return set;   // instanceof with a name: tests the type and binds it
        log.warning("CONTENT " + KEY + " is '" + configured + "', which is neither true nor false; using the default, "
                + byDefault + (devServer ? " (a dev server)" : " (not a dev server)"));
        return byDefault;
    }

    /**
     * Every {@code content/**.yml} entry in the plugin jar, relative to {@code content/}, sorted. The same filter as
     * {@code saveDefaultContent}, enumerated the same way (JarFile; see that method's javadoc for why).
     */
    public static List<String> shippedPaths(File jar) throws IOException {
        try (JarFile file = new JarFile(jar)) {
            return file.stream()
                    .map(JarEntry::getName)
                    .filter(name -> name.startsWith(CONTENT_PREFIX) && name.endsWith(".yml"))
                    .map(name -> name.substring(CONTENT_PREFIX.length()))
                    .sorted()
                    .toList();
        }
    }

    /**
     * Brings {@code contentDir} to this jar's content, as the class javadoc says.
     *
     * @param shipped the jar's paths, relative to {@code content/} ({@link #shippedPaths})
     * @param open    opens one shipped path's bytes in the jar
     * @return the refresh, or empty when nothing was done (equal build ids, or a jar listing nothing)
     */
    public static Optional<Result> follow(Path contentDir, String buildId, List<String> shipped,
                                          Function<String, InputStream> open, Logger log) throws IOException {
        Path manifest = contentDir.resolve(MANIFEST);
        List<String> old = Files.isRegularFile(manifest)
                ? Files.readAllLines(manifest, StandardCharsets.UTF_8) : List.of();
        String from = old.isEmpty() || old.getFirst().isBlank() ? "none" : old.getFirst().trim();
        if (from.equals(buildId) && !buildId.equals(UNKNOWN)) return Optional.empty();

        // A JAR THAT LISTS NOTHING TOUCHES NOTHING. Read as a listing, an empty jar says "none of the old manifest is
        // shipped any more", and (b) would delete every one. Only ContentFollowJarTest reaches this arm.
        if (shipped.isEmpty()) {
            log.warning("CONTENT follow-jar found no content in the plugin jar under '" + CONTENT_PREFIX
                    + "'; nothing is written or deleted, and the manifest is left as it is.");
            return Optional.empty();
        }

        // (a) every shipped path, written over.
        Set<String> shippedSet = new TreeSet<>(shipped);
        int written = 0;
        for (String path : shippedSet) {
            Path target = contentDir.resolve(path);
            Files.createDirectories(target.getParent());
            try (InputStream in = open.apply(path)) {
                if (in == null) throw new IOException("the jar lists content/" + path + " and cannot open it");
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            written++;
        }

        // (b) what the old manifest lists and this jar no longer ships: deleted, inside content/ only.
        Set<String> listedBefore = new LinkedHashSet<>();
        int removed = 0;
        for (String line : old.isEmpty() ? List.<String>of() : old.subList(1, old.size())) {
            if (line.isBlank() || shippedSet.contains(line)) continue;
            Optional<String> refused = refusal(contentDir, line);
            if (refused.isPresent()) {
                log.warning("CONTENT refused manifest line=" + line + ": " + refused.get() + "; nothing is deleted for it");
                continue;
            }
            listedBefore.add(line);
            Path target = contentDir.resolve(line);
            if (Files.isRegularFile(target)) {
                Files.delete(target);
                removed++;
            }
        }

        // (c) a file in neither list: left, and named.
        int kept = 0;
        try (Stream<Path> walk = Files.walk(contentDir)) {
            List<String> unknown = new ArrayList<>();
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                String rel = contentDir.relativize(file).toString().replace('\\', '/');
                if (rel.equals(MANIFEST) || rel.equals(MANIFEST + ".tmp")) continue;
                if (shippedSet.contains(rel) || listedBefore.contains(rel)) continue;
                unknown.add(rel);
            }
            unknown.sort(null);
            for (String rel : unknown) log.info("CONTENT kept unknown=" + rel);
            kept = unknown.size();
        }

        // (d) the manifest, through a temporary file and an atomic move.
        StringBuilder text = new StringBuilder(buildId).append('\n');
        for (String path : shippedSet) text.append(path).append('\n');
        Path tmp = contentDir.resolve(MANIFEST + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        Files.move(tmp, manifest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

        // (e) the one line.
        Result result = new Result(from, buildId, written, removed, kept);
        log.info(result.line());
        return Optional.of(result);
    }

    /**
     * Why a manifest line may not be deleted, or empty if it may: it contains {@code ..}, it is absolute, or it does
     * not resolve to a path inside {@code contentDir}.
     */
    static Optional<String> refusal(Path contentDir, String line) {
        if (line.contains("..")) return Optional.of("it contains ..");
        if (line.startsWith("/") || line.startsWith("\\") || line.matches("^[A-Za-z]:.*")) {
            return Optional.of("it is an absolute path");
        }
        try {
            if (Path.of(line).isAbsolute()) return Optional.of("it is an absolute path");
        } catch (InvalidPathException e) {
            return Optional.of("it is not a path (" + e.getReason() + ")");
        }
        if (!insideOf(contentDir, line)) return Optional.of("it resolves outside content/");
        return Optional.empty();
    }

    /** Does {@code line} resolve to a path strictly inside {@code contentDir}? */
    static boolean insideOf(Path contentDir, String line) {
        Path root = contentDir.toAbsolutePath().normalize();
        Path resolved;
        try {
            resolved = root.resolve(line).normalize();
        } catch (InvalidPathException e) {
            return false;
        }
        return resolved.startsWith(root) && !resolved.equals(root);
    }
}
