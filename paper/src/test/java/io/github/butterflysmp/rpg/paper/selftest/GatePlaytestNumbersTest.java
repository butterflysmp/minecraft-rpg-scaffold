package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.paper.weapon.MeleeHits;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-playtest's BINDING numbers, EXECUTED on the scenario's OWN waits (parsed from the file, never typed) and on the
 * shipped {@link MeleeHits}: MW1's three attacks fall at the row's ticks 0, 5 and 12; its probes at -1 and 10; and the
 * real window, fed those ticks, lands the first, refuses the second and lands the third, with the push standing for the
 * player the event names on each tick he lands and on no other.
 */
class GatePlaytestNumbersTest {

    /** The row's clock: each step's tick, counted from the first {@code attack} (tick 0) by the file's own waits. */
    static List<long[]> clock() {
        List<String> st = GatePlaytestCommandTest.steps("MW1");
        long t = 0;
        List<long[]> out = new ArrayList<>();   // {step index, tick}
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("WAIT ")) t += Long.parseLong(st.get(i).substring(5).trim());
            out.add(new long[]{i, t});
        }
        long zero = out.get(st.indexOf("ATTACK m1"))[1];
        out.replaceAll(a -> new long[]{a[0], a[1] - zero});
        return out;
    }

    static List<Long> ticksOf(String step) {
        List<String> st = GatePlaytestCommandTest.steps("MW1");
        List<Long> out = new ArrayList<>();
        for (long[] a : clock()) if (st.get((int) a[0]).equals(step)) out.add(a[1]);
        return out;
    }

    @Test
    void mw1_theAttacksAreAtTicks0_5_12_eachAfterItsTurnOneTickBefore() {
        assertEquals(List.of(0L, 5L, 12L), ticksOf("ATTACK m1"));
        assertEquals(List.of(-1L, 4L, 11L), ticksOf("AIM m1"));
    }

    @Test
    void mw1_theXProbesAreBeforeTheFirstAttackAnd10TicksAfterIt() {
        List<Long> at = ticksOf("PROBE_AT m1");
        assertEquals(-1L, at.getFirst(), "the probe before the first attack, in the aim's tick");
        assertEquals(10L, at.get(1), "the probe 10 ticks after it, before the third");
    }

    /** W1, executed on the shipped window: his own claim at 0 refuses his at 5, and his at 12 lands. */
    @Test
    void mw1_theShippedWindowLandsAt0_refusesAt5_landsAt12() {
        long[] now = {1000L};
        MeleeHits hits = new MeleeHits(() -> now[0]);
        UUID ben = UUID.randomUUID();
        UUID m1 = UUID.randomUUID();
        List<Boolean> landed = new ArrayList<>();
        List<Boolean> push = new ArrayList<>();
        for (long t : ticksOf("ATTACK m1")) {
            now[0] = 1000L + t;
            landed.add(hits.claimWindow(ben, m1));
            push.add(hits.pushStands(Optional.of(ben), m1));
        }
        assertEquals(List.of(true, false, true), landed, "exactly two PLAYERHIT lines: at 0 and at 12");
        assertEquals(List.of(true, false, true), push, "the push stands on the ticks he landed, for him");
        assertEquals(10, MeleeHits.WINDOW_TICKS);
    }

    /** W4 does not reach MW1: at 12 vanilla's own window (opened at 0, 20 ticks) is down to 8 of 20, not inside it. */
    @Test
    void mw1_theThirdHitIsOutsideVanillasWindowSoNoFlashIsAdded() {
        long twelve = ticksOf("ATTACK m1").get(2);
        assertFalse(MeleeHits.insideVanillaWindow((int) (20 - twelve), 20));
        assertTrue(MeleeHits.insideVanillaWindow(20 - 5, 20), "control: the refused tick 5 is inside it");
    }
}
