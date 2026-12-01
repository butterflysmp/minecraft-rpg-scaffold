package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-blink-tome's predicted figures, EXECUTED (2026-11-26): the row figures the BLINK line carries (the trigger's
 * distance, from=, the box to= must lie in).
 *
 * <p><b>TWO ROWS RETIRED 2026-12-01</b> (the Blink Tome reworked into enchants, the seat's B7): BT1's HELD line and BT2 and
 * BT10's sheet lines executed the behaviour block's tooltip and sheet part, both DELETED with AccessoryBehaviour. Their
 * predictions describe the code at the gate's own head (GATE-blink-tome.md, frozen) and stay true of that head. The new
 * tome's lines are {@code BlinkTomeEnchantsTest.b8_*}.
 */
class BlinkTomeGateArithmeticTest {

    /**
     * BT2: the BLINK line's dist= is the trigger's feet to his, 3.000; from= is the stand + (20, 0, 0); every to= is a
     * block centre on the pad's floor, at least 5 from the trigger and every blocker, within 16 of from=. The enumeration
     * of every choosable to= is BlinkPadLandingTest's; here the three figures the line prints are executed.
     */
    @Test
    void theBlinkLinesFigures() {
        Vec3 from = BlinkPadLandingTest.FROM;
        Vec3 trigger = BlinkPadLandingTest.at(BlinkPadLandingTest.TRIGGER);
        assertEquals(3.0, Math.sqrt(from.distanceSquared(trigger)), 0.0, "dist=3.000");
        Blinks.Search s = Blinks.search(BlinkPadLandingTest.BLINK, from, BlinkPadLandingTest.WORST,
                BlinkPadLandingTest.hostiles(BlinkPadLandingTest.TRIGGER));
        double nearest = Double.MAX_VALUE;
        double farthest = 0;
        for (Blinks.Spot sp : s.safe()) {
            nearest = Math.min(nearest, Math.sqrt(sp.feet().distanceSquared(trigger)));
            farthest = Math.max(farthest, Math.sqrt(sp.feet().distanceSquared(from)));
            assertEquals(0.5, sp.feet().x() - Math.floor(sp.feet().x()), 0.0, "a block centre");
        }
        assertTrue(nearest > 5.0, "every to= is more than 5 from the trigger: " + nearest);
        assertTrue(farthest <= 16.0, "every to= is within 16 of from=: " + farthest);
    }
}
