package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * STRENGTH'S REGENERATION (the seat's ST2, 2026-12-08), executed on the pool itself with a fake clock.
 *
 * <p>BEN: "It only regens if you haven't attacked for 5 seconds or more. After it starts regening, it takes 5 seconds to
 * fully fill from 0." The numbers here are the brief's (cap 100, idle 100 ticks, fill 100 ticks, so 1 a tick); that the
 * SHIPPED numbers are these is held in paper, where they live ({@code StrengthNumbersTest}).
 *
 * <p>Mutations, each run and reverted (the report names the red test): the idle wait removed from {@code valueAt}
 * ({@code - idle} deleted) reds {@link #fromZeroAtTickZeroTheBriefsFourReadings} and
 * {@link #everyTickUpToTheIdleEndReadsTheValueLeft}; the cap removed ({@code Math.min} dropped) reds the 260 reading.
 */
class StrengthRegenTest {

    private static final double MAX = 100.0;
    private static final long IDLE = 100;
    private static final double RATE = MAX / 100;   // fills in 100 ticks
    private static final String STRENGTH = ResourceCost.STRENGTH;

    private final AtomicLong tick = new AtomicLong();
    private final UUID ben = UUID.randomUUID();

    /** Strength waits IDLE ticks; mana does not wait at all, in the SAME pool, which is the shipped shape. */
    private ResourcePool pool() {
        return new ResourcePool(tick::get, MaxResolver.fixed(MAX), RegenResolver.fixed(RATE),
                id -> STRENGTH.equals(id) ? IDLE : ResourcePool.NO_IDLE);
    }

    @Test
    void fromZeroAtTickZeroTheBriefsFourReadings() {
        ResourcePool pool = pool();
        tick.set(0);
        pool.setCurrent(ben, STRENGTH, 0);
        assertEquals(0.0, readAt(pool, 100), "tick 100 reads 0");
        assertEquals(50.0, readAt(pool, 150), "tick 150 reads 50");
        assertEquals(100.0, readAt(pool, 200), "tick 200 reads 100");
        assertEquals(100.0, readAt(pool, 260), "tick 260 reads 100: capped");
    }

    @Test
    void everyTickUpToTheIdleEndReadsTheValueLeft() {
        ResourcePool pool = pool();
        tick.set(0);
        pool.setCurrent(ben, STRENGTH, 0);
        for (long t = 0; t <= IDLE; t++) assertEquals(0.0, readAt(pool, t), "tick " + t);
        assertEquals(1.0, readAt(pool, IDLE + 1), "the first tick of regeneration");
    }

    @Test
    void anAttackAtOneFiftyThatSpendsNothingHoldsFiftyUntilTwoFiftyThenRises() {
        ResourcePool pool = pool();
        tick.set(0);
        pool.setCurrent(ben, STRENGTH, 0);
        tick.set(150);
        assertEquals(50.0, pool.restamp(ben, STRENGTH), "the stamp returns the value, unchanged by it");
        for (long t = 150; t <= 250; t++) assertEquals(50.0, readAt(pool, t), "tick " + t);
        assertEquals(51.0, readAt(pool, 251), "rising again the tick after 250");
        assertEquals(100.0, readAt(pool, 300), "full 50 ticks later");
    }

    @Test
    void aSpendRestartsTheWaitAsAStampDoes() {
        ResourcePool pool = pool();
        tick.set(1000);
        assertTrue(pool.tryConsume(ben, STRENGTH, 10), "full by default: 100 covers 10");
        assertEquals(90.0, readAt(pool, 1000));
        assertEquals(90.0, readAt(pool, 1100), "still waiting at the idle end");
        assertEquals(100.0, readAt(pool, 1110), "refilled 10 ticks after it");
    }

    @Test
    void anOwnerWithNoEntryIsFullAndAStampWritesFull() {
        ResourcePool pool = pool();
        tick.set(7);
        assertEquals(MAX, pool.current(ben, STRENGTH), "absent is full, as mana is");
        assertEquals(MAX, pool.restamp(ben, STRENGTH));
        assertEquals(MAX, pool.stored(ben, STRENGTH).orElseThrow(), "the stamp wrote an entry at the full value");
    }

    @Test
    void manaInTheSamePoolDoesNotWait() {
        ResourcePool pool = pool();
        tick.set(0);
        pool.setCurrent(ben, ResourceCost.DEFAULT_RESOURCE, 0);
        tick.set(1);
        assertEquals(1.0, pool.current(ben, ResourceCost.DEFAULT_RESOURCE),
                "idle 0: mana rises the tick after it is written, as it always did");
        tick.set(50);
        assertEquals(50.0, pool.current(ben, ResourceCost.DEFAULT_RESOURCE));
    }

    @Test
    void valueAtIsTheFormulaOnItsOwn() {
        assertEquals(0.0, ResourcePool.valueAt(0, 0, 100, MAX, RATE, IDLE));
        assertEquals(50.0, ResourcePool.valueAt(0, 0, 150, MAX, RATE, IDLE));
        assertEquals(100.0, ResourcePool.valueAt(0, 0, 200, MAX, RATE, IDLE));
        assertEquals(100.0, ResourcePool.valueAt(0, 0, 260, MAX, RATE, IDLE));
        assertEquals(30.0, ResourcePool.valueAt(30, 50, 40, MAX, RATE, IDLE), "a clock behind the write reads the write");
        assertEquals(12.5, ResourcePool.valueAt(10, 0, 5, MAX, 0.5, 0), "idle 0 is the old formula: 10 + 5 x 0.5");
    }

    private double readAt(ResourcePool pool, long t) {
        tick.set(t);
        return pool.current(ben, STRENGTH);
    }
}
