package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K2 (the seat, 2026-11-29): END-OF-ROW DROP CLEANUP. Loot from a tagged kill outlived its row and its run (READ on the
 * boot of {@code 1f93b036}: {@code ITEMS cleared=1 pad [rotten_flesh x1]}, the souls-2 run's). The ROW-START CLEAN now
 * removes every dropped item and every experience orb INSIDE THE PAD'S REGION, bounded in code
 * ({@link SelfTestStaging#rowDrop}, which asks {@link SelfTestPadShape#inRegion}), never by a vanilla selector. Our own
 * marker bodies and fused chunks are not drops. An item outside the region is untouched.
 */
class RowStartDropClearTest {

    /** A stand at world (100, 200, -4): the floor at Y 200, his feet at 201. */
    private static final SelfTestPadShape.Stand PAD = new SelfTestPadShape.Stand(100, 200, -4);

    private static boolean item(double x, double y, double z) {
        return SelfTestStaging.rowDrop(PAD, true, false, false, false, x, y, z);
    }

    private static boolean orb(double x, double y, double z) {
        return SelfTestStaging.rowDrop(PAD, false, true, false, false, x, y, z);
    }

    @Test
    void anItemAndAnOrbOnThePad_areRemoved() {
        assertTrue(item(105.5, 201.0, -3.5), "an item on the floor beside him");
        assertTrue(orb(110.5, 201.2, -0.5), "an orb on the floor");
        assertTrue(item(100.0 + 46.5, 201.0, -4.0 + 14.5), "the region's far corner (dx 46, dz 14: the rim's ring)");
    }

    @Test
    void anItemOrAnOrbOutsideTheRegion_isUntouched() {
        assertFalse(item(100.0 + 47.5, 201.0, -3.5), "one block east of the rim's ring (dx 47)");
        assertFalse(item(100.0 - 3.5, 201.0, -3.5), "one block west of it (dx -4)");
        assertFalse(item(105.5, 201.0, -4.0 + 15.5), "one block south of it (dz 15)");
        assertFalse(item(105.5, 198.5, -3.5), "below the region (dy -2): his own ground under the pad");
        assertFalse(item(105.5, 200.0 + 17.5, -3.5), "above the headroom (dy 17)");
        assertFalse(orb(100.0 + 47.5, 201.0, -3.5), "an orb outside the region");
        assertTrue(item(100.0 + 46.5, 201.0, -3.5), "CONTROL: the last column inside (dx 46) is removed");
    }

    @Test
    void ourOwnBodiesAndEveryOtherEntity_areNotDrops() {
        assertFalse(SelfTestStaging.rowDrop(PAD, true, false, true, false, 105.5, 201.0, -3.5), "a marker body (the linger pass's)");
        assertFalse(SelfTestStaging.rowDrop(PAD, true, false, false, true, 105.5, 201.0, -3.5), "a fused chunk (the fused store's)");
        assertFalse(SelfTestStaging.rowDrop(PAD, false, false, false, false, 105.5, 201.0, -3.5), "a mob, a player, a cloud");
    }

    /** The wiring: the row-start clean calls it on the pad only, and the removal asks rowDrop of each entity's own position. */
    @Test
    void theRowStartCleanCallsIt_onThePadOnly() throws java.io.IOException {
        String r = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/selftest/SelfTestRun.java")).replace("\r", "");
        int start = r.indexOf("private void nextScenario() {");
        int call = r.indexOf("if (pad.isPresent()) log(SelfTestStaging.dropsClearedLine(clearRowDrops(pad.get())));", start);
        assertTrue(start > 0 && call > start && call < r.indexOf("private java.util.Optional<SelfTestPadShape.Stand> padStand()"),
                "called once, guarded by the pad, inside nextScenario");
        int body = r.indexOf("private List<String> clearRowDrops(SelfTestPadShape.Stand pad) {");
        String b = r.substring(body, r.indexOf("\n    }\n", body));
        assertTrue(b.contains("padEntities(pad)") && b.contains("SelfTestStaging.rowDrop(pad,")
                && b.contains("e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ()"), b);
    }

    @Test
    void theLineNamesWhatItCleared_sorted() {
        assertEquals("DROPS cleared=0 pad []", SelfTestStaging.dropsClearedLine(List.of()));
        assertEquals("DROPS cleared=3 pad [experience_orb x1, rotten_flesh x2]",
                SelfTestStaging.dropsClearedLine(List.of("rotten_flesh", "experience_orb", "rotten_flesh")));
    }
}
