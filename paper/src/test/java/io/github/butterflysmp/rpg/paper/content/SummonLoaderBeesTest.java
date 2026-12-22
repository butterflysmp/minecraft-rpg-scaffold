package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HIVE'S BEES BLOCK THROUGH THE REAL LOADER (u7/be-bees, the seat's brief of 2026-12-22, B1, B2, B6, B9): the shipped
 * hive loads exactly the numbers its file declares, and each way a bees block can be wrong is refused by its text.
 */
class SummonLoaderBeesTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderBeesTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private static final Path SHIPPED = Path.of("src", "main", "resources", "content", "summons");

    @Test
    void theShippedHiveLoadsItsBees_exactlyTheFilesNumbers() {
        SummonRegistry r = loader().loadAll(SHIPPED.toFile());
        assertEquals(List.of(), warnings);
        SummonDefinition.Hive hive = r.find("beehive_hive").orElseThrow().hive();
        SummonDefinition bee = new SummonDefinition("beehive_hive_bee", "bee", "{owner}'s Bee", 60, 8, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100), false);
        assertEquals(new SummonDefinition.Hive(600, 24, 10, 8, "bee_nest",
                Optional.of(new SummonDefinition.Bees(bee, 120, 12, 4, 600))), hive);
        assertEquals(Optional.empty(), r.find("beehive_hive_bee"), "the bee is no summon of its own");
    }

    private static final String HEAD = """
            kind: hive
            entity: pig
            health: 250
            life_ticks: 600
            lure_radius: 24
            lure_period_ticks: 10
            ground_drop: 8
            look_block: bee_nest
            """;

    private static final String BEE = """
              bee:
                entity: bee
                health: 60
                damage: 8
                attack_cadence_ticks: 40
                guard_radius: 8
                trigger_radius: 30
                give_up_range: 72
                teleport_back: 48
                damaged_window_ticks: 100
            """;

    private String refusal(String body) throws IOException {
        warnings.clear();
        Path d = Files.createTempDirectory(dir, "h");
        Files.writeString(d.resolve("h.yml"), HEAD + body);
        SummonRegistry r = loader().loadAll(d.toFile());
        assertEquals(0, r.all().size(), "refused: " + body);
        return String.join(" | ", warnings);
    }

    @Test
    void eachWrongBeesBlockIsRefusedByItsText() throws IOException {
        String numbers = "bees:\n  every_ticks: 120\n  guard_radius: 12\n  hover_radius: 4\n  linger_ticks: 600\n";
        assertTrue(refusal(numbers).contains("bees declares no 'bee' block"));
        assertTrue(refusal(numbers.replace("  linger_ticks: 600\n", "") + BEE)
                .contains("bees 'linger_ticks' is missing or not a number; it has no default"));
        assertTrue(refusal(numbers.replace("every_ticks: 120", "every_ticks: 120.5") + BEE)
                .contains("bees 'every_ticks' must be a whole number of ticks, was 120.5"));
        assertTrue(refusal(numbers + "  colour: 1\n" + BEE)
                .contains("bees declares 'colour', which a hive's bees block does not have"));
        assertTrue(refusal(numbers + BEE + "    kind: sentry\n").contains("a hive's bee must be a guard"));
        assertTrue(refusal(numbers + BEE.replace("entity: bee", "entity: cow")).contains("unknown entity 'cow'"));
        assertTrue(refusal(numbers + BEE + "    bite:\n      reach: 3\n      arc_degrees: 120\n      vertical: 1\n"
                + "      visual: v\n").contains("a hive's bee declares a ride, a bite or a leap; a bee has none"));
        assertTrue(refusal("bees: 3\n").contains("'bees' must be a block"));
        // A5 (the Beehive's amendment 1, 2026-12-22): an entity the server knows that is no bee (the hatch makes a Bee).
        assertTrue(refusal(numbers + BEE.replace("entity: bee", "entity: wolf"))
                .contains("a hive's bee declares entity: wolf; a hive hatches bees only (entity: bee)"));
        // the control: the same text with every key right loads
        warnings.clear();
        Path d = Files.createTempDirectory(dir, "ok");
        Files.writeString(d.resolve("h.yml"), HEAD + numbers + BEE);
        assertEquals(1, loader().loadAll(d.toFile()).all().size(), String.join(" | ", warnings));
    }
}
