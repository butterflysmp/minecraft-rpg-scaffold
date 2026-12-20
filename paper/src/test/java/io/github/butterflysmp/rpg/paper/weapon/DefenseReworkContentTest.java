package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE DEFENSE REWORK (Ben, 2026-12-20), read off the SHIPPED content and the SHIPPED renderers: the piece's Defense line,
 * its set-bonus line, and Protection's own line at a piece's score. EXECUTED against {@code content/armor/*.yml} and
 * {@code content/enchants/protection.yml} as {@code TrueTooltipsConsistencyTest.load} reads them. Every expected value is
 * a literal. The stat door ({@code DefenseModifierItems.scan}) needs a live player and is pinned by source scan in
 * {@code GearScoreWiringSignatureTest}.
 */
class DefenseReworkContentTest {

    /** core's DefenseReworkTest restates these authored values; this holds the content to them. */
    private static final Map<String, double[]> AUTHORED = Map.of(
            "leather", new double[]{5, 8, 7, 4}, "golden", new double[]{5, 8, 7, 4},
            "copper", new double[]{5, 8, 7, 4}, "chainmail", new double[]{5, 8, 7, 4},
            "iron", new double[]{10, 16, 14, 8},
            "wither_rot", new double[]{14, 18, 12, 10}, "voidren", new double[]{14, 18, 12, 10},
            "diamond", new double[]{15, 24, 21, 12}, "netherite", new double[]{15, 24, 21, 12});

    private static ArmorDefinition piece(TrueTooltipsConsistencyTest.Content c, String id) {
        return c.armor().stream().filter(a -> a.id().equals(id)).findFirst().orElseThrow(() -> new AssertionError(id));
    }

    private static List<String> lore(TrueTooltipsConsistencyTest.Content c, String id, EnchantState state, int score) {
        return TrueTooltipsConsistencyTest.plain(ArmorItems.statLore(piece(c, id), state, c.enchants(), OptionalInt.of(score)));
    }

    @Test
    void theContentAuthorsTheDefenseCoresTableAssumes() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        List<String> wrong = new ArrayList<>();
        int seen = 0;
        for (ArmorDefinition a : c.armor()) {
            Optional<String> set = a.set();
            if (set.isEmpty()) continue;
            double[] expected = AUTHORED.get(set.get());
            if (expected == null) { wrong.add("a set the table does not know: " + set.get()); continue; }
            seen++;
            if (a.defense() != expected[a.slot().ordinal()]) wrong.add(a.id() + " authors " + a.defense());
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
        assertEquals(9 * ArmorSlot.values().length, seen, "control: every piece of the nine sets was read");
    }

    /** docs/PLAYTEST.md's numbers: a diamond helmet at 400 reads 135, and 171 with Protection III. */
    @Test
    void theDiamondHelmetsDefenseLine() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        assertTrue(lore(c, "diamond_helmet", EnchantState.empty(), 100).contains("Defense: 15"));
        assertTrue(lore(c, "diamond_helmet", EnchantState.empty(), 400).contains("Defense: 135"),
                lore(c, "diamond_helmet", EnchantState.empty(), 400).toString());
        assertTrue(lore(c, "diamond_helmet", TrueTooltipsConsistencyTest.activeAt("protection", 3), 400)
                .contains("Defense: 171"));
        assertTrue(lore(c, "diamond_helmet", TrueTooltipsConsistencyTest.activeAt("protection", 3), 100)
                .contains("Defense: 24"), "at 100, today's 15 + 9");
        assertTrue(lore(c, "leather_helmet", EnchantState.empty(), 250).contains("Defense: 50"));
    }

    /**
     * The set-bonus line shows the AUTHORED Defense and Ben's words, whatever the piece's score (Ben, 2026-12-20: "Base
     * number, with words (Recommended)": "Every piece says '+20 Defense, scales with gear score' (Netherite +40)"). Each
     * expected line is matched WHOLE (a list element), so a line that lost or gained its suffix fails.
     */
    @Test
    void theSetBonusLineShowsTheBaseNumberWithBensWords() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        for (int score : new int[]{100, 400}) {
            List<String> diamond = lore(c, "diamond_helmet", EnchantState.empty(), score);
            assertTrue(diamond.contains("+20 Defense, scales with gear score"), score + ": " + diamond);
            List<String> netherite = lore(c, "netherite_boots", EnchantState.empty(), score);
            assertTrue(netherite.contains("+40 Defense, scales with gear score"), score + ": " + netherite);
        }
        assertTrue(TrueTooltipsConsistencyTest.plain(ArmorLore.build(piece(c, "diamond_helmet")))
                .contains("+20 Defense, scales with gear score"), "with no item, the same line");
    }

    /** Every other bonus type's line is exactly as it was: no suffix (iron's Max Health, leather's regen). */
    @Test
    void aNonDefenseSetLineCarriesNoSuffix() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        for (int score : new int[]{100, 400}) {
            List<String> iron = lore(c, "iron_helmet", EnchantState.empty(), score);
            assertTrue(iron.contains("+100 Max Health"), "Ben: \"No, keep +100\" " + iron);
            List<String> leather = lore(c, "leather_helmet", EnchantState.empty(), score);
            assertTrue(leather.contains("+2 Health Regen/5s"), score + ": " + leather);
            for (String line : iron) assertTrue(!line.contains("scales with gear score"), line);
            for (String line : leather) assertTrue(!line.contains("scales with gear score"), line);
        }
    }

    /** Protection's own line says what that level really adds on THIS piece: value x score / 100. */
    @Test
    void protectionsLineIsWhatItAddsOnThePiece() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        EnchantDefinition protection = c.enchants().find("protection").orElseThrow();
        assertEquals("+9 Defense", EnchantEffectLine.bare(protection, 3, GearClass.ARMOR, id -> Optional.empty(),
                RangerType.BOW, 100));
        assertEquals("+36 Defense", EnchantEffectLine.bare(protection, 3, GearClass.ARMOR, id -> Optional.empty(),
                RangerType.BOW, 400));
        assertEquals("+12 Defense", EnchantEffectLine.bare(protection, 1, GearClass.ARMOR, id -> Optional.empty(),
                RangerType.BOW, 400));
        assertEquals(" (+24 Defense)", EnchantEffectLine.of(protection, 2, GearClass.ARMOR, id -> Optional.empty(),
                RangerType.BOW, 400));
        assertEquals("+9 Defense", EnchantEffectLine.bare(protection, 3, GearClass.ARMOR), "with no item, the authored value");
        assertEquals("+4.5 Defense", EnchantEffectLine.bare(protection, 1, GearClass.ARMOR, id -> Optional.empty(),
                RangerType.BOW, 150), "trimmed, as the piece's own Defense line prints it, never rounded");
        // And it is exactly the step Protection puts on the piece's own Defense line at that score: 171 - 135.
        assertTrue(lore(c, "diamond_helmet", TrueTooltipsConsistencyTest.activeAt("protection", 3), 400).contains("Defense: 171"));
    }
}
