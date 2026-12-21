package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SHATTER STEP AND ITS TRAIL SCALE WITH THE CASTER'S OWN GEAR SCORE (Update 6, 2026-12-20; the seat's S2 and A2; Ben:
 * "40 kinetic damage, scaling with gear score", "10 at 100, 40 at 400" for the trail). A damage that says
 * {@code gear_score: own} ({@link EffectSpec.ScoredBy#OWN}) reads {@code Caster.ownScore}, which {@code CastExecutor.commit}
 * reads off the world ({@code ownScoreOf}) at the cast, on the caster's thread, and freezes.
 *
 * <p>Every row drives the REAL {@link AbilityService} into the REAL {@link CastExecutor} (the lesson of
 * {@code CastExecutorTriggerScoreTest}: a fixture that builds the Caster itself pins arithmetic, never wiring). The held
 * item's score is set to a DIFFERENT value from the own score in every row, so a read of the wrong one shows.
 *
 * <p>THE OTHER TERMS OF THE SUM, at zero here: the snapshot's enchant percent 0, class bonus 0, a full charge (1.0) and
 * no crit (1.0). A stone cast carries no level bonus (Ben removed it 2026-12-12) and no weapon behaviours.
 */
class ShatterStepOwnScoreTest {

    private static final double EPS = 1e-9;

    private static AbilityDefinition dash(List<EffectSpec> onHit) {
        return new AbilityDefinition("shatter_step", "Shatter Step", "kinetic", 160, ResourceCost.FREE,
                new CastSpec.Dash(12, 2.3, 0.3, CastSpec.DashDirection.MOVEMENT_ELSE_FORWARD), onHit);
    }

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def) {
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of(def.id())));
        new CastExecutor(world).execute(success);
    }

    /** The dash's hit at an own score, the held score set elsewhere: what the victim lost. */
    private static double dashHitAt(int own, int held) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = own;
        caster.triggerScore = held;
        cast(world, caster, dash(List.of(new EffectSpec.Damage(40, "kinetic", EffectSpec.ScoredBy.OWN))));
        return 1000 - victim.health;
    }

    /** S2: 40 at 100, 100 at 250, 160 at 400. EXECUTED here, never predicted. */
    @Test
    void shatterStepDeals40_100_160_atOwnScores100_250_400() {
        assertEquals(40.0, dashHitAt(100, 333), EPS);
        assertEquals(100.0, dashHitAt(250, 333), EPS);
        assertEquals(160.0, dashHitAt(400, 333), EPS);
    }

    /** THE DEFAULT IS UNCHANGED: a damage that does not say {@code gear_score: own} reads the held item, as before. */
    @Test
    void theDefaultStillReadsTheHeldItem() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 400;
        caster.triggerScore = 250;
        cast(world, caster, dash(List.of(new EffectSpec.Damage(40, "kinetic"))));
        assertEquals(100.0, 1000 - victim.health, EPS, "40 at the HELD 250; reading the own 400 would deal 160");
    }

    // --- 2026-12-20, the seat's S-A3: the own score is read ONLY for a cast whose effects use it -----------------------

    /** A cast with no {@code gear_score: own} damage never asks for the own score (a walk of the whole inventory). */
    @Test
    void aCastWithNoOwnDamageNeverReadsTheOwnScore() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 400;
        caster.triggerScore = 250;
        cast(world, caster, dash(List.of(new EffectSpec.Damage(40, "kinetic"))));
        assertEquals(0, world.ownScoreReads);
        assertEquals(100.0, 1000 - victim.health, EPS, "and the hit is still priced by the held 250");
    }

    /** Shatter Step's own damage: read once, at the cast, and used (40 at 250 is 100). */
    @Test
    void shatterStepReadsItOnceAndUsesIt() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 250;
        caster.triggerScore = 333;
        cast(world, caster, dash(List.of(new EffectSpec.Damage(40, "kinetic", EffectSpec.ScoredBy.OWN))));
        assertEquals(1, world.ownScoreReads);
        assertEquals(100.0, 1000 - victim.health, EPS);
    }

    /**
     * A dash whose own effects read only the held item, with the Ember Step FRAGMENT's trail appended by
     * {@code AspectApplication}: the derived definition carries the own damage, so it is read once, and every trail tick
     * is priced by it (25 at 250, five ticks).
     */
    @Test
    void theEmberStepFragmentsTrailMakesTheCastReadIt() {
        var world = new FakeWorld();
        world.boxSearch = true;
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(3, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 250;
        caster.triggerScore = 333;
        AbilityDefinition base = dash(List.of(new EffectSpec.Visual("solar_detonation")));
        var fragment = new io.github.butterflysmp.rpg.core.build.FragmentDefinition("fragment_ember_step", "Ember Step",
                "fire_charge", List.of(), java.util.Map.of(), "shatter_step", List.of(emberTrail()));
        AbilityDefinition derived = io.github.butterflysmp.rpg.core.build.AspectApplication.deriveUncached(base, List.of(),
                List.of(fragment));
        cast(world, caster, derived);
        assertEquals(1, world.ownScoreReads);
        for (double x : new double[] {2.3, 4.4, 6.3, 6.5, 6.6}) {
            caster.moveTo(new Vec3(x, 0, 0));
            world.advanceTicks(1);
        }
        world.advanceTicks(200);
        assertEquals(1, world.ownScoreReads, "never again for a tick: the trail reads the cast's frozen score");
        assertEquals(5 * 25.0, 1000 - victim.health, EPS);
    }

    /** NESTED: an own damage inside a burst on a self cast is seen, read once and used. */
    @Test
    void anOwnDamageNestedInABurstIsSeen() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 250;
        caster.triggerScore = 333;
        var def = new AbilityDefinition("nova", "Nova", "kinetic", 160, ResourceCost.FREE, new CastSpec.Self(),
                List.of(new EffectSpec.Burst(5, List.of(new EffectSpec.Damage(40, "kinetic", EffectSpec.ScoredBy.OWN)))));
        cast(world, caster, def);
        assertEquals(1, world.ownScoreReads);
        assertEquals(100.0, 1000 - victim.health, EPS, "40 at the own 250");
    }

    // --- 2026-12-20, the seat's ruling on T10 (a): a DASH'S on_land is the other list a damage can be authored in ---------

    private static final Vec3 LANDING = new Vec3(5, 0, 0);

    private static AbilityDefinition slamDash(List<EffectSpec> onHit, List<EffectSpec> onLand) {
        return new AbilityDefinition("slam_step", "Slam Step", "kinetic", 160, ResourceCost.FREE,
                new CastSpec.Dash(5, 1.1, 0.5, CastSpec.DashDirection.FACING, false, onLand), onHit);
    }

    private static EffectSpec.Burst landingBurst(EffectSpec.ScoredBy scoredBy) {
        return new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(40, "kinetic", scoredBy)));
    }

    /** A caster (own 250, held 333) and a mob beside where the leap will come down. No such content ships. */
    private static Run slamRun(AbilityDefinition def) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5.5, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = 250;
        caster.triggerScore = 333;
        cast(world, caster, def);
        return new Run(world, caster, victim);
    }

    /**
     * A dash whose {@code on_hit} has no own damage and whose {@code on_land} nests one in a burst: the own score is
     * read ONCE, at the cast, and the landing is priced by it (40 at 250 is 100). Until this row's change
     * {@code ownScoreFor} asked about {@code on_hit} alone, so this landing dealt 40: the baseline score, 100.
     */
    @Test
    void anOwnDamageInADashsLandingIsReadOnceAndPricesTheLanding() {
        Run r = slamRun(slamDash(List.of(new EffectSpec.Visual("solar_detonation")),
                List.of(landingBurst(EffectSpec.ScoredBy.OWN))));
        assertEquals(1, r.world().ownScoreReads, "read at the cast, for the landing's sake");
        assertEquals(1000.0, r.victim().health, EPS, "CONTROL: nothing is struck before the leap comes down");
        r.caster().ownScore = 100;   // AFTER the cast: the landing must still be priced by the cast's frozen score
        r.caster().landingHook.landed(LANDING, io.github.butterflysmp.rpg.core.build.Touchdown.LANDED);
        assertEquals(100.0, 1000 - r.victim().health, EPS, "40 at the own 250; the baseline would deal 40, the held 333 133.2");
        assertEquals(1, r.world().ownScoreReads, "and never again at the landing");
    }

    /** A landing that reads only the held item never asks for the own score: the walk of his inventory is not paid. */
    @Test
    void aDashsLandingWithNoOwnDamageNeverReadsTheOwnScore() {
        Run r = slamRun(slamDash(List.of(), List.of(landingBurst(EffectSpec.ScoredBy.HELD))));
        r.caster().landingHook.landed(LANDING, io.github.butterflysmp.rpg.core.build.Touchdown.LANDED);
        assertEquals(0, r.world().ownScoreReads);
        assertEquals(40 * 3.33, 1000 - r.victim().health, 1e-6, "the landing is priced by the held 333, as before");
    }

    /**
     * AN ASPECT'S {@code add_on_land} IS SEEN: {@code ability} is the DERIVED definition, so an own damage that only an
     * aspect appends to the landing makes the cast read the own score, and prices that burst by it. The dash's own
     * landing burst (held) lands beside it: 40 at the held 333 and 40 at the own 250.
     */
    @Test
    void anAspectsLandingAppendMakesTheCastReadIt() {
        AbilityDefinition base = slamDash(List.of(), List.of(landingBurst(EffectSpec.ScoredBy.HELD)));
        var aspect = new io.github.butterflysmp.rpg.core.build.AspectDefinition("aftershock", "Aftershock", List.of(),
                "slam_step", List.of(), List.of(), List.of(), null, null, List.of(landingBurst(EffectSpec.ScoredBy.OWN)));
        AbilityDefinition derived = io.github.butterflysmp.rpg.core.build.AspectApplication.deriveUncached(base,
                List.of(aspect));
        assertEquals(2, ((CastSpec.Dash) derived.cast()).onLand().size(), "CONTROL: the aspect's burst was appended");
        assertEquals(0, slamRun(base).world().ownScoreReads, "CONTROL: without the aspect, the cast reads nothing");

        Run r = slamRun(derived);
        assertEquals(1, r.world().ownScoreReads);
        r.caster().landingHook.landed(LANDING, io.github.butterflysmp.rpg.core.build.Touchdown.LANDED);
        assertEquals(40 * 3.33 + 100.0, 1000 - r.victim().health, 1e-6, "the dash's own burst at the held 333, the aspect's at the own 250");
    }

    // --- the trail ------------------------------------------------------------------------------------------------

    /** The Ember Step fragment's trail as content authors it: 2 wide, 5 s, a tick a second, the look every 5 ticks. */
    static EffectSpec.Trail emberTrail() {
        return new EffectSpec.Trail(2.0, 100, 20, "ember_trail", 5,
                List.of(new EffectSpec.Damage(10, "fire", EffectSpec.ScoredBy.OWN)));
    }

    private record Run(FakeWorld world, FakeWorld.Dummy caster, FakeWorld.Dummy victim) {}

    /**
     * A dash carrying ONLY the trail (so the dash's own hit does not muddy the count), the caster moved by hand along +x
     * as the server would report him: 2.3, 4.4, 6.3, then spent. The victim stands at x = 3, BETWEEN the burning marks at
     * 2 and 4, inside BOTH of their boxes (the server's search: {@code boxSearch}).
     */
    private static Run trailRun(int own) {
        var world = new FakeWorld();
        world.boxSearch = true;
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(3, 0, 0));
        victim.health = 1000;
        world.entities.add(caster);
        world.entities.add(victim);
        caster.ownScore = own;
        caster.triggerScore = 333;
        cast(world, caster, dash(List.of(emberTrail())));
        caster.ownScore = 100;   // AFTER the cast: every tick must still be priced by the cast's frozen score
        for (double x : new double[] {2.3, 4.4, 6.3, 6.5, 6.6}) {
            caster.moveTo(new Vec3(x, 0, 0));
            world.advanceTicks(1);
        }
        world.advanceTicks(200);
        return new Run(world, caster, victim);
    }

    /**
     * 10 / 25 / 40 a tick at own scores 100 / 250 / 400, struck FIVE times in its five seconds although it stands in two
     * marks: the guard. Without it the victim would be struck by both, ten times.
     */
    @Test
    void theTrailTicks10_25_40_atOwnScores100_250_400_onceASecondForFiveSeconds() {
        assertEquals(5 * 10.0, 1000 - trailRun(100).victim().health, EPS);
        assertEquals(5 * 25.0, 1000 - trailRun(250).victim().health, EPS);
        assertEquals(5 * 40.0, 1000 - trailRun(400).victim().health, EPS);
    }

    /** The trail's damage is fire, and it is the ONLY thing it applies: no explicit status (Scorch comes by accrual). */
    @Test
    void theTrailDealsFireAndNamesNoStatus() {
        Run r = trailRun(100);
        assertEquals("fire", r.victim().lastDamageElement);
        assertTrue(r.victim().statuses.isEmpty(), "no explicit status: the fire element accrues Scorch by itself");
    }

    /** Mobs only: a player and a summon standing on the trail, and the caster who ran it, are never struck. */
    @Test
    void neverAPlayer_aSummon_orTheCaster() {
        var world = new FakeWorld();
        world.boxSearch = true;
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var player = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        player.player = true;
        var summon = new FakeWorld.Dummy(new Vec3(4, 0, 0));
        summon.summon = true;
        world.entities.add(caster);
        world.entities.add(player);
        world.entities.add(summon);
        cast(world, caster, dash(List.of(emberTrail())));
        for (double x : new double[] {2.3, 4.4, 6.3, 6.5, 6.6}) {
            caster.moveTo(new Vec3(x, 0, 0));
            world.advanceTicks(1);
        }
        caster.moveTo(new Vec3(4, 0, 0));   // he walks back onto his own trail
        world.advanceTicks(200);
        assertEquals(100.0, player.health, EPS);
        assertEquals(100.0, summon.health, EPS);
        assertEquals(100.0, caster.health, EPS);
    }

    /**
     * THE LOOK AND THE THREADING (A1, A3 (3)): every mark is its own task, scheduled AT the mark, and draws
     * {@code ember_trail} once every 5 ticks for 100 ticks at the ground under it; one mark a block, 0 to 6.
     */
    @Test
    void eachMarkRunsWhereItLies_andDrawsItsLookAtTheGroundEveryFiveTicks() {
        var world = new FakeWorld();
        world.groundY = -0.5;
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        cast(world, caster, dash(List.of(emberTrail())));
        for (double x : new double[] {2.3, 4.4, 6.3, 6.5, 6.6}) {
            caster.moveTo(new Vec3(x, 0, 0));
            world.advanceTicks(1);
        }
        world.advanceTicks(200);
        for (int x = 0; x <= 6; x++) {
            Vec3 mark = new Vec3(x, 0, 0);
            // EVERY beat, not only the first: a reschedule that drifted off the mark would leave this below 20.
            assertEquals(20, world.scheduledNear.stream().filter(p -> p.distanceSquared(mark) < EPS).count(),
                    "20 beats, each a task scheduled at the mark at x=" + x);
        }
        assertEquals(7 * 20, world.presented.stream().filter("ember_trail"::equals).count(),
                "7 marks x 20 beats (every 5 ticks for 100)");
        assertTrue(world.presentedAt.stream().allMatch(p -> p.y() == -0.5), "every flame at the ground");
    }
}
