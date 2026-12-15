package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.enchant.Thorns;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.summon.SoulBond;
import io.github.butterflysmp.rpg.core.summon.SoulBond.Source;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE MELEE ULTIMATE'S REDUCTION (the seat's groundwork brief, 2026-12-15, A1 to A5 and A8). Ben: <i>"a flat 80% damage
 * reduction to non environmental damage"</i>, and later, which wins: <i>"The 80% damage reduction should not work on the
 * storm."</i> The sort is SoulBond's, read, never twinned (A1). The fraction in these rows is a fixture, not content: the
 * content number lives once, in melee.yml (A6), and its own test reads it there.
 */
class DamageReductionTest {

    private static final double F = 0.5;   // a fixture fraction, deliberately not 0.80, so a hard-coded 0.80 cannot pass

    /** A2: MOB and OTHER_PLAYER are cut, by (1 - f). */
    @Test
    void a2_aMobsHitAndAnotherPlayersHitAreCut() {
        assertEquals(50.0, DamageReduction.cut(F, Source.MOB, HitOrigin.SORTED, 100.0), 1e-12);
        assertEquals(50.0, DamageReduction.cut(F, Source.OTHER_PLAYER, HitOrigin.SORTED, 100.0), 1e-12);
        assertEquals(20.0, DamageReduction.cut(0.80, Source.MOB, HitOrigin.SORTED, 100.0), 1e-12);
    }

    /** A2: WORLD_OR_SELF, VOID and SUMMON are never cut. */
    @Test
    void a2_theWorldHimselfTheVoidAndASummonAreNeverCut() {
        assertEquals(100.0, DamageReduction.cut(F, Source.WORLD_OR_SELF, HitOrigin.SORTED, 100.0));
        assertEquals(100.0, DamageReduction.cut(F, Source.VOID, HitOrigin.SORTED, 100.0));
        assertEquals(100.0, DamageReduction.cut(F, Source.SUMMON, HitOrigin.SORTED, 100.0));
        assertFalse(DamageReduction.cuts(Source.WORLD_OR_SELF, HitOrigin.SORTED));
    }

    /**
     * A3: THE STORM IS EXCLUDED BY ITS DECLARED ORIGIN, NOT BY ITS DEALER. Its dealer today is the victim (so it sorts
     * WORLD_OR_SELF); here the dealer is changed to another body, a mob and a player, and the strike is still uncut.
     */
    @Test
    void a3_theStormIsUncutWhoeverItsDealerIs() {
        Source dealtByHimself = SoulBond.classify(false, Side.PLAYER, true, false);
        Source dealtByAMob = SoulBond.classify(false, Side.MOB, false, false);
        Source dealtByAPlayer = SoulBond.classify(false, Side.PLAYER, false, false);
        assertEquals(Source.WORLD_OR_SELF, dealtByHimself);
        assertEquals(Source.MOB, dealtByAMob);
        assertEquals(Source.OTHER_PLAYER, dealtByAPlayer);
        for (Source s : new Source[]{dealtByHimself, dealtByAMob, dealtByAPlayer}) {
            assertEquals(100.0, DamageReduction.cut(F, s, HitOrigin.DECLARED_ENVIRONMENT, 100.0), "the Storm, dealt as " + s);
        }
        // CONTROL: the same mob-dealt hit WITHOUT the declaration is cut, so the row above is the origin's doing.
        assertEquals(50.0, DamageReduction.cut(F, dealtByAMob, HitOrigin.SORTED, 100.0));
    }

    /**
     * A4, the seat's reading: everything a mob did to him is a mob's hit. A creeper's blast credited to the creeper, and a
     * Scorch or Wither tick whose applier is a mob, sort MOB and are cut; a tick whose applier is himself, or absent, is not.
     */
    @Test
    void a4_aCreepersBlastAndAMobLeftTickAreCut_aTickOfHisOwnOrOfNobodyIsNot() {
        Source creeperBlast = SoulBond.classify(false, Side.MOB, false, false);
        Source tickAppliedByAMob = SoulBond.classify(false, Side.MOB, false, false);
        Source tickAppliedByHimself = SoulBond.classify(false, Side.PLAYER, true, false);
        Source tickWithNoApplier = SoulBond.classify(false, Side.MOB, false, true);
        assertEquals(50.0, DamageReduction.cut(F, creeperBlast, HitOrigin.SORTED, 100.0));
        assertEquals(50.0, DamageReduction.cut(F, tickAppliedByAMob, HitOrigin.SORTED, 100.0));
        assertEquals(100.0, DamageReduction.cut(F, tickAppliedByHimself, HitOrigin.SORTED, 100.0));
        assertEquals(100.0, DamageReduction.cut(F, tickWithNoApplier, HitOrigin.SORTED, 100.0));
    }

    /**
     * A5, EXECUTED, the reads file's worked row (Q7, OrderSim): a hit of 100 on defense 50, through the shield's 0.35, with
     * f = 0.80, in applyNow's order (the shield's exchange upstream, then the cut, then the redirect or the store). The
     * ORDER in applyNow is pinned from the source by the paper module's UltimateReductionWiringTest.
     */
    @Test
    void a5_theWorkedRow() {
        double thrown = 100.0;
        double blocked = Shield.applyBlock(thrown, 0.35);                                          // the listener's exchange
        double cut = DamageReduction.cut(0.80, Source.MOB, HitOrigin.SORTED, blocked);             // applyNow, before the redirect
        assertEquals(8.6667, Defense.applyDefense(cut, 50.0), 1e-4, "what he takes");
        assertEquals(30.0, Thorns.reflected(thrown, 30.0), 1e-12, "Thorns reflects the hit as thrown, untouched by the cut");
        assertEquals(9.1, SoulBond.reduced(cut, 30.0), 1e-12, "a bonded wolf he rides takes the cut hit, then its own 30%");
        // CONTROL: the cut AFTER the redirect would hand the wolf the uncut hit.
        assertEquals(45.5, SoulBond.reduced(blocked, 30.0), 1e-12);
    }

    /** A6's bounds: 0 to 1 inclusive; anything else, NaN included, is refused by name. */
    @Test
    void a6_aFractionOutsideZeroToOneIsRefused() {
        assertEquals(0.0, DamageReduction.fraction(0.0));
        assertEquals(1.0, DamageReduction.fraction(1.0));
        assertEquals(0.8, DamageReduction.fraction(0.8));
        for (double bad : new double[]{-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> DamageReduction.fraction(bad));
            assertTrue(e.getMessage().contains("ultimate_damage_reduction"), e.getMessage());
        }
    }

    /** A8: one line per cut hit, naming the victim, the sort, the amount before and after; no tick. */
    @Test
    void a8_theTraceLine() {
        assertEquals("REDUCTION victim=Ben source=mob in=100.000 out=20.000",
                DamageReduction.traceLine("Ben", Source.MOB, 100.0, 20.0));
        assertFalse(DamageReduction.traceLine("Ben", Source.MOB, 100.0, 20.0).contains("tick"));
    }
}
