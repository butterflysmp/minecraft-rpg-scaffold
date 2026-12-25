package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * EVERY INDEXED GATE'S SCENARIO FILE, IN THE LOADER'S EXACT CASE (2026-12-07). {@link ScenarioLoader} reads
 * {@code "selftest/GATE-" + name + ".yml"} from the jar, and a jar entry's name is case-sensitive. On Windows the tests
 * load from {@code target/classes} through a case-blind filesystem, so a file named {@code GATE-ammo-tooltip-R.yml} for
 * the index name {@code ammo-tooltip-r} passed every local test and was refused on CI's Linux ("Refusing selftest:
 * selftest/GATE-ammo-tooltip-r.yml is not in the jar"): the first push of GATE-ammo-tooltip-R, {@code b39a5383}. A
 * directory LISTING keeps the names as stored, on Windows too, so the comparison here is exact on every machine.
 */
class ScenarioFileCaseTest {

    private static final Path SELFTEST = Path.of("src/main/resources/selftest");

    private static Set<String> filesAsStored() throws IOException {
        try (Stream<Path> s = Files.list(SELFTEST)) {
            return s.map(p -> p.getFileName().toString()).collect(Collectors.toSet());
        }
    }

    @Test
    void everyIndexedGatesScenarioFileExistsInExactlyTheLoadersCase() throws IOException {
        Set<String> stored = filesAsStored();
        List<String> gates = List.copyOf(ScenarioLoader.load(path -> ScenarioFileCaseTest.class.getClassLoader()
                .getResourceAsStream(path)).gates().keySet());
        assertEquals(105, gates.size(), "control: the 105 shipped gates were listed (eighth-update-r, 2026-12-24; eighth-update, 2026-12-24; seventh-update, 2026-12-22; sixth-update, 2026-12-20; fifth-update, 2026-12-20; fourth-update, 2026-12-19; third-update, 2026-12-18; solar-divergence, 2026-12-17; second-update, 2026-12-15; first-update, 2026-12-12; playtest, 2026-12-11; wolf-enchants, 2026-12-10; strength, 2026-12-08; summon-enchants, 2026-12-08; rideable-wolf-r, 2026-12-08; rideable-wolf, 2026-12-08; player-quiver-r, 2026-12-07; player-quiver, 2026-12-07; ammo-tooltip-r, 2026-12-07)");
        List<String> wrong = new ArrayList<>();
        for (String g : gates) {
            if (!stored.contains("GATE-" + g + ".yml")) wrong.add("GATE-" + g + ".yml");
        }
        assertEquals(List.of(), wrong, "a scenario file the jar's case-sensitive lookup would not find");
    }

    /** The control: the listing keeps the stored case, so the wrong case of a real file is NOT found. */
    @Test
    void control_theListingIsCaseExact() throws IOException {
        Set<String> stored = filesAsStored();
        assertEquals(true, stored.contains("GATE-slingshot-r2.yml"));
        assertEquals(false, stored.contains("GATE-SLINGSHOT-R2.yml"), "a case-blind lookup would have found this");
    }
}
