package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * R2 (the seat, 2026-12-01, after GATE-tomes TB3): A CLICK NAMES ITS CELL. {@code click:} matches a slot whose plain name
 * STARTS WITH the label; a label that more than one slot of the open menu starts with is refused at run time, with a line
 * naming every slot it matched, so the row is SKIPPED (VOID), never a click on whichever slot came first.
 */
class SelfTestClickTest {

    @Test
    void oneMatch_isClicked_noRefusal() {
        assertEquals(Optional.empty(), SelfTestClick.ambiguity("Blink I", List.of(new SelfTestClick.Match(10, "Blink I"))));
    }

    @Test
    void noMatch_isNotThisRefusal() {
        assertEquals(Optional.empty(), SelfTestClick.ambiguity("Blink IV", List.of()));
    }

    /** TB3's label, against the table as TB3's dump read it: the input at slot 4, the cell at slot 10. */
    @Test
    void twoMatches_refused_namingEverySlot() {
        assertEquals(Optional.of("click \"Blink\" is ambiguous: it matches slot 4 \"Blink Tome\", slot 10 \"Blink I\"; "
                        + "name the cell by its whole text"),
                SelfTestClick.ambiguity("Blink", List.of(new SelfTestClick.Match(4, "Blink Tome"),
                        new SelfTestClick.Match(10, "Blink I"))));
    }
}
