package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BURN POOL (Ben, 2026-12-20; the seat's R1 to R3): what a hit adds, what each tick pays, that the last tick empties
 * it, and that a re-hit adds and resets the ticks left. Replaces {@code ScorchTest} (the 5%-of-max rate, the half-the-hit
 * cap and the stack gate, all deleted) and {@code WitherTest}'s rate rows.
 *
 * <p>Every exact figure below was EXECUTED (printed by a scratch run of this class's own expressions, 2026-12-20), not
 * predicted; the grid rows assert the WHOLE schedule against the property that a single addition pays in equal parts.
 */
class BurnPoolTest {

    private static final double EPS = 1e-9;

    /** Every tick of a burn from {@code start} until it is spent. */
    private static List<Double> schedule(BurnPool start) {
        List<Double> out = new ArrayList<>();
        BurnPool p = start;
        int guard = 0;
        while (!p.spent()) {
            out.add(p.nextTick());
            p = p.afterTick();
            if (++guard > 1000) throw new AssertionError("a burn that never ends");
        }
        assertEquals(0.0, p.pool(), 0.0, "the burn ends with the pool EMPTY, exactly");
        return out;
    }

    private static double sum(List<Double> xs) {
        return xs.stream().mapToDouble(Double::doubleValue).sum();
    }

    // --- R1: what a hit adds -------------------------------------------------------------------

    @Test
    void aHitAddsTheShareOfWhatItDealt() {
        // EXECUTED: 0.30 * (1 + 0 / 100.0) * 60 = 18.0; 0.40 * 1.0 * 80 = 32.0
        assertEquals(18.0, BurnPool.added(0.30, 0, 60), EPS, "30% of a 60 hit");
        assertEquals(32.0, BurnPool.added(0.40, 0, 80), EPS, "40% of an 80 hit (Wither)");
        // Mutation: the share read as 0.5 -> 30.0 and 40.0, both rows red.
    }

    @Test
    void manaBurnRaisesTheShareTo33_36_39() {
        // Ben: "30% becomes 33/36/39%". EXECUTED: 0.30 * (1 + 10/100.0) * 100 = 33.0, ...20 -> 36.0, ...30 -> 39.0
        assertEquals(33.0, BurnPool.added(0.30, 10, 100), EPS);
        assertEquals(36.0, BurnPool.added(0.30, 20, 100), EPS);
        assertEquals(39.0, BurnPool.added(0.30, 30, 100), EPS);
    }

    @Test
    void aHitThatDealtNothingAddsNothing() {
        assertEquals(0.0, BurnPool.added(0.30, 30, 0), 0.0);
        assertEquals(0.0, BurnPool.added(0.30, 30, -5), 0.0, "a heal adds nothing");
        assertEquals(0.0, BurnPool.added(0.30, 30, Double.NaN), 0.0, "and a NaN is not a hit");
    }

    // --- R2: the ticks -------------------------------------------------------------------------

    @Test
    void theShippedWindowsAreSixAndFiveTicks() {
        assertEquals(6, BurnPool.ticksFor(Scorch.DEFAULT_DURATION_TICKS, Scorch.PERIOD_TICKS), "Scorch: 120 / 20");
        assertEquals(5, BurnPool.ticksFor(Wither.DEFAULT_DURATION_TICKS, Wither.PERIOD_TICKS), "Wither: 200 / 40");
        assertEquals(3, BurnPool.ticksFor(50, 20), "a dev window that is not whole periods rounds UP");
        assertEquals(1, BurnPool.ticksFor(1, 20));
        assertEquals(0, BurnPool.ticksFor(0, 20), "no window, no ticks");
        assertThrows(IllegalArgumentException.class, () -> BurnPool.ticksFor(120, 0), "a clock of zero is refused");
    }

    @Test
    void sixtyOverSixIsTenEachTickAndTheLastEmptiesIt() {
        // EXECUTED: the printed schedule was [10.0, 10.0, 10.0, 10.0, 10.0, 10.0].
        assertEquals(List.of(10.0, 10.0, 10.0, 10.0, 10.0, 10.0), schedule(new BurnPool(60, 6)));
        // Mutation: divide by the STARTING count (6) every tick -> [10, 8.33.., 6.94.., ...], red.
        // Mutation: the last tick pays pool / 1 computed as pool / ticksLeft with ticksLeft decremented first, or keeps
        // a remainder -> the "ends EMPTY" assertion in schedule() is red.
    }

    @Test
    void theWholeScheduleOverAGridOfPoolsAndTickCountsIsEqualParts() {
        double[] pools = {0.6, 1.0, 7.3, 18.0, 33.3, 100.0, 1234.567};
        for (double pool : pools) {
            for (int n = 1; n <= 8; n++) {
                List<Double> s = schedule(new BurnPool(pool, n));
                assertEquals(n, s.size(), "pool " + pool + " over " + n + ": n ticks");
                for (int i = 0; i < n; i++) {
                    assertEquals(pool / n, s.get(i), EPS, "pool " + pool + " over " + n + ", tick " + (i + 1)
                            + ": one addition pays in EQUAL parts (pool / ticks remaining, each time)");
                }
                assertEquals(pool, sum(s), EPS, "and the ticks sum to what was added");
            }
        }
        // Mutation: divide by the starting count -> the later ticks shrink, red at n >= 2.
    }

    @Test
    void aSpentPoolDealsNothing() {
        assertTrue(BurnPool.EMPTY.spent());
        assertEquals(0.0, BurnPool.EMPTY.nextTick(), 0.0);
        assertEquals(BurnPool.EMPTY, BurnPool.EMPTY.afterTick());
    }

    // --- R3: a re-hit --------------------------------------------------------------------------

    @Test
    void aReHitAddsAndResetsTheTicksLeft() {
        BurnPool p = BurnPool.EMPTY.add(18, 6);           // a 60 hit at 30%
        p = p.afterTick().afterTick();                     // two ticks paid: 3 + 3
        assertEquals(12.0, p.pool(), EPS);
        assertEquals(4, p.ticksLeft());
        p = p.add(18, 6);                                  // a second 60 hit
        assertEquals(30.0, p.pool(), EPS, "added to what was left");
        assertEquals(6, p.ticksLeft(), "and six ticks again, not four");
        List<Double> rest = schedule(p);
        assertEquals(6, rest.size());
        for (double t : rest) assertEquals(5.0, t, EPS, "30 over six");
        // EXECUTED total: 3 + 3 + 6 x 5 = 36 = the two additions.
        assertEquals(36.0, 6.0 + sum(rest), EPS, "every point added is paid, once");
        // Mutation: a re-hit that does not reset ticksLeft -> 4 ticks, red.
    }

    @Test
    void manyReHitsStillPayExactlyWhatWasAdded() {
        // A grid of re-hit timings: a hit every k ticks, h hits, then the burn runs out.
        for (int k = 1; k <= 7; k++) {
            for (int h = 1; h <= 5; h++) {
                BurnPool p = BurnPool.EMPTY;
                double added = 0, paid = 0;
                for (int hit = 0; hit < h; hit++) {
                    double a = BurnPool.added(0.30, 0, 10 + hit * 3.7);
                    added += a;
                    p = p.add(a, 6);
                    for (int t = 0; t < k && !p.spent(); t++) {
                        paid += p.nextTick();
                        p = p.afterTick();
                    }
                }
                paid += sum(schedule(p));
                assertEquals(added, paid, EPS, "a hit every " + k + " ticks, " + h + " hits");
            }
        }
    }

    // --- the defaults ----------------------------------------------------------------------------

    @Test
    void theDefaultsAreBensNumbers() {
        assertEquals(0.30, Scorch.DEFAULT_SHARE, 0.0);
        assertEquals(120, Scorch.DEFAULT_DURATION_TICKS);
        assertEquals(20, Scorch.PERIOD_TICKS);
        assertEquals(0.40, Wither.DEFAULT_SHARE, 0.0);
        assertEquals(200, Wither.DEFAULT_DURATION_TICKS);
        assertEquals(40, Wither.PERIOD_TICKS);
        assertEquals(2.0, Scorch.UNDECLARED_DAMAGE, 0.0, "the status route's fallback basis, today's figure (R10)");
    }
}
