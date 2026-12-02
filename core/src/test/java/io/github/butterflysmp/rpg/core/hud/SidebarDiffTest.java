package io.github.butterflysmp.rpg.core.hud;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** S3: only the rows that differ are sent; a vanished row is reset; an unchanged sidebar sends nothing. */
class SidebarDiffTest {

    private static final Clock NOON = Clock.fixed(Instant.parse("2026-12-02T17:00:00Z"), ZoneOffset.UTC);

    private static List<Sidebar.Line> at(long xp, int score, int vanilla, Optional<List<Sidebar.Member>> party) {
        return Sidebar.lines(new Sidebar.Input(NOON, xp, score, vanilla, party));
    }

    @Test
    void theFirstSendIsEveryRow() {
        List<Sidebar.Line> now = at(5000, 100, 10, Optional.empty());
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8), SidebarDiff.changed(List.of(), now));
    }

    @Test
    void anUnchangedSidebarSendsNothing() {
        List<Sidebar.Line> a = at(5000, 100, 10, Optional.empty());
        assertEquals(List.of(), SidebarDiff.changed(a, at(5000, 100, 10, Optional.empty())));
        assertEquals(List.of(), SidebarDiff.removed(a, at(5000, 100, 10, Optional.empty())));
    }

    @Test
    void aGearChangeMovesOnlyTheGearScoreRowAndAnXpChangeOnlyTheXpRow() {
        List<Sidebar.Line> a = at(5000, 100, 10, Optional.empty());
        assertEquals(List.of(5), SidebarDiff.changed(a, at(5000, 116, 10, Optional.empty())));
        assertEquals(List.of(8), SidebarDiff.changed(a, at(5000, 100, 11, Optional.empty())));
    }

    @Test
    void leavingAPartyResetsItsRows() {
        Optional<List<Sidebar.Member>> one = Optional.of(List.of(new Sidebar.Member("Ben", true, true, 10, 20)));
        List<Sidebar.Line> in = at(5000, 100, 10, one);
        List<Sidebar.Line> out = at(5000, 100, 10, Optional.empty());
        assertEquals(List.of(), SidebarDiff.changed(in, out));
        assertEquals(List.of(9, 10, 11), SidebarDiff.removed(in, out));
        assertEquals(List.of(9, 10, 11), SidebarDiff.changed(out, in));
    }

    @Test
    void theTraceLineByNamedFields() {
        assertEquals("SIDEBAR sent player=Ben lines=12 changed=[5,11] removed=[] tick=4410",
                SidebarDiff.traceLine("Ben", 12, List.of(5, 11), List.of(), 4410));
    }
}
