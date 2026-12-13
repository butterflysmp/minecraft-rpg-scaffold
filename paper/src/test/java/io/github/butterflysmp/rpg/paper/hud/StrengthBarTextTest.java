package io.github.butterflysmp.rpg.paper.hud;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * THE STRENGTH FIELD (the seat's ST4, 2026-12-08): last on the bar, whole numbers, drawn only while a melee weapon is
 * in his main hand. The glyph is a SEAT PLACEHOLDER; the colour is BEN's, 2026-12-13: "try FFBB99".
 *
 * <p>Mutations, each run and reverted: the {@code if (meleeHeld)} gate removed reds
 * {@link #withoutAMeleeWeaponTheBarIsTheBarBeforeStrength}; the field built before souls reds
 * {@link #itGoesLastAfterSouls}; the colour left LIGHT_PURPLE (2026-12-13) reds {@link #theFieldIsDrawnInFfbb99}.
 */
class StrengthBarTextTest {

    private static List<Component> parts(Component bar) {
        return bar.children();
    }

    private static TextComponent last(Component bar) {
        List<Component> p = parts(bar);
        return (TextComponent) p.get(p.size() - 1);
    }

    @Test
    void withoutAMeleeWeaponTheBarIsTheBarBeforeStrength() {
        assertEquals(StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0),
                StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0, false, 90, 100));
        assertEquals(StatsBarText.of(100, 100, 3, 8, 12, 40, 100, 2, 5),
                StatsBarText.of(100, 100, 3, 8, 12, 40, 100, 2, 5, false, 90, 100), "every layout, not only the bare one");
    }

    @Test
    void withAMeleeWeaponTheFieldIsLastInWholeNumbers() {
        Component bar = StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0, true, 89.6, 100);
        assertEquals(5, parts(bar).size(), "health gap mana gap strength");
        assertEquals(StatsBarText.FIELD_GAP, ((TextComponent) parts(bar).get(3)).content());
        assertEquals("⚔ 90/100", last(bar).content(), "89.6 rounds to 90");
        assertEquals(StatsBarText.STRENGTH_COLOR, last(bar).color());
    }

    @Test
    void itGoesLastAfterSouls() {
        Component bar = StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 2, 5, true, 10, 100);
        assertEquals(7, parts(bar).size());
        assertEquals("☠ 2/5", ((TextComponent) parts(bar).get(4)).content(), "souls keep their index");
        assertEquals("⚔ 10/100", last(bar).content());
    }

    /**
     * C1 (BEN 2026-12-13: "try FFBB99"): the field is drawn in #FFBB99, red 255, green 187, blue 153, held by its RGB
     * value and not by the constant, so the test cannot agree with a wrong constant.
     */
    @Test
    void theFieldIsDrawnInFfbb99() {
        TextColor drawn = last(StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0, true, 10, 100)).color();
        assertEquals(0xFFBB99, drawn.value());
        assertEquals(255, drawn.red());
        assertEquals(187, drawn.green());
        assertEquals(153, drawn.blue());
        assertEquals("#FFBB99", drawn.asHexString(), "the string Paper's codec sends for a colour with no name");
    }

    /**
     * C3's premise: #FFBB99 is none of the sixteen named colours, so it is a custom colour and goes to the client as
     * its own RGB value (Paper's codec writes a non-named colour as its hex string; see StatsBarText's STRENGTH_COLOR
     * javadoc). If it ever became a NamedTextColor, that read would no longer be the one that applies.
     */
    @Test
    void itIsNoneOfTheSixteenNamedColours() {
        assertFalse(StatsBarText.STRENGTH_COLOR instanceof NamedTextColor);
        for (NamedTextColor named : NamedTextColor.NAMES.values()) {
            assertNotEquals(named.value(), StatsBarText.STRENGTH_COLOR.value(), named.toString());
        }
    }

    /** C4: on the fullest bar (quiver, defense, souls and Strength all drawn), no other field has Strength's colour. */
    @Test
    void noOtherFieldOfTheLineHasItsColour() {
        Component bar = StatsBarText.of(100, 100, 3, 8, 12, 40, 100, 2, 5, true, 10, 100);
        List<Component> p = parts(bar);
        assertEquals(11, p.size(), "health gap quiver gap defense gap mana gap souls gap strength");
        for (int i = 0; i < p.size() - 1; i++) {
            TextColor c = p.get(i).color();
            if (c != null) assertNotEquals(0xFFBB99, c.value(), "child " + i + ": " + ((TextComponent) p.get(i)).content());
        }
        assertEquals(0xFFBB99, last(bar).color().value());
    }

    /**
     * THE RULE, RESTATED FOR THE NEW COLOUR: Strength's colour is used by no other HUD field. The colours on HUD
     * surfaces, measured 2026-12-13 across {@code paper/hud} and {@code paper/health} on 96c4c93b before this change:
     * AQUA, BLUE, DARK_GRAY, DARK_GREEN, GOLD, GRAY, GREEN, RED, WHITE, YELLOW and Strength's own LIGHT_PURPLE (which
     * this change retires), and no custom colour. Compared by RGB value, since a custom colour never equals a named one.
     */
    @Test
    void itsColourIsNoOtherFieldsAndNoOtherHudColour() {
        Set<NamedTextColor> used = Set.of(NamedTextColor.AQUA, NamedTextColor.BLUE, NamedTextColor.DARK_GRAY,
                NamedTextColor.DARK_GREEN, NamedTextColor.GOLD, NamedTextColor.GRAY, NamedTextColor.GREEN,
                NamedTextColor.RED, NamedTextColor.WHITE, NamedTextColor.YELLOW);
        for (NamedTextColor other : used) {
            assertNotEquals(other.value(), StatsBarText.STRENGTH_COLOR.value(), other.toString());
        }
    }
}
