package io.github.butterflysmp.rpg.core.catalogue;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * THE DISCOVERY RULE, PURE (the seat's brief K3, 2026-12-03; Ben: "2. yes", keep "???" until he has held it).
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
