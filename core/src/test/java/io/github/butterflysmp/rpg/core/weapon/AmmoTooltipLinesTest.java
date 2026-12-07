package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Line;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Segment;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines.Tone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A1 (the seat's brief, 2026-12-07): the lines an ammunition shows, one rule per test. The eight shipped entries are
 * executed against a golden file in {@code paper/} ({@code AmmoTooltipGoldenTest}), where the loader can read them.
 */
class AmmoTooltipLinesTest {

    private static AmmoDefinition ammo(double damage, double power, double crit, String effectText, boolean offHand) {
        return new AmmoDefinition("t", List.of("gold_nugget"), Rarity.COMMON, damage, power, crit, Optional.empty(),
                offHand, Optional.ofNullable(effectText));
    }

    private static List<String> texts(AmmoDefinition a) {
        return AmmoTooltipLines.lines(a).stream().map(Line::text).toList();
    }

    @Test
    void everyLineInTheBriefsOrder_withTheirTones() {
        List<Line> lines = AmmoTooltipLines.lines(ammo(9, 1.25, 0.10, "Has a chance to spawn a baby chicken", true));
        assertEquals(List.of(
                new Line(List.of(new Segment("Common Ammo", Tone.RARITY))),
                new Line(List.of(new Segment("+125%", Tone.VALUE), new Segment(" Power", Tone.LABEL))),
                new Line(List.of(new Segment("+9", Tone.VALUE), new Segment(" Damage", Tone.LABEL))),
                new Line(List.of(new Segment("+10%", Tone.VALUE), new Segment(" Crit Chance", Tone.LABEL))),
                new Line(List.of(new Segment("Has a chance to spawn a baby chicken", Tone.NOTE))),
                new Line(List.of(new Segment("Fired from the off hand", Tone.NOTE)))), lines);
    }

    @Test
    void aDamageOfZeroPrintsNoDamageLine() {
        assertEquals(List.of("Common Ammo", "+100% Power"), texts(ammo(0, 1.0, 0, null, false)));
        assertEquals(List.of("Common Ammo", "+100% Power", "+6 Damage"), texts(ammo(6, 1.0, 0, null, false)));
    }

    @Test
    void aCritChanceOfZeroPrintsNoCritLine() {
        assertEquals(List.of("Common Ammo", "+75% Power", "+12 Damage"), texts(ammo(12, 0.75, 0, null, false)));
        assertEquals(List.of("Common Ammo", "+75% Power", "+12 Damage", "+5% Crit Chance"),
                texts(ammo(12, 0.75, 0.05, null, false)));
    }

    @Test
    void theEffectSentenceIsTheAuthoredTextAndOnlyWhenAuthored() {
        assertEquals(List.of("Common Ammo", "+100% Power", "Can Dye Sheep"), texts(ammo(0, 1.0, 0, "Can Dye Sheep", false)));
        assertEquals(List.of("Common Ammo", "+100% Power"), texts(ammo(0, 1.0, 0, null, false)));
    }

    @Test
    void anOffHandOnlyAmmoGainsTheOffHandLineLast() {
        assertEquals(List.of("Common Ammo", "+100% Power", "Can Dye Sheep", AmmoTooltipLines.OFF_HAND_LINE),
                texts(ammo(0, 1.0, 0, "Can Dye Sheep", true)));
        assertEquals(List.of("Common Ammo", "+100% Power", "Can Dye Sheep"), texts(ammo(0, 1.0, 0, "Can Dye Sheep", false)));
    }

    @Test
    void theRarityWordIsTheTierInTitleCase() {
        String[] expected = {"Common", "Uncommon", "Rare", "Epic", "Legendary", "Exotic"};
        Rarity[] tiers = Rarity.values();
        assertEquals(expected.length, tiers.length, "a new tier needs its row here");
        for (int i = 0; i < tiers.length; i++) {
            AmmoDefinition a = new AmmoDefinition("t", List.of("flint"), tiers[i], 1, 1, 0, Optional.empty(), false);
            assertEquals(expected[i] + " Ammo", AmmoTooltipLines.lines(a).get(0).text());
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
