package io.github.butterflysmp.rpg.paper.content;

import net.kyori.adventure.text.Component;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.CellKey;
import io.github.butterflysmp.rpg.core.build.Loadout;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The walk is the interesting part, and it is pure map lookups, so no server.
 * The two Registry questions arrive as predicates for exactly that reason.
 */
class ContentValidatorTest {

    private static final Predicate<NamespacedKey> ALL_EXIST = key -> true;
    private static final Predicate<NamespacedKey> NONE_EXIST = key -> false;

    private static AbilityRegistry abilitiesWith(List<EffectSpec> onHit) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("solar_grenade", "Solar Grenade", "fire", 200, new ResourceCost("mana", 40),
                new CastSpec.Projectile(1.2, 0.03, 100), onHit));
        return registry;
    }

    private static VisualRegistry visualsWith(String... ids) {
        var registry = new VisualRegistry();
        for (String id : ids) {
            registry.register(new VisualDefinition(id,
                    // EVERY field stated rather than defaulted: the record deliberately has no
                    // convenience constructor, so no construction can be silent about its extra --
                    // nor, since beams, about its dust data or its per-block density. The rule was
                    // written for `speed` and it was tempting to add a 4-arg ladder when the record
                    // grew; there is exactly ONE construction site outside the loader (this one),
                    // so keeping the rule cost a single line and buys the same guarantee for three
                    // fields instead of one.
                    List.of(new VisualSpec.Particles(Particle.FLAME, 40, 0.6, 1.0,
                            null, VisualSpec.DEFAULT_SAMPLES_PER_BLOCK))));
        }
        return registry;
    }

    private static StatusRegistry statusesWith(String... ids) {
        var registry = new StatusRegistry();
        for (String id : ids) {
            registry.register(new StatusDefinition.Fire(id));
        }
        return registry;
    }

    /** The seven real elements, so any test content wearing a valid element resolves. */
    private static final String[] REAL_ELEMENTS =
            {"fire", "water", "nature", "undead", "void", "wither", "kinetic"};

    private static ElementRegistry elementsWith(String... ids) {
        var registry = new ElementRegistry();
        for (String id : ids) {
            registry.register(new ElementDefinition(id, id));
        }
        return registry;
    }

    private static ContentValidator validator(VisualRegistry visuals, StatusRegistry statuses) {
        return new ContentValidator(visuals, statuses, elementsWith(REAL_ELEMENTS), ALL_EXIST, ALL_EXIST);
    }

    private static EffectSpec.Area areaContaining(EffectSpec.Targeted... effects) {
        return new EffectSpec.Area(4.0, 100, 20, List.of(effects));
    }

    @Test
    void resolvedReferencesProduceNoProblems() {
        var abilities = abilitiesWith(List.of(
                new EffectSpec.Visual("solar_detonation"),
                areaContaining(new EffectSpec.Status("scorch", 40, 0))));

        var problems = validator(visualsWith("solar_detonation"), statusesWith("scorch")).validate(abilities);

        assertTrue(problems.isEmpty(), problems.toString());
    }

    /** Slice 5: an aspect's appended effects are checked as an ability's are -- a dangling visual is named. */
    @Test
    void anAspectsDanglingVisualIsReportedByAspect() {
        var aspect = new io.github.butterflysmp.rpg.core.build.AspectDefinition("glow", "Glow", List.of(), "solar_lance",
                List.of(new EffectSpec.Visual("nope")), List.of(new EffectSpec.Visual("solar_detonation")), List.of());
        var problems = validator(visualsWith("solar_detonation"), statusesWith()).validateAspects(List.of(aspect));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("aspect 'glow'") && problems.get(0).contains("nope"), problems.toString());
    }

    /** Section 7.3: a behaviour fragment's appended effects are checked like an aspect's; a stat fragment passes. */
    @Test
    void aBehaviourFragmentsDanglingVisualIsReportedByFragment() {
        var cache = new io.github.butterflysmp.rpg.core.build.FragmentDefinition("cache", "Cache", "blaze_powder",
                List.of(), java.util.Map.of(), "recall", List.of(new EffectSpec.Visual("nope")));
        var vigor = new io.github.butterflysmp.rpg.core.build.FragmentDefinition("vigor", "Vigor", "red_dye", List.of(),
                java.util.Map.of(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_HEALTH, 4.0));
        var problems = validator(visualsWith("solar_detonation"), statusesWith()).validateFragments(List.of(cache, vigor));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("fragment 'cache'") && problems.get(0).contains("nope"), problems.toString());
    }

    @Test
    void danglingTopLevelVisualIdIsReported() {
        var abilities = abilitiesWith(List.of(new EffectSpec.Visual("nope")));

        var problems = validator(visualsWith("solar_detonation"), statusesWith("scorch")).validate(abilities);

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("solar_grenade"), problems.toString());
        assertTrue(problems.get(0).contains("nope"), problems.toString());
    }

    /**
     * The decisive case. solar_grenade's only status sits inside its area, so a
     * validator that walked only the top-level on_hit list would pass this while
     * checking nothing. Testing a bad top-level visual_id would not expose it.
     */
    @Test
    void danglingStatusIdNestedInsideAnAreaIsReported() {
        var abilities = abilitiesWith(List.of(
                new EffectSpec.Visual("solar_detonation"),          // resolves
                areaContaining(
                        new EffectSpec.Damage(2, "fire"),    // no reference
                        new EffectSpec.Status("nope", 40, 0))));    // dangles, one level down

        var problems = validator(visualsWith("solar_detonation"), statusesWith("scorch")).validate(abilities);

        assertEquals(1, problems.size(), "the nested status must be found: " + problems);
        assertTrue(problems.get(0).contains("solar_grenade"), problems.toString());
        assertTrue(problems.get(0).contains("nope"), problems.toString());
        assertTrue(problems.get(0).contains("status_id"), problems.toString());
    }

    /**
     * The same trap as the nested-area case, one effect type over. When scorch moved into
     * a burst, a validator that only knew about Area would have stopped checking it --
     * silently, and while still passing every other test.
     */
    @Test
    void danglingStatusIdNestedInsideABurstIsReported() {
        var abilities = abilitiesWith(List.of(
                new EffectSpec.Visual("solar_detonation"),                 // resolves
                new EffectSpec.Burst(4.0, List.of(
                        new EffectSpec.Damage(6, "fire"),           // no reference
                        new EffectSpec.Status("nope", 40, 0)))));          // dangles

        var problems = validator(visualsWith("solar_detonation"), statusesWith("scorch")).validate(abilities);

        assertEquals(1, problems.size(), "the status nested in the burst must be found: " + problems);
        assertTrue(problems.get(0).contains("solar_grenade"), problems.toString());
        assertTrue(problems.get(0).contains("nope"), problems.toString());
        assertTrue(problems.get(0).contains("status_id"), problems.toString());
    }

    @Test
    void effectsWithoutReferencesAreIgnored() {
        var abilities = abilitiesWith(List.of(
                new EffectSpec.Damage(12, "fire"),
                new EffectSpec.Heal(5),
                new EffectSpec.Knockback(1.5)));

        assertTrue(validator(visualsWith(), statusesWith()).validate(abilities).isEmpty());
    }

    @Test
    void everyDanglingReferenceIsReportedNotJustTheFirst() {
        var abilities = abilitiesWith(List.of(
                new EffectSpec.Visual("no_visual"),
                areaContaining(new EffectSpec.Status("no_status", 40, 0))));

        var problems = validator(visualsWith(), statusesWith()).validate(abilities);

        assertEquals(2, problems.size(), problems.toString());
    }

    /**
     * A DANGLING on_cast visual_id is reported, and the report says on_cast.
     *
     * It needs its own walk because on_cast is a separate list from on_hit -- a validator that
     * only walked on_hit would pass a weapon whose cast sound names a file that does not exist,
     * and the symptom in game is SILENCE, which is indistinguishable from a weapon that was never
     * given a cast sound at all. Exactly the invisibility that makes a dangling visual_id a named
     * warning rather than a quiet no-op everywhere else in this class.
     *
     * Mutation: delete the onCast loop in ContentValidator.validate -> 0 problems, reddens.
     */
    @Test
    void aDanglingOnCastVisualIsReportedAndNamedAsOnCast() {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("flint_bolt", "Fire Bolt", "fire", 24, new ResourceCost("mana", 5),
                new CastSpec.Projectile(1.4, 0.05, 40, "flint_trail"),
                List.of(new EffectSpec.Visual("flint_impact")), List.of(),
                List.of(new EffectSpec.Visual("no_such_cast_visual"))));

        // flint_trail is registered too, so the ONLY dangling id here is the on_cast one. It was
        // not, until casts began being walked: this fixture's trail had never resolved either, and
        // the assertion below passed only because nothing looked at a cast's own visual ids. The
        // fixture, not the check, was what needed correcting -- a projectile naming a trail that
        // does not exist IS a problem, and had been an unreported one for two slices.
        var problems = validator(visualsWith("flint_impact", "flint_trail"), statusesWith())
                .validate(registry);

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("on_cast"),
                "the problem must say which list it came from: " + problems.get(0));
        assertTrue(problems.get(0).contains("no_such_cast_visual"), problems.get(0));
    }

    /** A well-formed key that names no effect. Only a live Registry knows; hence the seam. */
    @Test
    void potionTypeThatNamesNoEffectIsReported() {
        var statuses = new StatusRegistry();
        statuses.register(new StatusDefinition.Potion("sluggish", NamespacedKey.minecraft("slowness")));

        var problems = new ContentValidator(visualsWith(), statuses, elementsWith(REAL_ELEMENTS), NONE_EXIST, ALL_EXIST)
                .validate(new AbilityRegistry());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("sluggish"), problems.toString());
        assertTrue(problems.get(0).contains("slowness"), problems.toString());
    }

    @Test
    void soundKeyThatNamesNoSoundEventIsReported() {
        var visuals = new VisualRegistry();
        visuals.register(new VisualDefinition("boom", List.of(
                new VisualSpec.Sound("entity.blaze.shoot",
                        NamespacedKey.minecraft("entity.blaze.shoot"), 1.0f, 1.0f))));

        var problems = new ContentValidator(visuals, statusesWith(), elementsWith(REAL_ELEMENTS), ALL_EXIST, NONE_EXIST)
                .validate(new AbilityRegistry());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("boom"), problems.toString());
        assertTrue(problems.get(0).contains("entity.blaze.shoot"), problems.toString());
    }

    /**
     * The content we actually ship, parsed by the loaders we actually run. A replica
     * built by hand here would keep passing after someone renamed scorch.yml.
     *
     * Only the ability -> visual/status references are checked: the Registry lookups
     * need a server, and they are exactly what the predicate seam exists to defer.
     */
    @Test
    void bundledContentHasNoDanglingReferences(@TempDir Path dir) throws IOException {
        var log = Logger.getLogger("ContentValidatorTest-" + System.nanoTime());
        // RESTATED 2026-12-20 (Purify, update 6 piece three): solar_grenade.yml is deleted, and with it the rooted_TEMP
        // burst fixture, so rooted.yml is no longer staged (scorch.yml only, size 1, as this note predicted). The shipped
        // ability is now purify.yml, whose two visuals (its sound, and the purify effect's own) must resolve.
        //
        // WHAT THIS ROW NO LONGER DOES (Update 6 tidy, T9, 2026-12-20; the seat's review of #645): it stages NO status
        // nested in a burst from shipped files. purify.yml's on_hit is a visual and a purify effect and names no status,
        // so scorch.yml is loaded here and referenced by nothing; with solar_grenade.yml gone, no shipped ability file
        // is parsed by this row with a status inside a burst. The nested-status shape is covered by FIXTURE rows in
        // this file, built by hand and not from shipped YAML:
        //   danglingStatusIdNestedInsideAnAreaIsReported    a dangling status inside an area, reported
        //   danglingStatusIdNestedInsideABurstIsReported    a dangling status inside a burst, reported
        //   resolvedReferencesProduceNoProblems             a status inside an AREA that resolves, silent
        //   aSlamWhoseReferencesResolveIsSILENT             a status inside a slam's burst (on_land) that resolves, silent
        // No row here has a RESOLVING status inside an on_hit burst; the two silent rows are the area and the slam.
        var abilities = new AbilityLoader(log).loadAll(copyBundled(dir, "abilities", "purify.yml"));
        var visuals = new VisualLoader(log).loadAll(copyBundled(dir, "visuals", "recall_cast.yml", "crystal_motes.yml"));
        var statuses = new StatusLoader(log).loadAll(copyBundled(dir, "statuses", "scorch.yml"));

        assertEquals(1, abilities.size(), "bundled ability failed to load");
        assertEquals(2, visuals.size(), "bundled visual failed to load");
        assertEquals(1, statuses.size(), "bundled statuses failed to load");

        var problems = validator(visuals, statuses).validate(abilities);

        assertTrue(problems.isEmpty(), problems.toString());
    }

    /**
     * THE SHIPPED FLINT STAFF, parsed by the loaders that actually run, asserted against the
     * numbers cfde822 authored -- not a hand-built replica, which would keep passing after
     * someone edited the yml.
     *
     * <p>The `speed` assertions are the load-bearing ones and they are why this test exists at
     * all. `speed` is Bukkit's `extra`, and the schema default is 1.0 -- because the 6-arg
     * spawnParticle this adapter used to call passed 1.0, so every older visual was authored by
     * eye against it. cfde822's staff used 0.0 everywhere EXCEPT the impact flame's 0.05. An
     * omitted `speed` in either new file would therefore be a fast outward spray where the old
     * repo had none, and nothing else in the build would notice: the file parses, the visual
     * plays, and only a boot would show it -- against a bolt nobody has seen before, which is
     * exactly the reading this slice must not spend twice.
     *
     * <p>It also proves the wiring end to end: trail -> the cast, on_cast -> the trigger, and
     * every visual_id resolving to a file that exists.
     */
    @Test
    void theShippedFlintStaffCarriesCfde822sNumbers(@TempDir Path dir) throws IOException {
        var log = Logger.getLogger("ContentValidatorTest-" + System.nanoTime());
        var visuals = new VisualLoader(log).loadAll(
                copyBundled(dir, "visuals", "flint_cast.yml", "flint_trail.yml", "flint_impact.yml"));
        var weapons = new WeaponLoader(log).loadAll(copyBundled(dir, "weapons", "flint_staff.yml"));

        assertEquals(3, visuals.size(), "a bundled flint visual failed to parse");
        assertEquals(1, weapons.size(), "flint_staff.yml failed to parse");

        // --- the trail: FLAME x2 spread 0.05 speed 0.0, SMOKE x1 spread 0.03 speed 0.0 ---
        var trail = visuals.find("flint_trail").orElseThrow().steps();
        var trailFlame = assertInstanceOf(VisualSpec.Particles.class, trail.get(0));
        assertEquals(Particle.FLAME, trailFlame.particle());
        assertEquals(2, trailFlame.count());
        assertEquals(0.05, trailFlame.spread(), 1e-9);
        assertEquals(0.0, trailFlame.speed(), 1e-9, "cfde822's trail flame does not drift");
        var trailSmoke = assertInstanceOf(VisualSpec.Particles.class, trail.get(1));
        assertEquals(Particle.SMOKE, trailSmoke.particle());
        assertEquals(1, trailSmoke.count());
        assertEquals(0.03, trailSmoke.spread(), 1e-9);
        assertEquals(0.0, trailSmoke.speed(), 1e-9, "nor its smoke");

        // --- the impact: FLAME x14 spread 0.2 SPEED 0.05 (the one non-zero), SMOKE x4 speed 0 ---
        var impact = visuals.find("flint_impact").orElseThrow().steps();
        var impactFlame = assertInstanceOf(VisualSpec.Particles.class, impact.get(0));
        assertEquals(14, impactFlame.count());
        assertEquals(0.2, impactFlame.spread(), 1e-9);
        assertEquals(0.05, impactFlame.speed(), 1e-9,
                "the ONE non-zero extra in the whole staff -- what puffs the burst outward");
        assertEquals(0.0, assertInstanceOf(VisualSpec.Particles.class, impact.get(1)).speed(), 1e-9);

        // --- the wiring: the trigger names the trail, and announces itself on cast ---
        var trigger = weapons.find("flint_staff").orElseThrow().triggers().get(0);
        var cast = assertInstanceOf(CastSpec.Projectile.class, trigger.ability().cast());
        assertEquals("flint_trail", cast.trail(), "the bolt must leave something behind it");
        assertEquals("flint", cast.item(),
                "and it must BE something -- cfde822's bolt was a real flint item, not bare particles");
        assertEquals(List.of(new EffectSpec.Visual("flint_cast")), trigger.ability().onCast(),
                "and must be audible on the frame the trigger is pressed");

        // --- and nothing dangles ---
        assertTrue(validator(visuals, statusesWith("scorch")).validateWeapons(weapons.all()).isEmpty(),
                "every visual_id the staff names must resolve");
    }

    // --- pool -> element cross-reference (replaced the kit check when kits were removed) ---

    private static ContentValidator bareValidator() {
        return new ContentValidator(visualsWith(), statusesWith(), elementsWith(REAL_ELEMENTS), ALL_EXIST, ALL_EXIST);
    }

    private static PoolDefinition pool(String classId, String elementId) {
        return new PoolDefinition(new CellKey(classId, elementId), classId + " " + elementId,
                List.of("ult"), List.of("act_a", "act_b"), new Loadout("ult", "act_a", "act_b"));
    }

    @Test
    void aPoolFiledUnderARealElementProducesNoProblems() {
        var problems = bareValidator().validatePools(List.of(pool("ranger", "fire")));
        assertTrue(problems.isEmpty(), problems.toString());
    }

    /** An unknown element on a pool warns, the same checkElement seam as a damage effect. */
    @Test
    void aPoolNamingAnUnknownElementIsReported() {
        var problems = bareValidator().validatePools(List.of(pool("ranger", "plasma")));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("plasma") && problems.get(0).contains("element"), problems.toString());
        assertTrue(problems.get(0).contains("pool 'ranger/plasma'"), "the warning names the pool: " + problems);
    }

    // --- element -> definition validation (element is inert identity; a bad one warns) ---

    @Test
    void danglingElementOnAnAbilityIsReported() {
        var abilities = new AbilityRegistry();
        abilities.register(new AbilityDefinition("x", "X", "plasma",
                0, ResourceCost.FREE, new CastSpec.Self(), List.of()));

        var problems = validator(visualsWith(), statusesWith()).validate(abilities);

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("plasma"), problems.toString());
        assertTrue(problems.get(0).contains("element"), problems.toString());
    }

    /** The Damage arm of checkEffect, reached by the Area recursion -- nested elements too. */
    @Test
    void danglingElementOnANestedDamageEffectIsReported() {
        var abilities = abilitiesWith(List.of(areaContaining(new EffectSpec.Damage(2, "plasma"))));

        var problems = validator(visualsWith(), statusesWith()).validate(abilities);

        assertTrue(problems.stream().anyMatch(p -> p.contains("plasma") && p.contains("element")),
                problems.toString());
    }

    @Test
    void aValidElementProducesNoProblem() {
        var abilities = abilitiesWith(List.of(new EffectSpec.Damage(2, "void")));

        assertTrue(validator(visualsWith(), statusesWith()).validate(abilities).isEmpty());
    }

    // --- mobs: base_entity must name a real LIVING entity -------------------------------------------

    private static final java.util.function.Predicate<String> LIVING = name -> name.equals("wither_skeleton");
    private static final java.util.function.Predicate<String> EXISTS =
            name -> name.equals("wither_skeleton") || name.equals("arrow");

    private static java.util.List<io.github.butterflysmp.rpg.core.mob.MobDefinition> mob(String baseEntity) {
        return java.util.List.of(
                new io.github.butterflysmp.rpg.core.mob.MobDefinition("knell", baseEntity, "Knell", 360));
    }

    @Test
    void aMobNamingARealLivingEntityIsClean() {
        assertTrue(validator(visualsWith(), statusesWith())
                .validateMobs(mob("wither_skeleton"), EXISTS, LIVING).isEmpty());
    }

    @Test
    void aMobNamingNoEntityAtAllIsReported() {
        var problems = validator(visualsWith(), statusesWith())
                .validateMobs(mob("wither_skeletn"), EXISTS, LIVING);

        assertEquals(1, problems.size());
        assertTrue(problems.get(0).contains("knell"), problems.toString());
        assertTrue(problems.get(0).contains("wither_skeletn"), problems.toString());
    }

    /**
     * The check that earns its keep. "arrow" is a perfectly real EntityType, so an existence-only
     * check passes it -- and then /rpg spawn ClassCastExceptions on a non-LivingEntity, weeks later,
     * for whoever tries it. Redden by dropping the isAlive half and this is the test that fails.
     */
    @Test
    void aMobNamingARealButNonLivingEntityIsReported() {
        var problems = validator(visualsWith(), statusesWith())
                .validateMobs(mob("arrow"), EXISTS, LIVING);

        assertEquals(1, problems.size());
        assertTrue(problems.get(0).contains("not a living entity"), problems.toString());
    }

    /** Copies the named shipped resources into their own directory and returns that directory. */
    private static File copyBundled(Path root, String kind, String... files) throws IOException {
        Path dir = Files.createDirectories(root.resolve(kind));
        for (String file : files) {
            try (var in = ContentValidatorTest.class.getResourceAsStream("/content/" + kind + "/" + file)) {
                assertNotNull(in, "bundled content is missing from the classpath: " + kind + "/" + file);
                Files.write(dir.resolve(file), in.readAllBytes());
            }
        }
        return dir.toFile();
    }

    // --- the beam: a cast can now name a visual, and not every visual may be one ----------

    /** An ability whose Ray names {@code beam} as its beam visual. */
    private static AbilityRegistry rayNaming(String beam) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("lapis", "Lapis", "kinetic",
                20, new ResourceCost("mana", 10), new CastSpec.Ray(26, beam), List.of()));
        return registry;
    }

    private static VisualRegistry visualWithSteps(String id, VisualSpec... steps) {
        var registry = new VisualRegistry();
        registry.register(new VisualDefinition(id, List.of(steps)));
        return registry;
    }

    private static VisualSpec.Particles anyDust() {
        return new VisualSpec.Particles(Particle.DUST, 1, 0.0, 0.0,
                new Particle.DustOptions(Color.fromRGB(40, 90, 240), 1.2f), 4.0);
    }

    /**
     * A CAST'S visual id dangles exactly as invisibly as an effect's, so it is walked too.
     *
     * <p>Before this the validator walked on_hit and on_cast but never the CAST, so a mistyped
     * beam -- or a mistyped projectile trail, which has been possible for two slices -- produced a
     * weapon that fired, resolved, damaged, and simply drew no line, with one warnOnce buried in
     * the log at first use rather than a named problem at boot.
     *
     * <p>Mutation: drop the checkCast call from validate() -> this reddens.
     */
    @Test
    void aBeamNamingNoKnownVisualIsANamedProblem() {
        var problems = validator(visualsWith("something_else"), statusesWith())
                .validate(rayNaming("lapis_beam"));

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("lapis_beam"), problems.toString());
        assertTrue(problems.get(0).contains("beam visual"), problems.toString());
    }

    /**
     * A BEAM MAY NOT NAME A VISUAL CONTAINING A SOUND STEP, AND THIS IS THE ONLY CHECK THAT SAYS SO.
     *
     * <p><b>The failure it prevents is aim-dependent and intermittent, which is why it is worth a
     * boot problem rather than a comment.</b> {@code presentAlong} is called once per CHUNK-COLUMN
     * SEGMENT, so a sound inside a beam visual plays one to three times for the same weapon
     * depending on how many chunk planes the shot happens to cross. Its loudness would depend on
     * which way the player is facing. Nobody would read that as a content mistake; they would read
     * it as a bug in the sound engine and go looking in the wrong place.
     *
     * <p>{@code VisualSpec} permits Particles and Sound. Leaving the bound at the full sealed set
     * because the one beam that exists happens not to carry a sound is how a schema grows behaviour
     * nobody chose -- the same argument that types {@code AbilityDefinition.onCast} as
     * {@code List<EffectSpec.Visual>} rather than {@code Untargeted}.
     *
     * <p>Note it is only refused FOR A BEAM. The identical visual presented at a point is fine, and
     * the second half of this test asserts that, because a check that rejected the sound outright
     * would be a different and wrong rule.
     *
     * <p>Mutation: drop the anyMatch clause in checkCast -> the first half reddens with an empty
     * problem list.
     */
    @Test
    void aBeamNamingAVisualThatContainsASoundIsANamedProblem() {
        var withSound = visualWithSteps("lapis_beam", anyDust(),
                new VisualSpec.Sound("entity.breeze.shoot",
                        NamespacedKey.fromString("entity.breeze.shoot"), 1.0f, 1.2f));

        var problems = validator(withSound, statusesWith()).validate(rayNaming("lapis_beam"));

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("sound step"), problems.toString());
        assertTrue(problems.get(0).contains("per chunk-column segment"),
                "the message must say WHY, or the author has no idea what to do: " + problems);

        // The same visual, presented at a POINT rather than along a segment, is perfectly fine.
        // Without this the rule would read as "a visual may not mix particles and sound", which is
        // not the rule and would be wrong -- flint_impact does exactly that.
        var asImpact = new AbilityRegistry();
        asImpact.register(new AbilityDefinition("lapis", "Lapis", "kinetic",
                20, ResourceCost.FREE, new CastSpec.Ray(26),
                List.of(new EffectSpec.Visual("lapis_beam"))));
        assertTrue(validator(withSound, statusesWith()).validate(asImpact).isEmpty(),
                "a sound is only a problem in a BEAM, not in the visual itself");
    }

    private static AbilityRegistry pulsesNaming(String ring, String pulse) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("smolder", "Smolder", "fire",
                6000, new ResourceCost("mana", 80), new CastSpec.Pulses(4, 60, 12, 30, ring, pulse), List.of()));
        return registry;
    }

    /**
     * PULSES (Smolder, Z7, 2026-11-27): the ring is checked as a cone's front is (a dangling id named; a sound in it named
     * with its reason), the pulse visual only for existing (a sound belongs there). Mutation: an empty {@code Pulses} arm
     * in checkCast -> the first three halves redden.
     */
    @Test
    void aPulsesRingIsCheckedAsAFrontIsAndItsPulseVisualMustExist() {
        var dangling = validator(visualsWith("smolder_pulse"), statusesWith()).validate(pulsesNaming("smolder_ring", "smolder_pulse"));
        assertEquals(1, dangling.size(), dangling.toString());
        assertTrue(dangling.get(0).contains("pulses ring visual 'smolder_ring'"), dangling.toString());

        var danglingPulse = validator(visualsWith("smolder_ring"), statusesWith()).validate(pulsesNaming("smolder_ring", "smolder_pulse"));
        assertEquals(1, danglingPulse.size(), danglingPulse.toString());
        assertTrue(danglingPulse.get(0).contains("pulses pulse visual 'smolder_pulse'"), danglingPulse.toString());

        var withSound = visualWithSteps("smolder_ring", anyDust(),
                new VisualSpec.Sound("block.fire.ambient", NamespacedKey.fromString("block.fire.ambient"), 1.0f, 1.0f));
        var sound = validator(withSound, statusesWith()).validate(pulsesNaming("smolder_ring", null));
        assertEquals(1, sound.size(), sound.toString());
        assertTrue(sound.get(0).contains("sound step") && sound.get(0).contains("every tick of its travel"), sound.toString());

        var soundInPulse = visualWithSteps("smolder_pulse", anyDust(),
                new VisualSpec.Sound("entity.blaze.shoot", NamespacedKey.fromString("entity.blaze.shoot"), 1.0f, 0.8f));
        assertTrue(validator(soundInPulse, statusesWith()).validate(pulsesNaming(null, "smolder_pulse")).isEmpty(),
                "CONTROL: a sound in the PULSE visual is fine");
        assertTrue(validator(visualsWith(), statusesWith()).validate(pulsesNaming(null, null)).isEmpty(),
                "neither is required");
    }

    /**
     * K2 (the Skreel Spear, 2026-12-18): EVERY VISUAL A POUNCE NAMES is checked, each by its key; a defined one is no
     * problem. Caused, not asserted present: no bundled content names a dangling pounce visual.
     */
    @Test
    void aPounceNamesEachOfItsVisualsAndADanglingOneIsNamed() {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("skreel_spear/sneak_charge", "Pounce", "kinetic", 120,
                new ResourceCost("strength", 10), new CastSpec.Pounce(20, 12, 1.2, 3, 0.7, 0.4, "c", 5, "s", "f", "l",
                "d"), List.of()));
        var dangling = validator(visualsWith("c", "s", "l"), statusesWith()).validate(registry);
        assertEquals(List.of("ability 'skreel_spear/sneak_charge' names pounce full_visual 'f', which no visual defines",
                "ability 'skreel_spear/sneak_charge' names pounce land_visual 'd', which no visual defines"), dangling);
        assertTrue(validator(visualsWith("c", "s", "f", "l", "d"), statusesWith()).validate(registry).isEmpty(),
                "CONTROL: every one defined");
    }

    /**
     * M2 (2026-11-28): A PULSES SPIRAL'S VISUAL is checked as the ring's is: a dangling id is named, a sound in it is
     * named (drawn at every point of every arm on every tick), and a sound-free one is no problem. Caused, not asserted
     * present: no bundled content names a dangling or sounding spiral.
     */
    @Test
    void aPulsesSpiralVisualIsCheckedAsTheRingIs() {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("smolder", "Smolder", "fire", 6000, new ResourceCost("mana", 80),
                new CastSpec.Pulses(4, 30, 12, 15, null, null, new CastSpec.Pulses.SpiralArms(3, 1.0, "smolder_spiral")),
                List.of()));
        var dangling = validator(visualsWith("something_else"), statusesWith()).validate(registry);
        assertEquals(1, dangling.size(), dangling.toString());
        assertTrue(dangling.get(0).contains("pulses spiral visual 'smolder_spiral', which no visual defines"),
                dangling.toString());

        var withSound = visualWithSteps("smolder_spiral", anyDust(),
                new VisualSpec.Sound("block.fire.ambient", NamespacedKey.fromString("block.fire.ambient"), 1.0f, 1.0f));
        var sound = validator(withSound, statusesWith()).validate(registry);
        assertEquals(1, sound.size(), sound.toString());
        assertTrue(sound.get(0).contains("spiral visual") && sound.get(0).contains("sound step"), sound.toString());

        assertTrue(validator(visualsWith("smolder_spiral"), statusesWith()).validate(registry).isEmpty(),
                "CONTROL: a defined, sound-free spiral visual");
    }

    /** F3: a projectile's burst is a pulse front, so the pulses arm checks its ring and pulse (through that arm). */
    @Test
    void aProjectilesBurstIsCheckedAsAPulseFront() {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("flare", "Flare", "fire", 16, new ResourceCost("mana", 80),
                new CastSpec.Projectile(0.9375, 0.0, 16, null, "fire_charge", null, null, null, 0,
                        new CastSpec.Pulses(1, 1, 6.0, 15, "smolder_ring", "smolder_pulse"), 2.5), List.of()));
        var dangling = validator(visualsWith("smolder_pulse"), statusesWith()).validate(registry);
        assertEquals(1, dangling.size(), dangling.toString());
        assertTrue(dangling.get(0).contains("burst names pulses ring visual 'smolder_ring'"), dangling.toString());
        assertTrue(validator(visualsWith("smolder_ring", "smolder_pulse"), statusesWith()).validate(registry).isEmpty(),
                "CONTROL: both visuals defined");
    }

    private static AbilityRegistry coneNaming(String front) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("breath", "Breath", "fire",
                16, new ResourceCost("mana", 12), new CastSpec.Cone(6, 60, 6, front), List.of()));
        return registry;
    }

    /**
     * A CONE'S FRONT (2026-11-22, the Living Lantern) is checked as a beam is: a dangling id is named, and a front
     * visual holding a sound is named with its own reason. A front naming a sound-free visual, and a cone with no front,
     * are not problems. Mutation: an empty {@code Cone} arm in checkCast -> the first two halves redden.
     */
    @Test
    void aConeFrontIsCheckedAsABeamIs() {
        var dangling = validator(visualsWith("something_else"), statusesWith()).validate(coneNaming("lantern_front"));
        assertEquals(1, dangling.size(), dangling.toString());
        assertTrue(dangling.get(0).contains("cone front visual 'lantern_front'"), dangling.toString());

        var withSound = visualWithSteps("lantern_front", anyDust(),
                new VisualSpec.Sound("block.fire.ambient", NamespacedKey.fromString("block.fire.ambient"), 1.0f, 1.0f));
        var sound = validator(withSound, statusesWith()).validate(coneNaming("lantern_front"));
        assertEquals(1, sound.size(), sound.toString());
        assertTrue(sound.get(0).contains("sound step") && sound.get(0).contains("every tick of its travel"),
                sound.toString());

        assertTrue(validator(visualWithSteps("lantern_front", anyDust()), statusesWith())
                .validate(coneNaming("lantern_front")).isEmpty(), "CONTROL: a sound-free front is fine");
        assertTrue(validator(visualsWith(), statusesWith()).validate(coneNaming(null)).isEmpty(),
                "no front is the default and is never reported");
    }

    /** A ray naming no beam is not a problem -- solar_lance's shape, and every ray before this. */
    @Test
    void aRayNamingNoBeamIsNotAProblem() {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("solar_lance", "Solar Lance", "fire",
                100, ResourceCost.FREE, new CastSpec.Ray(30), List.of()));

        assertTrue(validator(visualsWith(), statusesWith()).validate(registry).isEmpty(),
                "an absent beam is the default and must never be reported");
    }

    /**
     * THE SHIPPED LAPIS STAFF CARRIES THE PORTED NUMBERS, loaded through the REAL loaders.
     *
     * <p>The sibling of {@code theShippedFlintStaffCarriesCfde822sNumbers}, and it exists for the
     * same reason: every number below is invisible to the rest of the suite. It would parse, load,
     * register, mint and fire with a range of 30 and 12 damage and nothing would notice.
     *
     * <p>It also proves the wiring end to end -- beam -> the cast, on_cast -> the trigger, and
     * every visual id resolving to a file that exists, including the beam-has-no-sound rule
     * against the real files rather than a fixture.
     *
     * <p>Mutation: change `range: 26` or `amount: 21` in the shipped yml -> this reddens naming it.
     * Put a sound step into the shipped lapis_beam.yml -> the final assertion reddens.
     */
    @Test
    void theShippedLapisStaffCarriesThePortedNumbers(@TempDir Path dir) throws IOException {
        var log = Logger.getLogger("ContentValidatorTest-" + System.nanoTime());
        var visuals = new VisualLoader(log).loadAll(
                copyBundled(dir, "visuals", "lapis_cast.yml", "lapis_beam.yml", "lapis_impact.yml"));
        var weapons = new WeaponLoader(log).loadAll(copyBundled(dir, "weapons", "lapis_staff.yml"));

        assertEquals(3, visuals.size(), "a bundled lapis visual failed to parse");
        assertEquals(1, weapons.size(), "lapis_staff.yml failed to parse");

        var staff = weapons.find("lapis_staff").orElseThrow();
        assertEquals("breeze_rod", staff.material(), "the material decides indestructibility");
        assertEquals("kinetic", staff.element(), "considered and chosen -- see the file");

        var trigger = staff.triggers().get(0);
        // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 24
        assertEquals(16, trigger.ability().cooldownTicks(), "BEN 2026-12-23: 1.2s -> 0.8s (was 24; the old repo's 1000ms was 20)");
        assertEquals(8, trigger.ability().cost().amount(), 1e-9, "BEN 2026-12-12: 10 -> 8");

        var cast = assertInstanceOf(CastSpec.Ray.class, trigger.ability().cast());
        assertEquals(35.0, cast.range(), 1e-9,
                "BEN 2026-12-19: \"Increase the range of the ... lapis staff ... to 35 blocks\" (was cfde822's 26); not the"
                        + " schema's 30-block default");
        assertEquals("lapis_beam", cast.beam(), "a ray that draws nothing is not this weapon");

        assertEquals(List.of(new EffectSpec.Visual("lapis_cast")), trigger.ability().onCast(),
                "audible on the frame the trigger is pressed, not when the beam lands");
        assertEquals(new EffectSpec.Damage(34, "kinetic"), trigger.ability().onHit().get(1), "BEN 2026-12-12: 21 -> 34");

        // Deliberately NOT knockback: see the note at the foot of lapis_staff.yml. Ability damage
        // fires no vanilla event, so nothing pushes the target and nothing needs to suppress it.
        assertTrue(trigger.ability().onHit().stream().noneMatch(e -> e instanceof EffectSpec.Knockback),
                "the beam does not knock back, matching the old staff by a different mechanism");

        assertTrue(validator(visuals, statusesWith()).validateWeapons(weapons.all()).isEmpty(),
                "every visual id the staff names must resolve, and its beam must carry no sound");
    }

    // --- validateElements: an element checked against ITSELF ------------------------------------

    /**
     * The five real status kinds, registered under their own ids, so a test can name a status that
     * genuinely exists and genuinely cannot accrue. Deliberately NOT {@code statusesWith(...)}, which
     * registers everything as {@code Fire} -- an "unaccruable" assertion built on that helper would
     * be testing the helper's laziness rather than the kind it names.
     */
    private static StatusRegistry realStatusKinds() {
        var registry = new StatusRegistry();
        registry.register(new StatusDefinition.Scorch("scorch"));
        registry.register(new StatusDefinition.Immobilize("rooted", false));
        registry.register(new StatusDefinition.Immobilize("freeze", true));
        registry.register(new StatusDefinition.Soaked("soaked"));
        registry.register(new StatusDefinition.Potion("potion_fixture", NamespacedKey.minecraft("speed")));
        return registry;
    }

    private static ContentValidator elementValidator(ElementRegistry elements) {
        return new ContentValidator(visualsWith(), realStatusKinds(), elements, ALL_EXIST, ALL_EXIST);
    }

    /** An element built the way content builds one: a glyph, and optionally a status it accrues. */
    private static ElementDefinition element(String id, String appliesStatus) {
        return new ElementDefinition(id, id, Component.text("*"), appliesStatus);
    }

    private static ElementRegistry registryOf(ElementDefinition... defs) {
        var registry = new ElementRegistry();
        for (ElementDefinition d : defs) registry.register(d);
        return registry;
    }

    @Test
    void anElementAccruingARealStackingStatusIsClean() {
        var elements = registryOf(element("fire", "scorch"), element("kinetic", null));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertTrue(problems.isEmpty(), "shipped shape must be silent: " + problems);
    }

    @Test
    void anElementNamingASTATUSTHATDOESNOTEXISTIsReported() {
        var elements = registryOf(element("fire", "scorh"));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("fire") && problems.get(0).contains("scorh"),
                "names both the element and the status it could not find: " + problems.get(0));
        // Mutation: drop the null check on statuses.find -> a NullPointerException instead of a
        // named warning, and boot goes from "one line in the log" to a stack trace.
    }

    @Test
    void anElementNamingAStatusTHATEXISTSBUTCANNOTACCRUEIsReported() {
        // THIS ARM IS UNREACHABLE FROM SHIPPED CONTENT, AND THAT IS WHY THIS TEST CAUSES THE
        // CONDITION RATHER THAN ASSERTING THE ARM EXISTS.
        //
        // Every bundled element declares scorch or nothing, so nothing in content/ can produce this.
        // A guard justified as "this case would otherwise be silent" is, by construction, guarding a
        // case nobody has produced -- which is the same sentence as "no shipped content reaches it".
        // One commit earlier, ElementLoader shipped a catch that could never execute under a javadoc
        // claiming it protected something; this test is the whole difference between that and a live
        // guard, so it authors the bad element, runs the REAL walk, and reads the warning back by its
        // text.
        //
        // WHY THE ARM IS WORTH HAVING: `applies_status: rooted` resolves perfectly. The file exists,
        // the id is right, a plain existence check passes -- and then it does nothing, forever,
        // because rooted has no stack count and no duration of its own. The only symptom would be an
        // element that never burns anything.
        var elements = registryOf(element("nature", "rooted"));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("does not stack"),
                "the message must say WHY it cannot accrue, not merely that something is wrong: "
                        + problems.get(0));
        // Mutation: give the non-Scorch arms an empty body (treat every status as accruable) -> no
        // problem is reported -> reddens. That mutation is exactly the dead-guard shape, so this row
        // is the thing standing between this arm and being one.
    }

    @Test
    void aSOAKEDElementIsReportedTooSoTheArmIsNotJustAboutROOTED() {
        // The second kind, because one arm passing proves the switch handles one kind. Soaked is the
        // pointed case: it is a STACKING status, so "it stacks" is not the rule -- what it lacks is a
        // duration of its own and any route through the accrual path, which is a property of the
        // engine rather than of the word. A future slice that teaches accrual to apply soaked should
        // redden this row deliberately.
        var elements = registryOf(element("water", "soaked"));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("water") && problems.get(0).contains("soaked"),
                problems.get(0));
    }

    @Test
    void anElementWithNODamageSymbolIsNamedButStillLoads() {
        // A GAP, NOT A MISTAKE, and the distinction is operational. saveResource(path, false) never
        // overwrites, so a data folder predating this slice holds elements with no damage_symbol.
        // Rejecting them would take working elements off a running server over a cosmetic field, so
        // the loader keeps them and this names them -- and the message says --refresh-content,
        // because that is the actual fix and it is not guessable from "declares no damage_symbol".
        var elements = registryOf(new ElementDefinition("fire", "fire"));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("damage_symbol"), problems.get(0));
        assertTrue(problems.get(0).contains("--refresh-content"),
                "the message names the fix, not just the fault: " + problems.get(0));
        // Mutation: drop the damageSymbol null check -> no problem -> reddens.
    }

    @Test
    void anEMPTYDamageSymbolIsADECISIONAndIsNOTNamed() {
        // THE PAIR TO THE ROW ABOVE, and neither discriminates alone: "an absent glyph is named"
        // passes just as well against an implementation that names EVERY unmarked element, which
        // would report kinetic at every boot forever and train an operator to ignore the line.
        //
        // The two differ only in whether the field is present. Downstream they are the same thing --
        // DamagePopupManager draws a bare number for both -- and THIS is the layer that can still
        // tell a stale file from a decision.
        var elements = registryOf(new ElementDefinition("kinetic", "kinetic",
                Component.empty(), null));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertTrue(problems.isEmpty(),
                "an element that DECLARES it is unmarked is not a problem: " + problems);
        // Mutation: check "renders as nothing" instead of == null -> kinetic is named -> reddens,
        // and that mutation is exactly the collapse this distinction exists to prevent.
    }

    @Test
    void theTwoFAULTSAreReportedINDEPENDENTLYOnTheSameElement() {
        // An element can be both unmarked and misconfigured, and each must be named. Without this
        // row, a `continue` placed one line too early would hide the glyph warning behind the status
        // one -- and the element would look like it had a single problem when it had two.
        var elements = registryOf(new ElementDefinition("fire", "fire", null, "rooted"));

        var problems = elementValidator(elements).validateElements(elements.all());

        assertEquals(2, problems.size(), "both faults, not the first one found: " + problems);
        // MEASURED, AND THE OBVIOUS MUTATION LANDS ON A DIFFERENT ROW THAN EXPECTED. Moving the
        // `if (appliesStatus == null) continue;` above the glyph check does NOT redden this row --
        // this element declares a status, so it never reaches the continue. It reddens
        // anElementWithNODamageSymbolIsNamedButStillLoads instead, whose element declares none.
        // Recorded because a mutation note naming the wrong row is the "applied, wrong side"
        // failure in comment form: the next reader runs it, sees a red somewhere else, and either
        // distrusts the suite or credits this row with a guard it does not provide.
        //
        // What THIS row actually guards is ordering-independence of the two faults: reverse the two
        // checks, or `continue` after reporting the glyph, and the count drops to 1 here.
    }

    // --- The volley arm: it RECURSES, and the cooldown floor it can raise ---

    /** A volley of rays whose inner ray names {@code beam}. Cooldown authored AT the floor. */
    private static AbilityRegistry volleyOfRaysNaming(String beam) {
        return volleyOfRays(beam, 24);
    }

    private static AbilityRegistry volleyOfRays(String beam, int authoredCooldown) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("burst", "Burst", "kinetic",
                authoredCooldown, new ResourceCost("mana", 10),
                new CastSpec.Volley(12, 5, 3, new CastSpec.Ray(64, beam)), List.of()));
        return registry;
    }

    /**
     * A VOLLEY'S BEAM REFERENCE IS ON ITS INNER CAST, SO THE ARM HAS TO RECURSE -- AND THIS ROW IS
     * THE ONLY THING SEPARATING A CORRECT EMPTY ARM FROM AN INCORRECT ONE.
     *
     * <p><b>The hazard is that the wrong answer looks native to the file.</b> {@code checkCast}
     * already contains TWO arms that are literally {@code -> { }}: {@code Self} and {@code Melee},
     * and both are right, because neither kind names a visual. ({@code Dash} was a third until
     * Sunder's {@code on_land} gave a dash an effect list, and the empty arm then hid exactly this
     * defect: see {@link #aSlamsDanglingVisualIsReportedAndNamedAsOnLand}.) So
     * {@code case CastSpec.Volley ignored -> { }} would compile, sit unremarkably beside its
     * neighbours, pass review by eye, and silently stop validating beams and trails for every volley
     * ever authored. Nothing else in the project would notice: the ability still loads, still fires,
     * and simply draws nothing.
     *
     * <p>A reader who knows this file has legitimate empty arms is exactly the reader who needs
     * telling why this one is not.
     *
     * <p>Mutation: replace the recursion with {@code case CastSpec.Volley ignored -> { }} -> this
     * row reddens with an empty problem list. That is the whole guard.
     */
    @Test
    void aVolleyWhoseINNERRayNamesNoKnownVisualIsANamedProblem() {
        var problems = validator(visualsWith("something_else"), statusesWith())
                .validate(volleyOfRaysNaming("volley_beam"));

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("volley_beam"), problems.toString());
        assertTrue(problems.get(0).contains("volley inner cast"),
                "the label must say WHERE the dangling reference is, or an author with a volley and "
                        + "a plain ray in one file cannot tell which one is broken: " + problems);
    }

    @Test
    void aVolleyWhoseInnerRayResolvesIsSILENT() {
        var problems = validator(visualsWith("volley_beam"), statusesWith())
                .validate(volleyOfRaysNaming("volley_beam"));

        assertTrue(problems.isEmpty(), problems.toString());
        // THE CONTROL. Without it the row above passes just as well against an arm that reports a
        // problem for EVERY volley, which is the opposite defect and equally silent in a diff.
    }

    // --- The dash arm: Sunder's on_land is an effect list, so it is walked ---

    /** A Sunder-shaped leap whose slam carries {@code onLand}. */
    private static AbilityRegistry slamWith(List<EffectSpec> onLand) {
        var registry = new AbilityRegistry();
        registry.register(new AbilityDefinition("sunder", "Sunder", "kinetic", 240, new ResourceCost("mana", 30),
                new CastSpec.Dash(5, 1.1, 0.5, CastSpec.DashDirection.FACING, false, onLand), List.of()));
        return registry;
    }

    /**
     * A SLAM'S DANGLING VISUAL IS A NAMED PROBLEM, AND THE LABEL SAYS on_land.
     *
     * <p>The leap still fires and the slam still hits; it just draws nothing. That is the silent
     * no-visual this class exists to name. The status nested in the burst is checked in the same
     * row, so the walk is proved to reach INTO the slam's burst and not only its top level.
     *
     * <p>Mutation: put back {@code case CastSpec.Dash ignored -> { }} -> 0 problems, reddens.
     */
    @Test
    void aSlamsDanglingVisualIsReportedAndNamedAsOnLand() {
        var problems = validator(visualsWith("something_else"), statusesWith("scorch")).validate(slamWith(List.of(
                new EffectSpec.Visual("no_such_slam_visual"),
                new EffectSpec.Burst(3.0, List.of(
                        new EffectSpec.Damage(20, "kinetic"),
                        new EffectSpec.Status("no_such_slam_status", 40, 0))))));

        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("no_such_slam_visual"), problems.toString());
        assertTrue(problems.get(1).contains("no_such_slam_status"), problems.toString());
        assertTrue(problems.stream().allMatch(p -> p.contains("ability 'sunder' on_land")),
                "the label must say the reference is in the SLAM, not on_hit: " + problems);
    }

    @Test
    void aSlamWhoseReferencesResolveIsSILENT() {
        var problems = validator(visualsWith("slam_visual"), statusesWith("scorch")).validate(slamWith(List.of(
                new EffectSpec.Visual("slam_visual"),
                new EffectSpec.Burst(3.0, List.of(new EffectSpec.Status("scorch", 40, 0))))));

        assertTrue(problems.isEmpty(), problems.toString());
        // THE CONTROL: the row above passes just as well against an arm that reports every slam.
    }

    @Test
    void anAuthoredCooldownBELOWTheCastShapesFloorIsNamed() {
        var problems = validator(visualsWith("volley_beam"), statusesWith())
                .validate(volleyOfRays("volley_beam", 10));

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("10"), "it must name what the author WROTE: " + problems);
        assertTrue(problems.get(0).contains("24"), "and what they will GET: " + problems);
        // A VALUE THAT WAS OVERRIDDEN AND A VALUE THAT WAS NEVER READ LOOK IDENTICAL FROM THE FILE.
        // AbilityService silently applies max(authored, derived), which is correct at runtime and
        // mute: an author who writes 10 gets 24, tunes a field that has stopped having any effect,
        // and concludes the cooldown is broken. Load time is what owes them the explanation.
        //
        // BOTH NUMBERS ASSERTED, because a message naming only one of them cannot tell the author
        // whether their value was raised or something else entirely happened.
    }

    @Test
    void anAuthoredCooldownEQUALToTheFloorIsNOTNamed() {
        var problems = validator(visualsWith("volley_beam"), statusesWith())
                .validate(volleyOfRays("volley_beam", 24));

        assertTrue(problems.isEmpty(),
                "writing the same number the derivation produces is redundant, not wrong -- and "
                        + "warning about it would train people to ignore the message: " + problems);
        // STRICTLY GREATER, not >=. Mutation: use >= -> this reddens. It is the discriminating twin
        // of the row above, in the same shape as the damage_symbol pair on elements: one row for
        // the gap, one for the deliberate value that must stay silent.
    }

    @Test
    void aVolleyAuthoringZEROIsNamedToo() {
        var problems = validator(visualsWith("volley_beam"), statusesWith())
                .validate(volleyOfRays("volley_beam", 0));

        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("24"), problems.toString());
        // 0 IS THE HONEST WAY TO AUTHOR "the cast shape owns the guard" -- it is what the volley
        // fixture does -- and it is still NAMED, because a reader finding 0 in a file has no way to
        // know whether the weapon is guarded or unguarded. The message says which, and says the
        // author may write 24 instead to make it visible. A warning, not a refusal: the ability
        // loads and works either way.
    }

    // --- the void implosion (2026-11-17): its visual is named at boot, for an ability and for a blast -----------------

    private static final io.github.butterflysmp.rpg.core.shape.Implosion SHAPE =
            new io.github.butterflysmp.rpg.core.shape.Implosion(5, io.github.butterflysmp.rpg.core.shape.Implosion.Falloff.FLAT,
                    1, 0, io.github.butterflysmp.rpg.core.shape.Implosion.Resistance.NONE);

    @Test
    void anImplosionNamingAMissingVisualOrABadElementIsReported() {
        var problems = validator(visualsWith("solar_detonation"), statusesWith()).validate(abilitiesWith(List.of(
                new EffectSpec.Implosion(SHAPE, EffectSpec.Affects.MOBS, "void_implosin",
                        new EffectSpec.Damage(4, "plasma")))));
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.contains("implosion visual 'void_implosin'")), problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.contains("plasma")), problems.toString());
    }

    @Test
    void anImplosionNamingARealVisualIsClean() {
        assertTrue(validator(visualsWith("void_implosion"), statusesWith()).validate(abilitiesWith(List.of(
                new EffectSpec.Implosion(SHAPE, EffectSpec.Affects.MOBS, "void_implosion", null)))).isEmpty());
    }

    /** The Phage's blast names its look; a typo is named at boot, the real name is clean (the control). */
    @Test
    void aBlastNamingAMissingVisualIsReported() {
        var stages = new io.github.butterflysmp.rpg.core.mob.MobStages(5,
                new io.github.butterflysmp.rpg.core.mob.StageBody(1.0, 1.5, 80),
                new io.github.butterflysmp.rpg.core.mob.StageBody(3.0, 0.5, 160));
        java.util.function.Function<String, List<io.github.butterflysmp.rpg.core.mob.MobDefinition>> phage =
                visual -> List.of(new io.github.butterflysmp.rpg.core.mob.MobDefinition("phage", "wither_skeleton", "P",
                        80, io.github.butterflysmp.rpg.core.mob.MobBody.VANILLA, "void", stages, null, null,
                        new io.github.butterflysmp.rpg.core.mob.MobBlast(
                                io.github.butterflysmp.rpg.core.mob.StagedDistance.byHeight(6),
                                io.github.butterflysmp.rpg.core.mob.StagedDistance.byHeight(3),
                                io.github.butterflysmp.rpg.core.mob.StagedDistance.byHeight(7), 30, 60, 150, 1.25, 1.0, visual)));
        var problems = validator(visualsWith("void_implosion"), statusesWith())
                .validateMobs(phage.apply("void_implosin"), EXISTS, LIVING);
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("blast visual 'void_implosin'"), problems.toString());
        assertTrue(validator(visualsWith("void_implosion"), statusesWith())
                .validateMobs(phage.apply("void_implosion"), EXISTS, LIVING).isEmpty());
    }

    // ---- A3 (2026-12-03): an armor set's strike. No shipped content reaches these arms; this test causes each. ----

    private static List<io.github.butterflysmp.rpg.core.weapon.ArmorDefinition> setWithStrike(String element, String bolt,
                                                                                               String sound) {
        var strike = io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus.strike(
                new io.github.butterflysmp.rpg.core.weapon.ArmorStrike(8, 80, 300, element, 5, 8, 200, bolt, sound), 2);
        List<io.github.butterflysmp.rpg.core.weapon.ArmorDefinition> pieces = new java.util.ArrayList<>();
        for (var slot : io.github.butterflysmp.rpg.core.weapon.ArmorSlot.values()) {
            String id = "t_" + slot.name().toLowerCase();
            pieces.add(new io.github.butterflysmp.rpg.core.weapon.ArmorDefinition(id, id,
                    io.github.butterflysmp.rpg.core.weapon.Rarity.RARE, id, slot, 1, List.of(), java.util.Optional.empty(),
                    java.util.Optional.of("t"), List.of(strike)));
        }
        return pieces;
    }

    @Test
    void anArmorStrikesDanglingElementOrVisualsAreEachNamedOncePerSet() {
        var problems = validator(visualsWith("bolt", "sound"), statusesWith())
                .validateArmorStrikes(setWithStrike("plazma", "bolt_typo", "sound_typo"));
        assertEquals(3, problems.size(), "once per SET, not per piece: " + problems);
        assertTrue(problems.get(0).contains("element 'plazma'"), problems.toString());
        assertTrue(problems.get(1).contains("bolt_visual 'bolt_typo'"), problems.toString());
        assertTrue(problems.get(2).contains("sound_visual 'sound_typo'"), problems.toString());
        // POSITIVE CONTROL: the same set with every reference resolving has no problem.
        assertEquals(List.of(), validator(visualsWith("bolt", "sound"), statusesWith())
                .validateArmorStrikes(setWithStrike("wither", "bolt", "sound")));
    }

    @Test
    void anArmorStrikesBoltWithASoundStepIsNamed() {
        var visuals = visualsWith("sound");
        visuals.register(new VisualDefinition("bolt", List.of(new VisualSpec.Sound("entity.blaze.shoot",
                NamespacedKey.minecraft("entity.blaze.shoot"), 1.0f, 1.0f))));
        var problems = validator(visuals, statusesWith()).validateArmorStrikes(setWithStrike("wither", "bolt", "sound"));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("not particles"), problems.toString());
    }
}
