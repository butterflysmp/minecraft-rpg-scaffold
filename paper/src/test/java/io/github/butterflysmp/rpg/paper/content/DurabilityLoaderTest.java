package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code content/durability.yml} and its strict loader (Ben, 2026-12-19: "We need to do a Durability Balance across all
 * items"). The shipped file is pinned against his six numbers as he typed them; every refusal is caused here, on a file
 * this test writes, and read by its message: no shipped content reaches one.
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
        return new DurabilityLoader(log()).load(Path.of("src", "main", "resources", "content", "durability.yml").toFile());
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

    private String refused(String yaml) throws IOException {
        File f = dir.resolve("durability.yml").toFile();
        Files.writeString(f.toPath(), yaml, StandardCharsets.UTF_8);
        lines.clear();
        String m = assertThrows(IllegalStateException.class, () -> new DurabilityLoader(log()).load(f)).getMessage();
        assertEquals(List.of("SEVERE " + m), lines, "one SEVERE line, the same words");
        assertTrue(m.startsWith("Refusing content/durability.yml: "), m);
        assertTrue(m.endsWith(". Every durable item's maximum comes from it, so the plugin does not enable."), m);
        return m;
    }

    private static final String SIX = "common: 596\nuncommon: 988\nrare: 1365\nepic: 2051\nlegendary: 3862\nexotic: 5680\n";

    @Test
    void theControl_aWellFormedFileLoads() throws IOException {
        File f = dir.resolve("durability.yml").toFile();
        Files.writeString(f.toPath(), SIX, StandardCharsets.UTF_8);
        assertEquals(1365, new DurabilityLoader(log()).load(f).maximumOf(Rarity.RARE));
    }

    @Test
    void anAbsentFileIsRefused() {
        lines.clear();
        String m = assertThrows(IllegalStateException.class,
                () -> new DurabilityLoader(log()).load(dir.resolve("nope.yml").toFile())).getMessage();
        assertTrue(m.contains("the file is absent"), m);
    }

    @Test
    void anUnknownKeyIsRefused() throws IOException {
        assertTrue(refused(SIX + "mythic: 9000\n").contains("unknown key 'mythic'"));
    }

    @Test
    void anUpperCaseKeyIsRefused() throws IOException {
        assertTrue(refused(SIX.replace("\ncommon: 596", "\nCommon: 596").replace("common: 596\n", "Common: 596\n"))
                .contains("unknown key 'Common'"));
    }

    @Test
    void aMissingRarityIsRefused() throws IOException {
        assertTrue(refused(SIX.replace("epic: 2051\n", "")).contains("epic is missing"));
    }

    @Test
    void aRarityTwiceIsRefused() throws IOException {
        // Bukkit's YAML load keeps the last of a repeated key silently (executed 2026-12-19: this row was green-less until
        // the loader read the text itself), so the refusal is the loader's own.
        assertTrue(refused(SIX + "rare: 1400\n").contains("'rare' is named twice"));
        assertTrue(refused(SIX.replace("common: 596\n", "common: 596\ncommon: 596\n")).contains("'common' is named twice"),
                "even with the same number");
    }

    @Test
    void aNumberBelowThreeIsRefused_andThreeLoads() throws IOException {
        assertTrue(refused(SIX.replace("rare: 1365", "rare: 2")).contains("rare's maximum must be a whole number of at least 3, got: 2"));
        File f = dir.resolve("durability.yml").toFile();
        Files.writeString(f.toPath(), SIX.replace("rare: 1365", "rare: 3"), StandardCharsets.UTF_8);
        assertEquals(3, new DurabilityLoader(log()).load(f).maximumOf(Rarity.RARE));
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
        assertTrue(refused("common: [596\n").contains("it does not parse"));
    }
}
