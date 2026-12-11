package io.github.butterflysmp.rpg.core.ability;

/**
 * What a cast spends: {@code amount} of {@code resourceId}, or, when {@code all} is set, EVERYTHING the caster holds of it.
 *
 * <p><b>ALL</b> (the seat's U3, 2026-11-29; Harvester, BEN: "Harvester Costs all souls"): a DECLARED form of the schema
 * ({@code amount: all}), never a special case on an ability's id. The spend is one atomic step that takes his whole
 * stored amount and hands the cast the number taken ({@code ResourcePool.consumeAll},
 * {@code AbilityService.CastResult.Success.consumed}). Holding none, the cast is refused like any unaffordable one: no
 * cooldown, nothing consumed. {@code amount} is 0 for an all-cost and is never read.
 */
public record ResourceCost(String resourceId, double amount, boolean all) {

    /** A fixed amount: every cost before U3. */
    public ResourceCost(String resourceId, double amount) {
        this(resourceId, amount, false);
    }

    public ResourceCost {
        if (all && amount != 0) {
            throw new IllegalArgumentException("a cost of all " + resourceId + " carries no amount, was " + amount);
        }
    }

    /** A cost of ALL of {@code resourceId} (U3). */
    public static ResourceCost allOf(String resourceId) {
        return new ResourceCost(resourceId, 0, true);
    }

    /**
     * The resource an ability spends unless its content says otherwise, and the id anything
     * DISPLAYING that resource must read.
     *
     * This exists as one constant because a mismatch between the two is silent. Nothing validates
     * a resource id at load time, and {@code ResourcePool.current} returns the pool's max for an id
     * it has never seen -- so a display reading a different id than the abilities spend would show a
     * full, never-moving bar rather than throwing or warning. Two literals cannot drift apart if
     * there is only one.
     */
    public static final String DEFAULT_RESOURCE = "mana";

    /**
     * SOULS (the seat's S1, 2026-11-28): the second resource, beside mana. A cost naming it is spent from the same pool
     * by the same {@code tryConsume} (S9), and the action bar's souls field reads it. Unlike mana it STARTS EMPTY: an
     * owner with no entry reads 0, never the max ({@code ResourcePool.startsEmpty}).
     */
    public static final String SOULS = "souls";

    /**
     * STRENGTH (the seat's ST1, 2026-12-08; BEN: "Strength. A new resource shown on the action bar. It, like mana,
     * defaults to a 100 cap, but regens much faster."): the third resource, in the same pool. Like mana it is FULL for an
     * owner with no entry. Unlike mana it does not regenerate while he keeps attacking: the pool waits out an IDLE delay
     * from his last write before it refills ({@code ResourcePool.valueAt}). A cost naming it is accepted only on a
     * {@code class: melee} weapon's trigger (ST5, BEN: "This bar is Melee exclusive").
     */
    public static final String STRENGTH = "strength";

    /** The reserved free-trigger sentinel. Not a pool: nothing is ever spent or displayed for it. */
    public static final ResourceCost FREE = new ResourceCost("none", 0);
}
