package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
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
 * R1 (the seat's brief, PR 4, 2026-12-08): the guard's optional {@code ride:} block, each refusal CAUSED on a copy of a
 * real file and read by its words; and the SHIPPED wolf's ride through the real loader, its tick speed EXECUTED.
 */
class SummonLoaderRideTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private static final Path FIXTURE = Path.of("src", "test", "resources", "fixtures", "summons", "test_wolf.yml");
    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");
    private static final String RIDE = "ride:\n  speed: 7.0\n  step_height: 1.0\n  notice_ticks: 60\n";

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderRideTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem")::contains);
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
        return RIDE.replaceAll("(?m)^  " + key + ": .*\\n", "");
    }

    @Test
    void theShippedWolfsRide_throughTheRealLoader_isPointThreeFiveATick() {
        SummonDefinition wolf = loader().loadAll(SUMMONS.toFile()).find("bone_whistle_wolf").orElseThrow();
        assertEquals(List.of(), warnings);
        SummonDefinition.Ride ride = wolf.ride().orElseThrow();
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, false), ride, "BEN 2026-12-15: he cannot be knocked off");
        assertEquals(0.35, SummonRide.steer(-90, new SummonRide.Input(true, false, false, false, false),
                ride.speed()).x(), 1e-12, "executed: 7.0 a second, forward at yaw -90, is +x 0.35 a tick");
    }

    @Test
    void aGuardWithARideLoadsIt_andOneWithoutHasNone() throws IOException {
        SummonDefinition d = load(wolf() + RIDE).find("bad").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals(Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60)), d.ride());
        assertEquals(Optional.empty(), d.leap(), "a ride without a leap");
        assertEquals(Optional.empty(), load(wolf()).find("bad").orElseThrow().ride(), "none: it cannot be mounted");
    }

    @Test
    void eachMissingKeyIsRefusedByName() throws IOException {
        for (String key : List.of("speed", "step_height", "notice_ticks")) {
            refuses(wolf() + without(key), "'ride." + key + "' is missing or not a number");
        }
        refuses(wolf() + RIDE.replace("notice_ticks: 60", "notice_ticks: 60.5"),
                "'ride.notice_ticks' must be a whole number of ticks");
        refuses(wolf() + "ride: 7\n", "'ride' must be a section of");
        refuses(wolf() + RIDE + "  flying: true\n", "'ride.flying' is not a ride key");
        refuses(wolf() + RIDE.replace("speed: 7.0", "speed: 0"), "ride.speed must be more than 0, was 0.0");
    }

    /** K2 (summon/a-no-knock-off, 2026-12-15): the one optional key, both ways, and its refusal by name. */
    @Test
    void theKnockOffSetting_loadsBothWays_defaultsToToday_andRefusesANonBoolean() throws IOException {
        assertEquals(Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, false)),
                load(wolf() + RIDE + "  can_be_knocked_off: false\n").find("bad").orElseThrow().ride());
        assertEquals(List.of(), warnings);
        assertEquals(Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, true)),
                load(wolf() + RIDE + "  can_be_knocked_off: true\n").find("bad").orElseThrow().ride());
        assertTrue(load(wolf() + RIDE).find("bad").orElseThrow().ride().orElseThrow().canBeKnockedOff(),
                "not authored: he can be knocked off, as before");
        refuses(wolf() + RIDE + "  can_be_knocked_off: 0\n", "'ride.can_be_knocked_off' must be true or false, was 0");
        refuses(wolf() + RIDE + "  can_be_knocked_off: never\n", "'ride.can_be_knocked_off' must be true or false, was never");
    }

    @Test
    void aSentryOrAVanguardWithARideIsRefusedByTheForeignKeyRule() throws IOException {
        String blaze = Files.readString(SUMMONS.resolve("blaze_lantern_blaze.yml")).replace("\r\n", "\n");
        String golem = Files.readString(SUMMONS.resolve("mini_golem.yml")).replace("\r\n", "\n");
        assertEquals(1, load(golem).size(), "control");
        refuses(blaze + RIDE, "declares 'ride', which only a guard has; this summon is a sentry");
        refuses(golem + RIDE, "declares 'ride', which only a guard has; this summon is a vanguard");
    }
}
