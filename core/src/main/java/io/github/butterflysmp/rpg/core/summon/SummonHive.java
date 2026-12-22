package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.ability.Decoys;

import java.util.Locale;
import java.util.UUID;

/**
 * THE BEEHIVE'S HIVE, DECIDED PURELY (the seat's brief of 2026-12-22, H1 to H9). Ben, verbatim: <i>"I have a new Summoner
 * weapon. This one is slightly different than the others. It drops a stationary bee hive that lasts for 30s and Summons a
 * bee every 6 seconds. The bee hive had health and attracts enemies."</i> and, of its health, <i>"250"</i>.
 *
 * <p>The paper side ({@code SummonHives}) runs ONE step per tick on the hive's own thread and asks here what is due. Every
 * clock counts {@code elapsed}: the ticks since the hive was cast (the cast's own tick is elapsed 0).
 */
public final class SummonHive {

    private SummonHive() {}

    /**
     * H4: has the hive's time run out? It stands for {@code lifeTicks} (600: elapsed 0 to 599) and ends AT elapsed
     * {@code lifeTicks}, the first tick it no longer stands ({@link SummonRemoval#EXPIRED}).
     */
    public static boolean expired(long elapsed, int lifeTicks) {
        return elapsed >= lifeTicks;
    }

    /**
     * A6 (the seat's Beehive amendment 1, 2026-12-22): WHY A HIVE ENDED, when it is removed for {@code cause} at
     * {@code elapsed}. The hive's life (600) equals its weapon's cooldown (600), so his recast on the first allowed tick
     * can reach the hive before its own step does. A hive whose time is already up ({@link #expired}) when it is REPLACED
     * ended by time: {@link SummonRemoval#EXPIRED}. Replaced before its time is up, it is still REPLACE. Every other
     * cause is itself.
     */
    public static SummonRemoval endCause(SummonRemoval cause, long elapsed, int lifeTicks) {
        return cause == SummonRemoval.REPLACE && expired(elapsed, lifeTicks) ? SummonRemoval.EXPIRED : cause;
    }

    /**
     * H6: is a lure pass due at {@code elapsed}? At the cast (0) and every {@code periodTicks} after, while it stands. A
     * negative elapsed (a clock read before the cast's tick) is never due.
     */
    public static boolean lurePass(long elapsed, int periodTicks) {
        return elapsed >= 0 && elapsed % periodTicks == 0;
    }

    /**
     * H6: IS THIS MOB TURNED ON THE HIVE? RULED as Ben ruled for Levitate ("Ordinary mobs only"): exactly Levitate's own
     * rule ({@link Decoys#lures}), reused unchanged, with the hive in the decoy's place. {@code holds} is read as: NOTHING,
     * no target; CASTER, the hive's OWNER; BODY, the hive itself; OTHER, anything else (another player, a bee, any summon),
     * which is left alone. A boss (the dragon, a fight's Mage) is never fooled; a summon is never lured (its side is SUMMON).
     */
    public static boolean lures(Decoys.Near near, double radius) {
        return Decoys.lures(near, radius);
    }

    /** What a lured mob holds now, from its target's id: none, the owner, the hive, or anything else. */
    public static Decoys.Holds holds(UUID target, UUID owner, UUID hive) {
        if (target == null) return Decoys.Holds.NOTHING;
        if (target.equals(owner)) return Decoys.Holds.CASTER;
        if (target.equals(hive)) return Decoys.Holds.BODY;
        return Decoys.Holds.OTHER;
    }

    /** The lure pass's line, written only while {@code /rpg mobtrace} is on. */
    public static String lureLine(SummonStore.Summon hive, int mobs, long now) {
        return String.format(Locale.ROOT, "SUMMON hive-lure owner=%s body=%s mobs=%d tick=%d", hive.owner(), hive.body(), mobs,
                now);
    }
}
