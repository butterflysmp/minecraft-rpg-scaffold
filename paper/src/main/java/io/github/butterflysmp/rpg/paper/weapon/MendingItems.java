package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.enchant.Mending;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * MENDING, READ OFF THE HELD AND WORN ITEMS AT AN XP PICKUP (the seat's brief of 2026-12-20, update 6, E3, E4, E7). The rule
 * is {@link Mending}, in core; this reads the three items, writes their repaired damage, and logs.
 *
 * <p>THE ORDER (E3, SEAT PLACEHOLDER 2026-12-20): the main hand, then the off hand, then the chest slot when what is worn
 * there is a GLIDE piece of ours (the elytra, {@link ArmorDurability#floorsVanillaWear}). Only an ACTIVE Mending counts (the
 * active candidate of its column at a level above 0, {@link EnchantState#effective()}), bound by EFFECT, never by id
 * (Soul Siphon's rule). An item with no durability ({@link WeaponDurability#maxOf} empty: every unbreakable piece) or no
 * damage takes nothing. An item in the pack that is not held or worn is never read.
 *
 * <p>Runs inside {@code RpgListeners.onPlayerExpChange}, the orb pickup's synchronous event, on the thread that owns the
 * player. Nothing here can be unit-tested past {@link #heldFrom} ({@code new ItemStack} throws without a server).
 */
public final class MendingItems {

    private MendingItems() {}

    /** An item's active Mending: its level and the level's durability per point; {@link #NONE} when it has none. */
    public record Held(int level, int perPoint) {
        public static final Held NONE = new Held(0, 0);
    }

    /**
     * Pure over an already-decoded state: the first ACTIVE Mending's level and rate, or {@link Held#NONE}. A locked
     * candidate (level 0) or one that is not the active candidate of its column is not in {@code effective()}.
     */
    public static Held heldFrom(EnchantState state, EnchantRegistry enchants) {
        if (state == null || enchants == null) return Held.NONE;
        for (ActiveEnchant active : state.effective()) {
            EnchantDefinition def = enchants.find(active.enchantId()).orElse(null);
            if (def == null || def.effect() != EnchantEffect.MENDING) continue;
            int rate = Mending.perPointAt(def.valueByLevel(), active.level());
            if (rate > 0) return new Held(active.level(), rate);
        }
        return Held.NONE;
    }

    /** The one log line, pure (E7). {@code slot} is {@code main}, {@code off} or {@code chest}. */
    static String line(String player, String slot, String item, int level, int pickedUp, int reached, Mending.Repair repair,
                       int before, int after, int max, int tick) {
        return "MENDING player=" + player + " slot=" + slot + " item=" + item + " level=" + level
                + " picked=" + pickedUp + " reached=" + reached + " used=" + repair.used() + " restored=" + repair.restored()
                + " left=" + repair.left() + " damage=" + before + "->" + after + " max=" + max + " tick=" + tick;
    }

    /**
     * ONE PICKUP OF {@code pickedUp} POINTS: mend the held and worn items in order and return the points LEFT, which the
     * caller hands to the XP bar ({@code PlayerExpChangeEvent.setAmount}). The caller has already counted the whole pickup
     * toward the player's level. One {@code MENDING} line per item repaired, under {@code trace} (the {@code /rpg mobtrace}
     * switch the other trace lines use).
     */
    public static int mendOnPickup(Player player, int pickedUp, Keys keys, EnchantRegistry enchants, ArmorRegistry armor,
                                   Logger log, BooleanSupplier trace, IntSupplier tick) {
        if (pickedUp <= 0 || player == null) return pickedUp;
        PlayerInventory inventory = player.getInventory();
        ItemStack chest = inventory.getChestplate();
        ItemStack[] items = {
                inventory.getItemInMainHand(),
                inventory.getItemInOffHand(),
                chest != null && ArmorDurability.floorsVanillaWear(chest, keys, armor) ? chest : null};
        String[] slots = {"main", "off", "chest"};
        List<Mending.Target> targets = new ArrayList<>(3);
        Held[] held = new Held[3];
        int[] max = new int[3];
        for (int i = 0; i < 3; i++) {
            ItemStack item = items[i];
            held[i] = Held.NONE;
            if (item == null || item.getType().isAir()) {
                targets.add(new Mending.Target(0, 0));
                continue;
            }
            OptionalInt maximum = WeaponDurability.maxOf(item);
            held[i] = heldFrom(EnchantItems.read(item, keys), enchants);
            max[i] = maximum.orElse(0);
            int missing = maximum.isPresent() ? WeaponDurability.damageOf(item) : 0;
            targets.add(new Mending.Target(missing, held[i].perPoint()));
        }
        Mending.Split split = Mending.split(pickedUp, targets);
        for (int i = 0; i < 3; i++) {
            Mending.Repair repair = split.repairs().get(i);
            if (repair.restored() <= 0) continue;
            ItemStack item = items[i];
            int before = WeaponDurability.damageOf(item);
            int after = WeaponDurability.repair(item, repair.restored());
            // Written back explicitly, as WeaponDurability's wear is, rather than trusting each read to be a live mirror.
            switch (i) {
                case 0 -> inventory.setItemInMainHand(item);
                case 1 -> inventory.setItemInOffHand(item);
                default -> inventory.setChestplate(item);
            }
            if (trace.getAsBoolean()) {
                log.info(line(player.getName(), slots[i], idOf(item, keys), held[i].level(), pickedUp, pickedUp - usedBefore(split, i),
                        repair, before, after, max[i], tick.getAsInt()));
            }
        }
        return split.left();
    }

    /** The points items before item {@code i} used; the pickup minus this is what reached item {@code i}. */
    private static int usedBefore(Mending.Split split, int i) {
        int used = 0;
        for (int k = 0; k < i; k++) used += split.repairs().get(k).used();
        return used;
    }

    /** The gear id the item is minted as (a tool, an armour piece, a weapon), else its material. */
    private static String idOf(ItemStack item, Keys keys) {
        return ToolItems.toolId(item, keys)
                .or(() -> ArmorItems.armorId(item, keys))
                .or(() -> WeaponItems.weaponId(item, keys))
                .orElse(item.getType().name().toLowerCase(java.util.Locale.ROOT));
    }
}
