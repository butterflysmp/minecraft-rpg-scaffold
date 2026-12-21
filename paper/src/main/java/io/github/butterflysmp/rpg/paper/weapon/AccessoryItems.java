package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/**
 * Minting and reading accessory items -- the fifth gear kind's {@code ShieldItems}.
 *
 * <h2>The item carries its ID and nothing else</h2>
 *
 * An accessory's stats come from its DEFINITION, looked up by id, and are read only by the accessory
 * scanner from the player's accessory store. No stat key is written here. The all-slot scanners
 * ({@code HealthModifierItems}, {@code CritModifierItems}, the regen scans...) read their keys off
 * ANY equipped stack, main hand included, so a stat key on this item would grant the stat while the
 * accessory was merely held. {@code AccessoryItemsWritesOnlyItsIdTest} asserts that this file writes
 * exactly one PDC key.
 *
 * <p><b>AND ONE ENCHANT BLOB, ON AN ENCHANTABLE ACCESSORY ONLY (the seat's E3, 2026-11-30)</b>, written through
 * {@code EnchantItems.write} (its own file, the gear kinds' one writer). It is not a stat key: no all-slot scanner reads
 * a max-mana enchant off a hand (the Mana Bank scan reads the four ARMOR slots only, {@code DefenseModifierItems.ARMOR_SLOTS},
 * and the effects read off a hand are not wearer stats, E2), so a HELD necklace still grants nothing; only the accessory
 * store's read of a WORN one does ({@code Accessories}).
 *
 * <h2>What the mint does not do</h2>
 *
 * No attribute modifiers (the materials carry none; the {@code HIDE_ATTRIBUTES} flag is set anyway since
 * 2026-12-17, in {@code applyLore}, so a later material change cannot bring vanilla's block back), no
 * durability (none of them has any), no enchant container and no gear score (ruling A4).
 * {@code setMaxStackSize(1)} per the standing decision: every minted item is a single item, and the
 * four accessory materials stack to 64 on their own.
 */
public final class AccessoryItems {

    private AccessoryItems() {}

    public static ItemStack mint(AccessoryDefinition accessory, AdapterContext adapters) {
        Keys keys = adapters.keys();
        ItemStack item = new ItemStack(materialOf(accessory));
        item.editMeta(meta -> {
            meta.displayName(WeaponItems.displayName(accessory.displayName(), accessory.rarity()));
            meta.getPersistentDataContainer().set(keys.accessoryId, PersistentDataType.STRING, accessory.id());
            meta.setMaxStackSize(1);   // an accessory is always a single item
            // E3 and M2 (the seat, 2026-11-30): an ENCHANTABLE accessory is minted with one slot per declared enchant, the
            // first active at its starts_at and every later one LOCKED. GuaranteedEnchant BUILDS that state; nothing is
            // drawn, rolled or unlocked. The eight declare none and take neither branch below, so their mint is byte for
            // byte what it was.
            if (accessory.enchantable()) {
                EnchantItems.write(meta, GuaranteedEnchant.minted(accessory.enchants()), keys);
                stampMinted(meta, keys);   // amendment 1, A1: a minted accessory is new, so it is never converted
            }
            refreshLore(meta, accessory, adapters);
        });
        return item;
    }

    /**
     * Re-mint against the current definition. The id tag is carried, and (amendment 1, 2026-12-20) an enchantable
     * accessory's bought levels and its conversion stamp ({@link #carryLadder}). An accessory has no wear,
     * no enchants and no score, so {@code GearItems.carryInstanceData}'s other four carries have
     * nothing to move -- and calling it anyway would invite a future carry (a score, say) onto a kind
     * ruled out of it.
     */
    public static ItemStack remint(ItemStack old, AccessoryDefinition current, AdapterContext adapters) {
        ItemStack fresh = mint(current, adapters);
        ItemMeta oldMeta = old.getItemMeta();
        if (oldMeta == null) return fresh;
        fresh.editMeta(meta -> {
            GearItems.carryTag(oldMeta, meta, adapters.keys().accessoryId);
            // E6 and M5: every level BOUGHT rides the re-mint (the table's unlock and level-up re-mint through here). The old
            // item's state is read through the one rule, GuaranteedEnchant.read, slot by slot: a missing or unreadable slot
            // reads as minted, never above its cap.
            if (current.enchantable()) {
                List<AccessoryEnchant> declared = current.enchants();
                EnchantItems.write(meta, honoured(declared, EnchantItems.read(oldMeta, adapters.keys()), adapters),
                        adapters.keys());
                carryLadder(oldMeta, meta, adapters.keys());   // amendment 1, A1: AFTER the mint's stamp, which it replaces
                refreshLore(meta, current, adapters);
            }
        });
        return fresh;
    }

    /**
     * AN ENCHANTABLE ACCESSORY'S CONVERSION STAMP AT MINT (amendment 1, A1, the seat, 2026-12-20): a minted accessory is
     * NEW, so it is stamped at the current step and never converted. META-LEVEL so a test drives it (amendment 2).
     */
    public static void stampMinted(ItemMeta meta, Keys keys) {
        EnchantConversionItems.stamp(meta, io.github.butterflysmp.rpg.core.enchant.EnchantConversion.CURRENT_STEP, keys);
    }

    /**
     * THE LADDER'S CARRY ON A RE-MINT (amendment 1, A1): the old accessory's conversion stamp, and ABSENT STAYS ABSENT.
     * The re-mint calls {@link #mint}, which stamps the fresh meta; so an old accessory with no stamp has that stamp
     * REMOVED here, and is still due its one conversion. The accessory's only carry beyond its id tag: the reasoning on
     * {@link #remint} about not calling {@code carryInstanceData} stands.
     */
    public static void carryLadder(ItemMeta from, ItemMeta to, Keys keys) {
        Integer step = from.getPersistentDataContainer().get(keys.enchantStep, PersistentDataType.INTEGER);
        if (step != null) EnchantConversionItems.stamp(to, step, keys);
        else EnchantConversionItems.unstamp(to, keys);
    }

    /**
     * F1b (the seat, 2026-12-01): AN EQUIPPED ACCESSORY IS RE-MINTED AT THE READ. The ONE function every place an equipped
     * accessory's stored item leaves the store toward his eyes or his inventory passes through (READ, the only two:
     * {@code EquipmentMenu}'s render, which the selftest's SCREEN dump reads, and its unequip, to the cursor or by
     * shift-click to the inventory): the stored text decoded, then re-minted by {@link #remint} against the definition
     * loaded now (the honoured state, M5's read, and the current lore). Empty when the text does not decode. A decoded item
     * whose id has no definition is returned exactly as decoded (as {@code GearRefresher} leaves a dangling id).
     *
     * <p><b>Nothing is written.</b> The stored text stays as it is until the store is next written for its own reasons (an
     * equip, an unequip, a purchase), when the re-minted item is what gets written; {@code AccessoryService.write} is never
     * called to fix lore. What contributes while worn never read the lore: it is {@code Accessories.decode}'s honoured read.
     */
    public static Optional<ItemStack> fromStore(String stored, AdapterContext adapters) {
        Optional<ItemStack> decoded = io.github.butterflysmp.rpg.paper.vault.VaultCodec.decode(stored);
        if (decoded.isEmpty()) return decoded;
        Optional<AccessoryDefinition> def = accessoryId(decoded.get(), adapters.keys())
                .flatMap(id -> adapters.accessories().registry().find(id));
        return def.isEmpty() ? decoded : Optional.of(remint(decoded.get(), def.get(), adapters));
    }

    /** The state an enchantable accessory's item is honoured at: {@link GuaranteedEnchant#read}, each slot under its cap. */
    public static EnchantState honoured(List<AccessoryEnchant> declared, EnchantState stored, AdapterContext adapters) {
        return honoured(declared, stored, adapters.enchants());
    }

    /**
     * {@link #honoured(List, EnchantState, AdapterContext)} against {@code enchants}: each declared enchant's cap is its
     * loaded {@code max_level}; an enchant with no definition is capped at its own {@code starts_at} (never above it).
     */
    public static EnchantState honoured(List<AccessoryEnchant> declared, EnchantState stored,
                                        io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants) {
        return GuaranteedEnchant.read(declared, stored, e -> enchants.find(e.enchantId())
                .map(io.github.butterflysmp.rpg.paper.content.EnchantDefinition::maxLevel)
                .orElse(e.startsAt()));
    }

    public static void refreshLore(ItemMeta meta, AccessoryDefinition accessory, AdapterContext adapters) {
        applyLore(meta, accessory, adapters);
    }

    private static void applyLore(ItemMeta meta, AccessoryDefinition accessory, AdapterContext adapters) {
        // Vanilla's attribute block, hidden (Ben, 2026-12-17: "I don't want any of them"). DISPLAY ONLY. FIRST, above the
        // early return, so both arms carry it; the mint renders through here, so an old accessory gains it at its next render.
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (!accessory.enchantable()) {
            meta.lore(AccessoryLore.build(accessory));   // the eight: unchanged
            return;
        }
        EnchantState state = honoured(accessory.enchants(), EnchantItems.read(meta, adapters.keys()), adapters);
        meta.lore(AccessoryLore.build(accessory, state, adapters.enchants()));
        // The glint armor gives an enchanted piece (ArmorItems.applyLore), driven by the same state (E7: "the way armor
        // shows one"). CC'S CALL, OPEN FOR BEN.
        meta.setEnchantmentGlintOverride(!state.effective().isEmpty());
    }

    /**
     * The definition's material. It is one of {@code AccessoryDefinition.MATERIALS}, checked at load,
     * so a miss here means the server's material registry disagrees with that allowlist -- and the
     * fallback is an accessory's inert material (the echo shard the three Charms use; "the universal accessory's"
     * until the Artifact rename of 2026-12-20), never something wearable.
     */
    private static Material materialOf(AccessoryDefinition accessory) {
        Material resolved = Material.matchMaterial(accessory.material());
        return resolved != null ? resolved : Material.ECHO_SHARD;
    }

    /** The accessory id on any item, if it carries one. */
    public static Optional<String> accessoryId(ItemStack item, Keys keys) {
        return GearItems.idOf(item, keys.accessoryId);
    }

    /** True when {@code item} is one of our accessories. */
    public static boolean isAccessory(ItemStack item, Keys keys) {
        return accessoryId(item, keys).isPresent();
    }
}
