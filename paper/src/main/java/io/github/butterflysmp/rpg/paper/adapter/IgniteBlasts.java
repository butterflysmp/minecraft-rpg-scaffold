package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Ignite;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.UUID;

/**
 * THE ONE PLACE A BLAST IS PRICED AND LIT (the burn pool, 2026-12-20; the seat's R7 and R13). Both of Ignite's clauses
 * end here: {@code RpgListeners.onEntityDeath} (a scorched mob died) and {@code BukkitCombatant}'s fire-kill clause (a
 * fire hit killed, R6). On the dead mob's own thread, on its death frame.
 */
public final class IgniteBlasts {

    private IgniteBlasts() {}

    /**
     * Price the blast ({@code Ignite.price}: the larger of the unspent pool and the boosted floor), write the
     * {@code IGNITE} line under {@code /rpg mobtrace}, and schedule the detonation with the loaded {@code scorch.yml}'s
     * radius and chain limit ({@code StatusRegistry.igniteRules}), handing on {@code stampPercent} (R8).
     *
     * @param pool      the dead mob's unspent pool, the killing hit's share included when a fire hit killed (R6)
     * @param stampPercent the Mana Burn percent stored on the dead mob: boosts the FLOOR only (R7)
     * @param maxHealth the dead mob's max health, read before anything forgot it
     */
    public static void blast(AdapterContext ctx, LivingEntity mob, UUID applier, int depth,
                             double pool, double stampPercent, double maxHealth) {
        Ignite.Rules rules = ctx.statuses() == null ? Ignite.Rules.DEFAULTS : ctx.statuses().igniteRules();
        Ignite.Price price = Ignite.price(pool, rules.minHealthShare(), stampPercent, maxHealth);
        if (ctx.mobTrace().getAsBoolean()) {
            ctx.log().info(Ignite.traceLine(mob.getType().key().value(), price, depth, Bukkit.getCurrentTick()));
        }
        Location at = mob.getLocation();
        Ignite.detonate(new PaperCombatWorld(mob.getWorld(), ctx), new Vec3(at.getX(), at.getY(), at.getZ()),
                applier, mob.getUniqueId(), depth, price.damage(), stampPercent, rules);
    }
}
