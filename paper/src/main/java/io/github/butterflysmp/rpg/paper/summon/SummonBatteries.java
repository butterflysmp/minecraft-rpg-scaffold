package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * ARCANE BATTERY, WIRED (the seat's brief of 2026-12-21, A4). A summon cast from a weapon carrying it ({@code battery} above
 * 0 in its {@link SummonEnchants.AtCast}) gets ONE repeating step of its own, on its own entity thread, every
 * {@link SummonEnchants#BATTERY_STEP_TICKS} ticks (SEAT PLACEHOLDER 2026-12-21). A summon cast without it gets none, so the
 * step only ever runs for an owner who has a live summon with the enchant.
 *
 * <p>Each step: the owner online and alive (SEAT PLACEHOLDER 2026-12-21), the mana his pool threw away at its ceiling in
 * the step just ended ({@link ResourcePool#discardedSince}), times the summon's HP per mana at its cast score
 * ({@link SummonEnchants#battery}), capped at the summon's missing health, sent through the heal port
 * ({@code CombatantHandle.applyHeal}, which caps at the max again). A summon at full health, or an owner below max, takes
 * nothing and writes nothing. A step that heals writes one {@code SUMMON battery} line.
 *
 * <p><b>HOW IT ENDS.</b> The step returns false, and the task stops itself, as soon as the store no longer owns the body
 * (dismissed, replaced by a recast, his quit, its death); and {@link RepeatingTask} stops it on its own when the body is no
 * longer valid or is dead ({@code EntityTaskTarget.isActive}). No state is kept here: the task holds only the body.
 */
final class SummonBatteries {

    private SummonBatteries() {}

    /** Start the step for {@code body}, if {@code summon} was cast with Arcane Battery. On the body's own thread. */
    static void start(AdapterContext ctx, ResourcePool mana, SummonStore.Summon summon, Mob body) {
        if (mana == null || !(summon.enchants().battery() > 0.0)) return;
        UUID id = body.getUniqueId();
        RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), SummonEnchants.BATTERY_STEP_TICKS,
                "summon-battery", () -> step(ctx, mana, id, body), () -> { });
    }

    /** One step. False when the store no longer owns the body: the task ends. */
    private static boolean step(AdapterContext ctx, ResourcePool mana, UUID id, Mob body) {
        Optional<SummonStore.Summon> held = ctx.summons().of(id);
        if (held.isEmpty()) return false;
        SummonStore.Summon s = held.get();
        Player owner = Bukkit.getPlayer(s.owner());
        if (owner == null || !owner.isOnline() || owner.isDead()) return true;
        long now = Bukkit.getCurrentTick();
        double discarded = mana.discardedSince(s.owner(), ResourceCost.DEFAULT_RESOURCE,
                now - SummonEnchants.BATTERY_STEP_TICKS);
        double heal = SummonEnchants.battery(discarded, s.enchants().battery(), s.score());
        if (!(heal > 0.0) || !ctx.stats().tracks(id)) return true;
        double before = ctx.stats().current(id);
        double max = ctx.stats().max(id);
        if (before <= 0.0) return true;
        double sent = Math.min(heal, max - before);
        if (!(sent > 0.0)) return true;   // at full health: takes nothing
        BukkitCombatant.of(body, ctx).handle().applyHeal(sent);
        ctx.log().info(SummonTrace.battery(s, vec(body), discarded,
                GearScore.scaledDamage(s.enchants().battery(), s.score()), sent, before, max, now));
        return true;
    }

    private static Vec3 vec(Mob body) {
        return new Vec3(body.getLocation().getX(), body.getLocation().getY(), body.getLocation().getZ());
    }
}
