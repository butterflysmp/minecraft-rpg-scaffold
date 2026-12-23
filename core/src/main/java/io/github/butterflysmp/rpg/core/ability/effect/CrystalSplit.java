package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.BurstSight;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.CombatWorld;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * FRAGMENTATION'S SPLIT (the Crystal Shard Staff's; the seat's brief of 2026-12-21, G2, G3 and G7). Ben, verbatim:
 * "Crystals split on impact hitting all targets in a 3 block radius dealing 4/8/12 damage"; asked, "Only the others",
 * "Yes, with gear score", "Yes, walls block it".
 *
 * <p><b>WHEN.</b> Called by {@code CastExecutor} at the impact of a projectile of the weapon's own cast, after the crystal's
 * own on_hit has landed, and only when that impact struck a MOB whose hit the server's damage gate does not refuse now,
 * and the crystal's own damage landed on it. A crystal that
 * ends on a block or by its lifetime never reaches here (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN: he wrote "on impact").
 *
 * <p><b>WHO ({@link #struck}), each filter gating before anything is kept, in this order</b> (the repo's nearest-loop rule):
 * not the struck mob and not the caster (by id); a MOB (Ben's "every other mob") that the engine's one table lets the
 * caster harm on the BURST path (so a passive animal or villager is spared, as a burst spares it, and a summon is never
 * hit); alive; not refused by the server's damage gate right now ({@link CombatWorld#hitRefusedNow}: the dragon fight's
 * immortal Mage); its BODY within the radius of the point of impact ({@link #distanceToBody}; a distance that is not a
 * number is outside it); and, with {@code needs_sight}, one of {@link BurstSight}'s three lines from the point clear of
 * blocks. The search is {@link CombatWorld#combatantsNear}, which the server answers with a BOX; the distance filter cuts
 * the sphere.
 *
 * <p><b>WHAT.</b> Each one takes the level's damage ONCE, as SECONDARY damage ({@link Caster#asSecondary}): the same Damage
 * arm and every term the crystal's own hit carries (score, enchant percent, class bonus, charge, crit), the amount replaced,
 * under its own source on the PLAYERHIT line ({@link #source}), never a hit (so it splits nothing, chains nothing and stamps
 * nothing), its kill the caster's. The enchant's visual plays at each one, at the middle of its body. Against one mob alone
 * nothing at all happens: no damage, no visual, no line.
 *
 * <p><b>THREAD.</b> The impact's: the region that owns the projectile's last segment, where {@code ProjectileFlight}
 * scheduled the step. Every read here ({@code combatantsNear}, {@code lineOfSightClear}) is the same read a burst at an
 * impact makes on that thread; every write goes through a body's handle.
 */
public final class CrystalSplit {

    private CrystalSplit() {}

    /** The source a fragment's damage carries on the PLAYERHIT line: {@code <enchant id>/fragment}. */
    public static String source(String enchantId) {
        return enchantId + "/fragment";
    }

    /**
     * HOW FAR {@code point} IS FROM {@code body}'S BODY, in blocks: from the point to the nearest point of the upright line
     * from its feet to the top of its box ({@code bodyHeight}; its eye height when the snapshot carries none). CC'S CALL
     * 2026-12-21 for Ben's "within a 3 block radius" ("whose body is within 3 blocks", the brief): the snapshot carries no
     * width, so a body is its standing line.
     */
    public static double distanceToBody(Vec3 point, CombatantSnapshot body) {
        double h = body.bodyHeight() > 0 && Double.isFinite(body.bodyHeight()) ? body.bodyHeight() : body.eyeHeight();
        Vec3 feet = body.position();
        double y = Math.max(feet.y(), Math.min(feet.y() + h, point.y()));
        return Math.sqrt(point.distanceSquared(new Vec3(feet.x(), y, feet.z())));
    }

    /** Every body a split at {@code point} strikes, in the order the world found them. See the class note. */
    public static List<Combatant> struck(CombatWorld world, Caster caster, UUID struckId, Vec3 point,
                                         EnchantBehaviour.Fragmentation fragmentation) {
        double radius = fragmentation.radius();
        List<Combatant> out = new ArrayList<>();
        for (Combatant c : world.combatantsNear(point, radius)) {
            if (c.id().equals(struckId) || c.id().equals(caster.id())) continue;   // only the OTHERS, never himself
            CombatantSnapshot s = c.state();
            if (!MobHostility.countsAsAMobHit(s.side())) continue;                  // a mob
            if (!MobHostility.harms(MobHostility.ENGINE_ATTACKER, s.side(), false, s.passive(),
                    world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()), MobHostility.PvpPath.BURST)) continue;
            if (!s.alive()) continue;
            // A BODY THAT CANNOT BE HURT NOW (the seat's A1, 2026-12-21): the fight's own gate answers, so no fragment, and
            // no visual, is spent on the immortal Mage or the dragon beside a struck mob.
            if (world.hitRefusedNow(c.id())) continue;
            // The sphere, from the server's box. Written !(d <= r) so a distance that is not a number is SKIPPED (the
            // seat's A2): NaN > r is false, and would keep the body.
            if (!(distanceToBody(point, s) <= radius)) continue;
            if (fragmentation.needsSight() && !BurstSight.reaches(world, point, s)) continue;
            out.add(c);
        }
        return out;
    }

    /**
     * SPLIT at {@code point}: the crystal of {@code caster}'s cast of the weapon (its on_hit {@code onHit}) struck
     * {@code struckId} there. Returns how many bodies the fragments struck (0: nothing happened at all).
     */
    public static int split(CombatWorld world, Caster caster, String enchantId, int level,
                            EnchantBehaviour.Fragmentation fragmentation, List<EffectSpec> onHit, UUID struckId,
                            Vec3 point) {
        List<Combatant> struck = struck(world, caster, struckId, point, fragmentation);
        if (struck.isEmpty()) return 0;
        double amount = fragmentation.damageAt(level);
        EffectSpec.Damage damage = io.github.butterflysmp.rpg.core.ability.BehaviourCasts
                .fragmentDamage(onHit, amount, fragmentation.element()).orElse(null);
        if (damage == null) return 0;   // the loader refuses a weapon whose on_hit has no literal damage
        Caster fragment = caster.asSecondary(source(enchantId));
        EffectApplier applier = new EffectApplier(world);
        for (Combatant c : struck) {
            if (fragmentation.visual() != null) world.present(BurstSight.middle(c.state()), fragmentation.visual());
            applier.applyToSet(List.of(damage), fragment, List.of(c), point, Vec3.ZERO);
        }
        int n = struck.size();
        world.traceNamed(caster.id(), (name, tick) -> splitLine(name, enchantId, level, n, point, tick));
        return n;
    }

    /** The {@code FRAGMENT split} line a gate reads under {@code /rpg mobtrace}: one per split that struck anyone. */
    public static String splitLine(String player, String enchantId, int level, int struck, Vec3 at, long tick) {
        return "FRAGMENT split player=" + player + " enchant=" + enchantId + " level=" + level + " struck=" + struck
                + " at=" + String.format(Locale.ROOT, "%.3f %.3f %.3f", at.x(), at.y(), at.z()) + " tick=" + tick;
    }
}
