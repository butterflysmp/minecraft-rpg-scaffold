package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * THE CATALOGUE'S LISTING, ONE PURE FUNCTION (the seat's brief K1, 2026-12-03): every piece of gear the game declares,
 * as {@link CatalogueEntry} lines, in the list's order.
 *
 * <p>The caller passes every definition from the five registries (weapons, armor, shields, tools, accessories); this
 * keeps each that is not a dev item and derives its line. Nothing names a gear id, so a new content file appears in the
 * list with no code change.
 *
 * <p><b>A dev item is never listed.</b> Only an accessory carries the mark ({@code dev_item: true}); off a dev server
 * the loader does not register one at all, and on a dev server this drops it.
 */
public final class CatalogueListing {

    private CatalogueListing() {}

    /**
     * THE ORDER (SEAT PLACEHOLDER): by category in {@link CatalogueCategory}'s order, then rarity ascending, then name
     * ignoring case, then id, so two entries never tie and two boots agree.
     */
    public static final Comparator<CatalogueEntry> ORDER = Comparator
            .comparing(CatalogueEntry::category)
            .thenComparing(CatalogueEntry::rarity)
            .thenComparing(e -> e.name().toLowerCase(Locale.ROOT))
            .thenComparing(CatalogueEntry::id);

    /** Every listed entry of {@code definitions}, in {@link #ORDER}. */
    public static List<CatalogueEntry> of(Iterable<? extends GearDefinition> definitions) {
        List<CatalogueEntry> out = new ArrayList<>();
        for (GearDefinition def : definitions) {
            if (isDevItem(def)) continue;
            out.add(entryOf(def));
        }
        out.sort(ORDER);
        return List.copyOf(out);
    }

    /**
     * True for a definition that is never listed: an accessory or (S11, 2026-12-06) a weapon marked {@code dev_item}.
     */
    public static boolean isDevItem(GearDefinition def) {
        return def instanceof AccessoryDefinition accessory && accessory.devItem()
                || def instanceof io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon && weapon.devItem();
    }

    /**
     * One definition's line. A {@code switch} over the five kinds of the sealed {@link GearDefinition} (a sealed type
     * lists every class that may implement it, so the compiler can check a {@code switch} covers them all): a sixth kind
     * is a compile error here until it is given a category.
     */
    static CatalogueEntry entryOf(GearDefinition def) {
        CatalogueCategory category = switch (def) {
            case WeaponDefinition weapon -> CatalogueCategory.ofWeapon(weapon.weaponClass());
            case ArmorDefinition armor -> CatalogueCategory.ARMOR;
            case ShieldDefinition shield -> CatalogueCategory.ARMOR;
            case ToolDefinition tool -> CatalogueCategory.TOOL;
            case AccessoryDefinition accessory -> CatalogueCategory.ACCESSORY;
        };
        return new CatalogueEntry(def.id(), def.displayName(), def.rarity(), category, classOf(def), def.gearElement());
    }

    /**
     * The class a definition DECLARES (READ 2026-12-03): a weapon's {@code class} (required), and an Artifact's
     * {@code class} (an accessory declares none; an Artifact's class is listed, though since 2026-12-20 it gates nothing). Armor, shields and tools declare no class.
     */
    static Optional<WeaponClass> classOf(GearDefinition def) {
        return switch (def) {
            case WeaponDefinition weapon -> Optional.of(weapon.weaponClass());
            case AccessoryDefinition accessory -> Optional.ofNullable(accessory.accessoryClass());
            case ArmorDefinition armor -> Optional.empty();
            case ShieldDefinition shield -> Optional.empty();
            case ToolDefinition tool -> Optional.empty();
        };
    }
}
