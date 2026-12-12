package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN, 2026-12-11: "Unbreaking shouldn't be available on magic weapons as they don't have durability". THE SEAT'S U1: the
 * rule is his reason, so an enchant that {@code requires: durability} is offered only on an item whose material has a
 * maximum durability above 0, whatever its class.
 */
class EnchantRollDurabilityTest {

    private static final EnchantRoll.Rollable UNBREAKING =
            new EnchantRoll.Rollable("unbreaking", null, EnchantRoll.Requires.DURABILITY);
    private static final EnchantRoll.Rollable ATTUNEMENT = new EnchantRoll.Rollable("attunement", GearClass.MAGE);
    private static final EnchantRoll.Rollable SHARP = new EnchantRoll.Rollable("sharpness", GearClass.MELEE);
    private static final List<EnchantRoll.Rollable> ROSTER = List.of(ATTUNEMENT, SHARP, UNBREAKING);

    private static EnchantRoll.Has has(boolean durability) {
        return new EnchantRoll.Has(false, false, true, false, durability);
    }

    /** THE FACT, at its boundary: a maximum of 1 is durable, 0 is not, and a negative one is not. */
    @Test
    void anItemIsDurableExactlyWhenItsMaximumIsAboveZero() {
        assertTrue(Durability.isDurable(1), "the smallest maximum there is");
        assertTrue(Durability.isDurable(250), "iron_sword");
        assertFalse(Durability.isDurable(0), "stick, blaze_rod, bone: no max_damage component, read as 0");
        assertFalse(Durability.isDurable(-1), "never written by vanilla; refused all the same");
    }

    /** The requirement reads the fact and nothing else: each other quantity alone does not meet it. */
    @Test
    void theDurabilityRequirementIsMetByDurabilityAlone() {
        assertTrue(EnchantRoll.Requires.DURABILITY.metBy(new EnchantRoll.Has(false, false, false, false, true)));
        assertFalse(EnchantRoll.Requires.DURABILITY.metBy(new EnchantRoll.Has(true, true, true, true, false)),
                "a reload, a quiver, a wielder's hit and a ride are not durability");
        for (EnchantRoll.Requires r : EnchantRoll.Requires.values()) {
            if (r == EnchantRoll.Requires.NONE || r == EnchantRoll.Requires.DURABILITY) continue;
            assertFalse(r.metBy(new EnchantRoll.Has(false, false, false, false, true)), r + " is not met by durability alone");
        }
        assertTrue(EnchantRoll.Requires.DURABILITY.metBy(EnchantRoll.Has.EVERY));
        assertFalse(EnchantRoll.Requires.DURABILITY.metBy(EnchantRoll.Has.NOTHING));
    }

    /** A mage weapon on a stick: Attunement stays, Unbreaking goes. On a durable mage item both are offered. */
    @Test
    void aMageWeaponWithNoDurabilityIsNeverOfferedUnbreaking() {
        assertEquals(List.of(ATTUNEMENT), EnchantRoll.normalPoolFor(has(false), GearClass.MAGE, ROSTER));
        assertEquals(List.of(ATTUNEMENT, UNBREAKING), EnchantRoll.normalPoolFor(has(true), GearClass.MAGE, ROSTER),
                "the rule is durability, not the class");
    }

    /** The rule is not a class's: a melee weapon on a bone loses it too, and a durable sword keeps it. */
    @Test
    void theRuleIsDurabilityWhateverTheClass() {
        assertEquals(List.of(SHARP), EnchantRoll.normalPoolFor(has(false), GearClass.MELEE, ROSTER), "bone_club");
        assertEquals(List.of(SHARP, UNBREAKING), EnchantRoll.normalPoolFor(has(true), GearClass.MELEE, ROSTER), "iron_sword");
        assertEquals(List.of(UNBREAKING), EnchantRoll.normalPoolFor(has(true), GearClass.TOOL, ROSTER), "a pickaxe");
        assertEquals(List.of(), EnchantRoll.normalPoolFor(has(false), GearClass.TOOL, ROSTER),
                "a tool on a material with no durability would be left with nothing; no shipped tool is one");
    }

    /** The unique and weapon pools ask it too (the same filter, third in each). */
    @Test
    void theUniqueAndWeaponPoolsAskItToo() {
        EnchantRoll.Rollable uniqueDurable =
                new EnchantRoll.Rollable("u", null, EnchantRoll.Requires.DURABILITY, "fire");
        EnchantRoll.Rollable weaponDurable =
                EnchantRoll.Rollable.forWeapon("w", null, EnchantRoll.Requires.DURABILITY, "staff");
        List<EnchantRoll.Rollable> roster = List.of(uniqueDurable, weaponDurable);
        assertEquals(List.of(), EnchantRoll.uniquePoolFor(Optional.of("fire"), has(false), GearClass.MAGE, roster));
        assertEquals(List.of(uniqueDurable), EnchantRoll.uniquePoolFor(Optional.of("fire"), has(true), GearClass.MAGE, roster));
        assertEquals(List.of(), EnchantRoll.weaponPoolFor("staff", has(false), GearClass.MAGE, roster));
        assertEquals(List.of(weaponDurable), EnchantRoll.weaponPoolFor("staff", has(true), GearClass.MAGE, roster));
    }
}
