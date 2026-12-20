package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CandidateCascade;
import io.github.butterflysmp.rpg.core.enchant.CandidateCascade.Tier;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code /rpg enchant rollstats <n>}'s lines, exactly (2026-11-23): the gate predicts their shape, not their counts. */
class EnchantRollStatsTest {

    @Test
    void theLinesNameTheGearTheRollsEachSlotsCountsAndTheTrueOdds() {
        CandidateCascade bens = new CandidateCascade(List.of(
                new Tier(3, 0.40), new Tier(2, 0.70), new Tier(1, 1.0)));   // no 4-at-10% tier since 2026-12-19
        int[][] tally = {{0, 1000, 0, 0}, {0, 180, 420, 400}, {0, 1, 2, 997}, {1000, 0, 0, 0}};
        assertEquals(List.of(
                "ROLLSTATS iron_sword element=kinetic rolls=1000 weaponPool=0 uniquePool=1 normalPool=2",
                "ROLLSTATS slot 0 (weapon): 0=0 1=1000 2=0 3=0",
                "ROLLSTATS slot 1 (unique): 0=0 1=180 2=420 3=400",
                "ROLLSTATS slot 2: 0=0 1=1 2=2 3=997",
                "ROLLSTATS slot 3: 0=1000 1=0 2=0 3=0",
                "ROLLSTATS true odds (before the pool cap): 3=40.000% 2=42.000% 1=18.000%"),
                EnchantRollItems.rollStatsLines("iron_sword", Optional.of("kinetic"), GearClass.MELEE, 1000, tally, bens,
                        0, 1, 2));
    }

    /**
     * T4 (Update 6 tidy, 2026-12-20; from the review of #635): ARMOUR'S FOUR COLUMNS ARE ALL COMMON (Ben, 2026-12-20:
     * "Armor's First and Second column become common enchants as well"), so its tally labels none of them "(weapon)" or
     * "(unique)". The same tally as the sword's row above, so the two rows differ only by the gear class handed in.
     * Dev-only text ({@code /rpg enchant rollstats}).
     */
    @Test
    void anArmourPiecesFourColumnsCarryNoWeaponOrUniqueLabel() {
        CandidateCascade bens = new CandidateCascade(List.of(
                new Tier(3, 0.40), new Tier(2, 0.70), new Tier(1, 1.0)));
        int[][] tally = {{0, 1000, 0, 0}, {0, 180, 420, 400}, {0, 1, 2, 997}, {1000, 0, 0, 0}};
        assertEquals(List.of(
                "ROLLSTATS diamond_helmet element=none rolls=1000 weaponPool=0 uniquePool=0 normalPool=7",
                "ROLLSTATS slot 0: 0=0 1=1000 2=0 3=0",
                "ROLLSTATS slot 1: 0=0 1=180 2=420 3=400",
                "ROLLSTATS slot 2: 0=0 1=1 2=2 3=997",
                "ROLLSTATS slot 3: 0=1000 1=0 2=0 3=0",
                "ROLLSTATS true odds (before the pool cap): 3=40.000% 2=42.000% 1=18.000%"),
                EnchantRollItems.rollStatsLines("diamond_helmet", Optional.empty(), GearClass.ARMOR, 1000, tally, bens,
                        0, 0, 7));
        // Every other class, and a gear with no class, keeps the two labels (EnchantRoll.kindOf's rule).
        for (GearClass other : new GearClass[] {GearClass.MAGE, GearClass.SHIELD, GearClass.TOOL, null}) {
            assertEquals(List.of("ROLLSTATS slot 0 (weapon): 0=0 1=1000 2=0 3=0", "ROLLSTATS slot 1 (unique): 0=0 1=180 2=420 3=400"),
                    EnchantRollItems.rollStatsLines("x", Optional.empty(), other, 1000, tally, bens, 0, 0, 0).subList(1, 3),
                    String.valueOf(other));
        }
    }
}
