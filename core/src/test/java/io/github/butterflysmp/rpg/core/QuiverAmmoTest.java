package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.weapon.Quiver;
import io.github.butterflysmp.rpg.core.weapon.QuiverState;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * WHAT A RELOAD LOADS, and when one begins. The CORE half.
 *
 * <p>RESTATED 2026-12-23 (u8/f-free-reload; Ben: "Crossbows do not need arrows in the inventory. They still reload with
 * left-click."). It was Slice E's file, arrows load quivers: what a reload cost, and where the no-ammo refusal sat in the
 * verdict ladder. A reload costs nothing now, so the verdict takes no count of what he carries.
 *
 * <p>The numbers are chosen so no two collide: the Boltor's <b>8</b>, a load of <b>7</b>, a top-up of <b>5</b> onto <b>3</b>.
 * Each test names the mutation it forces red.
 */
class QuiverAmmoTest {

    /** The Boltor. */
    private static final int CAPACITY = 8;
    /** Far enough in the past that nothing is mid-reload. */
    private static final long NOW = 1_000L;

    private static QuiverState idle(int loaded) {
        return QuiverState.from(OptionalInt.of(loaded), OptionalInt.of(CAPACITY), CAPACITY,
                OptionalLong.empty(), OptionalLong.empty());
    }

    // --- What a reload ASKS FOR-----------------------------------------------------------------------

    @Test
    void roundsNeededIsTheGapAndNeverNegative() {
        assertEquals(8, Quiver.roundsNeeded(0, CAPACITY), "an empty 8-round magazine asks for 8 rounds");
        assertEquals(1, Quiver.roundsNeeded(7, CAPACITY), "7/8 asks for exactly 1, not 8");
        assertEquals(0, Quiver.roundsNeeded(8, CAPACITY), "a full magazine asks for nothing");
        assertEquals(0, Quiver.roundsNeeded(11, CAPACITY),
                "OVER-full asks for NOTHING, never a negative: it is stamped on the item as the pending count");
        // Mutation: drop the Math.max(0, ...) -> the over-full row returns -3 -> reddens.
    }

    // --- What a reload YIELDS -----------------------------------------------------------------------

    @Test
    void aReloadStampedBeforeThisPieceFinishesWithTheCountItWasStampedWith() {
        // An item already mid-reload when the free reload landed (2026-12-23) may carry a PARTIAL count, paid for in arrows:
        // 7 into an empty 8-round Boltor loads 7. No item he holds is rewritten, so this must stay true.
        assertEquals(7, Quiver.reload(0, 7, CAPACITY), "7 rounds stamped, 8 of room -> 7, not 8");
        // Mutation: reload() ignoring `rounds` and returning capacity -> 8 here -> reddens.
    }

    @Test
    void aTopUpAddsToWhatWasAlreadyThereAndCLAMPS() {
        assertEquals(8, Quiver.reload(3, 5, CAPACITY), "3 + 5 = 8, exactly full");
        assertEquals(8, Quiver.reload(3, 7, CAPACITY),
                "3 + 7 = 10, CLAMPED to 8 -- the clamp is Quiver's and lives in one place");
        assertEquals(5, Quiver.reload(3, 2, CAPACITY), "3 + 2, still short");
        // Mutation: return `rounds` instead of loaded + rounds -> the first row yields 5 -> reddens,
        // and that mutation is the "a reload replaces the magazine" reading of ruling 5.
    }

    @Test
    void aFullReloadIsNotASpecialCaseItIsRoundsEqualsCapacityFromEmpty() {
        // What the MINT path passes, and the reason no second method survives for "full".
        assertEquals(CAPACITY, Quiver.reload(0, CAPACITY, CAPACITY));
        // Mutation: add a reload(capacity) overload back -> this row still passes, which is WHY the
        // overload was refused rather than tested against. The guard is the compile error, not a row.
    }

    // --- WHEN one begins, and that it fills -----------------------------------------------------------

    /**
     * F1 (Ben, 2026-12-23: "Crossbows do not need arrows in the inventory. They still reload with left-click."): A MAGAZINE
     * WITH ROOM ALWAYS BEGINS, and the rounds it asks for fill it exactly. Every capacity to 25, every count below it.
     *
     * <p>REPLACES three rows of the paying reload: roomButNoArrowsIsNO_AMMOAndNeverALREADY_FULL,
     * aFULLMagazineWithNoArrowsIsSTILLAlreadyFull and oneArrowIsEnoughToBEGIN.
     */
    @Test
    void aMagazineWithRoomAlwaysBeginsAndIsFilledExactly() {
        int read = 0;
        for (int capacity = 1; capacity <= 25; capacity++) {
            for (int loaded = 0; loaded < capacity; loaded++) {
                QuiverState state = QuiverState.loaded(loaded, capacity);
                String at = loaded + "/" + capacity;
                assertEquals(QuiverState.Reload.BEGIN, state.reloadVerdict(NOW), at);
                assertEquals(capacity - loaded, state.roundsNeeded(), "asks for the whole gap at " + at);
                assertEquals(capacity, Quiver.reload(loaded, state.roundsNeeded(), capacity), "and is full after, from " + at);
                read++;
            }
            assertEquals(QuiverState.Reload.ALREADY_FULL, QuiverState.loaded(capacity, capacity).reloadVerdict(NOW),
                    "full is full at " + capacity);
        }
        assertEquals(325, read, "1 + 2 + ... + 25 counts were read");
        // Mutation: roundsNeeded() answering one fewer than the gap -> the second assertion reddens.
    }

    /** There is no refusal for want of anything he carries: the verdicts, named whole. */
    @Test
    void noVerdictIsAboutWhatHeCarries() {
        assertEquals(java.util.List.of("BEGIN", "ALREADY_RELOADING", "RELOAD_MATURED", "ALREADY_FULL", "UNSTAMPED"),
                java.util.Arrays.stream(QuiverState.Reload.values()).map(Enum::name).toList());
    }

    @Test
    void anUnstampedQuiverIsStillUNSTAMPED() {
        // The ladder's first rung: an item with no count is a DEFECT to repair on the firing path, not a reload question.
        QuiverState unstamped = QuiverState.from(OptionalInt.empty(), OptionalInt.of(CAPACITY),
                CAPACITY, OptionalLong.empty(), OptionalLong.empty());
        assertEquals(QuiverState.Reload.UNSTAMPED, unstamped.reloadVerdict(NOW));
    }

    @Test
    void aSECONDPressDuringAReloadChangesNothing() {
        QuiverState running = QuiverState.from(OptionalInt.of(2), OptionalInt.of(CAPACITY), CAPACITY,
                OptionalLong.of(NOW), OptionalLong.of(NOW + 60));
        assertEquals(QuiverState.Reload.ALREADY_RELOADING, running.reloadVerdict(NOW + 10));
    }
}
