package io.github.butterflysmp.rpg.core.mob;

import java.util.Locale;
import java.util.UUID;

/**
 * NOBODY IN CREATIVE TAKES DAMAGE (Ben, 2026-12-17: "there shouldn't be any way to damage someone in creative mode";
 * the seat's brief M, M1 and M6, and its amendment 1). The ONE rule the damage door
 * ({@code BukkitCombatant.applyNow}) and the status door ({@code BukkitCombatant.applyStatus}) ask, for EVERY attacker
 * and EVERY path: a player, himself, a mob, a summon, the world.
 *
 * <p><b>Beside {@link MobHostility}, not inside it.</b> {@code MobHostility.hostileTo} already exempts a creative or
 * spectator player from a MOB's selection; this is the same pair of modes asked at the door instead, where every hit
 * passes, so a player's hit (the PLAYER -> PLAYER cell, which never reads {@code victimExempt}) and a hit already in
 * flight when he switched mode are refused too. The selection rules are unchanged.
 *
 * <p><b>Two exceptions, each an input:</b>
 * <ul>
 *   <li>A VOID tick is NOT refused (SEAT PLACEHOLDER 2026-12-17, OPEN FOR BEN): vanilla lets {@code out_of_world}
 *       through a creative player's invulnerability and kills him, and this rule changes nothing vanilla does.</li>
 *   <li>A status he put on HIMSELF is NOT refused (the seat's M6).</li>
 * </ul>
 *
 * <p>SPECTATOR is exempt with CREATIVE: SEAT PLACEHOLDER 2026-12-17, the pair every existing exemption here uses.
 */
public final class CreativeExemption {

    private CreativeExemption() {}

    /** A player's game mode, as ours: core never sees Bukkit's {@code GameMode}. Paper maps it on the player's thread. */
    public enum Mode { SURVIVAL, ADVENTURE, CREATIVE, SPECTATOR }

    /**
     * Is this body exempt from harm by its mode? Only a player in CREATIVE or SPECTATOR. A body that is not a player, or a
     * player whose mode is null (unknown), is never exempt: this rule can only ever take damage away from a creative or
     * spectator player, never from anyone in the game Ben plays.
     */
    public static boolean exempt(boolean player, Mode mode) {
        return player && (mode == Mode.CREATIVE || mode == Mode.SPECTATOR);
    }

    /** THE DAMAGE DOOR: refuse this hit? Every exempt player's hit except a void tick. */
    public static boolean refusesHit(boolean player, Mode mode, boolean voidTick) {
        return exempt(player, mode) && !voidTick;
    }

    /** THE STATUS DOOR: refuse this status? Every exempt player's status except one he applied to himself. */
    public static boolean refusesStatus(boolean player, Mode mode, boolean selfApplied) {
        return exempt(player, mode) && !selfApplied;
    }

    /** One line per refused hit, in the house's shape ({@code SIDES refused ...}'s neighbour). Logged unconditionally. */
    public static String hitLine(String victimName, UUID victim, Mode mode, UUID source, double amount, String element) {
        return String.format(Locale.ROOT, "EXEMPT refused damage victim=%s id=%s mode=%s source=%s amount=%.3f element=%s",
                victimName, victim, mode, source, amount, element == null ? "none" : element);
    }

    /** One line per refused status. */
    public static String statusLine(String victimName, UUID victim, Mode mode, UUID source, String statusId) {
        return "EXEMPT refused status=" + statusId + " victim=" + victimName + " id=" + victim + " mode=" + mode
                + " source=" + source;
    }

    /**
     * One line per refused knockback (the seat's M7, amendment 2, SEAT PLACEHOLDER 2026-12-17). The knockback port
     * carries no source, so the line names none; the door asks {@link #exempt} alone, because no caller pushes the caster
     * himself through it.
     */
    public static String knockbackLine(String victimName, UUID victim, Mode mode, double strength) {
        return String.format(Locale.ROOT, "EXEMPT refused knockback victim=%s id=%s mode=%s strength=%.3f",
                victimName, victim, mode, strength);
    }
}
