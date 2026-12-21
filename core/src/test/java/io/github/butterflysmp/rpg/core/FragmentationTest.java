package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.CrystalSplit;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FRAGMENTATION, flown through the real {@link CastExecutor} and {@code ProjectileFlight} against the fake world (the seat's
 * brief of 2026-12-21, G1 to G3 and G7). Ben, verbatim: "Crystals split on impact hitting all targets in a 3 block radius
 * dealing 4/8/12 damage"; "Only the others", "Yes, with gear score", "Yes, walls block it".
 *
 * <p>The crystal flies down +x at 2 blocks a tick from (0, 1, 0), no gravity. {@code boxHits} is on, so it strikes the mob
 * whose feet are at (9, 0, 0) where it ENTERS that body's box: the point of impact (8.7, 1, 0), which is not the feet.
 * {@code boxSearch} is on, so the world's search answers a BOX as the server's does, and only the split's own distance
 * filter can cut the sphere.
 */
class FragmentationTest {

    private static final String SOURCE = "crystal_shard_staff/right_click";
    private static final double EPS = 1e-9;
    private static final Vec3 FEET = new Vec3(9, 0, 0);
    private static final Vec3 IMPACT = new Vec3(8.7, 1, 0);
    private static final Aim EAST = new Aim(new Vec3(0, 1, 0), new Vec3(1, 0, 0));

    /** The staff's crystal as the test fixture: the impact visual, then 16 kinetic (crystal_shard_staff.yml's on_hit). */
    static AbilityDefinition crystal(String id) {
        return new AbilityDefinition(id, "Crystal Shard", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.0, 0.0, 40, null, "amethyst_shard"),
                List.of(new EffectSpec.Visual("crystal_impact"), new EffectSpec.Damage(16, "kinetic")));
    }

    static EnchantBehaviour.Fragmentation block(boolean needsSight) {
        return new EnchantBehaviour.Fragmentation("crystal_shard_staff", List.of(4.0, 8.0, 12.0), "kinetic", 3.0,
                needsSight, "crystal_impact");
    }

    static List<ActiveBehaviour> fragmentation(int level) {
        return List.of(new ActiveBehaviour("fragmentation", level, block(true)));
    }

    private static FakeWorld world() {
        var world = new FakeWorld();
        world.boxHits = true;
        world.boxSearch = true;
        return world;
    }

    private static FakeWorld.Dummy staffHolder(FakeWorld world, int level) {
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.behaviours = fragmentation(level);
        world.entities.add(caster);
        return caster;
    }

    private static FakeWorld.Dummy mob(FakeWorld world, Vec3 at) {
        var d = new FakeWorld.Dummy(at);
        d.health = 1000;
        world.entities.add(d);
        return d;
    }

    private static void fire(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def) {
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.fireTrigger(caster.snapshot(), def, EAST));
        new CastExecutor(world).execute(success);
        world.advanceTicks(45);
    }

    private static void fire(FakeWorld world, FakeWorld.Dummy caster) {
        fire(world, caster, crystal(SOURCE));
    }

    private static double taken(FakeWorld.Dummy d) {
        return 1000 - d.health;
    }

    // ===================================================================================== G2: WHEN IT SPLITS

    /** The struck mob takes the staff's 16 and nothing more; the other mob within 3 takes level I's 4, once. */
    @Test
    void theStruckMobTakesOnlyTheCrystalAndTheOtherMobTakesTheFragment() {
        var world = world();
        var caster = staffHolder(world, 1);
        var struck = mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster);
        assertEquals(16.0, taken(struck), EPS, "Ben: \"Only the others\": the struck mob takes the staff's 16 alone");
        assertEquals(1, struck.damageCalls);
        assertEquals(4.0, taken(other), EPS, "level I's 4 at gear score 100");
        assertEquals(1, other.damageCalls, "once");
        assertEquals(caster.id(), other.lastDamageSource, "the caster is credited, so the kill is his");
        assertEquals("kinetic", other.lastDamageElement);
    }

    /** G2's registration-order rule: the struck mob registered LAST (after the other) is still spared its own split. */
    @Test
    void theStruckMobIsSparedWhenItIsRegisteredAfterTheOther() {
        var world = world();
        var caster = staffHolder(world, 1);
        var other = mob(world, new Vec3(9, 0, 2));
        var struck = mob(world, FEET);
        fire(world, caster);
        assertEquals(16.0, taken(struck), EPS);
        assertEquals(1, struck.damageCalls);
        assertEquals(4.0, taken(other), EPS);
    }

    /** Against one mob alone nothing happens: no damage beyond the crystal's, no fragment visual, no split line. */
    @Test
    void againstOneMobAloneNothingHappens() {
        var world = world();
        var caster = staffHolder(world, 3);
        var struck = mob(world, FEET);
        fire(world, caster);
        assertEquals(16.0, taken(struck), EPS);
        assertEquals(List.of("crystal_impact"), world.presented, "the crystal's own impact visual, once, and nothing else");
        assertEquals(List.of(IMPACT.x()), world.presentedAt.stream().map(Vec3::x).toList(), "at the point of impact");
        assertTrue(world.namedLines.isEmpty(), world.namedLines.toString());
        assertEquals(1, world.traced.size(), "one PLAYERHIT line, the crystal's");
    }

    /** Each fragment plays the crystal_impact visual at the MIDDLE of the mob it hits (G7), and writes one split line. */
    @Test
    void eachFragmentPlaysTheImpactVisualAtTheMobItHitsAndOneSplitLineIsWritten() {
        var world = world();
        var caster = staffHolder(world, 2);
        mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster);
        assertEquals(List.of("crystal_impact", "crystal_impact"), world.presented);
        assertEquals(new Vec3(9, 0.81, 2), world.presentedAt.get(1), "the other mob's middle: half its eye height of 1.62");
        assertEquals(1, world.namedLines.size(), world.namedLines.toString());
        assertTrue(world.namedLines.get(0).startsWith("FRAGMENT split player=Dummy enchant=fragmentation level=2 struck=1"
                + " at=8.700 1.000 0.000 tick="), world.namedLines.get(0));
        assertEquals(8.0, taken(other), EPS, "level II's 8");
    }

    /** A crystal that ends on a BLOCK does not split, though mobs stand within 3 of where it stops. */
    @Test
    void aCrystalThatEndsOnABlockDoesNotSplit() {
        var world = world();
        var caster = staffHolder(world, 3);
        // needs_sight OFF: the crystal stops ON the wall's plane, and the fake's wall would otherwise refuse the mob by sight
        // (a wall at distance 0), so a split there would be invisible to this row. Found by mutation 6, 2026-12-21.
        caster.behaviours = List.of(new ActiveBehaviour("fragmentation", 3, block(false)));
        world.wallX = 8.0;
        var near = mob(world, new Vec3(7.5, 0, 1));
        fire(world, caster);
        assertEquals(0, near.damageCalls, "SEAT PLACEHOLDER 2026-12-21: only a crystal that hits a mob splits");
        assertTrue(world.namedLines.isEmpty());
    }

    /** A crystal that ends by its LIFETIME does not split either. */
    @Test
    void aCrystalThatEndsByItsLifetimeDoesNotSplit() {
        var world = world();
        var caster = staffHolder(world, 3);
        var near = mob(world, new Vec3(80, 0, 2));   // 40 ticks x 2 blocks: the crystal expires at x 80, y 1
        fire(world, caster);
        assertEquals(0, near.damageCalls);
        assertTrue(world.namedLines.isEmpty());
    }

    // ===================================================================================== G2: THE FILTERS

    /**
     * The body distance cuts the sphere from the server's box. All three bodies are INSIDE the search box (every axis
     * within 3 of the point), so only the split's own distance filter can refuse one: 2.99 blocks is in, 3.01 is out, and
     * a box corner (4.10) is out.
     */
    @Test
    void theRadiusIsASphereOfThreeBlocksFromThePointOfImpactToTheBody() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        var inside = mob(world, new Vec3(8.7, 0, 2.99));          // 2.99 from (8.7, 1, 0)
        var past = mob(world, new Vec3(9.7, 0, -2.84));           // sqrt(1 + 2.84^2) = 3.011
        var corner = mob(world, new Vec3(8.7 + 2.9, 0, 2.9));     // 4.10
        fire(world, caster);
        assertEquals(4.0, taken(inside), EPS, "a body 2.99 blocks away is within");
        assertEquals(0, past.damageCalls, "3.01 is not, though the search box returned it");
        assertEquals(0, corner.damageCalls, "a box corner the search returns is cut by the distance");
    }

    /** The distance is to the BODY, not the feet: a point level with a tall body's middle measures across, not down. */
    @Test
    void theDistanceIsToTheNearestPointOfTheBodysUprightLine() {
        var body = new FakeWorld.Dummy(new Vec3(0, 0, 0));
        body.bodyHeight = 2.0;
        assertEquals(2.5, CrystalSplit.distanceToBody(new Vec3(2.5, 1.5, 0), body.snapshot()), EPS, "level with the body");
        assertEquals(5.0, CrystalSplit.distanceToBody(new Vec3(3, 6, 0), body.snapshot()), EPS, "above it: to its top (3, 4)");
        assertEquals(5.0, CrystalSplit.distanceToBody(new Vec3(0, -3, 4), body.snapshot()), EPS, "below it: to its feet");
        body.bodyHeight = Double.NaN;   // no box height carried: its eye height, 1.62
        assertEquals(1.0, CrystalSplit.distanceToBody(new Vec3(0, 2.62, 0), body.snapshot()), 1e-12);
    }

    /** "Yes, walls block it": a mob within 3 behind a wall is not hit; the one in clear sight beside it is. */
    @Test
    void aWallBetweenThePointOfImpactAndAMobBlocksItsFragment() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        world.wallX = 10.0;
        var behind = mob(world, new Vec3(11, 0, 0.5));   // 2.35 blocks from the point, past the wall at x 10
        var clear = mob(world, new Vec3(8.7, 0, 2));
        fire(world, caster);
        assertEquals(0, behind.damageCalls, "the wall stops it");
        assertEquals(4.0, taken(clear), EPS, "CONTROL: the clear one is hit");
    }

    /** Without needs_sight the same wall stops nothing: the sight filter is the block's own key, not a hidden rule. */
    @Test
    void withoutNeedsSightTheWallDoesNotBlock() {
        var world = world();
        var caster = staffHolder(world, 1);
        caster.behaviours = List.of(new ActiveBehaviour("fragmentation", 1, block(false)));
        mob(world, FEET);
        world.wallX = 10.0;
        var behind = mob(world, new Vec3(11, 0, 0.5));
        fire(world, caster);
        assertEquals(4.0, taken(behind), EPS);
    }

    /** Only MOBS the caster may harm: a player, a summon and a passive mob within 3 are spared; the caster himself too. */
    @Test
    void playersSummonsAndPassiveMobsAreSpared() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        var player = mob(world, new Vec3(9, 0, 1.5));
        player.player = true;
        var summon = mob(world, new Vec3(9, 0, -1.5));
        summon.summon = true;
        var cow = mob(world, new Vec3(8, 0, 2));
        cow.passive = true;
        var hostile = mob(world, new Vec3(8, 0, -2));
        fire(world, caster);
        assertEquals(0, player.damageCalls, "Ben's \"every other mob\": a player is not a mob");
        assertEquals(0, summon.damageCalls, "the table never lets a player hurt a summon");
        assertEquals(0, cow.damageCalls, "a burst spares a passive animal; so does a fragment");
        assertEquals(4.0, taken(hostile), EPS, "CONTROL: the hostile mob beside them is hit");
    }

    // ===================================================================================== G2: A BODY THAT CANNOT BE HURT

    /** Guard {@code body} on the world's damage gate so that a hit on it is refused now (the dragon fight's Mage). */
    private static void refused(FakeWorld world, FakeWorld.Dummy body) {
        world.gate.guard(body.id(), new io.github.butterflysmp.rpg.core.fight.DamageGate.Rule() {
            @Override public boolean damageable() { return false; }
            @Override public void refused(double amount, String source) {}
        });
    }

    /**
     * THE SEAT'S A1 (2026-12-21): a crystal that strikes a body whose hit the gate refuses does not split. The fake's
     * dummies do not apply the gate to damage (the server's does, later, on the entity's thread), so the crystal's own
     * damage still "lands" here, exactly as the direct-damage callback reports it on the server: only the gate's answer
     * can stop the split. Registered first.
     */
    @Test
    void aCrystalThatStrikesARefusedBodySplitsNothing_struckRegisteredFirst() {
        var world = world();
        var caster = staffHolder(world, 1);
        var struck = mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        refused(world, struck);
        fire(world, caster);
        assertEquals(1, struck.damageCalls, "CONTROL: the crystal did strike it");
        assertEquals(0, other.damageCalls, "a refused struck body splits nothing");
        assertTrue(world.namedLines.isEmpty(), world.namedLines.toString());
        assertEquals(List.of("crystal_impact"), world.presented, "the crystal's own visual only");
    }

    /** The same, the struck body registered LAST. */
    @Test
    void aCrystalThatStrikesARefusedBodySplitsNothing_struckRegisteredLast() {
        var world = world();
        var caster = staffHolder(world, 1);
        var other = mob(world, new Vec3(9, 0, 2));
        var struck = mob(world, FEET);
        refused(world, struck);
        fire(world, caster);
        assertEquals(1, struck.damageCalls, "CONTROL: the crystal did strike it");
        assertEquals(0, other.damageCalls);
        assertTrue(world.namedLines.isEmpty(), world.namedLines.toString());
    }

    /**
     * A fragment is never spent on a refused body: the refused bystander takes no damage and no visual, and the normal
     * one beside it is struck as usual (struck=1 on the line). Registered refused-first.
     */
    @Test
    void aRefusedBystanderIsNotStruck_refusedRegisteredFirst() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        var shielded = mob(world, new Vec3(9, 0, 2));
        var normal = mob(world, new Vec3(9, 0, -2));
        refused(world, shielded);
        fire(world, caster);
        assertEquals(0, shielded.damageCalls, "a refused bystander takes no fragment");
        assertEquals(4.0, taken(normal), EPS, "CONTROL: the normal one beside it does");
        assertEquals(List.of("crystal_impact", "crystal_impact"), world.presented, "one fragment visual, the normal one's");
        assertEquals(new Vec3(9, 0.81, -2), world.presentedAt.get(1));
        assertTrue(world.namedLines.get(0).contains(" struck=1 "), world.namedLines.toString());
    }

    /** The same, the refused bystander registered after the normal one. */
    @Test
    void aRefusedBystanderIsNotStruck_refusedRegisteredLast() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        var normal = mob(world, new Vec3(9, 0, -2));
        var shielded = mob(world, new Vec3(9, 0, 2));
        refused(world, shielded);
        fire(world, caster);
        assertEquals(0, shielded.damageCalls);
        assertEquals(4.0, taken(normal), EPS);
        assertEquals(List.of("crystal_impact", "crystal_impact"), world.presented);
        assertEquals(new Vec3(9, 0.81, -2), world.presentedAt.get(1));
    }

    /**
     * THE SEAT'S A2 (2026-12-21): a body whose distance is not a finite number is skipped (the filter fails CLOSED).
     * CAUSED: a body with no height at all (eye and box height NaN) gives a NaN distance; no server body does, and only
     * this test exercises the arm. needs_sight is off so the distance filter alone decides.
     */
    @Test
    void aBodyWhoseDistanceIsNotAFiniteNumberIsSkipped() {
        var world = world();
        var caster = staffHolder(world, 1);
        caster.behaviours = List.of(new ActiveBehaviour("fragmentation", 1, block(false)));
        mob(world, FEET);
        var unmeasurable = mob(world, new Vec3(9, 0, 2));
        unmeasurable.eyeHeight = Double.NaN;
        unmeasurable.bodyHeight = Double.NaN;
        assertTrue(Double.isNaN(CrystalSplit.distanceToBody(IMPACT, unmeasurable.snapshot())), "CONTROL: the distance is NaN");
        var normal = mob(world, new Vec3(9, 0, -2));
        fire(world, caster);
        assertEquals(0, unmeasurable.damageCalls, "a NaN distance is not within 3");
        assertEquals(4.0, taken(normal), EPS, "CONTROL: the split happened");
    }

    /** The caster standing within 3 of his own impact is never struck by it. */
    @Test
    void theCasterIsNeverStruckByHisOwnSplit() {
        var world = world();
        var caster = staffHolder(world, 1);
        caster.player = false;   // even when his side would admit him, his id is refused
        var struck = mob(world, new Vec3(2.6, 0, 0));
        var other = mob(world, new Vec3(2.6, 0, 1.5));
        fire(world, caster);
        assertEquals(16.0, taken(struck), EPS);
        assertEquals(4.0, taken(other), EPS, "CONTROL: the split happened");
        assertEquals(0, caster.damageCalls);
    }

    // ===================================================================================== G2: A FRAGMENT IS NOT A HIT

    /** A fragment never splits again, is never a hit, and carries the fragment source on the PLAYERHIT line. */
    @Test
    void aFragmentIsSecondaryDamageThatSplitsNothingAndIsTracedUnderItsOwnSource() {
        var world = world();
        var caster = staffHolder(world, 1);
        mob(world, FEET);
        var a = mob(world, new Vec3(9, 0, 2));
        var b = mob(world, new Vec3(9, 0, 4.5));   // 2.5 from a, 4.6 from the impact: only a second split would reach it
        fire(world, caster);
        assertEquals(1, a.damageCalls);
        assertEquals(0, b.damageCalls, "a fragment does not split again");
        assertEquals(2, world.primaryHits.size());
        assertTrue(world.primaryHits.get(0).caster().countsAsHit(), "the crystal's own hit is a hit");
        assertFalse(world.primaryHits.get(1).caster().countsAsHit(), "the fragment is not");
        assertTrue(world.primaryHits.get(1).caster().behaviours().isEmpty(), "and carries no behaviour");
        assertEquals(List.of(SOURCE, CrystalSplit.source("fragmentation")),
                world.traced.stream().map(t -> t.source()).toList());
        assertEquals("fragmentation/fragment", CrystalSplit.source("fragmentation"));
    }

    /** Another weapon's projectile, carrying the same behaviour (a dev-staged enchant), does not split. */
    @Test
    void anotherWeaponsCastDoesNotSplit() {
        var world = world();
        var caster = staffHolder(world, 3);
        mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster, crystal("flint_staff/right_click"));
        assertEquals(0, other.damageCalls);
    }

    /** With no Fragmentation active, the staff's crystal is the plain one: nothing near it is touched. */
    @Test
    void withoutTheEnchantNothingSplits() {
        var world = world();
        var caster = staffHolder(world, 1);
        caster.behaviours = List.of();
        mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster);
        assertEquals(0, other.damageCalls);
    }

    // ===================================================================================== G3: THE PRICE

    /**
     * THE GRID, EXECUTED: 3 levels x gear scores 100, 250, 400, each a fresh world. The figures below were READ off this
     * test's own run (2026-12-21), not predicted. Ben: "4 / 8 / 12 at gear score 100 ... 16 / 32 / 48 at score 400".
     */
    @Test
    void theFragmentGrowsWithTheStaffsGearScoreAsThe16Does() {
        int[] scores = {100, 250, 400};
        double[][] expected = {{4.0, 8.0, 12.0}, {10.0, 20.0, 30.0}, {16.0, 32.0, 48.0}};
        double[] crystal = {16.0, 40.0, 64.0};
        List<String> grid = new ArrayList<>();
        for (int s = 0; s < scores.length; s++) {
            for (int level = 1; level <= 3; level++) {
                var world = world();
                var caster = staffHolder(world, level);
                caster.triggerScore = scores[s];
                var struck = mob(world, FEET);
                var other = mob(world, new Vec3(9, 0, 2));
                fire(world, caster);
                grid.add("score=" + scores[s] + " level=" + level + " fragment=" + taken(other) + " crystal=" + taken(struck));
                assertEquals(expected[s][level - 1], taken(other), 0.0, "score " + scores[s] + " level " + level);
                assertEquals(crystal[s], taken(struck), 0.0, "the crystal's own 16 at score " + scores[s]);
            }
        }
        System.out.println("FRAGMENTATION GRID " + grid);
    }

    /**
     * EVERY TERM OF THE CRYSTAL'S HIT REACHES A FRAGMENT, its amount replaced: score 250, an enchant percent of 15, a class
     * bonus of 5 and a crit of 1.5, EXECUTED through the same arm. The crystal: (16 x 2.5 x 1.15 + 5) x 1.5; a level III
     * fragment: (12 x 2.5 x 1.15 + 5) x 1.5.
     */
    @Test
    void everyTermOfTheCrystalsHitReachesTheFragment() {
        var world = world();
        var caster = staffHolder(world, 3);
        caster.triggerScore = 250;
        caster.enchantDamagePercent = 15;
        caster.classDamageBonus = 5;
        caster.critMultiplier = 1.5;
        var struck = mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster);
        double crystalDealt = io.github.butterflysmp.rpg.core.combat.HitDamage.dealt(
                io.github.butterflysmp.rpg.core.combat.HitDamage.hitBase(
                        io.github.butterflysmp.rpg.core.weapon.GearScore.scaledDamage(16, 250), 15, 5), 1.0, 1.5);
        double fragmentDealt = io.github.butterflysmp.rpg.core.combat.HitDamage.dealt(
                io.github.butterflysmp.rpg.core.combat.HitDamage.hitBase(
                        io.github.butterflysmp.rpg.core.weapon.GearScore.scaledDamage(12, 250), 15, 5), 1.0, 1.5);
        assertEquals(crystalDealt, taken(struck), EPS);
        assertEquals(fragmentDealt, taken(other), EPS);
        assertTrue(other.lastDamageWasCrit, "the cast's one crit, frozen at the press, rides the fragment");
    }

    /** Sharp Crystals' +N tunes the crystal's own damage; it is NOT added to a fragment. */
    @Test
    void sharpCrystalsIsNotAddedToAFragment() {
        var world = world();
        var caster = staffHolder(world, 1);
        caster.behaviours = List.of(
                new ActiveBehaviour("sharp_crystals", 2, new EnchantBehaviour.CastTune("crystal_shard_staff",
                        EnchantBehaviour.CastTune.Quantity.DAMAGE, List.of(3.0, 6.0, 9.0))),
                new ActiveBehaviour("fragmentation", 1, block(true)));
        var struck = mob(world, FEET);
        var other = mob(world, new Vec3(9, 0, 2));
        fire(world, caster);
        assertEquals(22.0, taken(struck), EPS, "CONTROL: the tune reached the crystal: 16 + 6");
        assertEquals(4.0, taken(other), EPS, "and not the fragment");
    }

    // ===================================================================================== G1: THE BLOCK

    @Test
    void theBlockRefusesWhatItCanSee() {
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.Fragmentation(" ", List.of(4.0), "kinetic",
                3, true, null));
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.Fragmentation("s", List.of(0.0), "kinetic",
                3, true, null));
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.Fragmentation("s", List.of(4.0), " ",
                3, true, null));
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.Fragmentation("s", List.of(4.0), "kinetic",
                0, true, null));
        var f = new EnchantBehaviour.Fragmentation("s", List.of(4.0, 8.0, 12.0), "kinetic", 3, true, " ");
        assertEquals(null, f.visual(), "a blank visual is none");
        assertEquals(3, f.levels());
        assertEquals(12.0, f.damageAt(9), 0.0, "clamped into the authored levels");
    }
}
