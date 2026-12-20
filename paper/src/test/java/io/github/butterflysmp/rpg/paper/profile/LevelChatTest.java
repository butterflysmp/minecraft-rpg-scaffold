package io.github.butterflysmp.rpg.paper.profile;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The two lines as the client receives them (Ben, 2026-12-19; the seat's brief, section 5): plain text, and every
 * child's colour and boldness, read off the built Components.
 */
class LevelChatTest {

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** "text|colour|bold" for each child, in order. */
    private static List<String> styles(Component line) {
        return line.children().stream()
                .map(c -> plain(c) + "|" + c.color() + "|" + (c.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE))
                .toList();
    }

    @Test
    void theChatLineForALevelOnePlayer() {
        Component typed = Component.text("hello all");
        Component line = LevelChat.chatLine(Component.text("Ben", NamedTextColor.RED), 1, typed);
        assertEquals("<Ben [Lv 1]> hello all", plain(line));
        assertEquals(List.of(
                "<|white|false",
                "Ben|white|false",
                " |white|false",
                "[|gray|false",
                "Lv 1|aqua|false",
                "]|gray|false",
                "> |white|false",
                "hello all|null|false"), styles(line));
    }

    @Test
    void theChatLineForALevelFiftyPlayerWithAnUnderscoreInHisName() {
        Component line = LevelChat.chatLine(Component.text("Ben_91"), 50, Component.text("gg"));
        assertEquals("<Ben_91 [Lv 50]> gg", plain(line));
        assertEquals("Lv 50|aqua|false", styles(line).get(4));
    }

    @Test
    void theRendererDrawsTheSameLine_whateverTheViewer() {
        Component rendered = LevelChat.renderer(12).render(null, Component.text("Ann"), Component.text("hi"), null);
        assertEquals("<Ann [Lv 12]> hi", plain(rendered));
    }

    @Test
    void theLevelUpLine() {
        Component line = LevelChat.levelUpLine("Ben_91", 50);
        assertEquals("\u2726 Ben_91 reached Level 50!", plain(line));
        assertEquals(List.of(
                "\u2726 |gold|false",
                "Ben_91|yellow|false",
                " reached |gray|false",
                "Level 50|aqua|true",
                "!|gray|false"), styles(line));
    }
}
