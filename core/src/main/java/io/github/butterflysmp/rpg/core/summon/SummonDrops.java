package io.github.butterflysmp.rpg.core.summon;

import java.util.List;
import java.util.Optional;

/**
 * RULING D (the seat's addendum 1 to the Mini Golem Seeds brief, 2026-12-01): A SUMMON'S DEATH DROPS NOTHING AND GIVES NO
 * XP, every kind, however it dies. The ITEMS are Ben's (addendum 2, verbatim: <i>"1. Yes, no item drops"</i>); the XP is
 * the SEAT'S ruling, OPEN FOR BEN (he did not speak to it).
 *
 * <p>Why it is needed (READ, the pinned 26.1.2 build 74 server jar): the {@code iron_golem} loot table drops 3 to 5 iron
 * ingots and 0 to 2 poppies with no {@code killed_by_player} condition, and a summon's customHP reaching 0 is a REAL
 * vanilla death ({@code MobDeathSystem}: {@code setHealth(0)}), which runs the loot table. Nothing cleared a summon's drops
 * before this (only a shot's and a player's).
 *
 * <p>Pure: it takes the death event's own mutable list, so the listener and this test share one implementation.
 */
public final class SummonDrops {

    private SummonDrops() {}

    /** What one summon's death had to drop: its stacks and its XP, counted before they were cleared. */
    public record Cleared(int stacks, int xp) {}

    /**
     * For a body that carries our summon marker: count, then clear, every stack in {@code drops}; report the XP for the
     * caller to zero. For any other body: nothing, and the list is untouched.
     */
    public static <T> Optional<Cleared> clear(boolean summonMarked, List<T> drops, int xp) {
        if (!summonMarked) return Optional.empty();
        Cleared c = new Cleared(drops.size(), xp);
        drops.clear();
        return Optional.of(c);
    }
}
