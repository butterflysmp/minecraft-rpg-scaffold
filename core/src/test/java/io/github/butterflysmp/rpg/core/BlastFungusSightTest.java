package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectApplier;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.BurstSight;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A WALL BLOCKS A BLAST FUNGUS BLAST (Ben, 2026-12-20: "Yes, walls block it"; the seat's brief W1 to W7). A body in the
 * radius is hit only if one of its three lines from the blast's centre (feet a little above, the middle of its body, its
 * eye: SEAT PLACEHOLDER 2026-12-20, OPEN FOR BEN) is clear, for (a) a normal chunk, (b) the Cluster Bombs big blast and
 * (c) each split chunk. A burst that does not say {@code needs_sight} still goes through walls.
 *
 * <p>The fake's {@link FakeWorld#sightBlocked} decides which lines are blocked, by the line's END: the body's x and z and
 * its height above its own feet. Each mob is a plain dummy (eye 1.62, no body height, so its middle is 0.81 up; its feet
 * line ends 0.1 up), with 1000 health so every hit is read as the amount taken.
 */
class BlastFungusSightTest {

    enum Line { FEET, MIDDLE, EYE }

    /** Which of {@code mob}'s lines (from anywhere) the world reports blocked. */
    private static java.util.function.BiPredicate<Vec3, Vec3> blocks(FakeWorld.Dummy mob, Set<Line> lines) {
        return (from, to) -> {
            Vec3 feet = mob.position();
            if (Math.abs(to.x() - feet.x()) > 1e-9 || Math.abs(to.z() - feet.z()) > 1e-9) return false;
            double up = to.y() - feet.y();
            Line which = up < 0.5 ? Line.FEET : up < 1.2 ? Line.MIDDLE : Line.EYE;
            return lines.contains(which);
        };
    }

    private static java.util.function.BiPredicate<Vec3, Vec3> or(List<java.util.function.BiPredicate<Vec3, Vec3>> all) {
        return (from, to) -> all.stream().anyMatch(p -> p.test(from, to));
    }

    private static FakeWorld.Dummy mobAt(Vec3 at) {
        var d = new FakeWorld.Dummy(at);
        d.health = 1000;
        return d;
    }

    private static final Set<Line> ALL = Set.of(Line.FEET, Line.MIDDLE, Line.EYE);

    private static List<EffectSpec> fungusOnHit(double radius, boolean needsSight) {
        return List.of(new EffectSpec.Visual("fungus_blast"),
                new EffectSpec.Burst(radius, List.of(new EffectSpec.Damage(55, "nature")), needsSight));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // (a) A NORMAL CHUNK: EffectApplier.detonateFused with the weapon's own on_hit, as CastExecutor.launchOne sets it off.
    // ---------------------------------------------------------------------------------------------------------------

    private record Normal(FakeWorld world, FakeWorld.Dummy him) {}

    private static Normal normal(FakeWorld.Dummy... mobs) {
        var world = new FakeWorld();
        var him = new FakeWorld.Dummy(new Vec3(-20, 0, 0));
        him.player = true;
        world.entities.add(him);
        world.entities.addAll(List.of(mobs));
        return new Normal(world, him);
    }

    private static void detonate(Normal n, List<EffectSpec> onHit) {
        new EffectApplier(n.world()).detonateFused(onHit, n.him().asCaster(), Vec3.ZERO);
    }

    @Test
    void aNormalChunkHitsAMobInTheOpen() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(945, mob.health, 1e-9, "every line clear: hit");
        assertFalse(n.world().sightCheckTo.isEmpty(), "the control: the sight lines were asked");
        assertEquals(Vec3.ZERO, n.world().sightCheckFrom.getFirst(), "from the blast's centre");
    }

    @Test
    void aNormalChunkSparesAMobWithAllThreeLinesBlocked() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, ALL);
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(1000, mob.health, 1e-9, "feet, middle and eye all behind blocks: not hit");
        assertEquals(List.of(new Vec3(1.5, 1.62, 0), new Vec3(1.5, 0.81, 0), new Vec3(1.5, 0.1, 0)),
                n.world().sightCheckTo, "the three lines' ends: eye, middle (half of eye 1.62 with no body height), feet + 0.1");
    }

    @Test
    void aNormalChunkHitsAMobWithOnlyItsEyeLineClear() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, Set.of(Line.FEET, Line.MIDDLE));
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(945, mob.health, 1e-9, "the eye line alone is enough");
    }

    @Test
    void aNormalChunkHitsAMobWithOnlyItsFeetLineClear() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, Set.of(Line.MIDDLE, Line.EYE));
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(945, mob.health, 1e-9, "the feet line alone is enough: the eye line is not the only one");
    }

    @Test
    void aNormalChunkHitsAMobWithOnlyItsMiddleLineClear() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        mob.bodyHeight = 1.95;   // the middle is then half the body, 0.975 up
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, Set.of(Line.FEET, Line.EYE));
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(945, mob.health, 1e-9);
        assertTrue(n.world().sightCheckTo.contains(new Vec3(1.5, 0.975, 0)), "the middle is half the body's height");
    }

    @Test
    void aNormalChunkHitsOnlyTheMobOnItsSideOfAWall() {
        var near = mobAt(new Vec3(-1.5, 0, 0));
        var far = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(near, far);
        n.world().sightBlocked = blocks(far, ALL);
        detonate(n, fungusOnHit(2.25, true));
        assertEquals(945, near.health, 1e-9, "this side of the wall");
        assertEquals(1000, far.health, 1e-9, "behind it");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // A BURST THAT DOES NOT SAY needs_sight GOES THROUGH WALLS, on both arms that land a burst.
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    void aBurstWithoutTheKeyStillHitsThroughABlockedLine() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, ALL);
        detonate(n, List.of(new EffectSpec.Burst(2.25, List.of(new EffectSpec.Damage(55, "nature")))));
        assertEquals(945, mob.health, 1e-9, "a fused burst with no key: through the wall, as before");
        assertTrue(n.world().sightCheckTo.isEmpty(), "and it asks no sight line at all");

        var mob2 = mobAt(new Vec3(1.5, 0, 0));
        Normal n2 = normal(mob2);
        n2.world().sightBlocked = blocks(mob2, ALL);
        new EffectApplier(n2.world()).applyAll(
                List.of(new EffectSpec.Burst(2.25, List.of(new EffectSpec.Damage(55, "nature")))),
                n2.him().asCaster(), null, Vec3.ZERO);
        assertEquals(945, mob2.health, 1e-9, "an ordinary burst with no key: through the wall, as before");
        assertTrue(n2.world().sightCheckTo.isEmpty());
        assertFalse(new EffectSpec.Burst(1, List.of()).needsSight(), "the default is false");
    }

    @Test
    void anOrdinaryBurstThatSaysTheKeyIsGatedToo() {
        var mob = mobAt(new Vec3(1.5, 0, 0));
        Normal n = normal(mob);
        n.world().sightBlocked = blocks(mob, ALL);
        new EffectApplier(n.world()).applyAll(fungusOnHit(2.25, true), n.him().asCaster(), null, Vec3.ZERO);
        assertEquals(1000, mob.health, 1e-9, "the key means the same on the ordinary burst arm");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // (b) and (c): CLUSTER BOMBS THROUGH THE REAL CAST PATH (as ClusterBombsTest stages it). The big blast at level 2
    // lands 80; each split chunk lands the weapon's 55; so an amount names which blast landed.
    // ---------------------------------------------------------------------------------------------------------------

    private static final Vec3 RIGHT = new Vec3(0, 0, 1);
    private static final Aim EAST = new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0), RIGHT);

    private static EnchantBehaviour.ClusterBombs bombs(boolean needsSight) {
        return new EnchantBehaviour.ClusterBombs("blast_fungus", List.of(55.0, 80.0, 105.0), "nature", 3.25,
                "red_mushroom_block", 3, 2.5, 20, 0.25, needsSight);
    }

    private static AbilityDefinition fungus(boolean needsSight) {
        return new AbilityDefinition("blast_fungus/right_click", "Fungal Barrage", "nature", 140, ResourceCost.FREE,
                new CastSpec.Projectile(0.7, 0.04, 100, null, "nether_wart_block", null, null,
                        new CastSpec.Spread(3, 25, 0), 40),
                fungusOnHit(2.25, needsSight));
    }

    private record Stage(FakeWorld world, FakeWorld.Dummy him) {}

    private static Stage stage(boolean bigNeedsSight, FakeWorld.Dummy... mobs) {
        var world = new FakeWorld();
        world.hitRadius = 0.3;
        world.floorY = 0;
        var him = new FakeWorld.Dummy(Vec3.ZERO);
        him.player = true;
        him.triggerScore = 100;
        him.behaviours = List.of(new ActiveBehaviour("cluster_bombs", 2, bombs(bigNeedsSight)));
        world.entities.add(him);
        world.entities.addAll(List.of(mobs));
        return new Stage(world, him);
    }

    private static void press(Stage s, boolean weaponNeedsSight) {
        new CastExecutor(s.world()).execute(
                new AbilityService.CastResult.Success(fungus(weaponNeedsSight), s.him().snapshot(), EAST, true));
    }

    private static List<FakeWorld.FusedLine> lines(Stage s, String event) {
        return s.world().fusedLines.stream().filter(l -> l.event().equals(event)).toList();
    }

    /** Where the big chunk rests, and where the split chunk thrown EAST (his heading) rests: read from a dry run. */
    private record Rests(Vec3 big, Vec3 eastSplit) {}

    private static Rests rests() {
        Stage dry = stage(true);
        press(dry, true);
        dry.world().advanceTicks(59);
        List<FakeWorld.FusedLine> r = lines(dry, "rest");
        Vec3 big = r.getFirst().at();
        Vec3 east = r.subList(1, 4).stream().map(FakeWorld.FusedLine::at)
                .max(Comparator.comparingDouble(Vec3::x)).orElseThrow();
        return new Rests(big, east);
    }

    /** A mob 1.5 out from the big blast's centre (inside 3.25), off every split's 2.25 by the control below. */
    private static Vec3 nearBig(Rests r, double side) {
        return r.big().add(new Vec3(0, 0, 1.5 * side));
    }

    @Test
    void theBigBlastHitsAMobInTheOpenAndSparesOneBehindAWall() {
        Rests r = rests();
        var open = mobAt(nearBig(r, 1));
        var walled = mobAt(nearBig(r, -1));
        Stage s = stage(true, open, walled);
        s.world().sightBlocked = blocks(walled, ALL);
        press(s, true);
        s.world().advanceTicks(40);
        assertEquals(1, lines(s, "detonate").size(), "the big chunk only, at tick 40");
        assertEquals(920, open.health, 1e-9, "the big blast's 80, in the open");
        assertEquals(1000, walled.health, 1e-9, "all three lines blocked: the big blast spares it");
    }

    @Test
    void theBigBlastHitsAMobWithOnlyItsEyeLineClear() {
        Rests r = rests();
        var mob = mobAt(nearBig(r, 1));
        Stage s = stage(true, mob);
        s.world().sightBlocked = blocks(mob, Set.of(Line.FEET, Line.MIDDLE));
        press(s, true);
        s.world().advanceTicks(40);
        assertEquals(920, mob.health, 1e-9);
    }

    @Test
    void theBigBlastIsGatedByTheEnchantsKeyNotTheWeapons() {
        Rests r = rests();
        var walled = mobAt(nearBig(r, 1));
        Stage s = stage(true, walled);
        s.world().sightBlocked = blocks(walled, ALL);
        press(s, false);   // the weapon's burst does not say it: the big blast still does, by the enchant's own key
        s.world().advanceTicks(40);
        assertEquals(1000, walled.health, 1e-9, "the cluster_bombs block's needs_sight gates the big blast");

        var through = mobAt(nearBig(r, 1));
        Stage off = stage(false, through);
        off.world().sightBlocked = blocks(through, ALL);
        press(off, true);
        off.world().advanceTicks(40);
        assertEquals(920, through.health, 1e-9, "the enchant without the key: its big blast goes through the wall");
    }

    /** A mob 2 east of the east split's rest: inside its 2.25, outside the big blast's 3.25 and every other split's. */
    private static Vec3 nearEastSplit(Rests r, double dz) {
        return r.eastSplit().add(new Vec3(1.5, 0, dz));
    }

    @Test
    void theControlSplitMobsAreOnlyInTheEastSplitsReach() {
        Rests r = rests();
        for (double dz : new double[] {-1.0, 1.0}) {
            Vec3 at = nearEastSplit(r, dz);
            assertTrue(at.distanceSquared(r.big()) > 3.25 * 3.25, "outside the big blast: " + at);
            assertTrue(at.distanceSquared(r.eastSplit()) <= 2.25 * 2.25, "inside the east split's blast: " + at);
        }
    }

    @Test
    void aSplitChunkHitsAMobInTheOpenAndSparesOneBehindAWall() {
        Rests r = rests();
        var open = mobAt(nearEastSplit(r, 1.0));
        var walled = mobAt(nearEastSplit(r, -1.0));
        Stage s = stage(true, open, walled);
        s.world().sightBlocked = blocks(walled, ALL);
        press(s, true);
        s.world().advanceTicks(60);
        assertEquals(4, lines(s, "detonate").size(), "the big one and its three splits");
        assertEquals(945, open.health, 1e-9, "the east split's 55, in the open");
        assertEquals(1000, walled.health, 1e-9, "all three lines blocked: the split spares it");
    }

    @Test
    void aSplitChunkHitsAMobWithOnlyItsEyeLineClear() {
        Rests r = rests();
        var mob = mobAt(nearEastSplit(r, 1.0));
        Stage s = stage(true, mob);
        s.world().sightBlocked = blocks(mob, Set.of(Line.FEET, Line.MIDDLE));
        press(s, true);
        s.world().advanceTicks(60);
        assertEquals(945, mob.health, 1e-9);
    }

    @Test
    void aSplitChunkWithoutTheWeaponsKeyGoesThroughTheWall() {
        Rests r = rests();
        var walled = mobAt(nearEastSplit(r, 1.0));
        Stage s = stage(true, walled);
        s.world().sightBlocked = blocks(walled, ALL);
        press(s, false);
        s.world().advanceTicks(60);
        assertEquals(945, walled.health, 1e-9, "the splits follow the WEAPON's burst: without its key, through the wall");
    }

    @Test
    void theFeetLineEndsALittleAboveTheFeet() {
        assertEquals(0.1, BurstSight.FEET_LIFT, "CC'S CALL 2026-12-20: \"a little above them\"");
    }
}
