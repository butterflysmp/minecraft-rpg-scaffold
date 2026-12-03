package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

/**
 * THE CATALOGUE'S SEVEN CATEGORIES, the old game's (the seat's brief K1, 2026-12-03), in the order the list shows them.
 *
 * <p>A category is DERIVED from what an entry is, never authored: armor pieces and shields are {@link #ARMOR}; a weapon
 * is the category of its class ({@link #ofWeapon}); an accessory is {@link #ACCESSORY}; a tool is {@link #TOOL}. So a
 * new content file lands in a category with no code change.
 *
 * <p>The ORDER of the constants is the list's order (SEAT PLACEHOLDER): {@code values()} returns them as declared here,
 * and {@code CatalogueListing} sorts on that.
 */
public enum CatalogueCategory {
    ARMOR("Armor"),
    MELEE("Melee"),
    RANGED("Ranged"),
    MAGIC("Magic"),
    SUMMON("Summon"),
    ACCESSORY("Accessory"),
    TOOL("Tool");

    private final String label;

    CatalogueCategory(String label) {
        this.label = label;
    }

    /** The word the filter button shows. */
    public String label() {
        return label;
    }

    /**
     * A weapon's category, from its class. An exhaustive {@code switch} with no default arm (a {@code switch} that
     * returns a value, checked by the compiler to cover every constant), so a fifth {@link WeaponClass} is a compile
     * error here until it is given a category.
     */
    public static CatalogueCategory ofWeapon(WeaponClass weaponClass) {
        return switch (weaponClass) {
            case MELEE -> MELEE;
            case RANGER -> RANGED;
            case MAGE -> MAGIC;
            case SUMMONER -> SUMMON;
        };
    }
}
