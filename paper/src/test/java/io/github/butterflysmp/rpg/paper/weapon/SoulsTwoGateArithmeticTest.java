package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CandidateCascade;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantCandidatesLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.SplittableRandom;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-souls-2 (the seat's G1, 2026-11-29): RC1R's and CH1R's figures for THIS stack, where armor's normal pool is SEVEN
 * (soul_bank among them). EXECUTED, not carried from the six: the real roll, through the shipped cascade's own loader,
 * on an iron helmet and an iron chestplate with this stack's roster.
 */
class SoulsTwoGateArithmeticTest {

    private static final Logger LOG = Logger.getLogger("SoulsTwoGateArithmeticTest");

    private static ArmorDefinition piece(String id) {
        return new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor")).find(id).orElseThrow();
    }

    /** The pool lines both rows read: the seven, in roster (file-name) order; a chestplate's slot 0 Chronos alone. */
    @Test
    void thePoolOfSeven() {
        EnchantRegistry r = SoulBankTest.shipped();
        var roster = EnchantRollItems.roster(r.all());
        assertEquals(List.of("growth", "mana_bank", "mana_battery", "mending", "protection", "recovery", "soul_bank", "unbreaking"),   // 2026-12-20 (Mending, update 6): + mending, under a durable Has (requires: durability, as Unbreaking; only the elytra of the armour is durable)
                EnchantRoll.normalPoolFor(new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                        .map(EnchantRoll.Rollable::enchantId).toList());
    }

    /**
     * THE BANDS FOR A POOL OF SEVEN, EXECUTED. 200,000 real rolls of a normal slot of an iron helmet (this stack's roster,
     * the shipped cascade): the share of each candidate count is read, and each is within 0.005 of the cascade's own true
     * odds (10%, 36%, 37.8%, 16.2%): with seven candidates no tier is capped (the largest is 4). The ±3σ bands for 500
     * rolls are then computed from those odds, and printed and pinned.
     *
     * <p><b>SPLIT 2026-12-19 (Ben: three a column).</b> The shipped cascade lost its 4-at-10% tier, so the REAL roll on
     * this head now reads 40%, 42%, 18% (executed below), and the gate's own bands are kept as GATE-souls-2 read them:
     * arithmetic from the four-tier odds it was written against, frozen with the gate ({@link #gateSoulsTwoOwnBands}).
     */
    @Test
    void theBandsForAPoolOfSeven_executedThroughTheRealRoll() {
        EnchantRegistry r = SoulBankTest.shipped();
        var roster = EnchantRollItems.roster(r.all());
        CandidateCascade cascade = new EnchantCandidatesLoader(LOG).load(new File("src/main/resources/content/enchant_candidates.yml"));
        SplittableRandom random = new SplittableRandom(20261129L);
        int n = 200_000;
        int[] counts = new int[8];
        var helmetKey = EnchantRollItems.slotZeroKey(piece("iron_helmet"));   // once: the pool does not change per roll
        for (int i = 0; i < n; i++) {
            EnchantState s = EnchantRoll.roll(helmetKey, java.util.Optional.empty(),
                    new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster, cascade, random::nextDouble);
            counts[s.slots().get(2).candidates().size()]++;
        }
        double[] odds = {0.18, 0.42, 0.40};   // 1, 2, 3 candidates: the shipped cascade's true odds since 2026-12-19
        for (int k = 1; k <= 3; k++) {
            double share = (double) counts[k] / n;
            System.out.printf("SO2 ROLL k=%d share=%.4f odds=%.4f%n", k, share, odds[k - 1]);
            assertTrue(Math.abs(share - odds[k - 1]) < 0.005, "k=" + k + " share " + share);
        }
        assertEquals(0, counts[0] + counts[4] + counts[5] + counts[6] + counts[7],
                "no slot holds 0 or more than 3 candidates");
        assertEquals(List.of("4=[30,70]", "3=[148,212]", "2=[157,221]", "1=[57,105]"), gateSoulsTwoOwnBands());
    }

    /** GATE-souls-2's RC1R bands for 500 rolls, from the four-tier odds it read (10%, 36%, 37.8%, 16.2%). Frozen. */
    private static List<String> gateSoulsTwoOwnBands() {
        double[] odds = {0.162, 0.378, 0.36, 0.10};   // 1, 2, 3, 4 candidates: the cascade as shipped until 2026-12-19
        List<String> bands = new ArrayList<>();
        for (int k = 4; k >= 1; k--) {
            double p = odds[k - 1];
            double mean = 500 * p;
            double sigma = Math.sqrt(500 * p * (1 - p));
            bands.add(k + "=[" + (int) Math.ceil(mean - 3 * sigma) + "," + (int) Math.floor(mean + 3 * sigma) + "]");
        }
        System.out.println("RC1R BANDS " + bands);
        return bands;
    }

    /** RC1R and CH1R's lores whole (unchanged by the stack: their rows' pieces carry Recovery or Chronos alone). */
    @Test
    void theTwoTooltipsWhole() {
        EnchantRegistry r = SoulBankTest.shipped();
        List<String> helmet = TrueTooltipsConsistencyTest.plain(ArmorItems.tooltip(piece("iron_helmet"),
                TrueTooltipsConsistencyTest.activeAt("recovery", 3), r, OptionalInt.of(100)));
        List<String> chest = TrueTooltipsConsistencyTest.plain(ArmorItems.tooltip(piece("iron_chestplate"),
                TrueTooltipsConsistencyTest.activeAt("chronos", 3), r, OptionalInt.of(100)));
        assertEquals(List.of("Gear Score: 100", "Recovery III", "", "Defense: 10", "Health Regen: +3/5s", "",
                "Set Bonus (4 pieces):", "+100 Max Health", "", "Honest plate. It has no opinion about who wears it.", "",
                "Common Helmet"), helmet);
        assertEquals(List.of("Gear Score: 100", "Chronos III", "", "Defense: 16", "Cooldown Reduction: 30%", "",
                "Set Bonus (4 pieces):", "+100 Max Health", "", "Honest plate. It has no opinion about who wears it.", "",
                "Common Chestplate"), chest);
    }
}
