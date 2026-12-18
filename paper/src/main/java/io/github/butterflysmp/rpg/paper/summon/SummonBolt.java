package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;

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
     * as it leaves; null plays nothing. Returns false (and flies nothing) when the aim is the origin.
     */
    static boolean launch(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim, double speed,
                          int lifetimeTicks, String trail, String shotVisual, double amount, double authored) {
        return fly(ctx, summon, body, from, aim, speed, lifetimeTicks, trail, shotVisual, amount, authored, false);   // K6: a goal's bolt, never spared
    }

    /**
     * K2 and the seat's ruling of K6 (2026-12-17, SEAT PLACEHOLDER, open for Ben): A SADDLE'S BOLT, the same flight and the
     * same hit as {@link #launch}, but a strike on a body the saddle's bite would spare ({@link SummonBite#boltSpares}: a
     * passive body) deals it NOTHING (no damage, no element, no hit line) and writes one {@code SUMMON bolt-spared} line.
     * The bolt is spent there. The flight itself ({@code ProjectileFlight}) is untouched.
     */
    static boolean saddle(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim, double speed,
                          int lifetimeTicks, String trail, String shotVisual, double amount, double authored) {
        return fly(ctx, summon, body, from, aim, speed, lifetimeTicks, trail, shotVisual, amount, authored, true);   // K6: from the saddle
    }

    private static boolean fly(AdapterContext ctx, SummonStore.Summon summon, Mob body, Vec3 from, Vec3 aim, double speed,
                               int lifetimeTicks, String trail, String shotVisual, double amount, double authored,
                               boolean fromSaddle) {
        Vec3 along = aim.subtract(from);
        if (along.lengthSquared() < 1e-12) return false;
        Vec3 velocity = along.normalize().scale(speed);
        PaperCombatWorld world = new PaperCombatWorld(body.getWorld(), ctx);
        if (shotVisual != null) world.present(from, shotVisual);
        Caster caster = Caster.of(BukkitCombatant.of(body, ctx).state());
        UUID bodyId = body.getUniqueId();
        ProjectileFlight.launch(world, caster, MobHostility.Side.SUMMON, from, velocity, 0.0, lifetimeTicks,
                new ProjectileFlight.Look(trail, null), null, () -> ctx.summons().owns(bodyId),
                (struck, point) -> {
                    if (struck == null) return;
                    if (SummonBite.boltSpares(fromSaddle, struck.state().passive(), struck.id())) {   // K6: spent, and nothing dealt
                        ctx.log().info(SummonTrace.boltSpared(summon, vec(Bukkit.getEntity(bodyId)), struck.id(), Bukkit.getCurrentTick()));
                        return;
                    }
                    struck.handle().applyDamageAs(MobHostility.Side.SUMMON, amount,
                            summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
                    Entity self = Bukkit.getEntity(bodyId);   // FOLIA DEBT: read off the body's region; correct on Paper
                    Location at = self == null ? null : self.getLocation();
                    ctx.log().info(SummonTrace.hit(summon, at == null ? null : new Vec3(at.getX(), at.getY(), at.getZ()),
                            struck.id(), authored, amount, summon.element(), Bukkit.getCurrentTick()));
                });
        return true;
    }

    /** The body's feet, or null when it is gone (the line then reads {@code at=unknown}). FOLIA DEBT, as the hit's read. */
    private static Vec3 vec(Entity self) {
        if (self == null) return null;
        Location at = self.getLocation();
        return new Vec3(at.getX(), at.getY(), at.getZ());
    }
}
