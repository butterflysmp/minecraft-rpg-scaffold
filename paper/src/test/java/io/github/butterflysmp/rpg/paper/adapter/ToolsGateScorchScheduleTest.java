package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.Scorch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-tools BL3RAR, THE SCORCH HALF, EXECUTED (GATE-mini-golem's owed list: "the health WITH Scorch: each DOTTICK on the
 * mob counted in the sum beside the bolts"). Through the REAL {@link ScorchStatus} on the clock fake
 * ({@link FakeTickTarget}, which defers by its delay as Paper's entity scheduler does): the first bolt's accrual starts
 * the burn, every later bolt refreshes it (READ, {@code DotStatus.apply}: "refresh the whole timer, and DO NOT restart the
 * task"; the cap is the larger, half a 36 hit), and each burn deals {@code min(5% of 1000, 18)} = 18.
 *
 * <p>The hits land on the shots' own gaps (+0, +4, +8, +50, +54, +58 from the first; executed in
 * {@code ToolsGateArithmeticTest}); the first hit's application tick H1 is A + f, the flight and the one-tick hop, f READ
 * as 4 on the boot of 95d2c76d (every shot's hit 4 later, 3133 to 3137). The row reads at R = S + 74 with A in [S, S + 1].
 * THE ROW HOLDS FOR EVERY f IN [3, 6] AT BOTH PARITIES: three burns before the read, the fourth after it, none within 3
 * ticks of it. That margin is why the read moved from BL3RA's 64, where a third burn could share the read's tick.
 *
 * <p><b>FROZEN 2026-12-20 (the burn pool, Update 6: Scorch, Ignite and Wither).</b> The gate ran on the old burn, every
 * tick {@code min(5% of max, cap)}, and its row's figure {@link #BURN} = 18 is that rule's: it is kept, computed by
 * {@link #frozenBurn} as the gate predicted it. The burn TIMES are still the live store's (the pool kept the clock, the
 * refresh and the phase). Under the pool the six hits would burn other amounts, so GATE-tools BL3RAR's health figure is
 * STALE.
 */
public class ToolsGateScorchScheduleTest {

    /** The scenario's wait between the mob's summon and the read (ToolsGateArithmeticTest asserts the file says it). */
    public static final int READ_AFTER_MOB = 74;
    public static final int BURNS_BEFORE_READ = 3;
    public static final double BURN = 18.0;

    /** The burns' ticks, relative to S, for the first decision at S + parity and the first hit's application at A + f. */
    static List<Long> burnsBeforeRead(int parity, int f, int readAfter) {
        FakeTickTarget clock = new FakeTickTarget();
        FakeScorchSink mob = new FakeScorchSink(clock, 1000.0);
        ScorchStatus scorch = new ScorchStatus();
        UUID id = new UUID(7, 7);
        long first = parity + f;   // S = 0
        long[] hits = {first, first + 4, first + 8, first + 50, first + 54, first + 58};
        for (long h : hits) {
            clock.advance((int) (h - clock.now()));
            scorch.apply(id, clock, mob, 36.0, Scorch.DEFAULT_SHARE,
                    io.github.butterflysmp.rpg.core.combat.BurnPool.ticksFor(Scorch.DEFAULT_DURATION_TICKS, Scorch.PERIOD_TICKS),
                    new UUID(1, 1), "fire", 0, io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon());
        }
        clock.advance((int) (readAfter - clock.now()));
        return mob.burns.stream().map(FakeScorchSink.Burn::atTick).toList();
    }

    /** FROZEN 2026-12-20 (the burn pool): the deleted tick as the gate ran it, min(5% of max, half the hit). */
    static double frozenBurn(double maxHealth, double hit) {
        return Math.min(0.05 * maxHealth, hit * 0.5);
    }

    @Test
    void threeBurnsBeforeTheRead_theFourthAfter_atEveryFlightAndBothParities() {
        for (int parity = 0; parity <= 1; parity++) {
            for (int f = 3; f <= 6; f++) {
                long h1 = parity + f;
                List<Long> burns = burnsBeforeRead(parity, f, READ_AFTER_MOB);
                assertEquals(List.of(h1 + 20, h1 + 40, h1 + 60), burns, "parity " + parity + ", f " + f);
                assertTrue(READ_AFTER_MOB - burns.getLast() >= 3, "no burn within 3 of the read: " + burns);
                assertTrue(h1 + 80 - READ_AFTER_MOB >= 3, "the fourth burn 3 or more after the read");
            }
        }
        assertEquals(BURNS_BEFORE_READ, burnsBeforeRead(0, 4, READ_AFTER_MOB).size());
        assertEquals("18.000", String.format(java.util.Locale.ROOT, "%.3f", frozenBurn(1000.0, 36.0)));
    }

    /** The control: BL3RA's read at 64 is AMBIGUOUS, a third burn at H1 + 60 = 64 when A = S and f = 4 (its read tick). */
    @Test
    void theControl_bl3rasReadAt64_couldShareATickWithTheThirdBurn() {
        assertEquals(List.of(24L, 44L, 64L), burnsBeforeRead(0, 4, 64), "the third burn lands ON the read tick");
        assertEquals(List.of(25L, 45L), burnsBeforeRead(1, 4, 64), "and misses it at the other parity: 2 or 3");
    }
}
