package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Line;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Segment;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Tone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A1 (the seat's brief, 2026-12-07): the lines an ammunition shows, one rule per test. The eight shipped entries are
 * executed against a golden file in {@code paper/} ({@code AmmoTooltipGoldenTest}), where the loader can read them.
 *
 * <p>THE ORDER IS BEN'S (B1, 2026-12-07, at the gate's AT1: <i>"I'd rather Common line show at the bottom with the stats
 * right below the name, matching every other item"</i>): the stats, the sentence, the off-hand line, then the ending
 * every gear tooltip has, a blank line and {@code "<Rarity> Ammo"}. That the ending is the SAME as gear's, colour and
 * italics included, is held in {@code paper/} ({@code AmmoTooltipGoldenTest}), where {@code GearLore} is.
 */
class AmmoTooltipLinesTest {

    private static final String BLANK = "";

    private static AmmoDefinition ammo(double damage, double power, double crit, String effectText, boolean offHand) {
        return new AmmoDefinition("t", List.of("gold_nugget"), Rarity.COMMON, damage, power, crit, Optional.empty(),
                offHand, Optional.ofNullable(effectText));
    }

    private static List<String> texts(AmmoDefinition a) {
        return AmmoTooltipLines.lines(a).stream().map(Line::text).toList();
    }

    @Test
    void everyLineInBensOrder_withTheirTones() {
        List<Line> lines = AmmoTooltipLines.lines(ammo(9, 1.25, 0.10, "Has a chance to spawn a baby chicken", true));
        assertEquals(List.of(
                new Line(List.of(new Segment("+125%", Tone.VALUE), new Segment(" Power", Tone.LABEL))),
                new Line(List.of(new Segment("+9", Tone.VALUE), new Segment(" Damage", Tone.LABEL))),
                new Line(List.of(new Segment("+10%", Tone.VALUE), new Segment(" Crit Chance", Tone.LABEL))),
                new Line(List.of(new Segment("Has a chance to spawn a baby chicken", Tone.NOTE))),
                new Line(List.of(new Segment("Fired from the off hand", Tone.NOTE))),
                Line.BLANK,
                new Line(List.of(new Segment("Common Ammo", Tone.RARITY)))), lines);
    }

    /** The ending every ammunition has, whatever else it has: the blank line, then the footer, LAST. */
    @Test
    void theLastTwoLinesAreTheBlankThenTheFooter_onEveryShape() {
        for (AmmoDefinition a : List.of(ammo(0, 1.0, 0, null, false), ammo(12, 0.75, 0, null, false),
                ammo(9, 1.25, 0.10, "x", true), ammo(0, 1.0, 0, "Can Dye Sheep", true))) {
            List<Line> lines = AmmoTooltipLines.lines(a);
            assertEquals(Line.BLANK, lines.get(lines.size() - 2));
            assertEquals("Common " + AmmoTooltipLines.FOOTER_NOUN, lines.getLast().text());
            assertEquals(1, lines.stream().filter(Line::isBlank).count(), "one blank line, and only before the footer");
        }
    }

    @Test
    void theBlankLineIsNoSegments_andOnlyTheBlankIs() {
        assertTrue(Line.BLANK.isBlank());
        assertEquals(List.of(), Line.BLANK.segments());
        assertEquals(BLANK, Line.BLANK.text());
        assertFalse(new Line(List.of(new Segment("x", Tone.NOTE))).isBlank());
        assertThrows(IllegalArgumentException.class, () -> new Segment("", Tone.NOTE), "an empty segment is still refused");
    }

    @Test
    void aDamageOfZeroPrintsNoDamageLine() {
        assertEquals(List.of("+100% Power", BLANK, "Common Ammo"), texts(ammo(0, 1.0, 0, null, false)));
        assertEquals(List.of("+100% Power", "+6 Damage", BLANK, "Common Ammo"), texts(ammo(6, 1.0, 0, null, false)));
    }

    @Test
    void aCritChanceOfZeroPrintsNoCritLine() {
        assertEquals(List.of("+75% Power", "+12 Damage", BLANK, "Common Ammo"), texts(ammo(12, 0.75, 0, null, false)));
        assertEquals(List.of("+75% Power", "+12 Damage", "+5% Crit Chance", BLANK, "Common Ammo"),
                texts(ammo(12, 0.75, 0.05, null, false)));
    }

    @Test
    void theEffectSentenceIsTheAuthoredTextAndOnlyWhenAuthored() {
        assertEquals(List.of("+100% Power", "Can Dye Sheep", BLANK, "Common Ammo"),
                texts(ammo(0, 1.0, 0, "Can Dye Sheep", false)));
        assertEquals(List.of("+100% Power", BLANK, "Common Ammo"), texts(ammo(0, 1.0, 0, null, false)));
    }

    @Test
    void anOffHandOnlyAmmoGainsTheOffHandLineAfterItsSentence_beforeTheEnding() {
        assertEquals(List.of("+100% Power", "Can Dye Sheep", AmmoTooltipLines.OFF_HAND_LINE, BLANK, "Common Ammo"),
                texts(ammo(0, 1.0, 0, "Can Dye Sheep", true)));
        assertEquals(List.of("+100% Power", "Can Dye Sheep", BLANK, "Common Ammo"),
                texts(ammo(0, 1.0, 0, "Can Dye Sheep", false)));
    }

    @Test
    void theRarityWordIsTheTierInTitleCase() {
        String[] expected = {"Common", "Uncommon", "Rare", "Epic", "Legendary", "Exotic"};
        Rarity[] tiers = Rarity.values();
        assertEquals(expected.length, tiers.length, "a new tier needs its row here");
        for (int i = 0; i < tiers.length; i++) {
            AmmoDefinition a = new AmmoDefinition("t", List.of("flint"), tiers[i], 1, 1, 0, Optional.empty(), false);
            assertEquals(expected[i] + " Ammo", AmmoTooltipLines.lines(a).getLast().text());
        }
    }

    /** Executed, never predicted: every figure Ben wrote, and decimals only where authored. */
    @Test
    void numbersPrintAsAuthored_theWholeGrid() {
        double[][] percents = {{0.75, 75}, {1.0, 100}, {1.00, 100}, {1.25, 125}, {1.5, 150}, {2.0, 200}, {0.10, 10},
                {0.1, 10}, {0.05, 5}};
        for (double[] p : percents) {
            assertEquals(String.valueOf((long) p[1]), AmmoTooltipLines.percent(p[0]), "percent of " + p[0]);
        }
        assertEquals("33.3", AmmoTooltipLines.percent(0.333));
        assertEquals("12.5", AmmoTooltipLines.percent(0.125));
        String[][] numbers = {{"12", "12.0"}, {"6", "6"}, {"8", "8"}, {"3", "3"}, {"4", "4"}, {"9", "9"}, {"12.5", "12.5"},
                {"0.5", "0.5"}, {"100", "100"}};
        for (String[] n : numbers) {
            assertEquals(n[0], AmmoTooltipLines.number(Double.parseDouble(n[1])), "number of " + n[1]);
        }
    }

    @Test
    void aBlankEffectTextIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> ammo(1, 1, 0, "  ", false));
    }
}
