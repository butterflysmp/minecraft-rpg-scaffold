package io.github.butterflysmp.rpg.paper.keyitem;

import io.github.butterflysmp.rpg.core.keyitem.EyeWords;
import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.weapon.RarityColors;
import io.github.butterflysmp.rpg.paper.weapon.Tooltip;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * THE KEY ITEMS, MINTED AND RECOGNISED (the seat's Eye brief, E1 and E2, 2026-12-21). A key item is NOT gear: it is
 * minted here, never through {@code GearItems}, so no enchant roll, gear score, durability or re-mint reaches it.
 *
 * <p><b>IDENTIFIED BY ITS PDC KEY, NEVER BY ITS MATERIAL</b> ({@code NexusItems}' rule): a plain Eye of Ender carries no
 * {@code key_item_id} and is untouched by every guard that asks {@link #isKeyItem}.
 *
 * <p>NO UNIT TEST MINTS ONE: {@code new ItemStack(...)} needs a running server and there is no MockBukkit (the constraint
 * {@code NexusItems} records). The tooltip is pure ({@link #lore}) and executed by {@code KeyItemsTest}; the material, the
 * tag and {@code setMaxStackSize(1)} are read by {@code KeyItemsTest} from this file's source.
 */
public final class KeyItems {

    private KeyItems() {}

    /**
     * Mint one. Its name in its rarity's colour (the house's {@code WeaponItems.displayName}), its id under
     * {@code keys.keyItemId}, never more than one to a stack (the standing decision).
     */
    public static ItemStack mint(KeyItemDefinition def, Keys keys) {
        ItemStack item = new ItemStack(materialOf(def));
        item.editMeta(meta -> {
            meta.displayName(WeaponItems.displayName(def.displayName(), def.rarity()));
            meta.getPersistentDataContainer().set(keys.keyItemId, PersistentDataType.STRING, def.id());
            meta.setMaxStackSize(1);   // standing decision: no custom item stacks above 1
            meta.lore(lore(def));
        });
        return item;
    }

    /**
     * E2: the tooltip. ONE line of use (gray), a blank, then the footer "Rare Key Item" in the rarity's colour, through the
     * house's one assembler ({@link Tooltip}). Nothing else: no flair line (a key item has none), no score, no enchants.
     */
    public static List<Component> lore(KeyItemDefinition def) {
        return new Tooltip(List.of(), List.of(GearLore.plain(EyeWords.USE_LINE, NamedTextColor.GRAY)), List.of(), List.of(),
                List.of(), List.of(GearLore.plain(EyeWords.footer(def.rarity()), RarityColors.of(def.rarity())))).lines();
    }

    /** The key item id on ANY item, if it carries one. Null-safe: called against arbitrary slots. */
    public static Optional<String> keyItemId(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(keys.keyItemId,
                PersistentDataType.STRING));
    }

    /** Is this one of our key items? Presence of the tag, never the material. */
    public static boolean isKeyItem(ItemStack item, Keys keys) {
        return keyItemId(item, keys).isPresent();
    }

    private static Material materialOf(KeyItemDefinition def) {
        Material m = Material.matchMaterial(def.material().toUpperCase(Locale.ROOT));
        // The loader already refused a material that names no item, so this is never null for loaded content.
        if (m == null) throw new IllegalStateException("key item " + def.id() + " names no material: " + def.material());
        return m;
    }
}
