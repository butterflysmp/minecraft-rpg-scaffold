package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 7's Levitate, O1 and O2 (the seat, 2026-12-21): the shipped file parses to a {@code type: decoy} cast carrying
 * every number, with Kinetic's name colour, Ben's cooldown and the old game's mana; every key of the cast is required; and
 * a decoy is the Ability Stone's alone.
 */
class LevitateContentTest {

    private static final File SHIPPED = new File("src/main/resources/content/abilities/levitate.yml");

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("LevitateContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private AbilityRegistry abilities(String yaml) throws IOException {
        Files.writeString(dir.resolve("levitate.yml"), yaml, StandardCharsets.UTF_8);
        return new AbilityLoader(log).loadAll(dir.toFile());
    }

    private static String shipped() throws IOException {
        return Files.readString(SHIPPED.toPath(), StandardCharsets.UTF_8).replace("\r\n", "\n");   // a CRLF checkout
    }

    @Test
    void o1_theShippedFileIsAKineticDecoyWithEveryNumber() throws IOException {
        AbilityDefinition a = abilities(shipped()).find("levitate").orElseThrow(() -> new AssertionError(warnings));
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("<white>Levitate</white>", a.displayName(), "Kinetic's colour (elements/kinetic.yml)");
        assertEquals("kinetic", a.element());
        assertEquals(400, a.cooldownTicks(), "BEN: \"20 seconds\"");
        assertEquals("mana", a.cost().resourceId());
        assertEquals(50, a.cost().amount(), "the old game's Spirit Step's");
        assertEquals(new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, "levitate_cast", "levitate_end"), a.cast());
        assertTrue(a.onHit().isEmpty());
        assertFalse(shipped().contains("flavor:"), "no flair line");
        assertFalse(shipped().contains("description:"), "no description: Sunder has none");
    }

    @Test
    void o1_everyNumberOfTheCastIsRequired() throws IOException {
        String yaml = shipped();
        for (String key : List.of("duration_ticks", "speed_bonus", "jump_boost_level", "lure_radius", "lure_period_ticks")) {
            warnings.clear();
            String without = yaml.lines().filter(l -> !l.trim().startsWith(key + ":")).reduce("", (x, y) -> x + y + "\n");
            assertTrue(abilities(without).find("levitate").isEmpty(), key);
            assertTrue(warnings.stream().anyMatch(w -> w.contains(key)), key + " " + warnings);
        }
    }

    @Test
    void o1_aZeroDurationIsRefused() throws IOException {
        assertTrue(abilities(shipped().replace("duration_ticks: 160", "duration_ticks: 0")).find("levitate").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("duration_ticks")), warnings.toString());
    }

    @Test
    void o1_aVolleyMayNotRepeatADecoy() throws IOException {
        String volley = """
                id: levitate
                element: kinetic
                cooldown_ticks: 400
                cost:
                  resource: mana
                  amount: 50
                cast:
                  type: volley
                  windup_ticks: 0
                  shots: 2
                  interval_ticks: 4
                  of:
                    type: decoy
                    duration_ticks: 160
                    speed_bonus: 1.4
                    jump_boost_level: 2
                    lure_radius: 24
                    lure_period_ticks: 10
                    ground_drop: 8
                on_hit: []
                """;
        assertTrue(abilities(volley).find("levitate").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("cannot repeat cast type 'decoy'")), warnings.toString());
    }

    /** The two visuals are optional keys. */
    @Test
    void o1_theVisualsAreOptional() throws IOException {
        String bare = shipped().lines().filter(l -> !l.trim().startsWith("cast_visual:") && !l.trim().startsWith("end_visual:"))
                .reduce("", (x, y) -> x + y + "\n");
        assertEquals(new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null),
                abilities(bare).find("levitate").orElseThrow().cast());
    }

    /** O2: every Summoner cell offers it and puts it on the left by default; the second placeholder stays offered. */
    @Test
    void o2_everySummonerOffersItOnTheLeft() throws IOException {
        String cls = Files.readString(new File("src/main/resources/content/builds/summoner.yml").toPath()).replace("\r\n", "\n");
        assertTrue(cls.contains("class: summoner\nactives:\n  - levitate\n"), cls);
        int checked = 0;
        for (String e : List.of("fire", "nature", "undead", "void", "water", "wither")) {
            String cell = Files.readString(new File("src/main/resources/content/builds/summoner_" + e + ".yml").toPath())
                    .replace("\r\n", "\n");
            assertTrue(cell.contains("  actives: [levitate, placeholder_active_a_" + e + "]    # left, right\n"), e);
            assertTrue(cell.contains("  - placeholder_active_b_" + e + "\n"), e + ": the second placeholder stays offered");
            checked++;
        }
        assertEquals(6, checked, "CONTROL: six cells");
    }

    // --- a decoy is the Ability Stone's: refused by name at every other door -------------------------------------------

    @Test
    void aWeaponTriggerMayNotCastADecoy() throws IOException {
        Files.writeString(dir.resolve("decoy_blade.yml"), """
                id: decoy_blade
                element: fire
                rarity: common
                class: melee
                triggers:
                  right_click:
                    cooldown_ticks: 20
                    cast:
                      type: decoy
                      duration_ticks: 160
                      speed_bonus: 1.4
                      jump_boost_level: 2
                      lure_radius: 24
                      lure_period_ticks: 10
                      ground_drop: 8
                    on_hit: []
                """, StandardCharsets.UTF_8);
        assertTrue(new WeaponLoader(log).loadAll(dir.toFile()).find("decoy_blade").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("binds a 'type: decoy' cast to 'right_click'")),
                warnings.toString());
    }

    @Test
    void anEnchantsGrantedTriggerMayNotCastADecoy() throws IOException {
        Files.writeString(dir.resolve("decoyed.yml"), """
                display_name: "X"
                max_level: 1
                effect: grant_trigger
                class: universal
                weapon: lapis_staff
                grant_trigger:
                  input: left_click
                  ability:
                    cooldown_ticks: 20
                    cast:
                      type: decoy
                      duration_ticks: 160
                      speed_bonus: 1.4
                      jump_boost_level: 2
                      lure_radius: 24
                      lure_period_ticks: 10
                      ground_drop: 8
                """, StandardCharsets.UTF_8);
        var weapons = new WeaponLoader(log).loadAll(new File("src/main/resources/content/weapons"));
        warnings.clear();
        var enchants = EnchantLoader.withWeapons(log, java.util.Set.of("fire", "kinetic", "nature", "undead", "void", "water",
                "wither")::contains, weapons::find, false).loadAll(dir.toFile());
        assertTrue(enchants.find("decoyed").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("grant_trigger: a 'type: decoy' cast is cast only by the"
                + " Ability Stone")), warnings.toString());
    }

    @Test
    void aRecastsFollowUpMayNotBeADecoy_aRepeatIncluded() throws IOException {
        AbilityRegistry registry = abilities(shipped());
        var aspect = new io.github.butterflysmp.rpg.core.build.AspectDefinition("a", "A", List.of(), "levitate", List.of(),
                List.of(), List.of(), new io.github.butterflysmp.rpg.core.build.AspectDefinition.Recast("levitate", 1, 20));
        assertEquals(java.util.Optional.of("its recast's follow-up 'levitate' is a 'type: decoy' cast, which only the Ability"
                        + " Stone's own cast starts"),
                AspectLoader.recastRefusal(aspect, new io.github.butterflysmp.rpg.core.build.PoolRegistry(), registry::find));
    }

    /** Levitate is the one shipped decoy. */
    @Test
    void onlyLevitateUsesTheDecoyType() throws IOException {
        List<String> using = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/resources/content"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).matches("(?s).*type:\\s*decoy\\b.*")) {
                    using.add(p.getFileName().toString());
                }
            }
        }
        assertEquals(List.of("levitate.yml"), using);
        assertTrue(shipped().matches("(?s).*type:\\s*decoy\\b.*"), "CONTROL: the needle sees a decoy cast");
    }
}
