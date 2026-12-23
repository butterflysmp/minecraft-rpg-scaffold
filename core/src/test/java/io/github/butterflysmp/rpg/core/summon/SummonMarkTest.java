package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MARK (the seat's brief of 2026-12-21, M2 to M5; Ben: "Mark - Summons deal +10/20/30% damage to targets marked (with the
 * left click ability)"). The rule is {@link SummonEnchants#marked}: the ordered mob, at the moment the hit lands, takes the
 * hit x (1 + (empower + mark) / 100) / (1 + empower / 100); every other hit is sent unchanged, the same double.
 */
class SummonMarkTest {

    private static final UUID HIM = new UUID(1, 1);
    private static final UUID BODY = new UUID(1, 2);
    private static final UUID ORDERED = new UUID(2, 1);
    private static final UUID OTHER = new UUID(2, 2);

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static SummonDefinition wolf() {
        return new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.empty()));
    }

    private static double sent(double amount, double empower, double mark) {
        return SummonEnchants.marked(amount, new SummonEnchants.AtCast(empower, 0, 0, mark), Optional.of(ORDERED), ORDERED)
                .sent();
    }

    @Test
    void m2_theOrderedMobTakesTheBonus_andTheLineSaysSo() {
        SummonEnchants.Hit hit = SummonEnchants.marked(23.0, new SummonEnchants.AtCast(0, 0, 0, 10), Optional.of(ORDERED),
                ORDERED);
        assertTrue(hit.marked());
        assertEquals("25.300", f(hit.sent()));
    }

    @Test
    void m2_anyOtherHitIsTheSameDouble() {
        SummonEnchants.AtCast mark30 = new SummonEnchants.AtCast(15, 0, 0, 30);
        double amount = 26.45;
        // another victim than the ordered one
        SummonEnchants.Hit other = SummonEnchants.marked(amount, mark30, Optional.of(ORDERED), OTHER);
        assertFalse(other.marked());
        assertEquals(Double.doubleToRawLongBits(amount), Double.doubleToRawLongBits(other.sent()));
        // no order at all
        SummonEnchants.Hit none = SummonEnchants.marked(amount, mark30, Optional.empty(), ORDERED);
        assertFalse(none.marked());
        assertEquals(Double.doubleToRawLongBits(amount), Double.doubleToRawLongBits(none.sent()));
        // no Mark: AtCast.NONE (a set's summon) and an Empower-only weapon, at the ordered mob
        for (SummonEnchants.AtCast at : new SummonEnchants.AtCast[] {SummonEnchants.AtCast.NONE,
                new SummonEnchants.AtCast(15, 60, 30)}) {
            SummonEnchants.Hit h = SummonEnchants.marked(amount, at, Optional.of(ORDERED), ORDERED);
            assertFalse(h.marked(), "" + at);
            assertEquals(Double.doubleToRawLongBits(amount), Double.doubleToRawLongBits(h.sent()), "" + at);
        }
    }

    /**
     * M4, EXECUTED: the three weapons' hits at score 100, every Empower level, every Mark level. Mark ADDS to Empower (the
     * precedent of two percent damage enchants on one hit, DamageEnchants). Each unmarked figure is the one the shipped code
     * computes ({@link SummonStore.Summon#cast}, {@link SummonFireball#damage}'s formula, the golem bolt's half).
     */
    @Test
    void m4_theTable_atScore100() {
        double[][] want = {
                // wolf hit and bite (23): E0, E5, E10, E15 x M10, M20, M30
                {25.300, 27.600, 29.900}, {26.450, 28.750, 31.050}, {27.600, 29.900, 32.200}, {28.750, 31.050, 33.350},
                // blaze bolt (30)
                {33.000, 36.000, 39.000}, {34.500, 37.500, 40.500}, {36.000, 39.000, 42.000}, {37.500, 40.500, 43.500},
                // ridden fireball (60)
                {66.000, 72.000, 78.000}, {69.000, 75.000, 81.000}, {72.000, 78.000, 84.000}, {75.000, 81.000, 87.000},
                // golem melee (50)
                {55.000, 60.000, 65.000}, {57.500, 62.500, 67.500}, {60.000, 65.000, 70.000}, {62.500, 67.500, 72.500},
                // golem bolt (50 x 0.5)
                {27.500, 30.000, 32.500}, {28.750, 31.250, 33.750}, {30.000, 32.500, 35.000}, {31.250, 33.750, 36.250},
        };
        double[] authored = {23, 30, 60, 50, 50};
        double[] fraction = {1, 1, 1, 1, 0.5};
        double[] empower = {0, 5, 10, 15};
        double[] mark = {10, 20, 30};
        int row = 0;
        for (int k = 0; k < authored.length; k++) {
            for (double e : empower) {
                double unmarked = SummonEnchants.damage(GearScore.scaledDamage(authored[k], 100), e) * fraction[k];
                for (int j = 0; j < mark.length; j++) {
                    assertEquals(f(want[row][j]), f(sent(unmarked, e, mark[j])),
                            "authored " + authored[k] + " x " + fraction[k] + " E" + e + " M" + mark[j]);
                }
                row++;
            }
        }
    }

    @Test
    void m4_theCastKeepsTheMark_andTheDamageItStoresIsUnchanged() {
        SummonEnchants.AtCast at = new SummonEnchants.AtCast(15, 0, 0, 30);
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf(), 100, "kinetic", at);
        assertEquals("26.450", f(s.damage()), "Mark does not move the stored damage: only a hit on the ordered mob");
        assertEquals(30.0, s.enchants().mark(), 0.0);
        assertEquals("33.350", f(SummonEnchants.marked(s.damage(), s.enchants(), Optional.of(ORDERED), ORDERED).sent()));
    }

    @Test
    void m1_aMarkPercentIsFiniteAndNotNegative_andTheOldFormsCarryNone() {
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, 0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, 0, 0, Double.NaN));
        assertEquals(0.0, new SummonEnchants.AtCast(5, 20, 10).mark(), 0.0);
        assertEquals(0.0, new SummonEnchants.AtCast(5, 20).mark(), 0.0);
        assertEquals(0.0, SummonEnchants.AtCast.NONE.mark(), 0.0);
    }

    @Test
    void m5_directSummonIsMetOnlyByADirectedSummon() {
        EnchantRoll.Requires r = EnchantRoll.Requires.DIRECT_SUMMON;
        assertTrue(r.metBy(new EnchantRoll.Has(false, false, false, false, false, false, true)));
        assertFalse(r.metBy(new EnchantRoll.Has(true, true, true, true, true, true, false)), "every other quantity: no");
        assertFalse(r.metBy(new EnchantRoll.Has(false, false, false, true, false)), "the five-value form has none");
        assertTrue(r.metBy(EnchantRoll.Has.EVERY));
        assertFalse(r.metBy(EnchantRoll.Has.NOTHING));
        for (EnchantRoll.Requires other : EnchantRoll.Requires.values()) {
            if (other == EnchantRoll.Requires.NONE || other == r) continue;
            assertFalse(other.metBy(new EnchantRoll.Has(false, false, false, false, false, false, true)),
                    other + " is not met by a directed summon alone");
        }
    }

    @Test
    void c10_theMarkLine() {
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf(), 100, "kinetic",
                new SummonEnchants.AtCast(15, 0, 0, 30));
        assertEquals("SUMMON mark owner=" + HIM + " weapon=bone_whistle body=" + BODY + " at=unknown victim=" + ORDERED
                        + " percent=30 empower=15 before=26.450 sent=33.350 tick=7 item=-",
                SummonTrace.mark(s, null, ORDERED, 26.45, 33.35, 7));
    }
}
