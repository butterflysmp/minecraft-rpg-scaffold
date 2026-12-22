package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.OrbitRing;
import org.bukkit.Color;
import org.bukkit.Particle;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INFERNO AS SHIPPED (Ben's words and answers; the seat's I1 to I10, 2026-12-22), parsed by the loaders we run from the
 * bundled files: 8 fireballs, 6 to 2 blocks, 200 ticks, a turn every 30, a hit every 20 of 80 fire, 6000 ticks and 80 mana
 * (the last two the seat's placeholders), a magma block of 0.4, the orange trail and flash, a red bar.
 */
class InfernoContentTest {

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

    private java.io.File copy(String folder, String... files) throws IOException {
        Path out = dir.resolve(folder);
        Files.createDirectories(out);
        for (String f : files) {
            try (var in = getClass().getResourceAsStream("/content/" + folder + "/" + f)) {
                assertNotNull(in, "bundled content is missing: " + folder + "/" + f);
                Files.write(out.resolve(f), in.readAllBytes());
            }
        }
        return out.toFile();
    }

    private AbilityDefinition inferno() throws IOException {
        AbilityRegistry registry = new AbilityLoader(log()).loadAll(copy("abilities", "inferno.yml"));
        return registry.find("inferno").orElseThrow(() -> new AssertionError("inferno did not load: " + warnings));
    }


    @Test
    void infernoLoadsWithBensNumbersAndTheSeatsPlaceholders() throws IOException {
        AbilityDefinition def = inferno();
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("<gold>Inferno</gold>", def.displayName());
        assertEquals("fire", def.element());
        assertEquals(6000, def.cooldownTicks(), "SEAT PLACEHOLDER, Smolder's 300 s");
        assertEquals("mana", def.cost().resourceId());
        assertEquals(80, def.cost().amount(), "SEAT PLACEHOLDER, Smolder's 80");
        var orbit = assertInstanceOf(CastSpec.Orbit.class, def.cast());
        assertEquals(new CastSpec.Orbit(8, 6.0, 2.0, 200, 30, 20, 1.2, "magma_block", 0.4, "inferno_trail",
                "inferno_flash", 4, "red"), orbit);
        assertEquals(List.of(new EffectSpec.Damage(80, "fire")), def.onHit(), "Ben: \"80 Scales with Gear Score\"");
        assertEquals(List.of(new EffectSpec.Visual("solar_flare_cast")), def.onCast(), "the cast's one sound");
        assertFalse(def.onHit().stream().anyMatch(EffectSpec.Status.class::isInstance), "Scorch by the element only");
        assertEquals(10, OrbitRing.damageTicks(orbit).size(), "ten damage ticks");
    }

    /** I10: the Build screen's two lines, rebuilt from the parsed numbers, so a retuned number with stale prose is red. */
    @Test
    void theDescriptionStatesTheFilesOwnNumbers() throws IOException {
        AbilityDefinition def = inferno();
        var o = (CastSpec.Orbit) def.cast();
        var d = (EffectSpec.Damage) def.onHit().get(0);
        String[] words = {"Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight"};
        assertEquals(List.of(
                words[o.count()] + " fireballs circle you for " + (o.durationTicks() / 20) + "s, closing in.",
                "Mobs inside the ring take " + Math.round(d.amount()) + " fire damage each second and scorch."),
                def.description());
        assertEquals(20, o.intervalTicks(), "\"each second\" is 20 ticks");
    }

    /** I7: the trail and the flash, parsed by the visual loader: the Phalanx's DUST, sizes and counts, in orange. */
    @Test
    void theTrailAndTheFlashAreThePhalanxsDustInOrange() throws IOException {
        VisualRegistry visuals = new VisualLoader(log()).loadAll(copy("visuals", "inferno_trail.yml", "inferno_flash.yml"));
        var trail = only(visuals, "inferno_trail");
        assertEquals(Particle.DUST, trail.particle());
        assertEquals(1, trail.count());
        assertEquals(0.0, trail.spread());
        assertEquals(Color.fromRGB(255, 140, 0), trail.dust().getColor());
        assertEquals(1.5f, trail.dust().getSize());
        assertTrue(trail.longDistance());
        var flash = only(visuals, "inferno_flash");
        assertEquals(Particle.DUST, flash.particle());
        assertEquals(3, flash.count());
        assertEquals(0.1, flash.spread());
        assertEquals(Color.fromRGB(255, 200, 60), flash.dust().getColor());
        assertEquals(2.0f, flash.dust().getSize());
        assertTrue(flash.longDistance());
    }

    /** Every reference resolves through the validator we run: the trail, the flash, the cast's sound, the block, fire. */
    @Test
    void theShippedFileHasNoDanglingReference() throws IOException {
        var abilities = new AbilityLoader(log()).loadAll(copy("abilities", "inferno.yml"));
        var visuals = new VisualLoader(log()).loadAll(copy("visuals", "inferno_trail.yml", "inferno_flash.yml",
                "solar_flare_cast.yml"));
        var elements = new ElementRegistry();
        elements.register(new ElementDefinition("fire", "fire"));
        var problems = new ContentValidator(visuals, new StatusRegistry(), elements, id -> true, id -> true)
                .validate(abilities);
        assertEquals(1, abilities.size());
        assertEquals(3, visuals.size());
        assertTrue(problems.isEmpty(), problems.toString());
    }

    /**
     * The validator's orbit arms, CAUSED (no shipped content reaches them): a file whose trail names no visual, whose
     * flash holds a sound and whose body is not a block, loaded by the loader we run and walked by the checks the boot
     * runs. The block check takes the block predicate, so the "is a block" answer is the test's: blaze_rod is refused.
     */
    @Test
    void theValidatorNamesAMissingVisualASoundInTheFlashAndANonBlock() throws IOException {
        java.nio.file.Path abilitiesDir = dir.resolve("bad");
        Files.createDirectories(abilitiesDir);
        String shipped;
        try (var in = getClass().getResourceAsStream("/content/abilities/inferno.yml")) {
            shipped = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        String bad = shipped.replace("trail: inferno_trail", "trail: nowhere")
                .replace("flash: inferno_flash", "flash: loud")
                .replace("block: magma_block", "block: blaze_rod");
        assertTrue(bad.contains("trail: nowhere") && bad.contains("flash: loud") && bad.contains("block: blaze_rod"),
                "CONTROL: all three replacements landed");
        Files.writeString(abilitiesDir.resolve("inferno.yml"), bad);
        var abilities = new AbilityLoader(log()).loadAll(abilitiesDir.toFile());
        assertEquals(1, abilities.size(), warnings.toString());
        var visuals = new VisualRegistry();
        visuals.register(new VisualDefinition("loud", List.of(new VisualSpec.Sound("entity.blaze.shoot",
                org.bukkit.NamespacedKey.minecraft("entity.blaze.shoot"), 1f, 1f))));
        visuals.register(new VisualDefinition("solar_flare_cast", List.of(new VisualSpec.Sound("item.firecharge.use",
                org.bukkit.NamespacedKey.minecraft("item.firecharge.use"), 1f, 0.7f))));
        var elements = new ElementRegistry();
        elements.register(new ElementDefinition("fire", "fire"));
        var problems = new ContentValidator(visuals, new StatusRegistry(), elements, id -> true, id -> true)
                .validate(abilities);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("orbit trail visual 'nowhere', which no visual defines"), problems.get(0));
        assertTrue(problems.get(1).contains("orbit flash visual 'loud', which contains a sound"), problems.get(1));
        var blocks = ContentValidator.validateOrbitBodies(abilities, id -> id.equals("magma_block"));
        assertEquals(List.of("ability 'inferno' names orbit body block 'blaze_rod', which is not a block: its cast will"
                + " spawn no bodies"), blocks);
        // CONTROL: the shipped file's magma_block passes the same predicate.
        assertEquals(List.of(), ContentValidator.validateOrbitBodies(
                new AbilityLoader(log()).loadAll(copy("abilities", "inferno.yml")), id -> id.equals("magma_block")));
    }

    private static VisualSpec.Particles only(VisualRegistry visuals, String id) {
        var steps = visuals.find(id).orElseThrow(() -> new AssertionError(id + " did not load")).steps();
        assertEquals(1, steps.size(), id);
        return assertInstanceOf(VisualSpec.Particles.class, steps.get(0));
    }
}
