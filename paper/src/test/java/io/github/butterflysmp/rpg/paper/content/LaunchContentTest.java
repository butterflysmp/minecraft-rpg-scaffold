package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1, L4 (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15): a window's {@code launch:} block, in Ben's
 * units. Fixtures only: no shipped ability uses a window (WindowCastContentTest).
 */
class LaunchContentTest {

    /** The fixture the report shows: Ben's numbers. Not shipped. */
    static final String FIXTURE = """
            id: launch_fixture
            element: fire
            cooldown_ticks: 7200
            cost:
              resource: strength
              amount: 70
            cast:
              type: window
              duration_ticks: 200
              charges: 3
              bar_color: red
              launch:
                height_blocks: 8.0
                float_ticks: 30
                float_sink_blocks: 2.0
                float_steer_blocks: 2.0
            on_hit: []
            """;

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("LaunchContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private Optional<io.github.butterflysmp.rpg.core.ability.AbilityDefinition> load(String yaml) throws IOException {
        Files.writeString(dir.resolve("launch_fixture.yml"), yaml, StandardCharsets.UTF_8);
        return new AbilityLoader(log).loadAll(dir.toFile()).find("launch_fixture");
    }

    @Test
    void theFixtureParsesBensUnits() throws IOException {
        CastSpec.Window w = (CastSpec.Window) load(FIXTURE).orElseThrow().cast();
        assertEquals(new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0), w.launch());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test
    void everyKeyOfTheBlockIsRequired() throws IOException {
        for (String key : new String[]{"height_blocks", "float_ticks", "float_sink_blocks", "float_steer_blocks"}) {
            warnings.clear();
            String yaml = FIXTURE.lines().filter(l -> !l.trim().startsWith(key + ":")).reduce("", (a, b) -> a + b + "\n");
            assertTrue(load(yaml).isEmpty(), key);
            assertTrue(warnings.stream().anyMatch(w -> w.contains("launch." + key)), key + " " + warnings);
        }
    }

    /** A steer no float can give is refused by name at load, not found at the cast. */
    @Test
    void anUnreachableSteerIsRefusedAtLoad() throws IOException {
        assertTrue(load(FIXTURE.replace("float_steer_blocks: 2.0", "float_steer_blocks: 9.5")).isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("9.5 cannot be reached")), warnings.toString());
    }

    @Test
    void aWindowWithNoLaunchBlockHasNone() throws IOException {
        String none = FIXTURE.substring(0, FIXTURE.indexOf("  launch:")) + "on_hit: []\n";
        assertEquals(null, ((CastSpec.Window) load(none).orElseThrow().cast()).launch());
    }
}
