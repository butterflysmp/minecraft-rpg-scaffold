package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;

/**
 * A PLAIN ITEM: one that carries NO persistent data key in our plugin's namespace, whatever the key (the seat's A1,
 * 2026-12-06). The Slingshot fires only a plain item; its pick and its spend's re-check both ask this one method, so the
 * two cannot drift.
 *
 * <p><b>Why not "gear or the Nexus" ({@code CraftMatrixScreen.neverAnIngredient}).</b> That list named two kinds, and
 * GATE-slingshot-R's SL6 shot and spent a third: the {@code crit_chance_boost_TEMP} dev item, a GOLD_NUGGET carrying
 * {@code rpg:crit_chance_boost_temp}. A list of kinds is wrong the day a kind is added; a key of ours is not. It holds
 * only because every key we write is built on the plugin ({@code PlainAmmoTest.everyKeyWeBuildIsInOurNamespace}).
 */
public final class PlainItems {

    private PlainItems() {
    }

    /** The rule on an item's keys: plain when none of them is in {@code ourNamespace}. */
    static boolean plain(Collection<NamespacedKey> keys, String ourNamespace) {
        for (NamespacedKey key : keys) {
            if (ourNamespace.equals(key.getNamespace())) return false;
        }
        return true;
    }

    /** Is this item plain? Read through the stack's own data view: no meta copy. A null item carries nothing. */
    public static boolean isPlain(ItemStack item, Keys keys) {
        if (item == null) return true;
        return plain(item.getPersistentDataContainer().getKeys(), keys.namespace());
    }
}
