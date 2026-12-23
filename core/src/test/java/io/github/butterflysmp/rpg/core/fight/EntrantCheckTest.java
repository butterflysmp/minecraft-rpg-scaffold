package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The END world's start, its refusal of the entrant (the seat's Eye brief, amendment 3, Q1 and Q8, 2026-12-21). The three
 * terms {@code finishEndStart} already had keep their order (offline, an arena running, a fight world); dead follows
 * offline, and the Rift's holder question comes last.
 */
class EntrantCheckTest {

    @Test
    void aLivingEntrantWithNothingInTheWayStarts() {
        assertEquals(Optional.empty(), EntrantCheck.refusedAtStart(true, false, false, false, true));
    }

    @Test
    void eachReasonAlone() {
        assertEquals(Optional.of("offline"), EntrantCheck.refusedAtStart(false, false, false, false, true));
        assertEquals(Optional.of("dead"), EntrantCheck.refusedAtStart(true, true, false, false, true));
        assertEquals(Optional.of("arena-running"), EntrantCheck.refusedAtStart(true, false, true, false, true));
        assertEquals(Optional.of("in-fight-world"), EntrantCheck.refusedAtStart(true, false, false, true, true));
        assertEquals(Optional.of("holder-lost"), EntrantCheck.refusedAtStart(true, false, false, false, false));
    }

    /** The order: the existing three keep theirs, dead is read right after offline, the holder last. */
    @Test
    void theOrder() {
        assertEquals(Optional.of("offline"), EntrantCheck.refusedAtStart(false, true, true, true, false));
        assertEquals(Optional.of("dead"), EntrantCheck.refusedAtStart(true, true, true, true, false));
        assertEquals(Optional.of("arena-running"), EntrantCheck.refusedAtStart(true, false, true, true, false));
        assertEquals(Optional.of("in-fight-world"), EntrantCheck.refusedAtStart(true, false, false, true, false));
    }
}
