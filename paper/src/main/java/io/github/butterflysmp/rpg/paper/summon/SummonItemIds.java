package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;
import java.util.UUID;

/**
 * A SUMMON WEAPON'S HIDDEN ID (summon copies; Ben, 2026-12-20: "I want players to be able to use duplicates of summons if
 * they have multiple weapons for it", and his answer "Yes, stamp a hidden ID"). One {@code STRING} in the item's
 * container under {@link Keys#summonItem}: a random UUID. It tells two copies of one weapon apart, so each keeps its own
 * summon ({@code SummonStore}'s slot is the weapon id and this id).
 *
 * <p><b>Stamped once, at the first summon cast of that item that is allowed and is about to spawn</b>
 * ({@code SummonService.cast}, after its cap and its charge): never at mint, at join, or on a refused cast. An item already
 * stamped keeps its id. Nothing a player can see changes: no lore line, no name, no glint; custom gear stacks to 1, so it
 * changes no stacking. Every call here runs on the thread the cast, click or re-mint already runs on.
 */
public final class SummonItemIds {

    private SummonItemIds() {}

    /** The item's id, or empty when it has none (never stamped, not ours, air or null). */
    public static Optional<String> read(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return read(item.getItemMeta(), keys);
    }

    /** The id in this meta, or empty. A blank value reads as none. */
    static Optional<String> read(ItemMeta meta, Keys keys) {
        if (meta == null) return Optional.empty();
        String id = meta.getPersistentDataContainer().get(keys.summonItem, PersistentDataType.STRING);
        return id == null || id.isEmpty() ? Optional.empty() : Optional.of(id);
    }

    /**
     * C1: THE STAMP, on the item in his MAIN hand (the hand {@code WeaponFire} resolved the cast from). Its id if it has
     * one; otherwise a new random UUID, written and the stack put back in his hand (the same pair, for the same reason, as
     * {@code Quivers.spendRounds}: the main-hand read is not trusted to be a live mirror). Returns the id the summon is
     * stored under.
     */
    static String stamp(Player player, Keys keys) {
        ItemStack held = player.getInventory().getItemInMainHand();
        Optional<String> have = read(held, keys);
        if (have.isPresent()) return have.get();
        String id = UUID.randomUUID().toString();
        held.editMeta(meta -> meta.getPersistentDataContainer().set(keys.summonItem, PersistentDataType.STRING, id));
        player.getInventory().setItemInMainHand(held);
        return id;
    }

    /**
     * THE CARRY, called by {@code GearItems.carryInstanceData} on every re-mint (join refresh, {@code /rpg refresh}, the
     * enchant table, the grindstone, {@code /rpg enchant}, the smithing upgrade): the id moves onto the fresh item, so a
     * re-minted copy still owns the summon it cast. An item with none stays with none.
     */
    public static void carry(ItemMeta from, ItemMeta to, Keys keys) {
        read(from, keys).ifPresent(id -> to.getPersistentDataContainer().set(keys.summonItem, PersistentDataType.STRING, id));
    }
}
