package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.recipe.RecipeDefinition;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.RecipeLoader;
import io.github.butterflysmp.rpg.paper.content.RecipeRegistrar;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PLAYER'S OWN GRID SHOWS NO RESULT FOR A RECIPE OF OURS THAT MUST BE MINTED (the seat's ruling (b), 2026-12-06).
 *
 * <p>The boot of {@code becb6359} (GATE-slingshot R0h) logged the registrar's WARN: the Slingshot's 2x2 recipe can be made
 * in the player's own 2x2 grid, which does not mint, so it would hand over a plain stick and consume the string and leather.
 * The rule is on the SURFACE, for every recipe of ours, never the slingshot's id: in the player's own grid
 * ({@code InventoryType.CRAFTING}, READ: a crafting container of fewer than 9 slots), such a recipe shows nothing; at a
 * table ({@code WORKBENCH}, which is also what our own menu's commit fires) and in a Crafter ({@code CRAFTER}, its own
 * guard) it is unchanged.
 */
class OwnGridCraftTest {

    private static final String OURS = "rpg";

    private static Logger quiet() {
        Logger log = Logger.getLogger("OwnGridCraftTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static File content(String dir) {
        return new File("src/main/resources/content/" + dir);
    }

    private static List<RecipeDefinition> recipes() {
        return List.copyOf(new RecipeLoader(quiet()).loadAll(content("recipes")).all());
    }

    private static CraftResultIndex claims() {
        Logger log = quiet();
        List<GearDefinition> all = new ArrayList<>(new WeaponLoader(log).loadAll(content("weapons")).all());
        all.addAll(new ShieldLoader(log).loadAll(content("shields")).all());
        all.addAll(new ArmorLoader(log).loadAll(content("armor")).all());
        all.addAll(new ToolLoader(log).loadAll(content("tools")).all());
        return CraftResultIndex.build(all, recipes(), problem -> { });
    }

    private static final CraftResultIndex CLAIMS = claims();
    private static final NamespacedKey SLINGSHOT = new NamespacedKey(OURS, "slingshot");

    @Test
    void thePlayersOwnGridShowsNoResultForAMintedRecipeOfOurs() {
        assertTrue(OwnGridCraft.showsNoResult(true, SLINGSHOT, OURS, CLAIMS));
        // Every recipe of ours that mints, not the slingshot's id: the Flint Staff's too (a 3-tall recipe can never be
        // in this grid, but the rule does not ask the shape).
        assertTrue(OwnGridCraft.showsNoResult(true, new NamespacedKey(OURS, "flint_staff"), OURS, CLAIMS));
    }

    @Test
    void everySurfaceThatMintsTodayIsUnchanged() {
        assertFalse(OwnGridCraft.showsNoResult(false, SLINGSHOT, OURS, CLAIMS),
                "a table, and our own menu's commit (a vanilla 3x3 CraftingMenu: WORKBENCH, READ)");
        assertFalse(OwnGridCraft.showsNoResult(false, SLINGSHOT, OURS, CLAIMS),
                "the Crafter answers its own guard, which refuses the same recipes");
    }

    @Test
    void aRecipeThatIsNotOursOrMintsNothingIsLeftAlone() {
        assertFalse(OwnGridCraft.showsNoResult(true, NamespacedKey.minecraft("torch"), OURS, CLAIMS),
                "vanilla's recipes are vanilla's");
        // ANOTHER NAMESPACE WITH ONE OF OUR RECIPE NAMES: only the namespace tells it apart. Mutation MH3 (2026-12-06)
        // removed the namespace check and stayed green against the torch row above, which no gear claims anyway.
        assertFalse(OwnGridCraft.showsNoResult(true, new NamespacedKey("someplugin", "slingshot"), OURS, CLAIMS),
                "a recipe named slingshot in another plugin's namespace is not ours");
        assertFalse(OwnGridCraft.showsNoResult(true, new NamespacedKey(OURS, "no_such_recipe"), OURS, CLAIMS),
                "ours by namespace but claimed by no gear: nothing to mint, nothing to refuse");
        assertFalse(OwnGridCraft.showsNoResult(true, null, OURS, CLAIMS), "an unkeyed recipe");
    }

    /** The Crafter's guard and this rule ask ONE predicate, so the two surfaces cannot disagree on which recipes are ours. */
    @Test
    void theCrafterAndTheOwnGridShareOnePredicate() throws IOException {
        assertTrue(OwnGridCraft.mintedRecipeOfOurs(SLINGSHOT, OURS, CLAIMS));
        assertFalse(OwnGridCraft.mintedRecipeOfOurs(NamespacedKey.minecraft("torch"), OURS, CLAIMS));
        String listeners = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/listener/RpgListeners.java"),
                StandardCharsets.UTF_8).replace("\r", "").replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(listeners.contains("if (OwnGridCraft.mintedRecipeOfOurs(RecipeProbe.keyOf(event.getRecipe()),"),
                "the Crafter's guard");
        assertTrue(listeners.contains("if (OwnGridCraft.showsNoResult(event.getInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING,"),
                "the prepare handler, the one event that writes the own grid's result (READ: every recompute fires it)");
        int prepare = listeners.indexOf("public void onPrepareCraft(PrepareItemCraftEvent event) {");
        int rule = listeners.indexOf("if (OwnGridCraft.showsNoResult(event.getInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING,");
        int end = listeners.indexOf("\n    }\n", prepare);
        assertTrue(prepare > 0 && rule > prepare && rule < end, "inside onPrepareCraft");
        assertTrue(listeners.substring(rule, end).contains("adapters.keys().namespace(), adapters.craftResults())) {\n"
                + "            event.getInventory().setResult(null);"), "and its body clears the result");
    }

    /**
     * THE REGISTRAR NEVER WARNS ON THE SHIPPED RECIPES, so a boot is never again the first to see one. Its shape note for
     * each shipped recipe, as it would log it: a 2x2 recipe is now table-only in effect, ONE INFO line; nothing at WARN.
     */
    @Test
    void theRegistrarsShapeNoteOnEveryShippedRecipeIsNeverAWarn() {
        List<String> warns = new ArrayList<>();
        List<String> infos = new ArrayList<>();
        for (RecipeDefinition r : recipes()) {
            Optional<RecipeRegistrar.Note> note = RecipeRegistrar.shapeNote(new NamespacedKey(OURS, r.id()), r);
            note.ifPresent(n -> (n.level() == Level.INFO ? infos : warns).add(n.level() + " " + n.message()));
        }
        assertEquals(List.of(), warns);
        assertEquals(List.of("INFO Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it,"
                + " so it is made at a crafting table only."), infos, "exactly the slingshot's, and nothing else");
        assertTrue(recipes().size() >= 10, "the walk read the shipped recipes");
    }
}
