package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.CandidateCascade.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HOW MANY CANDIDATES A SLOT OFFERS: Ben's cascade, 2026-11-23 (the seat's ruling V3).
 *
 * <p>Ben, verbatim: <i>"1 enchant = 100%; 2 enchants = 70%; 3 enchants = 40%; 4 enchants = 10%. I want this roll to be
 * cascading like we did with the loot tables. (First it rolls a 10% chance, if that misses it rolls the 40%, if that
 * misses it rolls the 70% and so on)"</i>. His numbers live in {@code content/enchant_candidates.yml}; the fixture below
 * repeats them so these rows are exact without reading content (the paper test reads the file).
 *
 * <p><b>2026-12-19: NO FOURTH TIER</b> (Ben: <i>"Moving the maxium enchants per column from 4 to 3"</i>). The fixture is
 * his three remaining lines, unchanged; the 4-at-10% tier is gone with the fourth cell.
 */
class CandidateCascadeTest {

    private static final CandidateCascade BENS = new CandidateCascade(List.of(
            new Tier(3, 0.40), new Tier(2, 0.70), new Tier(1, 1.0)));

    /** Literal draws in order; running off the end throws, so a draw consumed for a tier NOT rolled is loud. */
    private static DoubleSupplier draws(double... values) {
        int[] cursor = {0};
        return () -> values[cursor[0]++];
    }

    // ---- one decision per already-drawn double: each boundary, just under and at ----------------------------------

    @Test
    void aTierLandsOnADrawJustUnderItsChanceAndMissesAtIt() {
        for (Tier tier : BENS.tiers().subList(0, 2)) {
            assertTrue(CandidateCascade.lands(tier, Math.nextDown(tier.chance())), tier + " just under");
            assertFalse(CandidateCascade.lands(tier, tier.chance()), tier + " at its chance");
        }
        assertTrue(CandidateCascade.lands(new Tier(3, 0.40), 0.0), "0.0 lands any tier above 0");
        assertFalse(CandidateCascade.lands(new Tier(3, 0.0), 0.0), "a 0 chance never lands");
    }

    // ---- the cascade: rarest first, a draw only for a tier rolled --------------------------------------------------

    @Test
    void threeOnTheFirstDrawUnderFortyPercent_oneDrawConsumed() {
        assertEquals(3, BENS.count(9, draws(Math.nextDown(0.40))));
    }

    @Test
    void twoWhenTheFortyMissesAndTheSeventyLands_twoDrawsConsumed() {
        assertEquals(2, BENS.count(9, draws(0.40, Math.nextDown(0.70))));
    }

    /** The guaranteed tier takes NO draw: two misses and the supplier is never asked a third time. */
    @Test
    void oneWhenBothMiss_theGuaranteedTierTakesNoDraw() {
        assertEquals(1, BENS.count(9, draws(0.40, 0.70)));
        assertEquals(1, BENS.count(9, draws(0.99, 0.99)));
    }

    // ---- the cap and the empty pool --------------------------------------------------------------------------------

    @Test
    void theCountIsCappedAtThePoolsSize() {
        assertEquals(2, BENS.count(2, draws(0.0)), "three rolled, two in the pool");
        assertEquals(1, BENS.count(1, draws(0.0)), "three rolled, one in the pool");
        assertEquals(3, BENS.count(3, draws(0.0)));
        assertEquals(3, BENS.count(4, draws(0.0)), "a pool of four still offers three");
    }

    /** A pool of 0 gives 0 and consumes NO draw (the supplier here throws if asked). */
    @Test
    void anEmptyPoolGivesZeroAndDrawsNothing() {
        assertEquals(0, BENS.count(0, draws()));
    }

    // ---- the true odds, as the loot table prints them ---------------------------------------------------------------

    /**
     * Three 40%, two 42%, one 18% (the seat's figures, 2026-12-19: what Ben's numbers give with no fourth tier). EXECUTED,
     * not predicted: the products are compared within 1e-12, because 0.6 x 0.7 is not exactly 0.42 in binary.
     */
    @Test
    void theTrueOddsAreTheProductOfEachLandAndEveryMissAboveIt() {
        List<Double> odds = BENS.trueOdds();
        assertEquals(3, odds.size());
        assertEquals(0.40, odds.get(0), 1e-12);
        assertEquals(0.42, odds.get(1), 1e-12);
        assertEquals(0.18, odds.get(2), 1e-12);
        assertEquals(1.0, odds.stream().mapToDouble(Double::doubleValue).sum(), 1e-12, "the guaranteed tier closes it");
    }

    /**
     * THE SAME ODDS THROUGH {@link CandidateCascade#count} ITSELF, over the WHOLE GRID of two draws (the most the cascade
     * consumes): 1000 x 1000 draw pairs at each cell's midpoint, every pair counted once. The tallies are exact integers,
     * so the percentages are exact: 400000 threes (40.0%), 420000 twos (42.0%), 180000 ones (18.0%). Executed, not taken
     * from {@link CandidateCascade#trueOdds}'s arithmetic.
     */
    @Test
    void theOddsOverTheWholeGridOfDrawsAreFortyFortyTwoEighteen() {
        int n = 1000;
        int[] tally = new int[4];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double first = (i + 0.5) / n;
                double second = (j + 0.5) / n;
                // The second draw is offered on every cell; a cascade that stops after one simply leaves it unread.
                double[] pair = {first, second};
                int[] cursor = {0};
                tally[BENS.count(9, () -> pair[cursor[0]++])]++;
            }
        }
        assertEquals(0, tally[0]);
        assertEquals(180_000, tally[1], "one");
        assertEquals(420_000, tally[2], "two");
        assertEquals(400_000, tally[3], "three");
    }

    // ---- the content rules, refused by name ------------------------------------------------------------------------

    @Test
    void notRarestFirstIsRefused() {
        var ex = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(2, 0.70), new Tier(3, 0.40), new Tier(1, 1.0))));
        assertTrue(ex.getMessage().contains("rarest first"), ex.getMessage());
    }

    @Test
    void aChanceOutsideZeroToOneIsRefused() {
        var low = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(2, -0.1), new Tier(1, 1.0))));
        assertTrue(low.getMessage().contains("[0, 1]"), low.getMessage());
        var high = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(2, 1.5), new Tier(1, 1.0))));
        assertTrue(high.getMessage().contains("[0, 1]"), high.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(2, Double.NaN), new Tier(1, 1.0))));
    }

    @Test
    void aLastTierThatIsNotGuaranteedIsRefused() {
        var ex = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(2, 0.70), new Tier(1, 0.9))));
        assertTrue(ex.getMessage().contains("guaranteed"), ex.getMessage());
    }

    /** A guaranteed tier above another leaves every tier after it unreachable. */
    @Test
    void aGuaranteedTierAboveAnotherIsRefused() {
        var ex = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(3, 1.0), new Tier(1, 1.0))));
        assertTrue(ex.getMessage().contains("unreachable"), ex.getMessage());
    }

    /** A tier of FOUR is now outside the bound (it was the 10% tier until 2026-12-19). */
    @Test
    void aCountOutsideOneToTheTablesBoundIsRefused() {
        var ex = assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(
                new Tier(4, 0.10), new Tier(1, 1.0))));
        assertTrue(ex.getMessage().contains("1..3"), ex.getMessage());
        assertTrue(ex.getMessage().contains("1.." + EnchantRoll.MAX_CANDIDATES), ex.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of(new Tier(0, 1.0))));
    }

    @Test
    void noTiersIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CandidateCascade(null));
    }

    /** The fail-closed fallback when the content file is refused: one candidate, always. NOT Ben's numbers. */
    @Test
    void theFallbackOffersOneCandidateAndDrawsNothing() {
        assertEquals(1, CandidateCascade.ONE.count(4, draws()));
        assertEquals(List.of(1.0), CandidateCascade.ONE.trueOdds());
    }
}
