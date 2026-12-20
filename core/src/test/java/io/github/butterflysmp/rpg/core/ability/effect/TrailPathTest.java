package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Ember Step trail's PATH (Update 6, 2026-12-20; the seat's A3 (1)): the path the dash ACTUALLY travelled, one mark a
 * block, burning marks 2 apart (the trail is 2 wide), the end covered, and shorter when a wall stops the caster.
 */
class TrailPathTest {

    private static final double EPS = 1e-9;

    private static Vec3 x(double x) {
        return new Vec3(x, 64, 0);
    }

    /** Feed {@code steps} feet in order; every mark laid, the start's included. */
    private static List<TrailPath.Mark> follow(TrailPath path, Vec3... steps) {
        List<TrailPath.Mark> all = new ArrayList<>(path.start());
        for (Vec3 feet : steps) all.addAll(path.step(feet));
        return all;
    }

    @Test
    void aMarkEveryBlock_burningEveryTwo_theStartBurning() {
        TrailPath path = new TrailPath(x(0), 2.0);
        // A dash along +x: 2.3, 2.1, 1.9 blocks a tick, then two slow steps (spent).
        List<TrailPath.Mark> marks = follow(path, x(2.3), x(4.4), x(6.3), x(6.5), x(6.6));
        assertTrue(path.done());
        List<Double> at = marks.stream().map(m -> m.at().x()).toList();
        List<Boolean> burns = marks.stream().map(TrailPath.Mark::burns).toList();
        assertEquals(List.of(0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0), roundAll(at));
        assertEquals(List.of(true, false, true, false, true, false, true), burns,
                "burning marks at 0, 2, 4, 6; the end (6.6) is within 1 of the burning mark at 6, so no end mark is added");
    }

    /** THE END IS COVERED: an end more than width/2 past the last burning mark burns too. */
    @Test
    void anEndBeyondHalfTheWidthBurns() {
        TrailPath path = new TrailPath(x(0), 2.0);
        List<TrailPath.Mark> marks = follow(path, x(1.5), x(3.5), x(3.6), x(3.7));
        TrailPath.Mark last = marks.get(marks.size() - 1);
        assertEquals(3.7, last.at().x(), EPS);
        assertTrue(last.burns(), "3.7 is 1.7 past the burning mark at 2: it burns, so the whole path is covered");
    }

    /** A WALL: the caster stops at 3 and the trail stops with him (no mark past where he stood). */
    @Test
    void aWallStopsTheTrailWhereTheCasterStopped() {
        TrailPath path = new TrailPath(x(0), 2.0);
        List<TrailPath.Mark> marks = follow(path, x(2.3), x(3.0), x(3.0), x(3.0));
        assertTrue(path.done());
        assertEquals(3.0, path.walked(), EPS);
        assertTrue(marks.stream().allMatch(m -> m.at().x() <= 3.0 + EPS), "nothing past the wall");
    }

    /** LATENCY: a player's movement reaches the server late, so steps before the dash is under way lay nothing. */
    @Test
    void stepsBeforeTheDashIsUnderWayLayNothingAndDoNotEndIt() {
        TrailPath path = new TrailPath(x(0), 2.0);
        assertEquals(List.of(), path.step(x(0)));
        assertEquals(List.of(), path.step(x(0.1)));
        assertFalse(path.done(), "two still steps before the dash began do not end it");
        assertEquals(2, path.step(x(2.4)).size(), "under way: marks at 1 and 2 (burning); the next, 3, is not reached");
    }

    /** A dash that never gets under way ends at the cap with its start alone. */
    @Test
    void theCapEndsItWhateverHappens() {
        TrailPath path = new TrailPath(x(0), 2.0);
        for (int i = 0; i < TrailPath.MAX_FOLLOW_TICKS - 1; i++) path.step(x(0));
        assertFalse(path.done());
        path.step(x(0));
        assertTrue(path.done());
        assertEquals(List.of(), path.step(x(5)), "nothing after the end");
    }

    /** ONE quiet tick mid-dash (no movement packet) does not end it: it takes two. */
    @Test
    void oneQuietTickMidDashDoesNotEndIt() {
        TrailPath path = new TrailPath(x(0), 2.0);
        path.step(x(2.3));
        path.step(x(2.3));
        assertFalse(path.done());
        path.step(x(4.6));
        assertFalse(path.done());
    }

    private static List<Double> roundAll(List<Double> xs) {
        return xs.stream().map(v -> Math.round(v * 1e6) / 1e6).toList();
    }
}
