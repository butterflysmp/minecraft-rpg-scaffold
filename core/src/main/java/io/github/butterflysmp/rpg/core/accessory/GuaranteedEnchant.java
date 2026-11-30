package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;

/**
 * The enchant state an enchantable accessory carries, and the one rule for reading it back (the seat's E3 and E6,
 * 2026-11-30).
 *
 * <h2>E3: no pool, no roll, nothing locked</h2>
 *
 * An enchantable accessory is minted with its one enchant ALREADY ACTIVE at {@code starts_at} (Ben: "It comes with Mana
 * Bank 1"). It reuses the item enchant state the gear already carries, as one slot holding one candidate, active, at that
 * level. {@link EnchantState} expresses that directly: a candidate at level 1 or more is unlocked, and
 * {@code activeIndex 0} makes it active. So no new state was needed, and no unlock transition is run to get there: this
 * BUILDS the state, it never calls {@code withLevel} or {@code withActive}. Nothing here draws a number.
 *
 * <h2>E6: a missing or unreadable level loads as {@code starts_at}, never above</h2>
 *
 * {@link #read} accepts exactly the shape {@link #minted} writes and the table's level-up keeps (one slot, one candidate
 * with the DECLARED id, that candidate active, at a level from {@code starts_at} to the enchant's {@code max_level}).
 * Anything else, an absent blob, a hand-edited one, another enchant's, a level past the cap, is read as a fresh mint at
 * {@code starts_at}. CC'S CALL: a level BELOW {@code starts_at} is also read as {@code starts_at} (the table cannot
 * produce one; a content edit that raised {@code starts_at} later lifts old items to it).
 */
public final class GuaranteedEnchant {

    private GuaranteedEnchant() {}

    /** The state a fresh mint carries: the declared enchant, active, at {@code starts_at}. */
    public static EnchantState minted(AccessoryEnchant declared) {
        return EnchantState.guaranteed(declared.enchantId(), declared.startsAt());
    }

    /**
     * The state to honour for an item that carries {@code stored}, under the current declaration and the enchant's
     * {@code maxLevel}. Returns {@code stored} itself when it has the minted shape at a legal level, else {@link #minted}.
     */
    public static EnchantState read(AccessoryEnchant declared, EnchantState stored, int maxLevel) {
        if (stored == null || stored.slots().size() != 1) return minted(declared);
        EnchantSlot slot = stored.slots().get(0);
        if (slot.candidates().size() != 1 || slot.activeIndex() != 0) return minted(declared);
        EnchantCandidate only = slot.candidates().get(0);
        int cap = Math.min(maxLevel, EnchantState.MAX_LEVEL);
        if (!only.enchantId().equals(declared.enchantId())) return minted(declared);
        if (only.level() < declared.startsAt() || only.level() > cap) return minted(declared);
        return stored;
    }

    /** The level {@link #read} honours. */
    public static int level(AccessoryEnchant declared, EnchantState stored, int maxLevel) {
        return read(declared, stored, maxLevel).activeLevel(declared.enchantId());
    }
}
