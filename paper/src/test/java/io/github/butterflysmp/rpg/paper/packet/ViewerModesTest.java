package io.github.butterflysmp.rpg.paper.packet;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A5 (the seat's brief, 2026-12-07): who is decorated, by what his client was last told. */
class ViewerModesTest {

    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Test
    void aViewerWithNoRecordedModeIsNotDecorated_failClosed() {
        assertFalse(new ViewerModes().decorates(BEN));
        assertFalse(new ViewerModes().decorates(null));
    }

    @Test
    void survivalIsDecorated_creativeIsNot_theLastWordWins() {
        ViewerModes modes = new ViewerModes();
        modes.set(BEN, false);
        assertTrue(modes.decorates(BEN));
        modes.set(BEN, true);
        assertFalse(modes.decorates(BEN));
        modes.set(BEN, false);
        assertTrue(modes.decorates(BEN));
    }

    @Test
    void aDisconnectForgetsHim() {
        ViewerModes modes = new ViewerModes();
        modes.set(BEN, false);
        modes.forget(BEN);
        assertFalse(modes.decorates(BEN));
        modes.forget(BEN);   // twice is nothing
        modes.set(null, false);
        assertFalse(modes.decorates(null));
    }

    /** Many connections writing at once lose no entry: the compare-and-set retries. */
    @Test
    void concurrentWritersLoseNothing() throws InterruptedException {
        ViewerModes modes = new ViewerModes();
        List<UUID> viewers = new ArrayList<>();
        for (int i = 0; i < 64; i++) viewers.add(new UUID(1, i));
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            int from = t * 8;
            Thread th = new Thread(() -> {
                for (int i = from; i < from + 8; i++) modes.set(viewers.get(i), false);
            });
            threads.add(th);
            th.start();
        }
        for (Thread th : threads) th.join();
        for (UUID v : viewers) assertTrue(modes.decorates(v), v.toString());
    }
}
