package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K1 and K6 (summon/a-no-knock-off, the seat's brief of 2026-12-15; Ben: "No a player should not be able to be knocked
 * off a bone whistle. This is subject to change however"). The decision, EXECUTED over plain values: a row for each of
 * K1's four, for a spear's knock-off, for K3's spectator switch, and for a ride that does not author the setting.
 *
 * <p>A spear's knock-off, at the event, is every value false: he is not holding Shift, the wolf is alive and carries him,
 * no path of ours is ejecting him, and he is alive and connected (the reads account R1). So is a plugin's eject, a
 * command's and a chorus fruit's first dismount, which is why they are refused with it.
 */
class SummonNoKnockOffTest {

    /** The wolf's ride as shipped: speed 7.0, step 1.0, notice 60, and he CANNOT be knocked off. */
    static final SummonDefinition.Ride NO_KNOCK_OFF = new SummonDefinition.Ride(7.0, 1.0, 60, false);
    /** A ride that does not author the setting (the three-number constructor). */
    static final SummonDefinition.Ride UNAUTHORED = new SummonDefinition.Ride(7.0, 1.0, 60);

    /** A knock-off on {@code ride}: nothing of K1's list is true. */
    private static SummonRide.Leave knockOff(SummonDefinition.Ride ride) {
        return new SummonRide.Leave(ride.canBeKnockedOff(), false, false, false, false, false);
    }

    @Test
    void aSpearsKnockOff_onARideThatCannotBeKnockedOff_isRefused() {
        assertTrue(SummonRide.refusesDismount(knockOff(NO_KNOCK_OFF)), "the wolf: a knock-off is cancelled");
    }

    @Test
    void k1a_hisOwnSneak_isAllowed() {
        assertFalse(SummonRide.refusesDismount(new SummonRide.Leave(false, true, false, false, false, false)));
    }

    /** K5: a spear's knock-off while he holds Shift reads as his sneak, and stands. */
    @Test
    void k5_aKnockOffWhileHeHoldsShift_isHisSneak_andStands() {
        SummonRide.Leave shift = new SummonRide.Leave(false, true, false, false, false, false);
        assertFalse(SummonRide.refusesDismount(shift));
        assertEquals(SummonRide.Dismount.SNEAK, SummonRide.vanilla(shift.sneaking()), "and it is logged as his sneak");
    }

    @Test
    void k1b_theMountGone_isAllowed() {
        assertFalse(SummonRide.refusesDismount(new SummonRide.Leave(false, false, true, false, false, false)));
    }

    @Test
    void k1c_ourOwnRideEnding_isAllowed() {
        assertFalse(SummonRide.refusesDismount(new SummonRide.Leave(false, false, false, true, false, false)));
    }

    @Test
    void k1d_hisDeathOrQuit_isAllowed() {
        assertFalse(SummonRide.refusesDismount(new SummonRide.Leave(false, false, false, false, true, false)));
    }

    @Test
    void k3_theSwitchToSpectator_isAllowed() {
        assertFalse(SummonRide.refusesDismount(new SummonRide.Leave(false, false, false, false, false, true)));
    }

    @Test
    void aRideThatDoesNotAuthorTheSetting_canBeKnockedOff_asBefore() {
        assertTrue(UNAUTHORED.canBeKnockedOff(), "not authored: true");
        assertFalse(SummonRide.refusesDismount(knockOff(UNAUTHORED)), "today's behaviour: a knock-off stands");
    }

    /** Every combination: refused exactly when the ride cannot be knocked off and nothing of K1's list (or K3's) holds. */
    @Test
    void everyCombination_refusesOnlyTheOneRow() {
        int refused = 0;
        for (int bits = 0; bits < 64; bits++) {
            SummonRide.Leave l = new SummonRide.Leave((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0,
                    (bits & 8) != 0, (bits & 16) != 0, (bits & 32) != 0);
            if (SummonRide.refusesDismount(l)) {
                refused++;
                assertEquals(0, bits, "only the all-false row is refused");
            }
        }
        assertEquals(1, refused);
    }

    /** K2: the setting is part of the ride's value. */
    @Test
    void theSettingIsPartOfTheRide() {
        assertEquals(new SummonDefinition.Ride(7.0, 1.0, 60, true), UNAUTHORED);
        assertFalse(NO_KNOCK_OFF.equals(UNAUTHORED));
    }

    /** K1 (c): the refusal guard READS the eject mark, and leaves it for the dismount listener to take. */
    @Test
    void theEjectMarkIsReadWithoutBeingTaken() {
        SummonStore store = new SummonStore();
        UUID rider = UUID.randomUUID();
        assertFalse(store.isEjecting(rider));
        store.ejecting(rider, SummonRide.Dismount.TELEPORT);
        assertTrue(store.isEjecting(rider));
        assertTrue(store.isEjecting(rider), "a second read still sees it");
        assertEquals(java.util.Optional.of(SummonRide.Dismount.TELEPORT), store.takeEjecting(rider));
        assertFalse(store.isEjecting(rider), "taken: gone");
    }

    /** K4: the refused line names the rider, the body, the summon and the tick, and no cause. */
    @Test
    void theRefusedLine() {
        UUID rider = new UUID(0, 1);
        UUID body = new UUID(0, 2);
        assertEquals("RIDE dismount-refused rider=00000000-0000-0000-0000-000000000001 body=00000000-0000-0000-0000-000000000002"
                + " summon=bone_whistle_wolf tick=40", SummonTrace.rideRefused(rider, body, "bone_whistle_wolf", 40));
    }

    /** The three reasons our code ejects him with, ahead of the server's own dismount. */
    @Test
    void theNewReasonsTokens() {
        assertEquals("teleport", SummonRide.Dismount.TELEPORT.token());
        assertEquals("mount", SummonRide.Dismount.MOUNT.token());
        assertEquals("bed", SummonRide.Dismount.BED.token());
    }
}
