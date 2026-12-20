package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

import java.util.Objects;
import java.util.Optional;

/**
 * One line of the Catalogue: a piece of gear the game declares, as the list and its filters see it.
 *
 * <p>A {@code record} (a class whose fields are fixed at construction and which gets its constructor, accessors,
 * {@code equals} and {@code hashCode} written for it). Every field is derived from a gear definition by
 * {@link CatalogueListing}; nothing here is typed by hand.
 *
 * @param id          the gear id, unique across the five registries
 * @param name        the authored display name, before any colour
 * @param rarity      the gear's rarity
 * @param category    one of the seven categories
 * @param gearClass   the class the gear declares, or empty when its kind declares none (armor, shields, tools, and a
 *                    an accessory that is not an Artifact); such an entry matches only "All" on the class filter
 * @param element     the element the gear declares, or empty when its kind declares none (only a weapon declares one);
 *                    such an entry matches only "All" on the element filter
 */
public record CatalogueEntry(String id, String name, Rarity rarity, CatalogueCategory category,
                             Optional<WeaponClass> gearClass, Optional<String> element) {

    public CatalogueEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(gearClass, "gearClass");
        Objects.requireNonNull(element, "element");
    }
}
