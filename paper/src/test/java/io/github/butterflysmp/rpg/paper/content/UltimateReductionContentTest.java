package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.DamageReductions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A6 (the seat's groundwork brief, 2026-12-15): THE NUMBER LIVES ONCE, in content/builds/melee.yml, as
 * {@code ultimate_damage_reduction}. The loader refuses it outside 0 to 1, refuses it in a class file that is not melee's,
 * and the reduction's door opens exactly the fraction the file carries.
 */
class UltimateReductionContentTest {

    private static final File SHIPPED = new File("src/main/resources/content");

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("UltimateReductionContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private void write(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
    }

    private PoolLoader load() {
        PoolLoader loader = new PoolLoader(log);
        loader.loadAll(dir.toFile(), id -> true, id -> true, id -> Optional.empty());
        return loader;
    }

    /**
     * THE FRACTION IS MELEE.YML'S: a fixture melee.yml carrying 0.5 (deliberately not the shipped 0.80, so a hard-coded
     * 0.80 anywhere on the path fails) reaches the loader's getter, and the door opens exactly that.
     */
    @Test
    void a6_theDoorOpensTheFractionMeleeYmlCarries() throws IOException {
        write("melee.yml", "class: melee\nactives: [sunder]\nultimate_damage_reduction: 0.5\n");
        PoolLoader loader = load();
        assertEquals(OptionalDouble.of(0.5), loader.meleeUltimateDamageReduction());
        DamageReductions reductions = new DamageReductions();
        reductions.bindUltimate(loader.meleeUltimateDamageReduction());
        UUID ben = UUID.randomUUID();
        assertTrue(reductions.openUltimate(ben));
        assertEquals(OptionalDouble.of(0.5), reductions.live(ben));
        assertTrue(warnings.stream().noneMatch(w -> w.contains("melee.yml") && w.contains("Skipping")), warnings.toString());
    }

    /** Absent from melee.yml, there is no fraction, and the door opens nothing. */
    @Test
    void a6_noKeyNoFraction() throws IOException {
        write("melee.yml", "class: melee\nactives: [sunder]\n");
        assertEquals(OptionalDouble.empty(), load().meleeUltimateDamageReduction());
    }

    /** A6: in another class's file, the key refuses that file by name; it is not read as melee's. */
    @Test
    void a6_theKeyInANonMeleeClassFileIsRefused() throws IOException {
        write("ranger.yml", "class: ranger\nactives: [recall]\nultimate_damage_reduction: 0.5\n");
        PoolLoader loader = load();
        assertTrue(warnings.stream().anyMatch(w -> w.contains("ranger.yml") && w.contains("ultimate_damage_reduction")
                && w.contains("accepted only in melee.yml")), warnings.toString());
        assertEquals(OptionalDouble.empty(), loader.meleeUltimateDamageReduction());
    }

    /** A6: outside 0 to 1, or not a number, melee.yml is refused by name. */
    @Test
    void a6_aValueOutsideZeroToOneOrNotANumberIsRefused() throws IOException {
        for (String bad : new String[]{"1.5", "-0.1", "lots"}) {
            warnings.clear();
            write("melee.yml", "class: melee\nactives: [sunder]\nultimate_damage_reduction: " + bad + "\n");
            PoolLoader loader = load();
            assertTrue(warnings.stream().anyMatch(w -> w.contains("melee.yml") && w.contains("ultimate_damage_reduction")),
                    bad + ": " + warnings);
            assertEquals(OptionalDouble.empty(), loader.meleeUltimateDamageReduction(), bad);
        }
    }

    /** A6, as shipped: melee.yml carries 0.80, through the real loader. */
    @Test
    void a6_theShippedMeleeYmlCarriesBensEightyPercent() {
        PoolLoader loader = new PoolLoader(log);
        loader.loadAll(new File(SHIPPED, "builds"), id -> true, id -> true, id -> Optional.empty());
        assertEquals(OptionalDouble.of(0.80), loader.meleeUltimateDamageReduction());
    }

    /** A6: no other shipped content file names the key: no ability file carries the number. */
    @Test
    void a6_noOtherShippedFileCarriesTheKey() throws IOException {
        List<String> carrying = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SHIPPED.toPath())) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).contains("ultimate_damage_reduction:")) {
                    carrying.add(SHIPPED.toPath().relativize(p).toString().replace('\\', '/'));
                }
            }
        }
        assertEquals(List.of("builds/melee.yml"), carrying, "the control and the claim: melee.yml is found, and only it");
    }
}
