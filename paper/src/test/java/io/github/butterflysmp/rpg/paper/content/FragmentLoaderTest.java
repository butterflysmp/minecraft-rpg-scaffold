package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.build.FragmentRegistry;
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
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FragmentLoaderTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void captureWarnings() {
        log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { warnings.add(record.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private void write(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
    }

    /**
     * A FAKE item-material check: resolving a real Material initialises the server's registries, which a
     * unit test does not have. It knows the test's icons and refuses everything else.
     */
    private static final java.util.function.Predicate<String> ITEM =
            name -> java.util.Set.of("RED_DYE").contains(name);

    private FragmentRegistry load() {
        return new FragmentLoader(log, ITEM).loadAll(dir.toFile());
    }

    private String warningText() {
        return String.join(" | ", warnings);
    }

    @Test
    void aWellFormedFragmentLoadsWithItsIdFromTheFilename() throws IOException {
        write("vigor.yml", "display_name: \"<red>Vigor</red>\"\nicon: red_dye\ndescription: [\"More of you.\"]\n"
                + "modifiers:\n  max_health: 4\n  crit_chance: 0.02\n");
        FragmentRegistry registry = load();
        var vigor = registry.find("vigor").orElseThrow();
        assertEquals(4.0, vigor.modifiers().get(AccessoryStat.MAX_HEALTH));
        assertEquals(0.02, vigor.modifiers().get(AccessoryStat.CRIT_CHANCE));
        assertEquals("red_dye", vigor.icon());
        assertEquals(List.of("More of you."), vigor.description());
        assertTrue(warnings.isEmpty(), warningText());
    }

    /** Each refusal skips ITS file by name; the good file beside it still loads. */
    @Test
    void everyRefusalSkipsItsFileByNameAndTheControlStillLoads() throws IOException {
        write("good.yml", "icon: red_dye\nmodifiers:\n  defense: 1\n");
        write("negative.yml", "icon: red_dye\nmodifiers:\n  crit_chance: -0.01\n");
        write("classdmg.yml", "icon: red_dye\nmodifiers:\n  class_damage: 3\n");
        write("unknown_stat.yml", "icon: red_dye\nmodifiers:\n  luck: 1\n");
        write("not_a_number.yml", "icon: red_dye\nmodifiers:\n  defense: lots\n");
        write("bad_icon.yml", "icon: not_a_material\nmodifiers:\n  defense: 1\n");
        write("no_modifiers.yml", "icon: red_dye\n");

        FragmentRegistry registry = load();

        assertEquals(1, registry.size(), "only the control loads: " + warningText());
        assertTrue(registry.find("good").isPresent());
        for (String skipped : List.of("negative", "classdmg", "unknown_stat", "not_a_number", "bad_icon", "no_modifiers")) {
            assertTrue(warningText().contains(skipped + ".yml"), skipped + " is named: " + warningText());
        }
        assertTrue(warningText().contains("positive-only"), "the negative is refused for the ruled reason: " + warningText());
    }

    /** Every shipped fragment loads, and each is marked a placeholder until Ben designs them. */
    @Test
    void everyShippedFragmentLoadsAndIsMarkedAPlaceholder() throws IOException {
        File shipped = new File("src/main/resources/content/fragments");
        File[] files = shipped.listFiles((d, n) -> n.endsWith(".yml"));
        assertTrue(files != null && files.length >= 4, "at least four shipped fragments, found "
                + (files == null ? "no directory" : files.length));
        // The icon check is STUBBED here (no server); the boot log's "N fragments" count is what reads the
        // shipped icons against the real registry, and a refused icon names its file there.
        FragmentRegistry registry = new FragmentLoader(log, name -> true).loadAll(shipped);
        assertEquals(files.length, registry.size(), "every shipped fragment loads: " + warningText());
        // Every stat fragment is a placeholder; fragment_ember_cache is RULED (ruling 27) and says so.
        for (File f : files) {
            String text = Files.readString(f.toPath());
            if (f.getName().equals("fragment_ember_cache.yml")) {
                assertTrue(text.contains("ruling 27") && !text.contains("PLACEHOLDER"), f.getName());
            } else if (f.getName().equals("fragment_ember_step.yml")) {
                // Update 6 (2026-12-20): the trail's numbers are BEN'S; its width, look, icon and description are the seat's.
                assertTrue(text.contains("SEAT PLACEHOLDER 2026-12-20") && text.contains("duration_ticks: 100"),
                        f.getName() + " must carry the seat's placeholder marker, so a grep finds it");
            } else if (U2_FRAGMENTS.contains(f.getName())) {
                // U2 (2026-11-29): the name and the number are BEN'S; only the icon and the description are the seat's.
                assertTrue(text.contains("# SEAT PLACEHOLDER 2026-11-29, OPEN FOR BEN: the icon and the description."),
                        f.getName() + " must carry the seat's placeholder marker, so a grep finds it");
            } else {
                assertTrue(text.contains("# PLACEHOLDER -- Ben designs"),
                        f.getName() + " must carry the placeholder marker, so a grep finds it");
            }
        }
    }

    // ------------------------------------------------------------------ U2: the two souls fragments (2026-11-29)

    private static final java.util.Set<String> U2_FRAGMENTS =
            java.util.Set.of("fragment_soul_vessel.yml", "fragment_reaper.yml");

    /** Ben's names and numbers, as shipped: Soul Vessel +20 max souls, Reaper +1 soul harvesting, each its one stat. */
    @Test
    void theShippedSoulFragmentsAreBensNamesAndNumbers() {
        FragmentRegistry registry = new FragmentLoader(log, name -> true).loadAll(new File("src/main/resources/content/fragments"));
        var vessel = registry.find("fragment_soul_vessel").orElseThrow(() -> new AssertionError(warningText()));
        var reaper = registry.find("fragment_reaper").orElseThrow(() -> new AssertionError(warningText()));
        assertEquals("<dark_green>Soul Vessel</dark_green>", vessel.displayName());
        assertEquals("<dark_green>Reaper</dark_green>", reaper.displayName(), "Ben: \"Change Reaping to Reaper\"");
        assertEquals(java.util.Map.of(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_SOULS, 20.0),
                vessel.modifiers());
        assertEquals(java.util.Map.of(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.SOUL_HARVESTING, 1.0),
                reaper.modifiers());
    }

    /** Positive-only covers the new stats as every fragment (ruling 21): a negative max_souls is refused by name. */
    @Test
    void aNegativeSoulsModifierIsRefused() throws IOException {
        write("bad_vessel.yml", "icon: red_dye\nmodifiers:\n  max_souls: -5\n");
        write("bad_reaper.yml", "icon: red_dye\nmodifiers:\n  soul_harvesting: -1\n");
        FragmentRegistry registry = load();
        assertEquals(0, registry.size(), warningText());
        assertTrue(warningText().contains("bad_vessel.yml") && warningText().contains("max_souls is -5.0"), warningText());
        assertTrue(warningText().contains("bad_reaper.yml") && warningText().contains("soul_harvesting is -1.0"),
                warningText());
    }

    // ------------------------------------------------------------------ section 7.3: behaviour fragments

    /**
     * Ember Cache as shipped: FIVE embers in an even RING, 0/±72/±144 (ruling 37, which replaced ruling 33's reading
     * and ruling 27's three at 0/±40),
     * still Rekindle's burst (8 fire in r4, ruling 27), a target, and no stats.
     */
    @Test
    void theShippedEmberCacheIsABehaviourFragmentWithRekindlesEmbers() {
        FragmentRegistry registry = new FragmentLoader(log, name -> true).loadAll(new File("src/main/resources/content/fragments"));
        var cache = registry.find("fragment_ember_cache").orElseThrow(() -> new AssertionError(warningText()));
        assertTrue(cache.behavioural());
        assertEquals("recall", cache.target());
        assertTrue(cache.modifiers().isEmpty());
        var embers = (io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.ThrowEmbers) cache.addOnHit().get(0);
        assertEquals(List.of(0.0, 72.0, 144.0, -144.0, -72.0), embers.anglesDegrees(), "ruling 37: an even ring");
        assertEquals(4.0, embers.burst().radius(), 0.0, "ruling 27");
        assertEquals(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage(8, "fire"),
                embers.burst().effects().get(0), "ruling 27");
    }

    /** `modify:` and `add_on_cast:` are refused BY NAME on a fragment; the mix of stats and behaviour too. */
    @Test
    void aFragmentsRefusedBehaviourKeysAreNamed() throws IOException {
        String behaviour = "icon: red_dye\ntarget: recall\nadd_on_hit:\n  - { type: visual, visual_id: ember_burst }\n";
        write("with_modify.yml", behaviour + "modify:\n  - { field: cost, flat: 1 }\n");
        write("with_cast.yml", behaviour + "add_on_cast:\n  - { type: visual, visual_id: ember_burst }\n");
        write("mixed.yml", behaviour + "modifiers:\n  max_health: 4\n");
        write("control.yml", behaviour);
        FragmentRegistry registry = load();
        assertEquals(1, registry.size(), "only the control loads: " + warningText());
        assertTrue(warningText().contains("with_modify.yml") && warningText().contains("`modify:`"), warningText());
        assertTrue(warningText().contains("with_cast.yml") && warningText().contains("`add_on_cast:`"), warningText());
        assertTrue(warningText().contains("mixed.yml") && warningText().contains("stats OR behaviour"), warningText());
    }
}
