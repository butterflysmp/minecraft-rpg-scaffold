package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U1 OF UPDATE 6 (Ben, 2026-12-20: "Make every weapon and armor item that uses durability unbreakable. This does not include
 * tools and the elytra"; asked about shields, "Yes, unbreakable (Recommended)"). Which gear is unbreakable, and which of it
 * carries the normal game's unbreakable flag.
 */
class UnbreakableGearTest {

    @Test
    void everyWeaponClassAndTheShieldAreUnbreakable() {
        for (GearClass c : new GearClass[] {GearClass.MELEE, GearClass.RANGER, GearClass.MAGE, GearClass.SUMMONER,
                GearClass.SHIELD}) {
            assertTrue(UnbreakableGear.of(c, null), c + " is unbreakable");
            assertTrue(UnbreakableGear.of(c, ArmorDefinition.Wear.GLIDE), c + ": a wear is read only on armour");
        }
        // Mutation: drop SHIELD from the unbreakable arm -> reddens here.
    }

    @Test
    void armourWornByHitsIsUnbreakable_theElytraIsNot() {
        assertTrue(UnbreakableGear.of(GearClass.ARMOR, ArmorDefinition.Wear.HIT), "a hit-worn piece");
        assertTrue(UnbreakableGear.of(GearClass.ARMOR, null), "an absent wear is the armour's own hit wear");
        assertFalse(UnbreakableGear.of(GearClass.ARMOR, ArmorDefinition.Wear.GLIDE), "BEN: not the elytra");
        // Mutation: answer true for every ARMOR piece -> the elytra assertion reddens.
    }

    @Test
    void toolsAndAccessoriesAreNot() {
        assertFalse(UnbreakableGear.of(GearClass.TOOL, null), "BEN: not tools");
        assertFalse(UnbreakableGear.of(GearClass.ACCESSORY, null), "an accessory has no durability to take away");
        assertFalse(UnbreakableGear.of(null, null), "no class, nothing decided");
    }

    /** The flag only where the base material would wear in the normal game (READ: ItemStack.isDamageableItem, 26.3). */
    @Test
    void theFlagIsWrittenOnlyOnUnbreakableGearWhoseMaterialHasAMaximum() {
        assertTrue(UnbreakableGear.flagged(GearClass.MELEE, null, 250), "an iron sword");
        assertTrue(UnbreakableGear.flagged(GearClass.ARMOR, ArmorDefinition.Wear.HIT, 240), "an iron chestplate");
        assertTrue(UnbreakableGear.flagged(GearClass.SHIELD, null, 336), "the shield");
        assertFalse(UnbreakableGear.flagged(GearClass.MAGE, null, 0), "a staff on a stick: nothing to stop");
        assertFalse(UnbreakableGear.flagged(GearClass.RANGER, null, 0), "a slingshot on a stick");
        assertFalse(UnbreakableGear.flagged(GearClass.TOOL, null, 250), "a tool keeps its durability");
        assertFalse(UnbreakableGear.flagged(GearClass.ARMOR, ArmorDefinition.Wear.GLIDE, 432), "the elytra keeps its");
        // Mutation: flagged ignores the material -> the staff assertion reddens.
    }

    /** Every GearClass is answered (a new class must be decided here, not fall through). */
    @Test
    void everyClassHasAnAnswer() {
        int unbreakable = 0;
        for (GearClass c : GearClass.values()) if (UnbreakableGear.of(c, ArmorDefinition.Wear.HIT)) unbreakable++;
        assertEquals(6, unbreakable, "MELEE, RANGER, MAGE, SUMMONER, SHIELD and hit-worn ARMOR, of " + GearClass.values().length);
    }
}
