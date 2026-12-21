package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * *** WHAT SEVEN FIRE ARROWS IN ONE FRAME ACTUALLY ACCRUE. EXECUTED, NOT REASONED. ***
 *
 * <p>The Dragon's Breath delivers SEVEN fire payloads in one frame, and a full magazine at point blank is thirty-five.
 *
 * <h2>SINCE THE BURN POOL (Ben, 2026-12-20): EVERY ARROW ADDS</h2>
 *
 * <p>Each fire hit adds 30% of what it DEALT to the victim's pool, and the pool is paid out over the six seconds after
 * the latest hit. So seven arrows put seven times one arrow's share into the burn, and the burn pays exactly what went in.
 * The rows below drive the real {@code ScorchStatus} through the real clock and read the burns off the sink.
 *
 * <h2>THE FINDING THIS FILE USED TO HOLD, REVERSED</h2>
 *
 * <p>Until 2026-12-20 this file measured the opposite: under the old rule (a tick of {@code min(5% of max, cap)}, the cap
 * HALF of one payload, the stack count with no consumer) a seven-arrow press burned exactly as much as ONE arrow, and a
 * weapon of many small payloads burned weaker than one of a single large one. Its rows
 * ({@code sevenArrowsInOneFrameBurnExactlyAsMuchAsOne}, {@code onePressAgainstAKnellBurnsSixTimesForFourAndAHalf},
 * {@code theSevenArrowPressBurnsLessThanAFlintStaffBolt}, {@code againstAnOrdinaryMobEveryFireWeaponBurnsTheSame},
 * {@code aWholeMagazineRefreshesOneBurnRatherThanStackingFive}, {@code theCapIsHalfOfONEPayloadHoweverManyOfThemLand})
 * were deleted with the rule; the rows below cover the same three questions under the pool.
 *
 * <p>All figures are at gear score 100 (the authored 9 per arrow), and every amount is what the hit DEALT, which is what
 * the pool reads (after armour, crits included).
 */
class SevenArrowScorchTest {

    /** The Dragon's Breath, per arrow, at gear score 100. */
    private static final double BREATH_ARROW = 9.0;

    /** The Flint Staff's bolt. */
    private static final double FLINT_BOLT = 20.0;

    private static final int SIX = BurnPool.ticksFor(Scorch.DEFAULT_DURATION_TICKS, Scorch.PERIOD_TICKS);

    /** Drive {@code applications} hits of {@code dealt} on ONE tick into a fresh victim; return the whole burn. */
    private static FakeScorchSink burnOf(int applications, double dealt, double victimMax) {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, victimMax);
        UUID victim = UUID.randomUUID();
        UUID applier = UUID.randomUUID();
        for (int i = 0; i < applications; i++) {
            scorch.apply(victim, clock, sink, dealt, Scorch.DEFAULT_SHARE, SIX, applier, "fire", 0, HitAccrual.weapon());
        }
        clock.advance(Scorch.DEFAULT_DURATION_TICKS + Scorch.PERIOD_TICKS);
        return sink;
    }

    /** THE HEADLINE: seven arrows burn seven times one arrow, over the same six ticks. */
    @Test
    void sevenArrowsInOneFrameBurnSevenTimesOne() {
        FakeScorchSink one = burnOf(1, BREATH_ARROW, 20.0);
        FakeScorchSink seven = burnOf(7, BREATH_ARROW, 20.0);
        assertEquals(6, one.count());
        assertEquals(6, seven.count(), "the same six ticks: arrows on one tick reset the window to the same six");
        assertEquals(BREATH_ARROW * Scorch.DEFAULT_SHARE, one.totalDealt(), 1e-9);
        assertEquals(7 * one.totalDealt(), seven.totalDealt(), 1e-9);
    }

    /** The press against a Flint Staff bolt: seven arrows of 9 (63 dealt) out-burn one bolt of 20. */
    @Test
    void theSevenArrowPressBurnsMoreThanAFlintStaffBolt() {
        assertEquals(63 * Scorch.DEFAULT_SHARE, burnOf(7, BREATH_ARROW, 100).totalDealt(), 1e-9);
        assertEquals(20 * Scorch.DEFAULT_SHARE, burnOf(1, FLINT_BOLT, 100).totalDealt(), 1e-9);
    }

    /** The victim's max plays no part: a 20-max mob and a 360-max knell burn the same for the same press. */
    @Test
    void theVictimsMaxPlaysNoPart() {
        assertEquals(burnOf(7, BREATH_ARROW, 20.0).totalDealt(), burnOf(7, BREATH_ARROW, 360.0).totalDealt(), 0.0);
    }

    /**
     * A WHOLE MAGAZINE: five presses 32 ticks apart, seven arrows each. Every arrow's share is paid, once: the total burned
     * is 35 x 9 x 0.30, within 1e-9, however the re-hits reset the window.
     */
    @Test
    void aWholeMagazinePaysEveryArrowsShareOnce() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 360.0);
        UUID victim = UUID.randomUUID();
        UUID applier = UUID.randomUUID();
        for (int press = 0; press < 5; press++) {
            for (int arrow = 0; arrow < 7; arrow++) {
                scorch.apply(victim, clock, sink, BREATH_ARROW, Scorch.DEFAULT_SHARE, SIX, applier, "fire", 0,
                        HitAccrual.weapon());
            }
            clock.advance(32);
        }
        clock.advance(Scorch.DEFAULT_DURATION_TICKS + Scorch.PERIOD_TICKS);
        assertEquals(35 * BREATH_ARROW * Scorch.DEFAULT_SHARE, sink.totalDealt(), 1e-9);
    }
}
