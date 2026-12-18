package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.mob.CreativeExemption;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Bukkit's {@code GameMode} as core's {@link CreativeExemption.Mode} (brief M, 2026-12-17). The read stays in paper; the
 * rule is core's. Call {@link #of(Entity)} on the thread that owns the body, at the moment of the hit.
 */
public final class ExemptModes {

    private ExemptModes() {}

    /** Every value named: a new Bukkit mode is a compile error here, never a silent default. */
    public static CreativeExemption.Mode of(GameMode mode) {
        return switch (mode) {
            case SURVIVAL -> CreativeExemption.Mode.SURVIVAL;
            case ADVENTURE -> CreativeExemption.Mode.ADVENTURE;
            case CREATIVE -> CreativeExemption.Mode.CREATIVE;
            case SPECTATOR -> CreativeExemption.Mode.SPECTATOR;
        };
    }

    /** A player's mode, now; null for any body that is not a player (a mob has no mode). */
    public static CreativeExemption.Mode of(Entity entity) {
        return entity instanceof Player p ? of(p.getGameMode()) : null;
    }
}
