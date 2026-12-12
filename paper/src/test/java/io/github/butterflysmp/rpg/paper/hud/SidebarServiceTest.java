package io.github.butterflysmp.rpg.paper.hud;

import io.github.butterflysmp.rpg.core.hud.Sidebar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S2, S3: the rows' holders and scores, the rendering of a span, and the wiring a source scan can see. */
class SidebarServiceTest {

    @Test
    void everyRowHasItsOwnHolderNoneHiddenAndTheScoresKeepTheOrder() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < Sidebar.MAX_LINES; i++) {
            String h = SidebarService.holder(i);
            assertTrue(seen.add(h), "row " + i + "'s holder is unique");
            assertFalse(h.startsWith("#"), "the client hides a holder starting with '#'");
            assertTrue(h.length() <= 32);
            if (i > 0) assertTrue(SidebarService.score(i) < SidebarService.score(i - 1), "higher row, higher score");
        }
        assertEquals(15, SidebarService.score(0));
        assertEquals(1, SidebarService.score(14), "every score above 0");
    }

    @Test
    void aSpanKeepsItsColourAndBoldAndNothingIsItalic() {
        Component c = SidebarService.component(List.of(new Sidebar.Span("Lv: 50 ", Sidebar.Colour.AQUA, false),
                new Sidebar.Span("MAX", Sidebar.Colour.GOLD, true)));
        assertEquals(TextDecoration.State.FALSE, c.decoration(TextDecoration.ITALIC));
        assertEquals(2, c.children().size());
        assertEquals(NamedTextColor.AQUA, c.children().get(0).color());
        assertEquals(TextDecoration.State.FALSE, c.children().get(0).decoration(TextDecoration.BOLD));
        assertEquals(NamedTextColor.GOLD, c.children().get(1).color());
        assertEquals(TextDecoration.State.TRUE, c.children().get(1).decoration(TextDecoration.BOLD));
    }

    @Test
    void everyColourMapsToANamedColour() {
        for (Sidebar.Colour colour : Sidebar.Colour.values()) {
            Component c = SidebarService.component(List.of(new Sidebar.Span("x", colour, false)));
            assertTrue(c.children().get(0).color() != null, colour + " has no NamedTextColor of its name");
        }
    }

    private static List<String> source(String... path) throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper")
                .resolve(Path.of("", path)), StandardCharsets.UTF_8);
    }

    private static boolean statement(List<String> lines, String exact) {
        return lines.stream().anyMatch(l -> l.trim().equals(exact) || l.trim().startsWith(exact + "   //"));
    }

    /** The XP line reads the wallet from his screen (XpCurve), never getTotalExperience, which drifts. */
    @Test
    void theXpLineReadsTheScreensPointsNotTheDriftingTotal() throws IOException {
        List<String> s = source("hud", "SidebarService.java");
        assertTrue(statement(s, "return io.github.butterflysmp.rpg.core.xp.XpCurve.totalPoints(player.getLevel(), player.getExp());"));
        assertTrue(s.stream().anyMatch(l -> l.contains("GearScoreItems.averageOf(player, ctx.keys(), weapons, ctx.armor()), vanillaXp(player),")));
        assertFalse(s.stream().anyMatch(l -> l.contains("player.getTotalExperience()")), "the drifting field is never read");
    }

    @Test
    void joinMakesItQuitDropsItAndThePluginBindsAndTicksIt() throws IOException {
        List<String> listeners = source("listener", "RpgListeners.java");
        assertTrue(statement(listeners, "if (sidebar != null) sidebar.join(event.getPlayer());"), "onJoin creates it");
        assertTrue(statement(listeners, "if (sidebar != null) sidebar.quit(event.getPlayer());"), "onQuit drops it");
        List<String> plugin = source("RpgPlugin.java");
        assertTrue(statement(plugin, "listeners.bindSidebar(sidebar);"), "the plugin binds it");
        assertTrue(statement(plugin, "sidebar.tick();"), "the plugin ticks it");
    }
}
