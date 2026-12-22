package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.combat.ClusterSplit;
import io.github.butterflysmp.rpg.core.combat.PolygonSpread;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BLAST FUNGUS'S LANDING PATTERN (the seat's brief of 2026-12-22, G3; Ben: "I want them to land in a
 * triangle/square/pentagon/hexagon in front of the player"). PURE GEOMETRY, EXECUTED: every expected figure below is
 * produced by running the flight's own step, never written down from reasoning.
 *
 * <p><b>THE STEP</b> is the fused flight's ({@code ProjectileFlight.stepFused}'s FLY_ON arm): each tick
 * {@code position += velocity}, then {@code velocity.y -= gravity}; no drag. This test re-implements that step in
 * {@link #land} rather than calling {@link PolygonSpread}, so the class is checked against the flight and not against
 * itself.
 *
 * <p><b>HOW A LANDING POINT IS TAKEN, AND THE TOLERANCE.</b> A chunk lands BETWEEN ticks: on the first step whose end is
 * below feet height. The landing point is where that step's straight segment crosses the plane at feet height, by linear
 * interpolation along the segment: the point the flight's own segment trace ({@code CombatWorld.castRay} from the step's
 * start to its end) meets a floor's top face at. Within one step the motion is a straight segment, so this is exact, not an
 * approximation. Every chunk of a throw shares the straight chunk's vertical velocity, so all cross on the same step at the
 * same fraction; their horizontal motion is constant. The geometry is therefore exact up to floating-point rounding, and
 * the tolerance is {@value #EPS} blocks: rounding at the throw's sizes is around 1e-15, so 1e-9 is a million times wider
 * than the rounding and a million times narrower than anything a player could see.
 */
class PolygonSpreadTest {

    static final double EPS = 1e-9;
    static final double SPEED = 0.7;      // blast_fungus.yml's
    static final double GRAVITY = 0.04;   // blast_fungus.yml's
    static final double RADIUS = 2.5;     // blast_fungus.yml's spread radius (SEAT PLACEHOLDER 2026-12-22)
    static final double EYE = 1.62;       // a standing player's eye above his feet
    static final Vec3 FEET = new Vec3(10, 64, -3);
    static final Vec3 ORIGIN = FEET.add(new Vec3(0, EYE, 0));

    /** Where a body thrown from {@code origin} at {@code velocity} crosses {@code feetY}, and on which step: the flight's step. */
    record Landing(Vec3 at, int step) {}

    static Landing land(Vec3 origin, Vec3 velocity, double feetY) {
        Vec3 p = origin, v = velocity;
        for (int n = 1; n <= 100_000; n++) {
            Vec3 next = p.add(v);
            if (next.y() < feetY) {
                double f = (p.y() - feetY) / (p.y() - next.y());
                return new Landing(p.add(next.subtract(p).scale(f)), n);
            }
            p = next;
            v = v.add(new Vec3(0, -GRAVITY, 0));
        }
        throw new AssertionError("never came down");
    }

    /** His look at {@code yaw} (the project's convention: forward (-sin, 0, cos)) and {@code pitch} up, and his right. */
    static Vec3 look(double yawDeg, double pitchUpDeg) {
        double y = Math.toRadians(yawDeg), p = Math.toRadians(pitchUpDeg);
        return new Vec3(-Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    static Vec3 rightOf(double yawDeg) {
        double y = Math.toRadians(yawDeg);
        return new Vec3(-Math.cos(y), 0, -Math.sin(y));
    }

    static final double[] PITCHES = {0, 30, -30};
    static final double[] YAWS = {0, 37, 210};

    @Test
    void everyCountAtEveryPitch_landsOnARegularPolygonAboutTheStraightChunksLanding() {
        int cases = 0;
        for (int n = 3; n <= 6; n++) {
            for (double pitch : PITCHES) {
                for (double yaw : YAWS) {
                    Vec3 dir = look(yaw, pitch);
                    Vec3 right = rightOf(yaw);
                    String at = "n " + n + " pitch " + pitch + " yaw " + yaw;
                    PolygonSpread.Throw t = PolygonSpread.plan(ORIGIN, FEET.y(), dir, right, SPEED, GRAVITY, n, RADIUS);

                    // THE CENTRE is the straight chunk's own landing, by the flight's step.
                    Landing straight = land(ORIGIN, dir.scale(SPEED), FEET.y());
                    assertEquals(0, straight.at().subtract(t.centre()).length(), EPS, at + ": the centre is the straight chunk's landing");
                    assertEquals(FEET.y(), t.centre().y(), EPS, at + ": at the height of his feet");

                    assertEquals(n, t.velocities().size(), at + ": one chunk a corner, none down the middle");
                    List<Landing> landed = new ArrayList<>();
                    for (Vec3 v : t.velocities()) landed.add(land(ORIGIN, v, FEET.y()));
                    for (int i = 0; i < n; i++) {
                        assertEquals(0, landed.get(i).at().subtract(t.corners().get(i)).length(), EPS,
                                at + ": chunk " + i + " lands on its corner");
                        assertEquals(straight.step(), landed.get(i).step(), at + ": chunk " + i + " lands on the straight chunk's tick");
                        assertEquals(RADIUS, landed.get(i).at().subtract(straight.at()).length(), EPS,
                                at + ": chunk " + i + " is the radius from the centre");
                        assertEquals(0, landed.get(i).at().subtract(straight.at()).y(), EPS, at + ": flat on the ground");
                        Vec3 nb = landed.get((i + 1) % n).at();
                        double side = landed.get(i).at().subtract(nb).length();
                        double side0 = landed.get(0).at().subtract(landed.get(1).at()).length();
                        assertEquals(side0, side, EPS, at + ": side " + i + " equals side 0 (regular)");
                    }
                    // Regular, not merely equal-sided on a circle: the side is the chord of 360/n at the radius.
                    double chord = 2 * RADIUS * Math.sin(Math.PI / n);
                    assertEquals(chord, landed.get(0).at().subtract(landed.get(1).at()).length(), EPS, at + ": the chord");

                    // ONE CORNER DIRECTLY AWAY FROM HIM along his heading, beyond the centre.
                    Vec3 heading = ClusterSplit.heading(dir, right);
                    Vec3 tip = straight.at().add(heading.scale(RADIUS));
                    assertEquals(0, landed.get(0).at().subtract(tip).length(), EPS, at + ": corner 0 is on his heading");
                    Vec3 flatFromFeet = new Vec3(landed.get(0).at().x() - FEET.x(), 0, landed.get(0).at().z() - FEET.z());
                    Vec3 flatCentre = new Vec3(straight.at().x() - FEET.x(), 0, straight.at().z() - FEET.z());
                    assertTrue(flatFromFeet.dot(heading) > flatCentre.dot(heading), at + ": beyond the centre");
                    cases++;
                }
            }
        }
        assertEquals(4 * 3 * 3, cases, "the whole grid ran");
    }

    /** Straight up and straight down have no horizontal aim: the heading comes from his right, as ClusterSplit's does. */
    @Test
    void atThePolesTheHeadingIsHisForwardFromHisRight() {
        for (double pitch : new double[]{90, -90}) {
            Vec3 dir = new Vec3(0, Math.signum(pitch), 0);
            PolygonSpread.Throw t = PolygonSpread.plan(ORIGIN, FEET.y(), dir, rightOf(0), SPEED, GRAVITY, 4, RADIUS);
            Landing c0 = land(ORIGIN, t.velocities().getFirst(), FEET.y());
            Vec3 forward = ClusterSplit.heading(dir, rightOf(0));
            assertEquals(0, c0.at().subtract(t.centre().add(forward.scale(RADIUS))).length(), EPS, "pitch " + pitch);
            assertEquals(0, new Vec3(t.centre().x() - FEET.x(), 0, t.centre().z() - FEET.z()).length(), EPS,
                    "pitch " + pitch + ": the straight chunk comes down where he stands");
        }
    }

    /** The landing ticks are the flight's step, the crossing at the step's fraction: stepped here, never a closed form. */
    @Test
    void landingTicksIsTheFlightsOwnCrossing() {
        for (double pitch : PITCHES) {
            Vec3 v = look(0, pitch).scale(SPEED);
            Landing l = land(ORIGIN, v, FEET.y());
            double t = PolygonSpread.landingTicks(EYE, v.y(), GRAVITY);
            assertEquals(l.step(), (int) Math.ceil(t), "pitch " + pitch + ": crosses on the same step");
            assertEquals(0, ORIGIN.add(new Vec3(v.x() * t, 0, v.z() * t)).subtract(new Vec3(l.at().x(), ORIGIN.y(), l.at().z())).length(),
                    EPS, "pitch " + pitch + ": the horizontal reach at that time is the landing");
        }
    }

    @Test
    void refusesWhatHasNoLandingOrNoPolygon() {
        assertThrows(IllegalArgumentException.class, () -> PolygonSpread.landingTicks(EYE, 0.3, 0.0), "no gravity: never comes down");
        assertThrows(IllegalArgumentException.class,
                () -> PolygonSpread.plan(ORIGIN, FEET.y(), look(0, 0), rightOf(0), SPEED, GRAVITY, 2, RADIUS), "two is no polygon");
        assertThrows(IllegalArgumentException.class,
                () -> PolygonSpread.plan(ORIGIN, FEET.y(), look(0, 0), rightOf(0), SPEED, GRAVITY, 3, 0), "no radius");
    }

    /** THE EXECUTED GRID, printed for the record (the PR body quotes it): yaw 0, every count, every pitch. */
    @Test
    void printTheGrid() {
        for (int n = 3; n <= 6; n++) {
            for (double pitch : PITCHES) {
                Vec3 dir = look(0, pitch);
                PolygonSpread.Throw t = PolygonSpread.plan(ORIGIN, FEET.y(), dir, rightOf(0), SPEED, GRAVITY, n, RADIUS);
                Landing straight = land(ORIGIN, dir.scale(SPEED), FEET.y());
                StringBuilder row = new StringBuilder("GRID n=" + n + " pitch=" + pitch + " ticks=" + t.ticks()
                        + " step=" + straight.step() + " centre=(" + fmt(t.centre().x() - FEET.x()) + ","
                        + fmt(t.centre().z() - FEET.z()) + ")");
                double maxSpeed = 0, maxDev = 0;
                for (int i = 0; i < n; i++) {
                    Landing l = land(ORIGIN, t.velocities().get(i), FEET.y());
                    maxDev = Math.max(maxDev, l.at().subtract(t.corners().get(i)).length());
                    maxSpeed = Math.max(maxSpeed, t.velocities().get(i).length());
                    row.append(" c").append(i).append("=(").append(fmt(l.at().x() - FEET.x())).append(',')
                            .append(fmt(l.at().z() - FEET.z())).append(')');
                }
                row.append(" maxLaunchSpeed=").append(fmt(maxSpeed)).append(" maxDeviation=").append(maxDev);
                System.out.println(row);
            }
        }
        // The fastest launch over every pitch from -90 to 90 in 1-degree steps, at six (the most corners): the speed check.
        double fastest = 0, at = 0, nearest = Double.MAX_VALUE, nearestAt = 0;
        for (int p = -90; p <= 90; p++) {
            Vec3 dir = p == 90 || p == -90 ? new Vec3(0, Math.signum(p), 0) : look(0, p);
            PolygonSpread.Throw t = PolygonSpread.plan(ORIGIN, FEET.y(), dir, rightOf(0), SPEED, GRAVITY, 6, RADIUS);
            for (int i = 0; i < 6; i++) {
                double s = t.velocities().get(i).length();
                if (s > fastest) { fastest = s; at = p; }
                double ahead = t.corners().get(i).z() - FEET.z();   // yaw 0 faces +z
                if (ahead < nearest) { nearest = ahead; nearestAt = p; }
            }
        }
        System.out.println("GRID SWEEP fastestLaunch=" + fmt(fastest) + " atPitch=" + at + " nearestCornerAhead="
                + fmt(nearest) + " atPitch=" + nearestAt);
    }

    private static String fmt(double d) {
        return String.format(java.util.Locale.ROOT, "%.4f", d);
    }
}
