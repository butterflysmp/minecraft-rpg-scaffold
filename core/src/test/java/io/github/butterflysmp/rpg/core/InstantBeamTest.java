package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.ChunkTraversal;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INSTANT BEAMS (Ben, 2026-12-20: "yes", to "Do you want beams to hit instantly at any range, as described?").
 *
 * <p>A ray still walks one chunk column at a time; what changed is the hand-off between columns,
 * {@code CombatWorld.continueAt}: the next segment runs NOW when this thread owns its column, and a tick later
 * otherwise. {@link FakeWorld#ownsColumnAt} is the switch. Owning every column is Paper (the server's main thread owns
 * them all); owning none is the walk as it was before this piece; owning some is a Folia region border across the ray.
 *
 * <p>Every staging is run in BOTH directions along x, because a point ON a chunk plane belongs to the column on its
 * positive side: only a {@code -x} ray can tell "ask about the next column" from "ask about the plane's coordinate".
 *
 * <p>Update 6 tidy (T8, 2026-12-20): two rows more, one along {@code -z} and one diagonal, because every staging above
 * runs along x and so could not see a hand-off that was right on x and wrong on z.
 */
class InstantBeamTest {

    private static final double DAMAGE = 12;

    // +x: from x = 1, range 60, planes at 16, 32, 48, ends at 61. The target at 52 is in column 3.
    private static final Aim EAST = new Aim(new Vec3(1, 0, 0), new Vec3(1, 0, 0));
    private static final Vec3 EAST_TARGET = new Vec3(52, 0, 0);
    // -x: from x = 63, range 60, planes at 48, 32, 16, ends at 3. The target at 12 is in column 0.
    private static final Aim WEST = new Aim(new Vec3(63, 0, 0), new Vec3(-1, 0, 0));
    private static final Vec3 WEST_TARGET = new Vec3(12, 0, 0);

    private static AbilityDefinition ray(CastSpec.Ray spec) {
        return new AbilityDefinition("test", "Test", "fire", 0, ResourceCost.FREE, spec,
                List.of(new EffectSpec.Visual("boom"), new EffectSpec.Damage(DAMAGE, "fire")));
    }

    private static void cast(FakeWorld world, AbilityDefinition def, Aim aim) {
        var caster = new FakeWorld.Dummy(aim.origin());
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), aim, Set.of(def.id())));
        new CastExecutor(world).execute(success);
    }

    private static FakeWorld.Dummy target(FakeWorld world, Vec3 at) {
        var d = new FakeWorld.Dummy(at);
        world.entities.add(d);
        return d;
    }

    private static FakeWorld world(java.util.function.Predicate<Vec3> owns) {
        var w = new FakeWorld();
        w.ownsColumnAt = owns;
        return w;
    }

    private static int column(Vec3 v) {
        return ChunkTraversal.columnOf(v.x());
    }

    /** CONTROL for every staging below: each aim really crosses three chunk planes. */
    @Test
    void controlEachAimCrossesThreePlanes() {
        assertEquals(4, ChunkTraversal.segmentEndpoints(EAST.origin(), EAST.direction(), 60).size(), "+x: 16, 32, 48, 61");
        assertEquals(4, ChunkTraversal.segmentEndpoints(WEST.origin(), WEST.direction(), 60).size(), "-x: 48, 32, 16, 3");
        assertEquals(3, column(EAST_TARGET));
        assertEquals(0, column(WEST_TARGET));
    }

    // ============================================================================ (i) OWNING: the cast frame

    @Test
    void owningARayAcrossThreePlanesStrikesOnTheCastFrame() {
        for (Aim aim : List.of(EAST, WEST)) {
            Vec3 at = aim == EAST ? EAST_TARGET : WEST_TARGET;
            var now = world(near -> true);
            var hit = target(now, at);
            cast(now, ray(new CastSpec.Ray(60)), aim);

            assertEquals(100 - DAMAGE, hit.health, 1e-9, "struck with no tick advanced, aim " + aim.direction());
            assertEquals(0, now.pendingTasks(), "nothing left waiting");
            assertEquals(3, now.continuedAt.size(), "three hand-offs, one per plane");
            assertTrue(now.continuedAt.stream().allMatch(FakeWorld.Continued::inline), "every one inline");

            // THE SAME BODY AND POINT AS THE OLD WALK GIVES AFTER ITS TICKS.
            var walked = world(near -> false);
            var walkedHit = target(walked, at);
            cast(walked, ray(new CastSpec.Ray(60)), aim);
            walked.advanceTicks(3);
            assertEquals(walkedHit.health, hit.health, 1e-9, "the same damage on the same body");
            assertEquals(walked.presentedAt, now.presentedAt, "the impact visual at the same point");
            assertEquals(walked.castRayFrom, now.castRayFrom, "the same four segments, traced from the same points");
        }
    }

    // ============================================================================ (ii) NOT OWNING: as before

    @Test
    void notOwningTheWalkCostsOneTickPerColumnAsItAlwaysDid() {
        for (Aim aim : List.of(EAST, WEST)) {
            var w = world(near -> false);
            var hit = target(w, aim == EAST ? EAST_TARGET : WEST_TARGET);
            cast(w, ray(new CastSpec.Ray(60)), aim);
            for (int tick = 0; tick < 3; tick++) {
                assertEquals(100.0, hit.health, 1e-9, "not yet, on tick " + tick + ", aim " + aim.direction());
                assertEquals(1, w.pendingTasks(), "one column waiting");
                w.advanceTicks(1);
            }
            assertEquals(100 - DAMAGE, hit.health, 1e-9, "column 3 of the walk, on tick 3");
            assertFalse(w.continuedAt.stream().anyMatch(FakeWorld.Continued::inline), "nothing ran inline");
        }
    }

    // ============================================================================ (iii) MIXED: a border

    /**
     * +x, owning every column but 2: columns 0 and 1 on the cast frame, the walk stops at the x = 32 plane and resumes
     * there a tick later, and column 3 (owned again) runs inline in THAT tick.
     */
    @Test
    void mixedEastStopsAtTheBorderAndResumesThere() {
        var w = world(near -> column(near) != 2);
        var hit = target(w, EAST_TARGET);
        cast(w, ray(new CastSpec.Ray(60)), EAST);

        assertEquals(100.0, hit.health, 1e-9);
        assertEquals(List.of(1.0, 16.0), w.castRayFrom.stream().map(Vec3::x).toList(), "columns 0 and 1 traced, not 2");
        assertEquals(1, w.pendingTasks());

        w.advanceTicks(1);
        assertEquals(100 - DAMAGE, hit.health, 1e-9, "resumed at the border, and column 3 ran inline in that tick");
        assertEquals(List.of(1.0, 16.0, 32.0, 48.0), w.castRayFrom.stream().map(Vec3::x).toList());
        assertEquals(0, w.pendingTasks());
    }

    /**
     * THE BOUNDARY RULE (the brief's I3). -x, owning every column but 1. The hand-off at the x = 32 plane is into column
     * 1, but the plane's own coordinate is in column 2 (columnOf(32) = 2). Asking about the plane would read column 2,
     * find it owned, and trace column 1 inline on a thread that does not own it.
     *
     * <p>Only the -x staging can see this: travelling +x the plane's coordinate IS the next column, so
     * {@link #mixedEastStopsAtTheBorderAndResumesThere} passes either way.
     */
    @Test
    void mixedWestAsksAboutTheNextColumnNotThePlane() {
        var w = world(near -> column(near) != 1);
        var hit = target(w, WEST_TARGET);
        cast(w, ray(new CastSpec.Ray(60)), WEST);

        assertEquals(List.of(63.0, 48.0), w.castRayFrom.stream().map(Vec3::x).toList(),
                "columns 3 and 2 traced on the cast frame, and column 1 NOT: the walk stopped at x = 32");
        FakeWorld.Continued deferred = w.continuedAt.get(w.continuedAt.size() - 1);
        assertFalse(deferred.inline());
        assertEquals(1, column(deferred.near()), "the question was asked of column 1, the next segment's");
        assertNotEquals(column(deferred.near()), ChunkTraversal.columnOf(32.0),
                "CONTROL: the plane's own coordinate is a different column, so this row can tell the two apart");
        assertEquals(100.0, hit.health, 1e-9);

        w.advanceTicks(1);
        assertEquals(100 - DAMAGE, hit.health, 1e-9, "resumed in column 1, and column 0 ran inline in that tick");
        assertEquals(0, w.pendingTasks());
    }

    // ------------------------------------------------- T8 (Update 6 tidy, 2026-12-20): the z axis, and both at once

    /** Both of a point's chunk-column coordinates, x then z. {@link #column} reads x alone. */
    private static List<Integer> columnXZ(Vec3 v) {
        return List.of(ChunkTraversal.columnOf(v.x()), ChunkTraversal.columnOf(v.z()));
    }

    /**
     * THE BOUNDARY RULE ON THE OTHER AXIS (T8; the seat's review of #642). Every row above runs along x, so a hand-off
     * that took the next column's x and the PLANE's z would pass them all. This is
     * {@link #mixedWestAsksAboutTheNextColumnNotThePlane} turned to -z: from z = 63, range 60, planes at 48, 32, 16,
     * ends at 3; x stays 8, in column 0. Owning every z-column but 1.
     */
    @Test
    void mixedNorthAsksAboutTheNextColumnOnTheZAxis() {
        Aim north = new Aim(new Vec3(8, 0, 63), new Vec3(0, 0, -1));
        assertEquals(4, ChunkTraversal.segmentEndpoints(north.origin(), north.direction(), 60).size(),
                "CONTROL: -z crosses three planes, 48, 32, 16, and ends at 3");
        var w = world(near -> ChunkTraversal.columnOf(near.z()) != 1);
        var hit = target(w, new Vec3(8, 0, 12));
        cast(w, ray(new CastSpec.Ray(60)), north);

        assertEquals(List.of(63.0, 48.0), w.castRayFrom.stream().map(Vec3::z).toList(),
                "z-columns 3 and 2 traced on the cast frame, and z-column 1 NOT: the walk stopped at z = 32");
        FakeWorld.Continued deferred = w.continuedAt.get(w.continuedAt.size() - 1);
        assertFalse(deferred.inline());
        assertEquals(List.of(0, 1), columnXZ(deferred.near()), "the question was asked of column (0, 1), the next segment's");
        assertNotEquals(columnXZ(deferred.near()), columnXZ(new Vec3(8, 0, 32.0)),
                "CONTROL: the plane's own coordinate is column (0, 2), so this row can tell the two apart");
        assertEquals(100.0, hit.health, 1e-9);

        w.advanceTicks(1);
        assertEquals(100 - DAMAGE, hit.health, 1e-9, "resumed in z-column 1, and z-column 0 ran inline in that tick");
        assertEquals(0, w.pendingTasks());
        assertEquals(List.of(List.of(0, 2), List.of(0, 1), List.of(0, 0)),
                w.continuedAt.stream().map(c -> columnXZ(c.near())).toList(), "WHICH column each hand-off asked about");
        assertEquals(List.of(true, false, true), w.continuedAt.stream().map(FakeWorld.Continued::inline).toList());
    }

    /**
     * THE BOUNDARY RULE ON A DIAGONAL (T8): a ray travelling -x AND -z crosses a z plane and then an x plane, so each
     * hand-off must be right on BOTH axes at once. From (30, 20) along (-0.8, -0.6), range 30:
     *
     * <pre>
     *   segment 0   (30, 20)      to (24.67, 16)    column (1, 1)   crosses z = 16
     *   segment 1   (24.67, 16)   to (16, 9.5)      column (1, 0)   crosses x = 16
     *   segment 2   (16, 9.5)     to (6, 2)         column (0, 0)
     * </pre>
     *
     * Each plane point reads as the column being LEFT on the axis it crosses: (24.67, 16) is column (1, 1), and
     * (16, 9.5) is column (1, 0). Owning every column but (1, 0), the first hand-off must be refused.
     */
    @Test
    void aDiagonalAsksAboutTheNextColumnOnBothAxes() {
        Aim diagonal = new Aim(new Vec3(30, 0, 20), new Vec3(-0.8, 0, -0.6));
        List<Vec3> ends = ChunkTraversal.segmentEndpoints(diagonal.origin(), diagonal.direction(), 30);
        assertEquals(3, ends.size(), "CONTROL: two planes crossed, z = 16 and then x = 16");
        assertEquals(List.of(List.of(1, 1), List.of(1, 0)), List.of(columnXZ(ends.get(0)), columnXZ(ends.get(1))),
                "CONTROL: each plane point is in the column being left, so asking about the plane asks the wrong column");

        var w = world(near -> !columnXZ(near).equals(List.of(1, 0)));
        var hit = target(w, new Vec3(10, 0, 5));
        cast(w, ray(new CastSpec.Ray(30)), diagonal);

        assertEquals(1, w.castRayFrom.size(), "segment 0 traced on the cast frame, and segment 1 NOT");
        assertEquals(List.of(List.of(1, 0)), w.continuedAt.stream().map(c -> columnXZ(c.near())).toList(),
                "the first hand-off asked about column (1, 0), the next segment's, on both axes");
        assertFalse(w.continuedAt.get(0).inline(), "and was refused");
        assertEquals(100.0, hit.health, 1e-9);
        assertEquals(1, w.pendingTasks());

        w.advanceTicks(1);
        assertEquals(100 - DAMAGE, hit.health, 1e-9, "resumed in column (1, 0), and column (0, 0) ran inline in that tick");
        assertEquals(0, w.pendingTasks());
        assertEquals(List.of(List.of(1, 0), List.of(0, 0)), w.continuedAt.stream().map(c -> columnXZ(c.near())).toList(),
                "WHICH column each hand-off asked about");
        assertEquals(List.of(false, true), w.continuedAt.stream().map(FakeWorld.Continued::inline).toList());
    }

    // ============================================================================ (iv) THE SWEEP

    private static AbilityDefinition piercing() {
        return ray(new CastSpec.Ray(60, null, true, 0.0));
    }

    /** A body whose feet are 1 below the line, as KnellBeamMechanismsTest stages them, so the line crosses its box. */
    private static FakeWorld.Dummy body(FakeWorld world, double x) {
        return target(world, new Vec3(x, -1, 0));
    }

    @Test
    void owningASweepStrikesEveryBodyOnTheCastFrameEachOnce() {
        var w = world(near -> true);
        var straddling = body(w, 16.0);   // its box spans x 15.7 to 16.3: both of the first two segments meet it
        var b1 = body(w, 20);
        var b2 = body(w, 36);
        var b3 = body(w, 52);
        cast(w, piercing(), EAST);
        assertEquals(List.of(88.0, 88.0, 88.0, 88.0), List.of(straddling.health, b1.health, b2.health, b3.health),
                "every body struck once, with no tick advanced: the carried set holds inside one tick");
        assertEquals(4, w.sweepFrom.size(), "four segments swept");
        assertEquals(0, w.pendingTasks());
    }

    @Test
    void notOwningASweepWalksOneColumnPerTick() {
        var w = world(near -> false);
        var straddling = body(w, 16.0);
        var b1 = body(w, 20);
        var b2 = body(w, 36);
        var b3 = body(w, 52);
        cast(w, piercing(), EAST);
        assertEquals(List.of(88.0, 100.0, 100.0, 100.0), List.of(straddling.health, b1.health, b2.health, b3.health));
        w.advanceTicks(1);
        assertEquals(List.of(88.0, 88.0, 100.0, 100.0), List.of(straddling.health, b1.health, b2.health, b3.health),
                "the straddler met again by segment 2 and NOT struck again");
        w.advanceTicks(1);
        assertEquals(100.0, b3.health, 1e-9);
        assertEquals(88.0, b2.health, 1e-9);
        w.advanceTicks(1);
        assertEquals(List.of(88.0, 88.0, 88.0, 88.0), List.of(straddling.health, b1.health, b2.health, b3.health));
    }

    @Test
    void mixedSweepStopsAtTheBorderInBothDirections() {
        var east = world(near -> column(near) != 2);
        var e1 = body(east, 20);
        var e2 = body(east, 36);
        var e3 = body(east, 52);
        cast(east, piercing(), EAST);
        assertEquals(List.of(88.0, 100.0, 100.0), List.of(e1.health, e2.health, e3.health));
        assertEquals(List.of(1.0, 16.0), east.sweepFrom.stream().map(Vec3::x).toList());
        east.advanceTicks(1);
        assertEquals(List.of(88.0, 88.0, 88.0), List.of(e1.health, e2.health, e3.health));

        var west = world(near -> column(near) != 1);
        var w2 = body(west, 40);   // column 2
        var w1 = body(west, 24);   // column 1
        var w0 = body(west, 8);    // column 0
        cast(west, piercing(), WEST);
        assertEquals(List.of(63.0, 48.0), west.sweepFrom.stream().map(Vec3::x).toList(),
                "-x: stopped at the x = 32 plane, column 1 not swept on the cast frame");
        assertEquals(List.of(88.0, 100.0, 100.0), List.of(w2.health, w1.health, w0.health));
        west.advanceTicks(1);
        assertEquals(List.of(88.0, 88.0, 88.0), List.of(w2.health, w1.health, w0.health));
    }

    // ============================================================================ (v) THE SAME BEAM, EARLIER

    /**
     * The spans drawn are the same list as the old walk draws, in the same order, only all on the cast frame. Staged
     * on CastExecutorTest's three beam fixtures (range 26): from the origin +x, from 32.4 -x (a first segment shorter
     * than the gap) and from 15.6 +x (a suppressed segment whose far end is the next column).
     *
     * <p>"On the cast frame" is when the draw is ASKED FOR, which is all this fake records (Update 6 tidy, T7,
     * 2026-12-20). On the server {@code presentAlong} hops through the scheduler's {@code onRegion}, so the beam is seen
     * one tick after the damage, all of it together.
     */
    @Test
    void theBeamsDrawnSpansAreTheSameListOnlyEarlier() {
        List<Aim> aims = List.of(new Aim(Vec3.ZERO, new Vec3(1, 0, 0)),
                new Aim(new Vec3(32.4, 0, 0), new Vec3(-1, 0, 0)),
                new Aim(new Vec3(15.6, 0, 0), new Vec3(1, 0, 0)));
        for (Aim aim : aims) {
            var now = world(near -> true);
            cast(now, ray(new CastSpec.Ray(26, "lapis_beam")), aim);
            var walked = world(near -> false);
            cast(walked, ray(new CastSpec.Ray(26, "lapis_beam")), aim);
            int beforeTicks = walked.presentedAlong.size();
            walked.advanceTicks(10);

            assertTrue(beforeTicks < walked.presentedAlong.size(),
                    "CONTROL: the old walk drew some spans only on later ticks, from " + aim.origin());
            assertEquals(walked.presentedAlong, now.presentedAlong, "the same spans, from " + aim.origin());
        }
    }

    // ============================================================================ (a) THE LONGEST RAY

    /**
     * A 96-block ray at 45 degrees (the Boltor's and the Locust's range, the longest shipped) is one nested call per
     * plane, all inline: {@code planes} counted here from the walk itself.
     */
    @Test
    void theLongestRayResolvesInlineAndItsDepthIsItsPlaneCount() {
        double d = Math.sqrt(0.5);
        Aim diagonal = new Aim(new Vec3(0.5, 0, 0.5), new Vec3(d, 0, d));
        var w = world(near -> true);
        cast(w, ray(new CastSpec.Ray(96)), diagonal);
        int planes = ChunkTraversal.segmentEndpoints(diagonal.origin(), diagonal.direction(), 96).size() - 1;
        assertEquals(planes, w.continuedAt.size(), "one hand-off per plane");
        assertTrue(w.continuedAt.stream().allMatch(FakeWorld.Continued::inline));
        assertEquals(List.of("boom"), w.presented, "the miss landed at range on the cast frame");
        assertEquals(0, w.pendingTasks());
    }

    // ============================================================================ I8: THE RAY LINE

    @Test
    void theRayLineSaysWhenItWasFiredAndWhenItResolved() {
        var now = world(near -> true);
        target(now, EAST_TARGET);
        cast(now, ray(new CastSpec.Ray(60)), EAST);
        assertEquals(List.of("RAY player=Dummy source=test fired=0 tick=0 waited=0 length=51 planes=3 columns=4"),
                now.namedLines.stream().filter(l -> l.startsWith("RAY ")).toList());

        var walked = world(near -> false);
        target(walked, WEST_TARGET);
        cast(walked, ray(new CastSpec.Ray(60)), WEST);
        walked.advanceTicks(3);
        assertEquals(List.of("RAY player=Dummy source=test fired=0 tick=3 waited=3 length=51 planes=3 columns=4"),
                walked.namedLines.stream().filter(l -> l.startsWith("RAY ")).toList());
    }

    @Test
    void aSweepWritesOneRayLineAtTheEndOfItsWalk() {
        var w = world(near -> true);
        body(w, 20);
        body(w, 36);
        cast(w, piercing(), EAST);
        assertEquals(List.of("RAY player=Dummy source=test fired=0 tick=0 waited=0 length=60 planes=3 columns=4"),
                w.namedLines.stream().filter(l -> l.startsWith("RAY ")).toList(),
                "a piercing walk ends at its range, once, however many bodies it struck");
    }
}
