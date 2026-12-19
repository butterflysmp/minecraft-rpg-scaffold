package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A PLAYER HURT THROUGH OUR OWN DOOR HEARS THE HURT SOUND (Ben, 2026-12-18: "Bug, when a knell hits a player, there is no
 * hit sound"; SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN). The decision is three facts: the victim is a player, the flash's
 * own gate is open, and the hit dealt more than zero. Every cell of the grid, and the {@code dealt} boundary.
 */
class PlayerHurtSoundTest {

    /** The one cell that sounds: a player, the gate open, something dealt. */
    @Test
    void aPlayerWhoseHitPassedTheGateAndLandedSounds() {
        assertTrue(PlayerHurtSound.sounds(true, true, 12.5));
        assertTrue(PlayerHurtSound.sounds(true, true, Double.MIN_VALUE), "any amount above zero");
    }

    /** A MOB is unchanged: no sound, whatever the gate and the amount (H4: mobs stay as they are). */
    @Test
    void aMobNeverSounds() {
        assertFalse(PlayerHurtSound.sounds(false, true, 12.5));
        assertFalse(PlayerHurtSound.sounds(false, false, 12.5));
        assertFalse(PlayerHurtSound.sounds(false, true, 0.0));
        assertFalse(PlayerHurtSound.sounds(false, false, 0.0));
        // Mutation (2): the player clause removed -> the first row sounds for a mob -> reddens.
    }

    /** A closed gate: vanilla's own event already sounded this hit (a tokened melee hit, a rerouted world hit). */
    @Test
    void aClosedGateNeverSounds() {
        assertFalse(PlayerHurtSound.sounds(true, false, 12.5));
        assertFalse(PlayerHurtSound.sounds(true, false, 0.0));
        // Mutation (3): the gate clause removed -> the first row sounds twice with vanilla's -> reddens.
    }

    /** A hit that dealt nothing (an untracked target, a zero amount) does not sound, though the flash still plays (H2). */
    @Test
    void aHitThatDealtNothingNeverSounds() {
        assertFalse(PlayerHurtSound.sounds(true, true, 0.0));
        assertFalse(PlayerHurtSound.sounds(true, true, -0.0));
        assertFalse(PlayerHurtSound.sounds(true, true, -3.0));
        assertFalse(PlayerHurtSound.sounds(true, true, Double.NaN));
        // Mutation (4): the dealt clause removed -> the first row sounds -> reddens.
    }

    /** The trace line, whole, so a gate row can read that the server sent it. */
    @Test
    void theTraceLineNamesVictimKeyVolumePitchAndTick() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-00000000000b");
        assertEquals("HURTSOUND victim=Ben id=00000000-0000-0000-0000-00000000000b key=minecraft:entity.player.hurt"
                        + " category=PLAYERS volume=1.00 pitch=0.93 tick=4521",
                PlayerHurtSound.line("Ben", id, "minecraft:entity.player.hurt", "PLAYERS", 1.0f, 0.93f, 4521L));
    }
}
