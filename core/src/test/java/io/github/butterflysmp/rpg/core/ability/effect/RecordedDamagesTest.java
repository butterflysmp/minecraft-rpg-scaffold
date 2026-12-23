package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Update 7's Time Bomb, P2 (the seat, 2026-12-21). Ben: "Minimum 100 and scales with gearscore"; his answer "Only the
 * minimum scales": dealt = the larger of (100 x his own score / 100) and (what the body recorded, as recorded). The WHOLE
 * grid is executed (scores 100, 350 and the cap; sums 0, 99, 100, 349, 350, 351, 5000), never predicted: each cell's
 * expected value below is the floor or the sum, whichever is larger, with the floor read from GearScore itself.
 */
class RecordedDamagesTest {

    private static final int[] SCORES = {100, 350, GearScore.HARD_CAP};
    private static final double[] SUMS = {0, 99, 100, 349, 350, 351, 5000};

    @Test
    void theWholeGrid() {
        StringBuilder grid = new StringBuilder();
        for (int score : SCORES) {
            double floor = GearScore.scaledDamage(100, score);
            for (double sum : SUMS) {
                double dealt = RecordedDamages.dealt(100, score, sum);
                grid.append("GRID score=").append(score).append(" sum=").append(sum).append(" floor=").append(floor)
                        .append(" dealt=").append(dealt).append('\n');
                assertEquals(Math.max(floor, sum), dealt, "score " + score + " sum " + sum);
            }
        }
        System.out.print(grid);
        // THE GRID AS EXECUTED, 2026-12-21 (the GRID lines this test prints), pinned as literals so the check above is not
        // only the formula against itself. Rows: scores 100, 350, 500 (the cap); columns: sums 0, 99, 100, 349, 350, 351, 5000.
        double[][] executed = {
                {100, 100, 100, 349, 350, 351, 5000},
                {350, 350, 350, 350, 350, 351, 5000},
                {500, 500, 500, 500, 500, 500, 5000}};
        for (int i = 0; i < SCORES.length; i++) {
            for (int j = 0; j < SUMS.length; j++) {
                assertEquals(executed[i][j], RecordedDamages.dealt(100, SCORES[i], SUMS[j]), "score " + SCORES[i] + " sum " + SUMS[j]);
            }
        }
        // Ben's own example, at gear score 350: "body took 500, explosion deals 500; body took 200, explosion deals 350".
        assertEquals(500.0, RecordedDamages.dealt(100, 350, 500));
        assertEquals(350.0, RecordedDamages.dealt(100, 350, 200));
        // The floor at the baseline is the authored 100; the recorded sum is NEVER scaled.
        assertEquals(100.0, RecordedDamages.dealt(100, 100, 0));
        assertEquals(5000.0, RecordedDamages.dealt(100, 100, 5000));
        assertEquals(5000.0, RecordedDamages.dealt(100, 350, 5000), "not 17500: the sum is not scaled");
    }

    @Test
    void theCapClampsTheFloor() {
        assertEquals(GearScore.scaledDamage(100, GearScore.HARD_CAP), RecordedDamages.dealt(100, GearScore.HARD_CAP + 1000, 0),
                "a score past the cap prices as the cap (GearScore's own clamp)");
    }

    @Test
    void aSumThatIsNoNumberCountsAsNothing() {
        assertEquals(350.0, RecordedDamages.dealt(100, 350, Double.NaN));
        assertEquals(350.0, RecordedDamages.dealt(100, 350, -50));
    }

    @Test
    void theEffectRefusesABadFloorAndAnUnknownSumIsNaN() {
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.RecordedDamage(0, "fire"));
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.RecordedDamage(100, null));
        EffectSpec.RecordedDamage loaded = new EffectSpec.RecordedDamage(100, "fire");
        assertEquals(Double.NaN, loaded.recorded(), "as loaded: no sum yet");
        assertEquals(42.0, loaded.withRecorded(42.0).recorded());
        assertEquals(100.0, loaded.withRecorded(42.0).floor());
    }
}
