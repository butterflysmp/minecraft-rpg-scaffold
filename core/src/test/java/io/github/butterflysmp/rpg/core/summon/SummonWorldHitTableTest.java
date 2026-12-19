package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.combat.DamageWindow;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * BEN'S BUG (2026-12-19, verbatim: "Bug, Summons aren't taking damage to lava. Probably every environmental damage too"):
 * WHAT A WORLD HIT COSTS A SUMMON, AND HOW FAST, through the SHIPPED code, never restated: the price is
 * {@link RerouteDamagePrice#of} on the player's basis (the ridden fall's route, generalised; paper's
 * {@code RpgListeners.onEnvironmentalDamage}: {@code isBarPuppeted(id) || summonWorldHit}), and the cadence is
 * {@link DamageWindow#claim} fed at the rate vanilla raises each cause. No new number and no new formula.
 *
 * <p>The vanilla amounts and raise rates are READ (javap, the 26.3 jar): LAVA 4.0 every tick ({@code Entity.lavaHurt};
 * the 20 Hz stream is {@link DamageWindow}'s own measured account); FIRE_TICK 1.0 when {@code remainingFireTicks % 20 == 0}
 * and not in lava ({@code Entity.baseTick}); HOT_FLOOR 1.0 ({@code MagmaBlock.stepOn}, each tick on it); CONTACT 1.0
 * ({@code CactusBlock.entityInside}, each tick inside); a wolf's DROWNING 2.0 when its air reaches -20, air then reset to 0
 * ({@code LivingEntity.baseTick}; air 300 at the start, one a tick, so the first at tick 320 and then every 20: the start
 * and the decrement are INFERRED from the reads, not executed); a blaze's DROWNING 1.0 every tick while
 * {@code isSensitiveToWater() && isInWaterOrRain()} ({@code LivingEntity.aiStep}'s tail); FREEZE 1.0 every 40 ticks once
 * fully frozen (the blaze's x5 is a vanilla MODIFIER, and the reroute takes {@code getDamage()}, the BASE, so it prices
 * 1.0: INFERRED from the read of {@code handleEntityDamage}); LIGHTNING 5.0, once per bolt ({@code Entity.thunderHit});
 * a fall of {@code n} blocks {@link SummonLeap#fallDamage}.
 *
 * <p>The bodies: the wolf, the blaze and the Eye at {@code health: 160}, the mini golem at {@code 320}, each x GS / 100
 * at GS 100. On the player's basis the vanilla attribute is not read, so the wolf's row is also the blaze's and the Eye's.
 * Defense 0 and no Soul Bond: both apply after the price. CORRECTED 2026-12-19 (amendment 1): this cited the spawn's
 * {@code bootstrapIfAbsent(id, health, 0.0, false)}, whose 0.0 is the BASE ATTACK, not Defense. Defense is 0 because a
 * mob's state is never reconciled ({@code CombatantStats.defenseValue}: "MOBS ARE NEVER RECONCILED, so every mob in the
 * game resolves to 0"), and a summon is a mob there (READ).
 */
class SummonWorldHitTableTest {

    private static final double WOLF = GearScore.scaledDamage(160, 100);    // also the blaze's and the Eye's
    private static final double GOLEM = GearScore.scaledDamage(320, 100);
    private static final double WOLF_ATTRIBUTE = 8.0;     // READ, an untamed wolf's MAX_HEALTH (RiddenFallPriceTest)
    private static final double GOLEM_ATTRIBUTE = 100.0;  // READ, IronGolem.createAttributes; not read by this basis

    /** The summon's price of one vanilla amount: the reroute's one call, on the player's basis. */
    private static double price(double vanilla, double max, double attribute) {
        return RerouteDamagePrice.of(vanilla, Optional.empty(), false, max, attribute, true);
    }

    /** One row's run: the first landed price, landed hits per second over the stream's first ten seconds (0 for a single event), and the
     * ticks from the first event to its death (-1: it lives). A {@code record} is a small fixed-value class whose fields are
     * its constructor's parameters. */
    record Run(double perHit, double hitsPerSecond, long deathTick) {}

    /**
     * Feeds {@code amount} at vanilla's raise rate (first event at {@code first}, then every {@code period} ticks, or once
     * when {@code period} is 0) through the real {@link DamageWindow}, prices each landed share, and subtracts it from
     * {@code max} until it dies or {@code horizon} ticks pass.
     */
    private static Run run(double amount, long first, long period, double max, double attribute, long horizon) {
        long[] now = {0};
        DamageWindow window = new DamageWindow(() -> now[0]);
        UUID body = UUID.randomUUID();
        double hp = max;
        double perHit = 0;
        int landedInTenSeconds = 0;
        long death = -1;
        for (long t = 0; t <= horizon; t++) {
            now[0] = t;
            boolean raised = t == first || (period > 0 && t > first && (t - first) % period == 0);
            if (!raised) continue;
            double dealt = window.claim(body, amount, false);
            if (dealt <= 0) continue;
            double priced = price(dealt, max, attribute);
            if (perHit == 0) perHit = priced;
            if (t < first + 200) landedInTenSeconds++;   // the first ten seconds of the stream
            hp -= priced;
            if (hp <= 0 && death < 0) death = t - first;
        }
        return new Run(perHit, period == 0 ? 0 : landedInTenSeconds / 10.0, death);
    }

    private static String line(String row, Run r) {
        return String.format(Locale.ROOT, "%-26s perHit=%.4f hits/s=%.1f killsInTicks=%d", row, r.perHit(),
                r.hitsPerSecond(), r.deathTick());
    }

    /**
     * THE TABLE, EXECUTED 2026-12-19 and pinned from its own printed run (the figures were read off this test's output,
     * never predicted). Columns: vanilla amount, first event tick, raise period (0: once); then, for the wolf at 160 and
     * the golem at 320, one landed hit, landed hits a second, and ticks from the first event to its death (-1: it lives).
     * The same share of a player's bar: lava kills either in 40 ticks, as it kills a player of any max.
     */
    @Test
    void theTable() {
        long h = 2400;
        String[] names = {"LAVA", "FIRE_TICK", "HOT_FLOOR", "DROWNING wolf (air)", "DROWNING blaze (rain/water)",
                "CONTACT cactus", "FREEZE", "LIGHTNING", "FALL 5 unridden", "FALL 10 unridden"};
        double[][] rows = {
                // amount, first, period, wolf perHit, golem perHit, hits/s, killsInTicks (both bodies)
                {4.0, 0, 1, 32, 64, 2.0, 40},
                {1.0, 0, 20, 8, 16, 1.0, 380},
                {1.0, 0, 1, 8, 16, 2.0, 190},
                {2.0, 320, 20, 16, 32, 1.0, 180},     // the first at tick 320 of the dive: 25 s under water to die
                {1.0, 0, 1, 8, 16, 2.0, 190},
                {1.0, 0, 1, 8, 16, 2.0, 190},
                {1.0, 0, 40, 8, 16, 0.5, 760},
                {5.0, 0, 0, 40, 80, 0.0, -1},
                {SummonLeap.fallDamage(5), 0, 0, 16, 32, 0.0, -1},
                {SummonLeap.fallDamage(10), 0, 0, 56, 112, 0.0, -1},
        };
        for (int i = 0; i < rows.length; i++) {
            double[] r = rows[i];
            Run wolf = run(r[0], (long) r[1], (long) r[2], WOLF, WOLF_ATTRIBUTE, h);
            Run golem = run(r[0], (long) r[1], (long) r[2], GOLEM, GOLEM_ATTRIBUTE, h);
            System.out.println("SW wolf  " + line(names[i], wolf));
            System.out.println("SW golem " + line(names[i], golem));
            assertEquals(r[3], wolf.perHit(), 1e-9, names[i] + ": the wolf's hit");
            assertEquals(r[4], golem.perHit(), 1e-9, names[i] + ": the golem's hit");
            assertEquals(r[5], wolf.hitsPerSecond(), 1e-9, names[i] + ": the wolf's hits a second");
            assertEquals(r[5], golem.hitsPerSecond(), 1e-9, names[i] + ": the golem's hits a second");
            assertEquals((long) r[6], wolf.deathTick(), names[i] + ": the wolf's death tick");
            assertEquals((long) r[6], golem.deathTick(), names[i] + ": the golem's death tick");
        }
        assertEquals(160.0, WOLF);
        assertEquals(320.0, GOLEM);
    }

    /**
     * A. THE CADENCE: no cause lands every tick. Lava raised 20 times a second, and a cactus's contact raised up to eight
     * times in ONE tick (the golem's eight lava events, {@link DamageWindow}'s account), still land twice a second.
     */
    @Test
    void nothingLandsEveryTick() {
        long[] now = {0};
        DamageWindow window = new DamageWindow(() -> now[0]);
        UUID body = UUID.randomUUID();
        int landed = 0;
        for (long t = 0; t < 200; t++) {
            now[0] = t;
            for (int contact = 0; contact < 8; contact++) {
                if (window.claim(body, 4.0, false) > 0) landed++;
            }
        }
        assertEquals(20, landed, "ten seconds of eight lava events a tick: twenty landed, two a second");
    }

    /**
     * F. THE WOLF'S OWN LEAP AND HIS RIDDEN JUMP ON FLAT GROUND STILL COST NOTHING: both launch at 0.5 (the file's
     * {@code launch_up}), apex 1.709 (#597's table), and an unridden landing is now priced exactly as a ridden one.
     */
    @Test
    void aFlatLeapStillCostsNothing_riddenOrNot() {
        double apex = SummonLeap.apex(0.5, SummonLeap.VANILLA_GRAVITY);
        assertEquals(1.709, apex, 5e-4, "the apex");
        assertEquals(0, SummonLeap.fallDamage(apex), "vanilla prices it 0, so it raises no FALL");
        assertEquals(0.0, price(SummonLeap.fallDamage(apex), WOLF, WOLF_ATTRIBUTE), "and our price of 0 is 0");
        assertEquals(8.0, price(SummonLeap.fallDamage(4), WOLF, WOLF_ATTRIBUTE), 1e-9,
                "CONTROL: 4 blocks is the first price, 8, as the ridden fall's (RiddenFallPriceTest)");
    }
}
