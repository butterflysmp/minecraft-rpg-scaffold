package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 (the seat's brief, 2026-12-08): the guard's optional {@code leap:} block, each refusal CAUSED on a copy of a real file
 * and read by its words; and the SHIPPED wolf's leap through the real loader, its flight EXECUTED.
 */
class SummonLoaderLeapTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private static final Path FIXTURE = Path.of("src", "test", "resources", "fixtures", "summons", "test_wolf.yml");
    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");
    private static final String LEAP = "leap:\n  distance: 7.0\n  launch_up: 0.5\n  auto_min: 5.0\n  auto_max: 8.0\n"
            + "  auto_land_short: 1.5\n  auto_max_rise: 1.5\n  cooldown_ticks: 60\n  visual: bone_whistle_leap\n";

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderLeapTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private SummonRegistry load(String yaml) throws IOException {
        warnings.clear();
        try (var old = Files.list(dir)) { for (Path p : old.toList()) Files.delete(p); }
        Files.writeString(dir.resolve("bad.yml"), yaml);
        return loader().loadAll(dir.toFile());
    }

    private void refuses(String yaml, String why) throws IOException {
        SummonRegistry r = load(yaml);
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bad.yml") && w.contains(why)), why + ": " + warnings);
    }

    private static String wolf() throws IOException {
        return Files.readString(FIXTURE).replace("\r\n", "\n");
    }

    private static String without(String key) {
        return LEAP.replaceAll("(?m)^  " + key + ": .*\\n", "");
    }

    @Test
    void theShippedWolfsLeap_throughTheRealLoader_fliesFourteenTicks() {
        SummonDefinition wolf = loader().loadAll(SUMMONS.toFile()).find("bone_whistle_wolf").orElseThrow();
        assertEquals(List.of(), warnings);
        SummonDefinition.Leap leap = wolf.leap().orElseThrow();
        // RESTATED 2026-12-17 (W2, BEN: "10 blocks"): distance 10.0, was 7.0 (SEAT PLACEHOLDER 2026-12-08), whose held
        // speed was 0.5, "his jump: 7 in 14". Nothing else in the block moved.
        assertEquals(new SummonDefinition.Leap(10.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60, "bone_whistle_leap"), leap);
        int ticks = SummonLeap.flightTicks(leap, SummonLeap.VANILLA_GRAVITY);
        assertEquals(14, ticks, "executed: launch_up 0.5 under 0.08 (the distance does not move it)");
        assertEquals(0.7142857142857143, SummonLeap.heldSpeed(leap.distance(), ticks), 0.0,
                "his jump: 10 in 14, EXECUTED 2026-12-17 (read off a first run that held 0.0)");
        assertEquals(0.39285714285714285, SummonLeap.heldSpeed(7.0 - leap.autoLandShort(), ticks), 0.0,
                "its own leap at a target 7 away: 5.5 in 14");
        assertEquals(1.7088339133399502, SummonLeap.apex(leap.launchUp(), SummonLeap.VANILLA_GRAVITY), 0.0);
        assertEquals(0, SummonLeap.fallDamage(SummonLeap.apex(leap.launchUp(), SummonLeap.VANILLA_GRAVITY)));
    }

    /**
     * W2: the wolf's OWN leap is the auto_* numbers' alone, so moving his distance from 7.0 to 10.0 leaves its travel the
     * same at every distance it could be asked for, inside its band and out, on either side of its rise.
     */
    @Test
    void theShippedWolfsOwnLeap_travelsTheSameAtTenAsAtSeven() {
        SummonDefinition.Leap now = loader().loadAll(SUMMONS.toFile()).find("bone_whistle_wolf").orElseThrow().leap().orElseThrow();
        SummonDefinition.Leap atSeven = new SummonDefinition.Leap(7.0, now.launchUp(), now.autoMin(), now.autoMax(),
                now.autoLandShort(), now.autoMaxRise(), now.cooldownTicks(), now.visual());
        assertEquals(10.0, now.distance(), 0.0, "the fixture's two distances differ");
        int asked = 0;
        int leapt = 0;
        for (int i = 0; i <= 120; i++) {
            double d = i / 10.0;   // 0.0 to 12.0 blocks, a tenth apart: past both ends of [auto_min, auto_max]
            for (double rise : new double[] {-1.6, -1.5, 0.0, 1.5, 1.6}) {
                for (boolean seen : new boolean[] {true, false}) {
                    java.util.OptionalDouble a = SummonLeap.autoTravel(now, false, d, rise, () -> seen);
                    assertEquals(SummonLeap.autoTravel(atSeven, false, d, rise, () -> seen), a,
                            "d=" + d + " rise=" + rise + " seen=" + seen);
                    asked++;
                    if (a.isPresent()) leapt++;
                }
            }
        }
        assertEquals(1210, asked);
        assertEquals(93, leapt, "control: the grid reaches the band (EXECUTED 2026-12-17, read off a first run that held 0)");
    }

    @Test
    void aGuardWithALeapLoadsIt_andOneWithoutHasNone() throws IOException {
        SummonDefinition d = load(wolf() + LEAP).find("bad").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals(Optional.of(new SummonDefinition.Leap(7.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60, "bone_whistle_leap")), d.leap());
        assertEquals(Optional.empty(), d.bite(), "a leap without a bite");
        assertEquals(Optional.empty(), load(wolf()).find("bad").orElseThrow().leap(), "none: it never leaps");
    }

    @Test
    void eachMissingKeyIsRefusedByName() throws IOException {
        for (String key : List.of("distance", "launch_up", "auto_min", "auto_max", "auto_land_short", "auto_max_rise",
                "cooldown_ticks")) {
            refuses(wolf() + without(key), "'leap." + key + "' is missing or not a number");
        }
        refuses(wolf() + without("visual"), "'leap.visual' is missing; it names a visual");
        refuses(wolf() + LEAP.replace("cooldown_ticks: 60", "cooldown_ticks: 60.5"),
                "'leap.cooldown_ticks' must be a whole number of ticks");
        refuses(wolf() + "leap: 7\n", "'leap' must be a section of");
    }

    @Test
    void theOrderChecksAreTheRecordsAndNameTheirNumbers() throws IOException {
        refuses(wolf() + LEAP.replace("auto_min: 5.0", "auto_min: 9.0"), "leap.auto_min (9.0) must be at most leap.auto_max (8.0)");
        refuses(wolf() + LEAP.replace("auto_land_short: 1.5", "auto_land_short: 5.0"),
                "leap.auto_min - leap.auto_land_short must be more than 0");
        refuses(wolf() + LEAP.replace("distance: 7.0", "distance: 6.0"),
                "leap.auto_max - leap.auto_land_short (6.5) must be at most leap.distance (6.0)");
        refuses(wolf() + LEAP.replace("launch_up: 0.5", "launch_up: 0"), "leap.launch_up must be more than 0, was 0.0");
        refuses(wolf() + LEAP + "  damage: 5\n", "'leap.damage' is not a leap key");
    }

    @Test
    void aSentryOrAVanguardWithALeapIsRefusedByTheForeignKeyRule() throws IOException {
        String blaze = Files.readString(SUMMONS.resolve("blaze_lantern_blaze.yml")).replace("\r\n", "\n");
        String golem = Files.readString(SUMMONS.resolve("mini_golem.yml")).replace("\r\n", "\n");
        assertEquals(1, load(blaze).size(), "control");
        refuses(blaze + LEAP, "declares 'leap', which only a guard has; this summon is a sentry");
        refuses(golem + LEAP, "declares 'leap', which only a guard has; this summon is a vanguard");
    }
}
