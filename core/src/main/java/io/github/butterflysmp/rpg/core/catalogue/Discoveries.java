package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.weapon.Rarity;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * THE DISCOVERY RULE, PURE (the seat's brief K3, 2026-12-03; Ben: "2. yes", keep "???" until he has held it).
 *
 * <p><b>2026-12-17, Ben: "all common, uncommon, and rare items come prediscovered in the catalogue".</b> The "???"
 * until held now applies only to EPIC, LEGENDARY and EXOTIC gear. A COMMON, UNCOMMON or RARE entry reads as discovered
 * for every player ({@link #isPreDiscovered}), derived when read from its rarity; nothing is written to his file for it.
 * What he HOLDS is still recorded exactly as before, whatever its rarity, by {@link #newlyDiscovered}.
 *
 * <p>An item in his possession discovers its gear when it carries a gear id that the Catalogue LISTS and he has not
 * discovered yet. Everything else discovers nothing:
 * <ul>
 *   <li>an unminted vanilla item carries no id;</li>
 *   <li>a dev item is never listed ({@link CatalogueListing#isDevItem});</li>
 *   <li>an id no registry knows is not listed.</li>
 * </ul>
 * The caller reads the id off the item; this decides.
 */
public final class Discoveries {

    private Discoveries() {}

    /**
     * TRUE FOR A RARITY EVERY PLAYER'S CATALOGUE SHOWS AS DISCOVERED BEFORE HE HOLDS IT (Ben, 2026-12-17: "all common,
     * uncommon, and rare items come prediscovered in the catalogue"). The three rarities are named HERE and nowhere
     * else. An exhaustive switch with no default arm (a {@code switch} expression over an enum must cover every
     * constant), so a seventh rarity is a compile error until someone decides it.
     */
    public static boolean isPreDiscovered(Rarity rarity) {
        return switch (rarity) {
            case COMMON, UNCOMMON, RARE -> true;
            case EPIC, LEGENDARY, EXOTIC -> false;
        };
    }

    /** The ids of {@code listing} that every player has discovered by {@link #isPreDiscovered}, whatever he has held. */
    public static Set<String> preDiscovered(List<CatalogueEntry> listing) {
        Set<String> ids = new HashSet<>();
        for (CatalogueEntry e : listing) if (isPreDiscovered(e.rarity())) ids.add(e.id());
        return Set.copyOf(ids);
    }

    /**
     * The id {@code carried} newly discovers, or empty.
     *
     * @param carried    the gear id on the item, empty for an item that carries none
     * @param listed     every id the Catalogue lists
     * @param discovered what he has discovered already
     */
    public static Optional<String> newlyDiscovered(Optional<String> carried, Set<String> listed, Set<String> discovered) {
        return carried.filter(listed::contains).filter(id -> !discovered.contains(id));
    }

    /** How many of {@code shown} he has discovered: the {@code x} of "Discovered x / y", where y is shown's size. */
    public static int discoveredAmong(List<CatalogueEntry> shown, Set<String> discovered) {
        int n = 0;
        for (CatalogueEntry e : shown) if (discovered.contains(e.id())) n++;
        return n;
    }
}
