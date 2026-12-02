package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.hud.Sidebar;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** PROBE_SIDEBAR's line (GATE-parties): every line in order, its text and one colour per span, by named fields. */
class SidebarProbeLineTest {

    @Test
    void noneWhenNothingWasSent() {
        assertEquals("SIDEBAR none", SelfTestDrivers.sidebarLine(Optional.empty()));
    }

    @Test
    void everyLineByNamedFields() {
        var lines = Sidebar.lines(new Sidebar.Input(Clock.fixed(Instant.parse("2026-12-02T17:00:00Z"), ZoneOffset.UTC),
                0, 16, 30, Optional.of(List.of(new Sidebar.Member("Ben", true, true, 99.6, 100)))));
        assertEquals("SIDEBAR lines=12"
                + " l0=\"Dec 2, 2026\" [gray]"
                + " l1=\"\" []"
                + " l2=\"Level\" [white bold]"
                + " l3=\"Lv: 1 0/1,000\" [aqua, gray]"
                + " l4=\"■■■■■■■■■■\" [dark_gray]"
                + " l5=\"Gear Score: 16\" [light_purple, white]"
                + " l6=\"\" []"
                + " l7=\"Resources\" [white bold]"
                + " l8=\"XP: 30\" [white, green]"
                + " l9=\"\" []"
                + " l10=\"Party\" [white bold]"
                + " l11=\"★ Ben ❤100/100\" [gold, white, red, white]",
                SelfTestDrivers.sidebarLine(Optional.of(lines)));
    }
}
