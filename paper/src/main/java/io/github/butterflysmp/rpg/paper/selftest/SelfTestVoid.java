package io.github.butterflysmp.rpg.paper.selftest;

import java.util.List;
import java.util.Optional;

/**
 * PREFLIGHT_VOID (the tomes' gate, 2026-12-01; the seat's landing rule for a blink at range up to 28): what lies OUTSIDE
 * the pad, measured before any row. A blink lands only where {@code Blinks.search} finds a SOLID floor under two clear body
 * cells, in a LOADED chunk. At range 28 its disc reaches far past the pad's rim (the rim is 4 high, and the search needs no
 * line of sight), so the gate proves at run time that no column outside the pad's footprint holds a solid block at any
 * height a landing's floor could take: then no spot there can be chosen, whatever the world is. Pure: the driver reads
 * each column's loaded state and each block's solidity and hands them here; this counts, decides and words it.
 *
 * <p>The box is in whole blocks from the player's own block (his FEET block), along the world's axes, as PREFLIGHT's. The
 * pad's footprint is its interior and its one-block rim ({@link SelfTestPadShape}): those columns are the pad step's and
 * the PREFLIGHT's, and are never read here.
 */
final class SelfTestVoid {

    private SelfTestVoid() {}

    /** East from, south from, east to, south to (within 64), and the heights read, dy from and to (within 8 of his feet). */
    record Box(int x1, int z1, int x2, int z2, int dy1, int dy2) {
        String label() {
            return "box=" + x1 + ".." + x2 + " east " + z1 + ".." + z2 + " south dy=" + dy1 + ".." + dy2;
        }
    }

    static Optional<Box> parse(String arg) {
        String[] f = arg.trim().split("\\s+");
        if (f.length != 6) return Optional.empty();
        int[] v = new int[6];
        for (int i = 0; i < 6; i++) {
            if (!f[i].matches("-?\\d{1,2}")) return Optional.empty();
            v[i] = Integer.parseInt(f[i]);
            if (Math.abs(v[i]) > (i < 4 ? SelfTestPreflight.MAX : 8)) return Optional.empty();
        }
        if (v[0] > v[2] || v[1] > v[3] || v[4] > v[5]) return Optional.empty();
        return Optional.of(new Box(v[0], v[1], v[2], v[3], v[4], v[5]));
    }

    /** Is this column, from the stand, outside the pad's footprint (interior and rim)? Only those are read. */
    static boolean outsideFootprint(int dx, int dz) {
        return dx < SelfTestPadShape.X1 - 1 || dx > SelfTestPadShape.X2 + 1
                || dz < SelfTestPadShape.Z1 - 1 || dz > SelfTestPadShape.Z2 + 1;
    }

    /** The measure of one box. */
    static final class Tally {
        private final Box box;
        private int outside;
        private int unloaded;
        private int read;
        private int solid;
        private String first;

        Tally(Box box) {
            this.box = box;
        }

        /** One column outside the footprint: loaded or not. An unloaded one is never read. */
        void column(boolean loaded) {
            outside++;
            if (!loaded) unloaded++;
        }

        /** One block read in a loaded outside column. */
        void block(int dx, int dz, int dy, boolean isSolid, String material) {
            read++;
            if (!isSolid) return;
            if (solid++ == 0) first = material + " at " + dx + " " + dy + " " + dz;
        }

        boolean ok() {
            return solid == 0;
        }

        String logLine() {
            String head = "PREFLIGHT void " + (ok() ? "ok" : "fail") + " " + box.label() + " outside=" + outside
                    + " unloaded=" + unloaded + " read=" + read + " solid=" + solid;
            return ok() ? head : head + " first=" + first;
        }

        /** What he is told on a fail: two lines, as PREFLIGHT's. Nothing on a pass. */
        List<String> tell() {
            if (ok()) return List.of();
            return List.of("The selftest cannot start here: " + solid + " solid block" + (solid == 1 ? "" : "s")
                            + " lie beside the pad where a blink could land (" + first + ").",
                    "The pad sits at a fixed place east of the world spawn: report this line, moving will not help.");
        }
    }
}
