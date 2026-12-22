package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Ignite;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA BURN ON A SUMMON, THE PURE HALF (the seat's brief of 2026-12-22, Y3, Y4; Ben's answer: "Boost the blaze's Scorch
 * (Recommended)"). The percent is read once at the cast off the active behaviours, and each of the summon's hits on a mob
 * carries it as its scorch stamp. What the stamp then does is the Mage's own arithmetic, reached through the same
 * functions ({@link BurnPool#added}, {@link HitAccrual#storedStampAfter}, {@link Ignite#price}); this test executes them
 * on the blaze's bolt for the grid, and copies none.
 */
class ManaBurnSummonTest {

    private static final EnchantBehaviour.ScorchBoost BOOST = new EnchantBehaviour.ScorchBoost(List.of(10.0, 20.0, 30.0));

    @Test
    void y3_thePercentAtTheCast_isTheActiveScorchBoostsAtItsLevel() {
        assertEquals(0.0, SummonEnchants.manaBurn(List.of()), 0.0, "none active: 0");
        assertEquals(10.0, SummonEnchants.manaBurn(List.of(new ActiveBehaviour("mana_burn", 1, BOOST))), 0.0);
        assertEquals(20.0, SummonEnchants.manaBurn(List.of(new ActiveBehaviour("mana_burn", 2, BOOST))), 0.0);
        assertEquals(30.0, SummonEnchants.manaBurn(List.of(new ActiveBehaviour("mana_burn", 3, BOOST))), 0.0);
        assertEquals(0.0, SummonEnchants.manaBurn(List.of(new ActiveBehaviour("wildfire", 2,
                new EnchantBehaviour.HitChain("flint_staff", 60, 30.0, List.of(5.0, 10.0, 15.0))))), 0.0, "another behaviour: 0");
    }

    @Test
    void y3_theStamp_isTheCastsPercent_onAMobHitOnly() {
        SummonEnchants.AtCast at = SummonEnchants.AtCast.NONE.withManaBurn(20);
        assertEquals(20.0, SummonEnchants.scorchStamp(at, MobHostility.Side.MOB), 0.0);
        assertEquals(0.0, SummonEnchants.scorchStamp(at, MobHostility.Side.PLAYER), 0.0, "never on a player (B4)");
        assertEquals(0.0, SummonEnchants.scorchStamp(SummonEnchants.AtCast.NONE, MobHostility.Side.MOB), 0.0, "none cast: 0");
        assertEquals(20.0, at.withFireball(60).withTrain(25).manaBurn(), 0.0, "the other withers keep it");
        assertEquals(20.0, at.withFireball(60).withTrain(25).withManaBurn(20).manaBurn(), 0.0);
        assertTrue(SummonEnchants.scorchStamp(at, MobHostility.Side.MOB) > 0);
        assertFalse(new SummonEnchants.AtCast(0, 0, 0, 0, 0, 0, 0).manaBurn() > 0, "the seven-argument form carries none");
    }

    /**
     * Y4, THE GRID (executed, literal): a blaze bolt of 30 at score 100 on a mob with no Defense (so 30 dealt), Mana Burn
     * 0 / I / II / III. The share is scorch.yml's {@code share: 0.30} (READ; pinned on the shipped file by
     * {@code ManaBurnBlazeContentTest}); the minimum is {@code min_health_share: 0.10} of a 200-health mob.
     */
    @Test
    void y4_theGrid_aBoltOf30_dealtUnchanged_theBurnAndTheMinimumRaised() {
        StringBuilder out = new StringBuilder();
        double share = 0.30, minShare = 0.10, maxHealth = 200, dealt = 30;
        for (int level = 0; level <= 3; level++) {
            SummonEnchants.AtCast at = level == 0 ? SummonEnchants.AtCast.NONE
                    : SummonEnchants.AtCast.NONE.withManaBurn(SummonEnchants.manaBurn(List.of(new ActiveBehaviour("mana_burn",
                    level, BOOST))));
            HitAccrual accrual = HitAccrual.weapon().withScorchStamp(SummonEnchants.scorchStamp(at, MobHostility.Side.MOB));
            double added = BurnPool.added(share, accrual.scorchStampPercent(), dealt);
            double floor = Ignite.price(0, minShare, accrual.storedStampAfter(0), maxHealth).floor();
            out.append(String.format(Locale.ROOT, "mana_burn=%d stamp=%.0f dealt=%.3f burn_added=%.3f ignite_min=%.3f\n",
                    level, accrual.scorchStampPercent(), dealt, added, floor));
        }
        System.out.print("Y4 GRID\n" + out);
        assertEquals("""
                mana_burn=0 stamp=0 dealt=30.000 burn_added=9.000 ignite_min=20.000
                mana_burn=1 stamp=10 dealt=30.000 burn_added=9.900 ignite_min=22.000
                mana_burn=2 stamp=20 dealt=30.000 burn_added=10.800 ignite_min=24.000
                mana_burn=3 stamp=30 dealt=30.000 burn_added=11.700 ignite_min=26.000
                """, out.toString());
    }
}
