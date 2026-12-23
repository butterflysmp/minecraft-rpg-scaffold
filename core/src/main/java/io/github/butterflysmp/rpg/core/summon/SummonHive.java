package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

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
     * S1 (u7/bf-swarm, the seat's brief of 2026-12-22): THE HIVE'S LIFE AS CAST, in ticks: its file's {@code life_ticks} plus
     * Swarm's seconds x 20, read once at the cast ({@link SummonEnchants.AtCast#swarm}). Ben: "Swarm - Adds 6/12/18 seconds
     * to the bee hive": 600 + 120 / 240 / 360 = 720 / 840 / 960 (36 / 42 / 48 s), one / two / three more bees
     * ({@link #beesInAll}). Without Swarm it is the file's own.
     */
    public static int lifeTicks(SummonDefinition.Hive hive, SummonEnchants.AtCast enchants) {
        return hive.lifeTicks() + (int) Math.round(enchants.swarm() * 20.0);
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

    // ------------------------------------------------------------------------------------------------ the bees (u7/be-bees)

    /**
     * B1: IS A BEE DUE AT {@code elapsed}? Ben: "Summons a bee every 6 seconds". The first at the cast (0), then every
     * {@code everyTicks} while the hive STANDS, so never at or after {@code lifeTicks} (the end instant makes none): a 600
     * tick hive with 120 makes its bees at 0, 120, 240, 360 and 480, five. A negative elapsed is never due.
     */
    public static boolean beeDue(long elapsed, int everyTicks, int lifeTicks) {
        return elapsed >= 0 && elapsed < lifeTicks && elapsed % everyTicks == 0;
    }

    /** B1: how many bees a hive of {@code lifeTicks} makes in all, if none dies early: the due ticks counted. */
    public static int beesInAll(int everyTicks, int lifeTicks) {
        return (lifeTicks - 1) / everyTicks + 1;
    }

    /** What the bees of a hive do when it ends. */
    public enum BeeFate {
        /** B6: they live on, follow and guard HIM, and leave when their timer ends. */
        LINGER,
        /** B7: they leave at once, with their hive. */
        LEAVE
    }

    /**
     * B6, B7: WHAT ITS BEES DO WHEN THE HIVE ENDS, by why it ended. Ben: "Bees stay until killed or the hive is destroyed
     * then a 30s timer starts and they disappear". LINGER when the hive timed out ({@link SummonRemoval#EXPIRED}), was
     * destroyed ({@link SummonRemoval#DEATH}) or was replaced by his recast ({@link SummonRemoval#REPLACE}); every other
     * end (his death, quit, world change, a dismiss, the backstop, /kill, the void, a server stop, the selftest's clear)
     * LEAVE (SEAT PLACEHOLDER 2026-12-22, B7).
     */
    public static BeeFate fate(SummonRemoval cause) {
        return switch (cause) {
            case EXPIRED, DEATH, REPLACE -> BeeFate.LINGER;
            default -> BeeFate.LEAVE;
        };
    }

    /**
     * T1, T2: HOW MANY BEES A HIVE RELEASES WHEN IT ENDS, by why it ended. Ben: "When the hive is destroyed, release a
     * swarm of 4/5/6 bees", and asked whether only when destroyed: "Whenever the hive ends". The brief reads "ends" as
     * TIMING OUT ({@link SummonRemoval#EXPIRED}) or being DESTROYED ({@link SummonRemoval#DEATH}); every other end (his
     * recast, his death, quit, a dismiss, the backstop, a server stop) releases none. The count is Territorial's at the
     * hive's cast ({@code enchants.territorial()}), a whole number of bees; 0 without it.
     */
    public static int releases(SummonRemoval cause, SummonEnchants.AtCast enchants) {
        return switch (cause) {
            case EXPIRED, DEATH -> (int) Math.round(enchants.territorial());
            default -> 0;
        };
    }

    /** B6: has this lingering bee's timer ended? At exactly {@code until}, it has. */
    public static boolean lingerEnded(long until, long now) {
        return now >= until;
    }

    /**
     * B5: IS THIS MOB A REASON FOR A BEE TO ATTACK IT, WHILE ITS HIVE STANDS? Ben: "They guard the hive". A hostile kind
     * (its own {@code Enemy}), or any mob whose target is the hive or the hive's owner; within the guard radius of the HIVE,
     * which {@link SummonGuard#decide} measures (its {@code targetsHim} input). Who may be harmed at all is still the one
     * table's ({@link MobHostility#summonHarms}, in the decision).
     */
    public static boolean beeReason(boolean hostileKind, boolean targetsHiveOrOwner) {
        return hostileKind || targetsHiveOrOwner;
    }

    /**
     * B5: THE BEE'S DECISION WHILE ITS HIVE STANDS: the guard's own decision ({@link SummonGuard#decide}) with the HIVE in
     * the owner's place and the hive's radii ({@link SummonDefinition.Bees#hiveGuard}): an order first, then a mob that
     * damaged him, then a mob within the guard radius of the hive that {@link #beeReason} names; idle beyond the hover
     * radius it flies back; beyond its teleport-back it is put back at the hive.
     */
    public static SummonGuard.Decision beeDecide(SummonDefinition.Bees bees, Vec3 hive, Vec3 bee,
                                                 java.util.Optional<UUID> directed, java.util.Optional<SummonGuard.Held> held,
                                                 java.util.List<SummonGuard.Candidate> candidates, long now) {
        return SummonGuard.decide(bees.hiveGuard(), hive, bee, directed, held, candidates, now);
    }

    /** The lure pass's line, written only while {@code /rpg mobtrace} is on. */
    public static String lureLine(SummonStore.Summon hive, int mobs, long now) {
        return String.format(Locale.ROOT, "SUMMON hive-lure owner=%s body=%s mobs=%d tick=%d", hive.owner(), hive.body(), mobs,
                now);
    }
}
