package io.github.butterflysmp.rpg.core.fight;

import java.util.List;
import java.util.OptionalInt;

/**
 * F10 PART 3: WHERE A WAVE BODY STANDS (the seat's brief W3, 2026-12-18, B2). The director hands out an offset from the
 * arena's centre; this walks the candidates in one direction and takes the first that is fit. Pure: the paper side
 * supplies the floor (the site's own finder, {@code FightSite.mageFloorAt}) and the participants' positions.
 *
 * <p>The candidates, in order: the offset itself, then the same direction at three quarters, a half and a quarter of
 * its distance ({@link #FRACTIONS}). A candidate is SKIPPED when it is closer than {@code minPlayerBlocks}
 * (horizontally) to any participant, or when its column has no floor. After the last, there is no ground.
 */
public final class WaveGround {

    private WaveGround() {}

    /** The brief's candidates: the whole distance, then three quarters, a half, a quarter. SEAT's, 2026-12-18. */
    static final double[] FRACTIONS = {1.0, 0.75, 0.5, 0.25};

    /**
     * SEAT PLACEHOLDER 2026-12-18 ("nothing spawns on a player"): no candidate closer than this to any participant,
     * horizontally, blocks. OPEN FOR BEN.
     */
    public static final double MIN_PLAYER_DISTANCE_BLOCKS = 8.0;

    /** The floor in a column at an offset from the centre: the floor block's y, or empty where nothing may stand. */
    @FunctionalInterface
    public interface Floor {
        OptionalInt at(double dxBlocks, double dzBlocks);
    }

    /**
     * What came of the walk.
     *
     * @param found      whether a candidate was fit
     * @param dxBlocks   the fit candidate's offset, x (0 when none)
     * @param dzBlocks   the fit candidate's offset, z (0 when none)
     * @param floorY     the floor block's y there; the body stands on {@code floorY + 1} (0 when none)
     * @param fraction   the fraction of the order's distance it stands at (0 when none)
     * @param tried      candidates looked at
     * @param noFloor    of those, how many had no floor
     * @param nearPlayer of those, how many were too near a participant
     */
    public record Pick(boolean found, double dxBlocks, double dzBlocks, int floorY, double fraction, int tried,
                       int noFloor, int nearPlayer) {}

    /** The candidates' offsets for one order, in the order they are tried: {dx, dz, fraction}. */
    public static double[][] candidates(double dxBlocks, double dzBlocks) {
        double[][] out = new double[FRACTIONS.length][];
        for (int i = 0; i < FRACTIONS.length; i++) {
            out[i] = new double[] {dxBlocks * FRACTIONS[i], dzBlocks * FRACTIONS[i], FRACTIONS[i]};
        }
        return out;
    }

    /**
     * Walks {@link #candidates} and returns the first fit one.
     *
     * @param players         each participant's feet as {dx, dz} from the centre
     * @param minPlayerBlocks a candidate closer than this to any of them is skipped
     * @param floor           the site's floor finder, asked only for a candidate that is far enough from everyone
     */
    public static Pick find(double dxBlocks, double dzBlocks, List<double[]> players, double minPlayerBlocks,
                            Floor floor) {
        int tried = 0;
        int noFloor = 0;
        int near = 0;
        for (double[] c : candidates(dxBlocks, dzBlocks)) {
            tried++;
            if (tooNear(c[0], c[1], players, minPlayerBlocks)) {
                near++;
                continue;
            }
            OptionalInt y = floor.at(c[0], c[1]);
            if (y.isEmpty()) {
                noFloor++;
                continue;
            }
            return new Pick(true, c[0], c[1], y.getAsInt(), c[2], tried, noFloor, near);
        }
        return new Pick(false, 0.0, 0.0, 0, 0.0, tried, noFloor, near);
    }

    private static boolean tooNear(double x, double z, List<double[]> players, double min) {
        for (double[] p : players) {
            if (Math.hypot(p[0] - x, p[1] - z) < min) return true;
        }
        return false;
    }
}
