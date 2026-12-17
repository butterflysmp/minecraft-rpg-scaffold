package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.mining.PackBytes;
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
 *
 * <p>G3 (pack/b-gilded-bow-skin, 2026-12-13): <b>A BOW WEARS {@code rpg:bow/<id>} EXACTLY WHEN THE PACK SHIPS THAT
 * DEFINITION</b>, read from {@link PackBytes#FILES}, the list the zip is built from ({@code MiningPackTest} holds it equal
 * to the pack's tree). Before, the rule was "a draw that is not 20"; the Gilded Bow is drawn in 20 and has Ben's skin.
 * Every bow minted as before: the Short Bow and the Withered Shortbow ship their definitions, and the Bow and Dragon's
 * Plume ship none (N5, 2026-12-05: a 20-tick bow without a skin keeps vanilla's look). A bow whose draw is not 20 and
 * that shipped no definition would now wear vanilla's frames rather than the missing-model cube;
 * {@code BowModelsTest.everyDrawnBowsModelScalesItsPullToItsOwnDraw} refuses that content.
 */
public final class BowModels {

    private BowModels() {}

    /**
     * The item model a weapon mints with: {@code rpg:bow/<id>} for a drawn bow, and {@code rpg:crossbow/<id>} for a
     * crossbow ({@code ranger_type: crossbow}), each only when the pack ships that definition; none otherwise.
     *
     * <p>X3 (pack/c-gilded-crossbow-skin, 2026-12-13): the crossbow half is G3's rule in the same form. Only the Gilded
     * Crossbow's definition is shipped, so every other crossbow mints as before, with no item model (vanilla's crossbow).
     * {@code BowModelsTest.everyShippedCrossbowMintsWithExactlyItsModel} executes it over every shipped crossbow.
     */
    public static Optional<NamespacedKey> modelOf(WeaponDefinition weapon) {
        if (weapon.ranger().map(r -> r.type() == RangerType.CROSSBOW).orElse(false)) return shipped("crossbow", weapon.id());
        if (weapon.drawTicks() <= 0) return Optional.empty();
        return shipped("bow", weapon.id());
    }

    /** {@code rpg:<kind>/<id>} when {@link PackBytes#FILES} lists {@code assets/rpg/items/<kind>/<id>.json}; none otherwise. */
    private static Optional<NamespacedKey> shipped(String kind, String id) {
        if (!PackBytes.FILES.contains("assets/rpg/items/" + kind + "/" + id + ".json")) return Optional.empty();
        return Optional.ofNullable(NamespacedKey.fromString("rpg:" + kind + "/" + id));
    }
}
