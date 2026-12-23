package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 7's Time Bomb, P1 to P3 (the seat, 2026-12-21): the shipped file parses to one {@code add_on_end} of a fire burst
 * of radius 3.0 carrying a {@code recorded_damage} of floor 100, and the solar_detonation visual; applied to the shipped
 * Levitate it lands on the decoy's end; {@code recorded_damage} needs both its keys; only the Fire Summoner offers it.
 */
class TimeBombContentTest {

    private static final File ASPECTS = new File("src/main/resources/content/aspects");
    private static final File ABILITIES = new File("src/main/resources/content/abilities");
    private static final File BUILDS = new File("src/main/resources/content/builds");

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("TimeBombContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private AspectDefinition shippedAspect() {
        return new AspectLoader(log).loadAll(ASPECTS).find("time_bomb").orElseThrow(() -> new AssertionError(warnings));
    }

    @Test
    void p1_p3_theShippedFileIsOneFireBurstAtTheEnd() throws IOException {
        AspectDefinition a = shippedAspect();
        assertEquals("<gold>Time Bomb</gold>", a.displayName(), "the shipped fire aspects' colour");
        assertEquals("levitate", a.target());
        assertTrue(a.description().isEmpty(), "the schema does not require one");
        assertTrue(a.addOnHit().isEmpty() && a.addOnLand().isEmpty() && a.modify().isEmpty() && a.replaceCost() == null);
        assertEquals(List.of(
                new EffectSpec.Burst(3.0, List.of(new EffectSpec.RecordedDamage(100, "fire")),
                        EffectSpec.Burst.DEFAULT_NEEDS_SIGHT),
                new EffectSpec.Visual("solar_detonation")), a.addOnEnd());
        String text = Files.readString(new File(ASPECTS, "time_bomb.yml").toPath(), StandardCharsets.UTF_8);
        assertFalse(text.contains("flavor:"), "no flair line");
    }

    @Test
    void p2_onTheShippedLevitateItLandsOnTheDecoysEnd() {
        AbilityDefinition levitate = new AbilityLoader(log).loadAll(ABILITIES).find("levitate").orElseThrow();
        AspectDefinition bomb = shippedAspect();
        assertEquals(List.of(), AspectApplication.refusals(levitate, List.of(bomb), s -> true));
        CastSpec.Decoy d = assertInstanceOf(CastSpec.Decoy.class,
                AspectApplication.deriveUncached(levitate, List.of(bomb)).cast());
        assertEquals(bomb.addOnEnd(), d.onEnd());
        assertTrue(assertInstanceOf(CastSpec.Decoy.class, levitate.cast()).onEnd().isEmpty(), "Levitate alone fires nothing");
    }

    /** RESTATED 2026-12-22 (AMENDMENT 1's B2): each fixture's recorded_damage now sits inside a burst, the one place it may. */
    private static String inBurst(String recorded) {
        return "display_name: x\ntarget: levitate\nadd_on_end:\n  - type: burst\n    radius: 3.0\n    effects:\n      - " + recorded + "\n";
    }

    @Test
    void p2_recordedDamageNeedsBothKeys() throws IOException {
        Files.writeString(dir.resolve("no_floor.yml"), inBurst("{ type: recorded_damage, element: fire }"), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("no_element.yml"), inBurst("{ type: recorded_damage, floor: 100 }"), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("whole.yml"), inBurst("{ type: recorded_damage, floor: 100, element: fire }"),
                StandardCharsets.UTF_8);
        var parsed = new AspectLoader(log).loadAll(dir.toFile());
        assertTrue(parsed.find("whole").isPresent(), "CONTROL: the whole one loads " + warnings);
        assertFalse(parsed.find("no_floor").isPresent(), warnings.toString());
        assertFalse(parsed.find("no_element").isPresent(), warnings.toString());
        assertTrue(String.join("\n", warnings).contains("floor"), warnings.toString());
        assertTrue(String.join("\n", warnings).contains("element"), warnings.toString());
    }

    // --- Time Bomb's bottom line (Ben, 2026-12-22: "It is fire"): an aspect's OWN `element:`, optional, a loaded one ---------

    @Test
    void ownElement_theShippedFileDeclaresFireAndTheShippedElementsAcceptIt() {
        var elements = new ElementLoader(log).loadAll(new File("src/main/resources/content/elements"));
        var loaded = new AspectLoader(log, id -> elements.find(id).isPresent()).loadAll(ASPECTS);
        assertEquals("fire", loaded.find("time_bomb").orElseThrow(() -> new AssertionError(warnings)).element());
        // No other shipped aspect declares one in this piece: each keeps its target's element on the bottom line.
        assertEquals(List.of("time_bomb"), loaded.all().stream().filter(a -> a.element() != null)
                .map(AspectDefinition::id).sorted().toList());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test
    void ownElement_acceptedAbsentAndRefusedUnknown() throws IOException {
        String body = "display_name: x\ntarget: levitate\n%sadd_on_end:\n  - { type: visual, visual_id: solar_detonation }\n";
        Files.writeString(dir.resolve("declared.yml"), body.formatted("element: fire\n"), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("absent.yml"), body.formatted(""), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("unknown.yml"), body.formatted("element: plasma\n"), StandardCharsets.UTF_8);
        var parsed = new AspectLoader(log, id -> id.equals("fire") || id.equals("kinetic")).loadAll(dir.toFile());
        assertEquals("fire", parsed.find("declared").orElseThrow(() -> new AssertionError(warnings)).element());
        assertEquals(null, parsed.find("absent").orElseThrow(() -> new AssertionError(warnings)).element(), "absent: none");
        assertFalse(parsed.find("unknown").isPresent(), warnings.toString());
        assertEquals(List.of("Skipping aspect 'unknown.yml': element 'plasma' is no loaded element"),
                warnings.stream().filter(w -> w.startsWith("Skipping")).toList());
    }

    // --- B2 (AMENDMENT 1, the seat, 2026-12-22): recorded_damage loads only directly inside a burst in an add_on_end ------

    @Test
    void b2_recordedDamageAnywhereButDirectlyInAnEndBurstIsALoadError() throws IOException {
        String rd = "{ type: recorded_damage, floor: 100, element: fire }";
        Files.writeString(dir.resolve("in_end_burst.yml"), inBurst(rd), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("bare_in_end.yml"), "display_name: x\ntarget: levitate\nadd_on_end:\n  - " + rd + "\n",
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("in_end_area.yml"), "display_name: x\ntarget: levitate\nadd_on_end:\n  - type: area\n"
                + "    radius: 3.0\n    duration_ticks: 20\n    tick_interval: 10\n    effects:\n      - " + rd + "\n",
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("in_hit_burst.yml"), "display_name: x\ntarget: sunder\nadd_on_hit:\n  - type: burst\n"
                + "    radius: 3.0\n    effects:\n      - " + rd + "\n", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("in_land.yml"), "display_name: x\ntarget: sunder\nadd_on_land:\n  - type: burst\n"
                + "    radius: 3.0\n    effects:\n      - " + rd + "\n", StandardCharsets.UTF_8);
        var parsed = new AspectLoader(log).loadAll(dir.toFile());
        assertTrue(parsed.find("in_end_burst").isPresent(), "CONTROL: directly inside an end burst it loads " + warnings);
        for (String id : List.of("bare_in_end", "in_end_area", "in_hit_burst", "in_land")) {
            assertFalse(parsed.find(id).isPresent(), id + " " + warnings);
        }
        assertEquals(4, warnings.stream().filter(w -> w.contains("'recorded_damage' is read only directly inside a burst in an"
                + " aspect's add_on_end")).count(), warnings.toString());

        Path abilities = Files.createDirectories(dir.resolve("abilities"));
        Files.writeString(abilities.resolve("bomb_hit.yml"), "id: bomb_hit\ndisplay_name: x\nelement: fire\ncooldown_ticks: 20\n"
                + "cost: { resource: mana, amount: 10 }\ncast: { type: self }\non_hit:\n  - type: burst\n    radius: 3.0\n"
                + "    effects:\n      - " + rd + "\n", StandardCharsets.UTF_8);
        warnings.clear();
        assertFalse(new AbilityLoader(log).loadAll(abilities.toFile()).find("bomb_hit").isPresent(), warnings.toString());
        assertTrue(String.join("\n", warnings).contains("'recorded_damage' is read only directly inside a burst"), warnings.toString());
    }

    @Test
    void p1_onlyTheFireSummonerOffersIt() throws IOException {
        File[] cells = BUILDS.listFiles((d, n) -> n.endsWith(".yml"));
        assertTrue(cells != null && cells.length > 20, "CONTROL: the cells were found");
        List<String> offering = new ArrayList<>();
        for (File f : cells) {
            if (Files.readString(f.toPath(), StandardCharsets.UTF_8).contains("time_bomb")) offering.add(f.getName());
        }
        assertEquals(List.of("summoner_fire.yml"), offering);
    }
}
