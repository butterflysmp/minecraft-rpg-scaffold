package io.github.butterflysmp.rpg.paper.ultimate;

import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * W5: the bar's text is in the Fire element's OWN colour, read from the element's display name, never typed again.
 */
class ElementColourTest {

    @Test
    void theShippedFireElementsColourIsRead() {
        ElementDefinition fire = new ElementLoader(Logger.getAnonymousLogger())
                .loadAll(new File("src/main/resources/content/elements")).find("fire").orElseThrow();
        assertEquals(NamedTextColor.RED, ElementColour.of(fire));
    }

    /** Read, not assumed: another colour in the name is the colour returned. */
    @Test
    void theColourIsWhateverTheNameCarries() {
        assertEquals(NamedTextColor.AQUA, ElementColour.of(new ElementDefinition("x", "<aqua>Water</aqua>")));
        assertEquals(NamedTextColor.GOLD, ElementColour.of(new ElementDefinition("x", "<bold><gold>Sun</gold></bold>")));
        assertNull(ElementColour.of(new ElementDefinition("x", "Plain")), "no colour named: none invented");
    }
}
