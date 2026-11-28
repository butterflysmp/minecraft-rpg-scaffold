package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.Stat;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * RECOVERY's numbers through the whole chain, EXECUTED (the seat's R1 to R4, 2026-11-28; Ben: "The same as mana battery
 * but for health regen"). Never worked by hand.
 *
 * <pre>
 *   authored (health per 5 s) --HealthRegen.perSecondFromPerFiveSeconds--> a piece's modifier (per second)
 *   the stat  = Stat.value(): base HealthRegen.BASE_PER_SECOND (a player's) plus every source's modifier  (READ, HealthState)
 *   the sheet = StatsSheetLines.perFiveSeconds(stat)                          (READ, StatsSheet's Health Regen line)
 *   a payment = HealthRegen.healAmount(stat, saturated, 20, current, max)    (READ, HealthRegenSystem, every 20 ticks)
 * </pre>
 */
class RecoveryChainTest {

    /** The stat per second, a player's base plus worn pieces authored at these levels (per 5 s), plus any other source. */
    static double stat(double perSecondOther, int... authored) {
        Stat s = new Stat(HealthRegen.BASE_PER_SECOND);
        for (int i = 0; i < authored.length; i++) {
            s.putModifier("recovery:" + i, HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(authored[i])));
        }
        if (perSecondOther != 0) s.putModifier("armorset:leather", perSecondOther);
        return s.value();
    }

    /** R3/R4: each level and the sums, as the sheet prints them. Bare reads 1.00/5s (GATE-armor-sets' base). */
    @Test
    void theChain_authoredToTheSheet() {
        double leather = new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2).engineValue();
        double[] stats = {stat(0), stat(0, 1), stat(0, 2), stat(0, 3), stat(0, 3, 2), stat(0, 3, 3, 3, 3), stat(leather, 3, 2)};
        String[] printed = new String[stats.length];
        for (int i = 0; i < stats.length; i++) {
            printed[i] = StatsSheetLines.perFiveSeconds(stats[i]);
            System.out.println("RECOVERY CHAIN " + i + ": stat/s=" + stats[i] + " printed=" + printed[i]);
        }
        assertEquals(List.of("1.00/5s", "2.00/5s", "3.00/5s", "4.00/5s", "6.00/5s", "13.00/5s", "8.00/5s"),
                List.of(printed));
    }

    /**
     * R3: THE SAME NAMED CONVERSION as the leather set's. Recovery II and the leather set's authored 2 reach the engine as
     * the same per-second number, by the same function. Mutation: Recovery's scan dividing by 1 -> 2.0 -> reddens.
     */
    @Test
    void recoveryAndLeather_shareOneConversion() {
        double leather = new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2).engineValue();
        double recovery = HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(2));
        assertEquals(leather, recovery, 0.0);
        assertEquals(0.4, recovery, 0.0, "2 per five seconds is 0.4 per second (EXECUTED)");
        assertEquals(StatsSheetLines.RATE_WINDOW_SECONDS, ArmorSetBonus.HEALTH_REGEN_AUTHORED_SECONDS, 0.0);
    }

    /**
     * R3: WHAT SATURATION DOES TO THE BONUS. READ, HealthRegen.healAmount: {@code rate x multiplier x window}, where rate is
     * the WHOLE stat (base plus every modifier). So saturation multiplies Recovery's bonus by 5, exactly as it multiplies the
     * leather set's and the base. One window of 20 ticks, at III (stat 0.8/s): unsaturated 0.8, saturated 4.0.
     */
    @Test
    void saturation_multipliesTheWholeRate_bonusIncluded() {
        double s = stat(0, 3);
        double unsat = HealthRegen.healAmount(s, false, 20, 50, 100);
        double sat = HealthRegen.healAmount(s, true, 20, 50, 100);
        System.out.println("RECOVERY SATURATION III: stat=" + s + " unsat=" + unsat + " sat=" + sat);
        assertEquals(0.8, unsat, 1e-12);
        assertEquals(4.0, sat, 1e-12);
        // The bonus alone, the difference against bare: 0.6 unsaturated, 3.0 saturated (x5).
        assertEquals(5.0, (sat - HealthRegen.healAmount(stat(0), true, 20, 50, 100))
                / (unsat - HealthRegen.healAmount(stat(0), false, 20, 50, 100)), 1e-9);
    }

    /** R4: the stat-block value, "+N/5s", for each level; the sheet moves by exactly that much. */
    @Test
    void theTooltipValue_isTheAmountTheSheetMovesBy() {
        assertEquals(List.of("+1/5s", "+2/5s", "+3/5s"),
                List.of(ArmorLoreLines.recoveryValue(1), ArmorLoreLines.recoveryValue(2), ArmorLoreLines.recoveryValue(3)));
        assertEquals("Health Regen", ArmorLoreLines.HEALTH_REGEN_LABEL);
    }
}
