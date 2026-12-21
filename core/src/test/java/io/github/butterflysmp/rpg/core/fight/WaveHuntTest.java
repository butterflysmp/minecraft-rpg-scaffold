package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HUNT (update 7, the seat's brief W1 to W4 and its rulings R2 to R4, 2026-12-21): every group body of a fight is
 * given the nearest living participant as its target. The choice, who hunts, the cadence, the held follow range and when
 * a line is logged.
 */
class WaveHuntTest {

    private static final Predicate<UUID> EVERYONE = id -> true;

    private static UUID id(int n) {
        return new UUID(0L, n);
    }

    private static RingFixture.Participant at(int n, double x, double y, double z) {
        return new RingFixture.Participant(id(n), "p" + n, x, y, z);
    }

    private static WaveRoster.Entry body(String mob) {
        return new WaveRoster.Entry(id(99), new WaveDirector.Token(7), mob, "g");
    }

    // --- the choice ---------------------------------------------------------------------------------------------------

    @Test
    void theNearestParticipantWinsStraightLineFeetToFeet() {
        // The body's feet at (0, 64, 0). p1 is 10 away flat; p2 is 6 across and 8 up: 10.0 too, but p3 is 9.
        List<RingFixture.Participant> ps = List.of(at(1, 10.0, 64.0, 0.0), at(2, 6.0, 72.0, 0.0), at(3, 0.0, 64.0, 9.0));
        assertEquals(Optional.of(id(3)), WaveHunt.choose(0.0, 64.0, 0.0, ps, EVERYONE));
    }

    @Test
    void heightCountsSoAPlayerHighAboveIsFartherThanOneNearbyOnTheFloor() {
        // R3: 3D. Horizontally p1 is nearer (3 vs 5), but it stands 20 up: sqrt(9 + 400) = 20.2 against 5.
        List<RingFixture.Participant> ps = List.of(at(1, 3.0, 84.0, 0.0), at(2, 5.0, 64.0, 0.0));
        assertEquals(Optional.of(id(2)), WaveHunt.choose(0.0, 64.0, 0.0, ps, EVERYONE));
    }

    @Test
    void anywhereInTheArenaWithNoRingAndNoRangeTest() {
        // 80 blocks apart, across the spawn disc: still chosen.
        assertEquals(Optional.of(id(1)), WaveHunt.choose(-40.0, 64.0, 0.0, List.of(at(1, 40.0, 64.0, 0.0)),
                EVERYONE));
    }

    /**
     * Update 7's tidy (T2): a distance that is not a finite number is skipped, never compared. A participant 1e200
     * blocks away squares to infinity; first in the list, it met {@code sq == bestSq} while nobody was chosen yet, and
     * {@code compareTo(null)} threw, which would end the fight's waves. No real position reaches it: this test makes one.
     * A NaN coordinate is skipped the same way.
     */
    @Test
    void aParticipantAtANonFiniteDistanceIsSkippedNotCompared() {
        List<RingFixture.Participant> ps = List.of(at(1, 1e200, 64.0, 0.0), at(2, Double.NaN, 64.0, 0.0),
                at(3, 30.0, 64.0, 0.0));
        assertEquals(Optional.of(id(3)), WaveHunt.choose(0.0, 64.0, 0.0, ps, EVERYONE));
        assertEquals(Optional.empty(), WaveHunt.choose(0.0, 64.0, 0.0, List.of(at(1, 1e200, 64.0, 0.0)), EVERYONE));
    }

    @Test
    void aDownOrAbsentParticipantIsNeverChosen() {
        // p1 is the nearest but not living (down, dead, a spectator, or out of the world): p2 is chosen.
        List<RingFixture.Participant> ps = List.of(at(1, 1.0, 64.0, 0.0), at(2, 30.0, 64.0, 0.0));
        assertEquals(Optional.of(id(2)), WaveHunt.choose(0.0, 64.0, 0.0, ps, id -> !id.equals(id(1))));
    }

    @Test
    void nobodyEligibleIsEmpty() {
        List<RingFixture.Participant> ps = List.of(at(1, 1.0, 64.0, 0.0), at(2, 30.0, 64.0, 0.0));
        assertEquals(Optional.empty(), WaveHunt.choose(0.0, 64.0, 0.0, ps, id -> false));
        assertEquals(Optional.empty(), WaveHunt.choose(0.0, 64.0, 0.0, List.of(), EVERYONE));
    }

    @Test
    void aTieGoesToTheLowerUuidWhateverTheListOrder() {
        // ChannelAggro's tie-break. Both 5 away; id(2) < id(5).
        RingFixture.Participant a = at(5, 5.0, 64.0, 0.0);
        RingFixture.Participant b = at(2, 0.0, 64.0, -5.0);
        assertEquals(Optional.of(id(2)), WaveHunt.choose(0.0, 64.0, 0.0, List.of(a, b), EVERYONE));
        assertEquals(Optional.of(id(2)), WaveHunt.choose(0.0, 64.0, 0.0, List.of(b, a), EVERYONE));
    }

    @Test
    void eligibleCountsOnlyTheLiving() {
        List<RingFixture.Participant> ps = List.of(at(1, 1.0, 64.0, 0.0), at(2, 30.0, 64.0, 0.0),
                at(3, 2.0, 64.0, 0.0));
        assertEquals(3, WaveHunt.eligibleCount(ps, EVERYONE));
        assertEquals(1, WaveHunt.eligibleCount(ps, Set.of(id(3))::contains));
        assertEquals(0, WaveHunt.eligibleCount(ps, id -> false));
    }

    // --- who hunts ----------------------------------------------------------------------------------------------------

    @Test
    void aGroupBodyHuntsAndTheFodderAndAMountDoNot() {
        assertTrue(WaveHunt.hunts(body("knell"), "enderman"));
        assertTrue(WaveHunt.hunts(body("phage"), "enderman"));
        // An adopted split child: no group, still a hunter.
        assertTrue(WaveHunt.hunts(new WaveRoster.Entry(id(9), new WaveDirector.Token(8), "phage", null), "enderman"));
        // Ben, 2026-11-19: the fodder only aggros by vanilla or the channel. Unchanged.
        assertFalse(WaveHunt.hunts(body("enderman"), "enderman"));
        // A Skreel's mount counts toward nothing; its rider is the hunter.
        assertFalse(WaveHunt.hunts(new WaveRoster.Entry(id(10), null, "withered_mount", null), "enderman"));
    }

    @Test
    void aHunterWithALivingTargetKeepsIt() {
        assertTrue(WaveHunt.wants(body("knell"), "enderman", false));
        assertFalse(WaveHunt.wants(body("knell"), "enderman", true), "the hunt never steals a target");
        assertFalse(WaveHunt.wants(body("enderman"), "enderman", false), "never the fodder");
    }

    // --- the cadence --------------------------------------------------------------------------------------------------

    @Test
    void aBeatIsEveryPeriodTicks() {
        assertTrue(WaveHunt.beat(0, 20));
        assertFalse(WaveHunt.beat(19, 20));
        assertTrue(WaveHunt.beat(20, 20));
        assertFalse(WaveHunt.beat(22, 7));
        assertTrue(WaveHunt.beat(21, 7));
        assertTrue(WaveHunt.beat(5, 1));
    }

    // --- the held follow range (R2) -----------------------------------------------------------------------------------

    @Test
    void theFollowRangeIsTheSpawnRadiusPlusTheBorder() {
        assertEquals(88.0, WaveHunt.followRangeBlocks(40.0, 48.0), 0.0);
        assertEquals(42.5, WaveHunt.followRangeBlocks(30.0, 12.5), 0.0);
    }

    // --- the log ------------------------------------------------------------------------------------------------------

    @Test
    void aLineOnlyWhenSomebodyWasTargetedOrNobodyIsEligible() {
        assertTrue(WaveHunt.logs(1, 3, 2));
        assertTrue(WaveHunt.logs(0, 3, 0));
        assertFalse(WaveHunt.logs(0, 3, 2), "a quiet beat logs nothing");
        assertFalse(WaveHunt.logs(0, 0, 0), "no hunter alive: nothing to say");
    }
}
