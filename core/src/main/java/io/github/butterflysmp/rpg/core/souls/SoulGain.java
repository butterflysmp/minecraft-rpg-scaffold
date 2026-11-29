package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;

import java.util.UUID;

/**
 * THE GAIN (the seat's S4, 2026-11-28). Called once per kill the engine credits to a player ({@code MobDeathSystem}'s one
 * credit), after the two victim rules (not a player, not a summon) have passed. What is decided here is the rest:
 *
 * <ul>
 *   <li>his soul harvesting, read AT THE DEATH by the caller and handed in, is above 0 (BEN: "Kills while you have x>0
 *       soul harvesting");</li>
 *   <li>he gains {@code floor(harvesting)} souls, capped at his max; at max, or at a max of 0, nothing moves.</li>
 * </ul>
 *
 * Every call that reaches here is traced by the caller with {@link Souls#gainLine}, a refusal reading
 * {@code after == before}.
 */
public final class SoulGain {

    private SoulGain() {}

    /** The pool's before and after for this kill, and the max it was capped at. */
    public record Result(double before, double after, double max) {
        public boolean gained() { return after > before; }
    }

    public static Result apply(ResourcePool pool, UUID killer, double harvesting) {
        int amount = Souls.perKill(harvesting);
        double max = pool.max(killer, Souls.RESOURCE);
        if (amount <= 0) {
            double now = pool.current(killer, Souls.RESOURCE);
            return new Result(now, now, max);
        }
        ResourcePool.Change g = pool.gain(killer, Souls.RESOURCE, amount);
        return new Result(g.before(), g.after(), max);
    }
}
