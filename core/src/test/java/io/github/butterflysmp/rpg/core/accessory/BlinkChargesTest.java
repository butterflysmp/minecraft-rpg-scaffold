package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.accessory.BlinkCharges.Settled;
import io.github.butterflysmp.rpg.core.accessory.BlinkCharges.State;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B2 (the seat, 2026-12-01): the Blink's CHARGES as one pure state machine, tested as a table over ticks. Recharge 1200,
 * Ben's "60s cooldown", the shipped file's recharge_ticks.
 */
class BlinkChargesTest {

    private static final int R = 1200;

    /** Walk {@code max} charges over ticks: at each listed tick a blink is ATTEMPTED; returns what each attempt read. */
    private static List<String> walk(int max, long... attempts) {
        State s = BlinkCharges.fresh(max);
        List<String> out = new ArrayList<>();
        for (long t : attempts) {
            Settled settled = BlinkCharges.settle(s, max, R, t);
            s = settled.state();
            for (long back : settled.returnedAt()) out.add("back@" + back + "=" + "");
            if (s.charges() > 0) {
                s = BlinkCharges.spend(s, max, R, t);
                out.add("blink@" + t + " " + s.charges() + "/" + max + " end=" + s.rechargeEnd());
            } else {
                out.add("held@" + t + " 0/" + max + " end=" + s.rechargeEnd());
            }
        }
        return out;
    }

    @Test
    void b2_levelIII_threeBlinks_aFourthHeld_thenOneChargeBackAt1200_notThree() {
        assertEquals(List.of(
                        "blink@100 2/3 end=1300", "blink@110 1/3 end=1300", "blink@120 0/3 end=1300", "held@130 0/3 end=1300",
                        "held@1299 0/3 end=1300",
                        "back@1300=", "blink@1300 0/3 end=2500",
                        "held@2499 0/3 end=2500", "back@2500=", "blink@2500 0/3 end=3700"),
                walk(3, 100, 110, 120, 130, 1299, 1300, 2499, 2500));
    }

    @Test
    void b2_aRechargeInProgressIsNotRestartedByAFurtherBlink() {
        State s = BlinkCharges.spend(BlinkCharges.fresh(3), 3, R, 100);        // 2/3, end 1300
        s = BlinkCharges.spend(BlinkCharges.settle(s, 3, R, 900).state(), 3, R, 900);   // 1/3, end still 1300
        assertEquals(new State(1, 1300), s);
        Settled at1300 = BlinkCharges.settle(s, 3, R, 1300);
        assertEquals(new State(2, 2500), at1300.state(), "one back, the next starts at once");
        assertEquals(List.of(1300L), at1300.returnedAt());
        Settled at2500 = BlinkCharges.settle(at1300.state(), 3, R, 2500);
        assertEquals(new State(3, BlinkCharges.NONE), at2500.state(), "full: no recharge runs");
        assertEquals(List.of(2500L), at2500.returnedAt());
    }

    @Test
    void b2_aLongAbsence_returnsEachChargeAtItsOwnTick() {
        State empty = new State(0, 1300);
        Settled s = BlinkCharges.settle(empty, 3, R, 10_000);
        assertEquals(new State(3, BlinkCharges.NONE), s.state());
        assertEquals(List.of(1300L, 2500L, 3700L), s.returnedAt(), "one at a time, 1200 apart");
    }

    @Test
    void b2_maxFalls_chargesAreLowered_maxRises_theyRecharge() {
        Settled lowered = BlinkCharges.settle(new State(3, BlinkCharges.NONE), 1, R, 50);
        assertEquals(new State(1, BlinkCharges.NONE), lowered.state(), "a level I tome after a III: lowered to max");
        Settled partly = BlinkCharges.settle(new State(2, 900), 1, R, 50);
        assertEquals(new State(1, BlinkCharges.NONE), partly.state(), "at max now: the recharge is dropped");
        Settled risen = BlinkCharges.settle(new State(1, BlinkCharges.NONE), 3, R, 50);
        assertEquals(new State(1, 1250), risen.state(), "no jump to 3: a recharge starts now");
        assertTrue(risen.returnedAt().isEmpty());
        assertEquals(3, BlinkCharges.fresh(3).charges(), "a state never seen starts full");
    }

    @Test
    void b2_spendingWithNoChargeIsRefused() {
        assertThrows(IllegalStateException.class, () -> BlinkCharges.spend(new State(0, 500), 3, R, 100));
        assertThrows(IllegalArgumentException.class, () -> BlinkCharges.settle(BlinkCharges.fresh(1), 0, R, 1));
        assertThrows(IllegalArgumentException.class, () -> BlinkCharges.settle(BlinkCharges.fresh(1), 1, 0, 1));
    }

    /**
     * B2: AT LEVEL I THIS IS EXACTLY TODAY'S RULE, the old tome's: one blink, then held for 1200 ticks by the engine's one
     * cooldown store. Every tick from the blink to 2600 asked of both, with blinks at the first tick each allows.
     */
    @Test
    void b2_levelI_isTheOldCooldownRule_tickForTick() {
        long[] now = {0};
        CooldownTracker old = new CooldownTracker(() -> now[0]);
        UUID him = UUID.randomUUID();
        State s = BlinkCharges.fresh(1);
        List<Long> oldBlinks = new ArrayList<>();
        List<Long> newBlinks = new ArrayList<>();
        for (long t = 100; t <= 2600; t++) {
            now[0] = t;
            if (old.ticksRemaining(him, "accessory:blink") <= 0) {   // Blinks.held: COOLDOWN while remaining > 0
                old.trigger(him, "accessory:blink", R);
                oldBlinks.add(t);
            }
            s = BlinkCharges.settle(s, 1, R, t).state();
            if (s.charges() > 0) {
                s = BlinkCharges.spend(s, 1, R, t);
                newBlinks.add(t);
            }
        }
        assertEquals(List.of(100L, 1300L, 2500L), oldBlinks, "control: the old rule blinks every 1200");
        assertEquals(oldBlinks, newBlinks);
        assertFalse(newBlinks.isEmpty());
    }
}
