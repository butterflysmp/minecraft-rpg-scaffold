package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3 (the seat's brief W3, 2026-12-18, B1): {@code first_slow_close} fires once, on the FIRST change into
 * SLOW_CLOSE only; {@code fight_start} fires once, at the start, and never on a phase. A fight with waves off builds no
 * rule (FightWavesWiringSourceTest pins that).
 */
class WaveStartRuleTest {

    @Test
    void firstSlowCloseFiresOnTheFirstSlowCloseOnly() {
        WaveStartRule r = new WaveStartRule(false);
        assertEquals("first_slow_close", r.name());
        assertFalse(r.fightStarted(), "not at the start");
        assertFalse(r.phaseChanged(MageCycle.Phase.FAST_CLOSE));
        assertFalse(r.fired());
        assertTrue(r.phaseChanged(MageCycle.Phase.SLOW_CLOSE), "the first slow close");
        assertTrue(r.fired());
        for (MageCycle.Phase p : new MageCycle.Phase[] {MageCycle.Phase.RETURNING, MageCycle.Phase.IDLE,
                MageCycle.Phase.FAST_CLOSE, MageCycle.Phase.SLOW_CLOSE, MageCycle.Phase.SLOW_CLOSE}) {
            assertFalse(r.phaseChanged(p), "never again: " + p);
        }
    }

    @Test
    void firstSlowCloseIgnoresEveryOtherPhase() {
        WaveStartRule r = new WaveStartRule(false);
        for (MageCycle.Phase p : MageCycle.Phase.values()) {
            if (p == MageCycle.Phase.SLOW_CLOSE) continue;
            assertFalse(r.phaseChanged(p), p.toString());
        }
        assertFalse(r.fired());
    }

    @Test
    void fightStartFiresOnceAtTheStartAndNeverOnAPhase() {
        WaveStartRule r = new WaveStartRule(true);
        assertEquals("fight_start", r.name());
        assertFalse(r.phaseChanged(MageCycle.Phase.SLOW_CLOSE), "a phase never starts fight_start's waves");
        assertTrue(r.fightStarted());
        assertFalse(r.fightStarted(), "once");
        assertFalse(r.phaseChanged(MageCycle.Phase.SLOW_CLOSE));
    }
}
