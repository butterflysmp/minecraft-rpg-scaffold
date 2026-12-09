package io.github.butterflysmp.rpg.paper.hud;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * THE STRENGTH FIELD (the seat's ST4, 2026-12-08): last on the bar, whole numbers, drawn only while a melee weapon is
 * in his main hand. Glyph and colour are SEAT PLACEHOLDERS.
 *
 * <p>Mutations, each run and reverted: the {@code if (meleeHeld)} gate removed reds
 * {@link #withoutAMeleeWeaponTheBarIsTheBarBeforeStrength}; the field built before souls reds
 * {@link #itGoesLastAfterSouls}.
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

    @Test
    void itsColourIsNoOtherFieldsAndNoOtherHudColour() {
        // The colours measured on HUD surfaces 2026-12-08 (StatsBarText's STRENGTH_COLOR javadoc).
        Set<NamedTextColor> used = Set.of(NamedTextColor.AQUA, NamedTextColor.BLUE, NamedTextColor.DARK_GRAY,
                NamedTextColor.DARK_GREEN, NamedTextColor.GOLD, NamedTextColor.GRAY, NamedTextColor.GREEN,
                NamedTextColor.RED, NamedTextColor.WHITE, NamedTextColor.YELLOW);
        assertFalse(used.contains(StatsBarText.STRENGTH_COLOR));
    }
}
