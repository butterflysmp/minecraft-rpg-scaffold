package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision.Worn;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ELYTRA AS ONE OF OUR ITEMS (Ben, 2026-12-19), the core half: a Rare chest piece of no set, unscored ("Enchants
 * only"), worn by gliding only ("Gliding only"), footered "Elytra". Every decision here is pure; the paper half carries
 * them out and is pinned by its own wiring and content tests.
 */
class ElytraPieceTest {

    /** The shipped elytra's numbers (content/armor/elytra.yml), built here so core needs no loader. */
    static final ArmorDefinition ELYTRA = new ArmorDefinition("elytra", "Elytra", Rarity.RARE, "elytra", ArmorSlot.CHEST,
            0, List.of(), Optional.of("elytra"), Optional.empty(), List.of(), true, ArmorDefinition.Wear.GLIDE,
            Optional.of("Elytra"));

    private static final ArmorDefinition CHESTPLATE = new ArmorDefinition("diamond_chestplate", "Diamond Chestplate",
            Rarity.RARE, "diamond_chestplate", ArmorSlot.CHEST, 18, List.of(), Optional.empty(), Optional.of("diamond"),
            List.of(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5)));

    // ---------------------------------------------------------------- the record's defaults

    @Test
    void everyPieceBeforeTheElytraIsScoredWornByHitsAndFooteredByItsSlot() {
        assertFalse(CHESTPLATE.unscored());
        assertEquals(ArmorDefinition.Wear.HIT, CHESTPLATE.wear());
        assertEquals(Optional.empty(), CHESTPLATE.footerNoun());
        ArmorDefinition nulls = new ArmorDefinition("x", "X", Rarity.COMMON, "x", ArmorSlot.HEAD, 1, List.of(),
                Optional.empty(), Optional.empty(), List.of(), false, null, Optional.of("  "));
        assertEquals(ArmorDefinition.Wear.HIT, nulls.wear(), "an absent wear is the armour's own hit wear");
        assertEquals(Optional.empty(), nulls.footerNoun(), "a blank footer word is none");
    }

    @Test
    void theWearTokenReadsEitherCaseAndRefusesAnythingElse() {
        assertEquals(ArmorDefinition.Wear.GLIDE, ArmorDefinition.Wear.fromToken("glide"));
        assertEquals(ArmorDefinition.Wear.HIT, ArmorDefinition.Wear.fromToken(" HIT "));
        assertNull(ArmorDefinition.Wear.fromToken("gliding"));
        assertNull(ArmorDefinition.Wear.fromToken(null));
    }

    // ---------------------------------------------------------------- E5: wear, gliding only

    @Test
    void aHitWearsAChestplateAndNeverTheElytra() {
        assertTrue(ArmorWear.wearsOnHit(CHESTPLATE));
        assertFalse(ArmorWear.wearsOnHit(ELYTRA), "BEN: being hit does not wear it");
        // Mutation (4): wearsOnHit answers true for every piece -> reddens here.
    }

    @Test
    void theNormalGamesWearIsCancelledOnAChestplateAndLetThroughOnTheElytra() {
        assertTrue(ArmorWear.cancelsVanillaWear(CHESTPLATE), "D4', as before: ours replaces vanilla's on a chestplate");
        assertFalse(ArmorWear.cancelsVanillaWear(ELYTRA), "the elytra's only wear is the normal game's gliding");
        assertFalse(ArmorWear.floorsVanillaWear(CHESTPLATE));
        assertTrue(ArmorWear.floorsVanillaWear(ELYTRA));
        // Mutation (5): cancelsVanillaWear answers true for every piece -> reddens here.
    }

    /**
     * The elytra's glide wear through the tools' floor, on Rare's 1365 bar (the shipped maximum). READ, 26.3: one glide
     * tick lands 1 ({@code updateFallFlying}); {@code canGlideUsing} refuses a glider whose {@code nextDamageWillBreak},
     * damage at max - 1. So 1364 is 1 use left and the glide stops there; the floor keeps it there.
     */
    @Test
    void glideWearStopsAtOneUseLeftAndNeverDestroysIt() {
        int max = 1365;
        boolean ours = ArmorWear.floorsVanillaWear(ELYTRA);
        ToolWear.Decision first = ToolWear.decide(ours, 0, 1, max, 0, () -> 0.0);
        assertEquals(ToolWear.Action.LEAVE, first.action(), "a fresh elytra takes the normal game's 1 untouched");
        ToolWear.Decision crossing = ToolWear.decide(ours, 1363, 1, max, 0, () -> 0.0);
        assertEquals(ToolWear.Action.LEAVE, crossing.action(), "1363 + 1 = 1364, one use left: lands");
        assertTrue(crossing.tellPlayer(), "and the crossing into broken is told");
        ToolWear.Decision atFloor = ToolWear.decide(ours, 1364, 1, max, 0, () -> 0.0);
        assertEquals(ToolWear.Action.CANCEL, atFloor.action(), "at one use left the normal game's wear is cancelled");
        assertTrue(Durability.isBroken(1364, max), "1364 of 1365 is our broken, the normal game's last use");
        // Mutation (6): floorsVanillaWear answers false -> decide(false, 1364, ...) LEAVEs the 1, 0 left -> reddens here.
    }

    @Test
    void ourUnbreakingIsRolledOnTheElytrasGlideWear() {
        boolean ours = ArmorWear.floorsVanillaWear(ELYTRA);
        // Unbreaking III spares a point when the draw is at or above 1 / (III + 1) = 0.25 (core's Unbreaking.consumes).
        assertEquals(ToolWear.Action.CANCEL, ToolWear.decide(ours, 10, 1, 1365, 3, () -> 0.9).action(), "spared");
        assertEquals(ToolWear.Action.LEAVE, ToolWear.decide(ours, 10, 1, 1365, 3, () -> 0.0).action(), "consumed");
    }

    // ---------------------------------------------------------------- E6: durability, the same share of the bar

    @Test
    void aConvertedElytraKeepsTheSameShareOfItsBar() {
        // READ, 26.3 Items.ELYTRA: durability 432. Rare: 1365 (content/durability.yml).
        assertEquals(0, Durability.rescale(0, 432, 1365), "a fresh elytra arrives fresh");
        assertEquals(683, Durability.rescale(216, 432, 1365), "half worn stays half worn: 216/432 -> 683/1365");
        assertEquals(1364, Durability.rescale(431, 432, 1365), "a broken elytra (1 use left) stays broken: 1364/1365");
    }

    // ---------------------------------------------------------------- E3: unscored

    @Test
    void theElytraCarriesNoScoreAndTakesNoSeatWornOrCarried() {
        assertFalse(GearScore.carriesScore(GearClass.ARMOR, ELYTRA.unscored()), "never stamped");
        assertTrue(GearScore.carriesScore(GearClass.ARMOR, CHESTPLATE.unscored()), "a chestplate still is");

        GearScore.Carried elytra = new GearScore.Carried(GearScore.Kind.ARMOR, ELYTRA.slot(), ELYTRA.unscored(),
                OptionalInt.of(500));
        GearScore.Carried chest = new GearScore.Carried(GearScore.Kind.ARMOR, CHESTPLATE.slot(), CHESTPLATE.unscored(),
                OptionalInt.of(200));
        assertEquals(Optional.empty(), GearScore.seatOf(elytra));
        // Worn alone (or carried alone: the walk passes both the same way), the chest seat stays empty.
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, GearScore.bestFive(List.of(elytra)));
        // Beside a 200 chestplate, even a hand-stamped 500 on the elytra does not take the seat.
        assertArrayEquals(new int[] {0, 200, 0, 0, 0}, GearScore.bestFive(List.of(elytra, chest)));
        // Mutation (3): ELYTRA declared scored (unscored false) -> the seat reads 500 -> reddens here.
    }

    // ---------------------------------------------------------------- no set

    @Test
    void wearingTheElytraBreaksAFourPieceSet() {
        Map<ArmorSlot, Worn> worn = new EnumMap<>(ArmorSlot.class);
        for (ArmorSlot slot : ArmorSlot.values()) {
            ArmorDefinition p = slot == ArmorSlot.CHEST ? ELYTRA
                    : new ArmorDefinition("diamond_" + slot, "D", Rarity.RARE, "diamond_" + slot, slot, 5, List.of(),
                    Optional.empty(), Optional.of("diamond"), List.of(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5)));
            worn.put(slot, new Worn(Optional.of(p), false));
        }
        assertEquals(List.of(), ArmorSetDecision.active(worn), "three diamond pieces and an elytra: no 4-piece bonus");
        worn.put(ArmorSlot.CHEST, new Worn(Optional.of(CHESTPLATE), false));
        assertEquals(1, ArmorSetDecision.active(worn).size(), "the control: the chestplate back on, the set is live");
    }

    // ---------------------------------------------------------------- E9: what the tooltip says

    @Test
    void theFooterCallsItAnElytraAndEveryOtherPieceByItsSlot() {
        assertEquals("Elytra", ArmorLoreLines.footerNoun(ELYTRA));
        assertEquals("Chestplate", ArmorLoreLines.footerNoun(CHESTPLATE));
        // Mutation (8): footerNoun ignores the authored word -> "Chestplate" for the elytra -> reddens here.
    }

    @Test
    void aZeroDefenseIsSilentAndAnyDefenseShows() {
        assertFalse(ArmorLoreLines.showsDefense(0));
        assertTrue(ArmorLoreLines.showsDefense(0.5));
        assertTrue(ArmorLoreLines.showsDefense(4));
    }

    // ---------------------------------------------------------------- coverage at boot

    @Test
    void aPieceOnAWearableWithNoArmourPointsIsNotReportedAsMissingArmour() {
        Map<String, ArmorSlot> armour = Map.of();
        Map<String, ArmorSlot> wearable = Map.of("elytra", ArmorSlot.CHEST, "carved_pumpkin", ArmorSlot.HEAD);
        assertEquals(List.of(), ArmorCoverage.problems(armour, wearable, List.of(ELYTRA), Set.of()),
                "the elytra is worn in the chest: no problem, and an unauthored pumpkin is not one either");
        assertEquals(List.of("armor 'elytra' names 'elytra', which is not armor the server has; it will mint as a leather"
                        + " fallback"), ArmorCoverage.problems(armour, List.of(ELYTRA), Set.of()),
                "the control: without the wearable map it is reported, as it was before");
        ArmorDefinition wrongSlot = new ArmorDefinition("elytra", "Elytra", Rarity.RARE, "elytra", ArmorSlot.HEAD, 0,
                List.of());
        assertEquals(List.of("armor 'elytra' is authored under HEAD but 'elytra' is worn in CHEST; it would contribute"
                + " nothing"), ArmorCoverage.problems(armour, wearable, List.of(wrongSlot), Set.of()));
    }
}
