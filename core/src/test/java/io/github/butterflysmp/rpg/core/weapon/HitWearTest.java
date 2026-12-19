package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ONE WEAR A HIT (Ben, 2026-12-19: "1 a hit (Recommended)"; the seat's H1), executed: {@link HitWear#decide} over its whole
 * grid, and the {@link HitWear.Window} that feeds it.
 */
class HitWearTest {

    private static final int[] MAXIMA = {596, 988};
    private static final int[] AMOUNTS = {0, 1, 2, 3};

    /**
     * THE WHOLE GRID: ours charged or not; a hit's wear or a block's; amounts 0 to 3; the current damage from 12 below the
     * floor to the floor, on 596 and 988. A charged hit's vanilla wear is ALWAYS cancelled, with no notice (ours told the
     * player when it crossed); every other cell is G2's answer exactly, whatever the other flag says.
     */
    @Test
    void theWholeGrid() {
        List<String> wrong = new ArrayList<>();
        int cells = 0;
        int cancelledCharged = 0;
        int g2NotCancel = 0;
        for (int max : MAXIMA) {
            int floor = max - 1;
            for (int current = floor - 12; current <= floor; current++) {
                for (int amount : AMOUNTS) {
                    for (boolean charged : new boolean[] {false, true}) {
                        for (boolean fromHit : new boolean[] {false, true}) {
                            cells++;
                            ToolWear.Decision got = HitWear.decide(charged, fromHit, current, amount, max);
                            ToolWear.Decision want = charged && fromHit
                                    ? new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false)
                                    : ToolWear.decideWeapon(current, amount, max);
                            if (!want.equals(got)) {
                                wrong.add("max " + max + " current " + current + " amount " + amount + " charged "
                                        + charged + " fromHit " + fromHit + ": " + got + " want " + want);
                            }
                            if (charged && fromHit && got.action() == ToolWear.Action.CANCEL) cancelledCharged++;
                            if (!(charged && fromHit) && got.action() != ToolWear.Action.CANCEL) g2NotCancel++;
                        }
                    }
                }
            }
        }
        assertEquals(2 * 13 * 4 * 4, cells, "CONTROL: every cell was asked");
        assertEquals(List.of(), wrong, wrong.size() + " cell(s)");
        assertEquals(2 * 13 * 4, cancelledCharged, "every charged hit's wear is cancelled");
        assertTrue(g2NotCancel > 0, "CONTROL: the other cells are not all cancels, so the grid can tell the two apart");
    }

    /** Worked cells on 596 (floor 595), each read by hand against G2's floor. */
    @Test
    void workedCells() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false), HitWear.decide(true, true, 100, 1, 596),
                "a charged hit far from the floor: vanilla's point is cancelled; ours already paid");
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, false), HitWear.decide(false, true, 100, 1, 596),
                "an uncharged hit: vanilla's one lands whole");
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, false), HitWear.decide(true, false, 100, 2, 596),
                "a block's two lands whole, though the hit flag is up");
        assertEquals(new ToolWear.Decision(ToolWear.Action.SET, 1, true), HitWear.decide(true, false, 594, 2, 596),
                "a block's two at 594: cut to the floor, and the notice on the crossing");
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false), HitWear.decide(false, true, 595, 1, 596),
                "an uncharged hit at the floor: G2 cancels it");
    }

    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    /** The normal swing: opened by our charge, taken by the hit's wear, in the same tick; nothing is left after. */
    @Test
    void aChargedHitsWearIsTakenOnceAndTheWindowIsGone() {
        long[] tick = {40};
        var window = new HitWear.Window(() -> tick[0]);
        window.open(BEN);
        assertEquals(1, window.openWindows(), "CONTROL: opened");
        assertFalse(window.take(OTHER), "another player's wear is not his hit's");
        assertTrue(window.take(BEN), "the hit's wear, same tick");
        assertFalse(window.take(BEN), "a second wear is never taken for one hit");
        assertEquals(0, window.openWindows());
    }

    /** Every closer the wiring calls: once closed, the next wear is not a charged hit's, and G2 answers it. */
    @Test
    void aClosedWindowIsNeverTakenSoABlocksWearIsG2s() {
        long[] tick = {40};
        var window = new HitWear.Window(() -> tick[0]);
        window.open(BEN);
        window.close(BEN);                                   // a block broken (or the swing's end, a cancel, a new swing)
        boolean charged = window.take(BEN);
        assertFalse(charged);
        assertEquals(ToolWear.decideWeapon(100, 2, 596), HitWear.decide(charged, charged, 100, 2, 596),
                "a block's two, in the same tick as the hit: G2's answer, not cancelled");
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, false), HitWear.decide(charged, charged, 100, 2, 596),
                "CONTROL: G2's answer here is to let it land");
    }

    /** The window never outlives its tick: an entry from an earlier tick is not taken, and leaves at the read. */
    @Test
    void theWindowDoesNotOutliveItsTick() {
        long[] tick = {40};
        var window = new HitWear.Window(() -> tick[0]);
        window.open(BEN);
        tick[0] = 41;
        assertFalse(window.take(BEN), "a wear in the next tick is not this hit's");
        assertEquals(0, window.openWindows(), "and the stale entry went at the read");
        tick[0] = 41;
        window.open(BEN);
        assertTrue(window.take(BEN), "CONTROL: in its own tick it is taken");
    }

    /** A spear's jab through three bodies: each body's charge opens, each body's wear takes. Three hits, three cancels. */
    @Test
    void aSpearsBodiesAreEachTheirOwnHit() {
        long[] tick = {7};
        var window = new HitWear.Window(() -> tick[0]);
        int cancelled = 0;
        for (int body = 0; body < 3; body++) {
            window.open(BEN);
            boolean charged = window.take(BEN);
            if (HitWear.decide(charged, charged, 10 + body, 1, 596).action() == ToolWear.Action.CANCEL) cancelled++;
            window.close(BEN);                               // that body's own exhaustion
        }
        assertEquals(3, cancelled);
    }
}
