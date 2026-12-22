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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R2 (the seat's brief, 2026-12-18): THE VOIDREN EYE'S EYE, a WATCHER. The shipped file loads every number; each refusal
 * of the watcher schema is CAUSED on a copy of the shipped file and read by its words; a key of another kind, a ride among
 * them, is refused by name; the new optional {@code silent} key is a boolean, absent is false.
 */
class SummonLoaderWatcherTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderWatcherTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private static final Path SHIPPED = Path.of("src", "main", "resources", "content", "summons");
    private static final Path EYE = SHIPPED.resolve("voidren_eye_guardian.yml");

    /** Exactly the numbers the file declares (every one a SEAT PLACEHOLDER 2026-12-18 but the scale, Ben's eighth). */
    static SummonDefinition shippedEye() {
        return new SummonDefinition("voidren_eye_guardian", "guardian", "{owner}'s Voidren Eye", 160, 44,
                OptionalDouble.of(0.147),
                new SummonDefinition.Watcher(1.5, 2.6, 120, 0.6, 8, 24, 60, 100, 0.8, 0.4,
                        "voidren_eye_beam", "voidren_eye_beam"),
                true);
    }

    @Test
    void theShippedEyeLoadsEveryNumber_isAWatcher_andIsSilent() {
        SummonRegistry r = loader().loadAll(SHIPPED.toFile());
        assertEquals(List.of(), warnings, "every shipped file loads clean");
        SummonDefinition eye = r.find("voidren_eye_guardian").orElseThrow();
        assertEquals(shippedEye(), eye);
        assertTrue(eye.kind() instanceof SummonDefinition.Watcher);
        assertTrue(eye.silent(), "silent: true");
        assertFalse(eye.ride().isPresent(), "not ridable: no ride (Ben: 'Not ridable')");
        for (String other : List.of("bone_whistle_wolf", "blaze_lantern_blaze", "mini_golem")) {
            assertFalse(r.find(other).orElseThrow().silent(), other + ": no silent key, so not silent (absent is false)");
        }
    }

    /** Ben: "about an 8th of a block tall". A guardian is 0.85 tall (READ, javap of the 26.3 jar, EntityTypes). */
    @Test
    void theScaleIsAnEighthOfABlockOverAGuardiansHeight() {
        double guardianHeight = 0.85;
        assertEquals(0.14705882352941177, 0.125 / guardianHeight, 0.0, "executed");
        assertEquals(0.147, Math.round(0.125 / guardianHeight * 1000) / 1000.0, 0.0, "to three decimals");
        assertEquals(0.12494999999999999, 0.147 * guardianHeight, 0.0, "its height, executed");
        assertTrue(0.147 >= 0.0625, "the scale attribute's minimum (READ: 0.0625) admits it");
        assertEquals(0.147, shippedEye().scale().getAsDouble(), 0.0);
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
    void eachWatcherRefusalIsCausedAndNamed() throws IOException {
        for (String key : SummonLoader.WATCHER_REQUIRED) {
            refuses(with(EYE, key, null), "'" + key + "' is missing or not a number");
        }
        for (String key : SummonLoader.WATCHER_VISUALS) {
            refuses(with(EYE, key, null), "'" + key + "' is missing; it names a visual");
        }
        refuses(with(EYE, "beam_every_ticks", "60.5"), "'beam_every_ticks' must be a whole number of ticks");
        refuses(with(EYE, "orbit_period_ticks", "120.5"), "'orbit_period_ticks' must be a whole number of ticks");
        refuses(with(EYE, "damaged_window_ticks", "100.5"), "'damaged_window_ticks' must be a whole number of ticks");
        refuses(with(EYE, "silent", "\"yes\""), "'silent' must be true or false");
        refuses(with(EYE, "silent", "1"), "'silent' must be true or false");
        refuses(with(EYE, "entity", "elder_guardian"), "unknown entity 'elder_guardian'");
        // the record's own refusals reach the file, each by its words
        refuses(with(EYE, "orbit_radius", "0"), "orbit_radius must be more than 0");
        refuses(with(EYE, "teleport_back", "2"), "is not inside its teleport_back 2.0");
        refuses(with(EYE, "push_lift", "-0.1"), "push_lift must be 0 or more");
    }

    /** A watcher's file that declares a ride is REFUSED by name: the Eye can never be mounted, and never silently. */
    @Test
    void aRideOnAWatcher_isRefusedByName_neverIgnored() throws IOException {
        refuses(Files.readString(EYE) + "ride:\n  speed: 7.0\n", "declares 'ride', which only a guard or a sentry has; this summon is a watcher");
    }

    @Test
    void aKeyOfAnotherKind_isRefused_andTheWatchersKeysAreRefusedElsewhere() throws IOException {
        refuses(Files.readString(EYE) + "guard_radius: 8\n", "declares 'guard_radius', which only a guard or a vanguard has; this summon is a watcher");
        refuses(Files.readString(EYE) + "burst_shots: 3\n", "declares 'burst_shots', which only a sentry has; this summon is a watcher");
        refuses(Files.readString(EYE) + "knock_up: 1.0\n", "declares 'knock_up', which only a vanguard has; this summon is a watcher");
        refuses(Files.readString(SHIPPED.resolve("blaze_lantern_blaze.yml")) + "orbit_radius: 1.5\n",
                "declares 'orbit_radius', which only a watcher has; this summon is a sentry");
        refuses(Files.readString(SHIPPED.resolve("bone_whistle_wolf.yml")) + "push_lift: 0.4\n",
                "declares 'push_lift', which only a watcher has; this summon is a guard");
        refuses(Files.readString(EYE) + "element: void\n", "declares an element");
    }

    /** silent is no kind's own key: every kind may declare it, so it is never foreign. */
    @Test
    void silentIsForeignToNoKind() {
        for (String kind : List.of("guard", "sentry", "vanguard", "watcher")) {
            assertEquals(java.util.Optional.empty(), SummonLoader.foreign(kind, SummonLoader.SILENT_KEY), kind);
        }
    }
}
