package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision.Worn;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B2 (the seat, 2026-11-25), as a table: ACTIVE exactly when all four worn slots hold pieces of the same set. A BROKEN
 * piece still counts (Ben: "No a broken piece doesn't break the set"). Minted and untagged pieces resolve through the
 * same lookup (A3) before they arrive here, so the decision sees definitions and cannot tell them apart -- which is the
 * point of the mixed row.
 */
class ArmorSetDecisionTest {

    private static final List<ArmorSetBonus> IRON_BONUS = List.of(new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100));
    private static final List<ArmorSetBonus> GOLD_BONUS = List.of(new ArmorSetBonus(ArmorSetBonus.Type.MANA_REGEN, 2));

    private static ArmorDefinition piece(String tier, ArmorSlot slot, List<ArmorSetBonus> bonus) {
        String id = tier + "_" + slot.name().toLowerCase();
        return new ArmorDefinition(id, id, Rarity.COMMON, id, slot, 5, List.of(), Optional.empty(),
                Optional.of(tier), bonus);
    }

    private static Map<ArmorSlot, Worn> worn(String headTier, String chestTier, String legsTier, String feetTier,
                                             boolean... broken) {
        Map<ArmorSlot, Worn> w = new EnumMap<>(ArmorSlot.class);
        String[] tiers = {headTier, chestTier, legsTier, feetTier};
        ArmorSlot[] slots = ArmorSlot.values();
        for (int i = 0; i < 4; i++) {
            boolean b = broken.length > i && broken[i];
            if (tiers[i] == null) {
                w.put(slots[i], new Worn(Optional.empty(), b));
            } else {
                List<ArmorSetBonus> bonus = tiers[i].equals("iron") ? IRON_BONUS : GOLD_BONUS;
                w.put(slots[i], new Worn(Optional.of(piece(tiers[i], slots[i], bonus)), b));
            }
        }
        return w;
    }

    /**
     * The rows written before A2 ask about ONE set: at most one can be active when every entry needs four, so the list is
     * read as an optional, and a second entry would fail the row rather than be ignored.
     */
    private static Optional<ArmorSetDecision.ActiveSet> one(Map<ArmorSlot, Worn> worn) {
        List<ArmorSetDecision.ActiveSet> all = ArmorSetDecision.active(worn);
        assertTrue(all.size() <= 1, all.toString());
        return all.stream().findFirst();
    }

    // ---- A2 (the seat, 2026-12-03): a set bonus declares how many pieces it needs ----

    private static final ArmorSetBonus STRIKE2 = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 7, 2);
    private static final ArmorSetBonus STRIKE4 = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 11, 4);
    private static final ArmorSetBonus HEALTH3 = new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 13, 3);
    private static final List<ArmorSetBonus> TIERED = List.of(STRIKE2, STRIKE4, HEALTH3);

    /** Head, chest, legs, feet: "t" is a piece of the tiered set, "iron" an iron piece, null nothing. */
    private static Map<ArmorSlot, Worn> tiered(String... slots) {
        Map<ArmorSlot, Worn> w = new EnumMap<>(ArmorSlot.class);
        for (int i = 0; i < 4; i++) {
            ArmorSlot slot = ArmorSlot.values()[i];
            if (slots[i] == null) w.put(slot, new Worn(Optional.empty(), false));
            else if (slots[i].equals("t")) w.put(slot, new Worn(Optional.of(piece("t", slot, TIERED)), false));
            else w.put(slot, new Worn(Optional.of(piece(slots[i], slot, IRON_BONUS)), false));
        }
        return w;
    }

    @Test
    void liveIsTheHighestCountMetPerKindAndDifferentKindsAreIndependent() {
        // The whole grid, worn 0 to 4: one kind at 2 and 4, another at 3.
        assertEquals(List.of(), ArmorSetBonus.live(TIERED, 0));
        assertEquals(List.of(), ArmorSetBonus.live(TIERED, 1));
        assertEquals(List.of(STRIKE2), ArmorSetBonus.live(TIERED, 2));
        assertEquals(List.of(STRIKE2, HEALTH3), ArmorSetBonus.live(TIERED, 3));
        assertEquals(List.of(STRIKE4, HEALTH3), ArmorSetBonus.live(TIERED, 4), "never both tiers of one kind");
        // Mutation: drop the highest-per-kind filter -> STRIKE2 also live at 4 -> reddens.
    }

    @Test
    void twoEntriesOfOneKindAtTheSameCountAreBothLiveAsBeforeA2() {
        ArmorSetBonus a = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5);
        ArmorSetBonus b = new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 6);
        assertEquals(List.of(a, b), ArmorSetBonus.live(List.of(a, b), 4));
    }

    @Test
    void anEntryWithNoCountNeedsTheFullSet() {
        assertEquals(4, new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5).pieces());
        assertEquals(ArmorSlot.values().length, ArmorSetBonus.FULL_SET);
    }

    @Test
    void aTieredSetIsActiveFromTwoPiecesWithOnlyItsLiveEntries() {
        assertEquals(List.of(), ArmorSetDecision.active(tiered("t", null, null, null)), "one piece: nothing");
        assertEquals(List.of(new ArmorSetDecision.ActiveSet("t", 2, List.of(STRIKE2))),
                ArmorSetDecision.active(tiered("t", null, "t", null)));
        assertEquals(List.of(new ArmorSetDecision.ActiveSet("t", 3, List.of(STRIKE2, HEALTH3))),
                ArmorSetDecision.active(tiered("t", "t", "iron", "t")), "three, beside an iron piece");
        assertEquals(List.of(new ArmorSetDecision.ActiveSet("t", 4, List.of(STRIKE4, HEALTH3))),
                ArmorSetDecision.active(tiered("t", "t", "t", "t")));
        // Mutation: require all four slots (the pre-A2 rule) -> the 2- and 3-piece rows read empty -> reddens.
    }

    @Test
    void twoTieredPiecesBesideTwoIronPiecesActivateOnlyTheTieredSet() {
        // Iron's one entry needs four, so two iron pieces give nothing: the existing sets read as before.
        assertEquals(List.of(new ArmorSetDecision.ActiveSet("t", 2, List.of(STRIKE2))),
                ArmorSetDecision.active(tiered("t", "iron", "iron", "t")));
    }

    @Test
    void aTieredPieceInTheWrongSlotDoesNotCount() {
        Map<ArmorSlot, Worn> w = tiered("t", null, null, null);
        w.put(ArmorSlot.FEET, new Worn(Optional.of(piece("t", ArmorSlot.LEGS, TIERED)), false));
        assertEquals(List.of(), ArmorSetDecision.active(w));
    }

    @Test
    void contributionsCarryOnlyTheLiveTier() {
        var c = ArmorSetContributions.of(ArmorSetDecision.active(tiered("t", "t", "t", null)));
        assertEquals(Map.of("armorset:t", 7.0), c.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.DEFENSE));
        var c4 = ArmorSetContributions.of(ArmorSetDecision.active(tiered("t", "t", "t", "t")));
        assertEquals(Map.of("armorset:t", 11.0), c4.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.DEFENSE),
                "11, not 7 + 11");
    }

    @Test
    void fourOfOneSetIsActive() {
        var active = one(worn("iron", "iron", "iron", "iron"));
        assertEquals(Optional.of("iron"), active.map(ArmorSetDecision.ActiveSet::id));
        assertEquals(IRON_BONUS, active.get().bonuses());
    }

    @Test
    void threeAndOneOtherIsNot() {
        assertTrue(one(worn("iron", "iron", "golden", "iron")).isEmpty());
        // Mutation: activate on the HEAD's set alone -> iron -> reddens.
    }

    @Test
    void threeAndAnEmptySlotIsNot() {
        assertTrue(one(worn("iron", "iron", "iron", null)).isEmpty());
        // Mutation: skip empty slots instead of failing on them -> iron -> reddens.
    }

    @Test
    void fourWithOneBrokenIsStillActive() {
        assertEquals(Optional.of("iron"), one(worn("iron", "iron", "iron", "iron",
                false, true, false, false)).map(ArmorSetDecision.ActiveSet::id), "Ben: a broken piece does not break it");
        // Mutation: refuse a broken piece -> empty -> reddens.
    }

    @Test
    void fourAllBrokenIsStillActive() {
        assertEquals(Optional.of("iron"), one(worn("iron", "iron", "iron", "iron",
                true, true, true, true)).map(ArmorSetDecision.ActiveSet::id));
    }

    @Test
    void mintedAndUntaggedMixedIsActiveBecauseBothResolveToTheSameDefinitions() {
        // A3: an untagged chestplate resolves by material to the SAME definition a minted one carries, so the map
        // built from two minted and two untagged pieces is identical to four minted. Stated as that identity.
        Map<ArmorSlot, Worn> minted = worn("golden", "golden", "golden", "golden");
        Map<ArmorSlot, Worn> mixed = worn("golden", "golden", "golden", "golden");
        assertEquals(minted, mixed);
        assertEquals(Optional.of("golden"), one(mixed).map(ArmorSetDecision.ActiveSet::id));
    }

    @Test
    void aPieceInTheWrongSlotOrWithNoSetBreaksIt() {
        Map<ArmorSlot, Worn> w = worn("iron", "iron", "iron", "iron");
        w.put(ArmorSlot.FEET, new Worn(Optional.of(new ArmorDefinition("x", "x", Rarity.COMMON, "x", ArmorSlot.FEET,
                5, List.of())), false));
        assertTrue(one(w).isEmpty(), "a piece with no set");
        Map<ArmorSlot, Worn> v = worn("iron", "iron", "iron", "iron");
        v.put(ArmorSlot.FEET, new Worn(Optional.of(piece("iron", ArmorSlot.HEAD, IRON_BONUS)), false));
        assertTrue(one(v).isEmpty(), "a helmet in the feet slot");
    }

    @Test
    void lessThanFourSlotsIsNot() {
        Map<ArmorSlot, Worn> w = worn("iron", "iron", "iron", "iron");
        w.remove(ArmorSlot.LEGS);
        assertTrue(one(w).isEmpty());
    }
}
