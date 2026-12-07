package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE SLINGSHOT'S "Attack Speed" LINE (Ben, 2026-12-06: "Yes add a wind up line but it should read: \"Attack Speed:
 * 0.6\""; the seat's ruling 4). Its value is {@code wind_ticks / 20} to one decimal, no unit, keyed on the type.
 */
class SlingshotAttackSpeedLineTest {

    @Test
    void theValueIsTheWindUpInSecondsToOneDecimal() {
        assertEquals("0.6", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.SLINGSHOT, 12), "the shipped 12: Ben's 0.6");
        assertEquals("1.0", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.SLINGSHOT, 20));
        assertEquals("0.8", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.SLINGSHOT, 16));
        assertEquals("1.5", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.SLINGSHOT, 30));
    }

    @Test
    void onlyASlingshotWithAWindUpHasTheLine() {
        assertEquals("", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.BOW, 12));
        assertEquals("", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.CROSSBOW, 12));
        assertEquals("", WeaponLoreLines.slingshotAttackSpeedLabel(RangerType.SLINGSHOT, 0));
    }

    /**
     * WHY IT IS ITS OWN RULE, NOT TODAY'S FORMATTER (OPEN FOR BEN: one label, two meanings). A ranged weapon's "Attack
     * Speed" is a RATE, {@code 20 / cooldown_ticks} per second, and would print 1.7 for these 12 ticks; a melee weapon's
     * is its authored vanilla attack-speed attribute. The Slingshot's is SECONDS of wind-up.
     */
    @Test
    void todaysRangedFormatterWouldPrintSomethingElse() {
        assertEquals("1.7", WeaponLoreLines.rangedAttackSpeedLabel(12));
    }
}
