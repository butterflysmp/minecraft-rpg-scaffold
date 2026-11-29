package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Converging both souls stats and clamping the current ONCE when the max falls below it (the seat's S2, 2026-11-28).
 * {@code ManaTransition}'s shape, in core, so it unit-tests against real objects.
 *
 * <h2>Why the clamp is WRITTEN, not left to the read</h2>
 *
 * Souls do not regenerate, so the pool's read is {@code min(max, stored)}: with max fallen to 10 a stored 25 already
 * READS 10. But the entry would still hold 25, so the moment the max rose again the read would say 25: taking a Soul
 * Bank piece off and putting it back would return the souls the clamp took. So the clamp WRITES the lowered value
 * ({@code ResourcePool.clampToCeiling}), once: taking off Soul Bank armor loses the souls above the new max. BEN'S RULING,
 * 2026-11-28 (a seat placeholder when built): "A because keep inventory is on so you don't lose your armor when you die".
 *
 * <p><b>Compared against the STORED amount, not the read.</b> On respawn the stats are registered fresh, so for one pass
 * the max reads 0 and the current reads 0 with them; a "before" taken from the read would miss a clamp the stored
 * amount owes, and would never see that nothing is owed.
 *
 * <p><b>A rise moves nothing</b>: no write, so the current stays what it was (headroom, never a top-up). Both stats are
 * reconciled every pass, into locals, never {@code a || b} ({@code ManaTransition}'s trap).
 */
public final class SoulsTransition {

    private SoulsTransition() {}

    /** A clamp that happened: his souls before (stored), after (= the new max), and that max. */
    public record Clamp(double before, double after, double max) {}

    /**
     * Converge max souls to {@code desiredMax} and soul harvesting to {@code desiredHarvesting} for {@code id}; if the max
     * changed and now sits below his stored souls, lower them to it and return the clamp.
     */
    public static Optional<Clamp> reconcile(CombatantStats stats, ResourcePool pool, UUID id,
                                            Map<String, Double> desiredMax, Map<String, Double> desiredHarvesting) {
        boolean maxChanged = stats.reconcileMaxSoulsModifiers(id, desiredMax);
        stats.reconcileSoulHarvestingModifiers(id, desiredHarvesting);
        if (!maxChanged) return Optional.empty();
        return pool.clampToCeiling(id, Souls.RESOURCE)
                .map(c -> new Clamp(c.before(), c.after(), pool.max(id, Souls.RESOURCE)));
    }
}
