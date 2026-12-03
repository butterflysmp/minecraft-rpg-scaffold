package io.github.butterflysmp.rpg.core.weapon;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * B2 (the seat, 2026-11-25): is a set active, from what the four armor slots hold. Pure.
 *
 * <p><b>ACTIVE exactly when all four slots hold pieces of the same set</b>, each in its own slot. Ben: "Full set only".
 * <i>(2026-12-03, A2: still true of every set whose entries all need four. An entry may now declare {@code pieces:}, and a
 * set is active when any entry is live; see {@link #active}.)</i>
 *
 * <p><b>A BROKEN PIECE STILL COUNTS</b> (Ben: "No a broken piece doesn't break the set, but it does stop working like the
 * other items"). So {@link Worn#broken} is carried and deliberately NOT read here: what a broken piece loses (its own
 * Defense, enchants and wear) is decided where those are summed, never by the set.
 *
 * <p>Minted and untagged pieces are indistinguishable here by construction: both resolve to a definition through the
 * one lookup ({@link ArmorDefenseSource#resolve}) before the decision sees them (A3).
 */
public final class ArmorSetDecision {

    private ArmorSetDecision() {}

    /** What one slot holds: the definition it resolved to (empty: nothing of ours, or nothing), and whether it is broken. */
    public record Worn(Optional<ArmorDefinition> piece, boolean broken) {}

    /**
     * A set with at least one live entry: its id (the tier), how many of its pieces are worn, and ONLY its live entries
     * ({@link ArmorSetBonus#live}). Before A2 this carried the whole bonus list, which was the live list, because every
     * entry needed all four pieces.
     */
    public record ActiveSet(String id, int worn, List<ArmorSetBonus> bonuses) {

        /** The shape before A2: a full set. */
        public ActiveSet(String id, List<ArmorSetBonus> bonuses) {
            this(id, ArmorSetBonus.FULL_SET, bonuses);
        }
    }

    /**
     * A2 (the seat, 2026-12-03): every set with a live entry, in slot order of its first worn piece. A piece counts for
     * its set only in its own slot. A set whose entries all need four (every set before A2) is therefore active exactly
     * when all four slots hold it, as B2 ruled; a set declaring a 2-piece entry is active from two. A worn set with no
     * live entry is not listed: before A2 a full set with no bonus was returned with an empty list, which every caller
     * read as nothing.
     */
    public static List<ActiveSet> active(Map<ArmorSlot, Worn> worn) {
        Map<String, Integer> count = new java.util.LinkedHashMap<>();
        Map<String, ArmorDefinition> any = new java.util.HashMap<>();
        for (ArmorSlot slot : ArmorSlot.values()) {
            Worn w = worn.get(slot);
            if (w == null || w.piece().isEmpty()) continue;
            ArmorDefinition piece = w.piece().get();
            if (piece.slot() != slot || piece.set().isEmpty()) continue;
            count.merge(piece.set().get(), 1, Integer::sum);
            any.putIfAbsent(piece.set().get(), piece);
        }
        List<ActiveSet> active = new java.util.ArrayList<>();
        count.forEach((set, n) -> {
            List<ArmorSetBonus> live = ArmorSetBonus.live(any.get(set).setBonus(), n);
            if (!live.isEmpty()) active.add(new ActiveSet(set, n, live));
        });
        return List.copyOf(active);
    }
}
