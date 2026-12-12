package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GATE-bone-club BC1 and DB1's tooltips, WHOLE, EXECUTED through the shipped assembly (WeaponItems.applyLore's own three
 * calls: WeaponItems.tooltip since 2026-12-12; until then WeaponLore.build, then EnchantLore.applied) at score 100.
 * The gate quotes these lists line for line (2026-11-26).
 */
class BoneClubTooltipGateTest {

    private static List<String> lore(EnchantState state) {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        WeaponDefinition club = c.weapons().stream().filter(w -> w.id().equals("bone_club")).findFirst().orElseThrow();
        return TrueTooltipsConsistencyTest.plain(WeaponItems.tooltip(club, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                OptionalInt.of(100), state, c.enchants()));
    }

    /**
     * FRACTURE (str/b, 2026-12-08): the club gained a jump attack, so its tooltip gained one ability block between the
     * stat block and the footer (its description gained "and it hurls the target back" on 2026-12-09, K3).
     * GATE-bone-club is FROZEN and still quotes the 2026-11-26 list, which is {@link #GATE_2026_11_26}; this test holds that every one of those lines is unmoved around the new block.
     */
    private static final List<String> FRACTURE_BLOCK = List.of("Fracture Jump Attack", "A falling strike: +50% damage, and it hurls the target back.",
            "Melee Damage: 66", "Strength Cost: 10", "");

    /** The bare club's tooltip as GATE-bone-club BC1 quotes it, frozen, before Fracture. */
    private static final List<String> GATE_2026_11_26 = List.of("Kinetic", "Gear Score: 100", "", "Melee Damage: 44",
            "Attack Speed: 0.8", "", "Common Melee Weapon");

    /** BC1: the bare club at score 100. No crit line, no tier line, no flavor. */
    @Test
    void theBareClub() {
        List<String> bare = lore(EnchantState.empty());
        // O1 (2026-12-12; BEN: "Name, GS, Element, ..."): the score line above the element. Until then "Kinetic" led.
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Melee Damage: 44", "Attack Speed: 0.8", "",
                "Fracture Jump Attack", "A falling strike: +50% damage, and it hurls the target back.", "Melee Damage: 66", "Strength Cost: 10", "",
                "Common Melee Weapon"), bare);
        List<String> withoutFracture = new java.util.ArrayList<>(bare);
        withoutFracture.subList(6, 6 + FRACTURE_BLOCK.size()).clear();
        assertEquals(FRACTURE_BLOCK, bare.subList(6, 6 + FRACTURE_BLOCK.size()));
        // The frozen gate's lines: its first two swapped by O1 (2026-12-12), every other one unmoved. The gate is not edited.
        assertEquals(List.of(GATE_2026_11_26.get(1), GATE_2026_11_26.get(0)), withoutFracture.subList(0, 2),
                "O1: the score and the element, swapped");
        assertEquals(GATE_2026_11_26.subList(2, GATE_2026_11_26.size()), withoutFracture.subList(2, withoutFracture.size()),
                "the gate's other frozen lines, every one unmoved");
    }

    /** DB1: with Drumming Beat III active, the enchant line closing the HEAD (O1, 2026-12-12; on top until then) and NOT ONE stat line moved (T8). */
    @Test
    void withDrummingBeatThree() {
        List<String> three = lore(TrueTooltipsConsistencyTest.activeAt("drumming_beat", 3));
        assertEquals(List.of("Gear Score: 100", "Kinetic", "Drumming Beat III", "", "Melee Damage: 44",
                "Attack Speed: 0.8", "", "Fracture Jump Attack", "A falling strike: +50% damage, and it hurls the target back.", "Melee Damage: 66",
                "Strength Cost: 10", "", "Common Melee Weapon"), three);
        List<String> bare = lore(EnchantState.empty());
        assertEquals(bare.subList(0, 2), three.subList(0, 2), "the bare HEAD, unmoved, above the name");
        assertEquals(bare.subList(2, bare.size()), three.subList(3, three.size()), "the bare tooltip, unmoved, under it");
    }
}
