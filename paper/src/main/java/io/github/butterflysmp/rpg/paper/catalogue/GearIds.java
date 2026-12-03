package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import io.github.butterflysmp.rpg.paper.weapon.ShieldItems;
import io.github.butterflysmp.rpg.paper.weapon.ToolItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * THE GEAR ID ON ANY ITEM, whichever of the five kinds it is: the Catalogue's one reader. Each kind keeps its own tag
 * (the reason is on {@code GearItems.idOf}); this asks the five readers in turn and returns the first id, or empty for
 * an item that is none of ours (an unminted vanilla item, air, null).
 */
public final class GearIds {

    private GearIds() {}

    public static Optional<String> idOf(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return WeaponItems.weaponId(item, keys)
                .or(() -> ShieldItems.shieldId(item, keys))
                .or(() -> ArmorItems.armorId(item, keys))
                .or(() -> ToolItems.toolId(item, keys))
                .or(() -> AccessoryItems.accessoryId(item, keys));
    }
}
