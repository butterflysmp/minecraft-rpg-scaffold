package io.github.butterflysmp.rpg.core.mob;

import io.github.butterflysmp.rpg.core.mob.CreativeExemption.Mode;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NOBODY IN CREATIVE TAKES DAMAGE (Ben, 2026-12-17: "there shouldn't be any way to damage someone in creative mode"), the
 * rule over its whole grid: player or not, x the four modes, x the void bit (a hit), x the self bit (a status).
 */
class CreativeExemptionTest {

    /** The game Ben plays: SURVIVAL and ADVENTURE are never exempt, so this guard can never switch off a real hit. */
    @Test
    void survivalAndAdventureAreNeverExempt_andNeverRefused() {
        for (Mode mode : new Mode[] {Mode.SURVIVAL, Mode.ADVENTURE}) {
            assertFalse(CreativeExemption.exempt(true, mode), mode + " is not exempt");
            for (boolean voidTick : new boolean[] {false, true}) {
                assertFalse(CreativeExemption.refusesHit(true, mode, voidTick), mode + " void=" + voidTick + ": the hit lands");
            }
            for (boolean self : new boolean[] {false, true}) {
                assertFalse(CreativeExemption.refusesStatus(true, mode, self), mode + " self=" + self + ": the status lands");
            }
        }
    }

    /** CREATIVE and SPECTATOR (spectator: SEAT PLACEHOLDER 2026-12-17, the pair every exemption here already uses). */
    @Test
    void creativeAndSpectatorAreExempt() {
        for (Mode mode : new Mode[] {Mode.CREATIVE, Mode.SPECTATOR}) {
            assertTrue(CreativeExemption.exempt(true, mode), mode + " is exempt");
            assertTrue(CreativeExemption.refusesHit(true, mode, false), mode + ": a hit is refused");
            assertTrue(CreativeExemption.refusesStatus(true, mode, false), mode + ": another's status is refused");
        }
    }

    /** THE VOID IS NOT REFUSED (the seat's amendment 1, SEAT PLACEHOLDER 2026-12-17): vanilla kills him there too. */
    @Test
    void aVoidTickPassesForAnExemptPlayer() {
        assertFalse(CreativeExemption.refusesHit(true, Mode.CREATIVE, true), "creative x void: not refused");
        assertFalse(CreativeExemption.refusesHit(true, Mode.SPECTATOR, true), "spectator x void: not refused");
        assertTrue(CreativeExemption.refusesHit(true, Mode.CREATIVE, false), "creative x not void: refused");
    }

    /** A STATUS HE PUTS ON HIMSELF still applies (the seat's M6). */
    @Test
    void aStatusHePutsOnHimselfPasses() {
        assertFalse(CreativeExemption.refusesStatus(true, Mode.CREATIVE, true), "creative x self: applies");
        assertFalse(CreativeExemption.refusesStatus(true, Mode.SPECTATOR, true), "spectator x self: applies");
    }

    /** A body that is not a player is never exempt, whatever mode is passed (a mob has none: null). */
    @Test
    void aNonPlayerIsNeverExempt() {
        for (Mode mode : new Mode[] {null, Mode.SURVIVAL, Mode.ADVENTURE, Mode.CREATIVE, Mode.SPECTATOR}) {
            assertFalse(CreativeExemption.exempt(false, mode), "not a player, " + mode);
            for (boolean b : new boolean[] {false, true}) {
                assertFalse(CreativeExemption.refusesHit(false, mode, b), "not a player, " + mode + " void=" + b);
                assertFalse(CreativeExemption.refusesStatus(false, mode, b), "not a player, " + mode + " self=" + b);
            }
        }
        assertFalse(CreativeExemption.exempt(true, null), "a player whose mode is unknown is not exempt");
    }

    /** THE WHOLE GRID, counted: of 2 x 5 x 2 hit cells exactly 2 are refused, and of the status cells exactly 2. */
    @Test
    void theWholeGridCountsTwoRefusedCellsEach() {
        int hits = 0;
        int statuses = 0;
        for (boolean player : new boolean[] {false, true}) {
            for (Mode mode : new Mode[] {null, Mode.SURVIVAL, Mode.ADVENTURE, Mode.CREATIVE, Mode.SPECTATOR}) {
                for (boolean b : new boolean[] {false, true}) {
                    if (CreativeExemption.refusesHit(player, mode, b)) hits++;
                    if (CreativeExemption.refusesStatus(player, mode, b)) statuses++;
                }
            }
        }
        assertEquals(2, hits, "creative and spectator, not the void");
        assertEquals(2, statuses, "creative and spectator, from another");
    }

    /** The two trace lines, whole, so a gate can read that a hit was refused rather than never thrown. */
    @Test
    void theTraceLinesNameTheVictimTheSourceTheAmountAndTheElement() {
        UUID victim = UUID.fromString("00000000-0000-0000-0000-00000000000a");
        UUID source = UUID.fromString("00000000-0000-0000-0000-00000000000b");
        assertEquals("EXEMPT refused damage victim=Ben id=00000000-0000-0000-0000-00000000000a mode=CREATIVE"
                        + " source=00000000-0000-0000-0000-00000000000b amount=40.000 element=kinetic",
                CreativeExemption.hitLine("Ben", victim, Mode.CREATIVE, source, 40.0, "kinetic"));
        assertEquals("EXEMPT refused damage victim=Ben id=00000000-0000-0000-0000-00000000000a mode=SPECTATOR"
                        + " source=null amount=2.500 element=none",
                CreativeExemption.hitLine("Ben", victim, Mode.SPECTATOR, null, 2.5, null));
        assertEquals("EXEMPT refused status=rooted victim=Ben id=00000000-0000-0000-0000-00000000000a mode=CREATIVE"
                        + " source=00000000-0000-0000-0000-00000000000b",
                CreativeExemption.statusLine("Ben", victim, Mode.CREATIVE, source, "rooted"));
        // M7 (amendment 2): a knockback carries no source, so its line names none.
        assertEquals("EXEMPT refused knockback victim=Ben id=00000000-0000-0000-0000-00000000000a mode=SPECTATOR"
                        + " strength=0.100",
                CreativeExemption.knockbackLine("Ben", victim, Mode.SPECTATOR, 0.1));
    }
}
