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
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * X2 IN THE LOADER (the seat's brief of 2026-12-22): the sentry ride's optional {@code ride.train} block, in
 * {@code SummonLoaderFireballTest}'s form. PRESENT (the shipped file loads to exactly its values), ABSENT (the block removed
 * loads as none, and the fireball still loads), and REFUSED when wrong, each CAUSED on a copy of the shipped file and read
 * by its words; a guard's ride declaring one is refused by name. Only this test reaches the refusing arms.
 */
class SummonLoaderTrainTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderTrainTest-" + System.nanoTime());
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

    private SummonDefinition loads(String yaml) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("ok.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(List.of(), warnings);
        return r.find("ok").orElseThrow();
    }

    private void refuses(String yaml, String why) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("bad.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("Skipping summon 'bad.yml'") && w.contains(why)),
                why + ": " + warnings);
    }

    /**
     * The shipped blaze with the line of the TRAIN block beginning {@code prefix} (indent included) replaced by
     * {@code replacement} (removed when null). Only lines inside the train block are matched, and exactly one must match.
     */
    private static String inTrain(String prefix, String replacement) throws IOException {
        StringBuilder out = new StringBuilder();
        boolean in = false;
        int found = 0;
        for (String line : Files.readAllLines(BLAZE)) {
            if (line.startsWith("  ")) {
                if (line.startsWith("  train:")) in = true;
                else if (!line.startsWith("    ")) in = false;
            } else {
                in = false;
            }
            if (in && line.startsWith(prefix)) {
                found++;
                if (replacement != null) out.append(replacement).append('\n');
                continue;
            }
            out.append(line).append('\n');
        }
        if (found != 1) throw new IllegalStateException("'" + prefix + "' matched " + found + " train lines, not 1");
        return out.toString();
    }

    @Test
    void x2_theShippedBlaze_loadsItsTrain_exactly() {
        SummonRegistry r = loader().loadAll(SHIPPED.toFile());
        assertEquals(List.of(), warnings, "every shipped summon loads clean");
        SummonDefinition.Ride ride = r.find("blaze_lantern_blaze").orElseThrow().ride().orElseThrow();
        assertEquals(Optional.of(new SummonDefinition.Train(40, 80, 10.0, 320, 1.5, "blaze_lantern_fireball_cast",
                "blaze_lantern_fireball_burst")), ride.train(), "BEN: 2s, 4s, 10 blocks a second, 16s");
        assertEquals(Optional.of(SummonLoaderSentryTest.shippedTrain()), ride.train());
        assertEquals(Optional.empty(), r.find("bone_whistle_wolf").orElseThrow().ride().orElseThrow().train(),
                "a guard's ride has none");
    }

    @Test
    void x2_withoutTheBlock_theBlazeLoadsWithNone_andItsFireballStill() throws IOException {
        SummonDefinition none = loads(SummonLoaderFireballTest.noTrain());
        assertEquals(Optional.empty(), none.ride().orElseThrow().train());
        assertTrue(none.ride().orElseThrow().fireball().isPresent(), "control: the fireball still loads");
    }

    @Test
    void x2_eachMissingOrWrongKey_isRefusedByName() throws IOException {
        for (String key : SummonLoader.TRAIN_NUMBERS) {
            refuses(inTrain("    " + key + ":", null), "'ride.train." + key + "' is missing or not a number");
        }
        for (String key : SummonLoader.TRAIN_NAMES) {
            refuses(inTrain("    " + key + ":", null), "'ride.train." + key + "' is missing; it names a visual");
        }
        refuses(inTrain("    charge_ticks:", "    charge_ticks: 40.5"), "'ride.train.charge_ticks' must be a whole number of ticks");
        refuses(inTrain("    dash_ticks:", "    dash_ticks: 0"), "ride.train.dash_ticks must be at least 1, was 0");
        refuses(inTrain("    charge_ticks:", "    charge_ticks: 0"), "ride.train.charge_ticks must be at least 1, was 0");
        refuses(inTrain("    cooldown_ticks:", "    cooldown_ticks: 0"), "ride.train.cooldown_ticks must be at least 1, was 0");
        refuses(inTrain("    speed:", "    speed: 0"), "ride.train.speed must be more than 0");
        refuses(inTrain("    touch_radius:", "    touch_radius: 0"), "ride.train.touch_radius must be more than 0");
        // the touch's damage is the enchant's, so a damage key is refused BY NAME, at any value
        refuses(inTrain("    speed:", "    speed: 10.0\n    damage: 25"), "'ride.train.damage' is not read");
        refuses(inTrain("    speed:", "    speed: 10.0\n    knockback: 1"), "'ride.train.knockback' is not a train key");
    }

    @Test
    void x2_aGuardsRide_declaringATrain_isRefusedByName() throws IOException {
        String wolf = Files.readString(WOLF);
        String edited = wolf.replaceFirst("(?m)^ride:.*$", "$0\n  train:\n    charge_ticks: 40");
        assertTrue(!edited.equals(wolf), "CONTROL: the wolf's ride gained a train");
        refuses(edited, "'ride.train' is a sentry's; a guard's ride dashes none");
    }
}
