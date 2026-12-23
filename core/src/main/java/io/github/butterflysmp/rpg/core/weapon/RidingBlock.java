package io.github.butterflysmp.rpg.core.weapon;

import java.util.List;

/**
 * ONE RIDING ABILITY'S TEXT, as a summoner weapon's {@code riding:} block authors it (the Summoner lore piece,
 * 2026-12-21): its gold name and its gray description lines. Its numbers are never authored here: they are the summon's
 * ({@link SummonLoreLines}). (A {@code record} is a small immutable class whose constructor and getters Java writes.)
 */
public record RidingBlock(RideAbility ability, String name, List<String> description) {

    public RidingBlock {
        if (ability == null) throw new IllegalArgumentException("a riding block names its ability");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("riding block '" + ability.key() + "' has no name");
        }
        description = description == null ? List.of() : List.copyOf(description);
    }
}
