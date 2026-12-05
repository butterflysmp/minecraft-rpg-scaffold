package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.bukkit.NamespacedKey;

import java.util.Optional;

/**
 * T6 OF THE RANGER REWORK (the seat's F1 (a), 2026-12-05): each drawn bow wears its OWN pack item model, so its pull
 * frames finish at its own {@code draw_ticks} rather than at vanilla's 20.
 *
 * <p>READ (the 26.3 client jar, {@code assets/minecraft/items/bow.json}): the pull frames are a {@code range_dispatch} on
 * {@code minecraft:use_duration} with {@code "scale": 0.05} (that is 1/20) and thresholds 0.65 and 0.9. Each of our
 * models is that file with the scale set to {@code 1/N}, so the frames change at 0.65 N and 0.9 N. Everything else his
 * client draws for a bow (the first-person arm, the zoom) stays on vanilla's 20 ticks (R1): no item data moves them.
 *
 * <p>The model lives at {@code resourcepack/assets/rpg/items/bow/<id>.json}; {@code BowModelsTest} binds each file's
 * scale to its bow's {@code draw_ticks}, so the two cannot drift. <b>The pack is offered, not required</b>
 * ({@code MiningPack.offer}): a client that declines it draws the missing-model cube for every bow.
 */
public final class BowModels {

    private BowModels() {}

    /** The item model a weapon mints with: {@code rpg:bow/<id>} for a drawn bow whose draw is not 20 ticks, none otherwise. */
    public static Optional<NamespacedKey> modelOf(WeaponDefinition weapon) {
        if (weapon.drawTicks() <= 0) return Optional.empty();
        // N5 (the seat, 2026-12-05): a bow drawn in vanilla's own 20 ticks gets NO model from this stack, and keeps what it
        // had on master (no item model: vanilla's bow). Only a bow whose draw differs needs its frames rescaled.
        if (weapon.drawTicks() == io.github.butterflysmp.rpg.core.combat.BowForce.VANILLA_DRAW_TICKS) return Optional.empty();
        return Optional.ofNullable(NamespacedKey.fromString("rpg:bow/" + weapon.id()));
    }
}
