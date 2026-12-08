package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.ConeShell;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * WHO A SUMMON'S BITE BITES, pure (the seat's B2, 2026-12-08; Ben: "Left Click: Bite - Deals 23 damage in front of the
 * wolf (this should have about the same properties as a sword's sweep)", and "the bite attack should deal 23 damage to
 * everything that is hit"). The world calls (the query, the line of sight, the hit) stay in paper; this decides.
 *
 * <p><b>THE SHAPE</b> is the cone cast's, reused, not copied: {@link ConeShell#reached} with the inner bound
 * {@code NEGATIVE_INFINITY} (an instant cone) and the outer bound the bite's reach, about an {@link Aim} whose origin is
 * the wolf's EYE (its feet + the scaled eye height the spawn computed, S1's rule, {@link SummonDefinition#eyeHeight}) and
 * whose direction is HORIZONTAL along a yaw. A sword's vanilla sweep could not be reused: it is the player's attack, needs
 * a sword in his hand and him on the ground (READ, {@code Player.isSweepAttack}; the account, G2).
 *
 * <p><b>WHO</b>: every candidate in the cone that the SUMMON row of the one table harms
 * ({@link MobHostility#summonHarms}: a MOB-side body, never a player, its owner or a summon; and A1 below), with a clear
 * block-only line of sight from the eye to its sight point (the cone cast's own world call, passed in). The wolf's own
 * body is left out by id. Nearest first, as the cone orders them.
 *
 * <p><b>A PASSIVE BODY IS SPARED UNLESS THE BITE WAS AIMED AT IT</b> (the seat's amendment 1, A1, 2026-12-08). The bite is
 * an AREA hit, so it keeps the rule {@link MobHostility#harms} records for the area arm: "THE AREA ARM, PLAYER -> MOB (the
 * seat's U1, 2026-11-29; Ben: "5. Yes", area abilities spare passive animals and villagers)", and "an AIMED path still
 * lands on it". {@link MobHostility#summonHarms} ignores {@code passive} (the SUMMON row has no area arm), so the skip is
 * here, not in the table: no caller of the table changes. The one body the bite was aimed at (the goal's held target, a
 * mob he set it on with Sic) is bitten as the single hit landed on it before this stack.
 *
 * <p><b>THE YAW</b> is Minecraft's: 0 faces +z, -90 faces +x, 90 faces -x. The facing is {@code (-sin, 0, cos)} and the
 * right {@code (-cos, 0, -sin)}, the convention {@code Aim}'s javadoc names ({@code DashAim}'s), so the aim carries a real
 * right at every yaw.
 */
public final class SummonBite {

    private SummonBite() {}

    /** What the goal does this run about its held target (B4). */
    public enum Act { NONE, HIT, BITE }

    /**
     * B4 (the seat, 2026-12-08): ON ITS OWN, a guard WITH a bite block bites INSTEAD of landing its single hit; a guard
     * without one hits exactly as before. Either acts only with the target in {@code reach} (the goal's centre-to-centre
     * reach, unchanged) and its clock ready:
     * <ul>
     *   <li>BITE: the body's ONE bite clock ({@link SummonStore#biteRemaining}, shared with the saddle) reads 0;</li>
     *   <li>HIT: {@code now - lastHit >= attack_cadence_ticks}, the goal's own clock, as before.</li>
     * </ul>
     * A guard with a bite never answers HIT, whatever its old clock reads.
     */
    public static Act goalAct(SummonDefinition def, double distance, double reach, long now, long lastHit,
                              long biteRemaining) {
        if (distance > reach) return Act.NONE;
        if (def.bite().isPresent()) return biteRemaining <= 0 ? Act.BITE : Act.NONE;
        return now - lastHit >= def.attackCadenceTicks() ? Act.HIT : Act.NONE;
    }

    /**
     * S2 (the seat's fix-round brief, 2026-12-08): does a weapon with these casts summon something that BITES? True when
     * any {@code summon} cast names a summon that loads and has a bite block. Paper asks it to decide which weapons carry
     * the bite sweep's own cooldown group ({@code BiteSweep}). Read off the content, so the next biting summoner weapon
     * needs no edit.
     */
    public static boolean weaponBites(Collection<io.github.butterflysmp.rpg.core.ability.CastSpec> casts,
                                      java.util.function.Function<String, java.util.Optional<SummonDefinition>> find) {
        for (io.github.butterflysmp.rpg.core.ability.CastSpec c : casts) {
            if (c instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon s
                    && find.apply(s.summonId()).flatMap(SummonDefinition::bite).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** The wolf's eye: its feet raised by the scaled eye height (S1: the unscaled eye x the scale, read at the spawn). */
    public static Vec3 eye(Vec3 feet, double scaledEye) {
        return feet.add(new Vec3(0, scaledEye, 0));
    }

    /** The yaw, in degrees, that faces from {@code from} toward {@code to} on the level. 0 when the two are level-equal. */
    public static double yawToward(Vec3 from, Vec3 to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        if (dx * dx + dz * dz < 1e-12) return 0.0;
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** The horizontal unit facing of {@code yawDegrees}: {@code (-sin, 0, cos)}. */
    public static Vec3 facing(double yawDegrees) {
        double r = Math.toRadians(yawDegrees);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** The bite's aim: from the eye, level, along the yaw, with the yaw's own right. */
    public static Aim aim(Vec3 eye, double yawDegrees) {
        double r = Math.toRadians(yawDegrees);
        return new Aim(eye, facing(yawDegrees), new Vec3(-Math.cos(r), 0, -Math.sin(r)));
    }

    /** Where the bite's visual plays: the cone's front, at its reach along the aim (its centre). */
    public static Vec3 front(Aim aim, SummonDefinition.Bite bite) {
        return aim.pointAt(bite.reach());
    }

    /**
     * Every body the bite reaches, nearest first.
     *
     * @param bodyId     the wolf's own id, never bitten
     * @param aimedAt    the body the bite was aimed at (the goal's held target), or {@code null} when none (the saddle's
     *                   bite): a passive body is bitten only when it is this one (A1)
     * @param sightClear the world's block-only line of sight, from the eye to a body's sight point
     */
    public static List<Combatant> bitten(SummonDefinition.Bite bite, Aim aim, Collection<Combatant> candidates,
                                         UUID bodyId, UUID aimedAt, BiPredicate<Vec3, Vec3> sightClear) {
        List<Combatant> out = new ArrayList<>();
        for (ConeShell.Reached r : ConeShell.reached(aim, bite.arcDegrees(), Double.NEGATIVE_INFINITY, bite.reach(),
                candidates, bodyId, Set.of())) {
            Combatant c = r.combatant();
            if (!MobHostility.summonHarms(c.state().side(), c.state().passive())) continue;
            if (c.state().passive() && !c.id().equals(aimedAt)) continue;   // A1: the area arm (U1); aimed, it lands
            if (!sightClear.test(aim.origin(), c.state().sightPoint())) continue;
            out.add(c);
        }
        return out;
    }
}
