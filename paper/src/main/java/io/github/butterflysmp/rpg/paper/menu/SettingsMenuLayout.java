package io.github.butterflysmp.rpg.paper.menu;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Where everything sits on the Nexus settings screen: <b>a header, then the settings under it.</b>
 *
 * <p>Six rows, like every other screen here. Rows and columns count FROM 1. A header at the top, the settings in the
 * body, chrome in the bottom row, filler everywhere else.
 *
 * <pre>
 *    4   HEADER         row 1, column 5: the redstone torch named "Settings". Inert.
 *   10   NEXUS SLOT     row 2, column 2: opens the Nexus slot picker as its own screen
 *   12   STONE SLOT     row 2, column 4: opens the Ability Stone's slot picker
 *   21   STONE TOGGLE   row 3, column 4: directly below the stone's selector
 *   48   Back to the Nexus
 *   49   Close
 * </pre>
 *
 * <h2>THE LAYOUT IS BEN'S, 2026-12-17</h2>
 *
 * His words: <i>"Add a Redstone torch item in the top middle slot"</i>, <i>"Move the "Nexus Slot" item to Row 2 column
 * 2"</i>, <i>"Move the Ability Stone item to Row 2 column 4"</i>, <i>"Move the Ability Stone On/off button to Row 3
 * column 4"</i>. Until then the two selectors sat at 22 and 31 and the switch at 33; all three cells are filler now.
 * <b>The switch sits directly below the selector of the item it switches</b>, so the stone's two settings still read
 * as one column of one thing.
 *
 * <h2>*** THIS FILE'S ORGANISING ARGUMENT HAS NOW BEEN REWRITTEN THREE TIMES, AND THIS IS THE
 * REWRITE THAT CHANGED WHAT THE SCREEN IS ***</h2>
 *
 * The first version said <i>"THE NINE CHOOSERS ARE A WHOLE ROW, AND THE MAPPING IS THE POINT --
 * the screen is choosing a HOTBAR SLOT, and the hotbar is nine cells in a row."</i> The second
 * replaced that with the same argument over thirty-six cells, when the star was allowed anywhere:
 * <i>"the picker looks like the thing it is picking from."</i>
 *
 * <p><b>Both were arguments about a PICKER, and this screen is no longer one.</b> The thirty-six
 * choosers, the mirror, and {@code slotName} all moved to {@link NexusSlotPickerLayout}; what is
 * left is a menu of settings, of which the slot is one.
 *
 * <p><b>The principle that produced both earlier shapes is intact and is what produced this one</b>
 * -- a screen looks like the thing it is for. A screen of settings looks like a list of settings.
 * <b>Leaving the choosers here would have stacked a third layer of argument in a file that had
 * stopped being about them</b>, which is why Ben ruled the picker into its own class rather than a
 * second section of this one.
 *
 * <h2>CHROME IN THE BOTTOM ROW, per the hub's standing rule</h2>
 *
 * Close keeps 49 and Back takes 48 -- <b>the same pair as every other screen, INCLUDING the picker
 * this one now opens.</b> The predecessor put its picker's back at 49, which is our Close, so the
 * one button a player has learned closed the screen on one of two pages they reach in sequence.
 *
 * <p><b>The LABELS differ because the destinations do</b>: <i>"Back to the Nexus"</i> here,
 * <i>"Back to Settings"</i> on the picker. Same slot, same shape, different word.
 */
final class SettingsMenuLayout {

    private SettingsMenuLayout() {}

    /** Six rows, like the hub and the crafting menu. */
    static final int SIZE = 54;

    /** The first slot of the bottom row. */
    static final int BOTTOM_ROW_START = 45;

    /**
     * Back to the Nexus. <b>48, immediately left of Close</b> -- the plugin's one answer for a back
     * button, and unchanged by this slice.
     */
    static final int BACK_SLOT = 48;

    /** Close. <b>49</b>, the one button that must never move between our screens. */
    static final int CLOSE_SLOT = 49;

    /**
     * The header: a redstone torch named "Settings". Row 1, column 5, the top middle (Ben, 2026-12-17).
     *
     * <p><b>PAINTED, BUT NOT A SETTING.</b> A click on it does nothing, like filler, so it is not in
     * {@link #SETTING_SLOTS}; it is a picture, so it is not in {@link #FILLER_SLOTS} either. It is subtracted from the
     * filler by name, and {@code SettingsMenuLayoutTest} checks that every cell is exactly one of filler, a setting, this
     * header, Back or Close.
     */
    static final int HEADER_SLOT = 4;

    /** Open the Nexus slot picker. Row 2, column 2 (Ben, 2026-12-17). */
    static final int SLOT_SETTING_SLOT = 10;

    /** Open the Ability Stone's slot picker (hotbar only, ruling 2). Row 2, column 4 (Ben, 2026-12-17). */
    static final int STONE_SLOT_SETTING_SLOT = 12;

    /** Switch the Ability Stone on or off. Row 3, column 4: directly below the stone's selector (Ben, 2026-12-17). */
    static final int STONE_TOGGLE_SETTING_SLOT = 21;

    /**
     * Every settings button, so the filler and the click handler read one list.
     *
     * <p><b>ONE LIST USED TWICE rather than two lists checked against each other</b> -- the
     * {@code PAINTED_SLOTS} lesson. The hub shipped an invisible clickable hole at slot 33 because
     * a cell was subtracted from the filler and painted by nothing; a single list makes that
     * unrepresentable rather than detectable.
     */
    static final Set<Integer> SETTING_SLOTS = Set.of(SLOT_SETTING_SLOT,
            STONE_SLOT_SETTING_SLOT, STONE_TOGGLE_SETTING_SLOT);

    /**
     * Everything that is plain filler -- all of it except the settings, the header and the two buttons.
     *
     * <p>Built by SET SUBTRACTION, the construction {@code NexusMenuLayout.FILLER_SLOTS} uses:
     * <b>a filler pane painted over a live button is invisible until someone clicks it.</b>
     */
    static final Set<Integer> FILLER_SLOTS = buildFiller();

    private static Set<Integer> buildFiller() {
        Set<Integer> slots = new LinkedHashSet<>();
        for (int slot = 0; slot < SIZE; slot++) slots.add(slot);
        slots.removeAll(SETTING_SLOTS);
        slots.remove(HEADER_SLOT);
        slots.remove(BACK_SLOT);
        slots.remove(CLOSE_SLOT);
        return Set.copyOf(slots);
    }
}
