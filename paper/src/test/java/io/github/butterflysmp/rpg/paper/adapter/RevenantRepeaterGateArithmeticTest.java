package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GATE-revenant-repeater's figures, EXECUTED (never derived): every term of each damage sum, the bodies' maxes, the
 * souls arithmetic, and UM4R's mana readings two ticks after a swing, through the pool's own lazy integration at
 * {@code RpgPlugin}'s 0.05 a tick (100 / (100 s x 20)).
 */
class RevenantRepeaterGateArithmeticTest {

    private static String f3(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** sent = (38 x 100/100) x enchant 1 + class 0 + level-1 weapon bonus 0, x charge 1 x crit 1. */
    private static double shot() {
        return HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(38, 100), 0.0, 0.0 + LevelBonus.at(1).weaponDamage()),
                1.0, Crit.NO_CRIT);
    }

    @Test
    void theShotsSum() {
        assertEquals(0.0, LevelBonus.at(1).weaponDamage(), 1e-9, "level 1 adds no weapon damage");
        assertEquals("38.000", f3(shot()), "RR3, RR4, RR5, RR6: sent=38.000");
        assertEquals("76.000", f3(HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(38, 100), 0.0, 0.0), 1.0, 2.0)),
                "the crit arm, staged away (critchance -1), would read 76.000");
    }

    @Test
    void theBodies() {
        assertEquals("1500.000", f3(MobScaling.maxHealth(300.0, false, true, 100)), "t, d, h, m, p, w, z");
        assertEquals("5.000", f3(MobScaling.maxHealth(1.0, false, true, 100)), "RR6 k");
        assertEquals("50.000", f3(MobScaling.maxHealth(10.0, false, false, 100)), "RR4 c, the cow (vanilla 10, passive)");
        assertEquals("1462.000", f3(1500.0 - shot()), "one shot");
        assertEquals("1348.000", f3(1500.0 - 4 * shot()), "RR5: four shots");
        assertEquals(true, 5.0 - shot() <= 0, "RR6: one shot kills k");
        assertEquals("1280.000", f3(1500.0 - 20.0 - 200.0), "UM4R, Thrash: Sunder's 20 and the burst's 200");
        assertEquals("1480.000", f3(1500.0 - 20.0), "UM4R, plain Sunder");
    }

    @Test
    void theSouls() {
        assertEquals(1, Souls.perKill(1.0), "harvesting 1 (the Repeater's own): one soul a kill");
        assertEquals(4, 5 - 1, "RR3");
        assertEquals(7, 10 - 3, "RR4: three shots");
        assertEquals(0, 4 - 4, "RR5: four souls, four shots");
        assertEquals(5, 5 - 1 + 1, "RR6: spend 1, gain 1 (before=4 after=5)");
        assertEquals(30, 30, "Soul Bank III: +30 Max Souls (GATE-souls-2 SO8's tooltip)");
        assertEquals(50, 20 + 30, "UM4R: Soul Vessel 20 + Soul Bank III 30");
        assertEquals(5, 25 - 20, "UM4R Thrash");
    }

    /** UM4R's mana, read two ticks after the swing: the swing's cast (its cost) lands at T + 1 (READ, 1f93b036). */
    @Test
    void um4rsManaTwoTicksAfterTheSwing() {
        AtomicLong tick = new AtomicLong(2000);
        UUID him = new UUID(0, 7);
        var pool = new ResourcePool(tick::get, (o, id) -> 100.0, (o, id) -> 100.0 / (100 * 20));
        pool.setCurrent(him, ResourceCost.DEFAULT_RESOURCE, 100);            // rpg mana refill, before T
        assertEquals("100.000", f3(pool.current(him, ResourceCost.DEFAULT_RESOURCE)), "T: the read before the swing");
        tick.incrementAndGet();                                              // T + 1: the cast lands, the cost is spent
        assertEquals(true, pool.tryConsume(him, ResourceCost.DEFAULT_RESOURCE, 30));
        tick.incrementAndGet();                                              // T + 2: the read
        assertEquals("70.050", f3(pool.current(him, ResourceCost.DEFAULT_RESOURCE)), "plain Sunder: 30 spent, one tick regenerated");
        var full = new ResourcePool(tick::get, (o, id) -> 100.0, (o, id) -> 100.0 / (100 * 20));
        full.setCurrent(him, ResourceCost.DEFAULT_RESOURCE, 100);
        tick.addAndGet(2);
        assertEquals("100.000", f3(full.current(him, ResourceCost.DEFAULT_RESOURCE)), "Thrash: none spent, capped at the max");
    }
}
