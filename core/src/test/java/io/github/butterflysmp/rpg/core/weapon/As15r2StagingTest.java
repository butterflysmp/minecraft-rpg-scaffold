package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AS15R2 (GATE-armor-sets.md, 2026-11-26): the two numbers its trace rests on, EXECUTED rather than derived. AS15R missed on
 * staging twice; these are the steps a third miss would hide in.
 */
class As15r2StagingTest {

    /**
     * `rpg playerxp set @s 3 levels` writes {@code PlayerLevel.totalForLevel(3)} (READ: XpGrant), and the recipe screen asks
     * {@code effectiveLevel(lifetimeXp) >= 3} (READ: NexusScreens.refusal, NexusStationGate.unlocked). Level 1, AS15R's, is
     * the control that fails the same gate.
     */
    @Test
    void threeLevelsOpenTheRecipeScreenAndOneDoesNot() {
        assertEquals(3, PlayerLevel.effectiveLevel(PlayerLevel.totalForLevel(3)));
        assertTrue(PlayerLevel.effectiveLevel(PlayerLevel.totalForLevel(3)) >= 3);
        assertTrue(PlayerLevel.effectiveLevel(PlayerLevel.totalForLevel(1)) < 3, "control: AS15R's level 1 is locked out");
    }

    /**
     * The crafted helmet's score is ROLLED from his gear score (READ: GearScoreItems.stampOnAcquire): five seats since 2026-12-12, six slots before. With all
     * empty (the row clears his armour and holds only ingots) the average is 0, and EVERY draw floors to 100. EXECUTED: one
     * worn piece at 200 does NOT move it (a number of 40 still floors; 33 over six slots until 2026-12-12), but four at 200 do, which is why the row clears
     * the four armour slots rather than trusting that he wears little.
     */
    @Test
    void aBarePlayersCraftedPieceScoresOneHundredOnEveryDraw() {
        int average = GearScore.averageOf(new int[] {0, 0, 0, 0, 0});
        assertEquals(0, average);
        for (int i = 0; i < 1000; i++) {
            assertEquals(100, GearScore.roll(average, GearScoreBand.SPREAD, GearScoreBand.SKEW, i / 1000.0), "draw " + i);
        }
        assertEquals(100, GearScore.roll(GearScore.averageOf(new int[] {200, 0, 0, 0, 0}),
                GearScoreBand.SPREAD, GearScoreBand.SKEW, 0.999), "one worn piece at 200: still 100");
        assertTrue(GearScore.roll(GearScore.averageOf(new int[] {200, 200, 200, 200, 0}),
                GearScoreBand.SPREAD, GearScoreBand.SKEW, 0.999) > 100, "control: four worn pieces at 200 move the roll");
    }
}
