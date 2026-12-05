package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SWELL INDEX WAS READ FOR 26.3 (the seat's S3, 2026-12-04). The self-check's one comparison: the running server's
 * PacketEvents name must be one the index was read for. 26.3's name is {@code V_26_3} (READ, PacketEvents 2.14.0's
 * {@code ServerVersion}: {@code V_26_3}, protocol 777), and the index re-read on the 26.3 server is still 16.
 * A 26.1 or 26.2 server is not what it was read for: the self-check warns there.
 */
class PhageReadForTest {

    @Test
    void theIndexWasReadFor26Point3() {
        assertEquals("V_26_3", PhageFuser.READ_FOR);
        assertEquals(16, PhageFuser.SWELL_DIR_INDEX);
    }

    @Test
    void the26Point3ServerIsWhatItWasReadFor() {
        assertTrue(PhageFuser.readFor("V_26_3"));
    }

    @Test
    void noOtherServerIs() {
        for (String other : new String[] {"V_26_1", "V_26_1_2", "V_26_2", "V_1_21_11"}) {
            assertFalse(PhageFuser.readFor(other), other);
        }
    }
}
