package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * WHERE A POLYGON SPREAD'S BODIES ARE THROWN (the seat's brief of 2026-12-22, G3, the Blast Fungus; Ben: "I want them to
 * land in a triangle/square/pentagon/hexagon in front of the player"). Pure geometry: no world, no clock.
 * {@code CastExecutor} asks it once a press.
 *
 * <ul>
 *   <li><b>The centre</b> is where ONE body thrown straight down his aim, at the cast's speed, would come down to the
 *       height of his FEET: found by stepping the fused flight's own arc ({@code ProjectileFlight.stepFused}: each tick
 *       {@code position += velocity}, then {@code velocity.y -= gravity}; no drag), the crossing taken at the fraction of
 *       the step where its segment meets that height, as {@link ClusterSplit#outwardSpeed} takes its own. Never a closed
 *       form the flight does not follow.</li>
 *   <li><b>The corners</b> are {@code count} points {@code radius} out from the centre, flat, the first directly AWAY from
 *       him along his heading and the rest {@code 360 / count} degrees apart: {@link ClusterSplit#heading} and
 *       {@link ClusterSplit#directions}, the Cluster Bombs' own triangle, so there is one corner geometry, not two.</li>
 *   <li><b>Each body's throw</b> keeps the straight body's VERTICAL velocity, so every body rises and falls exactly as the
 *       straight one would and all reach his feet' height on the same tick at the same fraction of it; its HORIZONTAL
 *       velocity is the constant that carries it from the throw's start to its corner in that time. On level ground at
 *       his feet' height each comes down on its corner, all at once. No body flies down the middle.</li>
 * </ul>
 *
 * <p><b>WHAT IT DOES NOT PROMISE (accepted, the seat's G3):</b> on ground higher or lower than his feet, or when a body
 * meets a wall or a mob first, it rests or goes off where it meets it, as every fused chunk does. When the aim is so high
 * that the fuse ends first, the bodies go off in the air, in formation.
 */
public final class PolygonSpread {

    private PolygonSpread() {}

    /** A throw: the centre, the corners in order (the first on his heading), and the launch velocity of each. */
    public record Throw(Vec3 centre, List<Vec3> corners, List<Vec3> velocities, double ticks) {
        public Throw {
            corners = List.copyOf(corners);
            velocities = List.copyOf(velocities);
        }
    }

    /** The bound on the stepped arc: far past any fuse. A flight with gravity above 0 comes down long before it. */
    static final int MAX_STEPS = 100_000;

    /**
     * THE FLOOR ON THE LANDING TIME, in ticks (CC'S CALL 2026-12-22). Only a throw that STARTS at or below his feet' height
     * and goes down can cross at once (time 0, which no horizontal speed reaches); the eye is always above the feet, so no
     * press reaches it. It keeps the division below finite rather than throwing mid-cast.
     */
    static final double MIN_TICKS = 1.0;

    /**
     * The flight's time, in ticks counted from the throw, to come down {@code drop} blocks below its start (crossing that
     * height on the way down), thrown with vertical velocity {@code vy} under {@code gravity}. The step whose END first falls
     * below the height is the crossing step; the time is that step's start plus the fraction of it at which its segment
     * meets the height.
     */
    public static double landingTicks(double drop, double vy, double gravity) {
        if (!(gravity > 0)) {
            throw new IllegalArgumentException("a polygon spread needs gravity above 0 to come down, was " + gravity);
        }
        double h = drop, v = vy;   // height above the landing plane, and this step's vertical displacement
        for (int n = 1; n <= MAX_STEPS; n++) {
            double next = h + v;
            if (next < 0) {
                double t = (n - 1) + h / (h - next);
                return Math.max(MIN_TICKS, t);
            }
            h = next;
            v -= gravity;
        }
        throw new IllegalStateException("a body thrown with vy " + vy + " under gravity " + gravity + " never came down");
    }

    /**
     * Plan one press's throw.
     *
     * @param origin    where every body leaves (the aim's origin: his eye)
     * @param feetY     the height of his feet: the plane the pattern lies on
     * @param direction the aim (normalised by {@code Aim})
     * @param right     his right, for the heading at the poles ({@link ClusterSplit#heading})
     * @param speed     the cast's speed: the straight body's launch is {@code direction x speed}, as {@code launchOne}'s
     * @param gravity   the cast's gravity, above 0
     * @param count     how many corners, 3 or more
     * @param radius    the corners' distance from the centre, above 0
     */
    public static Throw plan(Vec3 origin, double feetY, Vec3 direction, Vec3 right, double speed, double gravity, int count,
                             double radius) {
        if (count < 3) throw new IllegalArgumentException("a polygon has 3 corners or more, was " + count);
        if (!(radius > 0) || Double.isInfinite(radius)) {
            throw new IllegalArgumentException("a polygon's radius is a finite number of blocks above 0, was " + radius);
        }
        Vec3 straight = direction.scale(speed);
        double t = landingTicks(origin.y() - feetY, straight.y(), gravity);
        Vec3 centre = new Vec3(origin.x() + straight.x() * t, feetY, origin.z() + straight.z() * t);
        Vec3 heading = ClusterSplit.heading(direction, right);
        List<Vec3> corners = new ArrayList<>(count);
        List<Vec3> velocities = new ArrayList<>(count);
        for (Vec3 d : ClusterSplit.directions(heading, count)) {
            Vec3 corner = centre.add(d.scale(radius));
            corners.add(corner);
            velocities.add(new Vec3((corner.x() - origin.x()) / t, straight.y(), (corner.z() - origin.z()) / t));
        }
        return new Throw(centre, corners, velocities, t);
    }
}
