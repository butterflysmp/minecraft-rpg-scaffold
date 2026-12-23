package io.github.butterflysmp.rpg.core.build;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * THE BUILD SCREEN'S FOOTER LINE for an Ultimate, Active, Aspect or Fragment, in an item's {@code <Rarity> <Class> <Type>}
 * form: {@code <Element> <Class> <Kind>}, e.g. "Kinetic Melee Active" (Ben, 2026-12-21: "Full item layout").
 *
 * <ul>
 *   <li>THE ELEMENT is the thing's OWN, never the cell's (Ben, 2026-12-21: "Make it read as Kinetic", whose option read
 *       "the bottom line shows the ability's own element, not the cell's"): an ability's {@code element:}; an aspect's
 *       TARGET ability's (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN); a fragment has none (SEAT PLACEHOLDER). The caller
 *       hands it in.
 *   <li>THE CLASS is read from the pools (the seat's amendment 1, ruling 3): the pools that list the thing IN ITS ROLE
 *       (an ultimate's {@code ultimates}, an active's {@code actives}, an aspect's {@code aspects}, a fragment's
 *       {@code fragments}); kept when they all share one class, else left out ({@code null}). SEAT PLACEHOLDER
 *       2026-12-21, OPEN FOR BEN, except for Sunder's and Recall's lines, which are Ben's.
 * </ul>
 *
 * Pure: the paper side turns the ids into words and colours.
 *
 * <p>(A record is a class whose fields are fixed at construction, with their accessors written for it.)
 *
 * @param classId   the one class every listing pool has, or null
 * @param elementId the thing's own element, or null
 * @param kind      what the thing is
 */
public record BuildFooter(String classId, String elementId, Kind kind) {

    /** What the thing is, and its footer word. */
    public enum Kind {
        ULTIMATE("Ultimate"), ACTIVE("Active"), ASPECT("Aspect"), FRAGMENT("Fragment");

        private final String word;

        Kind(String word) { this.word = word; }

        public String word() { return word; }

        /** The list of a pool that names a thing of this kind. */
        List<String> listedIn(PoolDefinition pool) {
            // A switch EXPRESSION over the enum: a fifth kind does not compile until it names its list.
            return switch (this) {
                case ULTIMATE -> pool.ultimates();
                case ACTIVE -> pool.actives();
                case ASPECT -> pool.aspects();
                case FRAGMENT -> pool.fragments();
            };
        }
    }

    public BuildFooter {
        if (kind == null) throw new IllegalArgumentException("a footer needs its kind");
    }

    /** The footer of {@code id} as a {@code kind}: its own {@code element} (null for none) and the pools' one class. */
    public static BuildFooter of(Kind kind, String id, String element, Collection<PoolDefinition> pools) {
        Set<String> classes = new TreeSet<>();
        for (PoolDefinition pool : pools) {
            if (kind.listedIn(pool).contains(id)) classes.add(pool.cell().classId());
        }
        return new BuildFooter(classes.size() == 1 ? classes.iterator().next() : null, element, kind);
    }
}
