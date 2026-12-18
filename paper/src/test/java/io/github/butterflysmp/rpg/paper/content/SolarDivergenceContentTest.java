package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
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
 * S1 to S3 (the seat's build brief, Solar Divergence part 3, 2026-12-15): the SHIPPED {@code solar_divergence.yml}, loaded
 * by the real loaders. Every number is Ben's or a dated SEAT PLACEHOLDER; no description and no flair line; its visuals
 * resolve; and #560's Strength rule is met in play: the shipped pools offer it only in a melee cell, so it is not refused.
 */
class SolarDivergenceContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();
    private static final Path FILE = CONTENT.toPath().resolve(Path.of("abilities", "solar_divergence.yml"));

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("SolarDivergenceContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() { }
            @Override public void close() { }
        });
    }

    private AbilityRegistry shippedAbilities() {
        return new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
    }

    /** S1: the shipped file, parsed whole: Ben's numbers and the seat's placeholders, nothing else. */
    @Test
    void s1_itLoadsWithBensNumbersAndTheSeatsPlaceholders() {
        AbilityDefinition a = shippedAbilities().find("solar_divergence").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals("<gold>Solar Divergence</gold>", a.displayName(), "Ben's name, in the form Solar Flare's takes");
        assertEquals("fire", a.element());
        assertEquals(7200, a.cooldownTicks(), "Ben: 6 minutes");
        assertEquals(new ResourceCost("strength", 70), a.cost(), "Ben: 70 strength");
        assertEquals(new CastSpec.Window(200, 3, "red",
                new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0),
                new CastSpec.Window.Attack(
                        new CastSpec.Window.Fireball(20.0, 2.0, "solar_flare_trail", "fire_charge", 2.5, "solar_flare_cast",
                                5.0, "solar_flare_burst", 200.0),
                        new CastSpec.Window.Crash(1.5, 8.0, 260.0, "solar_flare_burst"))), a.cast());   // G4, 2026-12-17: was null
        assertEquals(List.of(), a.description(), "no description key");
        assertEquals(List.of(), a.onHit());
        assertEquals(List.of(), a.onCast());
    }

    /** F1, PRE-RULED: content says 20 blocks, and the flight's lifetime is tied to it: 10 ticks at 2.0. */
    @Test
    void f1_theShippedRangeIsTwentyBlocksOfTenTicks() {
        var attack = ((CastSpec.Window) shippedAbilities().find("solar_divergence").orElseThrow().cast()).attack();
        assertEquals(10, attack.fireball().lifetimeTicks());
        assertEquals(20.0, attack.fireball().lifetimeTicks() * attack.fireball().speed());
    }

    /** S1: NO description key, NO flavor key (flair lines are Ben's alone). Read off the file's own keys. */
    @Test
    void s1_noDescriptionAndNoFlair() throws IOException {
        List<String> keys = Files.readAllLines(FILE, StandardCharsets.UTF_8).stream()
                .filter(l -> !l.startsWith("#") && !l.startsWith(" ") && l.contains(":"))
                .map(l -> l.substring(0, l.indexOf(':')))
                .toList();
        assertEquals(List.of("id", "display_name", "element", "cooldown_ticks", "cost", "cast", "on_hit"), keys);
        assertFalse(keys.contains("description"));
        assertFalse(keys.contains("flavor"));
    }

    /** Its four visuals resolve against the shipped visuals, through the validator's window arm. */
    @Test
    void itsVisualsResolve() {
        assertEquals(List.of(), validator().validate(shippedAbilities()));
    }

    /**
     * CONTROL for the validator's window arm: a fireball trail and a crash blast naming no visual are each reported, by
     * the arm their cast takes. Without it, the row above would pass on an arm that checks nothing.
     */
    @Test
    void theWindowArmReportsAnAttacksMissingVisuals() throws IOException {
        String text = Files.readString(FILE, StandardCharsets.UTF_8)
                .replace("trail: solar_flare_trail", "trail: no_such_trail")
                .replace("      pulse: solar_flare_burst                  # Solar Flare's burst: SEAT", "      pulse: no_such_blast   # SEAT");   // G4: the crash now names a pulse
        Files.writeString(dir.resolve("solar_divergence.yml"), text, StandardCharsets.UTF_8);
        var problems = validator().validate(new AbilityLoader(log).loadAll(dir.toFile()));
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("attack fireball names trail visual 'no_such_trail'"), problems.toString());
        assertTrue(problems.get(1).contains("no_such_blast"), problems.toString());
        assertTrue(problems.get(1).contains("attack crash"), problems.toString());
    }

    private ContentValidator validator() {
        return new ContentValidator(new VisualLoader(log).loadAll(new File(CONTENT, "visuals")),
                new StatusLoader(log).loadAll(new File(CONTENT, "statuses")),
                new ElementLoader(log).loadAll(new File(CONTENT, "elements")), k -> true, k -> true);
    }

    /**
     * S3: #560's STRENGTH RULE, MET IN PLAY. The shipped abilities and pools, loaded in RpgPlugin's order, then the rule
     * (AbilityLoader.refuseStrengthOutsideMelee): no "Refusing" line, and solar_divergence is kept. CONTROL: against no
     * pools at all the same shipped file IS refused by name, so the rule ran and can see it.
     */
    @Test
    void s3_theShippedFileLoadsWithNoRefusingLine() {
        AbilityRegistry abilities = shippedAbilities();
        var fragments = new FragmentLoader(log, name -> true).loadAll(new File(CONTENT, "fragments"));
        var aspects = new AspectLoader(log).loadAll(new File(CONTENT, "aspects"));
        PoolRegistry pools = new PoolLoader(log).loadAll(new File(CONTENT, "builds"),
                id -> abilities.find(id).isPresent(), id -> fragments.find(id).isPresent(),
                id -> aspects.find(id).map(io.github.butterflysmp.rpg.core.build.AspectDefinition::target),
                id -> fragments.find(id).map(io.github.butterflysmp.rpg.core.build.FragmentDefinition::target));
        AbilityRegistry kept = new AbilityLoader(log).refuseStrengthOutsideMelee(abilities, pools);
        assertEquals(List.of(), warnings.stream().filter(w -> w.startsWith("Refusing")).toList());
        assertTrue(kept.find("solar_divergence").isPresent());
        assertEquals(List.of(), warnings);

        AbilityRegistry none = new AbilityLoader(log).refuseStrengthOutsideMelee(abilities, new PoolRegistry());
        assertFalse(none.find("solar_divergence").isPresent(), "CONTROL: no pool offers it, so it is refused");
        assertTrue(warnings.stream().anyMatch(w -> w.startsWith("Refusing ability 'solar_divergence.yml'")), warnings.toString());
    }
}
