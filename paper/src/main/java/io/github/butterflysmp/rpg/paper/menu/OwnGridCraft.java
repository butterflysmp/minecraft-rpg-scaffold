package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import org.bukkit.NamespacedKey;

/**
 * THE PLAYER'S OWN CRAFTING GRID SHOWS NO RESULT FOR A RECIPE OF OURS THAT MUST BE MINTED (the seat's ruling (b),
 * 2026-12-06, after GATE-slingshot's boot of {@code becb6359} failed R0h on the registrar's warning).
 *
 * <h2>WHY THAT GRID, AND ONLY THAT GRID</h2>
 *
 * <p>A crafting table is hijacked to our {@code CraftingMenu}, which mints per craft ({@code InventoryCraft.commitCraft}).
 * The player's own 2x2 grid is vanilla's, and vanilla hands over the REGISTERED result, which is the plain material
 * ({@code RecipeRegistrar}: a Flint Staff registers a plain stick), so a 2x2 recipe of ours made there would hand over a
 * plain stick and consume its ingredients. The Slingshot's {@code " T" / "SL"} is the first shipped recipe that fits.
 *
 * <h2>WHAT TELLS THE GRIDS APART, READ (the 26.3 server jar)</h2>
 *
 * <ul>
 *   <li>{@code CraftInventory.getType}: a {@code CraftingContainer} that is a {@code CrafterBlockEntity} is
 *       {@code InventoryType.CRAFTER}; else one of 9 slots or more is {@code InventoryType.WORKBENCH}, fewer is
 *       {@code InventoryType.CRAFTING} (the player's own).</li>
 *   <li>Our menu's commit, {@code Bukkit.craftItemResult(matrix, world, player)}, builds a vanilla 3x3 {@code CraftingMenu}
 *       ({@code CraftServer.craftItemResult}, offsets 42 to 69), so its event reads {@code WORKBENCH} and this rule never
 *       touches it.</li>
 *   <li>EVERY change to the player's grid recomputes its result through {@code CraftingMenu.slotChangedCraftingGrid},
 *       which calls {@code CraftEventFactory.callPreCraftEvent} (the Bukkit {@code PrepareItemCraftEvent}) and writes THAT
 *       result into the result slot and to the client (offsets 160 to 203). A recipe-book fill is a grid change too.</li>
 *   <li>Every path that takes a result (a click, a shift-click, a number key, the drop key) asks the result slot for its
 *       item: {@code InventoryMenu.quickMoveStack} returns empty when the slot has none (offsets 19 to 22), and
 *       {@code AbstractContainerMenu.doClick} tests {@code hasItem} on each of its take arms. INFERRED from those that an
 *       empty result slot takes nothing, so nothing is consumed: ingredients are spent only when a result is taken.</li>
 * </ul>
 *
 * <p>The Crafter block refuses the same recipes in {@code RpgListeners.onCrafterCraft}; both ask
 * {@link #mintedRecipeOfOurs}, so the two surfaces cannot disagree about which recipes are ours.
 */
public final class OwnGridCraft {

    private OwnGridCraft() {}

    /**
     * A recipe in our namespace that some gear claims, so its result must be minted and a vanilla surface that cannot
     * mint must not hand it over. Null (an unkeyed recipe) is never ours.
     */
    public static boolean mintedRecipeOfOurs(NamespacedKey recipeKey, String ourNamespace, CraftResultIndex claims) {
        return recipeKey != null
                && recipeKey.getNamespace().equals(ourNamespace)
                && claims.forRecipe(recipeKey.getKey()).isPresent();
    }

    /**
     * Does this grid show no result for this recipe? {@code playersOwnGrid} is the caller's
     * {@code getType() == InventoryType.CRAFTING}: a boolean here because {@code InventoryType} cannot be initialised
     * without a server (it reads the menu registry), so a test could not name one. Every other surface: false.
     */
    public static boolean showsNoResult(boolean playersOwnGrid, NamespacedKey recipeKey, String ourNamespace,
                                        CraftResultIndex claims) {
        return playersOwnGrid && mintedRecipeOfOurs(recipeKey, ourNamespace, claims);
    }
}
