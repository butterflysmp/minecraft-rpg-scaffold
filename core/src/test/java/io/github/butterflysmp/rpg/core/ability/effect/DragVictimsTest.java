package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import org.junit.jupiter.api.Test;

import static io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Affects.MOBS;
import static io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Affects.PLAYERS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHO AN ABILITY'S DRAG MOVES (the seat's ruling in brief R1, 2026-12-18): {@link DragVictims}, the decision the drag
 * runner asks of every body on EVERY tick ({@code ImplosionDrags.step}, pinned on the source by paper's
 * {@code WhisperDragWiringTest}). Each case below is the facts the port reads off one body.
 */
class DragVictimsTest {

    // dragged(affects, caster, carrier, exempt, side, passive, immovable)

    @Test
    void aHostileMobIsDragged() {
        assertTrue(DragVictims.dragged(MOBS, false, false, false, Side.MOB, false, false));
    }

    @Test
    void theCasterIsNot() {
        assertFalse(DragVictims.dragged(MOBS, true, false, false, Side.MOB, false, false), "even on the mob side");
        assertFalse(DragVictims.dragged(MOBS, true, false, false, Side.PLAYER, false, false));
    }

    @Test
    void aShotsCarrierIsNot() {
        assertFalse(DragVictims.dragged(MOBS, false, true, false, Side.MOB, false, false));
    }

    /** The caster's own summon, an ally's and a stranger's are all SUMMON-side: the server's one tag, any owner. */
    @Test
    void noSummonWhoeverOwnsIt() {
        assertFalse(DragVictims.dragged(MOBS, false, false, false, Side.SUMMON, false, false));
        assertFalse(DragVictims.dragged(MOBS, false, false, false, Side.SUMMON, true, false));
    }

    @Test
    void aPassiveMobIsNot() {
        assertFalse(DragVictims.dragged(MOBS, false, false, false, Side.MOB, true, false));
    }

    /**
     * B1 (amendment 1 to R1, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): a body whose MOB FILE says {@code immovable:
     * true} (the dragon, the Mage) is never moved, though every other fact would drag it. The control is the same facts
     * with the flag off. Mutation: the flag ignored.
     */
    @Test
    void anImmovableBossIsNot() {
        assertTrue(DragVictims.dragged(MOBS, false, false, false, Side.MOB, false, false), "CONTROL: a hostile mob is");
        assertFalse(DragVictims.dragged(MOBS, false, false, false, Side.MOB, false, true), "the same body, immovable");
        assertFalse(DragVictims.dragged(PLAYERS, false, false, false, Side.PLAYER, false, true), "on either use");
    }

    /** A player, allied or not, creative or not: the bow's drag never moves one. */
    @Test
    void noPlayer() {
        assertFalse(DragVictims.dragged(MOBS, false, false, false, Side.PLAYER, false, false));
        assertFalse(DragVictims.dragged(MOBS, false, false, true, Side.PLAYER, false, false));
    }

    /** affects: players, unchanged by R1: every player not exempt; never a mob. */
    @Test
    void thePlayersUseIsUnchanged() {
        assertTrue(DragVictims.dragged(PLAYERS, false, false, false, Side.PLAYER, false, false));
        assertFalse(DragVictims.dragged(PLAYERS, false, false, true, Side.PLAYER, false, false));
        assertFalse(DragVictims.dragged(PLAYERS, false, false, false, Side.MOB, false, false));
        assertFalse(DragVictims.dragged(PLAYERS, false, false, false, Side.SUMMON, false, false));
    }

    /**
     * THE HIT TARGET AT THE CENTRE GAINS NOTHING: the pull is placed at its own feet, so its distance is 0, inside the
     * margin, and the drag adds 0 to it (a mob's step and a player's add alike), on its first tick and every later one.
     */
    @Test
    void theStruckBodyAtTheCentreGainsNothing() {
        var shape = new Implosion(4, Implosion.Falloff.VANILLA_EXPLOSION, 0, 0, Implosion.Resistance.EXPLOSION_KNOCKBACK,
                20, 0.33);
        Vec3 feet = new Vec3(9, 64, 0);
        var footing = new Implosion.Footing(feet, 1.74, true, 0.6f, 0.0);
        var step = shape.dragStep(feet, footing, Vec3.ZERO).orElseThrow();
        assertEquals(0.0, step.added(), 0.0);
        assertEquals(Vec3.ZERO, step.add());
        var add = shape.addStep(feet, footing).orElseThrow();
        assertEquals(0.0, add.added(), 0.0);
        // And a body 0.4 off (inside the 0.5 margin) likewise.
        var near = new Implosion.Footing(new Vec3(9.4, 64, 0), 1.74, true, 0.6f, 0.0);
        assertEquals(0.0, shape.dragStep(feet, near, Vec3.ZERO).orElseThrow().added(), 0.0);
    }
}
