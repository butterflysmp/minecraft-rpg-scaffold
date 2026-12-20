package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * R4 (Ben's regeneration bug, 2026-12-19) and amendment 1's N1 and N2: the six {@code REGEN} lines, word for word, from
 * plain values.
 */
class RegenLinesTest {

    @Test
    void theIdleLine() {
        assertEquals("REGEN idle player=Tester dead=false valid=false health=86.041 mode=survival world=world tick=72000",
                RegenLines.idle("Tester", false, false, 86.0412, "survival", "world", 72000L));
        assertEquals("REGEN idle player=Tester dead=true valid=false health=0.000 mode=creative world=world_nether tick=5",
                RegenLines.idle("Tester", true, false, 0.0, "creative", "world_nether", 5L));
    }

    @Test
    void theResumedLine() {
        assertEquals("REGEN resumed player=Tester idle_steps=7 tick=72140", RegenLines.resumed("Tester", 7, 72140L));
    }

    @Test
    void theUntrackedAndTrackedLines() {
        assertEquals("REGEN untracked player=Tester health=17.250 mode=adventure world=world_the_end tick=900",
                RegenLines.untracked("Tester", 17.25, "adventure", "world_the_end", 900L));
        assertEquals("REGEN tracked player=Tester untracked_steps=4 tick=980", RegenLines.tracked("Tester", 4, 980L));
    }

    @Test
    void theUnpaidAndPaidLines() {
        assertEquals("REGEN unpaid player=Tester tracks=true rate=0.000 current=86.041 max=124.000 saturated=false tick=12",
                RegenLines.unpaid("Tester", true, 0.0, 86.0412, 124.0, false, 12L));
        assertEquals("REGEN unpaid player=Tester tracks=false rate=0.000 current=0.000 max=0.000 saturated=true tick=3",
                RegenLines.unpaid("Tester", false, 0.0, 0.0, 0.0, true, 3L));
        assertEquals("REGEN paid player=Tester unpaid_steps=7 tick=152", RegenLines.paid("Tester", 7, 152L));
    }

    @Test
    void theFullLine() {
        assertEquals("REGEN full player=Tester unpaid_steps=3 tick=440", RegenLines.full("Tester", 3, 440L));
    }
}
