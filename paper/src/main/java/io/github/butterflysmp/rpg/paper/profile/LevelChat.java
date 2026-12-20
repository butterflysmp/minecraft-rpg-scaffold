package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.core.progression.LevelWords;
import io.github.butterflysmp.rpg.core.progression.LevelWords.Part;
import io.github.butterflysmp.rpg.core.progression.LevelWords.Tone;
import io.papermc.paper.chat.ChatRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * {@link LevelWords}' parts as Adventure components: the chat line {@code <Name [Lv N]> message} and the level-up line
 * (Ben, 2026-12-19). No Bukkit state is read here, so the renderer is safe on Paper's async chat thread.
 */
public final class LevelChat {

    private LevelChat() {}

    static NamedTextColor colour(Tone tone) {
        return switch (tone) {
            case WHITE -> NamedTextColor.WHITE;
            case GRAY -> NamedTextColor.GRAY;
            case AQUA -> NamedTextColor.AQUA;
            case GOLD -> NamedTextColor.GOLD;
            case YELLOW -> NamedTextColor.YELLOW;
        };
    }

    static Component component(Part part) {
        Component c = Component.text(part.text(), colour(part.tone()));
        return part.bold() ? c.decorate(TextDecoration.BOLD) : c;
    }

    /** {@code <Name [Lv N]> } then the message as typed. The name is the event's display name, recoloured white. */
    public static Component chatLine(Component displayName, int effectiveLevel, Component message) {
        TextComponent.Builder line = Component.text();
        line.append(component(LevelWords.CHAT_OPEN));
        line.append(displayName.color(colour(LevelWords.CHAT_NAME_TONE)));
        for (Part p : LevelWords.chatLevelTag(effectiveLevel)) line.append(component(p));
        line.append(message);
        return line.build();
    }

    /**
     * The renderer the chat handler sets. VIEWER-UNAWARE: every viewer gets one line, and Paper sends it as the signed
     * message with this as its unsigned content ({@code ChatProcessor$ServerOutgoingChat.sendMessageChanged} calls
     * {@code PlayerChatMessage.withUnsignedContent}, READ in the pinned server), so message signing is untouched. The
     * level is captured when the handler builds it; the renderer reads nothing else.
     */
    public static ChatRenderer renderer(int effectiveLevel) {
        return ChatRenderer.viewerUnaware((source, displayName, message) -> chatLine(displayName, effectiveLevel, message));
    }

    /** The level-up line, as the whole server sees it. */
    public static Component levelUpLine(String name, int effectiveLevel) {
        TextComponent.Builder line = Component.text();
        for (Part p : LevelWords.levelUp(name, effectiveLevel)) line.append(component(p));
        return line.build();
    }
}
