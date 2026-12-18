package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueCategory;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueFilter;
import io.github.butterflysmp.rpg.core.catalogue.Discoveries;
import io.github.butterflysmp.rpg.core.weapon.PageMath;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.catalogue.Catalogue;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.RarityColors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/**
 * THE CATALOGUE'S LIST (the seat's brief K4, 2026-12-03; Ben: "1. Items only for now 2. yes 3. Not at all 4. Yes i
 * want filters 5. B 6. Yes that's how you open it, no no level requirement").
 *
 * <p><b>DISPLAY ONLY, by the framework's own guards:</b> {@code Menu.handleClick} cancels every click FIRST, and
 * {@code handleDrag} refuses any drag touching a slot not in {@link #inputSlots}, which is empty here; {@link
 * #acceptsInput} refuses every cursor. Nothing here gives an item: no slot is returned, nothing is put on a cursor.
 *
 * <p>Paged, 45 entries a page. A DISCOVERED entry is the item's own preview, minted by {@code GearItems.mint}, the one
 * function the Recipe Book previews with. An UNDISCOVERED entry is "???" (gray) with "Undiscovered" (dark gray), the old
 * game's words, and clicking it does nothing. Four filter buttons step left (next) and right (previous) and show their
 * value; the count reads "Discovered x / y" of what the filters show.
 *
 * <p><b>2026-12-17, Ben: "all common, uncommon, and rare items come prediscovered in the catalogue".</b> "Discovered"
 * here is {@code Catalogue.discoveredBy}: what he has held, together with every COMMON, UNCOMMON and RARE entry. So
 * only an EPIC, LEGENDARY or EXOTIC entry he has not held is "???".
 */
public final class CatalogueMenu extends Menu {

    /** Where he is in the list: the page and the four filters. The detail screen carries it back unchanged. */
    record View(int page, CatalogueFilter filter) {
        static final View START = new View(0, CatalogueFilter.ALL);
    }

    /**
     * THE UNDISCOVERED ENTRY'S DYE, ONE PER RARITY (Ben, 2026-12-03: "Change the color of the dye to match the rarity"):
     * the dye nearest, by RGB distance, the colour the game already gives that rarity's name ({@code RarityColors}),
     * EXECUTED in {@code CatalogueRarityDyeTest}. SEAT PLACEHOLDER, OPEN FOR BEN. Declared HERE and nowhere else; an
     * exhaustive switch with no default arm, so a new rarity is a compile error until it is given a dye, and none falls
     * back to gray.
     */
    static Material undiscoveredDye(io.github.butterflysmp.rpg.core.weapon.Rarity rarity) {
        return switch (rarity) {
            case COMMON -> Material.WHITE_DYE;          // white FFFFFF
            case UNCOMMON -> Material.LIME_DYE;         // green 55FF55
            case RARE -> Material.BLUE_DYE;             // blue 5555FF
            case EPIC -> Material.PURPLE_DYE;           // dark purple AA00AA
            case LEGENDARY -> Material.ORANGE_DYE;      // gold FFAA00
            case EXOTIC -> Material.LIGHT_BLUE_DYE;     // aqua 55FFFF
        };
    }

    /**
     * An undiscovered entry's lore (Ben, 2026-12-03: "make sure the description shows the rarity [and] type"): the item's
     * own footer line, the line its real tooltip ends with, by the ONE function that writes it there
     * ({@code GearLore.footerLine}), then "Undiscovered" in dark gray. Nothing else: not its name, element, stats or recipe.
     */
    static List<net.kyori.adventure.text.Component> undiscoveredLore(Optional<io.github.butterflysmp.rpg.core.weapon.GearDefinition> def) {
        List<net.kyori.adventure.text.Component> lore = new java.util.ArrayList<>();
        def.ifPresent(d -> lore.add(io.github.butterflysmp.rpg.paper.weapon.GearLore.footerLine(d)));
        lore.add(MenuIcons.line("Undiscovered", NamedTextColor.DARK_GRAY));
        return List.copyOf(lore);
    }

    private final AdapterContext adapters;
    private final RecipeCatalogue recipes;
    private final Supplier<Menu> hub;
    private final Optional<Catalogue> catalogue;

    private View view;
    private List<CatalogueEntry> shown = List.of();

    public CatalogueMenu(Player viewer, AdapterContext adapters, RecipeCatalogue recipes, Supplier<Menu> hub) {
        this(viewer, adapters, recipes, hub, View.START);
    }

    CatalogueMenu(Player viewer, AdapterContext adapters, RecipeCatalogue recipes, Supplier<Menu> hub, View view) {
        super(viewer, CatalogueLayout.SIZE, MenuIcons.line("Catalogue", NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.recipes = recipes;
        this.hub = hub;
        this.catalogue = adapters.catalogue().get();
        this.view = view;
        recompute();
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
        int slot = click.slot();
        if (slot == CatalogueLayout.CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (slot == CatalogueLayout.BACK_SLOT && hub != null) {
            adapters.scheduler().onEntity(viewer, () -> hub.get().open());
            return;
        }
        if (slot == CatalogueLayout.PREV_SLOT) {
            turnTo(view.page() - 1);
            return;
        }
        if (slot == CatalogueLayout.NEXT_SLOT) {
            turnTo(view.page() + 1);
            return;
        }
        int steps = stepsFor(click.click());
        if (steps != 0 && isFilterSlot(slot)) {
            view = new View(0, stepped(view.filter(), slot, steps, elementIds()));
            recompute();
            render();
            return;
        }

        OptionalInt index = CatalogueLayout.entryIndexOf(slot);
        if (index.isEmpty()) return;                                // the count and the filler are inert
        int at = PageMath.startIndex(view.page(), CatalogueLayout.ENTRIES_PER_PAGE) + index.getAsInt();
        if (at >= shown.size()) return;                             // an empty cell on a short last page
        CatalogueEntry entry = shown.get(at);
        if (!discovered().contains(entry.id())) return;             // "???": clicking it does nothing
        View back = view;
        adapters.scheduler().onEntity(viewer,
                () -> new CatalogueDetailMenu(viewer, adapters, recipes, hub, back, entry.id()).open());
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so he never had anything in here.
    }

    // --- the filters, pure where they can be ---------------------------------------------------------------------

    /** A filter button's step for a click: a left click is next (+1), a right click previous (-1), anything else 0. */
    static int stepsFor(org.bukkit.event.inventory.ClickType click) {
        if (click.isRightClick()) return -1;
        if (click.isLeftClick()) return +1;
        return 0;
    }

    static boolean isFilterSlot(int slot) {
        return slot == CatalogueLayout.CATEGORY_SLOT || slot == CatalogueLayout.RARITY_SLOT
                || slot == CatalogueLayout.CLASS_SLOT || slot == CatalogueLayout.ELEMENT_SLOT;
    }

    /** {@code filter} with the button at {@code slot} stepped {@code steps} (+1 a left click, -1 a right click). */
    static CatalogueFilter stepped(CatalogueFilter filter, int slot, int steps, List<String> elementIds) {
        if (slot == CatalogueLayout.CATEGORY_SLOT) {
            return filter.withCategory(CatalogueFilter.step(CatalogueFilter.categoryChoices(), filter.category(), steps));
        }
        if (slot == CatalogueLayout.RARITY_SLOT) {
            return filter.withRarity(CatalogueFilter.step(CatalogueFilter.rarityChoices(), filter.rarity(), steps));
        }
        if (slot == CatalogueLayout.CLASS_SLOT) {
            return filter.withGearClass(CatalogueFilter.step(CatalogueFilter.classChoices(), filter.gearClass(), steps));
        }
        if (slot == CatalogueLayout.ELEMENT_SLOT) {
            return filter.withElement(CatalogueFilter.step(CatalogueFilter.elementChoices(elementIds), filter.element(),
                    steps));
        }
        return filter;
    }

    static String categoryLabel(Optional<CatalogueCategory> value) {
        return "Category: " + value.map(CatalogueCategory::label).orElse("All");
    }

    static String rarityLabel(Optional<Rarity> value) {
        return "Rarity: " + value.map(r -> titleCase(r.name())).orElse("All");
    }

    /** The class filter's words, the brief's: Melee, Ranger, Mage, Summoner. */
    static String classLabel(Optional<WeaponClass> value) {
        return "Class: " + value.map(c -> switch (c) {
            case MELEE -> "Melee";
            case RANGER -> "Ranger";
            case MAGE -> "Mage";
            case SUMMONER -> "Summoner";
        }).orElse("All");
    }

    static String countText(int discovered, int shown) {
        return "Discovered " + discovered + " / " + shown;
    }

    private static String titleCase(String constant) {
        String lower = constant.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    // --- state --------------------------------------------------------------------------------------------------

    private List<String> elementIds() {
        return catalogue.map(Catalogue::elementIds).orElse(List.of());
    }

    private Set<String> discovered() {
        return catalogue.map(c -> c.discoveredBy(viewer.getUniqueId())).orElse(Set.of());
    }

    private void turnTo(int requested) {
        int clamped = PageMath.clampPage(requested, shown.size(), CatalogueLayout.ENTRIES_PER_PAGE);
        if (clamped == view.page()) return;
        view = new View(clamped, view.filter());
        render();
    }

    private void recompute() {
        shown = view.filter().apply(catalogue.map(Catalogue::listing).orElse(List.of()));
        view = new View(PageMath.clampPage(view.page(), shown.size(), CatalogueLayout.ENTRIES_PER_PAGE), view.filter());
    }

    // --- render -------------------------------------------------------------------------------------------------

    private void render() {
        Set<String> found = discovered();
        int size = CatalogueLayout.ENTRIES_PER_PAGE;
        int from = PageMath.startIndex(view.page(), size);
        int to = PageMath.endIndex(view.page(), size, shown.size());
        for (int cell = 0; cell < size; cell++) {
            int at = from + cell;
            getInventory().setItem(CatalogueLayout.ENTRY_SLOTS.get(cell),
                    at < to ? iconFor(shown.get(at), found.contains(shown.get(at).id())) : null);
        }
        if (shown.isEmpty()) {
            getInventory().setItem(22, MenuIcons.icon(Material.BARRIER,
                    MenuIcons.line("Nothing matches these filters", NamedTextColor.GRAY), List.of()));
        }

        int pages = PageMath.pageCount(shown.size(), size);
        getInventory().setItem(CatalogueLayout.PREV_SLOT, view.page() > 0
                ? MenuIcons.icon(Material.ARROW, MenuIcons.name("Previous page"),
                        List.of(MenuIcons.line("Page " + PageMath.displayPage(view.page() - 1), NamedTextColor.DARK_GRAY)))
                : MenuIcons.filler());
        getInventory().setItem(CatalogueLayout.NEXT_SLOT, view.page() < pages - 1
                ? MenuIcons.icon(Material.ARROW, MenuIcons.name("Next page"),
                        List.of(MenuIcons.line("Page " + PageMath.displayPage(view.page() + 1), NamedTextColor.DARK_GRAY)))
                : MenuIcons.filler());

        getInventory().setItem(CatalogueLayout.COUNT_SLOT, MenuIcons.icon(Material.PAPER,
                MenuIcons.name(countText(Discoveries.discoveredAmong(shown, found), shown.size())),
                List.of(MenuIcons.line("Page " + PageMath.displayPage(view.page()) + " of " + pages,
                        NamedTextColor.DARK_GRAY))));

        CatalogueFilter f = view.filter();
        getInventory().setItem(CatalogueLayout.CATEGORY_SLOT, filterButton(Material.CHEST,
                MenuIcons.name(categoryLabel(f.category()))));
        getInventory().setItem(CatalogueLayout.RARITY_SLOT, filterButton(Material.AMETHYST_SHARD,
                f.rarity().map(r -> MenuIcons.name("Rarity: ").append(Component.text(titleCase(r.name()),
                        RarityColors.of(r)))).orElse(MenuIcons.name(rarityLabel(f.rarity())))));
        getInventory().setItem(CatalogueLayout.CLASS_SLOT, filterButton(Material.IRON_SWORD,
                MenuIcons.name(classLabel(f.gearClass()))));
        getInventory().setItem(CatalogueLayout.ELEMENT_SLOT, filterButton(Material.BLAZE_POWDER,
                MenuIcons.name("Element: ").append(f.element().map(this::elementName)
                        .orElse(Component.text("All")))));

        getInventory().setItem(CatalogueLayout.BACK_SLOT,
                hub != null ? MenuIcons.back(Material.ARROW, "the Nexus") : MenuIcons.filler());
        getInventory().setItem(CatalogueLayout.CLOSE_SLOT, MenuIcons.close());
    }

    /** An element's own coloured name, from its file's display_name (MiniMessage); the bare id if it has none. */
    private Component elementName(String id) {
        return adapters.elements().find(id)
                .map(e -> MiniMessage.miniMessage().deserialize(e.displayName()))
                .orElse(Component.text(id))
                .decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack filterButton(Material icon, Component name) {
        return MenuIcons.icon(icon, name, List.of(
                MenuIcons.line("Left click: next", NamedTextColor.DARK_GRAY),
                MenuIcons.line("Right click: previous", NamedTextColor.DARK_GRAY)));
    }

    /** A discovered entry: the item's own preview, with one line of chrome on top. Undiscovered: "???". */
    private ItemStack iconFor(CatalogueEntry entry, boolean isDiscovered) {
        if (!isDiscovered) {
            return MenuIcons.icon(undiscoveredDye(entry.rarity()), MenuIcons.line("???", NamedTextColor.GRAY),
                    undiscoveredLore(catalogue.flatMap(c -> c.definition(entry.id()))));
        }
        return catalogue.flatMap(c -> c.definition(entry.id()))
                .map(def -> {
                    ItemStack icon = GearItems.mint(def, adapters);
                    icon.editMeta(meta -> meta.lore(MenuIcons.chromeOver(
                            List.of(MenuIcons.line("Click for details", NamedTextColor.DARK_GRAY)), meta.lore())));
                    return icon;
                })
                .orElseGet(() -> MenuIcons.pane(MenuIcons.FILLER));
    }
}
