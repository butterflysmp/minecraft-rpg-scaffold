package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonFireball;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;

import java.util.Optional;
import java.util.UUID;

/**
 * A SUMMON'S BOLT: ONE LAUNCH FOR EVERY KIND THAT SHOOTS (the Mini Golem Seeds brief's G5 and S1, 2026-12-01). The
 * Blaze's bolt, moved here unchanged from {@code SummonSentryGoal} but for its origin, so a second kind shares it rather
 * than copying it.
 *
 * <p><b>THE ORIGIN (S1).</b> {@link #eye}: the body's feet + its SCALED eye height, which the spawn computed once
 * ({@code SummonDefinition.eyeHeight}). Never {@code getEyeLocation()}: READ, its height is the server's cached eye, which
 * stays unscaled through the body's first tick (the first Blaze bolt left from 204.03, the later ones from 203.26).
 *
 * <p><b>THE FLIGHT</b> is the pure {@link ProjectileFlight}, flown as {@code SUMMON}: no vanilla entity, no gravity, no
 * homing, straight from the origin to the aim, stopped by blocks, ended after {@code lifetimeTicks}; it passes through
 * players and summons and strikes the first mob on its path. A bolt in flight ends when its body is no longer owned.
 *
 * <p><b>THE HIT</b> is the wolf's call with the amount the caller prices: {@code applyDamageAs(SUMMON, amount, owner,
 * NORMAL, APPLIES, the weapon's element, HitAccrual.weapon())}. Owner credited, no crit, never an enchant "hit".
 *
 * <p><b>2026-12-19 (the seat's brief for the Blaze Lantern's polish).</b> B3: a sentry that authors a bolt body flies it
 * with its bolts ({@link SummonSentry#boltLook}: an item display carried by the existing marker); a bolt with none flies
 * as before. B5: the saddle's bolt ({@code saddle}, K2 and K6) is REMOVED with the saddle burst; the ridden fireball
 * ({@link #fireball}) takes its place, and its burst lands the SAME damage call on each body.
 */
final class SummonBolt {

    private SummonBolt() {}

    /** S1: where a bolt leaves this body: its feet + the scaled eye height the spawn computed. */
    static Vec3 eye(Mob body, double scaledEye) {
        Location feet = body.getLocation();
        return new Vec3(feet.getX(), feet.getY() + scaledEye, feet.getZ());
    }

    /**
     * Fly one bolt from {@code from} toward {@code aim} at {@code speed} blocks a tick, for {@code lifetimeTicks}; on a mob,
     * the hit of {@code amount}, traced with {@code authored} beside what was sent. {@code shotVisual} plays at the origin
     * as it leaves; null plays nothing. Returns false (and flies nothing) when the aim is the origin. No bolt body.
     */
    static boolean launch(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim, double speed,
                          int lifetimeTicks, String trail, String shotVisual, double amount, double authored) {
        return launch(ctx, summon, body, from, aim, speed, lifetimeTicks, trail, shotVisual, amount, authored,
                Optional.empty());   // B3: no bolt body, the look every bolt had before
    }

    /** B3: as above, carrying {@code boltBody} (empty: none) with the trail. */
    static boolean launch(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim, double speed,
                          int lifetimeTicks, String trail, String shotVisual, double amount, double authored,
                          Optional<SummonDefinition.BoltBody> boltBody) {
        Vec3 along = aim.subtract(from);
        if (along.lengthSquared() < 1e-12) return false;
        Vec3 velocity = along.normalize().scale(speed);
        PaperCombatWorld world = new PaperCombatWorld(body.getWorld(), ctx);
        if (shotVisual != null) world.present(from, shotVisual);
        Caster caster = Caster.of(BukkitCombatant.of(body, ctx).state());
        UUID bodyId = body.getUniqueId();
        ProjectileFlight.launch(world, caster, MobHostility.Side.SUMMON, from, velocity, 0.0, lifetimeTicks,
                SummonSentry.boltLook(trail, boltBody), null, () -> ctx.summons().owns(bodyId),
                (struck, point) -> {
                    if (struck == null) return;
                    hit(ctx, summon, bodyId, struck, amount, authored);
                });
        return true;
    }

    /**
     * B5, THE RIDDEN FIREBALL'S FLIGHT AND BURST: core flies it and decides who is in the burst
     * ({@link SummonFireball#fly}); here one {@code SUMMON fireball-burst} line, then the bolt's own hit on each body,
     * once, with the fireball's amount ({@link SummonFireball#damage}) and its authored figure. It ends when the body is no
     * longer owned, as a bolt does. Returns false (and flies nothing) when the aim is the origin.
     */
    static boolean fireball(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim,
                            SummonDefinition.Fireball fireball) {
        PaperCombatWorld world = new PaperCombatWorld(body.getWorld(), ctx);
        Caster caster = Caster.of(BukkitCombatant.of(body, ctx).state());
        UUID bodyId = body.getUniqueId();
        double amount = SummonFireball.damage(summon);   // W4 (2026-12-22): the Fireball enchant's value, read at the cast
        return SummonFireball.fly(world, caster, from, aim, fireball, () -> ctx.summons().owns(bodyId),
                (point, struck, victims) -> {
                    ctx.log().info(SummonTrace.fireballBurst(summon, point, victims.size(), amount, Bukkit.getCurrentTick()));
                    for (Combatant victim : victims) hit(ctx, summon, bodyId, victim, amount, summon.enchants().fireball());
                });
    }

    /**
     * THE ONE HIT (M6): a bolt's on the body it struck, and the fireball's on each body in its burst; since 2026-12-22 (X7)
     * also each Blaze Train touch ({@code SummonTrains}). Returns what was sent (Mark's price of {@code amount}).
     */
    static double hit(AdapterContext ctx, SummonStore.Summon summon, UUID bodyId, Combatant struck, double amount,
                            double authored) {
        Entity self = Bukkit.getEntity(bodyId);   // FOLIA DEBT: read off the body's region; correct on Paper
        Location at = self == null ? null : self.getLocation();
        Vec3 from = at == null ? null : new Vec3(at.getX(), at.getY(), at.getZ());
        long tick = Bukkit.getCurrentTick();
        // MARK (2026-12-21, M2, M3): the order as this bolt LANDS (SEAT PLACEHOLDER for a bolt in flight when the order
        // changes); in the fireball's burst only the ordered body is marked. Unmarked it is amount unchanged.
        double sent = SummonMarks.sent(ctx, summon, bodyId, struck.id(), amount, from, tick);
        // MANA BURN (Y3, 2026-12-22): the cast's percent as this hit's scorch stamp, on a mob; 0 (the weapon's accrual
        // as before) for a summon cast without it.
        HitAccrual accrual = HitAccrual.weapon().withScorchStamp(SummonEnchants.scorchStamp(summon.enchants(), struck.state().side()));
        struck.handle().applyDamageAs(MobHostility.Side.SUMMON, sent,
                summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), accrual);
        ctx.log().info(SummonTrace.hit(summon, from, struck.id(), authored, sent, summon.element(), tick));
        return sent;
    }
}
