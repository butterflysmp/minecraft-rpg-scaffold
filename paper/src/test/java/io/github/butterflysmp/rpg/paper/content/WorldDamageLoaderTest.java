package io.github.butterflysmp.rpg.paper.content;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code content/world_damage.yml}: the game-wide damage rules (PLAN-world-damage.md). Its one value today is Ben's void
 * share (2026-11-19, 0.10). The loader logs one {@code Loaded world damage} line, or a {@code Refusing} line naming why,
 * and a refused or absent value leaves the void as the server's own (VOID is PASS).
 */
class WorldDamageLoaderTest {

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("WorldDamageLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { lines.add(record.getLevel() + " " + record.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private OptionalDouble load(String yaml) throws IOException {
        Path file = dir.resolve("world_damage.yml");
        Files.writeString(file, yaml, StandardCharsets.UTF_8);
        return new WorldDamageLoader(log).load(file.toFile()).voidShare();
    }

    private String text() { return String.join("\n", lines); }

    /** The shipped file, read from the source tree: Ben's 0.10, and the exact Loaded line R0c predicts. */
    @Test
    void theShippedFileCarriesBensShare() {
        var rules = new WorldDamageLoader(log).load(Path.of("src/main/resources/content/world_damage.yml").toFile());
        assertEquals(0.10, rules.voidShare().orElseThrow(), 0.0);
        assertEquals(List.of("INFO Loaded world damage: void takes 0.10 of a player's maximum health per void tick,"
                + " defence bypassed; mobs unchanged",
                "INFO Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand",
                // 2026-12-14 (C4): the spear charge's two numbers, SEAT PLACEHOLDERS, OPEN FOR BEN.
                "INFO Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00"
                        + " jabs; one jab on a part of a multi-part body"), lines);
    }

    /** C4: the shipped spear charge, the seat's placeholders (reference 6.0, cap 3.0), read from the source tree. */
    @Test
    void theShippedFileCarriesTheSpearChargesPlaceholders() {
        var rules = new WorldDamageLoader(log).load(Path.of("src/main/resources/content/world_damage.yml").toFile());
        assertEquals(6.0, rules.spearCharge().orElseThrow().referenceSpeed(), 0.0);
        assertEquals(3.0, rules.spearCharge().orElseThrow().cap(), 0.0);
    }

    /** C4: the rule arrives (two values that differ from the shipped ones), and each bad value is refused BY NAME. */
    @Test
    void theSpearChargeArrivesAndIsRefusedByName() throws IOException {
        Path file = dir.resolve("world_damage.yml");
        String head = "void:\n  share_of_max_per_tick: 0.1\npunch:\n  damage: 5\n";
        Files.writeString(file, head + "spear_charge:\n  reference_speed: 5\n  cap: 2.5\n", StandardCharsets.UTF_8);
        var arrived = new WorldDamageLoader(log).load(file.toFile()).spearCharge().orElseThrow();
        assertEquals(5.0, arrived.referenceSpeed(), 0.0);
        assertEquals(2.5, arrived.cap(), 0.0);
        int refused = 0;
        for (String key : new String[] {"reference_speed", "cap"}) {
            for (String bad : new String[] {"0", "-5", "six", ".nan", ".inf"}) {
                String yaml = head + "spear_charge:\n  reference_speed: " + (key.equals("reference_speed") ? bad : "6")
                        + "\n  cap: " + (key.equals("cap") ? bad : "3") + "\n";
                Files.writeString(file, yaml, StandardCharsets.UTF_8);
                var rules = new WorldDamageLoader(log).load(file.toFile());
                assertTrue(rules.spearCharge().isEmpty(), key + " " + bad);
                assertEquals(5.0, rules.punchDamage().orElseThrow(), 0.0, "a refused charge refuses nothing else");
                refused++;
            }
            assertEquals(5, lines.stream().filter(l -> l.startsWith("WARNING Refusing the spear charge: spear_charge." + key
                    + " is '")).count(), text());
        }
        assertEquals(10, refused);
        Files.writeString(file, head + "spear_charge:\n  cap: 3\n", StandardCharsets.UTF_8);
        assertTrue(new WorldDamageLoader(log).load(file.toFile()).spearCharge().isEmpty());
        assertTrue(text().contains("Refusing the spear charge: spear_charge.reference_speed is missing"), text());
        Files.writeString(file, head, StandardCharsets.UTF_8);
        assertTrue(new WorldDamageLoader(log).load(file.toFile()).spearCharge().isEmpty());
        assertTrue(text().contains("Refusing the spear charge: spear_charge.reference_speed is missing"), text());
    }

    /** BEN, 2026-12-12: "Yes punching should do 5." The shipped file, read from the source tree. */
    @Test
    void theShippedFileCarriesBensPunch() {
        var rules = new WorldDamageLoader(log).load(Path.of("src/main/resources/content/world_damage.yml").toFile());
        assertEquals(5.0, rules.punchDamage().orElseThrow(), 0.0);
    }

    @Test
    void thePunchArrivesAndIsRefusedByName() throws IOException {
        Path file = dir.resolve("world_damage.yml");
        Files.writeString(file, "void:\n  share_of_max_per_tick: 0.1\npunch:\n  damage: 7\n", StandardCharsets.UTF_8);
        assertEquals(7.0, new WorldDamageLoader(log).load(file.toFile()).punchDamage().orElseThrow(), 0.0);
        for (String bad : new String[] {"0", "-5", "five", ".nan", ".inf"}) {
            Files.writeString(file, "void:\n  share_of_max_per_tick: 0.1\npunch:\n  damage: " + bad + "\n",
                    StandardCharsets.UTF_8);
            var rules = new WorldDamageLoader(log).load(file.toFile());
            assertTrue(rules.punchDamage().isEmpty(), bad);
            assertEquals(0.1, rules.voidShare().orElseThrow(), 0.0, "a refused punch refuses nothing else");
        }
        assertEquals(5, lines.stream().filter(l -> l.startsWith("WARNING Refusing the punch: punch.damage is '")).count(),
                text());
        Files.writeString(file, "void:\n  share_of_max_per_tick: 0.1\n", StandardCharsets.UTF_8);
        assertTrue(new WorldDamageLoader(log).load(file.toFile()).punchDamage().isEmpty());
        assertTrue(text().contains("Refusing the punch: punch.damage is missing"), text());
    }

    /** The value arrives, in both directions: a round trip of two different shares. */
    @Test
    void theValueArrives() throws IOException {
        assertEquals(0.25, load("void:\n  share_of_max_per_tick: 0.25\n").orElseThrow(), 0.0);
        assertEquals(1.0, load("void:\n  share_of_max_per_tick: 1.0\n").orElseThrow(), 0.0);
    }

    @Test
    void anAbsentFileIsRefusedByName() {
        var rules = new WorldDamageLoader(log).load(dir.resolve("nope.yml").toFile());
        assertTrue(rules.voidShare().isEmpty());
        assertTrue(text().contains("Refusing the void rule: content/world_damage.yml is absent"), text());
    }

    @Test
    void aMissingKeyIsRefusedByName() throws IOException {
        assertTrue(load("void:\n  share: 0.1\n").isEmpty());
        assertTrue(text().contains("Refusing the void rule: void.share_of_max_per_tick is missing"), text());
    }

    @Test
    void aShareOutsideZeroToOneIsRefusedByName() throws IOException {
        assertTrue(load("void:\n  share_of_max_per_tick: 0\n").isEmpty());
        assertTrue(load("void:\n  share_of_max_per_tick: 1.5\n").isEmpty());
        assertTrue(load("void:\n  share_of_max_per_tick: ten\n").isEmpty());
        assertEquals(3, lines.stream().filter(l -> l.contains("Refusing the void rule: void.share_of_max_per_tick")).count(),
                text());
    }
}
