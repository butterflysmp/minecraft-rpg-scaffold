package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * The shipped content as the Catalogue sees it, for tests outside this package (the gate's arithmetic): every gear
 * definition the five loaders load on a dev server, and the listing of them. One place, so the gate's figures and
 * {@link CatalogueShippedContentTest}'s count come from one load.
 */
public final class CatalogueShippedContent {

    private CatalogueShippedContent() {}

    /** Every definition of the five kinds, loaded from {@code src/main/resources/content} as a dev server loads them. */
    public static List<GearDefinition> gear() {
        Logger q = Logger.getLogger("CatalogueShippedContent-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(new WeaponLoader(q).loadAll(new File(c, "weapons")).all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0, enchants::find, true)
                .loadAll(new File(c, "accessories"), id -> false).all());
        return gear;
    }

    /** The Catalogue's listing of the shipped content, in its order. */
    public static List<CatalogueEntry> listing() {
        return CatalogueListing.of(gear());
    }
}
