package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Line;
import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Role;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The cell's lines, composed from plain inputs (Ben, 2026-12-19: "the stats of the current level, the stats of the next
 * level and it's cost, and the stats of all available levels"). Fixture stats differ at every level ("A1", "A2", "A3",
 * "A4"), so a line built from the wrong level cannot pass by coincidence.
 */
class EnchantHoverLinesTest {

    private static final List<String> STATS = List.of("A1", "A2", "A3");

    private static List<String> texts(List<Line> lines) {
        return lines.stream().map(Line::text).toList();
    }

    private static List<Role> roles(List<Line> lines) {
        return lines.stream().map(Line::role).toList();
    }

    @Test
    void locked_showsItsFirstLevelAtTheUnlockPrice() {
        List<Line> lines = EnchantHoverLines.compose("Zap", 0, 3, false, STATS, OptionalInt.of(352));
        assertEquals(List.of("Zap", "Current: locked", "Next (I): A1 -- 352 XP", "", "All levels:", "I: A1", "II: A2",
                "III: A3", "", "Locked.", "Left click to unlock."), texts(lines));
        assertEquals(List.of(Role.NAME, Role.CURRENT, Role.NEXT, Role.BLANK, Role.HEADING, Role.LEVEL, Role.LEVEL, Role.LEVEL,
                Role.BLANK, Role.LOCKED, Role.ACTION), roles(lines), "no level stands out on a locked enchant");
    }

    @Test
    void equippedBelowItsCap_nextIsTheNextLevelsStatsAndPrice() {
        List<Line> lines = EnchantHoverLines.compose("Zap", 2, 3, true, STATS, OptionalInt.of(2920));
        assertEquals(List.of("Zap II", "Current: A2", "Next (III): A3 -- 2920 XP", "", "All levels:", "I: A1", "II: A2",
                "III: A3", "", "Equipped.", "Left click to raise its level.", "Right click to unequip."), texts(lines));
        assertEquals(Role.LEVEL_CURRENT, lines.get(6).role(), "II stands out");
        assertEquals(Role.LEVEL, lines.get(5).role());
        assertEquals(Role.LEVEL, lines.get(7).role());
        assertEquals(Role.EQUIPPED, lines.get(9).role());
        assertEquals(Role.UNEQUIP, lines.get(11).role());
    }

    @Test
    void equippedAtItsCap_noNextNoPriceNoRaise() {
        assertEquals(List.of("Zap III", "Current: A3", "Next: none. This is its highest level.", "", "All levels:", "I: A1",
                "II: A2", "III: A3", "", "Equipped.", "Right click to unequip."),
                texts(EnchantHoverLines.compose("Zap", 3, 3, true, STATS, OptionalInt.empty())));
    }

    @Test
    void unequipped_keepsItsLevelAndAsksToEquip() {
        assertEquals(List.of("Zap I", "Current: A1", "Next (II): A2 -- 910 XP", "", "All levels:", "I: A1", "II: A2", "III: A3",
                "", "Unlocked.", "Left click to equip."),
                texts(EnchantHoverLines.compose("Zap", 1, 3, false, STATS, OptionalInt.of(910))));
        assertEquals(List.of("Zap III", "Current: A3", "Next: none. This is its highest level.", "", "All levels:", "I: A1",
                "II: A2", "III: A3", "", "Unlocked.", "Left click to equip."),
                texts(EnchantHoverLines.compose("Zap", 3, 3, false, STATS, OptionalInt.empty())), "at its cap, still equippable");
    }

    @Test
    void capOne_hasOneLevelLineAndNoNumeral() {
        assertEquals(List.of("Touch", "Current: T1", "Next: none. This is its highest level.", "", "All levels:", "I: T1", "",
                "Equipped.", "Right click to unequip."),
                texts(EnchantHoverLines.compose("Touch", 1, 1, true, List.of("T1"), OptionalInt.empty())));
    }

    /** Content edited down after the item was enchanted: its level as it is, no next, the levels to the cap only. */
    @Test
    void pastItsCap_showsItsLevelAsItIs() {
        List<Line> lines = EnchantHoverLines.compose("Zap", 3, 2, true, STATS, OptionalInt.empty());
        assertEquals(List.of("Zap III", "Current: A3", "Next: none. This is its highest level.", "", "All levels:", "I: A1",
                "II: A2", "", "Equipped.", "Right click to unequip."), texts(lines));
    }

    @Test
    void unknown_keepsTodaysWordsAndShowsNoLevels() {
        assertEquals(List.of("gone II", "unknown enchant -- grants nothing", "", "Equipped."),
                texts(EnchantHoverLines.composeUnknown("gone", 2, true, "unknown enchant -- grants nothing")));
        assertEquals(List.of("gone", "unknown enchant -- grants nothing", "", "Locked."),
                texts(EnchantHoverLines.composeUnknown("gone", 0, true, "unknown enchant -- grants nothing")));
        assertEquals(List.of("gone I", "unknown enchant -- grants nothing", "", "Unlocked."),
                texts(EnchantHoverLines.composeUnknown("gone", 1, false, "unknown enchant -- grants nothing")));
    }

    /** A price is shown exactly below the cap: one at the cap, or none below it, is refused rather than printed. */
    @Test
    void aPriceIsShownExactlyBelowTheCap() {
        assertThrows(IllegalArgumentException.class,
                () -> EnchantHoverLines.compose("Zap", 3, 3, true, STATS, OptionalInt.of(1)));
        assertThrows(IllegalArgumentException.class,
                () -> EnchantHoverLines.compose("Zap", 1, 3, true, STATS, OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> EnchantHoverLines.compose("Zap", 2, 3, true, List.of("A1", "A2"), OptionalInt.of(1)),
                "stats are needed to the cap");
    }
}
