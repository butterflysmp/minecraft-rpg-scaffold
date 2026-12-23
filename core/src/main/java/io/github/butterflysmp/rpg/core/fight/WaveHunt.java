package io.github.butterflysmp.rpg.core.fight;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * THE HUNT: A FIGHT'S GROUP BODIES WALK TO THE NEAREST LIVING PLAYER (update 7, the seat's brief W1 to W4 and its rulings
 * R1 to R4, 2026-12-21). Pure: the paper side ({@code FightWaves}) gathers the bodies and the participants and applies
 * the choice.
 *
 * <p>Ben, 2026-12-21: "the wave mobs spawn too far away to agro the player when they're in the mage's storm circle".
 * Asked how they should reach him, he chose "They hunt the nearest player (Recommended)": "Every wave mob is given the
 * nearest living player as its target when it spawns, and again whenever it has no target, from anywhere in the arena.
 * They still spawn spread out, as you asked before."
 *
 * <ul>
 *   <li><b>Who hunts ({@link #hunts}):</b> every GROUP body: a group's counting member, or a split child the fight
 *       adopted. Never the fodder (Ben, 2026-11-19: the Endermen "only agro" by vanilla or the channel;
 *       {@link ChannelAggro} is that rule, unchanged), and never a Skreel's mount (its rider is the hunter).</li>
 *   <li><b>When:</b> at its spawn (or adoption), and on every {@link #beat} while it is alive and {@link #wants} one.</li>
 *   <li><b>Never steals:</b> a body that already has a living target keeps it, so a mob a player is fighting does not
 *       turn away to a nearer one.</li>
 *   <li><b>At whom ({@link #choose}):</b> the nearest LIVING participant, straight-line 3D, feet to feet (the seat's R3),
 *       from anywhere: no ring test, no range, no sight. A tie goes to the lower uuid, as {@link ChannelAggro} breaks
 *       one. ({@link ChannelAggro} itself measures horizontally, and is unchanged.)</li>
 *   <li><b>The held range ({@link #followRangeBlocks}, the seat's R2):</b> a target set from across the arena is dropped
 *       by vanilla beyond the body's FOLLOW_RANGE (READ, javap on the 26.3 server jar: {@code TargetGoal
 *       .canContinueToUse}), whose default is 16 for all four wave mobs' bases ({@code Mob.createMobAttributes}). Group
 *       bodies are given the spawn radius plus the border's: derived from content, never a literal.</li>
 * </ul>
 */
public final class WaveHunt {

    private WaveHunt() {}

    /**
     * THE CHOICE: of the participants {@code living} accepts, the one nearest the body's feet in a straight line (3D). A
     * tie goes to the lower uuid ({@link UUID#compareTo}), so the list's order never decides. Coordinates are absolute,
     * blocks.
     *
     * @param living whether a participant may be chosen: not down, not dead, not a spectator, still in the fight's world
     * @return the chosen participant's id, or empty when nobody is eligible
     */
    public static Optional<UUID> choose(double x, double y, double z, List<RingFixture.Participant> participants,
                                        Predicate<UUID> living) {
        UUID best = null;
        double bestSq = Double.POSITIVE_INFINITY;
        for (RingFixture.Participant p : participants) {
            if (!living.test(p.id())) continue;
            double dx = p.feetXBlocks() - x;
            double dy = p.feetYBlocks() - y;
            double dz = p.feetZBlocks() - z;
            double sq = dx * dx + dy * dy + dz * dz;
            // Update 7's tidy (T2): an infinite or NaN distance is skipped. Infinity met "sq == bestSq" while best was
            // still null, and compareTo(null) threw. No real position reaches it; only WaveHuntTest's
            // aParticipantAtANonFiniteDistanceIsSkippedNotCompared exercises this line.
            if (!Double.isFinite(sq)) continue;
            if (sq < bestSq || (sq == bestSq && p.id().compareTo(best) < 0)) {
                best = p.id();
                bestSq = sq;
            }
        }
        return Optional.ofNullable(best);
    }

    /** How many participants {@code living} accepts (the log's reason to speak when it is zero). */
    public static int eligibleCount(List<RingFixture.Participant> participants, Predicate<UUID> living) {
        int n = 0;
        for (RingFixture.Participant p : participants) if (living.test(p.id())) n++;
        return n;
    }

    /** Whether a roster entry hunts: tokened (never a mount) and not the fodder mob. */
    public static boolean hunts(WaveRoster.Entry e, String fodderMobId) {
        return !e.mount() && !fodderMobId.equals(e.mobId());
    }

    /** Whether this body is to be given a target now: a hunter with no living target (the seat's R4). */
    public static boolean wants(WaveRoster.Entry e, String fodderMobId, boolean hasLivingTarget) {
        return hunts(e, fodderMobId) && !hasLivingTarget;
    }

    /** Whether fight tick {@code t} is a re-check beat, every {@code periodTicks} (content: {@code hunt_recheck_ticks}). */
    public static boolean beat(long t, int periodTicks) {
        return t % periodTicks == 0;
    }

    /**
     * THE HELD FOLLOW RANGE (the seat's R2): the spawn disc's radius plus the border's, blocks. A body spawns at most the
     * first from the centre and a participant inside the ring stands at most the second from it, so no two of them are
     * farther apart than the sum.
     */
    public static double followRangeBlocks(double spawnRadiusBlocks, double borderRadiusBlocks) {
        return spawnRadiusBlocks + borderRadiusBlocks;
    }

    /**
     * Whether a beat logs its line: when it gave at least one target, or when hunters are alive and nobody is eligible.
     * A quiet beat (nobody given a target, someone eligible) logs nothing, so a quiet fight does not log every second.
     */
    public static boolean logs(int targeted, int alive, int eligible) {
        return targeted > 0 || (eligible == 0 && alive > 0);
    }
}
