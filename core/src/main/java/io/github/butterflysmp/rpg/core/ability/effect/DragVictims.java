package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.mob.MobHostility;

/**
 * WHO AN ABILITY'S DRAG MOVES, ON EVERY TICK OF IT (the seat's ruling in brief R1, 2026-12-18). The drag runner
 * ({@code ImplosionDrags}) asks this for every body in reach and every body it already knows, again on each tick, so a
 * body that stops qualifying mid-drag is dropped. The facts are read on the body's own thread by the port
 * ({@code PaperCombatWorld#startDrag}: {@code CombatSides.of} and {@code CombatSides.passive}, the snapshot's own
 * readers); the decision is here, and its table is {@link MobHostility#harms}, never a copy of it.
 *
 * <ul>
 *   <li>Never the caster, never a shot's carrier, whatever the use.</li>
 *   <li>{@link EffectSpec.Affects#MOBS}: exactly the bodies a player's implosion harms ON THE MOB SIDE: a MOB-side body
 *       {@code harms(ENGINE_ATTACKER, MOB, ..., IMPLOSION)} admits, which is a hostile, non-passive mob (IMPLOSION selects by
 *       area, so a passive one is spared). Never a player, never a summon (any owner's), never a passive mob. Until
 *       2026-12-18 it was every non-player but the caster and a carrier: the caster's wolf, a cow and a villager included.
 *       No shipped content used it before the Whisper of the Void.</li>
 *   <li>{@link EffectSpec.Affects#PLAYERS}: every player not exempt (creative or spectator), as before: UNCHANGED.</li>
 * </ul>
 *
 * <p>The Phage's blast does not come here: its drag's predicate is its own ({@code MobBlaster}, the mob row).
 */
public final class DragVictims {

    private DragVictims() {}

    /**
     * @param caster       the body is the caster
     * @param shotCarrier  the body carries a shot of ours (the server's mob-shot tag)
     * @param exempt       the body is a player in creative or spectator
     * @param side         the body's side ({@code CombatSides.of})
     * @param passive      the body is a passive mob-side body ({@code CombatSides.passive})
     * @param immovable    the body's mob file says {@code immovable: true} ({@code CombatSides.immovable}; amendment 1 to R1,
     *                     2026-12-18, SEAT PLACEHOLDER, OPEN FOR BEN): never moved, whatever the rest says
     */
    public static boolean dragged(EffectSpec.Affects affects, boolean caster, boolean shotCarrier, boolean exempt,
                                  MobHostility.Side side, boolean passive, boolean immovable) {
        if (caster || shotCarrier || immovable) return false;
        return switch (affects) {
            case MOBS -> side == MobHostility.Side.MOB
                    && MobHostility.harms(MobHostility.ENGINE_ATTACKER, side, exempt, passive, false, false,
                    MobHostility.PvpPath.IMPLOSION);   // MOB side only: no player cell is asked, so no ally or friend
            case PLAYERS -> side == MobHostility.Side.PLAYER && !exempt;
        };
    }
}
