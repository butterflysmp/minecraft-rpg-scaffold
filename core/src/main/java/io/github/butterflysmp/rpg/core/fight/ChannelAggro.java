package io.github.butterflysmp.rpg.core.fight;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * F10 PART 4: THE FODDER ENDERMEN TURN ON THE PLAYERS INSIDE THE RING WHILE THE MAGE CHANNELS (the seat's brief W4 and
 * its ruling, 2026-12-18). Pure: the paper side gathers the bodies and the participants and applies the choice.
 *
 * <p>Ben, 2026-11-19: "Endermen should spawn frequently throughout the fight but only agro the players inside either via
 * normal vanilla agro or when the mage is channeling." Ben, 2026-11-21: "Channelling is when the slow close starts".
 *
 * <ul>
 *   <li><b>When:</b> while the ring's phase is {@link MageCycle.Phase#SLOW_CLOSE} ({@link #applies}): when the phase
 *       becomes it, then every {@link #REAPPLY_PERIOD_TICKS} fight ticks while it lasts ({@link #beat}).</li>
 *   <li><b>Who is turned:</b> a body the fight's waves own whose mob is the fodder mob, and which has NO target at all
 *       ({@link #wants}). One that already has any target, whoever it is, is left alone.</li>
 *   <li><b>At whom:</b> the participant INSIDE the ring nearest to it, horizontally ({@link #choose}). "Inside" is
 *       {@link Ring#contains}, the question the lightning and the kill rule ask: the edge is inside, and a closed ring
 *       holds nobody. Nobody inside: no target. Where the ENDERMAN stands plays no part.</li>
 *   <li><b>Never calmed (the seat's ruling, 2026-12-18, SEAT PLACEHOLDER, OPEN FOR BEN):</b> the brief's rule 3 (clear
 *       the target when the channel ends) is DROPPED. READ (javap, paper 26.3): a target given to an Enderman becomes its
 *       vanilla persistent anger on its next tick, and the API offers no way to end that anger, so a clear would be undone
 *       by the game within ticks. An Enderman a channel angers stays angry the game's own way.</li>
 * </ul>
 */
public final class ChannelAggro {

    /** While the Mage channels, every this many fight ticks an Enderman with no target is given one. */
    public static final int REAPPLY_PERIOD_TICKS = 20;

    private ChannelAggro() {}

    /** Whether the rule runs in this phase: the channel, which is the slow close. */
    public static boolean applies(MageCycle.Phase phase) {
        return phase == MageCycle.Phase.SLOW_CLOSE;
    }

    /** Whether fight tick {@code t} is a re-apply beat. */
    public static boolean beat(long t) {
        return t % REAPPLY_PERIOD_TICKS == 0;
    }

    /** Whether a roster entry is a fodder body: tokened (never a mount) and spawned as the fodder mob. */
    public static boolean isFodder(WaveRoster.Entry e, String fodderMobId) {
        return !e.mount() && fodderMobId.equals(e.mobId());
    }

    /** Whether this body is to be turned now: a fodder body with no target of any kind. */
    public static boolean wants(WaveRoster.Entry e, String fodderMobId, boolean hasTarget) {
        return isFodder(e, fodderMobId) && !hasTarget;
    }

    /**
     * THE CHOICE: of the participants the ring contains, the one nearest the Enderman's feet horizontally (height plays
     * no part, as in the ring). A tie goes to the lower uuid ({@link UUID#compareTo}), so the list's order never decides.
     * Every coordinate is absolute, blocks, in the same frame as {@code ring}.
     *
     * @return the chosen participant's id, or empty when nobody is inside
     */
    public static Optional<UUID> choose(double endermanXBlocks, double endermanZBlocks, Ring ring,
                                        List<RingFixture.Participant> participants) {
        UUID best = null;
        double bestSq = Double.POSITIVE_INFINITY;
        for (RingFixture.Participant p : participants) {
            if (!ring.contains(p.feetXBlocks(), p.feetZBlocks())) continue;
            double dx = p.feetXBlocks() - endermanXBlocks;
            double dz = p.feetZBlocks() - endermanZBlocks;
            double sq = dx * dx + dz * dz;
            if (sq < bestSq || (sq == bestSq && p.id().compareTo(best) < 0)) {
                best = p.id();
                bestSq = sq;
            }
        }
        return Optional.ofNullable(best);
    }

    /** How many participants the ring contains (the logs' {@code inside=}). */
    public static int insideCount(Ring ring, List<RingFixture.Participant> participants) {
        int n = 0;
        for (RingFixture.Participant p : participants) if (ring.contains(p.feetXBlocks(), p.feetZBlocks())) n++;
        return n;
    }
}
