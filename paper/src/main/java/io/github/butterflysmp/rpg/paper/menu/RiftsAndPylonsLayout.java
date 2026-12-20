package io.github.butterflysmp.rpg.paper.menu;

import java.util.ArrayList;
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
 *   rows 1-2   0..17  his bed when he has one (Ben, 2026-12-19: "First in the list"), then the waypoints he may use:
 *                     Rifts first, then pylons (a party of 6 has at most 6 pylons and 1 Rift)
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

    /**
     * What one entry cell holds: his bed, or the waypoint at {@code waypoint} in the service's list (the Rift first, then
     * pylons). A {@code record} is a small class whose fields are fixed at construction, with equals written for it.
     */
    record Entry(boolean bed, int waypoint) {
        static final Entry BED = new Entry(true, -1);
    }

    /**
     * THE ORDER OF THE ENTRIES (Ben, 2026-12-19, of his bed: "First in the list"): his bed, when he has one, then each of
     * the {@code waypoints} he may use, in the service's order; as many as there are cells, the rest not shown.
     */
    static List<Entry> order(boolean hasBed, int waypoints) {
        List<Entry> out = new ArrayList<>();
        if (hasBed) out.add(Entry.BED);
        for (int i = 0; i < waypoints && out.size() < ENTRY_SLOTS.size(); i++) out.add(new Entry(false, i));
        return out;
    }
}
