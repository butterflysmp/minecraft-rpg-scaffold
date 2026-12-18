package io.github.butterflysmp.rpg.core.build;

import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

import java.util.Collection;
import java.util.Locale;
import java.util.Optional;

/**
 * ST5 WIDENED FOR THE STONE (the seat's groundwork brief, 2026-12-15, B1). Ben: <i>"This bar is Melee exclusive."</i>
 *
 * <p>An ability of the stone may cost Strength ONLY IF at least one pool offers it AND every pool that offers it is
 * {@code class: melee}. Asked after the pools load, because only they know who offers what. Everything else about ST5
 * stands: an aspect's {@code replace_cost} and an enchant's ability still refuse Strength at the parse.
 */
public final class AbilityStrengthCost {

    private AbilityStrengthCost() {}

    private static final String MELEE = WeaponClass.MELEE.name().toLowerCase(Locale.ROOT);

    /** Empty when a Strength cost is allowed on {@code abilityId}; otherwise the refusal, naming it and the first non-melee pool. */
    public static Optional<String> refusal(String abilityId, Collection<PoolDefinition> pools) {
        String head = "ability '" + abilityId + "' costs strength, which only a Melee ability may (ST5): ";
        boolean offered = false;
        for (PoolDefinition pool : pools) {
            if (!pool.ultimates().contains(abilityId) && !pool.actives().contains(abilityId)) continue;
            offered = true;
            if (!MELEE.equals(pool.cell().classId())) {
                return Optional.of(head + "pool " + pool.cell().classId() + "/" + pool.cell().elementId()
                        + " offers it and is not class: melee");
            }
        }
        return offered ? Optional.empty() : Optional.of(head + "no pool offers it");
    }
}
