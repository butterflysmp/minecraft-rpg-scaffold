package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The plain-text armor tooltip lines.
 *
 * The headline is {@link #everySlotHasItsOwnFooterNoun} -- the switch has no default arm, so a fifth
 * slot is a compile error rather than a piece footered as something it is not.
 *
 * Note what is deliberately NOT tested here, because it deliberately does not happen: there is no
 * multiply-by-100. {@code ShieldLoreLines} needs a rounding pass because it turns an authored
 * FRACTION into a displayed PERCENT, and that multiply is where binary floating point stops agreeing
 * with the author (measured there: {@code 0.29 * 100 == 28.999999999999996}). Armor points are
 * already the stat's own unit, so the value passes through untouched and the only formatting is the
 * whole-number trim.
 *
 * Every expected string below was produced by EXECUTING the expression, not derived from reading the
 * code. Each test names the mutation it forces red.
 */
class ArmorLoreLinesTest {

    // --- The defense line -----------------------------------------------------------------------

    @Test
    void aWholeDefenseDropsItsTrailingZero() {
        // Content may legally author `defense: 3` or `defense: 3.0`; both are the same double and
        // both must print as "3". "Defense: 3.0" on a piece worth 3 is noise on every item.
        assertEquals("3", ArmorLoreLines.defenseValue(3));
        assertEquals("3", ArmorLoreLines.defenseValue(3.0));
        assertEquals("8", ArmorLoreLines.defenseValue(8));
        assertEquals("0", ArmorLoreLines.defenseValue(0));
        // Mutation: return String.valueOf(n) unconditionally -> "3.0" -> reddens.
    }

    @Test
    void aFractionalDefenseKeepsItsFractionRatherThanBeingRoundedAway() {
        // Nothing shipped authors one, but a future piece might, and silently truncating 2.5 to 2
        // would be a tooltip that disagrees with the stat by half a point.
        assertEquals("2.5", ArmorLoreLines.defenseValue(2.5));
        // Mutation: cast to (long) unconditionally -> "2" -> reddens.
    }

    @Test
    void theLabelAndValueConcatenateWithoutAStrayOrMissingSpace() {
        assertEquals("Defense: 8", ArmorLoreLines.defenseLabel(8));
        assertEquals("Defense: ", ArmorLoreLines.DEFENSE_LABEL);
        assertTrue(ArmorLoreLines.DEFENSE_LABEL.endsWith(" "),
                "the label carries its own trailing space so callers concatenate blindly");
        // Mutation: drop the trailing space from DEFENSE_LABEL -> "Defense:8" -> reddens.
    }

    @Test
    void theLabelSaysDefenseAndNotArmorSoItMatchesTheStatItReports() {
        // "Armor" is vanilla's word for the raw points, and vanilla's own mitigation from 20 points
        // is about 80%. This project's curve turns the same 20 into about 17%. A tooltip labelled
        // "Armor: 20" invites the player to read vanilla's number; "Defense: 20" points at the
        // stat and the action bar's field, which are what actually govern the hit.
        assertTrue(ArmorLoreLines.defenseLabel(20).startsWith("Defense"));
        assertFalse(ArmorLoreLines.defenseLabel(20).contains("Armor"));
        // Mutation: rename the label to "Armor: " -> reddens.
    }

    @Test
    void aFlatBonusValueLeadsWithItsSignAndDropsTheTrailingZero() {
        assertEquals("+30", ArmorLoreLines.bonusValue(30));
        assertEquals("+30", ArmorLoreLines.bonusValue(30.0));
        assertEquals("+10", ArmorLoreLines.bonusValue(10));
        assertEquals("+2.5", ArmorLoreLines.bonusValue(2.5), "a fractional bonus keeps its fraction");
        // Mutation: drop the "+" -> "30 Max Health" reads as a total rather than a bonus -> reddens.
    }

    @Test
    void everyStatLabelLeadsAndOnlyDefenseCarriesItsOwnSeparator() {
        // ALL stat lines read "Label: value" -- Defense, Health, and Mana when 2b adds it -- so the
        // block reads as one column. A bonus is told apart by the + on its VALUE, not by being
        // written backwards, which an earlier draft did ("+30 Max Health") and which reads as two
        // competing formats rather than as a distinction.
        assertEquals("Health", ArmorLoreLines.MAX_HEALTH_LABEL);
        assertFalse(ArmorLoreLines.MAX_HEALTH_LABEL.contains(":"),
                "the shared bonus helper supplies the separator, so the constants must not"
                        + " -- or Health and Mana could punctuate differently");

        // Defense carries its own ": " ONLY because its caller concatenates it directly rather than
        // going through the shared bonus helper. One place owns the punctuation for the rest.
        assertTrue(ArmorLoreLines.DEFENSE_LABEL.endsWith(": "));

        // The third stat, and the payoff of the uniform shape: it needed a constant and nothing
        // else. Three labels, one "Label: value" line, one shared renderer.
        assertEquals("Mana", ArmorLoreLines.MAX_MANA_LABEL);
        assertFalse(ArmorLoreLines.MAX_MANA_LABEL.contains(":"), "the helper supplies the separator");
        assertNotEquals(ArmorLoreLines.MAX_MANA_LABEL, ArmorLoreLines.MAX_HEALTH_LABEL,
                "two stats must not share a label");
        // Mutation: give MAX_HEALTH_LABEL a colon -> "Health:: +30" -> reddens.
    }

    // --- The footer noun ------------------------------------------------------------------------

    @Test
    void everySlotHasItsOwnFooterNoun() {
        assertEquals("Helmet", ArmorLoreLines.slotNoun(ArmorSlot.HEAD));
        assertEquals("Chestplate", ArmorLoreLines.slotNoun(ArmorSlot.CHEST));
        assertEquals("Leggings", ArmorLoreLines.slotNoun(ArmorSlot.LEGS));
        assertEquals("Boots", ArmorLoreLines.slotNoun(ArmorSlot.FEET));
        // Mutation: return the same noun for two arms -> reddens.
    }

    @Test
    void noTwoSlotsShareAFooterNounAndNoneIsBlank() {
        // A discovery-shaped check so a fifth slot is covered the day it is added, rather than
        // waiting for someone to remember to extend the four literals above. It asserts the walk is
        // non-empty first, for the reason CLAUDE.md records twice: a loop over nothing reads exactly
        // like a loop that passed.
        List<String> nouns = new ArrayList<>();
        for (ArmorSlot slot : ArmorSlot.values()) {
            String noun = ArmorLoreLines.slotNoun(slot);
            assertFalse(noun == null || noun.isBlank(), slot + " has no footer noun");
            assertFalse(nouns.contains(noun), slot + " reuses the noun '" + noun + "'");
            nouns.add(noun);
        }
        assertEquals(4, nouns.size(), "the walk must not be empty or short");
        // Mutation: point two arms at the same string -> reddens on the contains() check.
    }

    @Test
    void theFooterNounIsTheGenericSlotWordNotTheVanillaItemName() {
        // Leather's vanilla pieces are Cap, Tunic, Pants and Boots -- irregular, and authored per
        // piece as display_name. The FOOTER says what kind of gear the item is, the way a weapon's
        // reads "Rare Melee Weapon" rather than repeating its name. So a Leather Cap footers as
        // "Common Helmet", and that is correct rather than a mismatch to be fixed.
        assertEquals("Helmet", ArmorLoreLines.slotNoun(ArmorSlot.HEAD));
        assertFalse(ArmorLoreLines.slotNoun(ArmorSlot.HEAD).equals("Cap"));
        // Mutation: return "Cap" for HEAD to match leather -> every non-leather helmet footers
        // wrongly -> reddens.
    }

    @Test
    void everySetBonusLineCarriesBensRealNumberInHisUnit() {
        // B8: real numbers. The five types, each line pinned whole. U1 (the seat, 2026-11-27): the two REGEN lines are
        // in the stats sheet's unit, per five seconds with its suffix, whatever unit they were authored in. Ben, of the
        // golden set: "The golden set should also". Its strength is unchanged (2 per second), so it reads 10.
        assertEquals("+2 Health Regen/5s",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2)));
        assertEquals("+10 Mana Regen/5s",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.MANA_REGEN, 2)));
        assertEquals("+0.50 Health Regen/5s",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 0.5)),
                "a non-whole authored regen prints the sheet's two decimals");
        assertEquals("+1 Max Summons", ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1)));
        assertEquals("+100 Max Health",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100)));
        assertEquals("+40 Defense, scales with gear score", ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 40)));
        assertEquals("+50% Quiver Size",   // Q3: the PERCENT, since the resolved number depends on the weapon
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.QUIVER_SIZE_PERCENT, 50)));
        // Mutation: print the ENGINE value unconverted (0.4 for leather's regen) -> "+0.4 ..." -> reddens.
        // Mutation: print the AUTHORED value for mana regen (the old line) -> "+2 Mana Regen/5s" -> reddens.
        assertEquals("Set Bonus (4 pieces):", ArmorLoreLines.SET_BONUS_HEADER);
    }

    @Test
    void a3AStrikesLineCarriesItsOwnNumbers() {
        assertEquals("Wither Strike: 80 damage, 8 blocks, chains to 5, every 15s", ArmorLoreLines.setBonusLine(
                ArmorSetBonus.strike(new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "b", "s"), 2)));
        // Every number distinct from the row above, so a field read from the wrong place reddens.
        assertEquals("Fire Strike: 120 damage, 12 blocks, chains to 3, every 7.5s", ArmorLoreLines.setBonusLine(
                ArmorSetBonus.strike(new ArmorStrike(12, 120, 150, "fire", 3, 6, 100, "b", "s"), 4)));
    }

    @Test
    void a2TheHeaderPerCountIsTheExistingWordingAndTheTiersAreLowestFirst() {
        assertEquals(ArmorLoreLines.SET_BONUS_HEADER, ArmorLoreLines.setBonusHeader(4), "every pre-A2 set, byte for byte");
        assertEquals("Set Bonus (2 pieces):", ArmorLoreLines.setBonusHeader(2));
        assertEquals("Set Bonus (1 piece):", ArmorLoreLines.setBonusHeader(1));
        ArmorSetBonus four = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 9, 4);
        ArmorSetBonus two = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 3, 2);
        ArmorSetBonus twoB = new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 5, 2);
        var tiers = ArmorLoreLines.setBonusTiers(java.util.List.of(four, two, twoB));
        assertEquals(java.util.List.of(2, 4), java.util.List.copyOf(tiers.keySet()));
        assertEquals(java.util.List.of(two, twoB), tiers.get(2), "declared order within a tier");
        assertEquals(java.util.List.of(four), tiers.get(4));
    }
}
