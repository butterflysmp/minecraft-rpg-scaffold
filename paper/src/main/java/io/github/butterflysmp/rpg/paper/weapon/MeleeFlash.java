package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.entity.LivingEntity;

/**
 * W4 (the seat's brief, 2026-12-11): A CLAIMED MELEE HIT INSIDE VANILLA'S OWN WINDOW STILL SHOWS.
 *
 * <p>With the window per attacker, a second player's claimed hit can land while the victim is still inside vanilla's
 * own damage window from the first player's. Vanilla gives such a hit no flash and no push (READ, the pinned server's
 * {@code LivingEntity.hurtServer}: the damage broadcast, {@code markHurt} and the knockback run only for a fresh hit,
 * offsets 355-459). So on a true claim, when vanilla's own test says the hit is inside its window
 * ({@link MeleeHits#insideVanillaWindow}), the hurt animation is played here, once, as an ability hit plays it
 * ({@code BukkitCombatant}'s {@code playHurtAnimation(0f)}). Outside the window vanilla flashes the hit itself, and
 * nothing is added.
 *
 * <p><b>No push is added.</b> Whether a hit inside vanilla's window should also push is OPEN FOR BEN: recorded, not
 * built.
 *
 * <p>Main thread only: called from the damage event, inside {@code hurtServer}.
 */
public final class MeleeFlash {

    private MeleeFlash() {}

    /** Flash {@code victim} if vanilla's window hid this hit. True when it flashed. */
    public static boolean showInsideVanillaWindow(LivingEntity victim) {
        if (!MeleeHits.insideVanillaWindow(victim.getNoDamageTicks(), victim.getMaximumNoDamageTicks())) return false;
        victim.playHurtAnimation(0f);
        return true;
    }
}
