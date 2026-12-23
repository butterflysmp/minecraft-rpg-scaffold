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
import java.util.OptionalDouble;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M2 (the Blaze Lantern brief, the seat, 2026-12-01): A SUMMON DECLARES ITS KIND. The shipped Blaze loads every number;
 * each refusal of the sentry schema is CAUSED on a copy of the shipped file and read by its words; a key of the other
 * kind is refused both ways; the wolf's file (no {@code kind:}) is still a guard.
 */
class SummonLoaderSentryTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderSentryTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private static final Path SHIPPED = Path.of("src", "main", "resources", "content", "summons");
    private static final Path BLAZE = SHIPPED.resolve("blaze_lantern_blaze.yml");
    private static final Path WOLF = SHIPPED.resolve("bone_whistle_wolf.yml");

    /**
     * Exactly the numbers the file declares, each with whose it is (the summon file's comments). RESTATED 2026-12-17 (the
     * seat's brief "J", J4): + the ride, speed 7.0, step 1.0, notice 60, no knock-off, fly rise 0.11 and sink 0.19 (SEAT
     * PLACEHOLDERS 2026-12-17); until then the fourteen-number sentry, with no ride.
     *
     * <p>RESTATED 2026-12-19 (the seat's brief for the Blaze Lantern's polish): scale 0.5 -> 1.0 (B1, BEN), bolt_speed
     * 1.2 -> 1.8 (B2, BEN), + the bolt body fire_charge at 0.6 (B3, SEAT PLACEHOLDERS) and + the ride's fireball (B5: 60,
     * 3 and 100 BEN's; 1.8, 24, fire_charge, 2.0 and the three visuals SEAT PLACEHOLDERS).
     *
     * <p>RESTATED 2026-12-19 (the seat's brief for the blaze's burst range): the sentry's range 24 -> 35, BEN: "change the
     * range of the blaze lanterns 3 shot burst attack to 35 blocks". The fireball's own range stays 24.
     */
    static SummonDefinition shippedBlaze() {
        return new SummonDefinition("blaze_lantern_blaze", "blaze", "{owner}'s Blaze", 160, 30, OptionalDouble.of(1.0),
                new SummonDefinition.Sentry(3, 50, 4, 20, 12, 35, 1.8, 4, 1.5, 2.0, 0.6, 16,
                        "blaze_lantern_bolt_trail", "blaze_lantern_shot",
                        java.util.Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, false,
                                java.util.Optional.of(new SummonDefinition.Fly(0.11, 0.19)),
                                java.util.Optional.of(shippedFireball()),
                                java.util.Optional.of(shippedTrain()))),   // RESTATED 2026-12-22 (Blaze Train, X2): + the ride's train
                        java.util.Optional.of(new SummonDefinition.BoltBody("fire_charge", 0.6))));
    }

    /** X2 (2026-12-22): the shipped ride.train, every value: 40, 80, 10.0 and 320 BEN's; 1.5 and the two visuals SEAT PLACEHOLDERS. */
    static SummonDefinition.Train shippedTrain() {
        return new SummonDefinition.Train(40, 80, 10.0, 320, 1.5, "blaze_lantern_fireball_cast", "blaze_lantern_fireball_burst");
    }

    /** B5 (2026-12-19): the shipped ride.fireball, every value. RESTATED 2026-12-22 (the Fireball enchant, W2): no damage, which left the file. */
    static SummonDefinition.Fireball shippedFireball() {
        return new SummonDefinition.Fireball(3, 100, 1.8, 24, "fire_charge", 2.0, "blaze_lantern_fireball_trail",
                "blaze_lantern_fireball_cast", "blaze_lantern_fireball_burst");
    }

    @Test
    void theShippedBlazeLoadsEveryNumber_andIsASentry() {
        SummonRegistry r = loader().loadAll(SHIPPED.toFile());
        assertEquals(List.of(), warnings, "both shipped files load clean");
        assertEquals(shippedBlaze(), r.find("blaze_lantern_blaze").orElseThrow());
        SummonDefinition wolf = r.find("bone_whistle_wolf").orElseThrow();
        assertTrue(wolf.kind() instanceof SummonDefinition.Guard, "no kind: key is a guard");
        // 2026-12-08: the wolf now authors scale: 1.6 (Ben's B), so no shipped summon is left without one. The absent
        // key's reading (no scale: key is no scale) is held by SummonLoaderTest.theTestOnlyFixtureLoadsEveryNumber.
        assertEquals(OptionalDouble.of(1.6), wolf.scale(), "the wolf's scale: key, Ben's B");
    }

    private void refuses(String yaml, String why) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("bad.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bad.yml") && w.contains(why)), why + ": " + warnings);
    }

    /** The file with one key's line replaced (or removed, {@code value} null), comments and all kept. */
    private static String with(Path file, String key, String value) throws IOException {
        StringBuilder out = new StringBuilder();
        boolean found = false;
        for (String line : Files.readAllLines(file)) {
            if (line.startsWith(key + ":")) {
                found = true;
                if (value != null) out.append(key).append(": ").append(value).append('\n');
            } else {
                out.append(line).append('\n');
            }
        }
        if (!found) throw new IllegalStateException("the fixture has no '" + key + "' line: the row would be hollow");
        return out.toString();
    }

    @Test
    void eachSentryRefusalIsCausedAndNamed() throws IOException {
        refuses(with(BLAZE, "kind", "turret"), "unknown kind 'turret'");
        for (String key : SummonLoader.SENTRY_REQUIRED) {
            refuses(with(BLAZE, key, null), "'" + key + "' is missing");
        }
        for (String key : SummonLoader.SENTRY_VISUALS) {
            refuses(with(BLAZE, key, null), "'" + key + "' is missing; it names a visual");
        }
        refuses(with(BLAZE, "burst_every_ticks", "50.5"), "must be a whole number of ticks");
        refuses(with(BLAZE, "burst_shots", "2.5"), "must be a whole number of shots");
        refuses(with(BLAZE, "scale", "big"), "'scale' is not a number");
        refuses(with(BLAZE, "scale", "0"), "scale must be more than 0");
        // the record's own refusal reaches the file. 2026-12-19: 40 (was 30), since the shipped range is now 35 (Ben: "change
        // the range of the blaze lanterns 3 shot burst attack to 35 blocks") and 30 is no longer beyond it.
        refuses(with(BLAZE, "prefer_radius", "40"), "is beyond its range");
    }

    @Test
    void aKeyOfTheOtherKind_isRefused_bothWays() throws IOException {
        for (String key : SummonLoader.GUARD_ONLY) {
            refuses(Files.readString(BLAZE) + key + ": 8\n", "declares '" + key + "', which only a guard");
        }
        for (String key : SummonLoader.SENTRY_ONLY) {
            refuses(Files.readString(WOLF) + key + ": 8\n", "declares '" + key + "', which only a sentry");
        }
    }

    @Test
    void theKeyListsAreDisjointExceptWhatBothKindsDeclare() {
        // teleport_back, health and damage belong to both; nothing else may sit in a kind's required list and in the
        // OTHER kind's only-list, or a valid file would be refused.
        for (String k : SummonLoader.SENTRY_REQUIRED) assertTrue(!SummonLoader.GUARD_ONLY.contains(k), k);
        for (String k : SummonLoader.REQUIRED) assertTrue(!SummonLoader.SENTRY_ONLY.contains(k), k);
        assertTrue(SummonLoader.REQUIRED.contains("teleport_back") && SummonLoader.SENTRY_REQUIRED.contains("teleport_back"));
    }
}
