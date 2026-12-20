package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** R4 (Ben's regeneration bug, 2026-12-19): the two {@code REGEN} lines, word for word, from plain values. */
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
}
