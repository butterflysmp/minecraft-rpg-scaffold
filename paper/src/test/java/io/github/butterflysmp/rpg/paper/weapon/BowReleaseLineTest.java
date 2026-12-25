package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * N6 (2026-12-05): the release's trace line, whole, at the cases the gate reads. Each decision is {@code DrawRelease}'s
 * own (executed here), so the line's numbers are the engine's, never retyped.
 */
class BowReleaseLineTest {

    @Test
    void theLineAtTheGatesCases() {
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=20 draw=20 result=shot force=1.000 arrows=1",
                PlumeDraw.releaseLine("Ben", "bow", 20, 1.0, 20, DrawRelease.decide(20, 20, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=10 draw=20 result=shot force=0.417 arrows=1",
                PlumeDraw.releaseLine("Ben", "bow", 10, 1.0, 20, DrawRelease.decide(10, 20, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=2 draw=20 result=below_threshold force=0.070 arrows=0",
                PlumeDraw.releaseLine("Ben", "bow", 2, 1.0, 20, DrawRelease.decide(2, 20, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=short_bow ticks=12 draw=12 result=shot force=1.000 arrows=1",
                PlumeDraw.releaseLine("Ben", "short_bow", 12, 1.0, 12, DrawRelease.decide(12, 12, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=short_bow ticks=6 draw=12 result=shot force=0.417 arrows=1",
                PlumeDraw.releaseLine("Ben", "short_bow", 6, 1.0, 12, DrawRelease.decide(6, 12, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=dragons_plume ticks=52 draw=20 result=shot force=1.000 arrows=5",
                PlumeDraw.releaseLine("Ben", "dragons_plume", 52, 1.0, 20, DrawRelease.decide(52, 20, 25, true)));
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=20 draw=20 result=no_rounds force=1.000 arrows=0",
                PlumeDraw.releaseLine("Ben", "bow", 20, 1.0, 20, DrawRelease.decide(20, 20, 0, false)));
        // GUNSLINGER (u8/l-gunslinger, 2026-12-24): the ticks he held, and the rate they were counted at. Every line above is as it was.
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=14 draw=20 result=shot force=1.000 arrows=1 rate=1.500",
                PlumeDraw.releaseLine("Ben", "bow", 14, 1.5, 20, DrawRelease.decide(21.0, 20, 8, false)));
        assertEquals("BOWRELEASE player=Ben weapon=bow ticks=1 draw=20 result=below_threshold force=0.052 arrows=0 rate=1.500",
                PlumeDraw.releaseLine("Ben", "bow", 1, 1.5, 20, DrawRelease.decide(1.5, 20, 8, false)));
    }
}
