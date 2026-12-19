package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.List;

/**
 * GEAR THAT ALREADY HOLDS MORE CANDIDATES IN ONE COLUMN THAN THE TABLE SHOWS: THE BOTTOM ONES GO, NO REFUND (Ben,
 * 2026-12-19, asked which of four goes when a column shows three: <i>"Bottom one, no refund"</i>; the mechanism is the
 * seat's).
 *
 * <p>One pure rule. A state capped to {@code max} candidates a slot keeps each slot's FIRST {@code max} candidates, in
 * their order, and drops the rest. A slot whose active index pointed at a dropped candidate has NONE active. Every other
 * slot, every kept candidate's level and every surviving active index is untouched, and a state already within the cap
 * comes back EQUAL (the same instance, so a caller can compare by identity or by {@code equals}).
 *
 * <p>The first candidates are kept because a column's GUARANTEED candidates are first ({@code EnchantRoll.roll} adds them
 * before the cascade's), so a guaranteed enchant is never the one dropped.
 *
 * <p>No XP is returned and nothing is said to the player: this is a value transform with no wallet and no viewer. Its one
 * caller in main is {@link EnchantCodec#decode}, so every reader of a stored state sees the capped one.
 * {@link EnchantState} and {@link EnchantSlot} stay uncapped models.
 */
public final class CandidateCap {

    private CandidateCap() {}

    /** {@code state} with each slot cut to its first {@code max} candidates (see the class javadoc). */
    public static EnchantState capped(EnchantState state, int max) {
        if (state == null) throw new IllegalArgumentException("a state is required");
        if (max < 0) throw new IllegalArgumentException("the cap must be 0 or more, was " + max);
        boolean changed = false;
        List<EnchantSlot> out = new ArrayList<>(state.slots().size());
        for (EnchantSlot slot : state.slots()) {
            if (slot.candidates().size() <= max) {
                out.add(slot);
                continue;
            }
            changed = true;
            List<EnchantCandidate> kept = slot.candidates().subList(0, max);
            int active = slot.activeIndex() < max ? slot.activeIndex() : EnchantSlot.NONE;
            out.add(new EnchantSlot(kept, active));
        }
        return changed ? new EnchantState(out) : state;
    }

    /**
     * True when slot {@code slot} of {@code state} already holds {@code max} candidates or more, so a candidate added to it
     * would sit past the cap and be cut by the next read and re-mint (2026-12-19, U7: {@code /rpg enchant candidate} refuses
     * it before the write). A slot that does not exist yet has room.
     */
    public static boolean isFull(EnchantState state, int slot, int max) {
        if (state == null) throw new IllegalArgumentException("a state is required");
        if (slot < 0 || slot >= state.slots().size()) return false;
        return state.slots().get(slot).candidates().size() >= max;
    }
}
