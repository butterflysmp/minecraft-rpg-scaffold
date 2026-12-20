package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The whole of the gear-score arithmetic, at the two-second loop.
 *
 * <h2>NO FIXTURE HERE STAGES TWO EQUAL QUANTITIES, DELIBERATELY</h2>
 *
 * CLAUDE.md's collision rule: <i>"two expected values that collide cannot detect a transposition
 * between them."</i> So the scores below are {@code 175}, {@code 250}, {@code 340}, {@code 380} --
 * never {@code 100} against {@code 200}, and never a score equal to an authored damage. A row staged
 * at 100 against 200 survives a mutation that doubles instead of scaling; these do not.
 *
 * <p><b>The one collision that cannot be staged around is named in {@code GearScore}'s own javadoc</b>
 * -- {@code BASELINE}, {@code MIN} and {@code ABSENT} are all 100, so no row here can tell them apart.
 * That is recorded rather than worked around, because there is no staging that separates them.
 *
 * <h2>FLOATING POINT IS MEASURED, NOT PREDICTED</h2>
 *
 * The scaled figures are asserted with a delta except where the value is exactly representable
 * ({@code 19 * 250 / 100 = 47.5}), and the ratio claim is asserted as a CROSS-MULTIPLICATION rather
 * than as a division, which has no rounding to get wrong.
 */
class GearScoreTest {

    // --- the constants and the two clamps -----------------------------------------------------

    /**
     * The range, asserted as values rather than as relationships.
     *
     * <p>Ordering assertions ({@code MIN < SOFT_CAP < HARD_CAP}) would survive every one of them
     * moving together, which is the change most likely to be made by accident.
     */
    @Test
    void theRangeIsOneHundredToFourHundredToFiveHundred() {
        assertEquals(100, GearScore.MIN);
        assertEquals(400, GearScore.SOFT_CAP);
        assertEquals(500, GearScore.HARD_CAP);
        assertEquals(100, GearScore.BASELINE, "GS 100 is the game as it plays today");
        assertEquals(100, GearScore.ABSENT, "no stamp means baseline, not zero");
        assertEquals(5, GearScore.SEATS, "five seats since 2026-12-12; six slots until then");
    }

    @Test
    void theReadClampStopsAtTheHARDCapAndTheFloor() {
        assertEquals(340, GearScore.clamp(340), "an ordinary score passes through untouched");
        assertEquals(100, GearScore.clamp(16), "there is no score below 100");
        assertEquals(100, GearScore.clamp(-9000), "nor a negative one off a hand-edited PDC");
        assertEquals(500, GearScore.clamp(9000), "and none above the hard cap");
        assertEquals(450, GearScore.clamp(450),
                "401..500 is the activity tier -- reachable by the READ clamp, so a value that"
                        + " arrives there is not destroyed, even though nothing can roll it yet");
    }

    /**
     * *** THE DROP CLAMP IS 400, AND IT IS A DIFFERENT CEILING FROM THE READ CLAMP'S 500. ***
     *
     * <p>This is the row the {@code MUT-SOFTCAP} mutation reddens. Collapsing the two clamps would let
     * a drop roll into the activity tier, which does not exist yet -- and it would look like a
     * simplification.
     */
    @Test
    void theDropClampStopsAtTheSOFTCapWhereTheReadClampWouldNot() {
        assertEquals(400, GearScore.clampDrop(450),
                "a DROP clamps at 400 -- 401..500 is activity-based and does not exist yet");
        assertEquals(450, GearScore.clamp(450),
                "while the same value read off an item is kept. TWO CEILINGS, TWO RULINGS.");
        assertEquals(340, GearScore.clampDrop(340));
        assertEquals(100, GearScore.clampDrop(16));
    }

    // --- absence -------------------------------------------------------------------------------

    /**
     * *** THE ABSENT=100 CLAIM, IN THE ONLY PLACE A TEST CAN REACH IT. ***
     *
     * <p>Whether a REAL item minted before this slice still deals yesterday's damage cannot be
     * witnessed by any test in any module -- no unit test can construct an {@code ItemStack}. This row
     * asserts the ARITHMETIC half; {@code GATE-gearscore.md} row 2 is the only witness to the other.
     */
    @Test
    void anUnstampedItemReadsAsTheBaselineRatherThanZero() {
        assertEquals(100, GearScore.orAbsent(OptionalInt.empty()),
                "NO STAMP MEANS 100. Zero here would make every item minted before this slice deal"
                        + " nothing, silently, on the first reconcile after the update.");
        assertEquals(340, GearScore.orAbsent(OptionalInt.of(340)));
        assertEquals(500, GearScore.orAbsent(OptionalInt.of(9000)),
                "a present value is still clamped -- present does not mean sane");
        assertEquals(100, GearScore.orAbsent(OptionalInt.of(-5)));
    }

    /** An unstamped item scales nothing at all, which is the whole of "no migration". */
    @Test
    void anUnstampedItemScalesNothing() {
        double authored = 19.0;
        assertEquals(authored, GearScore.scaledDamage(authored, GearScore.ABSENT), 0.0,
                "GS 100 is the identity. If this is not exact, every existing weapon changes.");
        // THE DEFENSE REWORK (Ben, 2026-12-20): armour reads GearScore.armorDefense, which at ABSENT is authored + Protection.
        assertEquals(8.0, GearScore.armorDefense(8.0, 0, GearScore.ABSENT), 0.0);
    }

    // --- the scale -----------------------------------------------------------------------------

    @Test
    void damageScalesLinearlyFromTheBaseline() {
        assertEquals(47.5, GearScore.scaledDamage(19.0, 250), 0.0, "19 * 250 / 100, exactly");
        assertEquals(95.0, GearScore.scaledDamage(19.0, 500), 0.0, "the hard cap is 5x");
        assertEquals(76.0, GearScore.scaledDamage(19.0, 400), 0.0, "the soft cap is 4x");
    }

    /**
     * *** THE RATIO CLAIM: TWO SCORES OF ONE DEFINITION DEAL DAMAGE IN THE RATIO OF THEIR SCORES. ***
     *
     * <p>The unit half of {@code GATE-gearscore.md} row 1. Staged at {@code 175} and {@code 340} --
     * not 100 against 200, and neither a multiple of the other -- so a mutation that doubles, halves
     * or squares cannot satisfy it by coincidence.
     *
     * <p>Asserted as a CROSS-MULTIPLICATION: {@code low * 340 == high * 175} has no division and
     * therefore no rounding to predict.
     */
    @Test
    void twoScoresOfOneDefinitionDealDamageInTheRatioOfTheirScores() {
        double authored = 19.0;
        double low = GearScore.scaledDamage(authored, 175);
        double high = GearScore.scaledDamage(authored, 340);

        assertEquals(low * 340.0, high * 175.0, 1e-9,
                "the ratio of the damages is the ratio of the scores");
        assertTrue(high > low, "and the higher score is the harder hit");
    }

    @Test
    void defenseScalesByBensRuleNotByDamagesArithmetic() {
        // RESTATED 2026-12-20 (the Defense rework). Until then armour Defense scaled by the same arithmetic as damage,
        // 8 at 340 reading 27.2. Ben: "Per piece: Defense = (base + 25 + Protection) x score/100 - 25", so 8 at 340 is
        // (8 + 25) x 3.4 - 25 = 87.2. Damage is unchanged.
        assertEquals(87.2, GearScore.armorDefense(8.0, 0, 340), 1e-9);
        assertEquals(27.2, GearScore.scaledDamage(8.0, 340), 1e-9, "the weapon side is untouched");
    }

    /** A hand-edited PDC can neither zero a weapon nor push it past the ceiling. */
    @Test
    void anAbsurdStampCannotZeroOrInflateAnItem() {
        assertEquals(19.0, GearScore.scaledDamage(19.0, 0), 0.0, "clamped up to the floor, not zeroed");
        assertEquals(19.0, GearScore.scaledDamage(19.0, -9000), 0.0);
        assertEquals(95.0, GearScore.scaledDamage(19.0, 9000), 0.0, "and capped at 5x, not 90x");
    }

    // --- what carries a score ------------------------------------------------------------------

    /**
     * *** TOOLS DO NOT CARRY A SCORE. THE ROW THE {@code MUT-TOOLS} MUTATION REDDENS. ***
     *
     * <p>A pickaxe must never become one of the top two and raise a drop level without contributing
     * anything to a fight. Before this predicate lived in core the only witness was a boot.
     */
    @Test
    void weaponsArmourAndShieldsScoreAndToolsDoNot() {
        assertTrue(GearScore.scoreable(GearClass.MELEE));
        assertTrue(GearScore.scoreable(GearClass.RANGER));
        assertTrue(GearScore.scoreable(GearClass.MAGE));
        assertTrue(GearScore.scoreable(GearClass.SUMMONER), "Ben, 2026-11-24: summon weapons scale with gear score");
        assertTrue(GearScore.scoreable(GearClass.SHIELD));
        assertTrue(GearScore.scoreable(GearClass.ARMOR));

        assertFalse(GearScore.scoreable(GearClass.TOOL),
                "A PICKAXE IS NOT GEAR. Admitting it lets a mining tool raise the level of every"
                        + " drop the player takes, contributing nothing to a fight.");
    }

    /** An item that is none of ours has no kind, and no score. */
    @Test
    void anItemOfNoKindScoresNothing() {
        assertFalse(GearScore.scoreable(null));
    }

    /**
     * Every {@link GearClass} is answered -- so a fifth constant cannot slip through as a default.
     *
     * <p>The switch has no default arm, so this row cannot fail by throwing; what it guards is that
     * nobody ADDS one. It walks {@code values()} rather than naming five, which is the one shape that
     * keeps covering a sixth constant the day it lands.
     */
    @Test
    void everyGearClassIsAnsweredWithoutADefaultArm() {
        int scoring = 0;
        for (GearClass kind : GearClass.values()) {
            if (GearScore.scoreable(kind)) scoring++;
        }
        assertEquals(GearClass.values().length - 2, scoring,
                "exactly two kinds -- TOOL and ACCESSORY -- are refused. A new GearClass arriving as"
                        + " a silent yes or no is what the missing default arm exists to stop.");
    }

    /** Ruling A4: v1 accessories take no part in gear score. */
    @Test
    void accessoriesDoNotScore() {
        assertFalse(GearScore.scoreable(GearClass.ACCESSORY),
                "A4 -- an accessory carries no gear score in v1");
        // Mutation: ACCESSORY -> true in GearScore.scoreable -> reddens.
    }

    /**
     * *** THE COMPOSED DOOR: KIND AND INSTANCE, BOTH ASKED. ***
     *
     * <p>The truth table is four cells and all four are staged, because the interesting one is
     * {@code (MELEE, true)} -- a fighting class that declares itself unscored. That is
     * {@code volley_stone}, and it is the only cell the kind-level rule alone gets wrong.
     */
    @Test
    void aFightingClassThatDECLARESItselfUnscoredDoesNotCarryAScore() {
        assertTrue(GearScore.carriesScore(GearClass.MELEE, false),
                "an ordinary weapon scores");
        assertFalse(GearScore.carriesScore(GearClass.MELEE, true),
                "A DECLARED EXCEPTION BEATS ITS KIND. volley_stone presents a fighting class and"
                        + " carries no score; if this returns true the stone re-enters the top two"
                        + " and raises every drop the player takes while contributing nothing.");
        assertFalse(GearScore.carriesScore(GearClass.TOOL, false),
                "a pickaxe still does not score, declaration or not");
        assertFalse(GearScore.carriesScore(GearClass.TOOL, true),
                "and the two refusals do not cancel out");
        assertFalse(GearScore.carriesScore(null, false),
                "an item that is none of ours scores nothing, same as the kind-level door");
    }

    /**
     * *** THE COMPOSED DOOR IS EXHAUSTIVE TOO, AND THIS IS THE SIBLING OF THE ROW ABOVE IT. ***
     *
     * <p>{@code everyGearClassIsAnsweredWithoutADefaultArm} walks {@code GearClass.values()} for the
     * kind-level door. Adding a second door without a second walk would leave a new
     * {@link GearClass} answered by one and not the other.
     *
     * <p><b>It also pins that the declaration is not merely consulted but DECISIVE</b>: with
     * {@code declaredUnscored} true, NOTHING scores, whatever its kind.
     */
    @Test
    void theComposedDoorAnswersEveryGearClassAndADeclarationOverridesAllOfThem() {
        int scoringWhenNotDeclared = 0;
        int scoringWhenDeclared = 0;
        for (GearClass kind : GearClass.values()) {
            if (GearScore.carriesScore(kind, false)) scoringWhenNotDeclared++;
            if (GearScore.carriesScore(kind, true)) scoringWhenDeclared++;
        }
        assertEquals(GearClass.values().length - 2, scoringWhenNotDeclared,
                "undeclared, the composed door must agree with the kind-level one exactly -- if these"
                        + " diverge there are two rules about scoring and one of them will be forgotten");
        assertEquals(0, scoringWhenDeclared,
                "A DECLARATION IS DECISIVE FOR EVERY KIND. Any non-zero here means some class can"
                        + " out-rank its own content file.");
    }
    // --- the five seats (Ben, 2026-12-12: "4 pieces of armor and 1 weapon") ------------------
    //
    // Replaced, 2026-12-12, the hand-pool rows (theTwoHighestHandsCountAndTheRestDoNot,
    // aShorterHandPoolPadsWithEmptyRatherThanShrinkingTheDenominator, theHandPoolIsNotReorderedByReadingIt)
    // and the six-slot assembly rows, whose methods (topTwo, sixSlots) are gone with the rule.
    //
    // CORE HAS NO "WHERE IT SITS", BY CONSTRUCTION. A Carried is a kind, a definition's slot, a
    // declaration and a stamp: the paper walk hands worn and carried items over in ONE list, so a
    // carried piece and a worn one are the same input here, and these rows stage both as list entries.

    private static GearScore.Carried weapon(int score) {
        return new GearScore.Carried(GearScore.Kind.WEAPON, null, false, OptionalInt.of(score));
    }

    private static GearScore.Carried armor(ArmorSlot slot, int score) {
        return new GearScore.Carried(GearScore.Kind.ARMOR, slot, false, OptionalInt.of(score));
    }

    private static GearScore.Carried of(GearScore.Kind kind, int score) {
        return new GearScore.Carried(kind, null, false, OptionalInt.of(score));
    }

    private static int numberOf(GearScore.Carried... carried) {
        return GearScore.averageOf(GearScore.bestFive(List.of(carried)));
    }

    /** Five seats, in the order the array is read, and the denominator is their count. */
    @Test
    void thereAreFiveSeatsAndTheDenominatorIsTheirCount() {
        assertEquals(5, GearScore.SEATS);
        assertEquals(GearScore.Seat.values().length, GearScore.SEATS);
        assertEquals(List.of(GearScore.Seat.HELMET, GearScore.Seat.CHESTPLATE, GearScore.Seat.LEGGINGS,
                GearScore.Seat.BOOTS, GearScore.Seat.WEAPON), List.of(GearScore.Seat.values()));
    }

    /**
     * *** ONE BASELINE WEAPON AND NOTHING ELSE READS 20. THE ROW THE DIVISOR-BACK-TO-6 MUTATION REDDENS. ***
     *
     * <p>{@code 100 / 5 = 20}. Until 2026-12-12 it was {@code 100 / 6 = 16}
     * ({@code aNewPlayerHoldingOneBaselineSwordAveragesSixteen}). Skipping the four empty seats would
     * read 100.
     */
    @Test
    void oneBaselineWeaponAndNothingElseReadsTwenty() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 100}, GearScore.bestFive(List.of(weapon(100))));
        assertEquals(20, numberOf(weapon(100)),
                "100 / 5 = 20. AN EMPTY SEAT COUNTS 0, ALWAYS -- there is no threshold rule.");
    }

    /**
     * *** THE BEST OF SEVERAL WEAPONS, AND ONLY ONE. THE SECOND-WEAPON MUTATION'S ROW. ***
     *
     * <p>Staged with the winner in the middle, so neither "first" nor "last" passes, and with three
     * different scores, so a sum (765), a top two (590) or a mean cannot coincide with 340.
     */
    @Test
    void theBestOfSeveralWeaponsFillsTheWeaponSeatAndTheRestAddNothing() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 340},
                GearScore.bestFive(List.of(weapon(175), weapon(340), weapon(250))));
        assertEquals(68, numberOf(weapon(175), weapon(340), weapon(250)), "340 / 5 = 68");
    }

    /** A piece of armour fills the seat of its OWN DEFINITION'S slot, whichever list entry it is. */
    @Test
    void anArmourPieceFillsItsDefinitionsSeat() {
        assertArrayEquals(new int[] {250, 0, 0, 0, 0}, GearScore.bestFive(List.of(armor(ArmorSlot.HEAD, 250))));
        assertArrayEquals(new int[] {0, 250, 0, 0, 0}, GearScore.bestFive(List.of(armor(ArmorSlot.CHEST, 250))));
        assertArrayEquals(new int[] {0, 0, 250, 0, 0}, GearScore.bestFive(List.of(armor(ArmorSlot.LEGS, 250))));
        assertArrayEquals(new int[] {0, 0, 0, 250, 0}, GearScore.bestFive(List.of(armor(ArmorSlot.FEET, 250))));
        assertEquals(50, numberOf(armor(ArmorSlot.HEAD, 250)),
                "an armour piece CARRIED and not worn counts: the walk hands it over like a worn one");
    }

    /**
     * A carried piece beats a worn one of the same kind when it is higher, in either order -- the
     * list's order is the walk's business and must not change the answer.
     */
    @Test
    void theHigherOfTwoPiecesOfOneKindWinsInEitherOrder() {
        int[] wornFirst = GearScore.bestFive(List.of(armor(ArmorSlot.CHEST, 175), armor(ArmorSlot.CHEST, 340)));
        int[] carriedFirst = GearScore.bestFive(List.of(armor(ArmorSlot.CHEST, 340), armor(ArmorSlot.CHEST, 175)));
        assertArrayEquals(new int[] {0, 340, 0, 0, 0}, wornFirst);
        assertArrayEquals(new int[] {0, 340, 0, 0, 0}, carriedFirst);
    }

    /** Two helmets fill ONE seat, not two: the second does not spill into an empty armour seat. */
    @Test
    void twoHelmetsFillOneSeatNotTwo() {
        assertArrayEquals(new int[] {340, 0, 0, 0, 0},
                GearScore.bestFive(List.of(armor(ArmorSlot.HEAD, 175), armor(ArmorSlot.HEAD, 340))));
        assertEquals(68, numberOf(armor(ArmorSlot.HEAD, 175), armor(ArmorSlot.HEAD, 340)), "340 / 5, not 515 / 5");
    }

    /**
     * *** A SHIELD, A TOOL, AN ACCESSORY AND AN UNSCORED WEAPON EACH ADD NOTHING. THE SHIELD
     * MUTATION'S ROW. ***
     *
     * <p>Each is staged ABOVE the real weapon beside it (380 against 250), so one admitted to the
     * weapon seat moves it, and one admitted anywhere moves the number off 50.
     */
    @Test
    void aShieldAToolAnAccessoryAndAnUnscoredWeaponEachAddNothing() {
        GearScore.Carried shield = of(GearScore.Kind.SHIELD, 380);
        GearScore.Carried tool = of(GearScore.Kind.TOOL, 380);
        GearScore.Carried accessory = of(GearScore.Kind.ACCESSORY, 380);
        GearScore.Carried unscored = new GearScore.Carried(GearScore.Kind.WEAPON, null, true, OptionalInt.of(380));

        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(shield)),
                "Ben, 2026-12-12: \"4 pieces of armor and 1 weapon\" -- a shield is no longer a candidate");
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(tool)), "a pickaxe is not gear");
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(accessory)), "ruling A4");
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(unscored)),
                "a declaration of no score is decisive");

        assertArrayEquals(new int[] {0, 0, 0, 0, 250},
                GearScore.bestFive(List.of(shield, tool, weapon(250), accessory, unscored)));
        assertEquals(50, numberOf(shield, tool, weapon(250), accessory, unscored), "250 / 5, and nothing else");
    }

    /** A declaration of no score is decisive on armour too, and an item that is none of ours fills nothing. */
    @Test
    void aDeclaredPieceAndAnItemOfNoKindFillNothing() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(
                new GearScore.Carried(GearScore.Kind.ARMOR, ArmorSlot.HEAD, true, OptionalInt.of(250)),
                new GearScore.Carried(null, null, false, OptionalInt.of(250)))));
    }

    /**
     * An unstamped piece of ours reads {@link GearScore#ABSENT}, 100 -- our gear minted before the
     * stamp, at the bottom of the ladder. Not 0, which is what a seat with nothing of ours reads.
     */
    @Test
    void anUnstampedPieceOfOursReadsOneHundred() {
        assertArrayEquals(new int[] {0, 0, 0, 100, 0}, GearScore.bestFive(List.of(
                new GearScore.Carried(GearScore.Kind.ARMOR, ArmorSlot.FEET, false, OptionalInt.empty()))));
        assertArrayEquals(new int[] {0, 0, 0, 0, 100}, GearScore.bestFive(List.of(
                new GearScore.Carried(GearScore.Kind.WEAPON, null, false, null))),
                "a null stamp is read as empty, not as a crash");
    }

    /** All five seats full, each a different score: 340 + 250 + 175 + 120 + 380 = 1265, / 5 = 253. */
    @Test
    void allFiveSeatsFull() {
        List<GearScore.Carried> all = List.of(weapon(380), armor(ArmorSlot.LEGS, 175), armor(ArmorSlot.HEAD, 340),
                armor(ArmorSlot.FEET, 120), armor(ArmorSlot.CHEST, 250));
        assertArrayEquals(new int[] {340, 250, 175, 120, 380}, GearScore.bestFive(all), "in Seat order, whatever the list order");
        assertEquals(253, GearScore.averageOf(GearScore.bestFive(all)));
    }

    /**
     * A piece of armour whose definition could not be found has no slot, so it fills no seat. CC'S
     * CALL 2026-12-12 (the alternative seats it by its material); only this row exercises the arm.
     */
    @Test
    void anArmourPieceWithNoDefinitionSlotFillsNoSeat() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(
                new GearScore.Carried(GearScore.Kind.ARMOR, null, false, OptionalInt.of(250)))));
    }

    /**
     * Every {@link GearScore.Kind} is answered and exactly two fill a seat -- a new kind arriving as a
     * silent yes is what the missing default arm exists to stop.
     */
    @Test
    void everyKindIsAnsweredAndOnlyWeaponAndArmourFillASeat() {
        int filling = 0;
        for (GearScore.Kind kind : GearScore.Kind.values()) {
            if (GearScore.seatOf(new GearScore.Carried(kind, ArmorSlot.HEAD, false, OptionalInt.of(250))).isPresent()) {
                filling++;
            }
        }
        assertEquals(2, filling, "WEAPON and ARMOR, nothing else");
    }

    /** The list is the caller's own, an empty or null one is no candidates, and none is a naked player. */
    @Test
    void noCandidatesIsFiveEmptySeats() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of()));
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(null));
        assertEquals(0, numberOf());
    }

    // --- the number ----------------------------------------------------------------------------

    @Test
    void theNumberIsOverAllFiveSeatsWithEmptiesCounted() {
        assertEquals(0, GearScore.averageOf(new int[] {0, 0, 0, 0, 0}), "a naked player");
        // 340 + 250 + 0 + 175 + 0 = 765; 765 / 5 = 153.
        assertEquals(153, GearScore.averageOf(new int[] {340, 250, 0, 175, 0}));
    }

    /** Floors rather than rounds, and the two differ: 106 would be the rounded answer below. */
    @Test
    void theNumberFloorsRatherThanRounding() {
        // 105 * 5 = 525 exactly, so the fixture is staged three off it: 528 / 5 = 105.6.
        assertEquals(105, GearScore.averageOf(new int[] {108, 105, 105, 105, 105}),
                "528 / 5 = 105.6 -> 105, not 106");
    }

    @Test
    void anAbsurdValueCannotInflateTheNumberAndAnEmptySeatStaysBelowTheFloor() {
        assertEquals(500, GearScore.averageOf(new int[] {9000, 9000, 9000, 9000, 9000}),
                "every seat clamps to the hard cap");
        assertEquals(0, GearScore.averageOf(new int[] {-9000, 0, 0, 0, 0}),
                "a negative value reads as empty, not as a subtraction");
    }

    /**
     * *** AN EMPTY SEAT MUST NOT GO THROUGH THE READ CLAMP. ***
     *
     * <p>{@link GearScore#clamp} raises anything below 100 TO 100, so clamping the seats with it would
     * turn every empty seat into a baseline item -- a naked player would read 100.
     */
    @Test
    void theNumberUsesItsOwnFloorOfZeroRatherThanTheReadClampsHundred() {
        assertEquals(0, GearScore.averageOf(new int[] {0, 0, 0, 0, 0}),
                "if this reads 100, the seats were put through clamp() and EMPTY=0 is gone");
    }

    /** A wrong-length array is refused LOUDLY rather than divided by five. */
    @Test
    void aWrongLengthNumberIsRefusedRatherThanDividedByFive() {
        assertThrows(IllegalArgumentException.class,
                () -> GearScore.averageOf(new int[] {100, 100, 100, 100, 100, 100}), "six is the old rule");
        assertThrows(IllegalArgumentException.class, () -> GearScore.averageOf(new int[] {100, 100, 100}));
        assertThrows(IllegalArgumentException.class, () -> GearScore.averageOf(null));
    }

    // --- the roll ------------------------------------------------------------------------------

    /**
     * The band is centred on the average and uniform across it, inclusive at both ends.
     *
     * <p>Staged at a spread and skew the SHIPPED constants do not carry -- 50 and 0 against the ruled
     * 10 and 5 -- deliberately. The band is a PARAMETER precisely so the arithmetic is reddened across
     * widths Ben has not ruled, which is what keeps his next revision a one-line change. The ruled
     * values have their own row: {@link #theRuledBandRunsFromFiveBelowTheAverageToFifteenAbove}.
     */
    @Test
    void aRollIsUniformAcrossTheBandAndInclusiveAtBothEnds() {
        assertEquals(150, GearScore.roll(200, 50, 0, 0.0), "the bottom of the band is reachable");
        assertEquals(200, GearScore.roll(200, 50, 0, 0.5), "the centre is the average");
        assertEquals(250, GearScore.roll(200, 50, 0, Math.nextDown(1.0)),
                "AND SO IS THE TOP. Measured with the largest draw below 1.0 rather than predicted:"
                        + " an off-by-one here is invisible everywhere except at the cap.");
    }

    /** A skew moves the centre off the average without changing the width. */
    @Test
    void aSkewMovesTheCentreUpwardWithoutWideningTheBand() {
        assertEquals(230, GearScore.roll(200, 50, 30, 0.5), "centre = average + skew");
        assertEquals(180, GearScore.roll(200, 50, 30, 0.0), "the bottom rises by the same 30");
        assertEquals(280, GearScore.roll(200, 50, 30, Math.nextDown(1.0)), "and so does the top");
    }

    /**
     * *** A DROP NEVER EXCEEDS 400, HOWEVER HIGH THE AVERAGE OR THE SKEW. THE {@code MUT-SOFTCAP}
     * ROW, FROM THE ROLL SIDE. ***
     */
    @Test
    void aRollNeverExceedsTheSoftCap() {
        assertEquals(400, GearScore.roll(380, 50, 0, Math.nextDown(1.0)),
                "430 would be the unclamped band top; 401..500 does not exist yet");
        assertEquals(400, GearScore.roll(380, 50, 100, 0.5));
        assertTrue(GearScore.roll(500, 50, 50, Math.nextDown(1.0)) <= GearScore.SOFT_CAP);
    }

    /**
     * *** AND NEVER FALLS BELOW 100, WHICH IS WHAT THE NEW PLAYER MEETS. ***
     *
     * <p>The floor is doing the early work here: at an average of 16 the whole band is under the
     * minimum, so every drop lands at exactly 100 until the player's slots fill. (16 was the one-sword
     * number until 2026-12-12; it is 20 now, and both are under the floor.)
     */
    @Test
    void aRollNeverFallsBelowTheMinimumSoTheNewPlayersFirstDropIsBaseline() {
        assertEquals(100, GearScore.roll(16, 50, 0, 0.0));
        assertEquals(100, GearScore.roll(16, 50, 0, 0.5));
        assertEquals(100, GearScore.roll(16, 50, 0, Math.nextDown(1.0)),
                "the entire band is below the floor at a 16 average, so every roll is 100");
    }

    /**
     * A zero spread is degenerate on purpose -- it is what {@link GearScoreBand} ships while the
     * number is owed, and it must still produce a legal score rather than dividing by a zero width.
     */
    @Test
    void aZeroSpreadLandsEveryRollOnTheCentre() {
        assertEquals(250, GearScore.roll(250, 0, 0, 0.0));
        assertEquals(250, GearScore.roll(250, 0, 0, 0.5));
        assertEquals(250, GearScore.roll(250, 0, 0, Math.nextDown(1.0)));
        assertEquals(100, GearScore.roll(16, 0, 0, 0.5), "and the floor still applies");
    }

    /**
     * *** THE RULED BAND: average-5 to average+15, EXPRESSED IN THE PARAMETERS THAT SHIP. ***
     *
     * <p>Ben ruled the band as a RANGE; {@code GearScoreBand} stores it as a spread and a skew. This
     * row is the translation, and it asserts the two ENDPOINTS rather than the two constants -- so it
     * fails if either constant moves AND if the parameterisation is ever mis-derived from a future
     * ruling. Asserting {@code SPREAD == 10} alone would pass a skew of 0, which is a band that
     * converges instead of climbing.
     */
    @Test
    void theRuledBandRunsFromFiveBelowTheAverageToFifteenAbove() {
        assertEquals(10, GearScoreBand.SPREAD);
        assertEquals(5, GearScoreBand.SKEW);

        // Staged at 250, comfortably inside both clamps, so the endpoints are the BAND's and not the
        // clamp's -- a fixture at 100 or 400 would have the floor or the cap supply the answer.
        int average = 250;
        assertEquals(average - 5, GearScore.roll(average, GearScoreBand.SPREAD,
                GearScoreBand.SKEW, 0.0), "Ben ruled the low end at average-5");
        assertEquals(average + 15, GearScore.roll(average, GearScoreBand.SPREAD,
                GearScoreBand.SKEW, Math.nextDown(1.0)), "and the high end at average+15");
        assertEquals(average + 5, GearScore.roll(average, GearScoreBand.SPREAD,
                GearScoreBand.SKEW, 0.5), "the centre sits SKEW above the average, so it climbs");
    }

    /**
     * *** THE EARLY DEAD ZONE IS RULED, NOT A DEFECT. BEN OVERRULED A FLOOR ON THE NUMBER. ***
     *
     * <p>The proposal was {@code max(MIN, sum / seats)}, on the argument that the number is itself a
     * gear score and is outside its own scale early on. <b>Ben ruled: LEAVE IT. The dead zone IS the
     * early game.</b>
     *
     * <p>So this row MEASURES the dead zone rather than describing it. With every filled seat at the
     * floor, the number at each fill is asserted, and the whole ruled band lies below
     * {@link GearScore#MIN} for one through four filled seats -- so every drop lands at exactly 100 --
     * and clears it only when the fifth fills.
     *
     * <p><b>Until 2026-12-12 this was {@code everyDropLandsAtTheFloorUntilTheSixthSlotFills}</b>, over
     * six slots: five filled read 83, band top 98, two short of MIN. Its note also carried a table of
     * how far the skew, the spread and the denominator each had to move to end the zone at five
     * slots; that table measured the six-slot rule and is not carried forward, because it was not
     * re-measured for five.
     */
    @Test
    void everyDropLandsAtTheFloorUntilTheFifthSeatFills() {
        int[] expected = {20, 40, 60, 80, 100};
        for (int filled = 1; filled <= GearScore.SEATS; filled++) {
            int[] seats = new int[GearScore.SEATS];
            for (int i = 0; i < filled; i++) seats[i] = GearScore.MIN;
            int number = GearScore.averageOf(seats);
            assertEquals(expected[filled - 1], number, "filled=" + filled);

            int low = GearScore.roll(number, GearScoreBand.SPREAD, GearScoreBand.SKEW, 0.0);
            int high = GearScore.roll(number, GearScoreBand.SPREAD, GearScoreBand.SKEW,
                    Math.nextDown(1.0));

            if (filled < GearScore.SEATS) {
                assertEquals(GearScore.MIN, low, "filled=" + filled + ": the band is under the floor");
                assertEquals(GearScore.MIN, high,
                        "filled=" + filled + " (number " + number + "): the WHOLE band is under the"
                                + " floor, so every drop is exactly 100. This is the ruled opening"
                                + " phase -- do not 'fix' it with a floor on the number.");
            } else {
                assertTrue(high > GearScore.MIN,
                        "at five filled seats the band finally clears the floor -- number " + number
                                + ", top " + high + ". If this fails the dead zone never ends.");
            }
        }
    }

    // --- the drop's score: never below the player's own (Ben, 2026-12-19) ---------------------
    //
    // Ben: "when a player gets an item with a random gearscore, the gearscore of that item should be no
    // lower than the players." GearScore.dropScore composes over roll; roll itself is untouched, so every
    // row above (and every past gate's row that calls roll) still reads the band's own arithmetic.

    /** The draw that lands in cell {@code k} of a band {@code width} wide: the cell's middle, never its edge. */
    private static double cell(int k, int width) {
        return (k + 0.5) / width;
    }

    private static final int WIDTH = 2 * GearScoreBand.SPREAD + 1;

    /** The 21 results of the shipped band at one average, in draw order. */
    private static int[] dropsAt(int average) {
        int[] out = new int[WIDTH];
        for (int k = 0; k < WIDTH; k++) {
            out[k] = GearScore.dropScore(average, GearScoreBand.SPREAD, GearScoreBand.SKEW, cell(k, WIDTH));
        }
        return out;
    }

    /** The 21 draw cells really are 21 distinct offsets: the instrument's own control. */
    @Test
    void theTwentyOneCellsAreTheBandsTwentyOneValues() {
        assertEquals(21, WIDTH);
        for (int k = 0; k < WIDTH; k++) {
            assertEquals(250 - 5 + k, GearScore.roll(250, GearScoreBand.SPREAD, GearScoreBand.SKEW, cell(k, WIDTH)),
                    "cell " + k);
        }
    }

    /**
     * *** THE WHOLE GRID: EVERY AVERAGE 0 TO 500, EVERY ONE OF THE 21 DRAWS. ***
     *
     * <p>Never below {@code min(max(average, 100), 400)}: his own score, raised to the floor below 100 and
     * held to the soft cap above 400 (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN: the soft cap wins). And
     * never above 400.
     */
    @Test
    void aDropIsNeverBelowThePlayersScoreAtAnyAverageOrDraw() {
        for (int average = 0; average <= 500; average++) {
            int floor = Math.min(Math.max(average, GearScore.MIN), GearScore.SOFT_CAP);
            int[] drops = dropsAt(average);
            for (int k = 0; k < WIDTH; k++) {
                assertTrue(drops[k] >= floor,
                        "average " + average + ", cell " + k + ": rolled " + drops[k] + ", below " + floor);
                assertTrue(drops[k] <= GearScore.SOFT_CAP,
                        "average " + average + ", cell " + k + ": rolled " + drops[k] + ", above the soft cap");
            }
        }
    }

    /**
     * At 200 the 21 results exactly: the six draws that would land 195..200 are RAISED to 200 (not
     * re-spread), and the other fifteen are 201..215. The expected drop above the average is PRINTED from
     * the executed grid, not derived.
     */
    @Test
    void atTwoHundredTheTwentyOneDropsAreSixTwoHundredsThenTwoHundredOneToTwoFifteen() {
        int[] drops = dropsAt(200);
        assertArrayEquals(new int[] {200, 200, 200, 200, 200, 200,
                201, 202, 203, 204, 205, 206, 207, 208, 209, 210, 211, 212, 213, 214, 215}, drops);

        int above = 0;
        int aboveBefore = 0;
        for (int k = 0; k < WIDTH; k++) {
            above += drops[k] - 200;
            aboveBefore += GearScore.roll(200, GearScoreBand.SPREAD, GearScoreBand.SKEW, cell(k, WIDTH)) - 200;
        }
        System.out.println("GS-FLOOR expected drop above the average at 200: " + above + "/" + WIDTH
                + " = " + ((double) above / WIDTH) + " (unfloored: " + aboveBefore + "/" + WIDTH
                + " = " + ((double) aboveBefore / WIDTH) + ")");
        assertEquals(120, above, "the floored band's sum above the average");
        assertEquals(105, aboveBefore, "the unfloored band's: 21 * 5");
    }

    /**
     * The table the seat asked for: at each average, the lowest and highest result and how many of the 21
     * draws land on the floor ({@code min(max(average, 100), 400)}). Each row is {average, low, high, on floor}.
     */
    @Test
    void theFloorTableAtNineAverages() {
        int[][] rows = {
                {0, 100, 100, 21},
                {20, 100, 100, 21},
                {99, 100, 114, 7},
                {100, 100, 115, 6},
                {200, 200, 215, 6},
                {386, 386, 400, 6},
                {395, 395, 400, 6},
                {400, 400, 400, 21},
                {450, 400, 400, 21},
        };
        for (int[] row : rows) {
            int average = row[0];
            int floor = Math.min(Math.max(average, GearScore.MIN), GearScore.SOFT_CAP);
            int[] drops = dropsAt(average);
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int onFloor = 0;
            for (int d : drops) {
                low = Math.min(low, d);
                high = Math.max(high, d);
                if (d == floor) onFloor++;
            }
            System.out.println("GS-FLOOR average=" + average + " low=" + low + " high=" + high
                    + " onFloor=" + onFloor + "/" + WIDTH);
            assertArrayEquals(new int[] {row[1], row[2], row[3]}, new int[] {low, high, onFloor},
                    "average " + average + ": {low, high, on floor}");
        }
    }

    /** Above the soft cap the cap wins over his own score (SEAT PLACEHOLDER, OPEN FOR BEN). */
    @Test
    void aboveTheSoftCapTheCapWinsOverThePlayersScore() {
        assertEquals(400, GearScore.dropScore(450, GearScoreBand.SPREAD, GearScoreBand.SKEW, 0.0));
        assertEquals(400, GearScore.dropScore(500, GearScoreBand.SPREAD, GearScoreBand.SKEW, Math.nextDown(1.0)));
    }

    /** The draw is still refused outside [0, 1): the new function does not swallow roll's guard. */
    @Test
    void aDropScoreStillRefusesABadDraw() {
        assertThrows(IllegalArgumentException.class,
                () -> GearScore.dropScore(200, GearScoreBand.SPREAD, GearScoreBand.SKEW, 1.0));
    }

    /** A draw outside {@code [0, 1)} is a programming error and is refused loudly. */
    @Test
    void aDrawOutsideTheUnitIntervalIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> GearScore.roll(200, 50, 0, 1.0),
                "1.0 would roll one past the top of the band, which the clamp hides at the cap");
        assertThrows(IllegalArgumentException.class, () -> GearScore.roll(200, 50, 0, -0.1));
        assertThrows(IllegalArgumentException.class, () -> GearScore.roll(200, 50, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> GearScore.roll(200, -1, 0, 0.5));
    }

    /**
     * Every draw in a swept unit interval lands inside the band, and the two ends are both hit.
     *
     * <p>A single mid-band draw would pass against an implementation that ignored the draw entirely.
     * This sweeps, so a band that collapsed to its centre or overran an end is visible.
     */
    @Test
    void aSweptDrawCoversTheWholeBandAndNothingOutsideIt() {
        int average = 250;
        int spread = 20;
        boolean sawBottom = false;
        boolean sawTop = false;
        for (int i = 0; i < 1000; i++) {
            int rolled = GearScore.roll(average, spread, 0, i / 1000.0);
            assertTrue(rolled >= average - spread && rolled <= average + spread,
                    "draw " + (i / 1000.0) + " rolled " + rolled + ", outside the band");
            if (rolled == average - spread) sawBottom = true;
            if (rolled == average + spread) sawTop = true;
        }
        assertTrue(sawBottom, "the bottom of the band must be reachable");
        assertTrue(sawTop, "and the top -- a band that never reaches its top is narrower than stated");
    }
}
