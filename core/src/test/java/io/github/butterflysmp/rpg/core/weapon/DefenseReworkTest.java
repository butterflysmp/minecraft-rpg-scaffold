package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE DEFENSE REWORK (Ben, 2026-12-20): "At gear score 400 a full set of any armor should be 4 times more effective than
 * it's 100 gearscore counter part." His design's rule, verbatim: "Per piece: Defense = (base + 25 + Protection) x
 * score/100 - 25", and "Set bonus Defense (Diamond +20, Netherite +40): multiplied by the set's average gear score / 100".
 *
 * <p><b>EVERY EXPECTED NUMBER HERE IS A LITERAL</b>, generated outside the code (a perl script over the same formula, kept
 * in the builder's scratch as p1-grid.pl), never by calling the expression under test. The authored Defense of each
 * piece is restated from {@code content/armor/*.yml}; {@code DefenseReworkContentTest} in {@code paper} holds the
 * content to these literals.
 *
 * <p>(A {@code record} is a class whose fields are fixed at construction; {@code Object[][]} rows let one table carry a
 * set's name beside its numbers.)
 */
class DefenseReworkTest {

    /** The scores every row is read at, in the order the expected columns are written. */
    private static final int[] SCORES = {100, 150, 250, 400, 500};

    /** {set, slot, authored Defense, Protection points, Defense at 100, 150, 250, 400, 500}. */
    private static final Object[][] GRID = {
            // leather
            {"leather", "HEAD", 5, 0, 5.0, 20.0, 50.0, 95.0, 125.0},
            {"leather", "HEAD", 5, 3, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"leather", "HEAD", 5, 6, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"leather", "HEAD", 5, 9, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"leather", "CHEST", 8, 0, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"leather", "CHEST", 8, 3, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"leather", "CHEST", 8, 6, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"leather", "CHEST", 8, 9, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"leather", "LEGS", 7, 0, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"leather", "LEGS", 7, 3, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"leather", "LEGS", 7, 6, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"leather", "LEGS", 7, 9, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"leather", "FEET", 4, 0, 4.0, 18.5, 47.5, 91.0, 120.0},
            {"leather", "FEET", 4, 3, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"leather", "FEET", 4, 6, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"leather", "FEET", 4, 9, 13.0, 32.0, 70.0, 127.0, 165.0},
            // golden
            {"golden", "HEAD", 5, 0, 5.0, 20.0, 50.0, 95.0, 125.0},
            {"golden", "HEAD", 5, 3, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"golden", "HEAD", 5, 6, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"golden", "HEAD", 5, 9, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"golden", "CHEST", 8, 0, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"golden", "CHEST", 8, 3, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"golden", "CHEST", 8, 6, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"golden", "CHEST", 8, 9, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"golden", "LEGS", 7, 0, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"golden", "LEGS", 7, 3, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"golden", "LEGS", 7, 6, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"golden", "LEGS", 7, 9, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"golden", "FEET", 4, 0, 4.0, 18.5, 47.5, 91.0, 120.0},
            {"golden", "FEET", 4, 3, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"golden", "FEET", 4, 6, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"golden", "FEET", 4, 9, 13.0, 32.0, 70.0, 127.0, 165.0},
            // copper
            {"copper", "HEAD", 5, 0, 5.0, 20.0, 50.0, 95.0, 125.0},
            {"copper", "HEAD", 5, 3, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"copper", "HEAD", 5, 6, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"copper", "HEAD", 5, 9, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"copper", "CHEST", 8, 0, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"copper", "CHEST", 8, 3, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"copper", "CHEST", 8, 6, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"copper", "CHEST", 8, 9, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"copper", "LEGS", 7, 0, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"copper", "LEGS", 7, 3, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"copper", "LEGS", 7, 6, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"copper", "LEGS", 7, 9, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"copper", "FEET", 4, 0, 4.0, 18.5, 47.5, 91.0, 120.0},
            {"copper", "FEET", 4, 3, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"copper", "FEET", 4, 6, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"copper", "FEET", 4, 9, 13.0, 32.0, 70.0, 127.0, 165.0},
            // chainmail
            {"chainmail", "HEAD", 5, 0, 5.0, 20.0, 50.0, 95.0, 125.0},
            {"chainmail", "HEAD", 5, 3, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"chainmail", "HEAD", 5, 6, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"chainmail", "HEAD", 5, 9, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"chainmail", "CHEST", 8, 0, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"chainmail", "CHEST", 8, 3, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"chainmail", "CHEST", 8, 6, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"chainmail", "CHEST", 8, 9, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"chainmail", "LEGS", 7, 0, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"chainmail", "LEGS", 7, 3, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"chainmail", "LEGS", 7, 6, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"chainmail", "LEGS", 7, 9, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"chainmail", "FEET", 4, 0, 4.0, 18.5, 47.5, 91.0, 120.0},
            {"chainmail", "FEET", 4, 3, 7.0, 23.0, 55.0, 103.0, 135.0},
            {"chainmail", "FEET", 4, 6, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"chainmail", "FEET", 4, 9, 13.0, 32.0, 70.0, 127.0, 165.0},
            // iron
            {"iron", "HEAD", 10, 0, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"iron", "HEAD", 10, 3, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"iron", "HEAD", 10, 6, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"iron", "HEAD", 10, 9, 19.0, 41.0, 85.0, 151.0, 195.0},
            {"iron", "CHEST", 16, 0, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"iron", "CHEST", 16, 3, 19.0, 41.0, 85.0, 151.0, 195.0},
            {"iron", "CHEST", 16, 6, 22.0, 45.5, 92.5, 163.0, 210.0},
            {"iron", "CHEST", 16, 9, 25.0, 50.0, 100.0, 175.0, 225.0},
            {"iron", "LEGS", 14, 0, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"iron", "LEGS", 14, 3, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"iron", "LEGS", 14, 6, 20.0, 42.5, 87.5, 155.0, 200.0},
            {"iron", "LEGS", 14, 9, 23.0, 47.0, 95.0, 167.0, 215.0},
            {"iron", "FEET", 8, 0, 8.0, 24.5, 57.5, 107.0, 140.0},
            {"iron", "FEET", 8, 3, 11.0, 29.0, 65.0, 119.0, 155.0},
            {"iron", "FEET", 8, 6, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"iron", "FEET", 8, 9, 17.0, 38.0, 80.0, 143.0, 185.0},
            // wither_rot
            {"wither_rot", "HEAD", 14, 0, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"wither_rot", "HEAD", 14, 3, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"wither_rot", "HEAD", 14, 6, 20.0, 42.5, 87.5, 155.0, 200.0},
            {"wither_rot", "HEAD", 14, 9, 23.0, 47.0, 95.0, 167.0, 215.0},
            {"wither_rot", "CHEST", 18, 0, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"wither_rot", "CHEST", 18, 3, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"wither_rot", "CHEST", 18, 6, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"wither_rot", "CHEST", 18, 9, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"wither_rot", "LEGS", 12, 0, 12.0, 30.5, 67.5, 123.0, 160.0},
            {"wither_rot", "LEGS", 12, 3, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"wither_rot", "LEGS", 12, 6, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"wither_rot", "LEGS", 12, 9, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"wither_rot", "FEET", 10, 0, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"wither_rot", "FEET", 10, 3, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"wither_rot", "FEET", 10, 6, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"wither_rot", "FEET", 10, 9, 19.0, 41.0, 85.0, 151.0, 195.0},
            // voidren
            {"voidren", "HEAD", 14, 0, 14.0, 33.5, 72.5, 131.0, 170.0},
            {"voidren", "HEAD", 14, 3, 17.0, 38.0, 80.0, 143.0, 185.0},
            {"voidren", "HEAD", 14, 6, 20.0, 42.5, 87.5, 155.0, 200.0},
            {"voidren", "HEAD", 14, 9, 23.0, 47.0, 95.0, 167.0, 215.0},
            {"voidren", "CHEST", 18, 0, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"voidren", "CHEST", 18, 3, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"voidren", "CHEST", 18, 6, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"voidren", "CHEST", 18, 9, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"voidren", "LEGS", 12, 0, 12.0, 30.5, 67.5, 123.0, 160.0},
            {"voidren", "LEGS", 12, 3, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"voidren", "LEGS", 12, 6, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"voidren", "LEGS", 12, 9, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"voidren", "FEET", 10, 0, 10.0, 27.5, 62.5, 115.0, 150.0},
            {"voidren", "FEET", 10, 3, 13.0, 32.0, 70.0, 127.0, 165.0},
            {"voidren", "FEET", 10, 6, 16.0, 36.5, 77.5, 139.0, 180.0},
            {"voidren", "FEET", 10, 9, 19.0, 41.0, 85.0, 151.0, 195.0},
            // diamond
            {"diamond", "HEAD", 15, 0, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"diamond", "HEAD", 15, 3, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"diamond", "HEAD", 15, 6, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"diamond", "HEAD", 15, 9, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"diamond", "CHEST", 24, 0, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"diamond", "CHEST", 24, 3, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"diamond", "CHEST", 24, 6, 30.0, 57.5, 112.5, 195.0, 250.0},
            {"diamond", "CHEST", 24, 9, 33.0, 62.0, 120.0, 207.0, 265.0},
            {"diamond", "LEGS", 21, 0, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"diamond", "LEGS", 21, 3, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"diamond", "LEGS", 21, 6, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"diamond", "LEGS", 21, 9, 30.0, 57.5, 112.5, 195.0, 250.0},
            {"diamond", "FEET", 12, 0, 12.0, 30.5, 67.5, 123.0, 160.0},
            {"diamond", "FEET", 12, 3, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"diamond", "FEET", 12, 6, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"diamond", "FEET", 12, 9, 21.0, 44.0, 90.0, 159.0, 205.0},
            // netherite
            {"netherite", "HEAD", 15, 0, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"netherite", "HEAD", 15, 3, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"netherite", "HEAD", 15, 6, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"netherite", "HEAD", 15, 9, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"netherite", "CHEST", 24, 0, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"netherite", "CHEST", 24, 3, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"netherite", "CHEST", 24, 6, 30.0, 57.5, 112.5, 195.0, 250.0},
            {"netherite", "CHEST", 24, 9, 33.0, 62.0, 120.0, 207.0, 265.0},
            {"netherite", "LEGS", 21, 0, 21.0, 44.0, 90.0, 159.0, 205.0},
            {"netherite", "LEGS", 21, 3, 24.0, 48.5, 97.5, 171.0, 220.0},
            {"netherite", "LEGS", 21, 6, 27.0, 53.0, 105.0, 183.0, 235.0},
            {"netherite", "LEGS", 21, 9, 30.0, 57.5, 112.5, 195.0, 250.0},
            {"netherite", "FEET", 12, 0, 12.0, 30.5, 67.5, 123.0, 160.0},
            {"netherite", "FEET", 12, 3, 15.0, 35.0, 75.0, 135.0, 175.0},
            {"netherite", "FEET", 12, 6, 18.0, 39.5, 82.5, 147.0, 190.0},
            {"netherite", "FEET", 12, 9, 21.0, 44.0, 90.0, 159.0, 205.0},
    };

    /** Ben's table, full set, no enchants, set bonus included: {set, total at 100, total at 400}. */
    private static final Object[][] BEN_TABLE = {
            {"leather", 24.0, 396.0}, {"golden", 24.0, 396.0}, {"copper", 24.0, 396.0}, {"chainmail", 24.0, 396.0},
            {"iron", 48.0, 492.0},
            {"wither_rot", 54.0, 516.0}, {"voidren", 54.0, 516.0},
            {"diamond", 92.0, 668.0},
            {"netherite", 112.0, 748.0},
    };

    private static double num(Object o) {
        return ((Number) o).doubleValue();
    }

    @Test
    void everyPieceOfEverySetAtEveryScoreAndProtectionReadsItsLiteral() {
        assertEquals(9 * 4 * 4, GRID.length, "nine sets, four pieces, four Protection levels");
        List<String> wrong = new ArrayList<>();
        for (Object[] row : GRID) {
            for (int i = 0; i < SCORES.length; i++) {
                double got = GearScore.armorDefense(num(row[2]), num(row[3]), SCORES[i]);
                if (got != num(row[4 + i])) {
                    wrong.add(row[0] + " " + row[1] + " P" + row[3] + " @" + SCORES[i] + ": expected " + row[4 + i]
                            + ", got " + got);
                }
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
    }

    /** "A piece at score 100 equals today's number for every piece": today's rule was authored + Protection. */
    @Test
    void atScore100EveryPieceIsTodaysNumberAuthoredPlusProtection() {
        for (Object[] row : GRID) {
            double today = num(row[2]) + num(row[3]);
            assertEquals(today, GearScore.armorDefense(num(row[2]), num(row[3]), 100), 0.0, row[0] + " " + row[1]);
            assertEquals(today, num(row[4]), 0.0, "the literal itself: " + row[0] + " " + row[1]);
        }
    }

    /** Ben's two worked numbers: Protection +9 at score 100 is +36 at score 400. */
    @Test
    void protectionScalesWithThePiecesScore() {
        assertEquals(9.0, GearScore.protectionOnPiece(9, 100), 0.0);
        assertEquals(36.0, GearScore.protectionOnPiece(9, 400), 0.0);
        assertEquals(13.5, GearScore.protectionOnPiece(9, 150), 0.0);
        assertEquals(3.0, GearScore.protectionOnPiece(3, 100), 0.0);
        assertEquals(12.0, GearScore.protectionOnPiece(3, 400), 0.0);
        // And it is exactly what Protection adds to the piece's Defense at that score.
        assertEquals(36.0, GearScore.armorDefense(15, 9, 400) - GearScore.armorDefense(15, 0, 400), 0.0);
        // The score is clamped on the way in, as every other door of GearScore.
        assertEquals(9.0, GearScore.protectionOnPiece(9, 0), 0.0);
        assertEquals(45.0, GearScore.protectionOnPiece(9, 9000), 0.0);
    }

    /** The diamond helmet docs/PLAYTEST.md names: 135 at 400, 171 with Protection III. */
    @Test
    void theDiamondHelmetAt400Reads135And171WithProtectionIII() {
        assertEquals(135.0, GearScore.armorDefense(15, 0, 400), 0.0);
        assertEquals(171.0, GearScore.armorDefense(15, 9, 400), 0.0);
    }

    /** "+25 Defense per 100 gear score above 100", the one named constant. */
    @Test
    void theStepIs25() {
        assertEquals(25.0, GearScore.ARMOR_DEFENSE_STEP, 0.0);
        // A piece with authored 0 and no Protection gains the step per 100 above 100 ... only through its own score.
        assertEquals(25.0, GearScore.armorDefense(0, 0, 200), 0.0);
    }

    // ----------------------------------------------------------------------------------------- D4: the elytra

    /**
     * D4: a piece with no score and no authored Defense (the elytra) reads its Protection and nothing else, exactly as
     * today. And a piece that DECLARES itself unscored reads {@link GearScore#ABSENT} whatever its PDC holds, so a
     * hand-stamped elytra cannot pick up the step it would otherwise earn.
     */
    @Test
    void theElytraReadsItsProtectionAnd0() {
        int elytraScore = GearScore.pieceScore(true, OptionalInt.empty());
        assertEquals(GearScore.ABSENT, elytraScore);
        assertEquals(0.0, GearScore.armorDefense(0, 0, elytraScore), 0.0, "no Protection: 0, as today");
        assertEquals(3.0, GearScore.armorDefense(0, 3, elytraScore), 0.0, "Protection I: 3, as today");
        assertEquals(9.0, GearScore.armorDefense(0, 9, elytraScore), 0.0, "Protection III: 9, as today");

        int stamped = GearScore.pieceScore(true, OptionalInt.of(400));
        assertEquals(GearScore.ABSENT, stamped, "a hand-stamped elytra still reads as unscored");
        assertEquals(9.0, GearScore.armorDefense(0, 9, stamped), 0.0);

        assertEquals(400, GearScore.pieceScore(false, OptionalInt.of(400)), "a scored piece reads its stamp");
        assertEquals(GearScore.ABSENT, GearScore.pieceScore(false, OptionalInt.empty()), "an unstamped one reads 100");
        assertEquals(GearScore.HARD_CAP, GearScore.pieceScore(false, OptionalInt.of(9000)), "and the stamp is clamped");
    }

    // ----------------------------------------------------------------------------------------- the sets

    private static final Map<String, double[]> AUTHORED = Map.of(
            "leather", new double[]{5, 8, 7, 4}, "golden", new double[]{5, 8, 7, 4},
            "copper", new double[]{5, 8, 7, 4}, "chainmail", new double[]{5, 8, 7, 4},
            "iron", new double[]{10, 16, 14, 8},
            "wither_rot", new double[]{14, 18, 12, 10}, "voidren", new double[]{14, 18, 12, 10},
            "diamond", new double[]{15, 24, 21, 12}, "netherite", new double[]{15, 24, 21, 12});

    /**
     * Each set's 4-piece bonus as authored, where it is a plain number. Wither Rot's strikes and Voidren's summon carry
     * no Defense and no number this reaches, so they are left out rather than built.
     */
    private static List<ArmorSetBonus> bonusOf(String set) {
        return switch (set) {
            case "leather" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2));
            case "golden" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.MANA_REGEN, 2));
            case "copper" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1));
            case "chainmail" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50));
            case "iron" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100));
            case "diamond" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 20));
            case "netherite" -> List.of(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 40));
            default -> List.of();
        };
    }

    private static Map<ArmorSlot, ArmorSetDecision.Worn> wearing(String set, int... scores) {
        Map<ArmorSlot, ArmorSetDecision.Worn> w = new EnumMap<>(ArmorSlot.class);
        for (ArmorSlot slot : ArmorSlot.values()) {
            String id = set + "_" + slot.name().toLowerCase(java.util.Locale.ROOT);
            ArmorDefinition piece = new ArmorDefinition(id, id, Rarity.COMMON, id, slot,
                    AUTHORED.get(set)[slot.ordinal()], List.of(), Optional.empty(), Optional.of(set), bonusOf(set));
            w.put(slot, new ArmorSetDecision.Worn(Optional.of(piece), false, scores[slot.ordinal()]));
        }
        return w;
    }

    /** What a full set adds to the Defense stat: the four pieces by the piece rule, plus the set's Defense source. */
    private static double fullSet(String set, int score) {
        double total = 0;
        for (ArmorSlot slot : ArmorSlot.values()) total += GearScore.armorDefense(AUTHORED.get(set)[slot.ordinal()], 0, score);
        var c = ArmorSetContributions.of(ArmorSetDecision.active(wearing(set, score, score, score, score)));
        return total + c.sources(AccessoryStat.DEFENSE).values().stream().mapToDouble(Double::doubleValue).sum();
    }

    @Test
    void bensTableEveryFullSetAt100And400() {
        for (Object[] row : BEN_TABLE) {
            String set = (String) row[0];
            assertEquals(num(row[1]), fullSet(set, 100), 0.0, set + " at 100");
            assertEquals(num(row[2]), fullSet(set, 400), 0.0, set + " at 400");
        }
    }

    /** Ben's goal, EXECUTED for every set: (100 + Defense at 400) is exactly four times (100 + Defense at 100). */
    @Test
    void everyFullSetIsExactlyFourTimesAsEffectiveAt400() {
        for (Object[] row : BEN_TABLE) {
            String set = (String) row[0];
            double at100 = fullSet(set, 100);
            double at400 = fullSet(set, 400);
            assertEquals(4 * (100 + at100), 100 + at400, 0.0, set);
            assertTrue((100 + at400) == 4 * (100 + at100), set + ": exactly, with no tolerance");
        }
    }

    /** The set's Defense bonus: the average of its worn pieces' scores over 100. 100, 200, 300, 400 average 250: 2.5x. */
    @Test
    void theSetBonusScalesByTheAverageOfItsPiecesScores() {
        var diamond = ArmorSetContributions.of(ArmorSetDecision.active(wearing("diamond", 100, 200, 300, 400)));
        assertEquals(Map.of("armorset:diamond", 50.0), diamond.sources(AccessoryStat.DEFENSE));
        var netherite = ArmorSetContributions.of(ArmorSetDecision.active(wearing("netherite", 400, 400, 400, 100)));
        assertEquals(Map.of("armorset:netherite", 130.0), netherite.sources(AccessoryStat.DEFENSE), "40 x 325 / 100");
        var odd = ArmorSetContributions.of(ArmorSetDecision.active(wearing("diamond", 101, 100, 100, 100)));
        assertEquals(Map.of("armorset:diamond", 20.05), odd.sources(AccessoryStat.DEFENSE), "no rounding: 20 x 100.25 / 100");
        assertEquals(Map.of("armorset:diamond", 80.0), ArmorSetContributions.of(ArmorSetDecision.active(
                wearing("diamond", 400, 400, 400, 400))).sources(AccessoryStat.DEFENSE));
        assertEquals(Map.of("armorset:netherite", 160.0), ArmorSetContributions.of(ArmorSetDecision.active(
                wearing("netherite", 400, 400, 400, 400))).sources(AccessoryStat.DEFENSE));
    }

    /** Only DEFENSE scales. Iron's +100 Max Health (Ben: "No, keep +100") and the regens are untouched at 400. */
    @Test
    void noOtherSetBonusScales() {
        var iron = ArmorSetContributions.of(ArmorSetDecision.active(wearing("iron", 400, 400, 400, 400)));
        assertEquals(Map.of("armorset:iron", 100.0), iron.sources(AccessoryStat.MAX_HEALTH));
        var leather = ArmorSetContributions.of(ArmorSetDecision.active(wearing("leather", 400, 400, 400, 400)));
        assertEquals(Map.of("armorset:leather", 0.4), leather.sources(AccessoryStat.HEALTH_REGEN));
        var golden = ArmorSetContributions.of(ArmorSetDecision.active(wearing("golden", 400, 400, 400, 400)));
        assertEquals(Map.of("armorset:golden", 2.0), golden.sources(AccessoryStat.MANA_REGEN));
        var copper = ArmorSetContributions.of(ArmorSetDecision.active(wearing("copper", 400, 400, 400, 400)));
        assertEquals(List.of(1), copper.summonGrants());
        var chainmail = ArmorSetContributions.of(ArmorSetDecision.active(wearing("chainmail", 400, 400, 400, 400)));
        assertEquals(Map.of("armorset:chainmail", 50.0), chainmail.reloadPercent());
    }

    /** The active set carries its pieces' scores, and a Worn built the old way reads 100. */
    @Test
    void theActiveSetCarriesItsPiecesScores() {
        var active = ArmorSetDecision.active(wearing("diamond", 100, 200, 300, 400));
        assertEquals(List.of(100, 200, 300, 400), active.get(0).scores());
        assertEquals(250.0, active.get(0).averageScore(), 0.0);
        assertEquals(GearScore.ABSENT, new ArmorSetDecision.Worn(Optional.empty(), false).score());
        assertEquals(GearScore.HARD_CAP, new ArmorSetDecision.Worn(Optional.empty(), false, 9000).score(), "clamped");
    }

    /**
     * The static set-bonus line shows a Defense entry's AUTHORED number and Ben's words (Ben, 2026-12-20: "Base number,
     * with words (Recommended)"). The line knows no score, so it is the same on every piece; the STAT still multiplies by
     * the set's average score ({@code theSetBonusScalesByTheAverageOfItsPiecesScores}).
     */
    @Test
    void theSetBonusLineShowsTheBaseNumberWithBensWords() {
        assertEquals("+20 Defense, scales with gear score",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 20)));
        assertEquals("+40 Defense, scales with gear score",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 40)));
        assertEquals(", scales with gear score", ArmorLoreLines.SCALES_WITH_GEAR_SCORE, "ONE named constant");
        assertEquals("+100 Max Health",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100)), "no suffix");
        assertEquals("+1 Max Summons",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1)), "no suffix");
    }
}
