package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 6, piece three (2026-12-20): Purify ENDS Rooted, Freeze and Soaked through {@code end(id)}, and the speed
 * modifier is released at the task's next tick, on the body's own thread, the way an expiry releases it. Driven through
 * the same fakes the status tests use ({@link FakeTickTarget}, {@link FakeSpeedAttribute}).
 */
class PurifyEndsStatusTest {

    private static final double EPS = 1e-9;

    @Test
    void endingAnImmobilizeReleasesItsModifierAtTheNextTick() {
        var rooted = new ImmobilizeStatus();
        var target = new FakeTickTarget();
        var speed = new FakeSpeedAttribute(target);
        UUID id = UUID.randomUUID();
        rooted.apply(id, target, speed, 200, () -> {});
        target.advance(10);
        assertEquals(0.0, speed.speedFactor(), EPS, "held");

        assertTrue(rooted.end(id), "it was running");
        target.advance(1);
        assertEquals(0, speed.modifierCount(), "released at the next tick, 189 ticks early");
        assertFalse(rooted.isImmobilized(id));
        assertFalse(rooted.end(id), "nothing left to end");
    }

    @Test
    void endingASoakReleasesItsModifierAtTheNextTick() {
        var soaked = new SoakedStatus();
        var target = new FakeTickTarget();
        var speed = new FakeSpeedAttribute(target);
        UUID id = UUID.randomUUID();
        soaked.apply(id, target, speed, 200);
        soaked.apply(id, target, speed, 200);
        assertEquals(0.81, speed.speedFactor(), EPS);

        assertTrue(soaked.end(id));
        target.advance(1);
        assertEquals(0, speed.modifierCount());
        assertFalse(soaked.isSoaked(id));
    }

    @Test
    void endingNothingIsFalseAndTouchesNothing() {
        assertFalse(new ImmobilizeStatus().end(UUID.randomUUID()));
        assertFalse(new SoakedStatus().end(UUID.randomUUID()));
    }
}
