package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.Optional;

/**
 * K1 (the seat's ruling on FR3, 2026-12-09): THE DIRECTION OF A KNOCKBACK LANDED BY A VANILLA-DRIVEN MELEE HIT.
 *
 * <p>A melee hit detonates at the victim's own position ({@code CastExecutor.landBasicMelee}), so the Knockback arm's
 * usual direction, position minus origin, is zero there (READ and EXECUTED, {@code docs/accounts/strength-reads.md},
 * FR3). The seat ruled that only THAT knockback changes its direction: it points from the attacker's feet to the
 * victim's feet, on the level. The detonation's position, for the visual, the damage and every other effect, stays the
 * victim's; and every knockback not landed by {@code landBasicMelee} keeps position minus origin.
 *
 * <p>Never a zero vector. When the two feet coincide on the level, the attacker's facing on the level; and when no
 * facing can be read, {@link #LAST_RESORT}.
 */
public final class MeleeKnockback {

    private MeleeKnockback() {}

    /**
     * Below this squared level distance the two feet "coincide". It is vanilla's own threshold for the same question
     * (READ, 26.3 jar, {@code LivingEntity.knockback}: {@code x*x + z*z < 9.999999747378752E-6}, below which vanilla
     * nudges the direction at random). CC'S CALL to borrow it: a direction this short, normalised, is a direction
     * nobody chose.
     */
    static final double COINCIDENT_SQ = 1.0E-5;

    /**
     * Yaw 0, which faces +Z (south) in the convention {@code ViewAim} documents. Reached only when the feet coincide
     * AND no level facing can be read: no aim at all, or a test-only {@link Aim} built from a vertical look with no
     * right vector. Production builds every aim with {@code ViewAim.of}, whose right is never zero
     * ({@code AimWiringSignatureTest}), so ONLY {@code MeleeKnockbackDirectionTest.theLastResortIsNeverZero} exercises
     * this arm.
     */
    static final Vec3 LAST_RESORT = new Vec3(0, 0, 1);

    /**
     * The unit LEVEL direction to push the victim along: attacker's feet to victim's feet, or the attacker's level
     * facing when they coincide, or {@link #LAST_RESORT}. Its {@code y} is always 0.
     *
     * @param attackerFeet the attacker's position (a snapshot's {@code position} is the FEET)
     * @param victimFeet   the victim's position, likewise
     * @param attackerAim  the attacker's live aim, if it could be read
     */
    public static Vec3 direction(Vec3 attackerFeet, Vec3 victimFeet, Optional<Aim> attackerAim) {
        Vec3 apart = new Vec3(victimFeet.x() - attackerFeet.x(), 0, victimFeet.z() - attackerFeet.z());
        if (apart.lengthSquared() >= COINCIDENT_SQ) return apart.normalize();
        return attackerAim.flatMap(MeleeKnockback::levelFacing).orElse(LAST_RESORT);
    }

    /**
     * The aim's facing on the level. From its RIGHT first, because the right is yaw-derived and survives a vertical
     * look (forward = (right.z, 0, -right.x), the quarter turn back that {@code Aim}'s and {@code ViewAim}'s convention
     * gives: yaw 0, right (-1, 0, 0), forward (0, 0, 1)); then from the look's own level part; empty if both are zero.
     */
    static Optional<Vec3> levelFacing(Aim aim) {
        Vec3 right = aim.right();
        Vec3 fromRight = new Vec3(right.z(), 0, -right.x());
        if (fromRight.lengthSquared() >= COINCIDENT_SQ) return Optional.of(fromRight.normalize());
        Vec3 look = new Vec3(aim.direction().x(), 0, aim.direction().z());
        if (look.lengthSquared() >= COINCIDENT_SQ) return Optional.of(look.normalize());
        return Optional.empty();
    }
}
