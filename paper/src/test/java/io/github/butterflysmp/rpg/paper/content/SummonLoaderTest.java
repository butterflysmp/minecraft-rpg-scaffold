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
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D2 (the seat's 3a, 2026-11-24): the schema, the TEST-ONLY fixture, and each refusal, caused on purpose. */
class SummonLoaderTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "zombie", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private static final Path FIXTURE = Path.of("src", "test", "resources", "fixtures", "summons", "test_wolf.yml");

    @Test
    void theTestOnlyFixtureLoadsEveryNumber() throws IOException {
        Files.copy(FIXTURE, dir.resolve("test_wolf.yml"));
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(List.of(), warnings);
        SummonDefinition w = r.find("test_wolf").orElseThrow();
        assertEquals(new SummonDefinition("test_wolf", "wolf", "{owner}'s Wolf", 100, 20, 8, 30, 32, 48, 20, 100), w);
    }

    @Test
    void exactlyTheBoneWhistlesWolfShips() {
        // 3a said "no summon ships"; PR 5 (2026-11-25) ships one. Recount: ls content/summons/*.yml | wc -l = 1.
        SummonRegistry shipped = loader().loadAll(Path.of("src", "main", "resources", "content", "summons").toFile());
        assertEquals(List.of(), warnings, "the shipped file loads clean");
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, shipped.size(), "RESTATED 2026-12-22, the Beehive: + beehive_hive (ls content/summons/*.yml | wc -l = 5); RESTATED 2026-12-18, R2: + voidren_eye_guardian (ls content/summons/*.yml | wc -l = 4); 2026-12-01: + blaze_lantern_blaze; + mini_golem (3)");
        // 2026-12-08: Ben's rework, "100 -> 160", "20 -> 23", "B sounds good" (scale 1.6) and "2s" (cadence 40); was
        // 100, 20, no scale and 20. The numbers' own test is RideWolfNumbersTest.
        assertEquals(new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23,
                        java.util.OptionalDouble.of(1.6), new SummonDefinition.Guard(8, 30, 72, 48, 40, 100,
                        java.util.Optional.of(new SummonDefinition.Bite(3.0, 120, 1.0, "bone_whistle_bite")),
                        // RESTATED 2026-12-17: distance 10.0, BEN "10 blocks" (was 7.0, SEAT PLACEHOLDER 2026-12-08)
                        java.util.Optional.of(new SummonDefinition.Leap(10.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60, "bone_whistle_leap")),
                        java.util.Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, false)))),   // BEN 2026-12-15: cannot be knocked off
                shipped.find("bone_whistle_wolf").orElseThrow(), "Ben's 160 and 23, 8 and 30, 72 (G3), B and 2s; the seat's placeholders");
        assertEquals(0, loader().loadAll(dir.resolve("absent").toFile()).size(), "a missing directory is no summons");
    }

    private void refuses(String yaml, String why) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("bad.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bad.yml") && w.contains(why)), why + ": " + warnings);
    }

    private static String fixtureWith(String key, String value) throws IOException {
        StringBuilder out = new StringBuilder();
        for (String line : Files.readAllLines(FIXTURE)) {
            if (line.startsWith(key + ":")) {
                if (value != null) out.append(key).append(": ").append(value).append('\n');
            } else {
                out.append(line).append('\n');
            }
        }
        return out.toString();
    }

    @Test
    void eachRefusalIsCausedAndNamed() throws IOException {
        refuses(fixtureWith("entity", "dragonish"), "unknown entity 'dragonish'");
        refuses(fixtureWith("entity", "wolf") + "element: nature\n", "declares an element");   // E1
        refuses(fixtureWith("health", "0"), "health must be more than 0");
        refuses(fixtureWith("damage", "-5"), "damage must be more than 0");
        for (String key : SummonLoader.REQUIRED) {
            refuses(fixtureWith(key, null), "'" + key + "' is missing");
        }
        refuses(fixtureWith("attack_cadence_ticks", "20.5"), "must be a whole number of ticks");
        refuses(fixtureWith("give_up_range", "16"), "is below its trigger_radius");
        refuses(fixtureWith("teleport_back", "8"), "must be beyond its guard_radius");
    }
}
