package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN, 2026-12-19: <i>"Left click the summon with its summon weapon to despawn it. Nothing more."</i> The rule
 * ({@link SummonDismiss#dismisses}) over every input of the brief's M1 and M4: the body a summon of ours or not, the
 * clicker its owner or not, and his MAIN hand holding the summon's own weapon, another summoner weapon, another weapon of
 * ours, or nothing of ours. The fixture's {@code summonId} ({@code bone_whistle_wolf}) differs from its {@code weaponId}
 * ({@code bone_whistle}), so a rule that compared the wrong field of the record cannot pass on a coincidence.
 */
class SummonDismissTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
    private static final UUID BODY = UUID.fromString("00000000-0000-0000-0000-0000000000c3");

    private static final String WHISTLE = "bone_whistle";
    private static final String WOLF = "bone_whistle_wolf";

    /** The hidden id of the Bone Whistle that cast it (summon copies, 2026-12-20). */
    private static final String ITS_COPY = "11111111-2222-4333-8444-555555555555";

    /**
     * His Bone Whistle's wolf, as the store holds it. SUMMON COPIES, 2026-12-20: the wolf now carries the id of the copy
     * that cast it, and every row below asks the rule with THAT copy's id in his main hand, so each row reads as it did.
     * The copy's own rows (another copy, a copy never stamped) are {@code SummonCopiesTest}'s.
     */
    private static final Optional<SummonStore.Summon> HIS_WOLF = Optional.of(
            new SummonStore.Summon(HIM, WHISTLE, BODY, WOLF, 100, 160.0, 23.0, 23.0, "kinetic").withItem(ITS_COPY));

    /** The rule asked with the copy that cast HIS_WOLF in his main hand (its id beside the hand's weapon id). */
    private static boolean dismissesWithItsCopy(Optional<SummonStore.Summon> summon, UUID clicker, Optional<String> hand) {
        return SummonDismiss.dismisses(summon, clicker, hand, Optional.of(ITS_COPY));
    }

    /** Not a summon of ours: the store holds no record for the body. */
    private static final Optional<SummonStore.Summon> NOT_OURS = Optional.empty();

    /** The four main hands of M1 and M4. */
    private static final Optional<String> ITS_WEAPON = Optional.of(WHISTLE);
    private static final Optional<String> OTHER_SUMMONER = Optional.of("blaze_lantern");
    private static final Optional<String> OTHER_WEAPON = Optional.of("iron_sword");
    private static final Optional<String> NOTHING_OF_OURS = Optional.empty();

    @Test
    void theOwnerWithItsOwnWeaponInHisMainHand_dismisses() {
        assertTrue(dismissesWithItsCopy(HIS_WOLF, HIM, ITS_WEAPON));
    }

    @Test
    void theOwnerWithAnythingElseInHisMainHand_doesNot() {
        assertFalse(dismissesWithItsCopy(HIS_WOLF, HIM, OTHER_SUMMONER), "a different summoner weapon");
        assertFalse(dismissesWithItsCopy(HIS_WOLF, HIM, OTHER_WEAPON), "a weapon that is no summoner's");
        assertFalse(dismissesWithItsCopy(HIS_WOLF, HIM, NOTHING_OF_OURS), "an empty hand, or an item not ours");
    }

    /** The record's summon id is never the key: a main hand naming it is not the weapon that made the summon. */
    @Test
    void theSummonsOwnIdIsNotItsWeapon() {
        assertFalse(dismissesWithItsCopy(HIS_WOLF, HIM, Optional.of(WOLF)));
    }

    @Test
    void anotherPlayer_neverDismisses_whatEverHeHolds() {
        assertFalse(dismissesWithItsCopy(HIS_WOLF, OTHER, ITS_WEAPON), "the same weapon included");
        assertFalse(dismissesWithItsCopy(HIS_WOLF, OTHER, OTHER_SUMMONER));
        assertFalse(dismissesWithItsCopy(HIS_WOLF, OTHER, OTHER_WEAPON));
        assertFalse(dismissesWithItsCopy(HIS_WOLF, OTHER, NOTHING_OF_OURS));
    }

    /** A mob, an animal, a player: no summon of ours, so every left click on it is what it is today (a summoner weapon still directs). */
    @Test
    void aBodyThatIsNoSummonOfOurs_isNeverDismissed() {
        for (UUID clicker : new UUID[] {HIM, OTHER}) {
            for (Optional<String> hand : java.util.List.of(ITS_WEAPON, OTHER_SUMMONER, OTHER_WEAPON, NOTHING_OF_OURS)) {
                assertFalse(dismissesWithItsCopy(NOT_OURS, clicker, hand), clicker + " " + hand);
            }
        }
    }

    /** The whole grid at once, so a rule right on the named rows and wrong in one cell cannot pass: exactly one cell dismisses. */
    @Test
    void theWholeGrid_hasExactlyOneDismissingCell() {
        int dismissing = 0;
        for (Optional<SummonStore.Summon> body : java.util.List.of(HIS_WOLF, NOT_OURS)) {
            for (UUID clicker : new UUID[] {HIM, OTHER}) {
                for (Optional<String> hand : java.util.List.of(ITS_WEAPON, OTHER_SUMMONER, OTHER_WEAPON, NOTHING_OF_OURS)) {
                    if (dismissesWithItsCopy(body, clicker, hand)) dismissing++;
                }
            }
        }
        assertEquals(1, dismissing);
    }

    /**
     * THE SWING THAT FOLLOWS (M5): the click's punch reaches the server after its attack, in the same tick or, if the two
     * packets straddle a tick, the next. Only those two ticks are the dismissing click's; any later swing is a new click.
     */
    @Test
    void theDismissingClicksSwing_isThisTickOrTheNext_andNoOther() {
        assertTrue(SummonDismiss.swallowsSwing(100, 100), "the same tick");
        assertTrue(SummonDismiss.swallowsSwing(100, 101), "the next tick");
        assertFalse(SummonDismiss.swallowsSwing(100, 102), "two ticks later: a new click");
        assertFalse(SummonDismiss.swallowsSwing(100, 99), "a tick before the dismiss");
        assertEquals(1, SummonDismiss.SWING_WINDOW_TICKS);
    }

    /** M2: the cause, its token, its line, and the rider's reason (a removal like any other of ours). */
    @Test
    void aDismissIsARemovalWithItsOwnCause() {
        assertEquals("dismiss", SummonRemoval.DISMISS.token());
        // SUMMON COPIES (2026-12-20, C5): the line gains item=<the copy's first 8> at its END; every older token stays put.
        assertEquals("SUMMON removed owner=" + HIM + " weapon=" + WHISTLE + " body=" + BODY + " at=unknown cause=dismiss"
                + " item=11111111", SummonTrace.removed(HIS_WOLF.get(), null, SummonRemoval.DISMISS));
        assertEquals(SummonRide.Dismount.REMOVED, SummonRide.of(SummonRemoval.DISMISS));
        assertTrue(SummonTrace.removed(HIS_WOLF.get(), new Vec3(1, 2, 3), SummonRemoval.DISMISS)
                .endsWith(" cause=dismiss item=11111111"));
    }
}
