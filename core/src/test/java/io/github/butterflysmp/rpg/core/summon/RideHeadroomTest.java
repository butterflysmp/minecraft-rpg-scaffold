package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 to L6 (the seat's brief "L", 2026-12-17): the flown ride's headroom guard, decided in core. The world is a predicate
 * here; paper's world read is {@code SummonRidesHeadroomTest}.
 */
class RideHeadroomTest {

    static final SummonDefinition.Fly FLY = new SummonDefinition.Fly(0.11, 0.19);
    static final SummonDefinition.Ride FLOWN = new SummonDefinition.Ride(7.0, 1.0, 60, false, Optional.of(FLY));
    static final SummonDefinition.Ride WALKED = new SummonDefinition.Ride(7.0, 1.0, 60, false);

    /** A steering and rising velocity whose five candidates are all different (the fixture's values differ on purpose). */
    static final Vec3 V = new Vec3(0.2, 0.11, -0.25);

    /** A predicate that is blocked exactly at the listed offsets, recording every ask. */
    static final class Blocked implements Predicate<Vec3> {
        final Set<Vec3> at;
        final List<Vec3> asked = new ArrayList<>();

        Blocked(Vec3... at) {
            this.at = Set.of(at);
        }

        @Override public boolean test(Vec3 offset) {
            asked.add(offset);
            return at.contains(offset);
        }
    }

    // ------------------------------------------------------------------------------------------------ L1

    @Test
    void l1_onlyARideWithFlyIsGuarded_theWolfsNever() {
        assertTrue(RideHeadroom.applies(FLOWN));
        assertFalse(RideHeadroom.applies(WALKED), "L1: the wolf's ride (no fly) is never asked");
    }

    // ------------------------------------------------------------------------------------------------ L2: each candidate

    @Test
    void l2_nothingBlocked_returnsVItself_afterOneAsk() {
        Blocked none = new Blocked();
        RideHeadroom.Choice c = RideHeadroom.choose(V, none);
        assertEquals(RideHeadroom.Pick.GIVEN, c.pick());
        assertSame(V, c.velocity(), "open air: the very object rideVelocity gave, bit for bit");
        assertEquals(List.of(V), none.asked, "one ask in open air");
    }

    @Test
    void l2_candidate2_noRise_whenOnlyTheRiseIsBlocked() {
        RideHeadroom.Choice c = RideHeadroom.choose(V, new Blocked(V));
        assertEquals(RideHeadroom.Pick.NO_RISE, c.pick());
        assertEquals(new Vec3(0.2, 0.0, -0.25), c.velocity(), "the steering kept, the climb stopped");
    }

    @Test
    void l2_candidate3_noSteer_whenTheSteeringIsBlocked() {
        Vec3 noRise = new Vec3(0.2, 0.0, -0.25);
        RideHeadroom.Choice c = RideHeadroom.choose(V, new Blocked(V, noRise));
        assertEquals(RideHeadroom.Pick.NO_STEER, c.pick());
        assertEquals(new Vec3(0, 0.11, 0), c.velocity(), "the vertical kept, the steering stopped");
    }

    @Test
    void l2_candidate4_noSteerNoRise() {
        Vec3 noRise = new Vec3(0.2, 0.0, -0.25);
        Vec3 noSteer = new Vec3(0, 0.11, 0);
        RideHeadroom.Choice c = RideHeadroom.choose(V, new Blocked(V, noRise, noSteer));
        assertEquals(RideHeadroom.Pick.NO_STEER_NO_RISE, c.pick());
        assertEquals(new Vec3(0, 0.0, 0), c.velocity());
    }

    /**
     * RESTATED 2026-12-17 (amendment 1, A1): this blocked only {@code sinking} and read NO_STEER after the asks
     * {@code [sinking, zero, (0, -0.19, 0)]}. The new LEVEL candidate {@code (0.2, 0, -0.25)} now comes before no-steer and
     * was free in that fixture, so the fixture blocks level too, to keep testing what its name says: no steer keeps the sink.
     */
    @Test
    void l2_candidate4_keepsASink_whenSteeringIsBlockedAndTheBodySinks() {
        Vec3 sinking = new Vec3(0.2, -0.19, -0.25);
        Vec3 level = new Vec3(0.2, 0, -0.25);
        // v does not rise, so "no rise" IS v and is not asked twice; level is blocked; "no steer" keeps the sink.
        Blocked b = new Blocked(sinking, level);
        RideHeadroom.Choice c = RideHeadroom.choose(sinking, b);
        assertEquals(RideHeadroom.Pick.NO_STEER, c.pick());
        assertEquals(new Vec3(0, -0.19, 0), c.velocity());
        assertEquals(List.of(sinking, Vec3.ZERO, level, new Vec3(0, -0.19, 0)), b.asked, "no duplicate ask");
    }

    /**
     * HOLD is reached only when {@code v} does not rise: a rising {@code v}'s last override is zero itself, which is free
     * whenever he is not already in a wall. So the fixture sinks, its level, its steering and its sink all blocked.
     *
     * <p>RESTATED 2026-12-17 (amendment 1, A1): this blocked {@code sinking} and {@code (0, -0.19, 0)} only, with the asks
     * {@code [sinking, zero, (0, -0.19, 0)]}; LEVEL was free there and would now be taken, so it is blocked here too.
     */
    @Test
    void l2_candidate6_hold_whenEveryMoveIsBlocked() {
        Vec3 sinking = new Vec3(0.2, -0.19, -0.25);
        Vec3 level = new Vec3(0.2, 0, -0.25);
        Blocked b = new Blocked(sinking, level, new Vec3(0, -0.19, 0));
        RideHeadroom.Choice c = RideHeadroom.choose(sinking, b);
        assertEquals(RideHeadroom.Pick.HOLD, c.pick());
        assertEquals(Vec3.ZERO, c.velocity(), "hold still: the blaze has gravity off and hovers");
        assertEquals(List.of(sinking, Vec3.ZERO, level, new Vec3(0, -0.19, 0)), b.asked, "zero was asked as the trap test");
    }

    /** A1, the reviewer's case with its numbers: zero free, v and the straight sink blocked, level free: LEVEL. */
    @Test
    void a1_theReviewersCase_aSinkingRideBlockedBelow_goesLevel_andKeepsSteering() {
        Vec3 v = new Vec3(0.2, -0.19, 0);
        Blocked b = new Blocked(v, new Vec3(0, -0.19, 0));
        RideHeadroom.Choice c = RideHeadroom.choose(v, b);
        assertEquals(RideHeadroom.Pick.LEVEL, c.pick());
        assertEquals(new Vec3(0.2, 0, 0), c.velocity(), "neither rise nor sink, the steering kept");
        assertEquals(List.of(v, Vec3.ZERO, new Vec3(0.2, 0, 0)), b.asked);
        assertEquals("level", RideHeadroom.Pick.LEVEL.token());
        assertTrue(RideHeadroom.Pick.LEVEL.overrides());
    }

    /** A1: the reviewer's case with level blocked too: no steer, keeping the sink, then hold when that is blocked. */
    @Test
    void a1_levelBlockedToo_fallsToNoSteer_thenHold() {
        Vec3 v = new Vec3(0.2, -0.19, 0);
        RideHeadroom.Choice c = RideHeadroom.choose(v, new Blocked(v, new Vec3(0.2, 0, 0)));
        assertEquals(RideHeadroom.Pick.NO_STEER, c.pick());
        assertEquals(new Vec3(0, -0.19, 0), c.velocity());
        RideHeadroom.Choice held = RideHeadroom.choose(v, new Blocked(v, new Vec3(0.2, 0, 0), new Vec3(0, -0.19, 0)));
        assertEquals(RideHeadroom.Pick.HOLD, held.pick());
        assertEquals(Vec3.ZERO, held.velocity());
    }

    /** A1: a rising v's level IS its no-rise, so it is never asked twice. */
    @Test
    void a1_aRisingVsLevelIsItsNoRise_askedOnce() {
        Blocked b = new Blocked(V);
        RideHeadroom.Choice c = RideHeadroom.choose(V, b);
        assertEquals(RideHeadroom.Pick.NO_RISE, c.pick());
        assertEquals(List.of(V, Vec3.ZERO, new Vec3(0.2, 0.0, -0.25)), b.asked);
    }

    /**
     * The worst case, EXECUTED for each kind of v. RESTATED 2026-12-17 (amendment 1, A1): this was {@code l5_atMostFiveAsks}
     * and read 5 for the rising v (v, zero, no rise, no steer, and zero again as "neither"). Zero, once asked free, is now
     * never asked again, so the rising worst case is 4; the sinking worst case (v, zero, level, no steer) is 4 too.
     */
    @Test
    void l5_atMostFourAsks_risingAndSinking() {
        Blocked rising = new Blocked(V, new Vec3(0.2, 0.0, -0.25), new Vec3(0, 0.11, 0));
        RideHeadroom.Choice r = RideHeadroom.choose(V, rising);
        assertEquals(RideHeadroom.Pick.NO_STEER_NO_RISE, r.pick());
        assertEquals(4, rising.asked.size(), "v, zero, no rise (= level), no steer; neither is zero: " + rising.asked);
        Vec3 sinking = new Vec3(0.2, -0.19, -0.25);
        Blocked down = new Blocked(sinking, new Vec3(0.2, 0, -0.25), new Vec3(0, -0.19, 0));
        RideHeadroom.Choice s = RideHeadroom.choose(sinking, down);
        assertEquals(RideHeadroom.Pick.HOLD, s.pick());
        assertEquals(4, down.asked.size(), "v (= no rise), zero, level, no steer (= neither): " + down.asked);
    }

    // ------------------------------------------------------------------------------------------------ A2: non-finite

    /** A2: NaN and both infinities, in each component: GIVEN, v itself, and NOTHING asked. */
    @Test
    void a2_aNonFiniteV_isGivenAndAsksNothing() {
        for (double bad : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            for (Vec3 v : List.of(new Vec3(bad, 0.11, 0.2), new Vec3(0.2, bad, 0.2), new Vec3(0.2, 0.11, bad))) {
                Blocked everything = new Blocked(v, Vec3.ZERO);
                RideHeadroom.Choice c = RideHeadroom.choose(v, everything);
                assertEquals(RideHeadroom.Pick.GIVEN, c.pick(), v.toString());
                assertSame(v, c.velocity(), v.toString());
                assertEquals(List.of(), everything.asked, "no ask: " + v);
                assertFalse(RideHeadroom.finite(v));
            }
        }
        assertTrue(RideHeadroom.finite(V), "control: a finite v is finite");
    }

    // ------------------------------------------------------------------------------------------------ L4: never a trap

    @Test
    void l4_alreadyBlockedWhereHeIs_writesVAsGiven_soHeCanFlyOut() {
        Blocked trapped = new Blocked(V, Vec3.ZERO, new Vec3(0.2, 0.0, -0.25), new Vec3(0, 0.11, 0));
        RideHeadroom.Choice c = RideHeadroom.choose(V, trapped);
        assertEquals(RideHeadroom.Pick.ESCAPE, c.pick());
        assertSame(V, c.velocity(), "L4: v as given, never held");
        assertEquals(List.of(V, Vec3.ZERO), trapped.asked, "decided by the same predicate at offset zero");
        assertFalse(RideHeadroom.Pick.ESCAPE.overrides(), "an escape is not an override");
    }

    // ------------------------------------------------------------------------------------------------ L3: the box

    /** EXECUTED values (jshell on the same expressions, 2026-12-17), never predicted. A player's width reads 0.6f widened. */
    @Test
    void l3_theBox_fromAnEye_aWidth_andACandidate() {
        RideHeadroom.Box b = RideHeadroom.box(new Vec3(10.5, 66.62, -3.5), (double) 0.6f, new Vec3(0.1, 0.11, -0.2));
        assertEquals(10.359999990463256, b.minX());
        assertEquals(66.7299995, b.minY());
        assertEquals(-3.9400000095367433, b.minZ());
        assertEquals(10.840000009536743, b.maxX());
        assertEquals(66.83, b.maxY());
        assertEquals(-3.459999990463257, b.maxZ());
        assertEquals(0.1, RideHeadroom.MARGIN, "SEAT PLACEHOLDER 2026-12-17");
        assertEquals(10, b.cellMinX());
        assertEquals(66, b.cellMinY());
        assertEquals(-4, b.cellMinZ(), "floor, not truncation");
        assertEquals(10, b.cellMaxX());
        assertEquals(66, b.cellMaxY());
        assertEquals(-4, b.cellMaxZ());
        RideHeadroom.Box local = b.moved(-10, -66, 4);
        assertEquals(10.359999990463256 - 10, local.minX());
        assertEquals(66.83 - 66, local.maxY());
    }

    @Test
    void l3_theBoxCoversVanillasBox() {
        Vec3 eye = new Vec3(0.5, 65.62, 0.5);
        RideHeadroom.Box b = RideHeadroom.box(eye, (double) 0.6f, Vec3.ZERO);
        double vanillaHalf = (double) (0.6f * 0.8f) / 2.0;   // vanilla: AABB.ofSize(eye, w*0.8f, 1.0E-6, w*0.8f)
        assertTrue(b.minX() <= eye.x() - vanillaHalf && b.maxX() >= eye.x() + vanillaHalf);
        assertTrue(b.minZ() <= eye.z() - vanillaHalf && b.maxZ() >= eye.z() + vanillaHalf);
        assertTrue(b.minY() <= eye.y() - 1.0E-6 / 2.0 && b.maxY() >= eye.y() + 1.0E-6 / 2.0);
    }

    // ------------------------------------------------------------------------------------------------ L6

    @Test
    void l6_oneLineWhenItStarts_oneWhenItStops_noneBetween() {
        assertEquals(RideHeadroom.Edge.START, RideHeadroom.edge(RideHeadroom.Pick.GIVEN, RideHeadroom.Pick.NO_RISE));
        assertEquals(RideHeadroom.Edge.NONE, RideHeadroom.edge(RideHeadroom.Pick.NO_RISE, RideHeadroom.Pick.NO_RISE));
        assertEquals(RideHeadroom.Edge.NONE, RideHeadroom.edge(RideHeadroom.Pick.NO_RISE, RideHeadroom.Pick.HOLD));
        assertEquals(RideHeadroom.Edge.STOP, RideHeadroom.edge(RideHeadroom.Pick.HOLD, RideHeadroom.Pick.GIVEN));
        assertEquals(RideHeadroom.Edge.STOP, RideHeadroom.edge(RideHeadroom.Pick.NO_STEER, RideHeadroom.Pick.ESCAPE));
        assertEquals(RideHeadroom.Edge.NONE, RideHeadroom.edge(RideHeadroom.Pick.GIVEN, RideHeadroom.Pick.ESCAPE));
        assertEquals(RideHeadroom.Edge.NONE, RideHeadroom.edge(RideHeadroom.Pick.GIVEN, RideHeadroom.Pick.GIVEN));
        String line = SummonTrace.rideHeadroom(new java.util.UUID(0, 1), new java.util.UUID(0, 2), RideHeadroom.Edge.START,
                RideHeadroom.Pick.NO_RISE, new Vec3(1.5, 66.62, -3.25), 1234);
        assertEquals("RIDE headroom start rider=00000000-0000-0000-0000-000000000001 body=00000000-0000-0000-0000-000000000002"
                + " took=no-rise eye=1.500,66.620,-3.250 tick=1234", line);
    }

    // ------------------------------------------------------------------------------------------------ what he meets

    /** Full stone cubes at the listed cells; blocked when the box overlaps one, as paper's test asks it. */
    static Predicate<Vec3> world(Vec3 eye, int[]... cells) {
        return offset -> {
            RideHeadroom.Box b = RideHeadroom.box(eye, (double) 0.6f, offset);
            for (int[] c : cells) {
                if (b.minX() < c[0] + 1 && b.maxX() > c[0] && b.minY() < c[1] + 1 && b.maxY() > c[1]
                        && b.minZ() < c[2] + 1 && b.maxZ() > c[2]) return true;
            }
            return false;
        };
    }

    /**
     * Rising under a stone ceiling at y 70 (its underside at 70.0), steering forward: the rise stops when the next one
     * would bring the box's top (eye + 0.1) past 70, and the steering goes on. EXECUTED here, tick by tick, assuming the
     * body moves by exactly what is written (INFERRED, the reads account H.d).
     */
    @Test
    void underAStoneCeiling_theRiseStops_belowIt_andTheSteeringGoesOn() {
        Vec3 eye = new Vec3(0.5, 69.5, 0.5);
        Vec3 v = new Vec3(0, 0.11, 0.3);
        int[] ceiling = {0, 70, 0};
        int[] ceiling2 = {0, 70, 1};
        int[] ceiling3 = {0, 70, 2};
        int[] ceiling4 = {0, 70, 3};
        RideHeadroom.Pick last = RideHeadroom.Pick.GIVEN;
        for (int t = 0; t < 10; t++) {
            RideHeadroom.Choice c = RideHeadroom.choose(v, world(eye, ceiling, ceiling2, ceiling3, ceiling4));
            eye = eye.add(c.velocity());
            last = c.pick();
        }
        assertEquals(RideHeadroom.Pick.NO_RISE, last);
        assertTrue(eye.y() + RideHeadroom.MARGIN <= 70.0, "never past the margin: " + eye.y());
        assertTrue(eye.y() > 70.0 - RideHeadroom.MARGIN - 0.11, "within one rise of the margin: " + eye.y());
        assertTrue(eye.z() > 3.0, "the steering went on: " + eye.z());
    }

    /** Flying forward into a block at eye height: the steering stops short of it, and the vertical (here none) is kept. */
    @Test
    void intoAWallAtHeadHeight_theSteeringStops_shortOfIt() {
        Vec3 eye = new Vec3(0.5, 66.62, 0.5);
        Vec3 v = new Vec3(0, 0.0, 0.35);
        int[] wall = {0, 66, 3};
        for (int t = 0; t < 20; t++) eye = eye.add(RideHeadroom.choose(v, world(eye, wall)).velocity());
        assertTrue(eye.z() + 0.24 <= 3.0, "the box's front never enters the block: " + eye.z());
        assertTrue(eye.z() + 0.24 > 3.0 - 0.35, "within one step of it: " + eye.z());
    }

    /** Already inside a block: v is written as given until he is out. */
    @Test
    void insideABlock_heFliesOut() {
        Vec3 eye = new Vec3(0.5, 66.5, 0.5);
        Vec3 v = new Vec3(0, -0.19, 0);
        int[] block = {0, 66, 0};
        RideHeadroom.Choice c = RideHeadroom.choose(v, world(eye, block));
        assertEquals(RideHeadroom.Pick.ESCAPE, c.pick());
        assertSame(v, c.velocity());
    }
}
