package io.github.butterflysmp.rpg.paper.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The settings screen's geometry: <b>a header, three settings in the body, two buttons in the chrome.</b>
 *
 * <p><b>THE PICKER'S ROWS LEFT WITH THE PICKER</b>, in slice 10 --
 * {@code NexusSlotPickerLayoutTest} holds the thirty-six choosers, the mirror and the slot names.
 * What is left here is a screen of settings.
 *
 * <p><b>RESTATED 2026-12-17 for Ben's rework</b>: the header at 4, the two selectors at 10 and 12, the stone's switch
 * at 21. Rows and columns count from 1, as the layout's javadoc does.
 *
 * <p>Each test names the mutation it forces red; kill sets are RECORDED in the PR body.
 */
class SettingsMenuLayoutTest {

    @Test
    void theSlotsArePINNEDToTheirLITERALS_notNamedSymbolically() {
        assertEquals(48, SettingsMenuLayout.BACK_SLOT,
                "Back is 48, immediately left of Close -- unchanged by this slice");
        assertEquals(49, SettingsMenuLayout.CLOSE_SLOT,
                "Close is 49 -- the one button a player has learned, in the cell every screen uses");
        assertEquals(4, SettingsMenuLayout.HEADER_SLOT, "the header: row 1, column 5, the top middle");
        assertEquals(10, SettingsMenuLayout.SLOT_SETTING_SLOT, "the Nexus selector: row 2, column 2");
        assertEquals(12, SettingsMenuLayout.STONE_SLOT_SETTING_SLOT, "the stone's selector: row 2, column 4");
        assertEquals(21, SettingsMenuLayout.STONE_TOGGLE_SETTING_SLOT, "the stone's switch: row 3, column 4");
        assertEquals(54, SettingsMenuLayout.SIZE, "six rows");
    }

    /** Ben's words, as row and column counted from 1, so the literals above cannot drift from what he said. */
    @Test
    void eachCellIsWhereBenPutItCountingRowsAndColumnsFromOne() {
        assertEquals(cell(1, 5), SettingsMenuLayout.HEADER_SLOT, "\"in the top middle slot\"");
        assertEquals(cell(2, 2), SettingsMenuLayout.SLOT_SETTING_SLOT, "\"Row 2 column 2\"");
        assertEquals(cell(2, 4), SettingsMenuLayout.STONE_SLOT_SETTING_SLOT, "\"Row 2 column 4\"");
        assertEquals(cell(3, 4), SettingsMenuLayout.STONE_TOGGLE_SETTING_SLOT, "\"Row 3 column 4\"");
    }

    private static int cell(int row, int column) {
        return (row - 1) * 9 + (column - 1);
    }

    /** The stone's switch sits DIRECTLY BELOW the stone's selector, so the stone's two settings read as one column. */
    @Test
    void theStonesSwitchSitsDirectlyBelowItsSelector() {
        assertEquals(SettingsMenuLayout.STONE_SLOT_SETTING_SLOT + 9, SettingsMenuLayout.STONE_TOGGLE_SETTING_SLOT);
        assertEquals(SettingsMenuLayout.SLOT_SETTING_SLOT / 9, SettingsMenuLayout.STONE_SLOT_SETTING_SLOT / 9,
                "the two selectors share row 2");
        assertFalse(SettingsMenuLayout.SETTING_SLOTS.contains(11), "and 11, between them, is filler");
        assertTrue(SettingsMenuLayout.FILLER_SLOTS.contains(11), "painted as filler, not a hole");
        assertEquals(3, SettingsMenuLayout.SETTING_SLOTS.size(), "S9: the star's switch is gone");
    }

    /** The cells the settings left on 2026-12-17, and the star's old switch cell (S9), are all painted filler. */
    @Test
    void theCellsTheSettingsLeftAreFILLERNow() {
        for (int former : new int[] {22, 24, 31, 33}) {
            assertFalse(SettingsMenuLayout.SETTING_SLOTS.contains(former), former + " is no longer a setting");
            assertTrue(SettingsMenuLayout.FILLER_SLOTS.contains(former),
                    former + " is painted as filler, not left a clickable hole");
        }
    }

    /**
     * THE HEADER IS PAINTED BUT IS NOT A SETTING. Not filler (filler over it would hide it), not in SETTING_SLOTS (a
     * click on it does nothing). That it is actually painted is {@code SettingsMenuTest}'s source row.
     */
    @Test
    void theHeaderIsNeitherFillerNorASetting() {
        assertFalse(SettingsMenuLayout.FILLER_SLOTS.contains(SettingsMenuLayout.HEADER_SLOT),
                "filler must never cover the header");
        assertFalse(SettingsMenuLayout.SETTING_SLOTS.contains(SettingsMenuLayout.HEADER_SLOT),
                "the header is inert: it is not a setting");
        assertTrue(SettingsMenuLayout.HEADER_SLOT < 9, "the header is in the top row");
    }

    @Test
    void theSettingsAreInTheBODYAndTheButtonsAreInTheCHROMEROW() {
        for (int setting : SettingsMenuLayout.SETTING_SLOTS) {
            assertTrue(setting < SettingsMenuLayout.BOTTOM_ROW_START,
                    "setting " + setting + " is a FEATURE and must not sit in the chrome row");
        }
        assertTrue(SettingsMenuLayout.BACK_SLOT >= SettingsMenuLayout.BOTTOM_ROW_START
                        && SettingsMenuLayout.CLOSE_SLOT >= SettingsMenuLayout.BOTTOM_ROW_START,
                "both buttons are chrome and belong in the bottom row");
        assertTrue(SettingsMenuLayout.BACK_SLOT < SettingsMenuLayout.CLOSE_SLOT,
                "Back is read before Close by a left-to-right reader");
    }

    @Test
    void theFillerEXCLUDESEveryLiveSlot_andCOVERSEverythingElse() {
        // *** THE PAINTED-HOLE GUARD. *** The hub shipped an invisible clickable cell at slot 33
        // because a slot was subtracted from the filler and painted by nothing. SETTING_SLOTS is
        // ONE LIST used by both the subtraction and the click handler, so that is unrepresentable
        // here rather than merely detectable.
        assertFalse(SettingsMenuLayout.FILLER_SLOTS.contains(SettingsMenuLayout.CLOSE_SLOT));
        assertFalse(SettingsMenuLayout.FILLER_SLOTS.contains(SettingsMenuLayout.BACK_SLOT));
        assertFalse(SettingsMenuLayout.FILLER_SLOTS.contains(SettingsMenuLayout.HEADER_SLOT));
        for (int setting : SettingsMenuLayout.SETTING_SLOTS) {
            assertFalse(SettingsMenuLayout.FILLER_SLOTS.contains(setting),
                    "filler must never cover the setting at slot " + setting);
        }

        assertEquals(54 - 3 - 1 - 2, SettingsMenuLayout.FILLER_SLOTS.size(),
                "every slot except the three settings, the header and the two buttons -- 48 (49 until the header,"
                        + " 2026-12-17)");
        for (int slot = 0; slot < SettingsMenuLayout.SIZE; slot++) {
            boolean live = slot == SettingsMenuLayout.CLOSE_SLOT
                    || slot == SettingsMenuLayout.BACK_SLOT
                    || slot == SettingsMenuLayout.HEADER_SLOT
                    || SettingsMenuLayout.SETTING_SLOTS.contains(slot);
            assertEquals(!live, SettingsMenuLayout.FILLER_SLOTS.contains(slot),
                    "slot " + slot + " filler membership");
        }
    }

    @Test
    void closeAndBackAgreeWithEverySCREENThisOneIsReachedFromOrOpens() {
        // THE CROSS-SCREEN CLAIM, asserted rather than left to literals happening to match. This
        // screen sits BETWEEN the hub and the picker, so it is the one place both seams meet.
        assertEquals(NexusMenuLayout.CLOSE_SLOT, SettingsMenuLayout.CLOSE_SLOT, "the hub, above");
        assertEquals(NexusSlotPickerLayout.CLOSE_SLOT, SettingsMenuLayout.CLOSE_SLOT,
                "the picker, below -- THE PAIR THE PREDECESSOR GOT WRONG, one click apart");
        assertEquals(RecipeBrowserLayout.BACK_SLOT, SettingsMenuLayout.BACK_SLOT,
                "and Back is the plugin's single answer, unchanged since #112");
    }
}
