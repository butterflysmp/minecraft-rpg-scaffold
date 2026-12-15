package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A7: the per-player state, opened and closed through one door; the fraction is the one bound from melee.yml. */
class DamageReductionsTest {

    private final UUID ben = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void nothingIsLiveUntilTheDoorOpensIt() {
        DamageReductions r = new DamageReductions();
        r.bindUltimate(OptionalDouble.of(0.5));
        assertEquals(OptionalDouble.empty(), r.live(ben));
    }

    @Test
    void theDoorOpensTheBoundFractionForOnePlayer_andCloses() {
        DamageReductions r = new DamageReductions();
        r.bindUltimate(OptionalDouble.of(0.5));
        assertTrue(r.openUltimate(ben));
        assertEquals(OptionalDouble.of(0.5), r.live(ben));
        assertEquals(OptionalDouble.empty(), r.live(other), "his, not everyone's");
        r.close(ben);
        assertEquals(OptionalDouble.empty(), r.live(ben));
        r.close(other);   // closing what was never open is a no-op
    }

    /** With no fraction bound (melee.yml lacked the key, or was refused), the door opens nothing, and says so. */
    @Test
    void anUnboundDoorOpensNothing() {
        DamageReductions r = new DamageReductions();
        assertFalse(r.openUltimate(ben));
        assertEquals(OptionalDouble.empty(), r.live(ben));
    }

    @Test
    void aBoundFractionOutsideZeroToOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new DamageReductions().bindUltimate(OptionalDouble.of(1.5)));
    }
}
