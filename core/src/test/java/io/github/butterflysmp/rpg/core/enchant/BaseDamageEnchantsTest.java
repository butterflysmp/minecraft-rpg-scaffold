package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.combat.HitDamage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * HEAVY SHOTS' ARITHMETIC (the seat's B6, 2026-12-12; Ben: "Heavy Shots - +4/8/12 damage" on the Crossbow and the Gilded
 * Crossbow). The value is ADDED TO THE WEAPON'S AUTHORED attack_damage, inside the base, so the gear score and Power
 * multiply it as they multiply the weapon: (attack_damage + value) x score/100 x the rest of the sum.
 *
 * <p>THE COLLISION THIS FILE IS BUILT AROUND: at score 100, "inside the base" and "added after the score" give the SAME
 * number ((37 + 4) x 1 = 37 x 1 + 4). Only a score above 100 tells them apart, so
 * {@link #atScore200WithPower3TheCrossbowHits112point7} is the row the after-the-score mutation reddens, and the score-100
 * rows cannot.
 */
class BaseDamageEnchantsTest {

    private static final List<Integer> HEAVY_SHOTS = List.of(4, 8, 12);
    private static final List<String> CROSSBOWS = List.of("crossbow", "gilded_crossbow");

    private static BaseDamageEnchants.Grant heavy(int level) {
        return new BaseDamageEnchants.Grant(CROSSBOWS, HEAVY_SHOTS, level);
    }

    @Test
    void theCrossbowAtScore100Hits41_45_49() {
        double[] expected = {41, 45, 49};
        for (int level = 1; level <= 3; level++) {
            double bonus = BaseDamageEnchants.bonus("crossbow", List.of(heavy(level)));
            assertEquals(expected[level - 1], BaseDamageEnchants.scaledBase(37, bonus, 100), 0.0, "level " + level);
        }
    }

    @Test
    void theGildedCrossbowAtScore100Hits80_84_88() {
        double[] expected = {80, 84, 88};
        for (int level = 1; level <= 3; level++) {
            double bonus = BaseDamageEnchants.bonus("gilded_crossbow", List.of(heavy(level)));
            assertEquals(expected[level - 1], BaseDamageEnchants.scaledBase(76, bonus, 100), 0.0, "level " + level);
        }
    }

    /** B6's third figure: crossbow, score 200, Heavy Shots 3, Power 3 (+15%), no class or level term. */
    @Test
    void atScore200WithPower3TheCrossbowHits112point7() {
        double base = BaseDamageEnchants.scaledBase(37, BaseDamageEnchants.bonus("crossbow", List.of(heavy(3))), 200);
        assertEquals(98.0, base, 0.0, "(37 + 12) x 200/100");
        double hit = HitDamage.hitBase(base, 15, 0.0);
        assertEquals(112.7, hit, 1e-9, "x 1.15");
        // The two placements the rule excludes, executed, so a reader sees they differ from 112.7:
        assertNotEquals(112.7, HitDamage.hitBase(37 * 2.0 + 12, 15, 0.0), 1e-6, "after the score: 98.9");
        assertNotEquals(112.7, HitDamage.hitBase(37 * 2.0, 15, 0.0) + 12, 1e-6, "after Power: 97.1");
    }

    @Test
    void aWeaponTheEnchantDoesNotNameGetsNothing() {
        assertEquals(0.0, BaseDamageEnchants.bonus("bow", List.of(heavy(3))), 0.0);
        assertEquals(0.0, BaseDamageEnchants.bonus("boltor", List.of(heavy(3))), 0.0);
    }

    @Test
    void levelZeroAndNoGrantsAddNothing() {
        assertEquals(0.0, BaseDamageEnchants.bonus("crossbow", List.of(heavy(0))), 0.0);
        assertEquals(0.0, BaseDamageEnchants.bonus("crossbow", List.of()), 0.0);
        assertEquals(37.0, BaseDamageEnchants.scaledBase(37, 0.0, 100), 0.0, "no bonus is the weapon's own number");
    }

    @Test
    void aLevelPastTheCurveClampsToItsTop() {
        assertEquals(12.0, BaseDamageEnchants.bonus("crossbow", List.of(heavy(7))), 0.0);
    }

    @Test
    void twoGrantsSum() {
        var other = new BaseDamageEnchants.Grant(List.of("crossbow"), List.of(1, 2, 3), 2);
        assertEquals(14.0, BaseDamageEnchants.bonus("crossbow", List.of(heavy(3), other)), 0.0);
    }

    @Test
    void aGrantMustNameAWeapon() {
        assertThrows(IllegalArgumentException.class, () -> new BaseDamageEnchants.Grant(List.of(), HEAVY_SHOTS, 1));
        assertThrows(IllegalArgumentException.class, () -> new BaseDamageEnchants.Grant(null, HEAVY_SHOTS, 1));
    }
}
