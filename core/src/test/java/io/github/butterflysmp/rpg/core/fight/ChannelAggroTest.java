package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 4 (the seat's brief W4 and its ruling, 2026-12-18): while the Mage channels, a fodder Enderman with no target
 * is turned on the participant INSIDE the ring nearest to it. The choice, who is eligible, and when it runs.
 */
class ChannelAggroTest {

    /** A ring about (100, 200) of radius 10, in absolute blocks, as the fight's ring is. */
    private static final Ring RING = new Ring(100.0, 200.0, 10.0);

    private static UUID id(int n) {
        return new UUID(0L, n);
    }

    private static RingFixture.Participant at(int n, double x, double z) {
        return new RingFixture.Participant(id(n), "p" + n, x, 64.0, z);
    }

    // --- the choice -------------------------------------------------------------------------------------------------

    @Test
    void theNearestParticipantInsideTheRingIsChosen() {
        List<RingFixture.Participant> ps = List.of(at(1, 108.0, 200.0), at(2, 103.0, 200.0), at(3, 100.0, 195.0));
        // The Enderman at (104, 201): p2 is 1.41 away, p3 7.21, p1 4.12.
        assertEquals(Optional.of(id(2)), ChannelAggro.choose(104.0, 201.0, RING, ps));
    }

    @Test
    void nobodyInsideMeansNoTarget() {
        List<RingFixture.Participant> ps = List.of(at(1, 120.0, 200.0), at(2, 100.0, 230.0));
        assertEquals(Optional.empty(), ChannelAggro.choose(104.0, 201.0, RING, ps));
        assertEquals(Optional.empty(), ChannelAggro.choose(104.0, 201.0, RING, List.of()), "no participants at all");
    }

    @Test
    void aNearerParticipantOutsideTheRingIsNeverChosen() {
        // p1 stands just outside (10.5 from the centre) and 0.5 from the Enderman; p2 is inside and 15 away.
        List<RingFixture.Participant> ps = List.of(at(1, 110.5, 200.0), at(2, 95.0, 200.0));
        assertEquals(Optional.of(id(2)), ChannelAggro.choose(110.0, 200.0, RING, ps));
    }

    @Test
    void theEdgeIsInsideAndAClosedRingHoldsNobody() {
        List<RingFixture.Participant> edge = List.of(at(1, 110.0, 200.0));
        assertEquals(Optional.of(id(1)), ChannelAggro.choose(130.0, 200.0, RING, edge), "Ring.contains: the edge is in");
        Ring closed = new Ring(100.0, 200.0, 0.0);
        assertEquals(Optional.empty(), ChannelAggro.choose(100.0, 200.0, closed, List.of(at(1, 100.0, 200.0))),
                "a closed ring contains nobody, its centre included");
    }

    @Test
    void anEndermanOutsideTheRingStillGetsTheNearestInside() {
        // The rule asks where the PLAYER stands, never the Enderman.
        List<RingFixture.Participant> ps = List.of(at(1, 105.0, 200.0), at(2, 92.0, 200.0));
        assertEquals(Optional.of(id(1)), ChannelAggro.choose(140.0, 200.0, RING, ps));
    }

    @Test
    void aTieGoesToTheLowerUuidWhateverTheListOrder() {
        // Both 3 from the Enderman at (100, 200).
        RingFixture.Participant a = at(7, 103.0, 200.0);
        RingFixture.Participant b = at(4, 97.0, 200.0);
        assertEquals(Optional.of(id(4)), ChannelAggro.choose(100.0, 200.0, RING, List.of(a, b)));
        assertEquals(Optional.of(id(4)), ChannelAggro.choose(100.0, 200.0, RING, List.of(b, a)));
    }

    @Test
    void heightPlaysNoPart() {
        RingFixture.Participant low = new RingFixture.Participant(id(1), "low", 102.0, 0.0, 200.0);
        RingFixture.Participant high = new RingFixture.Participant(id(2), "high", 104.0, 300.0, 200.0);
        assertEquals(Optional.of(id(1)), ChannelAggro.choose(101.0, 200.0, RING, List.of(high, low)));
    }

    @Test
    void insideCountsOnlyThoseTheRingContains() {
        List<RingFixture.Participant> ps = List.of(at(1, 100.0, 200.0), at(2, 110.0, 200.0), at(3, 110.01, 200.0));
        assertEquals(2, ChannelAggro.insideCount(RING, ps));
    }

    // --- who is eligible --------------------------------------------------------------------------------------------

    @Test
    void onlyAFodderBodyWithNoTargetIsTurned() {
        WaveDirector.Token t = new WaveDirector.Token(1);
        WaveRoster.Entry trickle = new WaveRoster.Entry(id(1), t, "enderman", null);
        WaveRoster.Entry grouped = new WaveRoster.Entry(id(2), t, "enderman", "scouts");
        WaveRoster.Entry knell = new WaveRoster.Entry(id(3), t, "knell", "bells");
        WaveRoster.Entry mount = new WaveRoster.Entry(id(4), null, "enderman", null);
        assertTrue(ChannelAggro.wants(trickle, "enderman", false), "the trickle's Enderman");
        assertTrue(ChannelAggro.wants(grouped, "enderman", false), "a group's Enderman is fodder too");
        assertFalse(ChannelAggro.wants(trickle, "enderman", true), "ANY target already: left alone");
        assertFalse(ChannelAggro.wants(knell, "enderman", false), "a wave mob that is not the fodder mob");
        assertFalse(ChannelAggro.wants(mount, "enderman", false), "a mount is never fodder, whatever its id");
        assertTrue(ChannelAggro.isFodder(grouped, "enderman"));
        assertFalse(ChannelAggro.isFodder(knell, "enderman"));
    }

    // --- when it runs -----------------------------------------------------------------------------------------------

    @Test
    void itRunsOnlyWhileTheMageChannels() {
        for (MageCycle.Phase p : MageCycle.Phase.values()) {
            assertEquals(p == MageCycle.Phase.SLOW_CLOSE, ChannelAggro.applies(p), p.name());
        }
    }

    @Test
    void theBeatIsEveryTwentyFightTicks() {
        assertEquals(20, ChannelAggro.REAPPLY_PERIOD_TICKS);
        assertTrue(ChannelAggro.beat(20));
        assertTrue(ChannelAggro.beat(400));
        assertFalse(ChannelAggro.beat(19));
        assertFalse(ChannelAggro.beat(21));
    }
}
