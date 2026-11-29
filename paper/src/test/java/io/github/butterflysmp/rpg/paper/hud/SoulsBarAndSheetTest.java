package io.github.butterflysmp.rpg.paper.hud;

import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetValues;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * S8 (the seat, 2026-11-28; BEN: "On the action bar but only if you have more than 0 max souls"). The souls field goes
 * LAST, after mana, as {@code ☠ current/max} in whole numbers, dark green; at max 0 the bar is today's, child for child.
 * The sheet's two lines show only above 0. Glyph, colour and wording are SEAT PLACEHOLDERS.
 */
class SoulsBarAndSheetTest {

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** MAX 0: the nine-argument bar equals the seven-argument bar of today, child for child, in all four layouts. */
    @Test
    void atMaxZero_theBarIsTodaysChildForChild() {
        int[][] layouts = {{0, 0}, {8, 0}, {0, 20}, {8, 20}};   // {magazine, defense}: the four layouts
        for (int[] l : layouts) {
            Component today = StatsBarText.of(90, 100, 5, l[0], l[1], 40, 100);
            Component withSouls = StatsBarText.of(90, 100, 5, l[0], l[1], 40, 100, 7, 0);
            assertEquals(today, withSouls, "layout magazine=" + l[0] + " defense=" + l[1]);
            assertEquals(today.children(), withSouls.children());
        }
    }

    /** ABOVE 0: two more children at the END (gap, souls); mana keeps its index in every layout. */
    @Test
    void aboveZero_theSoulsFieldIsLast_andManaKeepsItsIndex() {
        int[][] layouts = {{0, 0, 3}, {8, 0, 5}, {0, 20, 5}, {8, 20, 7}};   // {magazine, defense, children today}
        for (int[] l : layouts) {
            Component bar = StatsBarText.of(90, 100, 5, l[0], l[1], 40, 100, 7, 30);
            List<Component> parts = bar.children();
            assertEquals(l[2] + 2, parts.size());
            TextComponent mana = (TextComponent) parts.get(l[2] - 1);
            assertEquals("✦ 40/100", mana.content(), "mana keeps index " + (l[2] - 1));
            assertEquals(StatsBarText.FIELD_GAP, ((TextComponent) parts.get(l[2])).content());
            TextComponent souls = (TextComponent) parts.get(l[2] + 1);
            assertEquals("☠ 7/30", souls.content());
            assertEquals(NamedTextColor.DARK_GREEN, souls.color());
        }
    }

    /** Whole numbers; the field appears exactly when the ROUNDED max reaches 1. */
    @Test
    void wholeNumbers_andTheThreshold() {
        assertEquals("☠ 0/10", plain(StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 10).children().get(4)));
        assertEquals(3, StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0.49).children().size());
        assertEquals(5, StatsBarText.of(100, 100, 0, 0, 0, 40, 100, 0, 0.5).children().size());
    }

    private static List<Component> sheet(double maxSouls, double harvesting) {
        return StatsSheet.build(StatsSheetValues.builder()
                .maxHealth(100)
                .healthRegenPerSecond(HealthRegen.BASE_PER_SECOND)
                .maxMana(100)
                .manaRegenPerSecond(ManaRegen.perSecond(100.0 / (100 * 20)))
                .defense(0)
                .damage(HitDamage.hitBase(0, 0, 0))
                .critChance(Crit.BASE_CHANCE)
                .critDamageBonus(Crit.BASE_DAMAGE)
                .maxSouls(maxSouls)
                .soulHarvesting(harvesting)
                .build());
    }

    /** The sheet: neither line at 0 (today's nine lines with the header); each line only above 0; LAST. */
    @Test
    void theSheetLines_onlyAboveZero_andLast() {
        assertEquals(9, sheet(0, 0).size(), "header + today's eight lines");
        List<Component> both = sheet(30, 1);
        assertEquals(11, both.size());
        assertEquals("☠ Max Souls    30", plain(both.get(9)));
        assertEquals("  Soul Harvesting1", plain(both.get(10)));
        List<Component> harvestOnly = sheet(0, 1);
        assertEquals(10, harvestOnly.size());
        assertEquals("☠ Soul Harvesting1", plain(harvestOnly.get(9)));
        List<Component> maxOnly = sheet(20, 0);
        assertEquals(10, maxOnly.size());
        assertEquals("☠ Max Souls    20", plain(maxOnly.get(9)));
    }
}
