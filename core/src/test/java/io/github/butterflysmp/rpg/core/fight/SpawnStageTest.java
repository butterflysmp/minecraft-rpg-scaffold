package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * W5 (update 7, 2026-12-21; Ben: "Phages should spawn at their largest size"): the stage a wave's staged member is
 * spawned at, from {@code stage_at_spawn}.
 */
class SpawnStageTest {

    @Test
    void lastIsTheCountAndFirstIsOne() {
        assertEquals(5, SpawnStage.LAST.stageFor(5));
        assertEquals(3, SpawnStage.LAST.stageFor(3));
        assertEquals(1, SpawnStage.FIRST.stageFor(5));
    }

    @Test
    void aMemberWithoutStagesIgnoresIt() {
        // null: the seam is given no stage, as it always was for an unstaged mob.
        assertNull(SpawnStage.LAST.stageFor(null));
        assertNull(SpawnStage.FIRST.stageFor(null));
    }

    @Test
    void theFileNamesAreFirstAndLastOnly() {
        assertEquals(Optional.of(SpawnStage.FIRST), SpawnStage.of("first"));
        assertEquals(Optional.of(SpawnStage.LAST), SpawnStage.of("last"));
        assertEquals(Optional.empty(), SpawnStage.of("LAST"));
        assertEquals(Optional.empty(), SpawnStage.of("largest"));
        assertEquals(Optional.empty(), SpawnStage.of(null));
        assertEquals("last", SpawnStage.LAST.fileName());
        assertEquals("first", SpawnStage.FIRST.fileName());
    }
}
