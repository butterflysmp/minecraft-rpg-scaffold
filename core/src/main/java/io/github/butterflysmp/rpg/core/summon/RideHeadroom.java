package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.function.Predicate;

/**
 * THE FLOWN RIDE'S HEADROOM GUARD (the seat's brief "L", L1 to L6, 2026-12-17). The Blaze Lantern's blaze is half scale,
 * so it fits under a ceiling his head does not, and vanilla's suffocation test ({@code Entity.isInWall}, READ on the 26.3
 * jar) exempts a passenger nothing. This decides, each tick, which velocity the ride loop writes so that the move does not
 * carry his suffocation box into a suffocating block. Pure: the world read ("is this box blocked?") is paper's
 * ({@code SummonRides.blocked}); the box and the choice are here.
 *
 * <p>2026-12-19 (the seat's brief for the Blaze Lantern's polish, B1; Ben: "Increase the blaze Lanterns blaze size to
 * normal"): the blaze is FULL scale since, no longer half; "half scale" above is kept as the record of L. The guard is
 * unaffected, because its box is built from the RIDER's eye and width ({@code SummonRides.headroom}), never from the
 * body's scale.
 *
 * <p><b>L1: A FLOWN RIDE ONLY.</b> {@link #applies} is true only for a ride with a {@code fly} block. The wolf's ride is
 * never asked, so a ground mount under a low ceiling behaves as a vanilla horse does.
 *
 * <p><b>L3, THE BOX, AND WHERE IT DIFFERS FROM VANILLA'S (READ, {@code Entity.isInWall}, 26.3):</b> vanilla builds
 * {@code AABB.ofSize(getEyePosition(), w, 1.0E-6, w)} with {@code w = dimensions.width() * 0.8f} (a float product), so a
 * box centred on the eye, {@code w} wide in x and z and {@code 1.0E-6} tall. Ours keeps vanilla's x and z and vanilla's
 * floor ({@code eye.y - 0.5E-6}), and raises the top from {@code eye.y + 0.5E-6} to {@code eye.y + MARGIN}. Every point
 * of vanilla's box is inside ours, so whatever vanilla would call "in a wall" ours calls blocked: the difference is on
 * the safe side. (Paper's overlap test is also wider than vanilla's: Bukkit's {@code BoundingBox.overlaps} counts any
 * positive overlap, where Moonrise's {@code voxelShapeIntersect} needs more than {@code 1.0E-7} on each axis. Safe side
 * again.)
 */
public final class RideHeadroom {

    private RideHeadroom() {}

    /**
     * L3: how far above his eye the box reaches, in blocks. SEAT PLACEHOLDER 2026-12-17 (Ben has not been asked how the guard
     * should feel). It is headroom BEYOND the eye at the end of the move: the candidate's own rise is already in the box's
     * position, so the margin need not cover one tick's rise.
     */
    public static final double MARGIN = 0.1;

    /** L3, vanilla's: the box is 0.8 of his width wide (READ, {@code Entity.isInWall}: {@code width * 0.8f}, in float). */
    public static final float WIDTH_FRACTION = 0.8f;

    /** L3, vanilla's: the box's height in {@code isInWall} (READ, {@code ldc2_w 1.0E-6d}); ours keeps its floor, half below the eye. */
    public static final double VANILLA_HEIGHT = 1.0E-6;

    /** L1: the guard is asked only for a ride with a {@code fly} block. The wolf's ride is never guarded. */
    public static boolean applies(SummonDefinition.Ride ride) {
        return ride.fly().isPresent();
    }

    /**
     * L2: which candidate was written. GIVEN is {@code v} itself (nothing in the way); ESCAPE is {@code v} too, written because
     * his box was ALREADY blocked where he is (L4); the other five are the overrides, in amendment 1's order.
     */
    public enum Pick {
        GIVEN("given"),
        NO_RISE("no-rise"),
        /** Amendment 1, A1 (2026-12-17): neither rise nor sink, the steering kept. */
        LEVEL("level"),
        NO_STEER("no-steer"),
        NO_STEER_NO_RISE("no-steer-no-rise"),
        HOLD("hold"),
        ESCAPE("escape");

        private final String token;

        Pick(String token) {
            this.token = token;
        }

        public String token() {
            return token;
        }

        /** L6: true while the guard is CHANGING the written velocity (neither GIVEN nor ESCAPE). */
        public boolean overrides() {
            return this != GIVEN && this != ESCAPE;
        }
    }

    /** L2: the candidate taken and the velocity to write. */
    public record Choice(Pick pick, Vec3 velocity) { }

    /**
     * An axis-aligned box in world blocks (a {@code record}: Java writes the constructor and the getters from this list).
     * {@link #moved} shifts it, which paper uses to bring it into one block's own 0 to 1 frame, as vanilla's
     * {@code AABB.move(-x, -y, -z)} does before its shape test.
     */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        public Box moved(double dx, double dy, double dz) {
            return new Box(minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz);
        }

        /** The block cells the box can touch: {@code floor(min)} to {@code floor(max)} on each axis, as vanilla's loop. */
        public int cellMinX() { return (int) Math.floor(minX); }
        public int cellMinY() { return (int) Math.floor(minY); }
        public int cellMinZ() { return (int) Math.floor(minZ); }
        public int cellMaxX() { return (int) Math.floor(maxX); }
        public int cellMaxY() { return (int) Math.floor(maxY); }
        public int cellMaxZ() { return (int) Math.floor(maxZ); }
    }

    /**
     * L3: his suffocation box if his eye moved by {@code offset}: centred on {@code eye + offset} in x and z, 0.8 of
     * {@code width} wide (vanilla's float product), from vanilla's floor ({@code VANILLA_HEIGHT / 2} below the eye) to
     * {@link #MARGIN} above it.
     */
    public static Box box(Vec3 eye, double width, Vec3 offset) {
        double half = (double) ((float) width * WIDTH_FRACTION) / 2.0;
        double x = eye.x() + offset.x();
        double y = eye.y() + offset.y();
        double z = eye.z() + offset.z();
        return new Box(x - half, y - VANILLA_HEIGHT / 2.0, z - half, x + half, y + MARGIN, z + half);
    }

    /** A2: every component is a number and not infinite. */
    public static boolean finite(Vec3 v) {
        return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
    }

    /**
     * L2 (AS REVISED BY AMENDMENT 1, 2026-12-17) AND L4, THE CHOICE. {@code blockedAt} answers "would his box be blocked if
     * his eye moved by this offset?". The first candidate that is not blocked is written, in this order (SEAT PLACEHOLDER
     * 2026-12-17): {@code v}; no rise {@code (v.x, min(v.y, 0), v.z)}; LEVEL {@code (v.x, 0, v.z)}, neither rise nor sink;
     * no steering {@code (0, v.y, 0)}; no steering and no rise {@code (0, min(v.y, 0), 0)}; zero (hold). The short-circuits,
     * none of which changes the answer:
     * <ul>
     *   <li>A2: a {@code v} with a NaN or infinite component returns GIVEN and asks NOTHING (an infinite box would make the
     *       world read's cell loop run without end). No shipped content reaches it (READ: {@code ride.speed},
     *       {@code fly.rise} and {@code fly.sink} must be finite to load, and the server disconnects a client whose move
     *       packet carries a non-finite rotation); only {@code RideHeadroomTest} exercises this arm.</li>
     *   <li>{@code v} is asked FIRST: free, it is returned as the same object, so a ride in open air asks one box and writes
     *       exactly what it wrote before this guard.</li>
     *   <li>Blocked, the offset ZERO is asked next. Blocked too, he is already in a wall (L4): {@code v} is written as given
     *       (ESCAPE), so he can fly out. Free, zero is never asked again: a candidate equal to it is taken at once.</li>
     *   <li>A candidate equal to one already asked and blocked is not asked again.</li>
     * </ul>
     * At most four asks (EXECUTED, {@code RideHeadroomTest}): a rising {@code v}'s level is its no-rise and its last
     * override is zero; a sinking {@code v}'s no-rise is {@code v} and its last override is its no-steer.
     */
    public static Choice choose(Vec3 v, Predicate<Vec3> blockedAt) {
        if (!finite(v)) return new Choice(Pick.GIVEN, v);   // A2: never reaches the world read
        if (!blockedAt.test(v)) return new Choice(Pick.GIVEN, v);
        if (blockedAt.test(Vec3.ZERO)) return new Choice(Pick.ESCAPE, v);   // L4: already in a wall; never a trap
        java.util.List<Vec3> blocked = new java.util.ArrayList<>(java.util.List.of(v));
        Pick[] picks = {Pick.NO_RISE, Pick.LEVEL, Pick.NO_STEER, Pick.NO_STEER_NO_RISE};
        Vec3[] candidates = {
                new Vec3(v.x(), Math.min(v.y(), 0), v.z()),
                new Vec3(v.x(), 0, v.z()),
                new Vec3(0, v.y(), 0),
                new Vec3(0, Math.min(v.y(), 0), 0)};
        for (int i = 0; i < candidates.length; i++) {
            Vec3 c = candidates[i];
            if (c.equals(Vec3.ZERO)) return new Choice(picks[i], c);   // zero was asked, and is free
            if (blocked.contains(c)) continue;                          // asked, and blocked
            if (!blockedAt.test(c)) return new Choice(picks[i], c);
            blocked.add(c);
        }
        return new Choice(Pick.HOLD, Vec3.ZERO);
    }

    /** L6: what one tick's pick means for the trace, against the last tick's. */
    public enum Edge { NONE, START, STOP }

    /** L6: START when the guard begins overriding, STOP when it ends; NONE otherwise, so never one line a tick. */
    public static Edge edge(Pick before, Pick now) {
        if (!before.overrides() && now.overrides()) return Edge.START;
        if (before.overrides() && !now.overrides()) return Edge.STOP;
        return Edge.NONE;
    }
}
