package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE QUIVER IN THE NEXUS SLOT, decided (the seat's rulings 1 and 2 of 2026-11-22). Since S9 (2026-12-06, Ben: "2. Yes")
 * the Nexus is always on, so no row here has a star condition: the star-off arm, its {@code None} answer and the off
 * warning are gone with the setting.
 */
class QuiverMirrorTest {

    @Test
    void aHeldQuiverShowsItsRoundsAsArrows() {
        assertEquals(new QuiverMirror.Shown.Arrows(8), QuiverMirror.decide(OptionalInt.of(8)), "a Boltor at 8");
        assertEquals(new QuiverMirror.Shown.Arrows(7), QuiverMirror.decide(OptionalInt.of(7)), "after one shot");
        assertEquals(new QuiverMirror.Shown.Arrows(1), QuiverMirror.decide(OptionalInt.of(1)), "the last round");
    }

    /** Ruling 2: zero rounds is the star, never a stack of zero; and anything held without a quiver is the star. */
    @Test
    void zeroRoundsAndNoQuiverShowTheStar() {
        assertEquals(new QuiverMirror.Shown.Star(), QuiverMirror.decide(OptionalInt.of(0)));
        assertEquals(new QuiverMirror.Shown.Star(), QuiverMirror.decide(OptionalInt.empty()), "a sword");
        assertEquals(new QuiverMirror.Shown.Star(), QuiverMirror.decide(null), "nothing in hand");
    }

    /** Ruling 2: more rounds than a stack can show shows the limit (99); the weapon's own count is not touched here. */
    @Test
    void moreRoundsThanAStackShowsTheLimit() {
        assertEquals(new QuiverMirror.Shown.Arrows(99), QuiverMirror.decide(OptionalInt.of(99)));
        assertEquals(new QuiverMirror.Shown.Arrows(99), QuiverMirror.decide(OptionalInt.of(150)));
        assertEquals(99, QuiverMirror.MAX_SHOWN, "READ: an item's max stack size is 1 to 99 in the pinned jar");
    }

    /**
     * F3, STATED WITHOUT A STAR CONDITION (S9): a bow with a round can always start its draw. Vanilla's bow refuses to
     * start a draw when it finds no arrow on him (the account's R3); the mirror is that arrow. So for EVERY loaded count
     * the slot shows arrows, and there is no argument left that could make it show nothing.
     */
    @Test
    void f3_aBowWithARoundAlwaysHasAnArrowToDrawFrom() {
        for (int rounds = 1; rounds <= 200; rounds++) {
            QuiverMirror.Shown shown = QuiverMirror.decide(OptionalInt.of(rounds));
            assertTrue(shown instanceof QuiverMirror.Shown.Arrows arrows && arrows.count() >= 1,
                    rounds + " rounds showed " + shown);
        }
    }

    /**
     * S10: THE MIRROR NEVER SHOWS A BOW THAT IS NOT HELD. A slot change redraws when the item that left OR the item that
     * arrived carries a stamped count. RR3's shape (GATE-ranger-rework READ (b)): a different bow put into the slot
     * already selected, with no held-slot change.
     */
    @Test
    void s10_aSlotChangeRedrawsWhenEitherSideCarriesRounds() {
        assertTrue(QuiverMirror.redrawsOnSlotChange(true, true), "RR3's shape: one bow replaced by another");
        assertTrue(QuiverMirror.redrawsOnSlotChange(true, false), "a bow taken out of the slot");
        assertTrue(QuiverMirror.redrawsOnSlotChange(false, true), "a bow put into the slot");
        assertFalse(QuiverMirror.redrawsOnSlotChange(false, false), "two items with no rounds: nothing to redraw");
        // And what the redraw then draws, for RR3's shape: the NEW bow's 3, not the old bow's 8.
        assertEquals(new QuiverMirror.Shown.Arrows(3), QuiverMirror.decide(OptionalInt.of(3)));
    }
}
