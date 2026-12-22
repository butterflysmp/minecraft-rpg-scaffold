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

    /**
     * RESTATED 2026-12-17 (the seat's brief "J", J1: a sentry may declare a ride). Until then this was
     * {@code aSentryOrAVanguardWithARideIsRefusedByTheForeignKeyRule}, and read
     * {@code refuses(blaze + RIDE, "declares 'ride', which only a guard has; this summon is a sentry")} and the golem's
     * {@code "... which only a guard has; this summon is a vanguard"}. A sentry's walked ride is now refused for its missing
     * fly (below, and {@code j1_*}); a vanguard's is still refused by the foreign-key rule, which now names both owners.
     */
    @Test
    void aVanguardWithARideIsRefusedByTheForeignKeyRule_naming_aGuardOrASentry() throws IOException {
        String golem = Files.readString(SUMMONS.resolve("mini_golem.yml")).replace("\r\n", "\n");
        assertEquals(1, load(golem).size(), "control");
        refuses(golem + RIDE, "declares 'ride', which only a guard or a sentry has; this summon is a vanguard");
    }

    // ---------------------------------------------------------------------------------------------- J1: a sentry's ride

    private static final String FLY = "  fly:\n    rise: 0.11\n    sink: 0.19\n";

    /** The shipped blaze with its own ride block cut off, so a test can append a ride of its own. */
    private static String blazeWithoutRide() throws IOException {
        String blaze = Files.readString(SUMMONS.resolve("blaze_lantern_blaze.yml")).replace("\r\n", "\n");
        int at = blaze.indexOf("\nride:");
        assertTrue(at > 0, "control: the shipped blaze declares a ride");
        return blaze.substring(0, at + 1);
    }

    @Test
    void j1_aSentryWithAFullRideLoadsIt() throws IOException {
        SummonDefinition d = load(blazeWithoutRide() + RIDE + FLY).find("bad").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals(Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, true,
                Optional.of(new SummonDefinition.Fly(0.11, 0.19)))), d.ride());
        assertEquals(1, load(blazeWithoutRide()).size(), "control: the blaze without a ride still loads");
        assertEquals(Optional.empty(), load(blazeWithoutRide()).find("bad").orElseThrow().ride(), "and has none");
    }

    @Test
    void j1_aSentrysRideWithoutFlyIsRefusedByName() throws IOException {
        refuses(blazeWithoutRide() + RIDE, "'ride.fly' is missing; a sentry's ride flies and declares [rise, sink]");
        refuses(blazeWithoutRide() + RIDE + "  fly: 3\n", "'ride.fly' must be a section of [rise, sink]");
    }

    @Test
    void j1_aGuardsRideWithFlyIsRefusedByName() throws IOException {
        refuses(wolf() + RIDE + FLY, "'ride.fly' is a sentry's; a guard's ride does not fly");
        assertEquals(1, load(wolf() + RIDE).size(), "control: the same guard's ride without fly loads");
    }

    @Test
    void j1_anUnknownFlyKey_aMissingOne_andRiseOrSinkOfZeroOrLess_areRefused() throws IOException {
        String blaze = blazeWithoutRide() + RIDE;
        refuses(blaze + FLY + "    hover: 0.0\n", "'ride.fly.hover' is not a fly key; the fly declares only [rise, sink]");
        refuses(blaze + "  fly:\n    sink: 0.19\n", "'ride.fly.rise' is missing or not a number; it has no default");
        refuses(blaze + "  fly:\n    rise: 0.11\n", "'ride.fly.sink' is missing or not a number; it has no default");
        refuses(blaze + "  fly:\n    rise: up\n    sink: 0.19\n", "'ride.fly.rise' is missing or not a number");
        refuses(blaze + FLY.replace("rise: 0.11", "rise: 0"), "ride.fly.rise must be more than 0, was 0.0");
        refuses(blaze + FLY.replace("rise: 0.11", "rise: -0.11"), "ride.fly.rise must be more than 0, was -0.11");
        refuses(blaze + FLY.replace("sink: 0.19", "sink: 0"), "ride.fly.sink must be more than 0, was 0.0");
        refuses(blaze + FLY.replace("sink: 0.19", "sink: -0.19"), "ride.fly.sink must be more than 0, was -0.19");
        refuses(blaze + "  flying: true\n" + FLY, "'ride.flying' is not a ride key");
    }

    /**
     * K12 (the seat's amendment 1 to brief "K", 2026-12-17): an unknown ride key's refusal names {@code fly} for a SENTRY's
     * ride, which requires it, and only there. Each message asserted WHOLE, so a partial change cannot hide in a contains.
     */
    @Test
    void k12_aSentrysUnknownRideKeyRefusalNamesFly_aGuardsIsUnchanged() throws IOException {
        refuses(blazeWithoutRide() + RIDE + "  flying: true\n" + FLY, "'ride.flying' is not a ride key; the ride declares only"
                + " [speed, step_height, notice_ticks], fly and, optionally, can_be_knocked_off");
        refuses(wolf() + RIDE + "  flying: true\n", "'ride.flying' is not a ride key; the ride declares only"
                + " [speed, step_height, notice_ticks] and, optionally, can_be_knocked_off");
        assertTrue(warnings.stream().noneMatch(w -> w.contains("fly and")), "the guard's names no fly: " + warnings);
    }

    /** J4, EXECUTED on the real file through the real loader: the blaze's ride, every number as the brief gives it. */
    @Test
    void j4_theShippedBlazesRide_throughTheRealLoader() {
        SummonDefinition blaze = loader().loadAll(SUMMONS.toFile()).find("blaze_lantern_blaze").orElseThrow();
        assertEquals(List.of(), warnings);
        SummonDefinition.Ride ride = blaze.ride().orElseThrow();
        // RESTATED 2026-12-19 (the seat's brief for the Blaze Lantern's polish): + the ride's fireball (B5), and the scale
        // 0.5 -> 1.0 (B1; Ben: "Increase the blaze Lanterns blaze size to normal"). The ride's own four numbers and its fly
        // are J4's, unchanged.
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, false, Optional.of(new SummonDefinition.Fly(0.11, 0.19)),
                Optional.of(SummonLoaderSentryTest.shippedFireball()),
                Optional.of(SummonLoaderSentryTest.shippedTrain())), ride);   // RESTATED 2026-12-22 (Blaze Train, X2): + the ride's train
        assertEquals(0.11, ride.fly().orElseThrow().rise(), 0.0);
        assertEquals(0.19, ride.fly().orElseThrow().sink(), 0.0);
        assertEquals(Optional.of(1.0), blaze.scale().isPresent() ? Optional.of(blaze.scale().getAsDouble()) : Optional.empty(),
                "its scale: 1.0 since 2026-12-19 (J4 read 0.5)");
        assertEquals(3, blaze.sentry().shots(), "a sentry still, every other number unchanged (SummonLoaderSentryTest)");
    }

    /** J2's other half: the SHIPPED wolf's ride is unchanged by the fly block (it has none). */
    @Test
    void j2_theShippedWolfsRideIsUnchanged_andDoesNotFly() {
        SummonDefinition wolf = loader().loadAll(SUMMONS.toFile()).find("bone_whistle_wolf").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, false), wolf.ride().orElseThrow());
        assertEquals(Optional.empty(), wolf.ride().orElseThrow().fly());
    }
}
