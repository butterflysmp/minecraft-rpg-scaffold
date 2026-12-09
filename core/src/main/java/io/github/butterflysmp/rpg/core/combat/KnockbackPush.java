package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

/**
 * THE ARITHMETIC OF OUR KNOCKBACK EFFECT: the velocity a body has after {@code CombatantHandle.applyKnockback}. Moved
 * here from {@code BukkitCombatant.applyKnockback} on 2026-12-09 (K2), unchanged, so a test can EXECUTE the shipped sum
 * beside vanilla's rather than restate it.
 *
 * <p>It ADDS: the direction, normalised, times the strength, onto whatever velocity the body has. Unlike vanilla's
 * {@code LivingEntity.knockback} it does not halve the old velocity, does not lift a grounded body, and does not read the
 * body's knockback resistance (READ, 26.3 jar, {@code docs/accounts/strength-reads.md}, K2). A zero direction adds
 * nothing.
 */
public final class KnockbackPush {

    private KnockbackPush() {}

    public static Vec3 added(Vec3 velocity, Vec3 direction, double strength) {
        return velocity.add(direction.normalize().scale(strength));
    }
}
