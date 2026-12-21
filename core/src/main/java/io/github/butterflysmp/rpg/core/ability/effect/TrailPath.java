package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * THE PATH A TRAIL COVERS, AS THE CASTER ACTUALLY TRAVELS IT (Update 6, 2026-12-20; the seat's A3 (1): "start to where it
 * ended, shorter when a wall stopped it"). Pure: the effect feeds it the caster's feet once a tick, read on his own
 * thread, and it answers with the marks to lay.
 *
 * <p>A dash is an impulse, and where it ends is physics, which only the caster's own later positions show. So the path
 * is FOLLOWED rather than predicted:
 * <ul>
 *   <li>a mark at the origin, at once ({@link #start});</li>
 *   <li>the path is not under way until a step moves {@link #MOVING_PER_TICK} or more: a player's movement reaches the
 *       server a tick or two after the impulse, so the first steps may show none;</li>
 *   <li>once under way, a mark at every {@link #POINT_SPACING} block of the walked path, every one of them carrying the
 *       look; a mark burns when it is {@code width} along from the last burning one (so burning marks are {@code width}
 *       apart, and each covers {@code width / 2} either side);</li>
 *   <li>it ENDS at {@link #SLOW_STEPS_TO_END} steps in a row below {@link #MOVING_PER_TICK} (the dash is spent, or a
 *       wall stopped it), or at {@link #MAX_FOLLOW_TICKS} whatever happens; the end point burns too when it lies more
 *       than {@code width / 2} past the last burning mark, so the whole path is covered.</li>
 * </ul>
 *
 * <p>CC'S CALL, 2026-12-20: the three constants below. {@code 0.6} blocks a tick is above a sprint (about 0.28) and a
 * sprint-jump, so walking on after the dash does not stretch the trail; two slow steps, not one, so one tick in which no
 * movement packet arrived does not end it mid-dash; 30 ticks bounds it on ice.
 *
 * <p>THE SPEED TEST IS TICK TO TICK (the seat's S-A2, 2026-12-20): a step is this tick's feet against the PREVIOUS tick's
 * feet, never against where the path last laid a mark. Until 2026-12-20 it measured from the origin while the path was
 * not under way, so a caster whose dash was blocked and who then sprinted away (0.28 a tick) was 0.6 from the origin by
 * the third tick and the trail followed his walk. Marks are still laid FROM where the path last laid one, so a dash
 * that starts moving late still has its marks from the origin on.
 *
 * <p>TWO MECHANISM BOUNDS (the seat's S-A1, 2026-12-20; the seat's, not Ben's, and not numbers a player feels on a
 * dash): {@link #MAX_STEP} and {@link #MAX_LENGTH}. A teleport inside the follow window (an ender pearl, a chorus
 * fruit, the Blink Tome, {@code /tp}) would otherwise lay a mark a block along the jump, each one a task that loads
 * the chunk under it.
 *
 * <p>Not thread-safe: one instance belongs to one trail, stepped only from the caster's own thread.
 */
public final class TrailPath {

    /** A point of the path: where it lies, and whether it burns (deals the trail's effects) or only carries the look. */
    public record Mark(Vec3 at, boolean burns) {}

    /** A step at least this long (blocks) is the dash under way. */
    public static final double MOVING_PER_TICK = 0.6;

    /** This many slow steps in a row end the path. */
    public static final int SLOW_STEPS_TO_END = 2;

    /** The path ends this many steps after it began, whatever the caster does. */
    public static final int MAX_FOLLOW_TICKS = 30;

    /** One mark per block of the path (the seat's A1: "one point per block of the trail"). */
    public static final double POINT_SPACING = 1.0;

    /**
     * A MECHANISM BOUND (the seat's S-A1, 2026-12-20): a step longer than this (blocks, one tick) is a teleport, not the
     * dash. It ENDS the path and lays NOTHING along that step, not even an end mark at its far side. The dash moves 2.3 a
     * tick and a fall tops out under 4, so no dash reaches it.
     */
    public static final double MAX_STEP = 8.0;

    /**
     * A MECHANISM BOUND (the seat's S-A1, 2026-12-20): the path ends when it has walked this far in all (blocks), with
     * its end mark as at any end. The dash is 12.
     */
    public static final double MAX_LENGTH = 32.0;

    private static final double EPS = 1e-9;

    private final double burnSpacing;
    private Vec3 last;
    private Vec3 previousFeet;
    private double walked;
    private double nextPoint = POINT_SPACING;
    private double lastBurn;
    private boolean underWay;
    private boolean done;
    private int steps;
    private int slowSteps;

    /** @param width the trail's width: burning marks lie this far apart, each covering half of it either side */
    public TrailPath(Vec3 origin, double width) {
        if (!(width > 0)) throw new IllegalArgumentException("trail width must be > 0, got " + width);
        this.burnSpacing = width;
        this.last = origin;
        this.previousFeet = origin;
    }

    /** The first mark: the origin, burning. */
    public List<Mark> start() {
        return List.of(new Mark(last, true));
    }

    /** The caster's feet this tick; the marks it adds. Empty once {@link #done}. */
    public List<Mark> step(Vec3 feet) {
        if (done) return List.of();
        steps++;
        List<Mark> out = new ArrayList<>();
        // S-A2: tick to tick, always.
        double moved = Math.sqrt(previousFeet.distanceSquared(feet));
        previousFeet = feet;
        if (moved > MAX_STEP) {
            // S-A1: a teleport. The path ends where it was; nothing is laid along the jump or at its far side.
            end(out);
            return out;
        }
        if (moved >= MOVING_PER_TICK) {
            underWay = true;
            slowSteps = 0;
            walk(feet, out);
        } else if (underWay) {
            slowSteps++;
            walk(feet, out);
            if (slowSteps >= SLOW_STEPS_TO_END) end(out);
        }
        // Not under way yet: drift below the threshold is not the dash, and the origin stays the path's start.
        if (!done && steps >= MAX_FOLLOW_TICKS) end(out);
        return out;
    }

    /** True once the path has ended: nothing more will be laid. */
    public boolean done() {
        return done;
    }

    /** The length of path walked so far, in blocks. */
    public double walked() {
        return walked;
    }

    private void walk(Vec3 to, List<Mark> out) {
        Vec3 from = last;
        double length = Math.sqrt(from.distanceSquared(to));
        // S-A1: no further than MAX_LENGTH in all; the path ends there.
        boolean capped = walked + length > MAX_LENGTH;
        if (capped) {
            double keep = Math.max(0, MAX_LENGTH - walked);
            to = from.add(to.subtract(from).scale(keep / length));
            length = keep;
        }
        if (length > 0) {
            while (nextPoint <= walked + length + EPS) {
                double along = (nextPoint - walked) / length;
                boolean burns = nextPoint - lastBurn >= burnSpacing - EPS;
                if (burns) lastBurn = nextPoint;
                out.add(new Mark(from.add(to.subtract(from).scale(along)), burns));
                nextPoint += POINT_SPACING;
            }
            walked += length;
        }
        last = to;
        if (capped) end(out);
    }

    private void end(List<Mark> out) {
        if (done) return;   // the length cap may already have ended it inside this step
        done = true;
        if (walked - lastBurn > burnSpacing / 2 + EPS) out.add(new Mark(last, true));
    }
}
