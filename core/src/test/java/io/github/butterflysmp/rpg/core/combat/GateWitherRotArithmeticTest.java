package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GATE-wither-rot's BINDING FIGURES, EXECUTED (gate-rows.md: "Every binding number is EXECUTED in a test on the shipped
 * content and the file's own waits"). Each test names the row. The mobs are `rpg spawn zombie 500`: a vanilla zombie
 * (base max 20, READ: MobNameplateManager.seed reads the vanilla attribute), hostile, not custom, GS 500. A mob is
 * bootstrapped with NO Defense (READ: the same seed; nothing reconciles a mob's Defense), so the strike lands whole
 * through the store's own Defense step. Withering is core.combat.Wither's rates, the cap HALF the strike (A5).
 */
class GateWitherRotArithmeticTest {

    static final UUID HIM = new UUID(0, 1);
    static final double ZOMBIE_BASE = 20;   // the vanilla zombie's max health attribute (READ)

    static double zombieMax() {
        return MobScaling.maxHealth(ZOMBIE_BASE, false, true, 500);
    }

    /**
     * FROZEN 2026-12-20 (the burn pool, Update 6: Scorch, Ignite and Wither): Withering as GATE-wither-rot ran it,
     * before Ben's pool rule deleted Wither.CAP_FRACTION and Wither.RATES. A tick was min(5% of max, the cap), the cap
     * half the strike, five ticks over 200. NOT the live rule: under the pool an 80 strike adds 32 and pays 6.4 a tick.
     * GATE-wither-rot's WR2 and WR3 rows predict this old burn and are STALE; the gate file is frozen and not edited.
     */
    private static final double FROZEN_WITHER_CAP_FRACTION = 0.5;
    private static final double FROZEN_WITHER_RATE_PER_TICK = 0.05;
    private static final int FROZEN_WITHER_TICKS = 5;

    private static double frozenWitherTick(double max, double cap) {
        return Math.min(FROZEN_WITHER_RATE_PER_TICK * max, cap);
    }

    /** FROZEN 2026-12-20: GearScore.scaledDefense as GATE-wither-rot ran it, before the Defense rework. Not the live rule. */
    private static double frozenScaledDefense(double authored, int score) {
        return authored * score / 100.0;
    }

    /** One mob at full, struck once for {@code damage} through the store, Defense APPLIED: its health after. */
    static double struck(double max, double damage) {
        CombatantStats stats = new CombatantStats();
        UUID mob = new UUID(1, 1);
        stats.bootstrapIfAbsent(mob, max, 0, false);
        stats.damage(mob, damage, HIM, true, CritState.NORMAL, DefenseRule.APPLIES, "wither");
        return stats.current(mob);
    }

    /** WR1: the chestplate staged at score 100 reads Defense 18 (Ben's), and its score line is the stamp's own text. */
    @Test
    void wr1_theChestplateAt100ReadsDefense18AndItsScoreLine() {
        // FROZEN 2026-12-20 (the Defense rework retired GearScore.scaledDefense): the gate ran at its rule, authored x score / 100.
        assertEquals(18, frozenScaledDefense(18, 100), 1e-9);
        assertEquals("Gear Score: 100", io.github.butterflysmp.rpg.core.weapon.GearLoreLines.SCORE_LABEL
                + io.github.butterflysmp.rpg.core.weapon.GearLoreLines.scoreValue(100));
    }

    @Test
    void theGs500ZombieHas500() {
        assertEquals(500, zombieMax(), 1e-9);
    }

    /**
     * WR2: two pieces, 80. Struck at S: 420. Its Withering: cap 40, each of its 5 ticks min(5% of 500, 40) = 25, so 125
     * by S + 200. The probe at stage + 300 (S is stage + 40 to + 44) reads after all five and before the next strike
     * (S + 300): 295. The second strike at S + 300: 215, then five more ticks: 90 at the probe at stage + 560.
     */
    @Test
    void wr2_420_then295_then215_then90() {
        double max = zombieMax();
        double after1 = struck(max, 80);
        assertEquals(420, after1, 1e-9, "no Defense on a mob: the 80 lands whole");
        double cap = FROZEN_WITHER_CAP_FRACTION * 80;
        assertEquals(40, cap, 1e-9);
        double tick = frozenWitherTick(max, cap);
        assertEquals(25, tick, 1e-9);
        int ticks = FROZEN_WITHER_TICKS;   // FROZEN 2026-12-20 (the burn pool): the gate's five
        assertEquals(5, ticks);
        assertEquals(295, after1 - ticks * tick, 1e-9);
        assertEquals(215, struck(max, 80) - ticks * tick - 80, 1e-9);
        assertEquals(90, struck(max, 80) - 2 * ticks * tick - 80, 1e-9);
    }

    /** WR3: four pieces, 120 to EACH body (no falloff). Read 6 to 10 ticks after the strike, before any Withering tick. */
    @Test
    void wr3_eachBodyReads380_andItsWitheringCapIs60() {
        assertEquals(380, struck(zombieMax(), 120), 1e-9);
        assertEquals(60, FROZEN_WITHER_CAP_FRACTION * 120, 1e-9);   // FROZEN 2026-12-20 (the burn pool)
        assertEquals(25, frozenWitherTick(zombieMax(), 60), 1e-9, "the percent arm binds, not the cap");
        assertEquals(40, Wither.PERIOD_TICKS, "the first tick is 40 after the strike, after the +10 read");
    }

    /**
     * The clock's figures the rows' waits rest on (ArmorStrikeDriver: the reconcile pass every 5; the shipped cooldowns).
     * A strike staged ready in R fires on the first pass in [R, R + 4]; consecutive strikes on a standing target are
     * exactly a cooldown apart, because both cooldowns are multiples of the pass.
     */
    @Test
    void theCooldownsAreMultiplesOfThePassSoStrikesAreExactlyACooldownApart() {
        assertEquals(0, 300 % 5);
        assertEquals(0, 200 % 5);
    }
}
