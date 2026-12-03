package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * THE FOUR FILTERS (the seat's brief K2; Ben, 2026-12-03: "Yes i want filters"): category, rarity, class and element,
 * combined by AND. Each is either "All" (empty) or one value.
 *
 * <p><b>An entry that declares no class, or no element, matches only "All" on that filter.</b> A shield is not a
 * Melee item and a tool is not Fire.
 *
 * <p><b>A filter treats a discovered and an undiscovered entry alike</b> (OPEN FOR BEN): nothing here reads discovery,
 * so a filter narrows the "???" lines exactly as it narrows the revealed ones.
 *
 * @param category empty for All
 * @param rarity   empty for All
 * @param gearClass empty for All
 * @param element  empty for All; otherwise an element id the game declares
 */
public record CatalogueFilter(Optional<CatalogueCategory> category, Optional<Rarity> rarity,
                              Optional<WeaponClass> gearClass, Optional<String> element) {

    /** Every filter on All. */
    public static final CatalogueFilter ALL =
            new CatalogueFilter(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public CatalogueFilter {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(gearClass, "gearClass");
        Objects.requireNonNull(element, "element");
    }

    /** True when {@code entry} passes all four filters. */
    public boolean matches(CatalogueEntry entry) {
        return category.map(c -> c == entry.category()).orElse(true)
                && rarity.map(r -> r == entry.rarity()).orElse(true)
                && gearClass.map(c -> entry.gearClass().equals(Optional.of(c))).orElse(true)
                && element.map(e -> entry.element().equals(Optional.of(e))).orElse(true);
    }

    /** The entries of {@code listing} this filter passes, in the listing's order. */
    public List<CatalogueEntry> apply(List<CatalogueEntry> listing) {
        List<CatalogueEntry> out = new ArrayList<>();
        for (CatalogueEntry entry : listing) if (matches(entry)) out.add(entry);
        return List.copyOf(out);
    }

    public CatalogueFilter withCategory(Optional<CatalogueCategory> value) {
        return new CatalogueFilter(value, rarity, gearClass, element);
    }

    public CatalogueFilter withRarity(Optional<Rarity> value) {
        return new CatalogueFilter(category, value, gearClass, element);
    }

    public CatalogueFilter withGearClass(Optional<WeaponClass> value) {
        return new CatalogueFilter(category, rarity, value, element);
    }

    public CatalogueFilter withElement(Optional<String> value) {
        return new CatalogueFilter(category, rarity, gearClass, value);
    }

    /** The category choices, All first: All and the seven, in the list's order. */
    public static List<Optional<CatalogueCategory>> categoryChoices() {
        return withAll(List.of(CatalogueCategory.values()));
    }

    /** The rarity choices, All first: All and every rarity the game declares, lowest first. */
    public static List<Optional<Rarity>> rarityChoices() {
        return withAll(List.of(Rarity.values()));
    }

    /** The class choices, All first: All, Melee, Ranger, Mage, Summoner. */
    public static List<Optional<WeaponClass>> classChoices() {
        return withAll(List.of(WeaponClass.values()));
    }

    /** The element choices, All first: All and {@code declared}, the element ids the game declares, in that order. */
    public static List<Optional<String>> elementChoices(List<String> declared) {
        return withAll(declared);
    }

    /**
     * The choice {@code steps} away from {@code current} in {@code choices}, wrapping at both ends: +1 is a left click
     * (next), -1 a right click (previous). A current value not in the list (an element that left the content) starts
     * from All.
     */
    public static <T> Optional<T> step(List<Optional<T>> choices, Optional<T> current, int steps) {
        if (choices.isEmpty()) return Optional.empty();
        int at = Math.max(0, choices.indexOf(current));
        int size = choices.size();
        return choices.get(Math.floorMod(at + steps, size));
    }

    private static <T> List<Optional<T>> withAll(List<T> values) {
        List<Optional<T>> out = new ArrayList<>(values.size() + 1);
        out.add(Optional.empty());
        for (T v : values) out.add(Optional.of(v));
        return List.copyOf(out);
    }
}
