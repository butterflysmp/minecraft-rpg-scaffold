package io.github.butterflysmp.rpg.paper.menu;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * WHERE EVERYTHING SITS ON THE CATALOGUE'S TWO SCREENS (the seat's brief K4, 2026-12-03). Pure, so the slots are
 * tested without a server. Every slot here is a SEAT PLACEHOLDER.
 *
 * <h2>THE LIST (54 slots)</h2>
 *
 * <pre>
 *   rows 1-5   0..44  the entries, 45 to a page
 *   row 6      45 previous page | 46 Category | 47 Rarity | 48 Class | 49 Discovered x / y |
 *              50 Element | 51 Back to the Nexus | 52 Close | 53 next page
 * </pre>
 *
 * <h2>THE DETAIL (27 slots)</h2>
 *
 * <pre>
 *   11 the item's preview | 15 how to get it (a recipe, or nothing) | 18 Back to the Catalogue | 26 Close
 * </pre>
 */
final class CatalogueLayout {

    private CatalogueLayout() {}

    // --- the list ---------------------------------------------------------------------------------------------------

    static final int SIZE = 54;
    static final int FOOTER_START = 45;

    static final int PREV_SLOT = 45;
    static final int CATEGORY_SLOT = 46;
    static final int RARITY_SLOT = 47;
    static final int CLASS_SLOT = 48;
    static final int COUNT_SLOT = 49;
    static final int ELEMENT_SLOT = 50;
    static final int BACK_SLOT = 51;
    static final int CLOSE_SLOT = 52;
    static final int NEXT_SLOT = 53;

    /** The entry cells, top-left to bottom-right: every slot above the footer. */
    static final List<Integer> ENTRY_SLOTS = java.util.stream.IntStream.range(0, FOOTER_START).boxed().toList();

    static final int ENTRIES_PER_PAGE = ENTRY_SLOTS.size();

    /** Every footer slot, each holding one control: none is filler. */
    static final Set<Integer> FOOTER = Set.of(PREV_SLOT, CATEGORY_SLOT, RARITY_SLOT, CLASS_SLOT, COUNT_SLOT,
            ELEMENT_SLOT, BACK_SLOT, CLOSE_SLOT, NEXT_SLOT);

    /** The entry cell's index on its page, or empty for a footer slot. */
    static OptionalInt entryIndexOf(int slot) {
        int index = ENTRY_SLOTS.indexOf(slot);
        return index < 0 ? OptionalInt.empty() : OptionalInt.of(index);
    }

    // --- the detail -------------------------------------------------------------------------------------------------

    static final int DETAIL_SIZE = 27;
    static final int DETAIL_PREVIEW_SLOT = 11;
    static final int DETAIL_HOW_SLOT = 15;
    static final int DETAIL_BACK_SLOT = 18;
    static final int DETAIL_CLOSE_SLOT = 26;
}
