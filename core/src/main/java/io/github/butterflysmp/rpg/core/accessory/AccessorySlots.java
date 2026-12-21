package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;

/**
 * The shape of a player's four slots, and the one decision about what may go where.
 *
 * <p>Four slots: index {@value #ARTIFACT_SLOT} is the Artifact slot, indices 1-3 are the Accessory slots. Stored zero-based
 * and typed zero-based -- there is no 1-based surface to convert at.
 *
 * <h2>Class gates nothing (2026-12-20)</h2>
 *
 * BEN, 2026-12-20: "Every class has one artifact slot and 3 Accessory slots. classes no longer discriminate what accessories
 * you can use in any way", and the Artifact slot is open to a player with no class ("Yes, open to everyone"). So no method
 * here takes a class. Until then the top slot was the CLASS slot: LOCKED for a player with no class, refusing another
 * class's item, and a worn class item went inert under another class ({@code contributes}, ruling A1). All three are gone;
 * slot 0 is still slot 0, so a class accessory worn before is simply a worn Artifact now.
 */
public final class AccessorySlots {

    private AccessorySlots() {}

    /** How many slots a player has: one Artifact slot and three Accessory slots. */
    public static final int COUNT = 4;

    /** The Artifact slot's index: the top slot, the class slot's until 2026-12-20. */
    public static final int ARTIFACT_SLOT = 0;

    /** Refuse an index outside {@code 0..COUNT-1}; returns it for chaining. */
    public static int requireSlot(int slot) {
        if (slot < 0 || slot >= COUNT) {
            throw new IllegalArgumentException("accessory slot " + slot + " is out of range 0.."
                    + (COUNT - 1));
        }
        return slot;
    }

    /** Which kind of item a slot index holds. */
    public static AccessorySlotKind kindOf(int slot) {
        return requireSlot(slot) == ARTIFACT_SLOT ? AccessorySlotKind.ARTIFACT : AccessorySlotKind.ACCESSORY;
    }

    /** The answer to "may this item go into this slot?" -- one verdict, each refusal named. */
    public enum Verdict {
        OK,
        /** An Artifact into an Accessory slot, or an accessory into the Artifact slot. */
        WRONG_SLOT_KIND
    }

    /** May {@code accessory} be equipped into {@code slot}? By its kind alone, for every player, with a class or without. */
    public static Verdict canEquip(int slot, AccessoryDefinition accessory) {
        return accessory.slot() == kindOf(slot) ? Verdict.OK : Verdict.WRONG_SLOT_KIND;
    }
}
