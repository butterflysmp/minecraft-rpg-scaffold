package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code content/durability.yml} and its strict loader (Ben, 2026-12-19: "We need to do a Durability Balance across all
 * items"). The shipped file is pinned against his six numbers as he typed them; every refusal is caused here, on a file
 * this test writes, and read by its message: no shipped content reaches one. Since amendment 2 (2026-12-19) a refused
 * server file falls back to the jar's own copy, which the loader takes as an argument, so all three cases (a bad file
 * with a good fallback, an absent file, a bad fallback) run here without a server.
 */
class DurabilityLoaderTest {

    /** Ben, 2026-12-19, verbatim. */
    private static final String BENS_WORDS = """
            Here's what I want for the durability
            Common - 596
            Uncommon - 988
            Rare - 1365
            Epic - 2051
            Legendary - 3862
            Exotic - 5680""";

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getLogger("DurabilityLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private DurabilityTable shipped() {
        return new DurabilityLoader(log()).load(Path.of("src", "main", "resources", "content", "durability.yml").toFile(),
                () -> null);
    }

    @Test
    void theShippedTableIsBensSixNumbers_asHeTypedThem() {
        DurabilityTable t = shipped();
        for (Rarity r : Rarity.values()) {
            String name = r.name().charAt(0) + r.name().substring(1).toLowerCase(java.util.Locale.ROOT);
            String his = name + " - " + t.maximumOf(r);
            assertTrue(BENS_WORDS.lines().anyMatch(his::equals), "his line '" + his + "'");
        }
        assertEquals(596, t.maximumOf(Rarity.COMMON));
        assertEquals(988, t.maximumOf(Rarity.UNCOMMON));
        assertEquals(1365, t.maximumOf(Rarity.RARE));
        assertEquals(2051, t.maximumOf(Rarity.EPIC));
        assertEquals(3862, t.maximumOf(Rarity.LEGENDARY));
        assertEquals(5680, t.maximumOf(Rarity.EXOTIC));
        assertEquals(List.of("INFO Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680"),
                lines, "the one Loaded line");
    }

    /** Each shipped line quotes his own line beside the number, dated. */
    @Test
    void eachShippedLineQuotesHim() throws IOException {
        List<String> file = Files.readAllLines(Path.of("src", "main", "resources", "content", "durability.yml"),
                StandardCharsets.UTF_8);
        for (String his : BENS_WORDS.lines().skip(1).toList()) {
            String key = his.substring(0, his.indexOf(' ')).toLowerCase(java.util.Locale.ROOT);
            String number = his.substring(his.lastIndexOf(' ') + 1);
            long matching = file.stream().filter(l -> l.startsWith(key + ": " + number + " ")
                    && l.contains("# Ben, 2026-12-19: \"" + his + "\"")).count();
            assertEquals(1, matching, "the line for " + key);
        }
    }

    private static final String SIX = "common: 596\nuncommon: 988\nrare: 1365\nepic: 2051\nlegendary: 3862\nexotic: 5680\n";

    /** A fallback whose numbers differ from the shipped six (rare 1400), so a table read from it cannot pass as another. */
    private static final String FALLBACK = SIX.replace("rare: 1365", "rare: 1400");

    private static final String FALLBACK_LOADED =
            "INFO Loaded durability from the jar's own copy: common 596 uncommon 988 rare 1400 epic 2051 legendary 3862 exotic 5680";

    private static Supplier<InputStream> stream(String text) {
        return () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private File write(String yaml) throws IOException {
        File f = dir.resolve("durability.yml").toFile();
        Files.writeString(f.toPath(), yaml, StandardCharsets.UTF_8);
        return f;
    }

    /**
     * THE SERVER'S FILE IS REFUSED AND THE JAR'S COPY IS USED (amendment 2, A2): the fallback's table comes back, after ONE
     * SEVERE line naming why and that the jar's numbers are used, then the jar copy's own Loaded line. Returns the why.
     */
    private String refused(String yaml) throws IOException {
        File f = write(yaml);
        lines.clear();
        DurabilityTable t = new DurabilityLoader(log()).load(f, stream(FALLBACK));
        assertEquals(1400, t.maximumOf(Rarity.RARE), "the fallback's table: " + lines);
        assertEquals(2, lines.size(), "one SEVERE line, then the fallback's Loaded line: " + lines);
        String severe = lines.get(0);
        assertTrue(severe.startsWith("SEVERE Refusing content/durability.yml: "), severe);
        String tail = ". The numbers built into this jar are used instead, until the file is fixed.";
        assertTrue(severe.endsWith(tail), severe);
        assertEquals(FALLBACK_LOADED, lines.get(1));
        return severe.substring("SEVERE Refusing content/durability.yml: ".length(), severe.length() - tail.length());
    }

    @Test
    void theControl_aWellFormedFileLoads_andTheJarIsNeverAsked() throws IOException {
        File f = write(SIX);
        int[] asked = {0};
        lines.clear();
        assertEquals(1365, new DurabilityLoader(log()).load(f, () -> { asked[0]++; return null; }).maximumOf(Rarity.RARE));
        assertEquals(0, asked[0], "the jar's copy is not opened when the server's file loads");
        assertEquals(List.of("INFO Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680"),
                lines);
    }

    @Test
    void anAbsentFileFallsBackToTheJarsCopy() throws IOException {
        lines.clear();
        DurabilityTable t = new DurabilityLoader(log()).load(dir.resolve("nope.yml").toFile(), stream(FALLBACK));
        assertEquals(1400, t.maximumOf(Rarity.RARE));
        assertEquals(List.of("SEVERE Refusing content/durability.yml: the file is absent. The numbers built into this jar are"
                + " used instead, until the file is fixed.", FALLBACK_LOADED), lines);
    }

    /** The real resource, as RpgPlugin reads it (content/durability.yml on the classpath): Ben's six. */
    @Test
    void theJarsOwnResourceIsBensSix() throws IOException {
        File f = write("common: [596\n");
        lines.clear();
        DurabilityTable t = new DurabilityLoader(log()).load(f,
                () -> DurabilityLoaderTest.class.getResourceAsStream("/content/durability.yml"));
        assertEquals(1365, t.maximumOf(Rarity.RARE));
        assertEquals(5680, t.maximumOf(Rarity.EXOTIC));
        assertEquals("INFO Loaded durability from the jar's own copy: common 596 uncommon 988 rare 1365 epic 2051 legendary"
                + " 3862 exotic 5680", lines.get(1));
    }

    /** Only a refused JAR copy throws: two SEVERE lines, the server file's and the jar's, and the plugin does not enable. */
    @Test
    void aRefusedJarCopyThrows() throws IOException {
        File f = write(SIX + "mythic: 9000\n");
        lines.clear();
        String m = assertThrows(IllegalStateException.class,
                () -> new DurabilityLoader(log()).load(f, stream(SIX.replace("epic: 2051\n", "")))).getMessage();
        assertTrue(m.startsWith("Refusing the jar's own content/durability.yml: "), m);
        assertTrue(m.contains("epic is missing"), m);
        assertTrue(m.endsWith(". Every durable item's maximum comes from it and there is no other, so the plugin does not"
                + " enable."), m);
        assertEquals(2, lines.size(), "" + lines);
        assertTrue(lines.get(0).startsWith("SEVERE Refusing content/durability.yml: unknown key 'mythic'"), lines.get(0));
        assertEquals("SEVERE " + m, lines.get(1));
    }

    @Test
    void aJarWithNoCopyThrows() throws IOException {
        File f = write("common: [596\n");
        lines.clear();
        String m = assertThrows(IllegalStateException.class,
                () -> new DurabilityLoader(log()).load(f, () -> null)).getMessage();
        assertTrue(m.startsWith("Refusing the jar's own content/durability.yml: the jar holds no copy."), m);
    }

    @Test
    void anUnknownKeyIsRefused() throws IOException {
        assertTrue(refused(SIX + "mythic: 9000\n").startsWith("unknown key 'mythic'"));
    }

    @Test
    void anUpperCaseKeyIsRefused() throws IOException {
        assertTrue(refused(SIX.replace("common: 596\n", "Common: 596\n")).startsWith("unknown key 'Common'"));
    }

    @Test
    void aMissingRarityIsRefused() throws IOException {
        assertTrue(refused(SIX.replace("epic: 2051\n", "")).contains("epic is missing"));
    }

    @Test
    void aRarityTwiceIsRefused() throws IOException {
        // Bukkit's YAML load keeps the last of a repeated key silently (executed 2026-12-19), so the refusal is the
        // loader's own, asked of the parser with duplicates refused.
        assertEquals("'rare' is named twice", refused(SIX + "rare: 1400\n"));
        assertEquals("'common' is named twice", refused(SIX.replace("common: 596\n", "common: 596\ncommon: 596\n")),
                "even with the same number");
    }

    /**
     * A3 (amendment 2): the repeat check and the parse agree. Every spelling the parser reads as the same key is the same
     * key: double-quoted, single-quoted, an escape, an explicit ? key. EXECUTED 2026-12-19 against the text scan this check
     * replaced: the double-quoted row went red, the file LOADING with "common 5" (the later rows never ran; none is a line
     * the scan could read as a repeat). A quoted key ALONE is not refused: the parser reads it as the key.
     */
    @Test
    void aRarityTwiceInAnySpellingTheParserReadsAsOneIsRefused() throws IOException {
        assertEquals("'common' is named twice", refused(SIX + "\"common\": 5\n"), "double-quoted");
        assertEquals("'rare' is named twice", refused(SIX + "'rare': 1400\n"), "single-quoted");
        assertEquals("'epic' is named twice", refused(SIX + "\"\\x65pic\": 2051\n"), "an escape");
        assertEquals("'exotic' is named twice", refused(SIX + "? exotic\n: 5680\n"), "an explicit key");
        File f = write(SIX.replace("common: 596", "\"common\": 596"));
        lines.clear();
        assertEquals(596, new DurabilityLoader(log()).load(f, () -> null).maximumOf(Rarity.COMMON),
                "a quoted key alone is the key: " + lines);
    }

    @Test
    void aNumberBelowThreeIsRefused_andThreeLoads() throws IOException {
        assertTrue(refused(SIX.replace("rare: 1365", "rare: 2")).contains("rare's maximum must be a whole number of at least 3, got: 2"));
        File f = write(SIX.replace("rare: 1365", "rare: 3"));
        assertEquals(3, new DurabilityLoader(log()).load(f, () -> null).maximumOf(Rarity.RARE));
    }

    @Test
    void aNumberThatIsNotWholeIsRefused() throws IOException {
        assertTrue(refused(SIX.replace("rare: 1365", "rare: 1365.5")).contains("'rare' is '1365.5'"));
        assertTrue(refused(SIX.replace("rare: 1365", "rare: 1365.0")).contains("'rare' is '1365.0'"));
        assertTrue(refused(SIX.replace("rare: 1365", "rare: \"1365\"")).contains("'rare' is '1365'"));
        assertTrue(refused(SIX.replace("rare: 1365", "rare: -5")).contains("got: -5"));
    }

    @Test
    void aFileThatDoesNotParseIsRefused() throws IOException {
        assertTrue(refused("common: [596\n").startsWith("it does not parse"));
    }
}
