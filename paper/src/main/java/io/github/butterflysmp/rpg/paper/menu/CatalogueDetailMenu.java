package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.catalogue.Catalogue;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * ONE DISCOVERED ENTRY'S DETAIL (the seat's brief K4, 2026-12-03): the item's preview and how to get it. Display only,
 * by the framework's guards, as the list is.
 *
 * <ul>
 *   <li><b>A crafted item:</b> its recipe, by the Recipe Book's own renderer ({@code IngredientLore.of}, one writer,
 *       not a copy), for the first crafting recipe in the Recipe Book's catalogue that mints this gear.</li>
 *   <li><b>A netherite piece made at the smithing table:</b> its three inputs from {@code content/smithing.yml},
 *       through the same writer (SEAT PLACEHOLDER).</li>
 *   <li><b>Anything else, a loot-only item:</b> NOTHING more (Ben: "5. B").</li>
 * </ul>
 *
 * <p>Back returns to the list on the page and with the filters it was opened from.
 */
final class CatalogueDetailMenu extends Menu {

    private final AdapterContext adapters;
    private final RecipeCatalogue recipes;
    private final Supplier<Menu> hub;
    private final CatalogueMenu.View back;
    private final String id;

    CatalogueDetailMenu(Player viewer, AdapterContext adapters, RecipeCatalogue recipes, Supplier<Menu> hub,
                        CatalogueMenu.View back, String id) {
        super(viewer, CatalogueLayout.DETAIL_SIZE, MenuIcons.line("Catalogue", NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.recipes = recipes;
        this.hub = hub;
        this.back = back;
        this.id = id;
        render();
    }

    @Override
    protected Set<Integer> inputSlots() {
        return Set.of();
    }

    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        return false;
    }

    @Override
    protected void onClick(MenuClick click) {
        if (click.slot() == CatalogueLayout.DETAIL_CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (click.slot() == CatalogueLayout.DETAIL_BACK_SLOT) {
            adapters.scheduler().onEntity(viewer,
                    () -> new CatalogueMenu(viewer, adapters, recipes, hub, back).open());
        }
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty.
    }

    private void render() {
        for (int slot = 0; slot < CatalogueLayout.DETAIL_SIZE; slot++) getInventory().setItem(slot, MenuIcons.filler());
        Optional<Catalogue> catalogue = adapters.catalogue().get();
        Optional<GearDefinition> def = catalogue.flatMap(c -> c.definition(id));
        def.ifPresent(d -> getInventory().setItem(CatalogueLayout.DETAIL_PREVIEW_SLOT, GearItems.mint(d, adapters)));
        def.flatMap(d -> howToGet(d, catalogue.get()))
                .ifPresent(icon -> getInventory().setItem(CatalogueLayout.DETAIL_HOW_SLOT, icon));
        getInventory().setItem(CatalogueLayout.DETAIL_BACK_SLOT, MenuIcons.back(Material.ARROW, "the Catalogue"));
        getInventory().setItem(CatalogueLayout.DETAIL_CLOSE_SLOT, MenuIcons.close());
    }

    /** The recipe icon, the smithing icon, or empty for an item with neither: a loot-only item shows nothing more. */
    private Optional<ItemStack> howToGet(GearDefinition def, Catalogue catalogue) {
        Optional<Recipe> crafted = craftingRecipeFor(def.id());
        if (crafted.isPresent()) {
            return Optional.of(MenuIcons.icon(Material.CRAFTING_TABLE, MenuIcons.name("Crafting recipe"),
                    IngredientLore.of(crafted.get())));
        }
        return catalogue.smithingFor(def.id()).map(upgrade -> MenuIcons.icon(Material.SMITHING_TABLE,
                MenuIcons.name("Smithing table"), IngredientLore.ofLabels(smithingLabels(upgrade, catalogue))));
    }

    /** The first crafting recipe in the Recipe Book's catalogue whose result mints gear {@code gearId}. */
    private Optional<Recipe> craftingRecipeFor(String gearId) {
        for (RecipeCatalogue.Entry entry : recipes.entries()) {
            Recipe recipe = recipes.resolve(entry);
            if (recipe == null) continue;
            GearDefinition claimed = RecipeProbe.claimedBy(recipe, adapters);
            if (claimed != null && claimed.id().equals(gearId)) return Optional.of(recipe);
        }
        return Optional.empty();
    }

    /** The three inputs, in the table's order: template, the base gear by its own name, the addition. */
    static List<String> smithingLabels(SmithingUpgrades.Upgrade upgrade, Catalogue catalogue) {
        String base = catalogue.definition(upgrade.base()).map(GearDefinition::displayName)
                .orElse(materialLabel(upgrade.base()));
        return List.of(materialLabel(upgrade.template()), base, materialLabel(upgrade.addition()));
    }

    /** A material token as the "Needs:" lines write a material; the token itself if no material has that name. */
    static String materialLabel(String token) {
        Material m = Material.matchMaterial(token);
        return m == null ? token : IngredientLore.pretty(m);
    }
}
