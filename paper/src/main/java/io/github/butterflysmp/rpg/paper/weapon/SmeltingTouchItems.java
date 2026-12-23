package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.enchant.SmeltingTouch;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * SMELTING TOUCH ON THE SERVER (the seat's brief of 2026-12-21, T2 and T3). The rule is core's {@link SmeltingTouch}; this
 * class reads the server's furnace recipes once, decides whether the held tool's Smelting Touch is active, and applies the
 * pure swap to a block's captured drops and to an ore patch's payout. Every method runs on the thread that owns the event
 * (the main thread on Paper): Bukkit API is touched nowhere else.
 *
 * <p>THE EVENT, READ IN THE 26.3 SERVER JAR ({@code ServerPlayerGameMode.destroyBlock}, javap -c): the block's snapshot is
 * taken ({@code Block.getState()}) BEFORE the break, the capture list is opened, the block is removed (a container's contents
 * drop here, into the same list), its loot is dropped by {@code playerDestroy} with the held tool, the capture is closed, and
 * {@code CraftEventFactory.handleBlockDropItemEvent(block, snapshot, player, captured)} raises {@link BlockDropItemEvent}.
 * So the event still names the block TYPE (its {@link BlockDropItemEvent#getBlockState()} snapshot; {@code getBlock()} is
 * already air) and the player, whose main hand still holds the tool (the drop was made with a copy of it).
 */
public final class SmeltingTouchItems {

    private SmeltingTouchItems() {}

    /**
     * THE SERVER'S FURNACE SMELTING RECIPES, read ONCE on the main thread at enable into an immutable book: every
     * {@link FurnaceRecipe} (the smelting type; blasting and smoking are other classes) whose input is a set of materials.
     * An input two recipes name keeps the first one met (CC'S CALL 2026-12-21; the {@code conflicts} count is logged by the
     * caller). An exact-item input is skipped: a dropped block item is a plain material.
     *
     * <p><b>READ ONCE, NEVER AGAIN THIS SESSION</b> (update 7's tidy, T11; a note, no behaviour): a datapack reload
     * ({@code /minecraft:reload}) or a furnace recipe another plugin adds after our enable is NOT seen by Smelting Touch
     * until the next restart (its one caller is {@code RpgPlugin}'s enable). A block whose smelted form only such a
     * recipe names drops unsmelted until then, and a recipe removed after enable is still used.
     */
    public static Book readRecipes(Iterator<Recipe> recipes) {
        Map<String, String> byInput = new HashMap<>();
        int conflicts = 0;
        while (recipes.hasNext()) {
            if (!(recipes.next() instanceof FurnaceRecipe furnace)) continue;
            if (!(furnace.getInputChoice() instanceof RecipeChoice.MaterialChoice choice)) continue;
            String result = idOf(furnace.getResult().getType());
            for (Material input : choice.getChoices()) {
                String previous = byInput.putIfAbsent(idOf(input), result);
                if (previous != null && !previous.equals(result)) conflicts++;
            }
        }
        return new Book(new SmeltingTouch.Recipes(byInput), conflicts);
    }

    /** The book and how many inputs named two different results (the first was kept). */
    public record Book(SmeltingTouch.Recipes recipes, int conflicts) {}

    /** A material's bare lower-case key, the id the swap reads: {@code RAW_IRON -> raw_iron}. */
    static String idOf(Material material) {
        return material.getKey().getKey();
    }

    /**
     * IS SMELTING TOUCH ACTIVE ON THIS HELD ITEM: a tool of ours whose state has an enchant of the effect active at a level,
     * on a tool that enchant applies to (it names this tool, and the tool meets its {@code requires:}, the carry's question).
     */
    public static boolean active(ItemStack held, ToolRegistry tools, Collection<EnchantDefinition> enchants, Keys keys) {
        String toolId = ToolItems.toolId(held, keys).orElse(null);
        if (toolId == null) return false;
        ToolDefinition tool = tools.find(toolId).orElse(null);
        if (tool == null) return false;
        EnchantState state = EnchantItems.read(held, keys);
        EnchantRoll.Has has = EnchantRollItems.has(tool, id -> false, true);   // the carry's quantities (VanillaToolEnchantItems)
        for (EnchantDefinition d : enchants) {
            if (d.effect() != EnchantEffect.SMELTING_TOUCH) continue;
            if (SmeltingTouch.active(state.activeLevel(d.id()),
                    CarriedVanillaToolEnchants.appliesTo(d.weapons(), d.requires(), has, tool.id()))) {
                return true;
            }
        }
        return false;
    }

    /** IS THIS STACK ONE OF OURS: any key of our plugin's namespace in its PDC (our item id among them). Never smelted. */
    static boolean ours(ItemStack stack, Keys keys) {
        return stack != null && stack.hasItemMeta() && oursIn(stack.getItemMeta().getPersistentDataContainer(), keys.toolId.getNamespace());
    }

    /** {@link #ours}'s test, on the stack's container: any key in our namespace {@code ns}. */
    static boolean oursIn(org.bukkit.persistence.PersistentDataContainer pdc, String ns) {
        for (NamespacedKey k : pdc.getKeys()) {
            if (k.getNamespace().equals(ns)) return true;
        }
        return false;
    }

    /**
     * A BROKEN BLOCK'S DROPS (T2): swapped through {@link SmeltingTouch#smelt} when {@link SmeltingTouch#smelts} says so:
     * the held tool's Smelting Touch active, the block's type in {@code Tag.MINEABLE_PICKAXE} (the server's own tag), and the
     * block's snapshot not an inventory holder (a container's contents ride the same list; see {@link SmeltingTouch}).
     * Returns how many stacks changed, for the trace.
     */
    public static int onDrops(BlockDropItemEvent event, SmeltingTouch.Recipes recipes, ToolRegistry tools,
                              Collection<EnchantDefinition> enchants, Keys keys) {
        boolean active = active(event.getPlayer().getInventory().getItemInMainHand(), tools, enchants, keys);
        if (!active) return 0;
        boolean pickaxeBlock = Tag.MINEABLE_PICKAXE.isTagged(event.getBlockState().getType());
        boolean heldInventory = event.getBlockState() instanceof InventoryHolder;
        if (!SmeltingTouch.smelts(active, pickaxeBlock, heldInventory)) return 0;
        List<Item> items = event.getItems();
        List<SmeltingTouch.Drop> drops = new ArrayList<>(items.size());
        // C2 (2026-12-21): a neighbour that lost its support (a sea pickle on the stone) drops inside this same event; only
        // a drop that spawned in the mined block's own cell is its loot (core SmeltingTouch.fromMinedBlock has the reading).
        org.bukkit.block.BlockState mined = event.getBlockState();
        for (Item entity : items) {
            ItemStack stack = entity.getItemStack();
            Location at = entity.getLocation();
            boolean own = SmeltingTouch.fromMinedBlock(at.getX(), at.getY(), at.getZ(), mined.getX(), mined.getY(), mined.getZ());
            drops.add(new SmeltingTouch.Drop(idOf(stack.getType()), stack.getAmount(), ours(stack, keys), own));
        }
        List<SmeltingTouch.Drop> smelted = SmeltingTouch.smelt(drops, recipes);
        int changed = 0;
        for (int i = 0; i < items.size(); i++) {
            if (smelted.get(i).equals(drops.get(i))) continue;
            Material result = Material.matchMaterial(smelted.get(i).itemId());
            if (result == null) continue;   // a recipe result this build cannot name: the drop is left as it was
            items.get(i).setItemStack(new ItemStack(result, smelted.get(i).amount()));
            changed++;
        }
        return changed;
    }

    /**
     * AN ORE PATCH'S PAYOUT (T3): the payout item id, smelted through the same swap when the player's held tool has Smelting
     * Touch active. The payout is a plain vanilla item (iron.yml's header), never one of ours.
     */
    public static String payout(ItemStack held, String payoutItem, SmeltingTouch.Recipes recipes, ToolRegistry tools,
                                Collection<EnchantDefinition> enchants, Keys keys) {
        Material material = Material.matchMaterial(payoutItem);
        if (material == null || !active(held, tools, enchants, keys)) return payoutItem;
        return SmeltingTouch.smelt(List.of(new SmeltingTouch.Drop(idOf(material), 1, false)), recipes).get(0).itemId();
    }
}
