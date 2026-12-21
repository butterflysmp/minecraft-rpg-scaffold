package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A WALL BLOCKS A BLAST FUNGUS BLAST, AS SHIPPED (Ben, 2026-12-20: "Yes, walls block it"; the seat's brief W2 and W7). The
 * shipped {@code blast_fungus.yml} burst and {@code cluster_bombs.yml}'s block both say {@code needs_sight: true}; NO
 * other shipped content file says {@code needs_sight} at all (he did not choose "Yes, for every blast"); and the two
 * loaders read the key as optional, default false, refusing anything but a YAML boolean.
 */
class BlastFungusSightContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    /** A YAML line that IS the key (indent, the key, a colon), never a comment that mentions it. */
    private static final Pattern KEY = Pattern.compile("^\\s*-?\\s*needs_sight\\s*:");

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("BlastFungusSightContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    @Test
    void theShippedBlastFungusBurstNeedsSight() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry w = new WeaponLoader(quiet(warnings)).loadAll(new File(CONTENT, "weapons"));
        WeaponDefinition fungus = w.find("blast_fungus").orElseThrow(() -> new AssertionError("no blast_fungus: " + warnings));
        List<EffectSpec.Burst> bursts = fungus.triggers().stream().flatMap(t -> t.ability().onHit().stream())
                .filter(e -> e instanceof EffectSpec.Burst).map(e -> (EffectSpec.Burst) e).toList();
        assertEquals(1, bursts.size(), "its one burst");
        assertTrue(bursts.getFirst().needsSight(), "BEN 2026-12-20: \"Yes, walls block it\"");
    }

    @Test
    void theShippedClusterBombsBigBlastNeedsSight() {
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        WeaponRegistry w = new WeaponLoader(log).loadAll(new File(CONTENT, "weapons"));
        var elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        EnchantRegistry e = EnchantLoader.withWeapons(log, id -> elements.find(id).isPresent(), w::find, false)
                .loadAll(new File(CONTENT, "enchants"));
        EnchantDefinition c = e.find("cluster_bombs").orElseThrow(() -> new AssertionError("no cluster_bombs: " + warnings));
        var b = assertInstanceOf(EnchantBehaviour.ClusterBombs.class, c.behaviour());
        assertTrue(b.needsSight(), "BEN 2026-12-20: \"Yes, walls block it\", the big blast too");
    }

    /** Every shipped content file that says needs_sight: exactly the two. */
    @Test
    void noOtherShippedContentFileSaysTheKey() throws IOException {
        TreeSet<String> saying = new TreeSet<>();
        int[] scanned = {0};
        try (Stream<Path> files = Files.walk(CONTENT.toPath())) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                scanned[0]++;
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    if (KEY.matcher(line).find()) saying.add(CONTENT.toPath().relativize(p).toString().replace('\\', '/'));
                }
            }
        }
        assertTrue(scanned[0] > 100, "the control: the scan read the content tree, " + scanned[0] + " files");
        // RESTATED 2026-12-21 (Fragmentation, update 7): + enchants/fragmentation.yml, on Ben's own "Yes, walls block it" for
        // Fragmentation. Still no blast outside the Blast Fungus says the key.
        assertEquals(new TreeSet<>(List.of("enchants/cluster_bombs.yml", "enchants/fragmentation.yml", "weapons/blast_fungus.yml")), saying,
                "only the Blast Fungus and its Cluster Bombs (Ben did not choose \"Yes, for every blast\")");
    }

    /** The scan's matcher: it sees the key as authored, and not a comment about it. */
    @Test
    void theScanSeesTheKeyAndNotProseAboutIt() {
        assertTrue(KEY.matcher("        needs_sight: true").find());
        assertTrue(KEY.matcher("  needs_sight: true").find());
        assertTrue(KEY.matcher("      - needs_sight: false").find());
        assertFalse(KEY.matcher("        # needs_sight: true").find());
        assertFalse(KEY.matcher("  # a burst that says needs_sight: true").find());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // THE LOADER ROWS. AbilitySchema reads `type: burst`; EnchantLoader reads the cluster_bombs block.
    // ---------------------------------------------------------------------------------------------------------------

    private static List<EffectSpec> onHit(String yaml) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(yaml);
        @SuppressWarnings("unchecked")
        List<Map<?, ?>> raw = (List<Map<?, ?>>) (List<?>) y.getMapList("on_hit");
        return AbilitySchema.parseEffects(raw);
    }

    private static String burst(String extra) {
        return String.join("\n", "on_hit:", "  - type: burst", "    radius: 2.25", extra,
                "    effects:", "      - type: damage", "        amount: 55", "        element: nature", "");
    }

    @Test
    void aBurstReadsTheKeyAndDefaultsToFalse() throws Exception {
        assertTrue(((EffectSpec.Burst) onHit(burst("    needs_sight: true")).getFirst()).needsSight());
        assertFalse(((EffectSpec.Burst) onHit(burst("    needs_sight: false")).getFirst()).needsSight());
        assertFalse(((EffectSpec.Burst) onHit(burst("")).getFirst()).needsSight(), "absent: false, every burst as before");
    }

    @Test
    void aBurstRefusesANonBooleanKey() {
        for (String bad : List.of("\"true\"", "1", "walls", "[true]")) {
            var ex = assertThrows(IllegalArgumentException.class, () -> onHit(burst("    needs_sight: " + bad)), bad);
            assertTrue(ex.getMessage().contains("Effect 'burst' field 'needs_sight' must be true or false"), ex.getMessage());
        }
    }

    @Test
    void aNestedBurstRefusesTheKey() {
        String yaml = String.join("\n", "on_hit:", "  - type: throw_embers", "    angles_degrees: [0]", "    speed: 0.6",
                "    launch_lift: 0.25", "    item: blaze_powder", "    fuse_ticks: 20", "    burst:", "      radius: 4",
                "      needs_sight: true", "      effects:", "        - type: damage", "          amount: 8",
                "          element: fire", "");
        var ex = assertThrows(IllegalArgumentException.class, () -> onHit(yaml));
        assertTrue(ex.getMessage().contains("not on a nested burst"), ex.getMessage());
        assertDoesNotThrow(() -> onHit(yaml.replace("      needs_sight: true\n", "")), "the control: without the key it loads");
    }

    private static final String BOMBS = String.join("\n", "display_name: \"X\"", "max_level: 1", "effect: cluster_bombs",
            "class: universal", "weapon: blast_fungus", "cluster_bombs:", "  damage_by_level: [55]", "  element: nature",
            "  radius: 3.25", "  split_count: 3", "  split_distance: 2.5", "  split_fuse_ticks: 20", "  split_lift: 0.25", "");

    private static EnchantRegistry enchants(Logger log, File dir) {
        WeaponRegistry w = new WeaponLoader(log).loadAll(new File(CONTENT, "weapons"));
        var elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        return EnchantLoader.withWeapons(log, id -> elements.find(id).isPresent(), w::find, false).loadAll(dir);
    }

    @Test
    void theClusterBombsBlockReadsTheKeyDefaultsToFalseAndRefusesANonBoolean(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("absent.yml"), BOMBS, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("yes.yml"), BOMBS + "  needs_sight: true\n", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("bad.yml"), BOMBS + "  needs_sight: walls\n", StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(quiet(warnings), dir.toFile());
        assertFalse(((EnchantBehaviour.ClusterBombs) r.find("absent").orElseThrow().behaviour()).needsSight(),
                "absent: false");
        assertTrue(((EnchantBehaviour.ClusterBombs) r.find("yes").orElseThrow().behaviour()).needsSight());
        assertTrue(r.find("bad").isEmpty(), "refused");
        assertTrue(warnings.stream().anyMatch(m -> m.contains("bad") && m.contains("needs_sight: 'walls'; it must be true"
                + " or false")), warnings.toString());
    }
}
