package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;

import java.util.UUID;

/**
 * MARK, WIRED (the seat's brief of 2026-12-21, M2 and M3): EVERY HIT A SUMMON LANDS IS PRICED HERE, just before its
 * {@code applyDamageAs}. The order is read off the store at THIS moment ({@link SummonStore#directed}), the rule is core's
 * ({@link SummonEnchants#marked}), and a hit Mark added to writes one {@code SUMMON mark} line before its hit line (C10).
 * A hit Mark does not touch is returned as the very same double and writes nothing.
 *
 * <p>The callers: the wolf's single hit ({@code SummonGoal}), every bite, ridden or not ({@code SummonBites}), every bolt and
 * each body of the ridden fireball's burst ({@code SummonBolt.hit}), the golem's strike ({@code SummonVanguardGoal}) and
 * the Watcher's beam ({@code SummonWatcherGoal}, a set's summon: {@code AtCast.NONE}, so never marked).
 * {@code SummonMarkWiringTest} counts them.
 */
final class SummonMarks {

    private SummonMarks() {}

    /** What this hit of {@code summon}'s body {@code bodyId} on {@code victim} sends, given it would send {@code amount}. */
    static double sent(AdapterContext ctx, SummonStore.Summon summon, UUID bodyId, UUID victim, double amount, Vec3 at,
                       long tick) {
        SummonEnchants.Hit hit = SummonEnchants.marked(amount, summon.enchants(), ctx.summons().directed(bodyId), victim);
        if (hit.marked()) ctx.log().info(SummonTrace.mark(summon, at, victim, amount, hit.sent(), tick));
        return hit.sent();
    }
}
