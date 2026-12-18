package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 1, THE WAVE TABLE (the seat's brief W1, 2026-12-18, M1): every refusal by its message, and THE EXACT "25%
 * LEFT" COMPARISON (Ben, 2026-11-19: "when the previous group is basically defeated, say 25% of them left, the next
 * group spawns"). Every number here not in Ben's words is a SEAT PLACEHOLDER of 2026-12-18.
 */
class WaveSettingsTest {

    private static WaveGroup group(String id, Object... mobAndCount) {
        List<WaveGroup.Member> members = new java.util.ArrayList<>();
        for (int i = 0; i < mobAndCount.length; i += 2) {
            members.add(new WaveGroup.Member((String) mobAndCount[i], (Integer) mobAndCount[i + 1]));
        }
        return new WaveGroup(id, members);
    }

    private static WaveSettings withGroups(List<WaveGroup> groups) {
        return new WaveSettings(groups, 0.25, 24, 40L, 40.0, "enderman");
    }

    private static String refusal(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    // --- the refusals, each by its message ------------------------------------------------------------------------

    @Test
    void aMemberCountBelowOneIsRefusedByName() {
        assertEquals("a wave member's count must be >= 1: 0 (mobId knell)",
                refusal(() -> new WaveGroup.Member("knell", 0)));
    }

    @Test
    void aBlankMemberMobIdIsRefusedByName() {
        assertEquals("a wave member's mobId must not be blank", refusal(() -> new WaveGroup.Member(" ", 2)));
        assertEquals("a wave member's mobId must not be blank", refusal(() -> new WaveGroup.Member(null, 2)));
    }

    @Test
    void aBlankGroupIdIsRefusedByName() {
        assertEquals("a wave group's id must not be blank", refusal(() -> group("", "knell", 1)));
    }

    @Test
    void aGroupWithNoMembersIsRefusedByName() {
        assertEquals("wave group 'empty' has no members", refusal(() -> group("empty")));
    }

    @Test
    void aTableWithNoGroupsIsRefusedByName() {
        assertEquals("groups must hold at least one wave group", refusal(() -> withGroups(List.of())));
    }

    @Test
    void duplicateGroupIdsAreRefusedByName() {
        assertEquals("groups: duplicate wave group id 'a'",
                refusal(() -> withGroups(List.of(group("a", "knell", 1), group("a", "phage", 1)))));
    }

    @Test
    void theFractionMustLieStrictlyBetweenZeroAndOne() {
        List<WaveGroup> g = List.of(group("a", "knell", 1));
        for (double bad : new double[] {0.0, 1.0, -0.25, 1.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertEquals("nextGroupAtFractionLeft must lie strictly between 0 and 1: " + bad,
                    refusal(() -> new WaveSettings(g, bad, 24, 40L, 40.0, "enderman")));
        }
    }

    @Test
    void theFractionMayHaveAtMostNineDecimalPlaces() {
        List<WaveGroup> g = List.of(group("a", "knell", 1));
        assertEquals("nextGroupAtFractionLeft must have at most 9 decimal places: 0.1234567891",
                refusal(() -> new WaveSettings(g, 0.1234567891, 24, 40L, 40.0, "enderman")));
        new WaveSettings(g, 0.123456789, 24, 40L, 40.0, "enderman"); // nine is accepted
    }

    @Test
    void maxAliveBelowOneIsRefusedByName() {
        assertEquals("maxAlive must be >= 1: 0",
                refusal(() -> new WaveSettings(List.of(group("a", "knell", 1)), 0.25, 0, 40L, 40.0, "enderman")));
    }

    @Test
    void theSpawnRadiusMustBeFiniteAndPositive() {
        List<WaveGroup> g = List.of(group("a", "knell", 1));
        for (double bad : new double[] {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertEquals("spawnRadiusBlocks must be finite and > 0: " + bad,
                    refusal(() -> new WaveSettings(g, 0.25, 24, 40L, bad, "enderman")));
        }
    }

    @Test
    void aBlankFodderMobIdIsRefusedByName() {
        assertEquals("fodderMobId must not be blank",
                refusal(() -> new WaveSettings(List.of(group("a", "knell", 1)), 0.25, 24, 40L, 40.0, " ")));
    }

    @Test
    void aGroupOfOnlyTheFodderMobIsRefused() {
        assertEquals("wave group 'endermen' has no member that counts toward nextGroupAtFractionLeft: every member is "
                        + "the fodder mob 'enderman'",
                refusal(() -> withGroups(List.of(group("endermen", "enderman", 6)))));
    }

    @Test
    void aGroupWhoseCountingMembersExceedMaxAliveIsRefused() {
        // Its counting members could never fit under the wave cap, so it would wait for ever (amendment A1).
        assertEquals("wave group 'big' holds 25 counting members, more than maxAlive 24: it could never spawn",
                refusal(() -> withGroups(List.of(group("big", "knell", 20, "phage", 5)))));
        withGroups(List.of(group("fits", "knell", 20, "phage", 4))); // exactly 24 is accepted
        // Fodder fills no wave cap: 24 counting and 30 Endermen is accepted.
        withGroups(List.of(group("fodder-heavy", "knell", 24, "enderman", 30)));
    }

    @Test
    void theGapMayBeZeroButNotLess() {
        List<WaveGroup> g = List.of(group("a", "knell", 1));
        assertEquals("minTicksBetweenGroups must be >= 0: -1",
                refusal(() -> new WaveSettings(g, 0.25, 24, -1L, 40.0, "enderman")));
        assertEquals(0L, new WaveSettings(g, 0.25, 24, 0L, 40.0, "enderman").minTicksBetweenGroups());
    }

    @Test
    void theFodderRefusesEachFieldBelowOneByName() {
        assertEquals("trickleIntervalTicks must be >= 1: 0", refusal(() -> new FodderSettings(0, 1, 12)));
        assertEquals("tricklePerSpawn must be >= 1: 0", refusal(() -> new FodderSettings(100, 0, 12)));
        assertEquals("maxAliveAllFodder must be >= 1: 0", refusal(() -> new FodderSettings(100, 1, 0)));
    }

    @Test
    void theRecordsCopyTheirListsSoTheTableCannotChangeUnderTheDirector() {
        List<WaveGroup.Member> members = new java.util.ArrayList<>(List.of(new WaveGroup.Member("knell", 1)));
        WaveGroup g = new WaveGroup("a", members);
        members.add(new WaveGroup.Member("phage", 9));
        assertEquals(1, g.members().size());
        assertEquals(1, g.totalCount());
    }

    @Test
    void onlyANonFodderMemberCounts() {
        WaveSettings s = withGroups(List.of(group("a", "knell", 3, "enderman", 2)));
        assertTrue(s.counts("knell"));
        assertFalse(s.counts("enderman"));
        assertEquals(3, s.countingSize(s.groups().get(0)));
        assertEquals(5, s.groups().get(0).totalCount());
    }

    // --- THE EXACT COMPARISON -------------------------------------------------------------------------------------

    @Test
    void theFractionIsHeldAsTheRationalOfItsDecimal() {
        DecimalFraction q = DecimalFraction.ofDecimal(0.25);
        assertEquals(1L, q.numerator());
        assertEquals(4L, q.denominator());
        DecimalFraction t = DecimalFraction.ofDecimal(0.3);
        assertEquals(3L, t.numerator());
        assertEquals(10L, t.denominator());
    }

    /**
     * THE GRID, EXECUTED (the brief: "for every counting size from 1 to 16, the largest alive count that releases the
     * next group, written out as a table in the test and asserted cell by cell"). Ben's 0.25. Each cell asserts that
     * its alive count releases and that one more does not.
     */
    @Test
    void theGridAtBensQuarterCellByCell() {
        WaveSettings s = withGroups(List.of(group("a", "knell", 1)));
        //                 size:  1  2  3  4  5  6  7  8  9 10 11 12 13 14 15 16
        int[] largestReleasing = {0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4};
        for (int size = 1; size <= 16; size++) {
            int max = largestReleasing[size - 1];
            assertTrue(s.releasesNext(max, size), "size " + size + ": " + max + " alive releases");
            assertFalse(s.releasesNext(max + 1, size), "size " + size + ": " + (max + 1) + " alive does not");
        }
    }

    @Test
    void aGroupWithNothingLeftThatCountsReleasesTheNext() {
        WaveSettings s = withGroups(List.of(group("a", "knell", 1)));
        assertTrue(s.releasesNext(0, 0), "every counting member failed: the group is passed");
    }

    /**
     * WHY THE RATIONAL AND NOT A DOUBLE, EXECUTED HERE RATHER THAN PREDICTED: at 0.29 of 100, 29 alive is exactly 29%
     * left. The double product says otherwise; the rational does not.
     */
    @Test
    void theRationalIsExactWhereTheDoubleProductIsNot() {
        double product = 0.29 * 100;
        assertFalse(29 <= product, "the double product lands below 29: " + product);
        WaveSettings s = new WaveSettings(List.of(group("a", "knell", 1)), 0.29, 24, 40L, 40.0, "enderman");
        assertTrue(s.releasesNext(29, 100));
        assertFalse(s.releasesNext(30, 100));
    }
}
