package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueCategory;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K1 OVER THE SHIPPED CONTENT (the seat's brief, 2026-12-03): the Catalogue's count is PROVED FROM THE FILES, so a new
 * content file appears in the list with no code change.
 *
 * <p>Two instruments that share nothing: the five loaders, and a count of the {@code display_name:} lines in the five
 * content folders (every gear definition carries exactly one: a weapon, shield and accessory file one each, an armor
 * tier one per piece, a tool file one per tool). Each is checked against the other, so a loader that silently drops a
 * file, or a file shape the line count misreads, fails here instead of agreeing with itself.
 */
class CatalogueShippedContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final List<String> FOLDERS = List.of("weapons", "armor", "shields", "tools", "accessories");
    private static final Pattern DISPLAY_NAME = Pattern.compile("(?m)^\\s*display_name:");
    private static final Pattern DEV_ITEM = Pattern.compile("(?m)^dev_item:\\s*true\\s*(#.*)?$");

    private static Logger quiet() {
        Logger q = Logger.getLogger("CatalogueShippedContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        return q;
    }

    /** Every definition of the five kinds, as the server loads them. {@code devServer}: whether dev items register. */
    private static List<GearDefinition> loadedGear(boolean devServer) {
        Logger q = quiet();
        File c = CONTENT.toFile();
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(new WeaponLoader(q).loadAll(new File(c, "weapons")).all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0, enchants::find, devServer)
                .loadAll(new File(c, "accessories"), id -> false).all());
        return gear;
    }

    /** The second instrument: occurrences of {@code pattern} across every .yml file of the five folders. */
    private static int countInFiles(Pattern pattern) throws IOException {
        int n = 0;
        for (String folder : FOLDERS) {
            try (Stream<Path> files = Files.list(CONTENT.resolve(folder))) {
                for (Path f : files.filter(p -> p.toString().endsWith(".yml")).toList()) {
                    n += (int) pattern.matcher(Files.readString(f)).results().count();
                }
            }
        }
        return n;
    }

    /**
     * The count, from the files: every definition the loaders load is one {@code display_name:} line, and the list is
     * that count less the files that declare {@code dev_item: true}. On a dev server, where dev items register.
     */
    @Test
    void theListingCount_isTheFilesCount_lessTheDevItems() throws IOException {
        int declared = countInFiles(DISPLAY_NAME);
        int dev = countInFiles(DEV_ITEM);
        List<GearDefinition> loaded = loadedGear(true);

        assertEquals(declared, loaded.size(), "control: the loaders load one definition per display_name line");
        assertTrue(dev > 0, "control: the dev pattern finds the shipped dev items");
        assertEquals(declared - dev, CatalogueListing.of(loaded).size(), "listed: every definition but the dev items");
    }

    /** Off a dev server a dev item is not registered at all, and the list is the same. */
    @Test
    void offADevServer_theListIsTheSame() {
        assertEquals(CatalogueListing.of(loadedGear(true)), CatalogueListing.of(loadedGear(false)));
    }

    /** No listed entry is a dev item, and every listed id is unique. */
    @Test
    void noListedEntryIsADevItem_andEveryIdIsUnique() {
        List<GearDefinition> loaded = loadedGear(true);
        List<String> devIds = loaded.stream().filter(CatalogueListing::isDevItem).map(GearDefinition::id).toList();
        List<CatalogueEntry> listed = CatalogueListing.of(loaded);
        assertTrue(listed.stream().noneMatch(e -> devIds.contains(e.id())), "a dev item is listed");
        assertEquals(listed.size(), listed.stream().map(CatalogueEntry::id).distinct().count(), "an id listed twice");
    }

    /**
     * The categories the shipped content fills, printed so the report can quote them. Every category but none must
     * hold something: a category with nothing in it would be a filter value that always shows an empty list.
     */
    @Test
    void everyCategoryHoldsShippedGear() {
        Map<CatalogueCategory, Integer> per = new EnumMap<>(CatalogueCategory.class);
        for (CatalogueEntry e : CatalogueListing.of(loadedGear(true))) per.merge(e.category(), 1, Integer::sum);
        System.out.println("CATALOGUE per category: " + per);
        for (CatalogueCategory c : CatalogueCategory.values()) {
            assertTrue(per.getOrDefault(c, 0) > 0, c + " holds no shipped gear");
        }
    }
}
