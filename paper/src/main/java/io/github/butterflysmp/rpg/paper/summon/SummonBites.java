package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Location;
import org.bukkit.entity.Mob;

import java.util.List;
import java.util.UUID;

/**
 * A SUMMON'S BITE, EXECUTED (the seat's B3, B6 and B7, 2026-12-08): the ONE place a bite lands, called by the goal on its
 * own (B4) and, from PR 4, by the saddle's left click (R10), so the two cannot disagree. Core decides who is bitten
 * ({@link SummonBite#bitten}); this reads the world for it and lands the hits.
 *
 * <p>In order: the clock is started ({@link SummonStore#bit}); the wolf is turned to the yaw and swings (a visual only);
 * the bodies near its eye are read on this thread and judged; the visual plays at the cone's front; ONE
 * {@code SUMMON bite} line is written, then each body bitten takes the summon's hit EXACTLY as the goal's single hit lands
 * it ({@code applyDamageAs(SUMMON, damage, owner, NORMAL, APPLIES, element, weapon accrual)}), full damage to each (Ben:
 * "I don't want a 0.5 multiplier on it"), each with its own {@code SUMMON hit} line. Never a wielder's hit: the engine's
 * {@code primaryHit} is not called, so no enchant reads it as one.
 *
 * <p>Runs on the wolf's own thread (its goal tick, or its entity-scheduler task): {@code combatantsNear} snapshots there.
 */
final class SummonBites {

    /**
     * How far past the reach the body query reaches. CC'S CALL: the cone cast's own pad ({@code CastExecutor.CONE_QUERY_PAD},
     * 4.0), which is private there. Alternative: a pad of the tallest eye height. Since W1 (2026-12-08) the bite is judged
     * on the level from the feet, and the query is a BOX of half-side {@code reach + 4} about the eye (its x and z are the
     * feet's): on the level it holds every body within the reach; vertically, a body bitten has its feet at most
     * {@code vertical} above the eye (the wolf's top) and its top at least {@code scaledEye + vertical} below it, both
     * inside the box while {@code scaledEye + vertical <= reach + 4} (shipped: 1.088 + 1.0 against 7.0).
     */
    static final double QUERY_PAD = 4.0;

    private SummonBites() {}

    /**
     * One bite along {@code yaw}. Returns how many bodies it bit. The caller has judged the clock ready. {@code aimedAt} is
     * the body it was aimed at (the goal's held target), or {@code null} for none (the saddle): A1, a passive body is
     * bitten only when it is that one ({@link SummonBite#bitten}).
     */
    static int bite(AdapterContext ctx, SummonStore.Summon summon, SummonDefinition.Bite bite, Mob body, double scaledEye,
                    double yaw, UUID aimedAt, boolean ridden, long now) {
        ctx.summons().bit(body.getUniqueId(), now);
        body.setRotation((float) yaw, 0f);
        body.swingMainHand();   // the visual; the damage is ours, below
        Location feet = body.getLocation();
        Vec3 at = new Vec3(feet.getX(), feet.getY(), feet.getZ());
        Aim aim = SummonBite.aim(SummonBite.eye(at, scaledEye), yaw);
        PaperCombatWorld world = new PaperCombatWorld(body.getWorld(), ctx);
        List<Combatant> bitten = SummonBite.bitten(bite, at, scaledEye, yaw,
                world.combatantsNear(aim.origin(), bite.reach() + QUERY_PAD), body.getUniqueId(), aimedAt,
                world::lineOfSightClear);
        world.present(SummonBite.front(aim, bite), bite.visual());
        ctx.log().info(SummonTrace.bite(summon, at, ridden, yaw, bitten.size(), now));
        for (Combatant victim : bitten) {
            // MARK (2026-12-21, M3): priced at the bite, the ridden one too; unmarked it is summon.damage() unchanged
            double sent = SummonMarks.sent(ctx, summon, body.getUniqueId(), victim.id(), summon.damage(), at, now);
            victim.handle().applyDamageAs(MobHostility.Side.SUMMON, sent, summon.owner(), CritState.NORMAL,
                    DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());
            ctx.log().info(SummonTrace.hit(summon, at, victim.id(), summon.authoredDamage(), sent, summon.element(), now));
        }
        return bitten.size();
    }
}
