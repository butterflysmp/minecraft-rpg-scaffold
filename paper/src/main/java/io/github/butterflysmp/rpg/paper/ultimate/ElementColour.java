package io.github.butterflysmp.rpg.paper.ultimate;

import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * AN ELEMENT'S OWN COLOUR (W5, 2026-12-15): the first colour its display name carries, read through MiniMessage, so the
 * window bar's text matches the element without the colour being typed a second time. Null when the name names none.
 */
public final class ElementColour {

    private ElementColour() {}

    public static TextColor of(ElementDefinition element) {
        return first(MiniMessage.miniMessage().deserialize(element.displayName()));
    }

    /** Depth first: the component's own colour, else its children's, in order. */
    private static TextColor first(Component c) {
        if (c.color() != null) return c.color();
        for (Component child : c.children()) {
            TextColor found = first(child);
            if (found != null) return found;
        }
        return null;
    }
}
