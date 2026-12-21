package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/**
 * Minting a tool item, and recognising one. An item is one of ours IFF it carries the
 * {@code tool_id} PDC tag -- no tag, not a tool, and the system leaves it untouched. The same
 * contract the other three kinds have, with its own key for the reason {@code GearItems} argues:
 * one merged {@code gear_id} would let an item answer to two registries, and the boot-time
 * collision warning is what currently keeps ids unique across them.
 *
 * <h2>IT PINS NOTHING, AND SINCE 2026-12-17 IT HIDES VANILLA'S ATTRIBUTE BLOCK</h2>
 *
 * {@link WeaponItems#mint} pins an attack-damage modifier and adds {@code HIDE_ATTRIBUTES} because
 * its custom lore block IS the stat display. {@link ArmorItems#mint} adds the flag for the same
 * reason. A tool still pins no attribute. <b>It hides vanilla's attribute block too, on Ben's word
 * (2026-12-17): <i>"Can we remove the "When in main hand" under pickaxes. I haven't checked where these
 * appear across the game but I don't want any of them"</i>.</b> Until then this followed {@link ShieldItems},
 * whose javadoc argued that adding the flag <i>"would suppress the tooltip lines of any vanilla attributes
 * the material carries"</i>; that was the builders' reasoning, never a ruling, and suppressing exactly those
 * lines is now what is wanted.
 *
 * <p><b>THE FLAG IS DISPLAY ONLY</b> (read by javap on the 26.3 server jar, 2026-12-17: {@code CraftMetaItem}
 * maps it to hiding the {@code attribute_modifiers} component in {@code tooltip_display}, and vanilla's
 * {@code ItemStack.addAttributeTooltips} checks that before listing ANY modifier, the material's defaults
 * included). The modifiers stay on the item and keep working. <b>Never call {@code setAttributeModifiers}
 * to remove the lines instead</b>: that would take the pickaxe's attack damage and speed with them, and
 * {@code ArmorItems}' javadoc records what the same edit does to the armour bar.
 *
 * <p>It is written in {@link #applyLore}, which the mint, the re-mint, the upgrade and the in-place
 * {@link #refreshLore} all run, so a tool minted before 2026-12-17 gains the flag the next time its
 * display is rendered. Nothing sweeps old tools for it.
 *
 * <p><b>AND {@code HIDE_ENCHANTS} SINCE 2026-12-17:</b> while a tool carries vanilla's Silk Touch, Fortune or
 * Efficiency for one of OUR enchants ({@link VanillaToolEnchantItems}), it sets {@code HIDE_ENCHANTS}, which hides
 * vanilla's enchantment lines and nothing else, so our enchant line is the only one shown. It still pins no attribute.
 *
 * <p>So a minted iron pickaxe mines at iron speed, harvests what iron harvests, takes iron
 * durability, and shows our lines without vanilla's "When in Main Hand" block. Nothing in this project
 * ever calls {@code setAttributeModifiers}, and {@code ArmorItems}' javadoc records the measured consequence
 * one kind over: <i>"a minted diamond helmet and a plain one contribute the identical 3."</i>
 *
 * <p><b>The failure this avoids has a name.</b> {@code ShieldDefinition} records the shape: a shield
 * authored onto the wrong material <i>"would mint and render fine and then never block anything,
 * which is the quietest possible way to ship a broken item."</i> A tool that mints, renders a
 * correct footer and then digs like a fist is that failure, one kind over -- and it is why the boot
 * gate mines with one rather than only reading its tooltip.
 */
public final class ToolItems {

    private ToolItems() {}

    /**
     * Mint a fresh tool from its definition.
     *
     * <p>Four statements, like {@link ShieldItems#mint}: name, tag, stack size, lore. There is no
     * fifth because there is no stat to pin -- see the class javadoc. The {@code HIDE_ATTRIBUTES} flag
     * (2026-12-17) is written by the lore step, {@link #applyLore}, so every render carries it.
     *
     * <p>{@code setMaxStackSize(1)} is not inherited from the material. Every vanilla tool already
     * stacks to one, so this is belt-and-braces rather than a correction -- but it is stated for the
     * sibling records' reason: a minted item that could stack would let two different instances'
     * enchant states merge into one, and the enchant container is per-item.
     */
    public static ItemStack mint(ToolDefinition tool, AdapterContext adapters) {
        Keys keys = adapters.keys();
        ItemStack item = new ItemStack(materialOf(tool.material(), tool.kind()));

        item.editMeta(meta -> {
            meta.displayName(WeaponItems.displayName(tool.displayName(), tool.rarity()));
            meta.getPersistentDataContainer().set(keys.toolId, PersistentDataType.STRING, tool.id());
            meta.setMaxStackSize(1);
            // Ben, 2026-12-19: every durable item carries its RARITY's maximum as its own (GearItems.applyDurability).
            GearItems.applyDurability(meta, tool, item.getType(), adapters.durability());
            applyLore(meta, tool, adapters);
        });
        return item;
    }

    /**
     * Write this item's whole lore: current content, plus the enchant block THIS ITEM's own state
     * calls for. Rebuilds rather than appends, so calling it twice produces the same lore and no
     * edit path can double the block.
     *
     * <p>Simpler than its three siblings by exactly one thing: there is no {@code EnchantValues}
     * call, because a tool has no stat for an enchant to compose onto. The shield passes its
     * Bulwark-adjusted DR into its lore so the tooltip and the rider cannot disagree; a tool has no
     * such number, so there is nothing to keep in step.
     *
     * <p>The glint is driven by the same {@code state.effective()} list the lore renders, so an
     * enchanted tool shimmers and an unenchanted one does not, and the two can never disagree.
     */
    /**
     * Re-render this tool's DISPLAY onto meta already being edited. The fourth arm of
     * {@link GearItems#refreshLore}.
     *
     * <p><b>A tool is UNSCOREABLE, but it ROLLS ENCHANTS</b> (Unbreaking, and since 2026-12-17 Silk Touch, Fortune and
     * Efficiency), and the acquire roll writes them and then renders through this door, so the tooltip and the carried
     * vanilla enchantments ({@link VanillaToolEnchantItems}) arrive with the roll. It is also what keeps the dispatch
     * EXHAUSTIVE: the compiler, not a reader, is what guarantees no kind was forgotten. (This said a tool rolled no
     * enchants beyond the universal pool and needed the door only for exhaustiveness until 2026-12-17; Unbreaking already
     * made that untrue.)
     */
    public static void refreshLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters) {
        applyLore(meta, tool, adapters);
    }

    /**
     * THE TOOL'S TOOLTIP, pure (the seat's O1 and O4, 2026-12-12): its blocks with the enchant names as the HEAD, assembled
     * by {@link Tooltip}. {@link #applyLore} writes exactly this.
     */
    public static List<Component> tooltip(ToolDefinition tool, EnchantState state,
                                          io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants) {
        return ToolLore.blocks(tool).withEnchants(EnchantLore.lines(state, enchants, GearItems.gearClassOf(tool))).lines();
    }

    private static void applyLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters) {
        EnchantState state = EnchantItems.read(meta, adapters.keys());
        meta.lore(tooltip(tool, state, adapters.enchants()));
        meta.setEnchantmentGlintOverride(!state.effective().isEmpty());
        // SILK TOUCH, FORTUNE AND EFFICIENCY (the seat's R6, 2026-12-17): vanilla's own enchantments, carried at the levels
        // our active enchants author, and hidden while carried. AFTER the glint, which stays ours (an explicit override).
        VanillaToolEnchantItems.sync(meta, tool, state, adapters.enchants().all());
        // VANILLA'S "When in Main Hand" BLOCK, HIDDEN (Ben, 2026-12-17: "I don't want any of them"). DISPLAY ONLY: the
        // modifiers stay and the tool hits, mines and harvests as before. Here, not only in mint, so a tool minted before
        // this gains it at its next render (see the class javadoc). sync's removeItemFlags(HIDE_ENCHANTS) removes only the
        // enchantments component from the hidden set (javap, CraftMetaItem.removeItemFlags), never this one.
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
    }

    /**
     * Resolve a tool's material string to a Bukkit Material, falling back to the vanilla iron item
     * of its own KIND.
     *
     * <p>Per-kind rather than one constant, because "a tool" names no single vanilla item -- the
     * same problem {@link ArmorItems} has with four slots, and it gets the same answer: the fallback
     * is chosen by the axis value the definition already carries.
     *
     * <p>The fallback exists for {@link ShieldItems#materialOf}'s reason. A material token that
     * passes {@link ToolDefinition}'s kind check but names no real Bukkit item -- {@code
     * mythril_pickaxe} -- would otherwise mint AIR. Falling back to the iron item of the right kind
     * keeps a typo'd material a COSMETIC bug rather than a mechanical one: the player gets a
     * pickaxe, and it mines.
     *
     * <p>Exhaustive over {@link ToolKind} with no default arm, so a new kind must be given a vanilla
     * item to fall back to before the build passes -- the third of the three switches a new constant
     * has to answer.
     */
    private static Material materialOf(String material, ToolKind kind) {
        Material resolved = Material.matchMaterial(material);
        if (resolved != null) return resolved;
        return switch (kind) {
            case PICKAXE -> Material.IRON_PICKAXE;
            case AXE     -> Material.IRON_AXE;
            case SHOVEL  -> Material.IRON_SHOVEL;
            case HOE     -> Material.IRON_HOE;
            // Shears has no tier, so there is no "iron" one to fall back to -- the vanilla item IS
            // the fallback. The first of the untiered tools to arrive, and it will not be the last.
            case SHEARS  -> Material.SHEARS;
        };
    }

    /**
     * The tool id of ANY item, if it is one of ours. The one place the tag is read.
     *
     * <p>Null-guarded like its three siblings, because {@code Inventory#getContents()} is mostly
     * nulls and this is called against arbitrary slots.
     */
    public static Optional<String> toolId(ItemStack item, Keys keys) {
        return GearItems.idOf(item, keys.toolId);
    }

    /** The tool id of the player's main-hand item, if it is one of ours. */
    public static Optional<String> heldToolId(Player player, Keys keys) {
        return toolId(player.getInventory().getItemInMainHand(), keys);
    }

    /**
     * Rebuild an existing tool item's DISPLAY from the definition loaded NOW, keeping everything the
     * item itself earned -- its wear and its enchant state.
     *
     * <p>A full re-mint rather than a lore patch, for the reason {@code WeaponItems.remint} records:
     * material is baked at mint, so a content edit that changes it cannot be applied by rewriting
     * meta on the old stack.
     *
     * <p>Order is load-bearing and identical to the other three: carry the instance data across
     * FIRST, then rebuild lore, so the enchant block is rendered from state that has actually
     * arrived rather than from the empty container mint left behind.
     */
    public static ItemStack remint(ItemStack old, ToolDefinition current, AdapterContext adapters) {
        ItemStack fresh = mint(current, adapters);
        ItemMeta oldMeta = old.getItemMeta();
        if (oldMeta == null) return fresh;   // no meta means no tag; the caller would not have got here
        fresh.editMeta(meta -> {
            GearItems.carryInstanceData(oldMeta, meta, adapters.keys().toolId,
                    adapters.keys(), old.getType(), fresh.getType());
            applyLore(meta, current, adapters);
        });
        return fresh;
    }

    /**
     * NETHERITE AT THE SMITHING TABLE, FOR A TOOL (the seat's brief of 2026-12-02, T3; Ben: "3. yes"). The same shape as
     * {@link WeaponItems#upgrade}, by the seat's ruling of ONE mechanism: the base re-minted AS the upgrade (so the carry
     * is {@code GearItems.carryInstanceData}, the code every kind's re-mint uses: wear as the same share of the bar (Ben, 2026-12-19),
     * enchants as raw bytes, quiver and score), then the id restamped to the upgrade's, since the carry copied the base's.
     * The name and lore are the upgrade's, rebuilt from its definition.
     */
    public static ItemStack upgrade(ItemStack base, ToolDefinition into, AdapterContext adapters) {
        ItemStack fresh = remint(base, into, adapters);
        fresh.editMeta(meta -> meta.getPersistentDataContainer().set(adapters.keys().toolId,
                org.bukkit.persistence.PersistentDataType.STRING, into.id()));
        return fresh;
    }
}
