package io.github.butterflysmp.rpg.paper.selftest;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * R2 (the seat, 2026-12-01): A CLICK NAMES ITS CELL. {@code click:} matches every top-menu slot whose plain name STARTS
 * WITH the label (READ, {@code SelfTestDrivers}' CLICK arm). Until 2026-12-01 it clicked the FIRST such slot in raw order,
 * so GATE-tomes TB3's {@code "Blink"} clicked the input {@code "Blink Tome"} (slot 4) instead of the cell {@code "Blink I"}
 * (slot 10), twice, and the row read nothing. Now a label that more than one slot starts with is refused, naming every
 * slot it matched; the row is SKIPPED with that line. Pure: the driver hands the matches here.
 */
final class SelfTestClick {

    private SelfTestClick() {}

    /** One slot the label matched: its raw index and its plain name. */
    record Match(int raw, String name) {}

    /**
     * Whether a slot answers {@code click: "<label>"}: its visible plain name starts with the label, or its menu-given
     * selftest name does (the seat's amendment 1, ruling 2, 2026-12-21; {@code Menu.selftestName}). With no selftest name
     * this is exactly the old {@code startsWith}.
     */
    static boolean matches(String visible, Optional<String> selftestName, String label) {
        return visible.startsWith(label) || selftestName.map(n -> n.startsWith(label)).orElse(false);
    }

    /** The refusal for an ambiguous label, or empty for zero or one match (zero is the driver's own "no slot" refusal). */
    static Optional<String> ambiguity(String label, List<Match> matches) {
        if (matches.size() < 2) return Optional.empty();
        return Optional.of("click \"" + label + "\" is ambiguous: it matches "
                + matches.stream().map(m -> "slot " + m.raw() + " \"" + m.name() + "\"").collect(Collectors.joining(", "))
                + "; name the cell by its whole text");
    }
}
