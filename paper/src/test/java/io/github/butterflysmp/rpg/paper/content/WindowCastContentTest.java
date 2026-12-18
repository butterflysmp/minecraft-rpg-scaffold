package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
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
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W1 (the seat's build brief, Solar Divergence part 2, 2026-12-15): THE {@code type: window} CAST. Every key required;
 * {@code bar_color} one of Adventure's boss-bar colours; legal only on an ability of the stone. Fixtures only: NO SHIPPED
 * ABILITY USES IT IN THIS PR, and a test says so.
 */
class WindowCastContentTest {

    /** The fixture the report shows: an ability of the stone that opens a window. Not shipped. */
    static final String FIXTURE = """
            id: window_fixture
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
            on_hit: []
            """;

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("WindowCastContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private AbilityRegistry abilities(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
        return new AbilityLoader(log).loadAll(dir.toFile());
    }

    @Test
    void w1_theFixtureParsesToAWindow() throws IOException {
        AbilityDefinition a = abilities("window_fixture.yml", FIXTURE).find("window_fixture").orElseThrow();
        assertEquals(new CastSpec.Window(200, 3, "red"), a.cast());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test
    void w1_everyKeyIsRequired() throws IOException {
        for (String key : new String[]{"duration_ticks", "charges", "bar_color"}) {
            warnings.clear();
            String yaml = FIXTURE.lines().filter(l -> !l.trim().startsWith(key + ":"))
                    .reduce("", (a, b) -> a + b + "\n");
            assertTrue(abilities("window_fixture.yml", yaml).find("window_fixture").isEmpty(), key);
            assertTrue(warnings.stream().anyMatch(w -> w.contains("window_fixture.yml") && w.contains(key)), key + warnings);
        }
    }

    @Test
    void w1_aDurationOrChargesOfZeroIsRefused() throws IOException {
        assertTrue(abilities("window_fixture.yml", FIXTURE.replace("charges: 3", "charges: 0"))
                .find("window_fixture").isEmpty());
        assertTrue(abilities("window_fixture.yml", FIXTURE.replace("duration_ticks: 200", "duration_ticks: 0"))
                .find("window_fixture").isEmpty());
    }

    /** W5: a bar colour outside Adventure's seven is refused by name, listing them. */
    @Test
    void w5_aBarColourOutsideTheApisIsRefused() throws IOException {
        assertTrue(abilities("window_fixture.yml", FIXTURE.replace("bar_color: red", "bar_color: orange"))
                .find("window_fixture").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bar_color must be one of") && w.contains("'orange'")),
                warnings.toString());
    }

    @Test
    void w1_aVolleyMayNotRepeatAWindow() throws IOException {
        String volley = FIXTURE.replace("""
                cast:
                  type: window
                """, """
                cast:
                  type: volley
                  windup_ticks: 0
                  shots: 2
                  interval_ticks: 4
                  of:
                    type: window
                """).replace("  duration_ticks: 200\n  charges: 3\n  bar_color: red\n",
                "    duration_ticks: 200\n    charges: 3\n    bar_color: red\n");
        assertTrue(abilities("window_fixture.yml", volley).find("window_fixture").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("cannot repeat cast type 'window'")), warnings.toString());
    }

    /** A window is the stone's: a weapon trigger casting one is refused by name. */
    @Test
    void w1_aWeaponTriggerMayNotCastAWindow() throws IOException {
        Files.writeString(dir.resolve("window_blade.yml"), """
                id: window_blade
                element: fire
                rarity: common
                class: melee
                triggers:
                  right_click:
                    cooldown_ticks: 20
                    cast:
                      type: window
                      duration_ticks: 200
                      charges: 3
                      bar_color: red
                    on_hit: []
                """, StandardCharsets.UTF_8);
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(dir.toFile());
        assertTrue(weapons.find("window_blade").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("binds a 'type: window' cast to 'right_click'")),
                warnings.toString());
    }

    /** ...and so may an enchant's granted trigger. */
    @Test
    void w1_anEnchantsGrantedTriggerMayNotCastAWindow() throws IOException {
        Files.writeString(dir.resolve("windowed.yml"), """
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
                      type: window
                      duration_ticks: 200
                      charges: 3
                      bar_color: red
                """, StandardCharsets.UTF_8);
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(new File("src/main/resources/content/weapons"));
        warnings.clear();
        var enchants = EnchantLoader.withWeapons(log, Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains,
                weapons::find, false).loadAll(dir.toFile());
        assertTrue(enchants.find("windowed").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("grant_trigger: a 'type: window' cast is opened only by the"
                + " Ability Stone")), warnings.toString());
    }

    /** ...and so may a recast's free follow-up. */
    @Test
    void w1_aRecastsFollowUpMayNotBeAWindow() throws IOException {
        AbilityRegistry registry = abilities("window_fixture.yml", FIXTURE);
        AspectDefinition aspect = new AspectDefinition("a", "A", List.of(), "sunder", List.of(), List.of(), List.of(),
                new AspectDefinition.Recast("window_fixture", 1, 20));
        assertEquals(Optional.of("its recast's follow-up 'window_fixture' is a 'type: window' cast, which only the Ability"
                + " Stone's own cast opens"), AspectLoader.recastRefusal(aspect, new PoolRegistry(), registry::find));
    }

    /**
     * NO SHIPPED ABILITY USED THE CAST TYPE IN PR 1. 2026-12-15 (Solar Divergence part 3, S1): exactly ONE does now,
     * {@code solar_divergence.yml}, on the seat's brief. Was {@code noShippedContentUsesTheWindowType}, asserting none.
     */
    @Test
    void onlySolarDivergenceUsesTheWindowType() throws IOException {
        List<String> using = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/content"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).matches("(?s).*type:\\s*window\\b.*")) {
                    using.add(p.getFileName().toString());
                }
            }
        }
        assertEquals(List.of("solar_divergence.yml"), using);
        assertTrue(FIXTURE.matches("(?s).*type:\\s*window\\b.*"), "CONTROL: the needle sees a window cast");
    }
}
