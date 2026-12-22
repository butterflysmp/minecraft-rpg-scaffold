package io.github.butterflysmp.rpg.core.party;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.github.butterflysmp.rpg.core.party.PartyGlow.Colour.GOLD;
import static io.github.butterflysmp.rpg.core.party.PartyGlow.Colour.GREEN;
import static io.github.butterflysmp.rpg.core.party.PartyGlow.Colour.RED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Party glow (update 7, 2026-12-21; Ben: "party members had glowing for teammates and the color of the glow changed
 * based on how much health they had. I want that"). G1: the colour of a health fraction, and who sees whom.
 * Every boundary cell is EXECUTED here, never predicted.
 */
class PartyGlowTest {

    private static final UUID BEN = new UUID(0, 1), ANN = new UUID(0, 2), CY = new UUID(0, 3), DEE = new UUID(0, 4);

    // ------------------------------------------------------------------------------------------ G1 (a): the colour

    @Test
    void theThresholdsAreBensOldGamesSixtyAndThirty() {
        assertEquals(0.60, PartyGlow.GREEN_AT);
        assertEquals(0.30, PartyGlow.GOLD_AT);
    }

    @Test
    void exactlySixtyPercentIsGreen_andJustUnderIsGold() {
        assertEquals(GREEN, PartyGlow.colour(60, 100));
        assertEquals(GREEN, PartyGlow.colour(72, 120), "0.6 of an odd max");
        assertEquals(GREEN, PartyGlow.colour(3, 5));
        assertEquals(GOLD, PartyGlow.colour(59.999, 100));
        // The fraction one double under 0.6 is GOLD. EXECUTED, 2026-12-21: Math.nextDown(60.0) over 100 rounds back UP to
        // 0.6 in the division and reads GREEN, so a current a hair under 60% of 100 counts as 60%. Pinned as found.
        assertEquals(GOLD, PartyGlow.colour(Math.nextDown(0.6), 1.0));
        assertEquals(GREEN, PartyGlow.colour(Math.nextDown(60.0), 100), "the division rounds to 0.6");
    }

    @Test
    void exactlyThirtyPercentIsGold_andJustUnderIsRed() {
        assertEquals(GOLD, PartyGlow.colour(30, 100));
        assertEquals(GOLD, PartyGlow.colour(36, 120), "0.3 of an odd max");
        assertEquals(GOLD, PartyGlow.colour(3, 10));
        assertEquals(RED, PartyGlow.colour(29.999, 100));
        assertEquals(RED, PartyGlow.colour(Math.nextDown(0.3), 1.0));
        assertEquals(GOLD, PartyGlow.colour(Math.nextDown(30.0), 100), "the division rounds to 0.3 (EXECUTED)");
    }

    @Test
    void theEndsAndTheMiddles() {
        assertEquals(RED, PartyGlow.colour(0, 100), "dead is red");
        assertEquals(RED, PartyGlow.colour(1, 100));
        assertEquals(GOLD, PartyGlow.colour(45, 100));
        assertEquals(GREEN, PartyGlow.colour(100, 100), "full");
        assertEquals(GREEN, PartyGlow.colour(150, 100), "above 1");
    }

    @Test
    void aMaximumOfZeroOrLessIsGreen() {
        assertEquals(GREEN, PartyGlow.colour(0, 0));
        assertEquals(GREEN, PartyGlow.colour(5, 0));
        assertEquals(GREEN, PartyGlow.colour(0, -1));
    }

    @Test
    void theFractionIsCurrentOverMax_andOneWhenThereIsNoMax() {
        assertEquals(0.5, PartyGlow.fraction(50, 100));
        assertEquals(1.0, PartyGlow.fraction(0, 0));
    }

    // ------------------------------------------------------------------------------------------ G1 (b): who sees whom

    private static final Set<UUID> ONLINE = Set.of(BEN, ANN, CY, DEE);

    /** Nobody is on a team any viewer's client knows. */
    private static final java.util.function.BiPredicate<UUID, UUID> NO_TEAM = (v, t) -> false;

    /** BEN, ANN and CY in one party; DEE in none. */
    private static boolean party(UUID a, UUID b) {
        Set<UUID> p = Set.of(BEN, ANN, CY);
        return p.contains(a) && p.contains(b);
    }

    @Test
    void aMemberSeesTheOtherMembers_neverHimself_andANonMemberSeesNobody() {
        assertTrue(PartyGlow.sees(BEN, ANN, ONLINE::contains, PartyGlowTest::party, NO_TEAM));
        assertTrue(PartyGlow.sees(ANN, BEN, ONLINE::contains, PartyGlowTest::party, NO_TEAM));
        assertFalse(PartyGlow.sees(BEN, BEN, ONLINE::contains, PartyGlowTest::party, NO_TEAM), "never himself");
        assertFalse(PartyGlow.sees(DEE, BEN, ONLINE::contains, PartyGlowTest::party, NO_TEAM), "a non-member sees no member");
        assertFalse(PartyGlow.sees(BEN, DEE, ONLINE::contains, PartyGlowTest::party, NO_TEAM), "and no member sees him");
    }

    @Test
    void bothMustBeOnline() {
        Set<UUID> annGone = Set.of(BEN, CY, DEE);
        assertFalse(PartyGlow.sees(BEN, ANN, annGone::contains, PartyGlowTest::party, NO_TEAM), "an offline target");
        assertFalse(PartyGlow.sees(ANN, BEN, annGone::contains, PartyGlowTest::party, NO_TEAM), "an offline viewer");
        assertTrue(PartyGlow.sees(BEN, CY, annGone::contains, PartyGlowTest::party, NO_TEAM), "the rest still do");
    }

    @Test
    void theRealBookDecidesTheParty() {
        PartyBook book = new PartyBook(() -> 0, n -> 0, c -> { });
        book.create(BEN);
        book.invite(BEN, ANN);
        book.join(ANN, BEN);
        assertTrue(PartyGlow.sees(BEN, ANN, ONLINE::contains, book::sameParty, NO_TEAM));
        assertFalse(PartyGlow.sees(BEN, CY, ONLINE::contains, book::sameParty, NO_TEAM));
        book.leave(ANN);
        assertFalse(PartyGlow.sees(BEN, ANN, ONLINE::contains, book::sameParty, NO_TEAM), "a leave ends it");
    }

    @Test
    void theViewIsEveryPairWithTheTargetsColour() {
        Map<UUID, PartyGlow.Colour> colours = Map.of(BEN, GREEN, ANN, GOLD, CY, RED, DEE, RED);
        Map<UUID, Map<UUID, PartyGlow.Colour>> view = PartyGlow.view(List.of(BEN, ANN, CY, DEE), ONLINE::contains,
                PartyGlowTest::party, NO_TEAM, colours::get);
        assertEquals(Map.of(ANN, GOLD, CY, RED), view.get(BEN));
        assertEquals(Map.of(BEN, GREEN, CY, RED), view.get(ANN));
        assertEquals(Map.of(BEN, GREEN, ANN, GOLD), view.get(CY));
        assertFalse(view.containsKey(DEE), "a non-member has no entry at all");
        assertEquals(3, view.size());
    }

    // ------------------------------------------------------------------------------------------ R4: already on a team

    @Test
    void aTargetOnATeamTheViewersClientKnows_doesNotGlowForThatViewer_only() {
        java.util.function.BiPredicate<UUID, UUID> annOnBensBoard = (v, t) -> v.equals(BEN) && t.equals(ANN);
        assertFalse(PartyGlow.sees(BEN, ANN, ONLINE::contains, PartyGlowTest::party, annOnBensBoard),
                "Ann is on a team Ben's client knows: no glow, the safe failure");
        assertTrue(PartyGlow.sees(CY, ANN, ONLINE::contains, PartyGlowTest::party, annOnBensBoard), "Cy still sees her");
        assertTrue(PartyGlow.sees(ANN, BEN, ONLINE::contains, PartyGlowTest::party, annOnBensBoard), "and she sees Ben");
        Map<UUID, Map<UUID, PartyGlow.Colour>> view = PartyGlow.view(List.of(BEN, ANN, CY), ONLINE::contains,
                PartyGlowTest::party, annOnBensBoard, id -> GREEN);
        assertEquals(Map.of(CY, GREEN), view.get(BEN), "the view drops only that pair");
        assertTrue(PartyGlow.blockedByTeam(BEN, ANN, ONLINE::contains, PartyGlowTest::party, annOnBensBoard),
                "why=on-a-team: it would qualify but for the team");
        assertFalse(PartyGlow.blockedByTeam(BEN, DEE, ONLINE::contains, PartyGlowTest::party, (v, t) -> true),
                "a non-member on a team is not on-a-team: he never qualified");
        assertFalse(PartyGlow.blockedByTeam(CY, ANN, ONLINE::contains, PartyGlowTest::party, annOnBensBoard));
    }

    // ------------------------------------------------------------------------------------------ R2: the heard colour

    @Test
    void aHealthChangeReconcilesOnlyForAMemberWhoseBucketMoved() {
        assertTrue(PartyGlow.bucketMoved(GREEN, GOLD, true));
        assertTrue(PartyGlow.bucketMoved(null, GOLD, true), "first heard, in a party");
        assertFalse(PartyGlow.bucketMoved(GOLD, GOLD, true), "inside its bucket: nothing");
        assertFalse(PartyGlow.bucketMoved(GREEN, GOLD, false), "in no party: nothing scheduled (but still recorded)");
    }

    // ------------------------------------------------------------------------------------------ the plan (G5)

    @Test
    void thePlanStartsStopsAndRecolours_andLeavesAnUnchangedPairAlone() {
        Map<UUID, Map<UUID, PartyGlow.Colour>> before = Map.of(BEN, Map.of(ANN, GREEN, CY, GREEN));
        Map<UUID, Map<UUID, PartyGlow.Colour>> after = Map.of(BEN, Map.of(ANN, GOLD, DEE, RED));
        PartyGlow.Plan plan = PartyGlow.plan(before, after);
        assertEquals(List.of(new PartyGlow.Pair(BEN, DEE, RED)), plan.start());
        assertEquals(List.of(new PartyGlow.Pair(BEN, CY, GREEN)), plan.stop());
        assertEquals(List.of(new PartyGlow.Pair(BEN, ANN, GOLD)), plan.recolour());

        PartyGlow.Plan none = PartyGlow.plan(after, after);
        assertTrue(none.start().isEmpty() && none.stop().isEmpty() && none.recolour().isEmpty(),
                "a health change inside its bucket sends nothing");
    }

    @Test
    void aWholeViewerGoneIsEveryPairOfHisStopped() {
        Map<UUID, Map<UUID, PartyGlow.Colour>> before = Map.of(BEN, Map.of(ANN, GREEN), ANN, Map.of(BEN, RED));
        PartyGlow.Plan plan = PartyGlow.plan(before, Map.of());
        assertEquals(Set.of(new PartyGlow.Pair(BEN, ANN, GREEN), new PartyGlow.Pair(ANN, BEN, RED)),
                Set.copyOf(plan.stop()));
        assertTrue(plan.start().isEmpty());
    }

    // ------------------------------------------------------------------------------------------ the flags byte (G3)

    @Test
    void theGlowIsBitSixOfTheSharedFlags_andAddingItKeepsEveryOtherBit() {
        assertEquals(0x40, PartyGlow.GLOWING);
        assertEquals((byte) 0x40, PartyGlow.withGlow((byte) 0));
        assertEquals((byte) 0x62, PartyGlow.withGlow((byte) 0x22), "sneaking and invisible stay");
        assertEquals((byte) 0xC1, PartyGlow.withGlow((byte) 0x81), "fire and gliding stay (the sign bit included)");
        assertEquals((byte) 0x40, PartyGlow.withGlow((byte) 0x40), "a real glow is left as it is");
        assertEquals(0, PartyGlow.FLAGS_INDEX);
    }
}
