package io.github.butterflysmp.rpg.paper.menu;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * WHERE EVERYTHING SITS ON THE RIFTS AND PYLONS SCREEN (the seat's W6, 2026-12-03). Pure, so the slots are tested
 * without a server. Every slot here is CC'S CALL, a SEAT PLACEHOLDER.
 *
 * <pre>
 *   rows 1-2   0..17  the waypoints he may use: Rifts first, then pylons (a party of 6 has at most 6 pylons and 1 Rift)
 *   row 3      18 Back to the Nexus | 21 Place my Pylon here | 23 Remove my Pylon | 26 Close | the rest filler
 * </pre>
 */
final class RiftsAndPylonsLayout {

    private RiftsAndPylonsLayout() {}

    static final int SIZE = 27;

    static final int BACK_SLOT = 18;
    static final int PLACE_SLOT = 21;
    static final int REMOVE_SLOT = 23;
    static final int CLOSE_SLOT = 26;

    /** The entry cells, top-left to bottom-right: the two rows above the footer. */
    static final List<Integer> ENTRY_SLOTS = IntStream.range(0, 18).boxed().toList();

    /** Every footer cell that is not a button. */
    static final Set<Integer> FILLER = IntStream.range(18, 27).boxed()
            .filter(s -> s != BACK_SLOT && s != PLACE_SLOT && s != REMOVE_SLOT && s != CLOSE_SLOT)
            .collect(Collectors.toUnmodifiableSet());

    /** The entry's index for a slot, or empty for a footer slot. */
    static OptionalInt entryIndexOf(int slot) {
        int i = ENTRY_SLOTS.indexOf(slot);
        return i < 0 ? OptionalInt.empty() : OptionalInt.of(i);
    }
}
