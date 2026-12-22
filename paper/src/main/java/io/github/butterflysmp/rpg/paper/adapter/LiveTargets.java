package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Predicate;

/**
 * WHICH BODIES CAN TAKE A HIT. Every first-hit and every nearby pick on the Paper side goes through here, so a mob in
 * its death animation can never steal a hit meant for the live mob behind or beside it.
 *
 * <p><b>The defect this exists for (the {@code 61e722f2} boot, 2026-11-10, seat-accepted).</b> {@code castRay}'s
 * filter was {@code entity instanceof LivingEntity && !caster}. A mob that has just been killed stays a
 * {@code LivingEntity} for its death animation, about a second, until the server removes it. In that window it still
 * passed the filter. So a projectile ended on the corpse ({@code ProjectileFlight.step} stops at the first
 * {@code castRay} hit), and the impact on an already-dead body dealt nothing. Three gate rows missed this way:
 * GATE-legacy-b.md LB2 and LB5 (a), and GATE-withered-shortbow.md WB2. The dev look-rays had the same filter, so
 * {@code /rpg apply} and {@code /rpg mobdamage} landed on corpses (GATE-wither-status.md WS2b, WS2c, WS3). In play, a
 * shot through a mob that has just died is used up on the body.
 *
 * <p><b>Why {@code isDead()} and {@code isValid()} both.</b> {@code isDead()} is the death animation: in that boot,
 * the selftest's PROBE, which reads exactly {@code LivingEntity.isDead()}, printed {@code dead=true} for every corpse
 * that took a hit and {@code dead=false} for every live target. {@code isValid()} is a body already removed but still
 * held in a stale reference. Each check guards a different window, so neither replaces the other.
 */
public final class LiveTargets {

    private LiveTargets() {}

    /** A body that can still take a hit: a {@code LivingEntity} that is neither dying nor removed. */
    public static boolean isLive(Entity entity) {
        // F9e a: a down player's copy (a Mannequin, a LivingEntity) is never a live body: no area, ray, drag, beam, shot,
        // pounce or blast can pick it.
        // Levitate's body (update 7, O6): an armour stand, a LivingEntity, that nothing of ours may pick either. A mob
        // attacks it through vanilla's target, which this predicate does not decide.
        return entity instanceof LivingEntity living && !living.isDead() && living.isValid()
                && !io.github.butterflysmp.rpg.paper.fight.FightCopies.isCopy(entity)
                && !io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(entity);
    }

    /**
     * THE BODY AN ENTITY STANDS FOR (step F9). A part of a complex entity, an Ender Dragon's head, wing or tail, is a
     * plain {@code Entity} (READ, the pinned server jar: {@code EnderDragonPart extends Entity}, {@code isPickable}
     * true), and a hit on it is the dragon's ({@code EnderDragonPart.hurtServer} calls {@code parentMob.hurt}). So a part
     * stands for its parent; anything else stands for itself. Null for null.
     */
    public static Entity body(Entity entity) {
        return entity instanceof ComplexEntityPart part ? part.getParent() : entity;
    }

    /** The live body an entity's hit lands on: its {@link #body}, if that is live (see {@link #isLive}); else null. */
    public static LivingEntity resolve(Entity entity) {
        Entity body = body(entity);
        return isLive(body) ? (LivingEntity) body : null;
    }

    /** {@code castRay}'s filter: any live body, or a part of one, except the caster. */
    public static Predicate<Entity> except(UUID casterId) {
        return entity -> {
            LivingEntity body = resolve(entity);
            return body != null && !body.getUniqueId().equals(casterId);
        };
    }

    /** The dev look-rays' filter ({@code /rpg apply}, {@code /rpg mobdamage}, {@code /rpg mobinfo}): any live body that is not a player. */
    /**
     * {@link #except} for a SET of ids (a piercing bolt's struck and passed bodies, the caster among them; P2 to P7,
     * 2026-12-12): live bodies only, a part resolved to its body, and that body's id tested against the set.
     */
    public static Predicate<Entity> exceptAll(java.util.Set<UUID> ignoreIds) {
        return entity -> {
            LivingEntity body = resolve(entity);
            return body != null && !ignoreIds.contains(body.getUniqueId());
        };
    }

    public static boolean isLiveMob(Entity entity) {
        LivingEntity body = resolve(entity);
        return body != null && !(body instanceof Player);
    }
}
