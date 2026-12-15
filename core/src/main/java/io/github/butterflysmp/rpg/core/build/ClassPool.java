package io.github.butterflysmp.rpg.core.build;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What EVERY cell of one class offers: {@code content/builds/<class>.yml}, merged into each
 * {@code <class>_<element>.yml} at load (PLAN-build-system.md section 7.1, ruling 24). Only abilities: fragments,
 * aspects and a default belong to a cell.
 *
 * <p><b>An id both here and in a cell, in the same role, is REFUSED, not de-duplicated.</b> One fact would have
 * two homes, and removing it from the class file would silently leave it offered to that one cell. An id in
 * different roles is refused by {@link PoolDefinition}'s own check, which runs on the merged lists.
 *
 * <p>A record: an immutable value whose fields are fixed at construction.
 */
public record ClassPool(String classId, List<String> ultimates, List<String> actives,
                        java.util.OptionalDouble ultimateDamageReduction) {

    /** A class file with no ultimate reduction: every class file but melee's. */
    public ClassPool(String classId, List<String> ultimates, List<String> actives) {
        this(classId, ultimates, actives, java.util.OptionalDouble.empty());
    }

    /**
     * {@code ultimateDamageReduction}: the Melee ultimate's reduction (the seat's groundwork brief, 2026-12-15, A6; BEN:
     * "a flat 80% damage reduction to non environmental damage"). The number lives ONCE, in melee.yml. It is refused in
     * any other class's file, and outside 0 to 1, by name.
     */
    public ClassPool {
        if (classId == null || classId.isBlank()) throw new IllegalArgumentException("class pool needs a class");
        ultimateDamageReduction = ultimateDamageReduction == null ? java.util.OptionalDouble.empty() : ultimateDamageReduction;
        if (ultimateDamageReduction.isPresent()) {
            if (!io.github.butterflysmp.rpg.core.weapon.WeaponClass.MELEE.name().toLowerCase(java.util.Locale.ROOT).equals(classId)) {
                throw new IllegalArgumentException(where(classId) + io.github.butterflysmp.rpg.core.combat.DamageReduction.KEY
                        + " is the Melee ultimate's, and is accepted only in melee.yml");
            }
            io.github.butterflysmp.rpg.core.combat.DamageReduction.fraction(ultimateDamageReduction.getAsDouble());
        }
        ultimates = ultimates == null ? List.of() : List.copyOf(ultimates);
        actives = actives == null ? List.of() : List.copyOf(actives);
        if (ultimates.isEmpty() && actives.isEmpty()) {
            throw new IllegalArgumentException("class pool " + classId + " offers nothing");
        }
        Set<String> seen = new HashSet<>();
        for (String id : ultimates) {
            if (!seen.add(id)) throw new IllegalArgumentException(where(classId) + "'" + id + "' listed twice");
        }
        for (String id : actives) {
            if (!seen.add(id)) {
                throw new IllegalArgumentException(where(classId) + "'" + id + "' listed twice, or in both roles");
            }
        }
    }

    /** The cell's ultimates, then this class's. Refuses an id in both. */
    public List<String> mergeUltimates(List<String> cell) {
        return merge("ultimates", cell, ultimates);
    }

    /** The cell's actives, then this class's. Refuses an id in both. */
    public List<String> mergeActives(List<String> cell) {
        return merge("actives", cell, actives);
    }

    private List<String> merge(String role, List<String> cell, List<String> mine) {
        List<String> merged = new ArrayList<>(cell);
        for (String id : mine) {
            if (cell.contains(id)) {
                throw new IllegalArgumentException("'" + id + "' is class-wide (" + classId + ".yml's " + role
                        + ") and also listed in this cell's " + role + " -- list it in one place");
            }
            merged.add(id);
        }
        return List.copyOf(merged);
    }

    private static String where(String classId) {
        return "class pool " + classId + ": ";
    }
}
