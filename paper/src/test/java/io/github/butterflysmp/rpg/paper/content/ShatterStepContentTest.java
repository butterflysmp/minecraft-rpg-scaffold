package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.CellKey;
import io.github.butterflysmp.rpg.core.build.FragmentDefinition;
import io.github.butterflysmp.rpg.core.build.Loadout;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.core.combat.AccrualRule;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.paper.adapter.ElementAccrual;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 6, piece two (2026-12-20): the SHIPPED Shatter Step, its Ember Step fragment and its Second Step aspect, read
 * through the real loaders; the {@code gear_score} flag's reach over all shipped content; and the Scorch a trail tick
 * accrues, EXECUTED through the real {@link ElementAccrual}.
 */
class ShatterStepContentTest {

    private static final double EPS = 1e-9;
    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    private Logger log;
    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    void quietLog() {
        log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
    }

    private AbilityRegistry abilities() {
        return new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
    }

    /** S1: Shatter Step as shipped. Ember Step's dash, cooldown and cost; Ben's 40 kinetic on the caster's own score. */
    @Test
    void shatterStepShipsAs40KineticOnTheOwnScore_withEmberStepsDashCooldownAndCost() {
        AbilityDefinition def = abilities().find("shatter_step").orElseThrow(() -> new AssertionError(warnings));
        assertTrue(abilities().find("ember_step").isEmpty(), "the old id is gone");
        assertEquals(160, def.cooldownTicks());
        assertEquals(new ResourceCost("mana", 30), def.cost());
        CastSpec.Dash dash = assertInstanceOf(CastSpec.Dash.class, def.cast());
        assertEquals(12.0, dash.distance(), EPS);
        assertEquals(2.3, dash.speed(), EPS);
        assertEquals(0.3, dash.lift(), EPS);
        assertEquals(new EffectSpec.Damage(40, "kinetic", EffectSpec.ScoredBy.OWN), def.onHit().get(0));
        assertEquals(new EffectSpec.Knockback(1.0), def.onHit().get(1));
        assertEquals(new EffectSpec.Visual("solar_detonation"), def.onHit().get(2));
        assertTrue(def.displayName().contains("Shatter Step"), def.displayName());
    }

    /** S3: the fragment's trail, Ben's numbers and the seat's placeholders, and NO explicit status (Scorch accrues). */
    @Test
    void theEmberStepFragmentShipsTheTrail_andNamesNoStatus() {
        FragmentDefinition f = new FragmentLoader(log, name -> true).loadAll(new File(CONTENT, "fragments"))
                .find("fragment_ember_step").orElseThrow(() -> new AssertionError(warnings));
        assertEquals("shatter_step", f.target());
        assertEquals("fire_charge", f.icon());
        assertEquals(List.of("Shatter Step leaves a burning trail that Scorches."), f.description());
        assertEquals(List.of(new EffectSpec.Trail(2.0, 100, 20, "ember_trail", 5,
                List.of(new EffectSpec.Damage(10, "fire", EffectSpec.ScoredBy.OWN)))), f.addOnHit());
    }

    /** S4: Second Step is a REPEAT of Shatter Step, 1 to 60 ticks, and the loader passes it on the Fire Mage's pool. */
    @Test
    void secondStepIsARepeatRecast_andTheLoaderLetsItNameAPooledAbility() {
        AspectDefinition a = new AspectLoader(log).loadAll(new File(CONTENT, "aspects")).find("second_step")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals("shatter_step", a.target());
        assertEquals(new AspectDefinition.Recast("shatter_step", 1, 60), a.recast());
        assertTrue(a.recast().repeats(a.target()));
        assertEquals(List.of(), a.addOnHit());
        assertEquals(List.of(), a.modify());

        PoolRegistry pools = new PoolRegistry();
        pools.register(new PoolDefinition(new CellKey("mage", "fire"), "Fire Mage", List.of("smolder"),
                List.of("shatter_step", "solar_lance"), new Loadout("smolder", "shatter_step", "solar_lance"),
                List.of(), List.of("second_step")));
        AbilityRegistry abilities = abilities();
        assertEquals(Optional.empty(), AspectLoader.recastRefusal(a, pools, abilities::find), "a repeat is allowed");
        // The control: a recast naming ANOTHER pooled ability is still refused, as section 7.4 rules.
        AspectDefinition other = new AspectDefinition("x", "X", List.of(), "shatter_step", List.of(), List.of(),
                List.of(), new AspectDefinition.Recast("solar_lance", 1, 60));
        assertTrue(AspectLoader.recastRefusal(other, pools, abilities::find).orElse("").contains("in NO pool"));
    }

    /**
     * A2: THE FLAG'S REACH. Two files in all of shipped content say {@code gear_score:}, both {@code own}; every other
     * damage (abilities, weapons, fragments, aspects, enchants, mobs) carries no key and is scaled by the held item, as
     * before. The text walk is the discovery; the loaded walk below confirms what the loader made of it.
     */
    @Test
    void onlyShatterStepAndItsTrailReadTheOwnScore_everythingElseShippedIsAsBefore() throws IOException {
        List<String> saying = new ArrayList<>();
        int files = 0;
        try (Stream<Path> walk = Files.walk(CONTENT.toPath())) {
            for (Path p : walk.filter(q -> q.toString().endsWith(".yml")).toList()) {
                files++;
                for (String line : Files.readAllLines(p)) {
                    String code = line.contains("#") ? line.substring(0, line.indexOf('#')) : line;
                    if (code.contains("gear_score:")) {
                        saying.add(CONTENT.toPath().relativize(p).toString().replace('\\', '/') + " " + code.trim());
                    }
                }
            }
        }
        assertTrue(files > 300, "the walk found the content tree (" + files + " files)");
        // fights/dragon.yml says `gear_score: 350` (RESTATED 2026-12-21, update 7 N: was 100): a FIGHT's mob score, another key, and the walk's positive control.
        // THE MESSAGE TELLS THE AUTHOR WHAT TO DO (the seat's ruling on T10 (a), 2026-12-20). This walk reads EVERY .yml
        // under content/, so it covers the files a vanilla-driven shot's trigger (weapons/), a summon cast (weapons/,
        // armor/) and a summon's own numbers (summons/) are authored in: the two paths whose Caster keeps the baseline
        // own score. The loaded walk below covers less: content/abilities, on_hit only.
        assertEquals(List.of("abilities/shatter_step.yml gear_score: own", "fights/dragon.yml gear_score: 350",
                "fragments/fragment_ember_step.yml gear_score: own"), saying.stream().sorted().toList(),
                "the gear_score: lines in shipped content changed. `gear_score: own` is priced by the caster's own score"
                        + " only on an ability's on_hit or a dash's on_land (CastExecutor.ownScoreFor). The own score is NOT"
                        + " carried by a vanilla-driven shot (CastExecutor.landVanillaShot) or by a summon's hits"
                        + " (SummonBolt): there the own score is the baseline, 100, so do not author it there. On a"
                        + " carried path, add the new line to this list");

        // Loaded: every literal damage of every shipped ability is HELD but Shatter Step's.
        int damages = 0;
        for (AbilityDefinition def : abilities().all()) {
            for (EffectSpec.Damage d : damagesIn(def.onHit())) {
                damages++;
                EffectSpec.ScoredBy expected = def.id().equals("shatter_step") ? EffectSpec.ScoredBy.OWN
                        : EffectSpec.ScoredBy.HELD;
                assertEquals(expected, d.scoredBy(), def.id());
            }
        }
        assertTrue(damages > 20, "the loaded walk saw the abilities' damages (" + damages + ")");
    }

    private static List<EffectSpec.Damage> damagesIn(List<? extends EffectSpec> specs) {
        List<EffectSpec.Damage> out = new ArrayList<>();
        for (EffectSpec s : specs) {
            switch (s) {
                case EffectSpec.Damage d -> out.add(d);
                case EffectSpec.Burst b -> out.addAll(damagesIn(b.effects()));
                case EffectSpec.Area a -> out.addAll(damagesIn(a.effects()));
                case EffectSpec.Trail t -> out.addAll(damagesIn(t.effects()));
                case EffectSpec.Implosion i -> { if (i.damage() != null) out.add(i.damage()); }
                case EffectSpec.ThrowEmbers e -> { if (e.burst() != null) out.addAll(damagesIn(e.burst().effects())); }
                default -> { }
            }
        }
        return out;
    }

    /** An unknown word is refused by name, so a typo cannot silently scale by the held item. */
    @Test
    void anUnknownGearScoreWordIsRefused(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("typo.yml"), """
                id: typo
                display_name: "Typo"
                element: fire
                cooldown_ticks: 20
                cost: { resource: mana, amount: 1 }
                cast: { type: dash, distance: 4, speed: 1.0, lift: 0.2 }
                on_hit:
                  - { type: damage, amount: 5, element: fire, gear_score: mine }
                """);
        AbilityRegistry loaded = new AbilityLoader(log).loadAll(dir.toFile());
        assertTrue(loaded.find("typo").isEmpty(), "refused");
        assertTrue(String.join("\n", warnings).contains("gear_score"), "the refusal names the key: " + warnings);
    }

    /**
     * A3: THE SCORCH A TRAIL TICK PUTS ON A MOB, EXECUTED through the real {@link ElementAccrual} with fire's
     * {@code applies_status: scorch}. A tick of 10 (own score 100), 25 (250) and 40 (400) landing in full (no defence).
     * RESTATED 2026-12-20 (the burn pool, Update 6): stacks 5 / 12 / 20 and caps 5 / 12.5 / 20 became what each tick
     * ADDS to the pool, 30% of what it dealt: 3 / 7.5 / 12, over six ticks.
     */
    @Test
    void theScorchATrailTickAccrues() {
        ElementRegistry elements = new ElementRegistry();
        elements.register(new ElementDefinition("fire", "fire", Component.text("*"), "scorch"));
        StatusRegistry statuses = new StatusRegistry();
        statuses.register(new StatusDefinition.Scorch("scorch"));
        double[] added = new double[3];
        double[] ticks = {10, 25, 40};
        for (int i = 0; i < 3; i++) {
            ElementAccrual.Accrual a = ElementAccrual.forHit(elements, statuses, "fire",
                    io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon(),
                    new DamageOutcome(ticks[i], 1000 - ticks[i])).orElseThrow();
            assertEquals(ElementAccrual.DotKind.SCORCH, a.kind());
            assertEquals(Scorch.DEFAULT_DURATION_TICKS, a.durationTicks());
            assertEquals(6, a.ticks());
            added[i] = a.added();
            System.out.println("TRAIL-SCORCH tick=" + ticks[i] + " added=" + a.added() + " ticks=" + a.ticks()
                    + " duration=" + a.durationTicks());
        }
        assertEquals(3.0, added[0], EPS);
        assertEquals(7.5, added[1], EPS);
        assertEquals(12.0, added[2], EPS);
    }
}
