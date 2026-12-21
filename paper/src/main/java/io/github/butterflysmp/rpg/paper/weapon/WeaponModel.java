package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.bukkit.NamespacedKey;

import java.util.Optional;

/**
 * THE PACK MODEL A WEAPON THAT IS NOT A RANGER WEAPON WEARS (the Blast Fungus item piece, 2026-12-20; Ben: "I also have
 * a texture for it so it doesn't look odd"). Its authored {@code model:} ({@link WeaponDefinition#model()}) as
 * {@code rpg:weapon/<model>}: the item definition {@code assets/rpg/items/weapon/<model>.json}, its model and picture
 * under {@code models/item/weapon/} and {@code textures/item/weapon/}, laid out as the slingshot's are.
 * {@code WeaponModelsPackTest} holds that the pack ships every file it reaches.
 *
 * <p><b>A player WITHOUT the pack sees the missing-model cube</b> (magenta and black), as for the slingshot and the
 * short bows: READ, the 26.3 client, {@code ModelManager.getItemModel} is {@code getOrDefault(id, missing item model)}.
 * The live server requires the pack ({@code docs/LIVE-SERVER.md}), so no player there is without it.
 */
public final class WeaponModel {

    private WeaponModel() {}

    /** The pack folder every such model lives in. SEAT-RULED WAY (a), 2026-12-20; the folder's name is CC'S CALL. */
    static final String FOLDER = "weapon";

    /** {@code rpg:weapon/<model>} for a weapon that names one; none for any other (a Ranger weapon's is its own). */
    public static Optional<NamespacedKey> modelOf(WeaponDefinition weapon) {
        return weapon.model().map(m -> NamespacedKey.fromString("rpg:" + FOLDER + "/" + m));
    }
}
