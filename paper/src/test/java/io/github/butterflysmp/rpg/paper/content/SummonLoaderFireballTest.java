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
 * B3 AND B5 IN THE LOADER (the seat's brief for the Blaze Lantern's polish, 2026-12-19): the sentry's optional bolt body
 * ({@code bolt_item}, {@code bolt_scale}, both or neither) and the sentry ride's optional {@code ride.fireball} block. Each
 * key PRESENT (the shipped file loads to exactly its values), ABSENT (the block or the pair removed loads as none), and
 * REFUSED when wrong, CAUSED on a copy of the shipped file and read by its words with the file named. The Mini Golem Seeds'
 * summon (a vanguard, which authors neither) loads unchanged.
 */
class SummonLoaderFireballTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderFireballTest-" + System.nanoTime());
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
    private static final Path GOLEM = SHIPPED.resolve("mini_golem.yml");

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
     * The file with the line beginning {@code prefix} (indent included) replaced by {@code replacement} (removed when
     * null), every other line kept. Exactly one line must match, or the row would be hollow.
     */
    private static String with(Path file, String prefix, String replacement) throws IOException {
        return with(Files.readString(file), prefix, replacement);
    }

    private static String with(String text, String prefix, String replacement) {
        StringBuilder out = new StringBuilder();
        int found = 0;
        for (String line : text.lines().toList()) {
            if (line.startsWith(prefix)) {
                found++;
                if (replacement != null) out.append(replacement).append('\n');
            } else {
                out.append(line).append('\n');
            }
        }
        if (found != 1) throw new IllegalStateException("'" + prefix + "' matched " + found + " lines, not 1");
        return out.toString();
    }

    /**
     * 2026-12-22 (Blaze Train, update 7): the shipped blaze with its ride.train block removed, so a fireball key that the
     * train block also has (cooldown_ticks, speed) is matched once, in the fireball block. The train block's own rows are
     * SummonLoaderTrainTest's. Exactly its 10 lines are dropped (its header, two comment lines, seven keys).
     */
    static String noTrain() throws IOException {
        StringBuilder out = new StringBuilder();
        boolean in = false;
        int dropped = 0;
        for (String line : Files.readAllLines(BLAZE)) {
            if (line.startsWith("  train:")) {
                in = true;
                dropped++;
                continue;
            }
            if (in && line.startsWith("    ")) {
                dropped++;
                continue;
            }
            in = false;
            out.append(line).append('\n');
        }
        if (dropped != 10) throw new IllegalStateException("dropped " + dropped + " lines, not the train block's 10");
        return out.toString();
    }

    /** The file with the whole ride.fireball block removed (its header and every line indented under it). */
    private static String withoutFireball(Path file) throws IOException {
        StringBuilder out = new StringBuilder();
        boolean in = false;
        int dropped = 0;
        for (String line : Files.readAllLines(file)) {
            if (line.startsWith("  fireball:")) {
                in = true;
                dropped++;
                continue;
            }
            if (in && line.startsWith("    ")) {
                dropped++;
                continue;
            }
            in = false;
            out.append(line).append('\n');
        }
        // RESTATED 2026-12-22 (W2): 13, the header, nine keys and the three comment lines where damage: was; it was 11.
        if (dropped != 13) throw new IllegalStateException("dropped " + dropped + " lines, not the block's 13");
        return out.toString();
    }

    // ---- PRESENT ----

    @Test
    void theShippedBlaze_loadsItsBoltBodyAndItsFireball_exactly() {
        SummonRegistry r = loader().loadAll(SHIPPED.toFile());
        assertEquals(List.of(), warnings, "every shipped summon loads clean");
        SummonDefinition blaze = r.find("blaze_lantern_blaze").orElseThrow();
        assertEquals(Optional.of(new SummonDefinition.BoltBody("fire_charge", 0.6)), blaze.sentry().boltBody());
        assertEquals(Optional.of(SummonLoaderSentryTest.shippedFireball()),
                blaze.ride().orElseThrow().fireball());
        assertEquals(SummonLoaderSentryTest.shippedBlaze(), blaze, "and every other number");
    }

    /** The Mini Golem Seeds' summon authors neither key: it is a vanguard, its bolts carry no body, its numbers unchanged. */
    @Test
    void theGolem_authorsNeither_andLoadsUnchanged() throws IOException {
        String golem = Files.readString(GOLEM);
        assertTrue(!golem.contains("bolt_item") && !golem.contains("bolt_scale") && !golem.contains("fireball"));
        SummonDefinition g = loader().loadAll(SHIPPED.toFile()).find("mini_golem").orElseThrow();
        assertTrue(g.kind() instanceof SummonDefinition.Vanguard, "a vanguard, which has no bolt body");
        assertEquals(Optional.empty(), g.ride());
    }

    // ---- ABSENT ----

    @Test
    void withoutTheBoltBody_orTheFireball_theBlazeLoadsWithNone() throws IOException {
        SummonDefinition noBody = loads(with(with(BLAZE, "bolt_item:", null), "bolt_scale:", null));
        assertEquals(Optional.empty(), noBody.sentry().boltBody());
        SummonDefinition noFireball = loads(withoutFireball(BLAZE));
        assertEquals(Optional.empty(), noFireball.ride().orElseThrow().fireball());
        assertTrue(noFireball.ride().orElseThrow().fly().isPresent(), "control: the ride and its fly still load");
    }

    // ---- REFUSED ----

    @Test
    void theBoltBody_isBothOrNeither_andEachValueIsChecked() throws IOException {
        refuses(with(BLAZE, "bolt_item:", null), "'bolt_scale' is declared without 'bolt_item'");
        refuses(with(BLAZE, "bolt_scale:", null), "'bolt_item' is declared without 'bolt_scale'");
        refuses(with(BLAZE, "bolt_scale:", "bolt_scale: big"), "'bolt_scale' is not a number");
        refuses(with(BLAZE, "bolt_scale:", "bolt_scale: 0"), "bolt_scale must be more than 0");
        refuses(with(BLAZE, "bolt_item:", "bolt_item: [a, b]"), "'bolt_item' must name an item");
        // another kind declaring either is refused as foreign, naming the sentry
        refuses(Files.readString(GOLEM) + "bolt_item: fire_charge\n", "declares 'bolt_item', which only a sentry has");
        refuses(Files.readString(WOLF) + "bolt_scale: 0.6\n", "declares 'bolt_scale', which only a sentry has");
    }

    @Test
    void theFireball_refusesEachMissingOrWrongKey_byName() throws IOException {
        for (String key : SummonLoader.FIREBALL_NUMBERS) {
            refuses(with(noTrain(), "    " + key + ":", null), "'ride.fireball." + key + "' is missing or not a number");
        }
        for (String key : SummonLoader.FIREBALL_NAMES) {
            refuses(with(noTrain(), "    " + key + ":", null), "'ride.fireball." + key + "' is missing; it names");
        }
        refuses(with(noTrain(), "    cooldown_ticks:", "    cooldown_ticks: 99.5"),
                "'ride.fireball.cooldown_ticks' must be a whole number of ticks");
        refuses(with(noTrain(), "    cooldown_ticks:", "    cooldown_ticks: 0"),
                "ride.fireball.cooldown_ticks must be at least 1, was 0");
        // RESTATED 2026-12-22 (W2): damage left the block, and the key is refused BY NAME, at any value. It read
        // refuses(with(BLAZE, "    damage:", "    damage: -60"), "ride.fireball.damage must be more than 0").
        refuses(with(noTrain(), "    radius:", "    radius: 3\n    damage: 60"), "'ride.fireball.damage' is no longer read");
        refuses(with(noTrain(), "    radius:", "    radius: 3\n    damage: -60"), "'ride.fireball.damage' is no longer read");
        assertTrue(!SummonLoader.FIREBALL_NUMBERS.contains("damage"), "W2: damage is no fireball number");
        refuses(with(noTrain(), "    radius:", "    radius: 0"), "ride.fireball.radius must be more than 0");
        refuses(with(noTrain(), "    speed:", "    speed: 0"), "ride.fireball.speed must be more than 0");
        refuses(with(noTrain(), "    range:", "    range: 0"), "ride.fireball.range must be more than 0");
        refuses(with(noTrain(), "    body_scale:", "    body_scale: 0"), "ride.fireball.body_scale must be more than 0");
        refuses(with(noTrain(), "    radius:", "    radius: 3\n    knockback: 1"),
                "'ride.fireball.knockback' is not a fireball key");
        refuses(with(withoutFireball(BLAZE), "ride:", "ride:\n  fireball: 60"), "'ride.fireball' must be a section");
    }

    @Test
    void aGuardsRide_refusesAFireballBlock_byName() throws IOException {
        String wolf = Files.readString(WOLF);
        int ride = wolf.indexOf("\nride:");
        assertTrue(ride > 0, "the wolf has a ride");
        String withFireball = wolf.replace("\nride:", "\nride:\n  fireball:\n    damage: 60");
        refuses(withFireball, "'ride.fireball' is a sentry's; a guard's ride throws none");
    }
}
