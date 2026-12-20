package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Has;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Kind;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Rollable;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ARMOUR'S FOUR COLUMNS ARE ALL COMMON (Ben, 2026-12-20: "Armor's First and Second column become common enchants as
 * well"). Every armour column draws the normal pool; every other class keeps its columns exactly.
 */
class EnchantRollArmourColumnsTest {

    private static final Rollable VISOR = Rollable.forWeapon("visor", GearClass.ARMOR, Requires.NONE,
            EnchantRoll.armorSlotPool(ArmorSlot.HEAD));
    private static final Rollable KINETIC = new Rollable("k_any", null, Requires.NONE, "kinetic");
    private static final Rollable GROWTH = new Rollable("growth", GearClass.ARMOR);
    private static final Rollable PROTECTION = new Rollable("protection", GearClass.ARMOR);
    private static final Rollable RECOVERY = new Rollable("recovery", GearClass.ARMOR);
    private static final Rollable UNBREAKING = new Rollable("unbreaking", null);
    private static final List<Rollable> ROSTER = List.of(VISOR, KINETIC, GROWTH, PROTECTION, RECOVERY, UNBREAKING);

    @Test
    void everyArmourColumnIsNormal_andEveryOtherClassKeepsItsColumns() {
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            assertEquals(Kind.NORMAL, EnchantRoll.kindOf(slot, GearClass.ARMOR), "armour column " + slot);
            for (GearClass c : GearClass.values()) {
                if (c == GearClass.ARMOR) continue;
                assertEquals(EnchantRoll.kindOf(slot), EnchantRoll.kindOf(slot, c), c + " column " + slot);
            }
            assertEquals(EnchantRoll.kindOf(slot), EnchantRoll.kindOf(slot, null), "no class: the weapon's columns");
        }
        assertEquals(Kind.WEAPON, EnchantRoll.kindOf(0, GearClass.MELEE), "the control: a weapon's column 0 is not normal");
        // Mutation: kindOf(slot, gearClass) returns kindOf(slot) for armour -> the first assertion reddens.
    }

    @Test
    void everyArmourColumnDrawsTheNormalPool() {
        List<Rollable> normal = EnchantRoll.normalPoolFor(Has.EVERY, GearClass.ARMOR, ROSTER);
        assertEquals(List.of(GROWTH, PROTECTION, RECOVERY, UNBREAKING), normal);
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            assertEquals(normal, EnchantRoll.poolForSlot(slot, EnchantRoll.armorSlotPool(ArmorSlot.HEAD),
                    Optional.of("kinetic"), Has.EVERY, GearClass.ARMOR, ROSTER), "column " + slot);
        }
        // The control: a shield's column 0 is still the weapon pool (empty), not the normal one.
        assertEquals(List.of(), EnchantRoll.poolForSlot(0, "iron_shield", Optional.empty(), Has.EVERY, GearClass.SHIELD,
                ROSTER));
    }

    @Test
    void aRolledArmourPieceFillsAllFourColumnsFromTheNormalPool_distinctWithinEachColumn() {
        Random random = new Random(20261220L);
        CandidateCascade three = new CandidateCascade(List.of(new CandidateCascade.Tier(3, 1.0)));
        List<String> normal = List.of("growth", "protection", "recovery", "unbreaking");
        for (int i = 0; i < 500; i++) {
            EnchantState s = EnchantRoll.roll(EnchantRoll.armorSlotPool(ArmorSlot.HEAD), Optional.empty(), Has.EVERY,
                    GearClass.ARMOR, ROSTER, three, random::nextDouble);
            assertEquals(4, s.slots().size());
            for (EnchantSlot slot : s.slots()) {
                assertEquals(3, slot.candidates().size(), "every column offers three, the first two included");
                var ids = slot.candidates().stream().map(EnchantCandidate::enchantId).toList();
                assertTrue(normal.containsAll(ids), ids.toString());
                assertEquals(ids.size(), new HashSet<>(ids).size(), "distinct within a column");
                assertEquals(EnchantSlot.NONE, slot.activeIndex(), "nothing active");
                assertTrue(slot.candidates().stream().allMatch(EnchantCandidate::isLocked), "every candidate locked");
            }
        }
    }
}
