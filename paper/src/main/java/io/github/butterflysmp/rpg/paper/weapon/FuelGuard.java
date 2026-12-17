package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;

/**
 * NO ITEM OF OURS IS BURNED AS FUEL (the seat's W7, 2026-12-12; S6 found a minted Bow or slingshot could be).
 *
 * <p>READ, the pinned 26.3 server jar ({@code AbstractFurnaceBlockEntity.serverTick}): when a furnace, blast furnace or
 * smoker would light from its fuel slot it raises {@code FurnaceBurnEvent}, and when that event is cancelled the tick
 * RETURNS before {@code consumeFuel}: the fuel stays in its slot and nothing lights. One cancellable event covers every
 * fuel burn, so the guard is one listener ({@code RpgListeners.onFurnaceBurn}) asking this.
 *
 * <p>"Ours" is {@link PlainItems}' rule, inverted: any key in our namespace, so a weapon, a tool, a shield, armour, an
 * accessory, a tome, a stone and anything else we mint is refused alike, and a vanilla stick or bow still burns.
 */
public final class FuelGuard {

    private FuelGuard() {}

    /** The decision, on the keys alone: refused when any is ours. Executed by {@code FuelGuardTest}. */
    static boolean refuses(Collection<NamespacedKey> keys, String ourNamespace) {
        return !PlainItems.plain(keys, ourNamespace);
    }

    /** True when this fuel must not burn: an item of ours. Null and air burn nothing, and are left alone. */
    public static boolean refuses(ItemStack fuel, Keys keys) {
        return fuel != null && !fuel.getType().isAir()
                && refuses(fuel.getPersistentDataContainer().getKeys(), keys.namespace());
    }
}
