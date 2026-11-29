package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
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

/** THE SHIPPED HUNGER (the seat's U4, 2026-11-29): Ben's numbers from the file, and a description that states them. */
class HungerContentTest {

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

    private AbilityDefinition hunger() throws IOException {
        try (var in = getClass().getResourceAsStream("/content/abilities/hunger.yml")) {
            assertNotNull(in, "bundled content is missing: hunger.yml");
            Files.write(dir.resolve("hunger.yml"), in.readAllBytes());
        }
        AbilityRegistry registry = new AbilityLoader(log()).loadAll(dir.toFile());
        return registry.find("hunger").orElseThrow(() -> new AssertionError(warnings.toString()));
    }

    @Test
    void hungerLoadsWithBensNumbers() throws IOException {
        AbilityDefinition def = hunger();
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("undead", def.element());
        assertEquals(800, def.cooldownTicks(), "Ben: \"40 second cooldown\"");
        assertEquals(new ResourceCost("mana", 40), def.cost(), "Ben: \"Hunger costs 40 Mana\"");
        assertEquals(new CastSpec.Devour(8.0, 0.5, 1, "undead", "hunger_cast"), def.cast(),
                "Ben: \"1 soul for every mob with less max health ... in a 8 block range\"; \"half of their max health\"");
        assertEquals(List.of(), def.onHit());
    }

    @Test
    void theDescriptionStatesTheFilesNumbers() throws IOException {
        AbilityDefinition def = hunger();
        var devour = (CastSpec.Devour) def.cast();
        String text = String.join(" ", def.description());
        assertTrue(text.contains("within " + (int) devour.radius() + " blocks"), text);
        assertTrue(text.contains("Gain " + devour.soulsPerBody() + " soul"), text);
        assertTrue(text.contains((int) (devour.maxHealthFraction() * 100) + "% of its max health"), text);
    }

    @Test
    void theCastVisualLoads() {
        var visuals = new VisualLoader(log()).loadAll(Path.of("src", "main", "resources", "content", "visuals").toFile());
        assertTrue(visuals.find("hunger_cast").isPresent(), warnings.toString());
    }
}
