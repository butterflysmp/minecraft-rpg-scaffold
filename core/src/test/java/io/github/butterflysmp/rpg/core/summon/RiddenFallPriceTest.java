package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.combat.DamageScale;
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
 * <p><b>BEN'S RULING, 2026-12-18 (verbatim): "Same share as a player (Recommended)"</b>, on the option "The summon loses
 * the same share of its health that a player loses of theirs for that fall. A 5-block drop costs the wolf 16 of 160, a
 * 10-block drop 56, and it dies at 23 blocks, the same height that kills a player." So a ridden fall is priced on the
 * PLAYER's basis: the vanilla amount over a player's vanilla max ({@link DamageScale#VANILLA_BAR_POINTS}, 20; READ,
 * javap, the 26.3 jar: {@code Attributes.MAX_HEALTH} is a {@code RangedAttribute} of default 20.0, and
 * {@code Player.createAttributes} does not set it), times the summon's own custom max. The reroute expresses it by
 * pricing a ridden fall with the puppeted basis ({@code RpgListeners.onEnvironmentalDamage}: {@code isBarPuppeted(id) ||
 * summonWorldHit}, since 2026-12-19 every world cause that lands on a summon, SummonWorldHitTableTest). Every other
 * reroute on every other body is unmoved ({@link #theGenericMobPriceDidNotMove}).
 *
 * <p>The vanilla amount is {@link SummonLeap#fallDamage}, vanilla's {@code floor(fall + 1e-6 - safe_fall_distance)} at
 * the default 3 and a multiplier of 1 (READ, javap: {@code LivingEntity.calculateFallDamage} and
 * {@code calculateFallPower}; no summon spawn and no gear of ours writes either attribute). The wolf's custom max is
 * {@code health: 160} x GS / 100 ({@code SummonStore.Summon.cast}); its own vanilla MAX_HEALTH is 8, an untamed wolf's
 * (READ, javap: {@code Wolf.createAttributes} and {@code applyTamingSideEffects}), which the ridden price no longer reads.
 * The rider: a base player's 100, his bar puppeted. All BEFORE Defense and Soul Bond, which apply after it as before.
 */
class RiddenFallPriceTest {

    private static final double WOLF_HEALTH = 160;     // bone_whistle_wolf.yml, BEN 2026-12-08
    private static final double WOLF_ATTRIBUTE = 8.0;  // READ, an untamed wolf's MAX_HEALTH
    private static final double RIDER_MAX = 100;       // a base player's custom max

    /** The RIDDEN fall's price: the summon's max on the player's basis (the reroute's puppeted denominator). */
    private static double wolf(double blocks, int score) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), false,
                GearScore.scaledDamage(WOLF_HEALTH, score), WOLF_ATTRIBUTE, true);
    }

    /** The GENERIC mob price, which every unridden body still pays: its own vanilla attribute's basis. */
    private static double generic(double blocks, double customMax, double vanillaMax) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), false, customMax, vanillaMax, false);
    }

    private static double rider(double blocks) {
        return RerouteDamagePrice.of(SummonLeap.fallDamage(blocks), Optional.empty(), true, RIDER_MAX, Double.NaN, true);
    }

    /**
     * D, RESTATED 2026-12-18 (Ben: "Same share as a player"): falls of 5, 10, 22, 23 and 40 blocks, on the wolf at GS 100
     * (its shipped 160) and at GS 200 (320), and on a base rider. The wolf loses the share he would: 23 blocks kills both.
     */
    @Test
    void theTable() {
        assertEquals(20.0, DamageScale.VANILLA_BAR_POINTS, "the player's vanilla max, the basis");
        assertEquals(160.0, GearScore.scaledDamage(WOLF_HEALTH, 100), "the wolf's max at GS 100 is its shipped 160");
        assertEquals(320.0, GearScore.scaledDamage(WOLF_HEALTH, 200), "and 320 at GS 200");
        double[][] rows = {
                // blocks, vanilla, wolf GS 100, wolf GS 200, rider (before this PR, his bill)
                {5, 2, 16, 32, 10},      // RESTATED 2026-12-18 (Ben: "Same share as a player")
                {10, 7, 56, 112, 35},    // RESTATED 2026-12-18 (Ben: "Same share as a player")
                {22, 19, 152, 304, 95},  // RESTATED 2026-12-18 (Ben: "Same share as a player")
                {23, 20, 160, 320, 100}, // RESTATED 2026-12-18 (Ben: "Same share as a player"): kills at either GS
                {40, 37, 296, 592, 185}, // RESTATED 2026-12-18 (Ben: "Same share as a player")
        };
        for (double[] r : rows) {
            assertEquals((int) r[1], SummonLeap.fallDamage(r[0]), r[0] + " blocks: vanilla");
            assertEquals(r[2], wolf(r[0], 100), 1e-9, r[0] + " blocks: the wolf at GS 100");
            assertEquals(r[3], wolf(r[0], 200), 1e-9, r[0] + " blocks: the wolf at GS 200");
            assertEquals(r[4], rider(r[0]), 1e-9, r[0] + " blocks: a base rider");
        }
    }

    /**
     * RESTATED 2026-12-18 (Ben: "Same share as a player"): which falls kill it. 23 blocks takes its whole max, at any gear
     * score, the height that kills a player of any max; 22 leaves it one twentieth.
     */
    @Test
    void twentyThreeBlocksKillsIt_atAnyGearScore_asItKillsAPlayer() {
        for (int score : new int[] {100, 200}) {
            double max = GearScore.scaledDamage(WOLF_HEALTH, score);
            assertEquals(max, wolf(23, score), 1e-9, "23 blocks at GS " + score + ": its whole max");
            assertEquals(max * 19 / 20, wolf(22, score), 1e-9, "22 blocks at GS " + score + ": 19/20 of it");
        }
        assertEquals(RIDER_MAX, rider(23), 1e-9, "CONTROL: 23 blocks is a base player's whole max too");
    }

    /**
     * THE GENERIC PRICE DID NOT MOVE: an unridden body's reroute still divides by its OWN vanilla max. The figures are
     * the ones this PR first shipped for the wolf (10 blocks 140 of 160) and a GS-100 zombie (20 vanilla, custom 100).
     */
    @Test
    void theGenericMobPriceDidNotMove() {
        assertEquals(140.0, generic(10, 160, WOLF_ATTRIBUTE), 1e-9, "a wolf's own basis: 7 / 8 x 160");
        assertEquals(35.0, generic(10, 100, 20), 1e-9, "a zombie (attribute 20, custom 100): 7 / 20 x 100");
        assertEquals(56.0, wolf(10, 100), 1e-9, "CONTROL: the ridden price at the same fall differs");
    }

    /** Soul Bond applies after the price, as before (S3): a bonded wolf's 10-block ridden fall at each level. */
    @Test
    void aBondedWolfsTenBlockFall() {
        double priced = wolf(10, 100);
        assertEquals(56.0, priced, 1e-9);
        double[][] levels = {{10, 50.4}, {20, 44.8}, {30, 39.2}};   // soul_bond.yml value_by_level, BEN "10/20/30%"
        for (double[] l : levels) {
            assertEquals(l[1], SoulBond.reduced(priced, l[0]), 1e-9, "bond " + l[0] + "%");
        }
    }

    /**
     * C and the SAFETY floor, RESTATED 2026-12-18 (Ben: "Same share as a player"): his jump from the saddle on flat ground
     * (launch_up 0.5, gravity 0.08, apex 1.709) costs nothing; the lowest drop that prices above zero is 4 blocks, 8 on
     * the wolf, and 5 on a base rider (17.5 at the bench's 350) if the rule failed and the fall stayed his.
     */
    @Test
    void aFlatLeapCostsNothing_andFourBlocksIsTheFirstPrice() {
        double apex = SummonLeap.apex(0.5, SummonLeap.VANILLA_GRAVITY);
        assertEquals(0, SummonLeap.fallDamage(apex), "the flat leap's fall " + apex);
        assertEquals(0.0, wolf(apex, 100), "the wolf pays nothing for it");
        assertEquals(0.0, wolf(3.999, 100), "under 4 blocks: nothing");
        assertEquals(8.0, wolf(4, 100), 1e-9, "4 blocks: the wolf's first price at GS 100");
        assertEquals(16.0, wolf(4, 200), 1e-9, "4 blocks: at GS 200");
        assertEquals(5.0, rider(4), 1e-9, "4 blocks: his, had the rule failed");
        assertEquals(17.5, RerouteDamagePrice.of(SummonLeap.fallDamage(4), Optional.empty(), true, 350, Double.NaN, true),
                1e-9, "4 blocks on a rider of max 350 (the gates' bench max): his, had the rule failed");
    }
}
