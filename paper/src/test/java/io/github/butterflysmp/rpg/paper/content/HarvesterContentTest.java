package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SHIPPED HARVESTER (the seat's U3, 2026-11-29): harvester.yml carries Ben's numbers through the schema's declared
 * forms ({@code amount: all}, {@code type: consumed_burst}), and its description states only its own numbers.
 */
class HarvesterContentTest {

    @TempDir Path dir;

    private final List<String> warnings = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private AbilityRegistry loadBundled(String file) throws IOException {
        try (var in = getClass().getResourceAsStream("/content/abilities/" + file)) {
            assertNotNull(in, "bundled content is missing: " + file);
            Files.write(dir.resolve(file), in.readAllBytes());
        }
        return new AbilityLoader(log()).loadAll(dir.toFile());
    }

    @Test
    void harvesterLoadsWithBensNumbers() throws IOException {
        AbilityDefinition def = loadBundled("harvester.yml").find("harvester").orElseThrow(() ->
                new AssertionError(warnings.toString()));
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("undead", def.element());
        assertEquals(3600, def.cooldownTicks(), "Ben: \"3 minute cooldown\"");
        assertEquals(ResourceCost.allOf(ResourceCost.SOULS), def.cost(), "Ben: \"Harvester Costs all souls\"; no mana");
        assertEquals(new CastSpec.ConsumedBurst(8.0, 1.0, 30, 30, "undead", "harvester_burst"), def.cast(),
                "Ben: \"30 Damage per soul, Radius 8 Plus + 1 Per 30 souls\"");
        assertEquals(List.of(), def.onHit(), "the damage is the cast's own, per soul");
    }

    /** The description is a SEAT PLACEHOLDER; every number it states is the file's own. */
    @Test
    void theDescriptionStatesTheFilesNumbers() throws IOException {
        AbilityDefinition def = loadBundled("harvester.yml").find("harvester").orElseThrow();
        String text = String.join(" ", def.description());
        var burst = (CastSpec.ConsumedBurst) def.cast();
        assertTrue(text.contains((int) burst.damagePerConsumed() + " undead damage per soul"), text);
        assertTrue(text.contains("within " + (int) burst.radius() + " blocks"), text);
        assertTrue(text.contains("+" + (int) burst.radiusPerStep() + " per " + burst.radiusStepEvery() + " souls"), text);
    }

    /** `amount:` takes a number or the word `all`; any other word is refused by name, never read as 0. */
    @Test
    void anUnknownAmountWordIsRefused() throws IOException {
        Files.writeString(dir.resolve("greedy.yml"), "id: greedy\nelement: undead\ncooldown_ticks: 40\ncost:\n  resource: souls\n"
                + "  amount: lots\ncast:\n  type: self\non_hit: []\n", StandardCharsets.UTF_8);
        AbilityRegistry registry = new AbilityLoader(log()).loadAll(dir.toFile());
        assertTrue(registry.find("greedy").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("'lots' is neither a number nor 'all'")), warnings.toString());
    }

    /** Its visual loads, and is the one the cast names. */
    @Test
    void theBurstVisualLoads() {
        var visuals = new VisualLoader(log()).loadAll(Path.of("src", "main", "resources", "content", "visuals").toFile());
        assertTrue(visuals.find("harvester_burst").isPresent(), warnings.toString());
    }
}
