package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * WHO A SUMMON'S BITE BITES, pure (the seat's B2, 2026-12-08; Ben: "Left Click: Bite - Deals 23 damage in front of the
 * wolf (this should have about the same properties as a sword's sweep)", and "the bite attack should deal 23 damage to
 * everything that is hit"). The world calls (the query, the line of sight, the hit) stay in paper; this decides.
 *
 * <p><b>THE SHAPE IS JUDGED ON THE LEVEL</b> (the seat's W1, amendment 2, 2026-12-08), from the wolf's FEET and its
 * scaled eye height (S1's rule, {@link SummonDefinition#eyeHeight}), along a yaw. A body is in the bite when all three
 * hold: (a) ARC, the level angle between the facing and the level direction from the wolf's feet to the body's feet is
 * at most {@code arc_degrees / 2} (feet level-equal to within {@link #LEVEL_EPSILON} have no direction and are inside);
 * (b) REACH, the level distance feet to feet is at most {@code reach}; (c) HEIGHT, the body's span (its feet to its feet
 * + its eye height) overlaps the wolf's span (its feet to its feet + its scaled eye) widened by {@code vertical} above and
 * below. A sword's vanilla sweep could not be reused: it is the player's attack, needs a sword in his hand and him on the
 * ground (READ, {@code Player.isSweepAttack}; the account, G2).
 *
 * <p><b>B2's "THE CONE CAST'S, REUSED, NOT COPIED" IS WITHDRAWN</b> (the seat's ruling 2 of amendment 2, 2026-12-08). B2
 * asked {@code ConeShell.reached}, which tests the 3D angle from the wolf's EYE to a body's SIGHT POINT about a LEVEL
 * aim. For a tall body standing close, the rise alone used the arc, so the bite landed only in a thin ring and only when
 * faced almost straight on: a Knell at level 1.2, straight ahead, sits 62.16 degrees above the facing, past the 60
 * either side, and was not bitten ({@code SummonBiteTest.w3_theDefectOnRecord_...}). Ben, 2026-12-08: "It only hit what
 * I was aiming at, not everything in front of the wolf", and "being on top, makes me taller than most mobs". The cone
 * cast keeps its own rule; this one no longer shares it.
 *
 * <p><b>WHO</b>: every candidate in the bite that the SUMMON row of the one table harms
 * ({@link MobHostility#summonHarms}: a MOB-side body, never a player, its owner or a summon; and A1 below), with a clear
 * block-only line of sight from the eye to its sight point (the cone cast's own world call, passed in). The wolf's own
 * body is left out by id. Nearest first by LEVEL distance (W1).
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

    /** Where the bite's visual plays: its front, at its reach along the aim (its centre). */
    public static Vec3 front(Aim aim, SummonDefinition.Bite bite) {
        return aim.pointAt(bite.reach());
    }

    /** W1 a: feet level-equal to within this many blocks have no direction, and are inside the arc (the seat's figure). */
    public static final double LEVEL_EPSILON = 1e-6;

    /**
     * A1: THE ONE SPARING RULE. A passive body is spared unless it is the one aimed at ({@code aimedAt}, null for none).
     * The bite asks it ({@link #bitten}), and so does a saddle's bolt ({@link #boltSpares}), so the two cannot drift.
     */
    public static boolean spares(boolean passive, UUID body, UUID aimedAt) {
        return passive && !body.equals(aimedAt);
    }

    /**
     * K6, THE SEAT'S RULING (2026-12-17, SEAT PLACEHOLDER, open for Ben): a bolt that left FROM THE SADDLE and stopped on a
     * body the saddle's bite would spare (aimed at nothing, so every passive body) deals it nothing. A goal's own bolt is
     * never spared here: it still lands on a passive body in its path, as before.
     *
     * <p>2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): no bolt leaves the saddle any more; the ridden
     * fireball's burst asks this with {@code fromSaddle} true, for the body it struck and for every body in the blast
     * ({@link SummonFireball#victims}).
     */
    public static boolean boltSpares(boolean fromSaddle, boolean passive, UUID body) {
        return fromSaddle && spares(passive, body, null);
    }

    /**
     * Every body the bite reaches, nearest first by level distance (W1).
     *
     * @param feet       the wolf's feet
     * @param scaledEye  the wolf's scaled eye height above its feet: its eye, and the top of its span
     * @param yawDegrees the bite's facing (Minecraft's yaw)
     * @param bodyId     the wolf's own id, never bitten
     * @param aimedAt    the body the bite was aimed at (the goal's held target), or {@code null} when none (the saddle's
     *                   bite): a passive body is bitten only when it is this one (A1)
     * @param sightClear the world's block-only line of sight, from the eye to a body's sight point
     */
    public static List<Combatant> bitten(SummonDefinition.Bite bite, Vec3 feet, double scaledEye, double yawDegrees,
                                         Collection<Combatant> candidates, UUID bodyId, UUID aimedAt,
                                         BiPredicate<Vec3, Vec3> sightClear) {
        Vec3 face = facing(yawDegrees);
        Vec3 eye = eye(feet, scaledEye);
        double minimumDot = Math.cos(Math.toRadians(bite.arcDegrees() / 2.0));
        double wolfTop = feet.y() + scaledEye;
        record In(Combatant combatant, double level) {}   // a record declared in a method: a body and its level distance
        List<In> in = new ArrayList<>();
        for (Combatant c : candidates) {
            if (c.id().equals(bodyId)) continue;
            Vec3 at = c.state().position();
            double dx = at.x() - feet.x();
            double dz = at.z() - feet.z();
            double level = Math.sqrt(dx * dx + dz * dz);
            // a: ARC, on the level
            if (level > LEVEL_EPSILON && (face.x() * dx + face.z() * dz) / level < minimumDot) continue;
            // b: REACH, feet to feet on the level
            if (level > bite.reach()) continue;
            // c: HEIGHT, the two spans overlap, the wolf's widened by vertical
            if (at.y() > wolfTop + bite.vertical() || at.y() + c.state().eyeHeight() < feet.y() - bite.vertical()) continue;
            if (!MobHostility.summonHarms(c.state().side(), c.state().passive())) continue;
            if (spares(c.state().passive(), c.id(), aimedAt)) continue;   // A1: the area arm (U1); aimed, it lands
            if (!sightClear.test(eye, c.state().sightPoint())) continue;
            in.add(new In(c, level));
        }
        in.sort(Comparator.comparingDouble(In::level));
        List<Combatant> out = new ArrayList<>(in.size());
        for (In i : in) out.add(i.combatant());
        return out;
    }
}
