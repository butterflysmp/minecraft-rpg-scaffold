package io.github.butterflysmp.rpg.paper.nexus;

import io.github.butterflysmp.rpg.core.weapon.QuiverMirror;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.QuiverItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Optional;

/**
 * THE QUIVER IN THE NEXUS SLOT, DRAWN (2026-11-22; the decision is core's {@link QuiverMirror}). The write is thin on
 * purpose: find the Nexus item, ask the decision, replace the item only when what it shows must change.
 *
 * <p><b>THE WEAPON'S STAMPED COUNT IS THE TRUTH</b> (the seat's ruling 1): {@code QuiverItems.loadedIn} of the item in
 * his MAIN hand, present only on a minted weapon with its own magazine. <b>With a BOW held, HIS OWN QUIVER</b> (the seat's
 * Q10, 2026-12-07): {@link #heldRounds}. Nothing reads a quiver from the slot.
 *
 * <p><b>No profile read here</b>: the Nexus is always on (S9, 2026-12-06), and finding no Nexus item means only that
 * the join's converge (or the beat's heal) has not placed it yet, so there is nothing to draw.
 *
 * <p><b>Re-drawn</b> after a shot and a reload's begin and end ({@code Quivers}), when the player's quiver gains an arrow or
 * is clamped ({@code QuiverRefillSystem}, 2026-12-23), on a held-item change and at join and
 * respawn ({@code RpgListeners}), on any change to one of his inventory slots that moves a quiver weapon
 * ({@link #slotChangeRedraws}, S10), after the selftest's restore ({@code SelfTestRun}), and on every stats-bar beat (every 10
 * ticks, {@code StatsBarSystem}) as the backstop. At quit and at the plugin's disable it is put back to the STAR
 * ({@link #restoreStar}), so a mirror is never saved: no saved inventory can ever hold arrows where the star was.
 */
public final class NexusMirror {

    private NexusMirror() {}

    /** Re-draw from the item in his main hand. */
    public static void redraw(Player player, AdapterContext adapters) {
        redraw(player, adapters, player.getInventory().getItemInMainHand());
    }

    /** Re-draw as if {@code held} were in his main hand (a held-item change, before the slot switches). */
    public static void redraw(Player player, AdapterContext adapters, ItemStack held) {
        Keys keys = adapters.keys();
        PlayerInventory inventory = player.getInventory();
        int at = nexusSlot(inventory, keys);
        if (at < 0) return;   // not yet placed (before the join's converge): nothing of ours to change
        QuiverMirror.Shown shown = QuiverMirror.decide(heldRounds(player, held, adapters));
        ItemStack current = inventory.getItem(at);
        if (shown instanceof QuiverMirror.Shown.Arrows arrows) {
            if (current.getType() == Material.ARROW && current.getAmount() == arrows.count()) return;
            inventory.setItem(at, NexusItems.mirror(keys, arrows.count()));
        } else {
            if (current.getType() == Material.NETHER_STAR) return;
            inventory.setItem(at, NexusItems.mint(keys));
        }
    }

    /**
     * S10 (the seat's brief, 2026-12-06): <b>THE MIRROR NEVER SHOWS A BOW THAT IS NOT HELD.</b> Called from
     * {@code RpgListeners.onInventorySlotChange} ({@code PlayerInventorySlotChangeEvent}) with the item that left one of
     * his slots and the item that arrived. Before this, a different bow put into the slot he already had selected (RR3's
     * shape) fired no {@code PlayerItemHeldEvent}, and the mirror kept the old bow's rounds until the next beat.
     *
     * <p><b>WHY THIS HOOK, READ (the 26.3 server jar):</b> {@code ServerPlayer$2.slotChanged} is the player's own container
     * listener, called from {@code broadcastChanges} for each slot whose item changed, and it fires this event only when
     * a listener is registered (offsets 30 to 37: {@code getRegisteredListeners().length}, {@code ifne}). <b>We already
     * listen</b>: {@code RpgListeners.onInventorySlotChange} is the convert-on-arrival path. So this rides an event Paper
     * already builds for every changed slot, with no new listener and no new per-tick pass. The beat could not carry it:
     * it already redraws every 10 ticks, and the finding is the up-to-10-tick window before it.
     *
     * <p><b>The write hops a tick</b>, as the arrival path's does: the event fires inside the menu's
     * {@code broadcastChanges}, so the inventory is written on his next scheduled tick ({@code RpgListeners}), not inside
     * the broadcast. Our own redraw writes the Nexus item, which carries no round count, so the event it causes answers
     * "no redraw" and the hook cannot feed itself. {@link #redrawForSlotChange} logs
     * {@code MIRROR slotchange player=<name> shown=<star|arrows:n>} (the gate's witness, apart from the beat, which writes
     * no line).
     */
    public static boolean slotChangeRedraws(AdapterContext adapters, ItemStack before, ItemStack after) {
        return QuiverMirror.redrawsOnSlotChange(carriesRounds(before, adapters), carriesRounds(after, adapters));
    }

    /** {@link #slotChangeRedraws}'s write, on his own tick: redraw from his main hand, and say what it shows. */
    public static void redrawForSlotChange(Player player, AdapterContext adapters, java.util.function.Consumer<String> log) {
        redraw(player, adapters);
        QuiverMirror.Shown shown = QuiverMirror.decide(heldRounds(player, player.getInventory().getItemInMainHand(), adapters));
        log.accept("MIRROR slotchange player=" + player.getName() + " shown="
                + (shown instanceof QuiverMirror.Shown.Arrows arrows ? "arrows:" + arrows.count() : "star"));
    }

    /**
     * THE ROUNDS THE HELD ITEM SHOWS (Q10, 2026-12-07): with a BOW held, the PLAYER'S count, through
     * {@code PlayerQuivers.read} (the one read: it seeds him, and it never redraws, so a redraw cannot recurse);
     * with a weapon that carries its own magazine, its stamped count; otherwise none. A bow's own quiver keys, if an old
     * bow still carries them, are never read (Q11). SEAT PLACEHOLDER 2026-12-07, OPEN FOR BEN: the mirror shows his count
     * only while a bow is held, as it showed a bow's own count before.
     */
    static java.util.OptionalInt heldRounds(Player player, ItemStack held, AdapterContext adapters) {
        Optional<WeaponDefinition> weapon = WeaponItems.weaponId(held, adapters.keys()).flatMap(adapters.weapons()::find);
        if (weapon.isPresent() && weapon.get().roundStore().players()) {
            return adapters.quivers().read(player.getUniqueId(), player.getName(), Bukkit.getCurrentTick())
                    .map(q -> java.util.OptionalInt.of(q.count()))
                    .orElse(java.util.OptionalInt.empty());
        }
        if (weapon.isPresent() && !weapon.get().roundStore().onItem()) return java.util.OptionalInt.empty();
        return QuiverItems.loadedIn(held, adapters.keys());
    }

    /** Whether this item, held, shows rounds: a stamped magazine, or a bow (the player's quiver). For S10's slot hook. */
    static boolean carriesRounds(ItemStack item, AdapterContext adapters) {
        if (QuiverItems.loadedIn(item, adapters.keys()).isPresent()) return true;
        return WeaponItems.weaponId(item, adapters.keys()).flatMap(adapters.weapons()::find)
                .map(w -> w.roundStore().players()).orElse(false);
    }

    /** Put the star back wherever the mirror is: at quit and at disable, so no saved inventory holds the mirror. */
    public static void restoreStar(Player player, Keys keys) {
        PlayerInventory inventory = player.getInventory();
        int at = nexusSlot(inventory, keys);
        if (at < 0) return;
        if (inventory.getItem(at).getType() != Material.NETHER_STAR) inventory.setItem(at, NexusItems.mint(keys));
    }

    /** The slot holding the Nexus item (star or mirror), or -1. Found by its TAG, never by its material. */
    static int nexusSlot(PlayerInventory inventory, Keys keys) {
        for (int index = 0; index < inventory.getSize(); index++) {
            if (NexusItems.isNexus(inventory.getItem(index), keys)) return index;
        }
        return -1;
    }
}
