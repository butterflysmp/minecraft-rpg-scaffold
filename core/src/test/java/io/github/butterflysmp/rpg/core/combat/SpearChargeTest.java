package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * K2 to K5 of the seat's brief of 2026-12-14 (Ben: "3. On scaled by speed"). REFERENCE 6.0 and CAP 3.0 are SEAT
 * PLACEHOLDERS, OPEN FOR BEN; the rows hand them in, and a second rule (5.0, 2.0) so no row passes on the placeholders'
 * own values. The full-bar jab here is 15, the iron spear's at gear score 100 (Ben's "That's fine" to 15). Every
 * expected figure that is not a whole number or a half was EXECUTED (jshell, 2026-12-14) and is quoted as printed.
 */
class SpearChargeTest {

    private static final SpearCharge.Rule RULE = new SpearCharge.Rule(6.0, 3.0);
    private static final SpearCharge.Rule OTHER = new SpearCharge.Rule(5.0, 2.0);
    private static final double IRON_JAB = 15.0;

    private static double charge(double speed, double bar) {
        return SpearCharge.amount(SpearCharge.Kind.CHARGE, bar, speed, IRON_JAB, RULE);
    }

    @Test
    void aJabIsUntouchedItIsTheSwordsBarScale() {
        for (double bar : new double[]{0.0, 0.3, 0.5, 0.9, 1.0}) {
            assertEquals(AttackCharge.scale(bar), SpearCharge.scale(SpearCharge.Kind.JAB, bar, 12.0, RULE), 0.0, "bar " + bar);
            assertEquals(IRON_JAB * AttackCharge.scale(bar),
                    SpearCharge.amount(SpearCharge.Kind.JAB, bar, 40.0, IRON_JAB, RULE), 0.0, "bar " + bar);
        }
        assertEquals(15.0, SpearCharge.amount(SpearCharge.Kind.JAB, 1.0, 0.0, IRON_JAB, RULE), 0.0, "a full bar is the full jab");
        assertEquals(6.0, SpearCharge.amount(SpearCharge.Kind.JAB, 0.5, 0.0, IRON_JAB, RULE), 0.0, "15 x (0.2 + 0.8 x 0.25)");
    }

    /** K5's rows: the iron spear's charge at each closing speed, a full bar. */
    @Test
    void aChargeIsTheFullBarJabTimesSpeedOverReferenceCapped() {
        assertEquals(7.5, charge(3.0, 1.0), 0.0, "3 b/s: half a jab");
        assertEquals(11.5, charge(4.6, 1.0), 0.0, "4.6 b/s, vanilla's threshold: 15 x (4.6 / 6.0), EXECUTED by this test's first run");
        assertEquals(15.0, charge(6.0, 1.0), 0.0, "6 b/s: one jab");
        assertEquals(22.5, charge(9.0, 1.0), 0.0, "9 b/s");
        assertEquals(30.0, charge(12.0, 1.0), 0.0, "12 b/s: two jabs");
        assertEquals(45.0, charge(18.0, 1.0), 0.0, "18 b/s: the cap");
        assertEquals(45.0, charge(40.0, 1.0), 0.0, "40 b/s: still the cap");
        assertEquals(0.0, charge(-2.0, 1.0), 0.0, "a negative speed is no speed");
        // The other rule, so the placeholders' values are not what passes:
        assertEquals(1.2, SpearCharge.factor(6.0, OTHER), 0.0);
        assertEquals(2.0, SpearCharge.factor(12.0, OTHER), 0.0, "capped at OTHER's 2");
    }

    @Test
    void theCapHoldsExactlyAtItsEdge() {
        assertEquals(3.0, SpearCharge.factor(18.0, RULE), 0.0, "at the edge: exactly the cap");
        assertEquals(2.9999999999999996, SpearCharge.factor(Math.nextDown(18.0), RULE), 0.0, "one ulp under: under the cap");
        assertEquals(3.0, SpearCharge.factor(Math.nextUp(18.0), RULE), 0.0, "one ulp over: the cap");
    }

    @Test
    void aChargeIgnoresTheAttackBar() {
        for (double bar : new double[]{0.0, 0.3, 1.0}) {
            assertEquals(15.0, charge(6.0, bar), 0.0, "bar " + bar);
            assertEquals(30.0, charge(12.0, bar), 0.0, "bar " + bar);
        }
    }

    /** K4: vanilla's own test, Player.stabAttack offsets 79 to 94. */
    @Test
    void aChargeIsTellableFromAJabByVanillasOwnTest() {
        assertEquals(SpearCharge.Kind.CHARGE, SpearCharge.kind(true, true), "using an item, in this hit's hand");
        assertEquals(SpearCharge.Kind.JAB, SpearCharge.kind(false, false), "not using an item");
        assertEquals(SpearCharge.Kind.JAB, SpearCharge.kind(true, false), "using an item in the OTHER hand (a shield raised)");
        assertEquals(SpearCharge.Kind.JAB, SpearCharge.kind(false, true));
    }

    /** K3: the iron spear's figures (damage_multiplier 0.95f, min_relative_speed 4.6f), EXECUTED in jshell. */
    @Test
    void theClosingSpeedIsRecoveredFromVanillasAmountAtTheBucketsLowerEdge() {
        double m = 0.95f;
        double min = 4.6f;
        assertEquals(4.599999904632568, SpearCharge.closingSpeed(5.0, 1.0, m, min), 0.0,
                "4.6 b/s gives 5; 4 / 0.95 = 4.21 is under the threshold vanilla proved, so the threshold");
        assertEquals(5.263157960780771, SpearCharge.closingSpeed(6.0, 1.0, m, min), 0.0, "true 6.0 gives 6, read 5.263");
        assertEquals(7.3684211450930786, SpearCharge.closingSpeed(8.0, 1.0, m, min), 0.0, "true 8.0 gives 8");
        assertEquals(11.578947513717695, SpearCharge.closingSpeed(12.0, 1.0, m, min), 0.0, "true 12.0 gives 12");
        assertEquals(18.947368658810774, SpearCharge.closingSpeed(19.0, 1.0, m, min), 0.0, "true 19.0 gives 19");
        assertEquals(min, SpearCharge.closingSpeed(0.5, 1.0, m, min), 0.0, "an amount below the base is no step");
        assertEquals(min, SpearCharge.closingSpeed(Double.NaN, 1.0, m, min), 0.0, "NaN is no step");
        assertEquals(10.0 / m, SpearCharge.closingSpeed(13.0, 3.0, m, min), 0.0, "the base handed in is the base taken off");
    }

    @Test
    void theRuleRefusesANonPositiveOrNonFiniteNumber() {
        assertThrows(IllegalArgumentException.class, () -> new SpearCharge.Rule(0.0, 3.0));
        assertThrows(IllegalArgumentException.class, () -> new SpearCharge.Rule(6.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new SpearCharge.Rule(Double.POSITIVE_INFINITY, 3.0));
        assertThrows(IllegalArgumentException.class, () -> new SpearCharge.Rule(6.0, Double.NaN));
    }

    @Test
    void theChargesTraceLineNamesItACharge() {
        UUID a = new UUID(0, 1);
        UUID v = new UUID(0, 2);
        assertEquals("SPEARHIT kind=charge attacker=00000000-0000-0000-0000-000000000001"
                        + " victim=00000000-0000-0000-0000-000000000002 weapon=iron_spear vanilla=12.00 speed=11.579 factor=1.930",
                SpearCharge.chargeLine(a, v, "iron_spear", 12.0, 11.578947513717695, 1.929824585619616));
    }
}
