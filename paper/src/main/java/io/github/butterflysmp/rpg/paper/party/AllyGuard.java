package io.github.butterflysmp.rpg.paper.party;

import io.github.butterflysmp.rpg.core.friend.Friendship;
import io.github.butterflysmp.rpg.core.party.Allegiance;

import java.util.UUID;

/**
 * THE VANILLA ALLY GUARD (the seat's A3, 2026-12-02): a vanilla player-on-player hit between two ALLIED players is
 * refused. READ, what happens today to such a hit, and at which guard:
 * <ul>
 *   <li><b>A fist or a swing</b> ({@code ENTITY_ATTACK}): {@code RpgListeners.onPlayerMeleeAttack} returns for a player
 *       victim ("player->mob only"), and {@code VanillaDamagePolicy} PASSes the cause, so vanilla's own damage lands on
 *       vanilla health. A sweep on a player is cancelled by {@code onPlayerSweepAttack} (already, for everyone).</li>
 *   <li><b>A plain arrow</b> ({@code PROJECTILE}), <b>a thrown harming potion</b> ({@code MAGIC}), <b>a firework</b>
 *       ({@code ENTITY_EXPLOSION}): {@code onEnvironmentalDamage} reroutes each to OUR health, credited to the causing
 *       entity ({@code attributableId}: the shooter or thrower).</li>
 *   <li><b>No guard sees any of them today.</b> The sides guard ({@code refusedForPlayer}) is asked only for a summon
 *       victim; {@code BukkitCombatant.refusedBySides} only for the three summon cells.</li>
 * </ul>
 * So there is no one existing guard to extend: this is ONE new cancel at {@code LOWEST}, ahead of every rider above
 * (each is {@code ignoreCancelled}), keyed on the damage source's CAUSING entity, the same entity {@code attributableId}
 * credits. It refuses only a pair of two DIFFERENT players the port calls allied. CC'S CALL: his own firework, arrow or
 * potion still hurts him as today (alternative: refuse it too, since "allied with himself").
 *
 * <p>NOT SEEN BY THIS OR ANY GUARD, UNCHANGED, OPEN FOR BEN (A3): damage whose source names no causing player (TNT he
 * lit, lava he poured, fire he started, a fall he caused), and a potion's EFFECTS (a splash of poison or slowness on an
 * ally applies; only the potion's instant damage is a damage event).
 *
 * <p><b>A FRIEND IS REFUSED THE SAME WAY</b> (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other"): a hit
 * between two different players who are friends is cancelled here as an allies' is, with the same trace line. The same
 * holes apply to a friend as to an ally, unchanged.
 */
public final class AllyGuard {

    private AllyGuard() {}

    /** The rule, on its facts, so it unit-tests without a server. */
    public static boolean refuses(UUID attacker, boolean attackerIsPlayer, UUID victim, boolean victimIsPlayer,
                                  Allegiance allegiance, Friendship friendship) {
        if (!attackerIsPlayer || !victimIsPlayer || attacker == null || attacker.equals(victim)) return false;
        return allegiance.allied(attacker, victim) || friendship.friends(attacker, victim);
    }

    /** One line per refusal, by named fields, while mobtrace is on. */
    public static String traceLine(String attacker, String victim, String cause, int tick) {
        return "ALLY refused attacker=" + attacker + " victim=" + victim + " cause=" + cause + " tick=" + tick;
    }
}
