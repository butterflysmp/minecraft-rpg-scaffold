package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3 (the seat's brief W3, 2026-12-18, B2): the candidate points for one order, the floor and the distance
 * from every participant. Offsets are chosen so each fraction lands on a distinct column, and the fixtures' values
 * differ, so a row cannot pass on a coincidence.
 */
class WaveGroundTest {

    private static final double MIN = WaveGround.MIN_PLAYER_DISTANCE_BLOCKS;

    @Test
    void theCandidatesAreTheOffsetThenThreeQuartersAHalfAndAQuarterOfIt() {
        double[][] c = WaveGround.candidates(32.0, -16.0);
        assertEquals(4, c.length);
        assertArrayEquals(new double[] {32.0, -16.0, 1.0}, c[0], 0.0);
        assertArrayEquals(new double[] {24.0, -12.0, 0.75}, c[1], 0.0);
        assertArrayEquals(new double[] {16.0, -8.0, 0.5}, c[2], 0.0);
        assertArrayEquals(new double[] {8.0, -4.0, 0.25}, c[3], 0.0);
    }

    @Test
    void theOffsetItselfIsTakenWhenItHasFloorAndNobodyIsNear() {
        WaveGround.Pick p = WaveGround.find(32.0, 0.0, List.of(), MIN, (x, z) -> OptionalInt.of(64));
        assertTrue(p.found());
        assertEquals(32.0, p.dxBlocks(), 0.0);
        assertEquals(64, p.floorY());
        assertEquals(1.0, p.fraction(), 0.0);
        assertEquals(1, p.tried());
    }

    @Test
    void aColumnWithNoFloorIsSkippedForTheNextFractionInTheSameDirection() {
        List<double[]> asked = new ArrayList<>();
        WaveGround.Pick p = WaveGround.find(40.0, 0.0, List.of(), MIN, (x, z) -> {
            asked.add(new double[] {x, z});
            return x > 25.0 ? OptionalInt.empty() : OptionalInt.of(70); // off the disc beyond 25
        });
        assertTrue(p.found());
        assertEquals(20.0, p.dxBlocks(), 0.0, "the half: 30 (three quarters) is still off the disc");
        assertEquals(0.5, p.fraction(), 0.0);
        assertEquals(70, p.floorY());
        assertEquals(3, p.tried());
        assertEquals(2, p.noFloor());
        assertEquals(0, p.nearPlayer());
        assertEquals(3, asked.size(), "asked in order, and no further");
    }

    @Test
    void noFloorAnywhereGivesUpAfterTheQuarter() {
        WaveGround.Pick p = WaveGround.find(12.0, 5.0, List.of(), MIN, (x, z) -> OptionalInt.empty());
        assertFalse(p.found());
        assertEquals(4, p.tried());
        assertEquals(4, p.noFloor());
    }

    /** "Nothing spawns on a player": a candidate closer than 8.0 to anyone is skipped before its floor is asked. */
    @Test
    void aCandidateCloserThanTheMinimumToAParticipantIsSkipped() {
        List<double[]> asked = new ArrayList<>();
        // A player standing at (30, 0): the whole offset (32) is 2 away, three quarters (24) is 6 away, the half (16) 14.
        WaveGround.Pick p = WaveGround.find(32.0, 0.0, List.<double[]>of(new double[] {30.0, 0.0}), MIN, (x, z) -> {
            asked.add(new double[] {x, z});
            return OptionalInt.of(64);
        });
        assertTrue(p.found());
        assertEquals(16.0, p.dxBlocks(), 0.0);
        assertEquals(2, p.nearPlayer());
        assertEquals(0, p.noFloor());
        assertEquals(1, asked.size(), "the floor is asked only of the candidate far enough away");
    }

    /** The edge: exactly 8.0 away is allowed (strictly closer is skipped), and the distance is horizontal. */
    @Test
    void exactlyTheMinimumAwayIsAllowed() {
        WaveGround.Pick at = WaveGround.find(8.0, 0.0, List.<double[]>of(new double[] {0.0, 0.0}), MIN,
                (x, z) -> OptionalInt.of(64));
        assertTrue(at.found());
        assertEquals(1.0, at.fraction(), 0.0);
        WaveGround.Pick inside = WaveGround.find(7.999, 0.0, List.<double[]>of(new double[] {0.0, 0.0}), MIN,
                (x, z) -> OptionalInt.of(64));
        assertFalse(inside.found(), "7.999 and every shorter fraction are inside 8");
        assertEquals(4, inside.nearPlayer());
    }

    @Test
    void theMinimumIsTheSeatsEight() {
        assertEquals(8.0, WaveGround.MIN_PLAYER_DISTANCE_BLOCKS, 0.0);
    }
}
