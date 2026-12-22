package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.keyitem.EyePrompt.Lost;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** R2 to R4 (the seat's Eye brief, 2026-12-21): the prompt's and the check's pure decisions. */
class EyePromptTest {

    private static final UUID HOLDER = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4);

    /** R2: each refusal alone, then the order when several hold (the brief's order: loaded, busy, in a fight). */
    @Test
    void theHoldersPromptIsRefusedForEachOfTheBriefsThreeReasons() {
        assertEquals(Optional.empty(), EyePrompt.refusal(true, false, false, false), "nothing in the way: it opens");
        assertEquals(Optional.of(EyeWords.NOT_LOADED), EyePrompt.refusal(false, false, false, false));
        assertEquals(Optional.of(EyeWords.BUSY), EyePrompt.refusal(true, true, false, false), "a Rift or a check");
        assertEquals(Optional.of(EyeWords.BUSY), EyePrompt.refusal(true, false, true, false), "an arena running or prepared");
        assertEquals(Optional.of(EyeWords.IN_A_FIGHT), EyePrompt.refusal(true, false, false, true));
        assertEquals(Optional.of(EyeWords.NOT_LOADED), EyePrompt.refusal(false, true, true, true));
        assertEquals(Optional.of(EyeWords.BUSY), EyePrompt.refusal(true, true, true, true));
    }

    /**
     * R4 (amendment 2, P2-1 b): the holder is lost when he quits, dies, or holds no Eye. No Rift exists during the check
     * now, so the Rift's going is no longer a reason, and the Eye cannot have been taken yet.
     */
    @Test
    void theHolderIsLostByQuitDeathOrNoEye() {
        assertEquals(Optional.empty(), EyePrompt.lost(true, false, true));
        assertEquals(Optional.of(Lost.QUIT), EyePrompt.lost(false, false, true));
        assertEquals(Optional.of(Lost.DIED), EyePrompt.lost(true, true, true));
        assertEquals(Optional.of(Lost.NO_EYE), EyePrompt.lost(true, false, false));
        assertEquals(Optional.of(Lost.QUIT), EyePrompt.lost(false, true, false), "quit is read first");
        assertEquals(Optional.of(Lost.DIED), EyePrompt.lost(true, true, false), "then death");
        assertEquals(List.of(Lost.QUIT, Lost.DIED, Lost.NO_EYE), List.of(Lost.values()), "no fourth reason");
    }

    /**
     * R2 with E5, and amendment 2's P2-2 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): the main hand's Eye opens the
     * prompt; the off hand's only when the main hand is EMPTY. Anything in the main hand, a key item or not, and the off
     * hand's click opens nothing (it is still cancelled, by the listener, before this is asked).
     */
    @Test
    void theOffHandOpensThePromptOnlyWithAnEmptyMainHand() {
        assertTrue(EyePrompt.opensFrom(true, false, true), "the main hand holds it");
        assertTrue(EyePrompt.opensFrom(false, true, true), "the off hand holds it, the main hand is empty");
        assertFalse(EyePrompt.opensFrom(false, false, true), "the off hand holds it, the main hand holds anything");
        assertFalse(EyePrompt.opensFrom(true, false, false), "this hand holds none");
        assertFalse(EyePrompt.opensFrom(false, true, false), "this hand holds none");
    }

    /** R3, and amendment 2's P2-3 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): every OTHER member ONLINE and ALIVE. */
    @Test
    void theAskedAreTheOtherOnlineLivingMembersInPartyOrder() {
        Set<UUID> online = Set.of(HOLDER, B, D);
        Set<UUID> dead = Set.of();
        assertEquals(List.of(D, B), EyePrompt.asked(List.of(D, HOLDER, C, B), HOLDER, online::contains, dead::contains));
        assertEquals(List.of(), EyePrompt.asked(List.of(HOLDER), HOLDER, online::contains, dead::contains), "a party of one");
        assertEquals(List.of(), EyePrompt.asked(List.of(), HOLDER, online::contains, dead::contains), "no party");
        Set<UUID> dDead = Set.of(D);
        assertEquals(List.of(B), EyePrompt.asked(List.of(D, HOLDER, C, B), HOLDER, online::contains, dDead::contains),
                "a member dead when the check starts is not asked");
    }

    /**
     * Amendment 2's P2-1 c: at the check's end, in order, the holder is verified (else R4's line), then R2's questions are
     * asked again (else that question's own line); empty means the Rift opens. Each reason alone, then the order.
     */
    @Test
    void theChecksEndVerifiesTheHolderThenAsksRTwoAgain() {
        assertEquals(Optional.empty(), EyePrompt.atCheckEnd(true, false, true, true, false, false, false), "it opens");
        assertEquals(Optional.of(new EyePrompt.Stop("QUIT", EyeWords.RIFT_NOT_OPENED)),
                EyePrompt.atCheckEnd(false, false, true, true, false, false, false));
        assertEquals(Optional.of(new EyePrompt.Stop("DIED", EyeWords.RIFT_NOT_OPENED)),
                EyePrompt.atCheckEnd(true, true, true, true, false, false, false));
        assertEquals(Optional.of(new EyePrompt.Stop("NO_EYE", EyeWords.RIFT_NOT_OPENED)),
                EyePrompt.atCheckEnd(true, false, false, true, false, false, false));
        assertEquals(Optional.of(new EyePrompt.Stop("REFUSED", EyeWords.NOT_LOADED)),
                EyePrompt.atCheckEnd(true, false, true, false, false, false, false));
        assertEquals(Optional.of(new EyePrompt.Stop("REFUSED", EyeWords.BUSY)),
                EyePrompt.atCheckEnd(true, false, true, true, true, false, false), "a Rift is open");
        assertEquals(Optional.of(new EyePrompt.Stop("REFUSED", EyeWords.BUSY)),
                EyePrompt.atCheckEnd(true, false, true, true, false, true, false), "the arena is busy");
        assertEquals(Optional.of(new EyePrompt.Stop("REFUSED", EyeWords.IN_A_FIGHT)),
                EyePrompt.atCheckEnd(true, false, true, true, false, false, true), "he stands in a fight world");
        assertEquals(Optional.of(new EyePrompt.Stop("NO_EYE", EyeWords.RIFT_NOT_OPENED)),
                EyePrompt.atCheckEnd(true, false, false, false, true, true, true), "the holder first, then R2");
    }

    /**
     * Amendment 3's Q2 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): at the check's end an accepter is sent only if, on that
     * tick, he is online, alive and still in the holder's party; otherwise he is skipped, with why.
     */
    @Test
    void anAccepterWhoQuitDiedOrLeftIsNotPulled() {
        assertEquals(Optional.empty(), EyePrompt.notPulled(true, false, true));
        assertEquals(Optional.of("quit"), EyePrompt.notPulled(false, false, true));
        assertEquals(Optional.of("dead"), EyePrompt.notPulled(true, true, true));
        assertEquals(Optional.of("left-party"), EyePrompt.notPulled(true, false, false));
        assertEquals(Optional.of("quit"), EyePrompt.notPulled(false, true, false), "quit first");
        assertEquals(Optional.of("dead"), EyePrompt.notPulled(true, true, false), "then dead");
    }

    /** Amendment 2's P2-1 f: from the pull's start to its first arrival or its end, HIS key item does not drop. */
    @Test
    void hisKeyItemDoesNotDropWhileHisPullIsPending() {
        assertTrue(EyePrompt.refusesDrop(true, true));
        assertFalse(EyePrompt.refusesDrop(true, false), "anything else drops");
        assertFalse(EyePrompt.refusesDrop(false, true), "no pull of his pending: it drops");
    }

    /** R4: a member who logs out or leaves the party during the check is an opt out. */
    @Test
    void aMemberWhoQuitsOrLeavesIsGone() {
        assertEquals(Optional.empty(), EyePrompt.memberGone(true, true));
        assertEquals(Optional.of("quit"), EyePrompt.memberGone(false, true));
        assertEquals(Optional.of("left-party"), EyePrompt.memberGone(true, false));
        assertEquals(Optional.of("quit"), EyePrompt.memberGone(false, false));
    }

    /** R3: the clock's amount is the seconds left, never 0 (an item of 0 is air) and never past a stack of 64. */
    @Test
    void theClocksAmountIsTheSecondsLeft() {
        assertEquals(30, EyePrompt.clockAmount(30));
        assertEquals(1, EyePrompt.clockAmount(1));
        assertEquals(1, EyePrompt.clockAmount(0));
        assertEquals(64, EyePrompt.clockAmount(65));
    }
}
