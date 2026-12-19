package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;

/**
 * A FIRE-ELEMENT KILLING HIT LEAVES THE MOB ALIGHT, SO VANILLA'S OWN LOOT TABLE COOKS ITS FOOD.
 *
 * <p>Ben, 2026-12-18, verbatim: "Bug: Killing a mob with a flint staff doesn't yield the cooked variant of food". The
 * rule is a SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN: every fire-element killing hit, whoever dealt it (a fire weapon, a
 * stone ability, a summon's bolt, Ignite's blast), not the Flint Staff alone.
 *
 * <p><b>Why it was raw.</b> Vanilla cooks a drop only when the dying body is on fire: the loot table's
 * {@code furnace_smelt} carries the condition {@code this.flags.is_on_fire}, which reads {@code Entity.isOnFire()},
 * which is {@code !fireImmune() && remainingFireTicks > 0} (READ, javap, the pinned 26.3 server). Our kill is
 * {@code MobDeathSystem}'s {@code setHealth(0)}, and nothing lit the body first: a killing blow accrues no Scorch
 * ({@code ElementAccrual.forHit}'s lethal gate), and Scorch's flame is the only fire a hit of ours sets.
 *
 * <p><b>What this does.</b> The body is given {@link #DEATH_FIRE_TICKS} immediately before the death, in the same call,
 * so the loot table sees it burning. No raw-to-cooked table and no rewriting of drops: vanilla decides what cooks, so a
 * fire-immune body (whose {@code isOnFire} is always false) cooks nothing, exactly as in vanilla.
 *
 * <p><b>The {@code "fire"} literal.</b> An element is a content id and core cannot see the element registry. Fire is the
 * element named here, as {@link Ignite}'s blast names it.
 */
public final class FireKill {

    private FireKill() {}

    /** The element whose killing hit cooks. */
    public static final String FIRE = "fire";

    /**
     * The fire ticks a body dies with. Any figure above 0 makes {@code isOnFire} true for the loot table; 20 (one second)
     * also keeps the flame on the corpse for its 20-tick death animation. CC'S CALL 2026-12-18, OPEN FOR BEN. A dead
     * body's fire hurts nothing: {@code LivingEntity.hurtServer} returns false for a dead or dying body before any
     * damage event (READ, javap, the pinned 26.3 server).
     */
    public static final int DEATH_FIRE_TICKS = 20;

    /**
     * Is this the DAMAGE hit that zeroed a MOB, wearing fire? The kill half is {@code MobDeathSystem.shouldKill}'s own
     * gate, so a player is never set alight by this.
     */
    public static boolean cooks(HealthChange change) {
        return change.kind() == HealthChange.Kind.DAMAGE
                && change.reachedZero()
                && !change.targetIsPlayer()
                && FIRE.equals(change.element());
    }

    /** The dying body's fire, as the death needs it. Implemented over the real mob in {@code paper/}. */
    public interface Body {
        /** The body's remaining fire ticks (vanilla's {@code remainingFireTicks}; 0 or below is not burning). */
        int fireTicks();

        /** Sets the body's remaining fire ticks. */
        void fireTicks(int ticks);

        /** Whether the body is dead now. */
        boolean dead();
    }

    /**
     * Runs {@code death}, with an unlit body set alight first when {@code cooks}.
     *
     * <ul>
     *   <li>A body ALREADY ALIGHT (Scorch, lava, sunlight) is left exactly as it was: it cooks as it did before.</li>
     *   <li>A death that does NOT happen (a cancelled death event revives the body, or the death throws) puts the
     *       body's fire back to exactly what it had, so nothing walks away burning and taking vanilla's fire damage.</li>
     * </ul>
     */
    public static void die(boolean cooks, Body body, Runnable death) {
        int before = body.fireTicks();
        boolean lit = cooks && before <= 0;
        if (lit) body.fireTicks(DEATH_FIRE_TICKS);
        try {
            death.run();
        } finally {
            if (lit && !body.dead()) body.fireTicks(before);
        }
    }
}
