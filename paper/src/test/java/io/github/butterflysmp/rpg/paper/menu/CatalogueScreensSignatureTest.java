package io.github.butterflysmp.rpg.paper.menu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K4's GUARANTEES THAT NEED A SERVER TO SEE, read from the source instead (a Menu cannot be built without one, and there
 * is no MockBukkit). Bodies are bounded structurally (declaration to the next member), never by a line count. Each test names its
 * rule. The framework's own guards these rely on are {@code MenuNavigationSignatureTest.aDepartingMenuIsInertToClicksAndDrags}
 * (every click cancelled FIRST, before routing) and {@code Menu.handleDrag}'s refusal of any slot not in inputSlots.
 */
class CatalogueScreensSignatureTest {

    private static final Path MENU = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "menu");

    private static String read(String file) throws IOException {
        return Files.readString(MENU.resolve(file)).replace("\r\n", "\n");
    }

    /** The member declared by {@code signature}, up to the next member's annotation or javadoc. */
    private static String body(String src, String signature) {
        int start = src.indexOf(signature);
        assertTrue(start >= 0, "declared: " + signature);
        int end = src.length();
        for (String next : new String[] {"\n    @EventHandler", "\n    /**", "\n    @Override"}) {
            int at = src.indexOf(next, start + signature.length());
            if (at >= 0) end = Math.min(end, at);
        }
        return src.substring(start, end);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    /**
     * DISPLAY ONLY: both screens declare no input slot and refuse every cursor, and neither gives an item: no give, no
     * addItem, no cursor write, no returned slot.
     */
    @Test
    void bothScreensAreDisplayOnly_byTheFrameworksGuards() throws IOException {
        for (String file : new String[] {"CatalogueMenu.java", "CatalogueDetailMenu.java"}) {
            String src = read(file);
            assertTrue(body(src, "protected Set<Integer> inputSlots()").contains("return Set.of();"),
                    file + ": no input slot, so every drag is refused");
            assertTrue(body(src, "protected boolean acceptsInput(ItemStack cursor)").contains("return false;"),
                    file + ": no cursor is accepted");
            for (String gives : new String[] {"MenuSafety.give", "addItem(", "setItemOnCursor", "returnedSlots"}) {
                assertEquals(0, count(src, gives), file + " never gives an item: " + gives);
            }
        }
    }

    /** Clicking an undiscovered entry does nothing: the click returns before any screen is opened. */
    @Test
    void clickingAnUndiscoveredEntry_doesNothing() throws IOException {
        String click = body(read("CatalogueMenu.java"), "protected void onClick(MenuClick click)");
        int guard = click.indexOf("if (!discovered().contains(entry.id())) return;");
        int detail = click.indexOf("new CatalogueDetailMenu(");
        assertTrue(guard >= 0 && detail >= 0, "both present");
        assertTrue(guard < detail, "the undiscovered return comes before the detail opens");
    }

    /** A discovered entry is the item's own preview, by the function the Recipe Book previews with; "???" otherwise. */
    @Test
    void aDiscoveredEntryIsThePreview_andAnUndiscoveredOneIsQuestionMarks() throws IOException {
        String icon = body(read("CatalogueMenu.java"), "private ItemStack iconFor(CatalogueEntry entry, boolean isDiscovered)");
        assertEquals(1, count(icon, "GearItems.mint(def, adapters)"), "the one preview function");
        assertTrue(read("RecipeBrowserMenu.java").contains("GearItems.mint(claimed.get(), adapters)"),
                "control: it IS the function the Recipe Book previews with");
        assertTrue(icon.contains("MenuIcons.line(\"???\", NamedTextColor.GRAY)"), "the undiscovered name, gray");
        // F3 (Ben, 2026-12-03): its dye by its rarity, its lore the footer then "Undiscovered" (CatalogueRarityDyeTest).
        assertTrue(icon.contains("undiscoveredDye(entry.rarity())"), "the undiscovered icon, by its rarity");
        assertTrue(icon.contains("undiscoveredLore("), "the undiscovered lore");
        assertTrue(read("CatalogueMenu.java").contains("lore.add(MenuIcons.line(\"Undiscovered\", NamedTextColor.DARK_GRAY));"),
                "\"Undiscovered\", dark gray, still");
    }

    /**
     * The detail's recipe is drawn by the Recipe Book's own writer, never a copy; an item with neither a crafting nor a
     * smithing recipe gets NOTHING more (Ben: "5. B").
     */
    @Test
    void theRecipeIsTheRecipeBooksWriter_andALootOnlyItemShowsNothingMore() throws IOException {
        String how = body(read("CatalogueDetailMenu.java"),
                "private Optional<ItemStack> howToGet(GearDefinition def, Catalogue catalogue)");
        assertEquals(1, count(how, "IngredientLore.of(crafted.get())"), "the crafting recipe, by IngredientLore.of");
        assertEquals(1, count(how, "IngredientLore.ofLabels("), "the smithing inputs, by the same writer");
        assertTrue(how.contains("catalogue.smithingFor(def.id()).map("), "and otherwise empty: smithingFor's empty");
        // Anchored on the CODE that would write the header, not the bare word: this file's javadoc names "Needs:" in prose.
        assertEquals(0, count(read("CatalogueDetailMenu.java"), "Component.text(\"Needs:\""),
                "no second copy of the writer");
        assertEquals(1, count(read("IngredientLore.java"), "Component.text(\"Needs:\""),
                "control: the needle finds the one writer's header");
    }

    /** The detail's Back carries the list's page and filters back unchanged. */
    @Test
    void backFromTheDetail_keepsThePageAndTheFilters() throws IOException {
        String click = body(read("CatalogueDetailMenu.java"), "protected void onClick(MenuClick click)");
        assertTrue(click.contains("new CatalogueMenu(viewer, adapters, recipes, hub, back)"),
                "the list reopens on the View it was left on");
        String list = body(read("CatalogueMenu.java"), "protected void onClick(MenuClick click)");
        assertTrue(list.contains("View back = view;"), "the list hands the detail its current View");
    }

    /** /catalogue and the hub's button open the same screen. */
    @Test
    void theCommandAndTheHubButton_openTheSameScreen() throws IOException {
        assertTrue(read("NexusScreens.java").contains("case CATALOGUE -> new CatalogueMenu(player, adapters, recipes, hub);"));
        assertTrue(body(read("NexusMenu.java"), "protected void onClick(MenuClick click)")
                .contains("new CatalogueMenu(viewer, adapters, recipes,"));
    }
}
