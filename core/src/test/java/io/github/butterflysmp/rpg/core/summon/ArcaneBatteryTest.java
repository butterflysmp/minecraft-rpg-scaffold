package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.ManaTransition;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ARCANE BATTERY (the seat's brief of 2026-12-21, A2 and A3; Ben: <i>"Arcane Battery - Mana you gain while at max mana
 * heals your summons for 2/4/6 HP/Mana"</i>, and on the score: "Grows with gear score").
 *
 * <p>Today the mana he gains while at max is the regeneration the pool's ceiling throws away
 * ({@link ResourcePool#valueAt} caps it and keeps nothing). These are the brief's worked cases, each EXECUTED against a
 * real pool driven tick by tick, with the step every {@link SummonEnchants#BATTERY_STEP_TICKS} ticks, as the paper step
 * runs it: {@code heal = discarded in the last step x value x score / 100}.
 */
class ArcaneBatteryTest {

    private static final String MANA = "mana";
    /** RpgPlugin's expression, copied with its own types (as ManaBatteryRefillTest does): 1 mana a second. */
    private static final double MANA_PER_TICK = 100.0 / (100 * 20);
    private static final UUID HIM = new UUID(0, 7);
    private static final double EPS = 1e-9;

    private static ResourcePool pool(AtomicLong tick, double max, double rate) {
        return new ResourcePool(tick::get, (o, r) -> max, (o, r) -> rate);
    }

    /** The heal the step gives one summon, summed over every step from {@code from} (exclusive) to {@code to}. */
    private static double stepped(ResourcePool pool, AtomicLong tick, long from, long to, double value, int score) {
        double total = 0.0;
        for (long t = from + SummonEnchants.BATTERY_STEP_TICKS; t <= to; t += SummonEnchants.BATTERY_STEP_TICKS) {
            tick.set(t);
            total += SummonEnchants.battery(pool.discardedSince(HIM, MANA, t - SummonEnchants.BATTERY_STEP_TICKS),
                    value, score);
        }
        return total;
    }

    @Test
    void a3_atMaxFor100Ticks_healsTheDiscardedRegenTimesValueTimesScore() {
        AtomicLong tick = new AtomicLong(0);
        ResourcePool pool = pool(tick, 100.0, MANA_PER_TICK);   // never spent: an absent entry reads full
        double discarded = pool.discardedSince(HIM, MANA, 0);
        assertEquals(0.0, discarded, 0.0, "no time has passed: nothing discarded");
        // 100 ticks at max at 1 mana a second: 5 mana discarded, healing 2 HP each at level I and score 100.
        assertEquals(10.0, stepped(pool, tick, 0, 100, 2.0, 100), EPS);
        // The same stretch at level III and score 350: 6 x 3.5 = 21 HP per mana.
        AtomicLong fresh = new AtomicLong(0);
        assertEquals(105.0, stepped(pool(fresh, 100.0, MANA_PER_TICK), fresh, 0, 100, 6.0, 350), EPS);
        // One step's figure, on its own: 20 ticks x 0.05 = 1 mana.
        tick.set(120);
        assertEquals(1.0, pool.discardedSince(HIM, MANA, 100), EPS);
    }

    @Test
    void a3_aSpendStopsTheHealUntilHisManaIsBackAtMax() {
        AtomicLong tick = new AtomicLong(0);
        ResourcePool pool = pool(tick, 100.0, MANA_PER_TICK);
        assertEquals(2.0 * 2, stepped(pool, tick, 0, 40, 2.0, 100), EPS, "at max for two steps: 2 mana, 4 HP");
        assertTrue(pool.tryConsume(HIM, MANA, 40.0), "he spends 40 at tick 40");
        // 40 mana back at 0.05 a tick is 800 ticks: back at max at tick 840. Nothing heals before then.
        assertEquals(0.0, stepped(pool, tick, 40, 840, 2.0, 100), 0.0, "below max: no heal");
        // From 840 to 1040: 200 ticks at max, 10 mana discarded, 20 HP.
        assertEquals(20.0, stepped(pool, tick, 840, 1040, 2.0, 100), EPS);
    }

    @Test
    void a3_aSpendInsideAStep_countsOnlyTheMaxAfterTheRefill() {
        AtomicLong tick = new AtomicLong(0);
        ResourcePool pool = pool(tick, 100.0, MANA_PER_TICK);
        tick.set(10);
        assertTrue(pool.tryConsume(HIM, MANA, 0.25), "a quarter of a mana spent at tick 10");
        // 0.25 back takes 5 ticks (tick 15); from 15 to 20 is 5 ticks at max: 0.25 discarded. The 10 ticks at max
        // before the spend are lost to the step's granularity (one step at most).
        tick.set(20);
        assertEquals(0.25, pool.discardedSince(HIM, MANA, 0), EPS);
    }

    @Test
    void a3_aRegenBonus_feedsTheHealAtHisWholeRate() {
        AtomicLong tick = new AtomicLong(0);
        double rate = MANA_PER_TICK + ManaRegen.perTick(1.0);   // RpgPlugin's resolver: base plus his bonus, per tick
        ResourcePool pool = pool(tick, 100.0, rate);
        double expected = 100 * rate * 4.0;                     // 100 ticks at max, level II, score 100
        assertEquals(expected, stepped(pool, tick, 0, 100, 4.0, 100), EPS);
        assertEquals(40.0, expected, EPS, "control: a 1 mana a second bonus doubles the 20 HP level II heals at base");
    }

    @Test
    void a3_aCeilingChangeMidStretch_throughManaTransition() {
        var stats = new CombatantStats();
        stats.register(HIM, 100, true);
        AtomicLong tick = new AtomicLong(0);
        ResourcePool pool = new ResourcePool(tick::get,
                (o, r) -> 100.0 + stats.maxManaBonusValue(o),
                (o, r) -> MANA_PER_TICK + stats.manaRegenBonusValue(o));
        assertEquals(2.0 * 2, stepped(pool, tick, 0, 40, 2.0, 100), EPS, "at max 100 for two steps: 2 mana, 4 HP");
        // He puts on 20 Max Mana at tick 40: the pool is pinned at 100 under the old terms, and his ceiling is now 120.
        assertTrue(ManaTransition.reconcile(stats, pool, HIM, MANA, Map.of("manabank:CHEST", 20.0), Map.of()));
        // 20 mana to the new ceiling at 0.05 a tick: 400 ticks, at max again at tick 440. Nothing heals before then.
        assertEquals(0.0, stepped(pool, tick, 40, 440, 2.0, 100), 0.0, "below the new ceiling: no heal");
        assertEquals(10.0, stepped(pool, tick, 440, 540, 2.0, 100), EPS, "100 ticks at the new max: 5 mana, 10 HP");
        // He takes it off at tick 540: the pin keeps 120 then clamps to 100, and he is at max at once.
        assertTrue(ManaTransition.reconcile(stats, pool, HIM, MANA, Map.of(), Map.of()));
        assertEquals(100.0, pool.current(HIM, MANA), EPS, "control: clamped to the old ceiling");
        assertEquals(2.0, stepped(pool, tick, 540, 560, 2.0, 100), EPS,
                "the 20 mana the clamp took is not mana gained: one step of regen, 1 mana, 2 HP");
    }

    @Test
    void a3_overAnyStretch_theTotalHealedIsTheDiscardedManaTimesValueTimesScore() {
        // The step at a time and one read over the whole stretch agree when he stays at max (an absent entry).
        AtomicLong tick = new AtomicLong(0);
        ResourcePool pool = pool(tick, 100.0, MANA_PER_TICK);
        double stepwise = stepped(pool, tick, 0, 2000, 6.0, 250);
        tick.set(2000);
        double whole = SummonEnchants.battery(pool.discardedSince(HIM, MANA, 0), 6.0, 250);
        assertEquals(whole, stepwise, 1e-6);
        assertEquals(1500.0, whole, 1e-6, "2000 ticks x 0.05 = 100 mana, x 6 x 2.5");
    }

    @Test
    void a2_theScoreIsGearScoreScaledDamagesClamp() {
        // GearScore.scaledDamage clamps: a score under 100 reads as 100.
        assertEquals(2.0, SummonEnchants.battery(1.0, 2.0, 40), EPS);
        assertEquals(2.0, SummonEnchants.battery(1.0, 2.0, 100), EPS);
        assertEquals(5.0, SummonEnchants.battery(1.0, 2.0, 250), EPS);
        // Nothing discarded, or no enchant: no heal.
        assertEquals(0.0, SummonEnchants.battery(0.0, 6.0, 500), 0.0);
        assertEquals(0.0, SummonEnchants.battery(3.0, 0.0, 500), 0.0);
    }

    @Test
    void a2_atCastCarriesTheBattery_andRefusesANegativeOne() {
        SummonEnchants.AtCast at = new SummonEnchants.AtCast(15, 0, 0, 30, 4);
        assertEquals(4.0, at.battery(), 0.0);
        assertEquals(0.0, SummonEnchants.AtCast.NONE.battery(), 0.0);
        assertEquals(0.0, new SummonEnchants.AtCast(15, 0, 0, 30).battery(), 0.0, "no battery before 2026-12-21");
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, 0, 0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, 0, 0, 0, Double.NaN));
    }

    @Test
    void c10_theBatteryLine() {
        UUID owner = new UUID(1, 1);
        UUID body = new UUID(1, 2);
        SummonDefinition wolf = new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23,
                java.util.OptionalDouble.of(1.6), new SummonDefinition.Guard(8, 30, 72, 48, 40, 100,
                java.util.Optional.empty(), java.util.Optional.empty(), java.util.Optional.empty()));
        SummonStore.Summon s = SummonStore.Summon.cast(owner, "bone_whistle", body, wolf, 100, "kinetic",
                new SummonEnchants.AtCast(0, 0, 0, 0, 2));
        assertEquals("SUMMON battery owner=" + owner + " weapon=bone_whistle body=" + body + " at=unknown"
                        + " discarded=1.000 per_mana=2.000 heal=2.000 before=150.000 max=160.000 tick=40 item=-",
                SummonTrace.battery(s, null, 1.0, 2.0, 2.0, 150.0, 160.0, 40));
    }
}
