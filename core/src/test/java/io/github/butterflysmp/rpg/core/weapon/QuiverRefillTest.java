package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import io.github.butterflysmp.rpg.core.weapon.QuiverRefill.Change;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** THE QUIVER REFILLS ITSELF (u8/e-bow-refill; Ben, 2026-12-23), executed tick by tick on the pure class. */
class QuiverRefillTest {

    private static final OptionalInt CAP = OptionalInt.of(24);

    /** The ticks (from 1) an arrow arrived on, over {@code ticks} ticks from an empty quiver of {@code capacity}. */
    private static List<Integer> arrivals(int rate, int ticks, int capacity) {
        List<Integer> out = new ArrayList<>();
        PlayerQuiver q = PlayerQuiver.of(0);
        for (int t = 1; t <= ticks; t++) {
            PlayerQuiver next = q.tick(OptionalInt.of(capacity), false, rate);
            assertTrue(next.count() - q.count() <= 1, "one arrow at a time, tick " + t);
            if (next.count() > q.count()) out.add(t);
            q = next;
        }
        return out;
    }

    /** B2: Ben's "2 arrows a second", and the three rates Deft Hands makes of it. */
    @Test
    void theBaseIsTwoArrowsASecond() {
        assertEquals(2, QuiverSize.PLAYER_REFILL_PER_SECOND);
        assertEquals(List.of(2, 3, 4, 5), List.of(QuiverRefill.rate(0), QuiverRefill.rate(1), QuiverRefill.rate(2), QuiverRefill.rate(3)));
    }

    /** B2: THE TICK PATTERN OF EACH RATE, over two seconds: the header's four lines, and every second the same. */
    @Test
    void theTickPatternOfEachRate() {
        Map<Integer, List<Integer>> got = new LinkedHashMap<>();
        for (int rate : new int[]{2, 3, 4, 5}) got.put(rate, arrivals(rate, 40, 24));
        got.forEach((r, ticks) -> System.out.println("REFILL rate=" + r + " ticks=" + ticks));
        assertEquals(List.of(10, 20, 30, 40), got.get(2));
        assertEquals(List.of(7, 14, 20, 27, 34, 40), got.get(3));
        assertEquals(List.of(5, 10, 15, 20, 25, 30, 35, 40), got.get(4));
        assertEquals(List.of(4, 8, 12, 16, 20, 24, 28, 32, 36, 40), got.get(5));
    }

    /** B2: from empty to full at 2 a second is 240 ticks, twelve seconds, and there it stops. */
    @Test
    void itFillsToHisCapacityAndNoFurther() {
        List<Integer> got = arrivals(2, 1000, 24);
        assertEquals(24, got.size());
        assertEquals(240, got.getLast());
    }

    /** B2: AT CAPACITY THE CREDIT IS ZERO AND STAYS ZERO: the arrow after a shot from full comes a whole interval later. */
    @Test
    void nothingIsBankedWhileFull() {
        PlayerQuiver q = PlayerQuiver.of(24);
        for (int t = 0; t < 57; t++) q = q.tick(CAP, false, 2);
        assertEquals(24, q.count());
        assertEquals(0, q.credit());
        q = q.spend(1);
        for (int t = 1; t <= 9; t++) {
            q = q.tick(CAP, false, 2);
            assertEquals(23, q.count(), "tick " + t);
        }
        assertEquals(24, q.tick(CAP, false, 2).count(), "the tenth tick");
        // A rate whose last arrow leaves a remainder (3 a second: credit 21) keeps none of it once that arrow filled him.
        PlayerQuiver last = PlayerQuiver.of(23);
        for (int t = 1; t <= 7; t++) last = last.tick(CAP, false, 3);
        assertEquals(24, last.count());
        assertEquals(0, last.credit(), "the 1 left over is not banked");
        // And a credit he arrives at full WITH (his size fell onto his count) is dropped by the first tick.
        PlayerQuiver onto = PlayerQuiver.of(24).tick(OptionalInt.of(30), false, 5);
        assertEquals(5, onto.credit());
        assertEquals(0, onto.tick(CAP, false, 5).credit());
    }

    /** B3: "The quiver does not refill while I am drawing a bow", and the credit he had is KEPT. */
    @Test
    void aDrawPausesItAndKeepsTheCredit() {
        PlayerQuiver q = PlayerQuiver.of(5);
        for (int t = 0; t < 6; t++) q = q.tick(CAP, false, 2);
        assertEquals(12, q.credit());
        for (int t = 0; t < 200; t++) {
            assertSame(q, q.tick(CAP, true, 2), "a draw changes nothing");
        }
        for (int t = 1; t <= 3; t++) q = q.tick(CAP, false, 2);
        assertEquals(5, q.count());
        assertEquals(6, q.tick(CAP, false, 2).count(), "6 ticks before the draw and 4 after it: ten");
    }

    /** B5: more than it holds is removed by ONE tick, drawing or not, and does not come back with the size. */
    @Test
    void moreThanItHoldsIsRemovedInOneTickAndIsGone() {
        for (boolean drawing : new boolean[]{false, true}) {
            QuiverRefill.Step step = QuiverRefill.tick(42, 8, CAP, drawing, 2);
            assertEquals(new QuiverRefill.Step(24, 0, Change.CLAMPED), step, "drawing " + drawing);
        }
        PlayerQuiver q = PlayerQuiver.of(42).tick(CAP, false, 2);
        assertEquals(24, q.tick(OptionalInt.of(42), false, 2).count(), "the leggings back on: still 24");
    }

    /**
     * B5a (the seat's R2): UNTIL HIS CAPACITY IS READY NOTHING IS CLAMPED AND NOTHING IS REFILLED. 42 saved, a fresh register
     * reads 24: no arrow is lost by the pass, by a set, or by a spend beyond the one spent.
     */
    @Test
    void whileHisCapacityIsNotReadyNoArrowIsLostOrGained() {
        OptionalInt notReady = OptionalInt.empty();
        PlayerQuiver q = PlayerQuiver.of(42);
        for (int t = 0; t < 40; t++) q = q.tick(notReady, false, 5);
        assertEquals(42, q.count(), "the pass");
        assertEquals(0, q.credit());
        assertEquals(41, q.spend(1).count(), "a shot spends its one and clamps nothing");
        assertEquals(42, PlayerQuiver.of(0).set(42, notReady).count(), "a set");
        assertEquals(3, PlayerQuiver.of(3).tick(notReady, false, 20).count(), "and nothing is refilled");
        // Then the pass runs and his leggings read 42: he has lost nothing.
        assertEquals(42, q.tick(OptionalInt.of(42), false, 2).count());
    }

    @Test
    void aRateThatIsNotOneToTwentyIsRefused() {
        for (int rate : new int[]{0, -1, 21}) {
            assertThrows(IllegalArgumentException.class, () -> QuiverRefill.tick(1, 0, CAP, false, rate));
        }
        assertEquals(2, QuiverRefill.tick(1, 0, CAP, false, 20).count(), "20 a second is one every tick");
    }

    /** R4's report: how long an empty quiver stays empty at each rate, and with a credit it had already. */
    @Test
    void theFirstArrowAfterEmpty() {
        assertEquals(List.of(10, 7, 5, 4), List.of(arrivals(2, 40, 24).getFirst(), arrivals(3, 40, 24).getFirst(),
                arrivals(4, 40, 24).getFirst(), arrivals(5, 40, 24).getFirst()));
    }
}
