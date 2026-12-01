package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ENCHANTABLE ACCESSORIES, the core half (the seat's brief of 2026-11-30, E1 E2 E3 E5 E6). The paper half (the loader, the
 * one value function, the table) is {@code AccessoryEnchantsPaperTest}.
 */
class AccessoryEnchantsTest {

    private static final AccessoryEnchant MANA_BANK_1 = new AccessoryEnchant("mana_bank", 1);

    private static AccessoryDefinition necklace(List<AccessoryEnchant> enchants, Map<AccessoryStat, Double> modifiers,
                                                AccessoryBehaviour behaviour) {
        return new AccessoryDefinition("mana_necklace", "Mana Necklace", Rarity.COMMON, "echo_shard",
                AccessorySlotKind.UNIVERSAL, null, null, modifiers, List.of(), behaviour, enchants);
    }

    private static String refusal(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    // ---- E1: the declaration ----

    @Test
    void e1_oneDeclaredEnchantAndNothingElseLoads() {
        AccessoryDefinition d = necklace(List.of(MANA_BANK_1), Map.of(), null);
        assertEquals(List.of(MANA_BANK_1), d.enchants());
    }

    // e1_moreThanOneIsRefusedByNameQuotingBen was REMOVED with MAX_ENCHANTS (the seat's M1, 2026-11-30; Ben: "Lift the cap
    // generally"). Its replacements are AccessoryMultiEnchantTest's m1_* rows: the column cap, and the same id twice.

    @Test
    void e1_anEnchantBesideModifiersOrABehaviourIsRefusedQuotingBen() {
        String withModifiers = refusal(() -> necklace(List.of(MANA_BANK_1), Map.of(AccessoryStat.MAX_MANA, 5.0), null));
        assertTrue(withModifiers.contains("modifiers") && withModifiers.contains("The enchants are the only thing"),
                withModifiers);
        String withBehaviour = refusal(() -> new AccessoryDefinition("t", "T", Rarity.RARE, "book",
                AccessorySlotKind.CLASS, io.github.butterflysmp.rpg.core.weapon.WeaponClass.MAGE, AccessoryType.TOME,
                Map.of(), List.of(), AccessoryFixtures.radiantPulse(), List.of(MANA_BANK_1)));
        assertTrue(withBehaviour.contains("a behaviour") && withBehaviour.contains("The enchants are the only thing"),
                withBehaviour);
    }

    @Test
    void e1_startsAtOutsideTheModelIsRefusedAndNothingAtAllIsStillRefused() {
        // starts_at 0 is a model value since M2 (LOCKED); the definition refuses it on entry 1 (AccessoryMultiEnchantTest).
        assertTrue(refusal(() -> new AccessoryEnchant("mana_bank", -1)).contains("starts_at -1"));
        assertTrue(refusal(() -> new AccessoryEnchant("mana_bank", 4)).contains("starts_at 4"));
        assertTrue(refusal(() -> new AccessoryEnchant(" ", 1)).contains("needs an id"));
        // The eight's rule is untouched: no modifiers, no behaviour and no enchant is "changes nothing".
        assertTrue(refusal(() -> necklace(List.of(), Map.of(), null)).contains("has no modifiers"));
    }

    @Test
    void e1_theShippedShapesDeclareNoEnchant() {
        assertEquals(List.of(), AccessoryFixtures.wardCharm().enchants());
        assertEquals(List.of(), AccessoryFixtures.healingTome().enchants());
        assertTrue(AccessoryFixtures.blinkTome().enchants().isEmpty());
    }

    // ---- E2: which effects may sit on an accessory, a property of the EFFECT ----

    @Test
    void e2_maxManaDeclaresAWearerStat_andItIsTheAccessoryMaxManaStat() {
        EnumSet<EnchantEffect> declaring = EnumSet.noneOf(EnchantEffect.class);
        for (EnchantEffect e : EnchantEffect.values()) if (e.wearerStat() != null) declaring.add(e);
        // MAX_MANA alone until the seat's M6 (2026-11-30) declared MANA_REGEN too (AccessoryMultiEnchantTest.m6_*).
        assertEquals(EnumSet.of(EnchantEffect.MAX_MANA, EnchantEffect.MANA_REGEN, EnchantEffect.MAX_HEALTH, EnchantEffect.HEALTH_REGEN), declaring); // + G3
        assertSame(AccessoryStat.MAX_MANA, EnchantEffect.MAX_MANA.wearerStat());
        // Control: the sweep saw every effect (an empty values() would pass the equality above only if MAX_MANA were absent).
        assertTrue(EnchantEffect.values().length > 20, "control: the sweep covered the effects");
        // Mutation: MAX_MANA -> MAX_MANA (no argument) -> reddens; CRIT_CHANCE(AccessoryStat.CRIT_CHANCE) -> reddens.
    }

    // ---- E3: minted active, one slot, one candidate, nothing random ----

    @Test
    void e3_theMintedStateIsOneActiveCandidateAtStartsAt_andIdenticalEveryTime() {
        EnchantState s = GuaranteedEnchant.minted(MANA_BANK_1);
        assertEquals(new EnchantState(List.of(new EnchantSlot(List.of(new EnchantCandidate("mana_bank", 1)), 0))), s);
        assertEquals(1, s.activeLevel("mana_bank"), "active at I, no unlock");
        for (int i = 0; i < 50; i++) assertEquals(s, GuaranteedEnchant.minted(MANA_BANK_1), "deterministic");
        assertEquals(2, GuaranteedEnchant.minted(new AccessoryEnchant("mana_bank", 2)).activeLevel("mana_bank"),
                "starts_at is honoured, not a constant 1");
        // Mutation: guaranteed(..) with activeIndex NONE -> reddens (activeLevel 0).
    }

    // ---- E6: a missing or unreadable level loads as starts_at, never above ----

    @Test
    void e6_aLegalBoughtLevelIsKept_andEveryIllegalShapeReadsAsStartsAt() {
        EnchantState level3 = EnchantState.guaranteed("mana_bank", 3);
        assertSame(level3, GuaranteedEnchant.read(MANA_BANK_1, level3, 3), "III bought survives");
        assertEquals(2, GuaranteedEnchant.level(MANA_BANK_1, EnchantState.guaranteed("mana_bank", 2), 3));

        EnchantState minted = GuaranteedEnchant.minted(MANA_BANK_1);
        assertEquals(minted, GuaranteedEnchant.read(MANA_BANK_1, EnchantState.empty(), 3), "missing");
        assertEquals(minted, GuaranteedEnchant.read(MANA_BANK_1, null, 3), "unreadable");
        assertEquals(minted, GuaranteedEnchant.read(MANA_BANK_1, EnchantState.guaranteed("growth", 3), 3), "another id");
        assertEquals(minted, GuaranteedEnchant.read(MANA_BANK_1, EnchantState.guaranteed("mana_bank", 3), 2),
                "past the enchant's max_level: never above");
        EnchantState locked = EnchantState.empty().addCandidate(0, "mana_bank");
        assertEquals(minted, GuaranteedEnchant.read(MANA_BANK_1, locked, 3), "inactive / locked");
        // M5 (2026-11-30): an extra stored slot is DROPPED and the declared slot kept; it read as minted until then.
        EnchantState twoSlots = EnchantState.guaranteed("mana_bank", 3).addCandidate(1, "mana_bank");
        assertEquals(level3, GuaranteedEnchant.read(MANA_BANK_1, twoSlots, 3), "a second slot is dropped");
        assertEquals(EnchantState.guaranteed("mana_bank", 2),
                GuaranteedEnchant.read(new AccessoryEnchant("mana_bank", 2), EnchantState.guaranteed("mana_bank", 1), 3),
                "CC'S CALL: below starts_at reads as starts_at");
        // Mutation: drop the "> cap" arm -> the max_level row reddens.
    }

    // ---- E5: the effect when worn, through the existing contribution path ----

    private static List<Map<AccessoryStat, Double>> enchants(Map<Integer, Double> manaBySlot) {
        List<Map<AccessoryStat, Double>> out = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        manaBySlot.forEach((slot, v) -> out.set(slot, Map.of(AccessoryStat.MAX_MANA, v)));
        return out;
    }

    @Test
    void e5_aWornNecklaceContributesItsValueUnderItsSlotsKey_andTwoCopiesEachContribute() {
        AccessoryDefinition n = necklace(List.of(MANA_BANK_1), Map.of(), null);
        List<AccessoryDefinition> slots = Arrays.asList(null, n, null, n);
        AccessoryContributions c = AccessoryContributions.of(slots, "mage", enchants(Map.of(1, 10.0, 3, 30.0)));
        assertEquals(Map.of("accessory:1", 10.0, "accessory:3", 30.0), c.sources(AccessoryStat.MAX_MANA),
                "two copies: each slot is its own source (E5, OPEN FOR BEN)");
        // Mutation: drop the enchanted loop -> reddens (empty map).
    }

    @Test
    void e5_theSameGateAsAModifier_aSlotOfTheWrongKindContributesNothing() {
        AccessoryDefinition n = necklace(List.of(MANA_BANK_1), Map.of(), null);
        // Slot 0 is the CLASS slot; a universal item there is not honoured, enchant included.
        List<AccessoryDefinition> slots = Arrays.asList(n, null, null, null);
        AccessoryContributions c = AccessoryContributions.of(slots, "mage", enchants(Map.of(0, 10.0)));
        assertEquals(Map.of(), c.sources(AccessoryStat.MAX_MANA));
        // And nothing worn: an entry with no definition beside it contributes nothing either.
        AccessoryContributions none = AccessoryContributions.of(Arrays.asList(null, null, null, null), "mage",
                enchants(Map.of(2, 10.0)));
        assertEquals(Map.of(), none.sources(AccessoryStat.MAX_MANA));
    }

    @Test
    void e5_theTwoArgumentFormIsUnchangedForTheEight() {
        List<AccessoryDefinition> slots = Arrays.asList(null, AccessoryFixtures.wardCharm(), null, null);
        assertEquals(AccessoryContributions.of(slots, "mage").byStat(),
                AccessoryContributions.of(slots, "mage", enchants(Map.of())).byStat());
        assertEquals(Map.of("accessory:1", 3.0), AccessoryContributions.of(slots, "mage").sources(AccessoryStat.DEFENSE));
    }

    @Test
    void e5_theSheetLineNamesTheEnchantSource() {
        AccessoryDefinition n = necklace(List.of(MANA_BANK_1), Map.of(), null);
        List<String> block = AccessoryLoreLines.sheetBlock(Arrays.asList(null, n, null, null),
                List.of(false, true, false, false), "mage", a -> "Mana Necklace", a -> "",
                List.of(List.of(), List.of(List.of("Mana Bank II", "+20 Max Mana")), List.of(), List.of()));
        assertEquals(List.of("Accessories", "Mana Necklace: Mana Bank II, +20 Max Mana"), block);
    }
}
