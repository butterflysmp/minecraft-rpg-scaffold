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

    /**
     * K3, RESTATED 2026-12-14 (C3, the seat's ruling: the MIDDLE of the step; #552 pinned the lower edge, 4.600 / 5.263 /
     * 7.368 / 11.579 / 18.947 for these five amounts). The iron spear's figures (damage_multiplier 0.95f,
     * min_relative_speed 4.6f), EXECUTED in jshell.
     */
    @Test
    void theClosingSpeedIsRecoveredFromVanillasAmountAtTheMiddleOfItsStep() {
        double m = 0.95f;
        double min = 4.6f;
        assertEquals(4.7368421647026935, SpearCharge.closingSpeed(5.0, 1.0, m, min), 0.0,
                "4.6 b/s gives 5: step 4, middle 4.5 / 0.95, above the threshold vanilla proved");
        assertEquals(5.789473756858848, SpearCharge.closingSpeed(6.0, 1.0, m, min), 0.0, "true 6.0 gives 6, read 5.789");
        assertEquals(7.894736941171156, SpearCharge.closingSpeed(8.0, 1.0, m, min), 0.0, "an amount of 8");
        assertEquals(12.105263309795772, SpearCharge.closingSpeed(12.0, 1.0, m, min), 0.0, "true 12.0 gives 12");
        assertEquals(19.47368445488885, SpearCharge.closingSpeed(19.0, 1.0, m, min), 0.0, "an amount of 19");
        assertEquals(min, SpearCharge.closingSpeed(0.5, 1.0, m, min), 0.0, "an amount below the base is no step");
        assertEquals(min, SpearCharge.closingSpeed(Double.NaN, 1.0, m, min), 0.0, "NaN is no step");
        assertEquals(10.5 / m, SpearCharge.closingSpeed(13.0, 3.0, m, min), 0.0, "the base handed in is the base taken off");
        // The edge itself is NOT what is returned (the mutation "left at the lower edge" reads 4/m and 5/m here):
        assertNotEquals(5.0 / m, SpearCharge.closingSpeed(6.0, 1.0, m, min));
    }

    /**
     * C7: the middle of its step for EVERY tier, at the amounts vanilla gives for 4.6, 6, 9, 12 and 18 blocks a second.
     * The amount is vanilla's own formula, READ (KineticWeapon.damageEntities offsets 354 to 370: (float) base +
     * floor(speed x multiplier)), with a player's base attack 1.0, and each amount is ALSO pinned as printed. Every
     * recovered figure EXECUTED in jshell, 2026-12-14, quoted as printed. Where the middle lies under vanilla's 4.6
     * threshold (stone, copper, diamond and netherite at 4.6) the threshold is returned: the landing proves it was met.
     */
    @Test
    void theMiddleOfItsStepForEveryTierAtVanillasOwnAmounts() {
        double[] speeds = {4.6, 6.0, 9.0, 12.0, 18.0};
        Object[][] tiers = {
                {"wooden", 0.7f, new double[]{4, 5, 7, 9, 13},
                        new double[]{5.000000085149494, 6.42857153804935, 9.285714443849061, 12.142857349648772, 17.857143161248192}},
                {"stone", 0.82f, new double[]{4, 5, 8, 10, 15},
                        new double[]{4.599999904632568, 5.487804925916878, 9.146341543194795, 11.585365954713408, 17.68292698350994}},
                {"copper", 0.82f, new double[]{4, 5, 8, 10, 15},
                        new double[]{4.599999904632568, 5.487804925916878, 9.146341543194795, 11.585365954713408, 17.68292698350994}},
                {"golden", 0.7f, new double[]{4, 5, 7, 9, 13},
                        new double[]{5.000000085149494, 6.42857153804935, 9.285714443849061, 12.142857349648772, 17.857143161248192}},
                {"iron", 0.95f, new double[]{5, 6, 9, 12, 18},
                        new double[]{4.7368421647026935, 5.789473756858848, 8.94736853332731, 12.105263309795772, 18.421052862732697}},
                {"diamond", 1.075f, new double[]{5, 7, 10, 13, 20},
                        new double[]{4.599999904632568, 6.0465113597022055, 8.837208910333992, 11.627906460965779, 18.139534079106614}},
                {"netherite", 1.2f, new double[]{6, 8, 11, 15, 22},
                        new double[]{4.599999904632568, 6.249999751647323, 8.749999652306252, 12.083332853184825, 17.916665954722326}},
        };
        double min = 4.6f;
        for (Object[] t : tiers) {
            double m = (Float) t[1];
            double[] amounts = (double[]) t[2];
            double[] recovered = (double[]) t[3];
            for (int i = 0; i < speeds.length; i++) {
                float vanilla = (float) 1.0 + (float) Math.floor(speeds[i] * m);
                assertEquals(amounts[i], vanilla, 0.0, t[0] + " at " + speeds[i] + ": vanilla's amount");
                assertEquals(recovered[i], SpearCharge.closingSpeed(vanilla, 1.0, m, min), 0.0, t[0] + " at " + speeds[i]);
                assertTrue(Math.abs(SpearCharge.closingSpeed(vanilla, 1.0, m, min) - speeds[i]) <= 0.5 / m + 1e-9,
                        t[0] + " at " + speeds[i] + ": within half a step of the true speed");
            }
        }
    }

    /**
     * C7: the iron spear at gear score 100 (a full-bar jab of 15) at each speed, plain and on a crit. Our crit applies
     * (the seat's RULING 1): a player's base crit is x2.0 ({@code Crit.multiplier(0.15, 1.0, roll under 0.15)}), on the
     * seam a sword's swing shares ({@link HitDamage#dealt}). EXECUTED in jshell, 2026-12-14, quoted as printed.
     */
    @Test
    void theIronSpearsChargeAtEachSpeedPlainAndOnACrit() {
        double m = 0.95f;
        double min = 4.6f;
        double crit = Crit.multiplier(Crit.BASE_CHANCE, 1.0, 0.0);
        assertEquals(2.0, crit, 0.0, "CONTROL: the roll crits, at a player's base x2.0");
        assertEquals(Crit.NO_CRIT, Crit.multiplier(Crit.BASE_CHANCE, 1.0, 0.5), 0.0, "CONTROL: this roll does not");
        double[] amounts = {5, 6, 9, 12, 18};          // vanilla's for 4.6, 6, 9, 12 and 18 b/s (the test above)
        double[] plain = {11.842105411756734, 14.473684392147119, 22.368421333318274, 30.26315827448943, 45.0};
        double[] onCrit = {23.684210823513467, 28.947368784294238, 44.73684266663655, 60.52631654897886, 90.0};
        for (int i = 0; i < amounts.length; i++) {
            SpearCharge.Priced p = SpearCharge.price(false, amounts[i], 1.0, m, min, RULE);
            assertEquals(plain[i], HitDamage.dealt(IRON_JAB, p.factor(), Crit.NO_CRIT), 0.0, "plain, amount " + amounts[i]);
            assertEquals(onCrit[i], HitDamage.dealt(IRON_JAB, p.factor(), crit), 0.0, "on a crit, amount " + amounts[i]);
        }
        assertEquals(3.0, SpearCharge.price(false, 18.0, 1.0, m, min, RULE).factor(), 0.0, "18 b/s reads 18.42: the cap");
    }

    /** C1 and C2 (the seat's ruling, 2026-12-14): a multi-part victim takes the factor 1.0 at ANY amount, unread. */
    @Test
    void aMultiPartVictimTakesOneFullBarJabAtAnyAmount() {
        for (double amount : new double[]{0.0, 1.0, 5.0, 12.0, 18.0, 400.0, -3.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            SpearCharge.Priced p = SpearCharge.price(true, amount, 1.0, 0.95f, 4.6f, RULE);
            assertEquals(1.0, p.factor(), 0.0, "amount " + amount);
            assertTrue(p.multiPart() && Double.isNaN(p.closingSpeed()), "no speed is recovered: " + p);
            assertEquals(15.0, HitDamage.dealt(IRON_JAB, p.factor(), Crit.NO_CRIT), 0.0, "one full-bar jab");
            assertEquals(30.0, HitDamage.dealt(IRON_JAB, p.factor(), 2.0), 0.0, "and our crit on it");
        }
        assertNotEquals(1.0, SpearCharge.price(false, 12.0, 1.0, 0.95f, 4.6f, RULE).factor(),
                "CONTROL: the same amount on a body that is not multi-part is priced by its speed");
    }

    /** C1: the amount is read only for a CHARGE on a body that is not multi-part. */
    @Test
    void theAmountIsReadOnlyForAChargeOnABodyThatIsNotMultiPart() {
        assertTrue(SpearCharge.readsAmount(SpearCharge.Kind.CHARGE, false));
        assertFalse(SpearCharge.readsAmount(SpearCharge.Kind.CHARGE, true), "a dragon's part: never");
        assertFalse(SpearCharge.readsAmount(SpearCharge.Kind.JAB, false), "a jab (and every sword's swing): never");
        assertFalse(SpearCharge.readsAmount(SpearCharge.Kind.JAB, true));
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
        // RESTATED 2026-12-14 (C1): vanilla's amount is never logged as a figure, so "vanilla=12.00" left the line.
        assertEquals("SPEARHIT kind=charge attacker=00000000-0000-0000-0000-000000000001"
                        + " victim=00000000-0000-0000-0000-000000000002 weapon=iron_spear speed=12.105 factor=2.018",
                SpearCharge.chargeLine(a, v, "iron_spear", SpearCharge.price(false, 12.0, 1.0, 0.95f, 4.6f, RULE)));
        assertEquals("SPEARHIT kind=charge attacker=00000000-0000-0000-0000-000000000001"
                        + " victim=00000000-0000-0000-0000-000000000002 weapon=iron_spear speed=unread part=multi factor=1.000",
                SpearCharge.chargeLine(a, v, "iron_spear", SpearCharge.price(true, 12.0, 1.0, 0.95f, 4.6f, RULE)));
    }
}
