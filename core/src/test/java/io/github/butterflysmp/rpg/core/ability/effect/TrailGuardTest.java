package io.github.butterflysmp.rpg.core.ability.effect;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trail's once-a-second rule (Update 6, 2026-12-20; the seat's A3 (2)), one guard per cast. */
class TrailGuardTest {

    private static final UUID MOB = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);

    @Test
    void oncePerIntervalPerBody_whateverMarkAsks() {
        TrailGuard guard = new TrailGuard(20);
        assertTrue(guard.claim(MOB, 21), "the first strike");
        assertFalse(guard.claim(MOB, 22), "a second mark a tick later is refused");
        assertFalse(guard.claim(MOB, 40), "19 ticks on: still refused");
        assertTrue(guard.claim(MOB, 41), "20 ticks on: struck again");
        assertTrue(guard.claim(OTHER, 22), "another body is its own");
    }
}
