package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S2 AND S3 OF THE SLINGSHOT (the seat's brief, 2026-12-06): an ammunition entry's refusals, the registry's one-material
 * one-entry rule, and THE PICK, executed for each of its branches.
 */
class AmmoTest {

    private static AmmoDefinition ammo(String id, List<String> materials, double damage, double power, double crit,
                                       AmmoEffect effect, boolean offHandOnly) {
        return new AmmoDefinition(id, materials, Rarity.COMMON, damage, power, crit, Optional.ofNullable(effect),
                offHandOnly);
    }

    private static final AmmoDefinition IRON = ammo("iron_nugget", List.of("iron_nugget"), 8, 1.00, 0, null, false);
    private static final AmmoDefinition GOLD = ammo("gold_nugget", List.of("gold_nugget"), 12, 0.75, 0, null, false);
    private static final AmmoDefinition DYE = ammo("dye", List.of("red_dye", "blue_dye"), 0, 1.00, 0,
            AmmoEffect.DYE_SHEEP, true);
    private static final AmmoRegistry REGISTRY = AmmoRegistry.of(List.of(IRON, GOLD, DYE));

    private static String refused(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    // ------------------------------------------------------------------ S2, an entry

    @Test
    void anEntryNormalisesItsMaterialsAndKeepsItsNumbers() {
        AmmoDefinition a = ammo("x", List.of("minecraft:Gold_Nugget"), 12, 0.75, 0.10, null, false);
        assertEquals(List.of("gold_nugget"), a.materials());
        assertEquals(12.0, a.damage());
        assertEquals(0.75, a.power());
        assertEquals(0.10, a.critChance());
    }

    @Test
    void anEntryRefusesEachMalformedValue() {
        assertTrue(refused(() -> ammo("x", List.of(), 1, 1, 0, null, false)).contains("names no material"));
        assertTrue(refused(() -> ammo("x", List.of("a", "a"), 1, 1, 0, null, false)).contains("names 'a' twice"));
        assertTrue(refused(() -> ammo("x", List.of("a"), -1, 1, 0, null, false)).contains("damage must be >= 0"));
        assertTrue(refused(() -> ammo("x", List.of("a"), 1, 0, 0, null, false)).contains("power must be > 0"));
        assertTrue(refused(() -> ammo("x", List.of("a"), 1, 1, 1.5, null, false)).contains("crit_chance must be 0 to 1"));
        assertTrue(refused(() -> ammo("x", List.of("a"), 1, 1, -0.1, null, false)).contains("crit_chance must be 0 to 1"));
        assertTrue(refused(() -> new AmmoDefinition("x", List.of("a"), null, 1, 1, 0, Optional.empty(), false))
                .contains("needs a rarity"));
    }

    @Test
    void theEffectTokensParse() {
        assertEquals(AmmoEffect.HATCH_CHICKEN, AmmoEffect.fromName("hatch_chicken"));
        assertEquals(AmmoEffect.DYE_SHEEP, AmmoEffect.fromName(" Dye_Sheep "));
        assertEquals(null, AmmoEffect.fromName("explode"));
    }

    // ------------------------------------------------------------------ S2, the registry

    @Test
    void theRegistryFindsAnEntryByAnyOfItsMaterials() {
        assertEquals(Optional.of(DYE), REGISTRY.forMaterial("blue_dye"));
        assertEquals(Optional.of(DYE), REGISTRY.forMaterial("minecraft:red_dye"));
        assertEquals(Optional.empty(), REGISTRY.forMaterial("stick"));
        assertEquals(3, REGISTRY.size());
    }

    /** One material, one entry: two claiming it would make the pick's answer depend on load order. */
    @Test
    void twoEntriesClaimingOneMaterialAreRefused() {
        AmmoDefinition other = ammo("shiny", List.of("gold_nugget"), 1, 1, 0, null, false);
        String m = refused(() -> AmmoRegistry.of(List.of(GOLD, other)));
        assertTrue(m.contains("'gold_nugget' is claimed by both 'gold_nugget' and 'shiny'"), m);
    }

    // ------------------------------------------------------------------ S3, the pick

    private static AmmoPick.Slot slot(int index, String material) {
        return new AmmoPick.Slot(index, material, false);
    }

    private static List<AmmoPick.Slot> main(AmmoPick.Slot... filled) {
        List<AmmoPick.Slot> slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) slots.add(slot(i, null));
        for (AmmoPick.Slot s : filled) slots.set(s.index(), s);
        return slots;
    }

    @Test
    void theOffHandComesFirstWhenItHoldsAmmunition() {
        Optional<AmmoPick.Picked> p = AmmoPick.pick(slot(AmmoPick.OFF_HAND, "gold_nugget"),
                main(slot(0, "iron_nugget")), REGISTRY);
        assertEquals(new AmmoPick.Picked(AmmoPick.OFF_HAND, GOLD), p.orElseThrow());
    }

    @Test
    void elseTheHotbarLeftToRight() {
        Optional<AmmoPick.Picked> p = AmmoPick.pick(slot(AmmoPick.OFF_HAND, "torch"),
                main(slot(5, "iron_nugget"), slot(2, "gold_nugget"), slot(9, "iron_nugget")), REGISTRY);
        assertEquals(new AmmoPick.Picked(2, GOLD), p.orElseThrow(), "slot 2 before slot 5, and both before storage");
    }

    @Test
    void elseTheRestOfHisStorageInSlotOrder() {
        // The list is handed over OUT of order, so the pick's own ordering is what is tested.
        List<AmmoPick.Slot> slots = new ArrayList<>(main(slot(30, "gold_nugget"), slot(12, "iron_nugget")));
        java.util.Collections.reverse(slots);
        Optional<AmmoPick.Picked> p = AmmoPick.pick(slot(AmmoPick.OFF_HAND, null), slots, REGISTRY);
        assertEquals(new AmmoPick.Picked(12, IRON), p.orElseThrow());
    }

    /** Ben: "Dyes should also only be shot when in the off hand". */
    @Test
    void anOffHandOnlyAmmoIsNeverPickedFromStorage_butIsFromTheOffHand() {
        assertEquals(Optional.empty(), AmmoPick.pick(slot(AmmoPick.OFF_HAND, null), main(slot(0, "red_dye")), REGISTRY),
                "a dye in the hotbar alone: nothing");
        assertEquals(new AmmoPick.Picked(7, IRON),
                AmmoPick.pick(slot(AmmoPick.OFF_HAND, null), main(slot(0, "red_dye"), slot(7, "iron_nugget")), REGISTRY)
                        .orElseThrow(), "the dye is passed over, the nugget behind it is taken");
        assertEquals(new AmmoPick.Picked(AmmoPick.OFF_HAND, DYE),
                AmmoPick.pick(slot(AmmoPick.OFF_HAND, "red_dye"), main(slot(0, "iron_nugget")), REGISTRY).orElseThrow());
    }

    /** F16 (b): an item is ammunition by material AND by carrying none of our gear keys (nor the Nexus tag). */
    @Test
    void anItemOfOursIsNeverAmmunition() {
        AmmoPick.Slot minted = new AmmoPick.Slot(AmmoPick.OFF_HAND, "gold_nugget", true);
        assertEquals(new AmmoPick.Picked(3, IRON),
                AmmoPick.pick(minted, main(new AmmoPick.Slot(1, "gold_nugget", true), slot(3, "iron_nugget")), REGISTRY)
                        .orElseThrow());
    }

    @Test
    void noAmmunitionAnywhereIsNothing() {
        assertEquals(Optional.empty(), AmmoPick.pick(slot(AmmoPick.OFF_HAND, "torch"), main(slot(0, "stick")), REGISTRY));
    }
}
