package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * CONVERT ON ARRIVAL, THE MINT (the seat's ruling, 2026-11-20; core's {@code ArrivalClaims} decides WHETHER). A plain
 * vanilla sword reaching a player becomes the weapon that claims its material, with every acquisition's roll and stamp:
 * the same sequence as the crafting mint ({@code InventoryCraft.commitCraft}): mint, then the enchant roll, then the gear
 * score banded on the player's average. Since 2026-12-17 a plain vanilla ARMOUR piece takes this same path, unchanged
 * (Ben: "Same as swords today"), and so do a plain TOOL, SHEARS and SHIELD (Ben: "Yes", to the same rule as swords).
 *
 * <ul>
 *   <li><b>Nothing else is carried:</b> not an anvil name, not an armour trim, not a leather dye, not a shield's banner
 *       pattern. The mint is fresh.</li>
 *   <li><b>Its WEAR is carried</b> as the same share of the bar (Ben, 2026-12-19: "Keep the same share of the bar"): from
 *       the plain item's maximum, its material's, onto the minted one's, its rarity's ({@code GearItems.carryWear}). A
 *       used sword stays used by the same share. (Until 2026-12-19 the uses spent were copied, clamped to the same
 *       material's maximum.)</li>
 *   <li><b>Its VANILLA ENCHANTMENTS are NOT carried.</b> The minted sword is a fresh mint whose enchants are our roll; a
 *       vanilla Sharpness from a villager or a mob's gear is gone. Flagged for Ben.</li>
 * </ul>
 */
public final class ArrivalConverter {

    private ArrivalConverter() {}

    /** Mint {@code plain} as {@code weapon} for {@code player}: a weapon, or since RULING P (2026-12-02) any upgrade's result. */
    public static ItemStack convert(ItemStack plain, GearDefinition weapon, Player player, AdapterContext adapters) {
        ItemStack minted = GearItems.mint(weapon, adapters);
        ItemMeta old = plain.getItemMeta();
        if (old != null) minted.editMeta(meta -> GearItems.carryWear(old, plain.getType(), meta, minted.getType()));
        EnchantRollItems.rollOnAcquire(minted, weapon, adapters);
        GearScoreItems.stampOnAcquire(minted, weapon, player, adapters);
        return minted;
    }

    /**
     * THE GEAR AN ARRIVAL CLAIM NAMES, by its id: a weapon, a tool, an armour piece or (since 2026-12-17) a SHIELD. A claim
     * never names an accessory ({@code ArrivalClaims.claimsByCraftResult}). The one lookup {@code RpgListeners.gearOf}
     * uses: until 2026-12-17 it asked three registries, so a shield claim would decide MINT and then mint nothing, silently.
     * {@code ToolsAndShieldArriveContentTest} resolves every shipped claim through it.
     */
    public static java.util.Optional<GearDefinition> gearOf(String id,
                                                            io.github.butterflysmp.rpg.core.weapon.WeaponRegistry weapons,
                                                            io.github.butterflysmp.rpg.core.weapon.ToolRegistry tools,
                                                            io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor,
                                                            io.github.butterflysmp.rpg.core.weapon.ShieldRegistry shields) {
        // map(w -> w) widens Optional<WeaponDefinition> to Optional<GearDefinition>, so each .or can offer another kind.
        return weapons.find(id).<GearDefinition>map(w -> w)
                .or(() -> tools.find(id)).or(() -> armor.find(id)).or(() -> shields.find(id));
    }

    /** Whether the item already carries ANY gear id: a minted weapon, shield, armour piece, tool or accessory. */
    public static boolean tagged(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return false;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(keys.weaponId) || pdc.has(keys.shieldId) || pdc.has(keys.armorId) || pdc.has(keys.toolId)
                || pdc.has(keys.accessoryId);
    }
}
