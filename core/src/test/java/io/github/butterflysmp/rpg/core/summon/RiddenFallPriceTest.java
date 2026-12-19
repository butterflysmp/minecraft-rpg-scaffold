package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * BEN'S BUG (2026-12-18, "fall damage is delt to the player not the summon"): WHAT A RIDDEN FALL COSTS, through the
 * SHIPPED pricing ({@link RerouteDamagePrice#of}, the reroute's one call), never restated. While he rides his summon the
 * fall is the summon's (paper's {@code SummonWorldDamage}); this is the table the gate is priced from.
 *
 * <p>The vanilla amount is {@link SummonLeap#fallDamage}, vanilla's {@code floor(fall + 1e-6 - safe_fall_distance)} at
 * the default 3 and a multiplier of 1 (READ, javap, the 26.3 jar: {@code LivingEntity.calculateFallDamage} and
 * {@code calculateFallPower}; no summon spawn and no gear of ours writes either attribute). The wolf: its custom max is
 * {@code health: 160} x GS / 100 ({@code SummonStore.Summon.cast}), its bar NOT puppeted ({@code SummonService}
 * bootstraps it as a non-player), and its real MAX_HEALTH attribute is 8, an untamed wolf's (READ, javap:
 * {@code Wolf.createAttributes} and {@code applyTamingSideEffects}; the spawn sets it untamed). The rider: a base
 * player's 100, his bar puppeted (denominator 20). Both BEFORE Defense ({@code applyDamage} applies it after).
 */
class RiddenFallPriceTest {

    private static final double WOLF_HEALTH = 160;     // bone_whistle_wolf.yml, BEN 2026-12-08
    private static final double WOLF_ATTRIBUTE = 8.0;  // READ, an untamed wolf's MAX_HEALTH
    private static final double RIDER_MAX = 100;       // a base player's custom max

    private static double wolf(double blocks, int score) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), false,
                GearScore.scaledDamage(WOLF_HEALTH, score), WOLF_ATTRIBUTE, false);
    }

    private static double rider(double blocks) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), true, RIDER_MAX, Double.NaN, true);
    }

    /** D: falls of 5, 10, 23 and 40 blocks, on the wolf at GS 100 (its shipped 160) and on a base rider (today's bill). */
    @Test
    void theTable() {
        assertEquals(160.0, GearScore.scaledDamage(WOLF_HEALTH, 100), "the wolf's max at GS 100 is its shipped 160");
        double[][] rows = {
                // blocks, vanilla, wolf, rider (today's bill, which the rule moves to the wolf)
                {5, 2, 40, 10},
                {10, 7, 140, 35},
                {23, 20, 400, 100},
                {40, 37, 740, 185},
        };
        for (double[] r : rows) {
            assertEquals((int) r[1], SummonLeap.fallDamage(r[0]), r[0] + " blocks: vanilla");
            assertEquals(r[2], wolf(r[0], 100), 1e-9, r[0] + " blocks: the wolf at GS 100");
            assertEquals(r[3], rider(r[0]), 1e-9, r[0] + " blocks: a base rider");
        }
    }

    /**
     * Which falls kill it: the price is the PROPORTION (vanilla amount / 8 x its max), so the wolf dies where a vanilla
     * untamed wolf would, at 11 blocks (8 vanilla), at any gear score. 10 blocks leaves it 20 of 160.
     */
    @Test
    void elevenBlocksKillsIt_atAnyGearScore() {
        for (int score : new int[] {100, 200}) {
            double max = GearScore.scaledDamage(WOLF_HEALTH, score);
            assertEquals(max, wolf(11, score), 1e-9, "11 blocks at GS " + score + ": its whole max");
            assertEquals(max * 7 / 8, wolf(10, score), 1e-9, "10 blocks at GS " + score + ": 7/8 of it");
        }
    }

    /**
     * C and the SAFETY floor: his jump from the saddle on flat ground (launch_up 0.5, gravity 0.08, apex 1.709) costs
     * nothing, as today; the lowest drop that prices above zero is 4 blocks, 20 on the wolf, and 5 on a base rider if
     * the rule failed and the fall stayed his (the figure a gate row that drops Ben is priced against).
     */
    @Test
    void aFlatLeapCostsNothing_andFourBlocksIsTheFirstPrice() {
        double apex = SummonLeap.apex(0.5, SummonLeap.VANILLA_GRAVITY);
        assertEquals(0, SummonLeap.fallDamage(apex), "the flat leap's fall " + apex);
        assertEquals(0.0, wolf(apex, 100), "the wolf pays nothing for it");
        assertEquals(0.0, wolf(3.999, 100), "under 4 blocks: nothing");
        assertEquals(20.0, wolf(4, 100), 1e-9, "4 blocks: the wolf's first price");
        assertEquals(5.0, rider(4), 1e-9, "4 blocks: his, had the rule failed");
        assertEquals(17.5, RerouteDamagePrice.of(SummonLeap.fallDamage(4), Optional.empty(), true, 350, Double.NaN, true),
                1e-9, "4 blocks on a rider of max 350 (the gates' bench max): his, had the rule failed");
    }
}
