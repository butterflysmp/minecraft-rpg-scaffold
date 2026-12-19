package io.github.butterflysmp.rpg.core.enchant;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GEAR THAT HOLDS FOUR IN A COLUMN LOSES THE BOTTOM ONE, NO REFUND (Ben, 2026-12-19: "Bottom one, no refund"): the pure
 * cap, over the whole grid the brief names. 1 to 5 slots; 0 to 6 candidates a slot; every active index including NONE;
 * each candidate locked or unlocked. Every combination is a real {@link EnchantState} (a locked candidate cannot be
 * active, so those cells are skipped, as the model refuses them).
 */
class CandidateCapTest {

    private static final int N = EnchantRoll.MAX_CANDIDATES;

    /** One slot of {@code count} candidates, candidate i at level {@code levels[i]}, with {@code active} active. */
    private static EnchantSlot slot(int count, int[] levels, int active) {
        List<EnchantCandidate> c = new ArrayList<>();
        for (int i = 0; i < count; i++) c.add(new EnchantCandidate("e" + i, levels[i]));
        return new EnchantSlot(c, active);
    }

    /**
     * Every slot shape on the grid: counts 0..6, active NONE..count-1, and two level patterns (all unlocked at distinct
     * levels 1,2,3,1,2,3; and alternating locked/unlocked), skipping an active index on a locked candidate.
     */
    private static List<EnchantSlot> everySlotShape() {
        List<EnchantSlot> out = new ArrayList<>();
        int[][] patterns = {{1, 2, 3, 1, 2, 3}, {0, 3, 0, 2, 0, 1}, {2, 0, 1, 0, 3, 0}};
        for (int count = 0; count <= 6; count++) {
            for (int[] levels : patterns) {
                for (int active = EnchantSlot.NONE; active < count; active++) {
                    if (active >= 0 && levels[active] == 0) continue;   // the model refuses a locked active candidate
                    out.add(slot(count, levels, active));
                }
            }
        }
        return out;
    }

    /** The rule for one slot, checked against its input. */
    private static void assertSlotCapped(EnchantSlot in, EnchantSlot out) {
        assertTrue(out.candidates().size() <= N, "never more than " + N + ": " + out);
        assertEquals(Math.min(in.candidates().size(), N), out.candidates().size(), "the first N, no fewer");
        assertEquals(in.candidates().subList(0, out.candidates().size()), out.candidates(),
                "the FIRST ones, in order, levels untouched");
        if (in.activeIndex() < N) {
            assertEquals(in.activeIndex(), out.activeIndex(), "an active candidate that survives stays active");
        } else {
            assertEquals(EnchantSlot.NONE, out.activeIndex(), "an active candidate that is cut leaves NONE active");
        }
    }

    @Test
    void everySlotShapeOnTheGrid_inOneToFiveSlots() {
        List<EnchantSlot> shapes = everySlotShape();
        assertTrue(shapes.size() > 50, "the control: the grid is not empty (" + shapes.size() + ")");
        int checked = 0;
        for (int slots = 1; slots <= 5; slots++) {
            for (int s = 0; s < shapes.size(); s++) {
                // The shape under test at a position that moves with the slot count; the others are other grid shapes,
                // so a cap that touched the wrong slot would show in a neighbour.
                List<EnchantSlot> in = new ArrayList<>();
                for (int k = 0; k < slots; k++) in.add(shapes.get((s + 7 * k) % shapes.size()));
                EnchantState before = new EnchantState(in);
                EnchantState after = CandidateCap.capped(before, N);
                assertEquals(slots, after.slots().size(), "the slot count is untouched");
                for (int k = 0; k < slots; k++) assertSlotCapped(in.get(k), after.slots().get(k));
                boolean within = in.stream().allMatch(x -> x.candidates().size() <= N);
                if (within) assertSame(before, after, "a state within the cap comes back EQUAL (the same value)");
                checked++;
            }
        }
        assertEquals(5 * shapes.size(), checked);
    }

    /** Ben's case: four candidates, the fourth ACTIVE at level 3. Three come back, none active, the first three intact. */
    @Test
    void bensCase_theFourthActiveAtThreeIsDroppedAndNothingIsActive() {
        EnchantSlot four = slot(4, new int[] {1, 2, 0, 3}, 3);
        EnchantState other = new EnchantState(List.of(slot(2, new int[] {1, 1}, 0)));
        EnchantState in = new EnchantState(List.of(four, other.slots().get(0)));
        EnchantState out = CandidateCap.capped(in, 3);
        assertEquals(List.of(new EnchantCandidate("e0", 1), new EnchantCandidate("e1", 2), new EnchantCandidate("e2", 0)),
                out.slots().get(0).candidates());
        assertEquals(EnchantSlot.NONE, out.slots().get(0).activeIndex());
        assertEquals(other.slots().get(0), out.slots().get(1), "the other slot is untouched");
        assertEquals(0, out.activeLevel("e3"), "the dropped enchant takes no effect");
    }

    @Test
    void aSurvivingActiveIndexIsKept() {
        EnchantState in = new EnchantState(List.of(slot(5, new int[] {1, 2, 3, 1, 2}, 1)));
        EnchantState out = CandidateCap.capped(in, 3);
        assertEquals(1, out.slots().get(0).activeIndex());
        assertEquals(2, out.activeLevel("e1"));
    }

    @Test
    void aNegativeCapAndANullStateAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> CandidateCap.capped(EnchantState.empty(), -1));
        assertThrows(IllegalArgumentException.class, () -> CandidateCap.capped(null, 3));
    }

    @Test
    void theEmptyStateComesBackItself() {
        EnchantState empty = EnchantState.empty();
        assertSame(empty, CandidateCap.capped(empty, 3));
    }

    /**
     * U7 (2026-12-19): {@code /rpg enchant candidate} refuses a candidate the cap would cut. A slot is full at the cap and
     * past it; below it, and a slot that does not exist yet (the next one), have room. And a full slot is exactly one
     * whose next {@code addCandidate} the cap would undo.
     */
    @Test
    void aSlotIsFullAtTheCap_andTheCandidateItWouldTakeIsTheOneTheCapCuts() {
        EnchantState s = EnchantState.empty();
        for (int n = 0; n <= 4; n++) {
            assertEquals(n >= 3, CandidateCap.isFull(s, 0, 3), n + " candidates");
            EnchantState added = s.addCandidate(0, "e" + n);
            assertEquals(n >= 3, CandidateCap.capped(added, 3).equals(CandidateCap.capped(s, 3)),
                    n + " candidates: the next add survives the cap exactly when the slot is not full");
            s = added;
        }
        assertEquals(false, CandidateCap.isFull(s, 1, 3), "the next slot, not yet there, has room");
        assertEquals(false, CandidateCap.isFull(s, -1, 3), "no such slot");
        assertThrows(IllegalArgumentException.class, () -> CandidateCap.isFull(null, 0, 3));
    }
}
