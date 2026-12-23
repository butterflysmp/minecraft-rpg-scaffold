package io.github.butterflysmp.rpg.core.fight;

import java.util.Random;

/**
 * F6: {@code land random}, a point uniformly random over the DISC of the maximum landing distance about C. Uniform over
 * the area, not the radius: the radius is the maximum times the square root of a uniform number.
 *
 * <p>UPDATE 7 (2026-12-21, Ben: the Mage "spawned inside of where the dragon perches"; he chose "At least 16 blocks"):
 * {@link #pick(double, double, Random)} draws over the RING between a least and a greatest distance instead, still
 * uniform over the area, so no draw is thrown away for being too near C.
 */
public final class RandomLanding {

    private RandomLanding() {}

    /** An offset {@code {dx, dz}} from C, blocks, at most {@code maxDistanceBlocks} from it: the ring with no hole. */
    public static double[] pick(double maxDistanceBlocks, Random rng) {
        return pick(0.0, maxDistanceBlocks, rng);
    }

    /**
     * An offset {@code {dx, dz}} from C, blocks, at least {@code minDistanceBlocks} and at most
     * {@code maxDistanceBlocks} from it, uniform over the ring's AREA: the radius is
     * {@code sqrt(min^2 + u x (max^2 - min^2))} for a uniform u in [0, 1). A minimum of 0 is the disc, computed exactly
     * as it always was ({@code max x sqrt(u)}), so a seed gives the same numbers it gave before the ring existed. A
     * minimum EQUAL to the maximum is the circle of that radius; one past it, negative or not a number is refused.
     */
    public static double[] pick(double minDistanceBlocks, double maxDistanceBlocks, Random rng) {
        if (!(minDistanceBlocks >= 0.0) || !(minDistanceBlocks <= maxDistanceBlocks)) {
            throw new IllegalArgumentException("a landing ring needs 0 <= min <= max, got min " + minDistanceBlocks
                    + " and max " + maxDistanceBlocks);
        }
        double r = radius(minDistanceBlocks, maxDistanceBlocks, rng.nextDouble());
        double a = 2.0 * Math.PI * rng.nextDouble();
        return new double[] {r * Math.cos(a), r * Math.sin(a)};
    }

    /**
     * The drawn distance from C for a uniform u in [0, 1). It is the radius that keeps the band: the point
     * {@code (r cos a, r sin a)} built from it can read an ulp short of r (EXECUTED: 15.999999999999998 for r = 16 at
     * some angle), less than a millionth of a millionth of a block.
     */
    static double radius(double minDistanceBlocks, double maxDistanceBlocks, double u) {
        return minDistanceBlocks == 0.0
                ? maxDistanceBlocks * Math.sqrt(u)
                : Math.sqrt(minDistanceBlocks * minDistanceBlocks
                        + u * (maxDistanceBlocks * maxDistanceBlocks - minDistanceBlocks * minDistanceBlocks));
    }
}
