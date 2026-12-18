package io.github.butterflysmp.rpg.core.fight;

/**
 * F10 PART 1: THE FODDER (the seat's brief W1 and its amendment A1, 2026-12-18). Ben, 2026-11-19: "Endermen should
 * spawn frequently throughout the fight".
 *
 * <p><b>The trickle.</b> From the fight's start, every {@code trickleIntervalTicks}, {@code tricklePerSpawn} fodder
 * bodies.
 *
 * <p><b>ONE CAP FOR ALL FODDER (amendment A1, SEAT PLACEHOLDER 2026-12-18).</b> {@code maxAliveAllFodder} counts every
 * fodder body alive, the trickle's and the groups' alike. The trickle orders only while the count is under it, and a
 * released group's fodder members that do not fit are SKIPPED (the group is released anyway). Fodder never fills the
 * WAVE cap ({@link WaveSettings#maxAlive}). <i>Withdrawn:</i> the brief's first form gave the trickle a cap of its own
 * (8) and counted a group's fodder toward the wave cap. A group's Endermen are neutral and never need to die, so a few
 * groups later the wave cap was full of idle Endermen and no group was released again.
 *
 * <p>All three numbers are SEAT PLACEHOLDERS of 2026-12-18 ({@code trickleIntervalTicks} 100,
 * {@code tricklePerSpawn} 1, {@code maxAliveAllFodder} 12); Ben has not set them.
 *
 * @param trickleIntervalTicks ticks between trickle spawns, at least 1; the first is that long after the fight starts
 * @param tricklePerSpawn      fodder bodies per trickle spawn, at least 1
 * @param maxAliveAllFodder    the most fodder bodies alive at once, trickle and groups together, at least 1
 */
public record FodderSettings(long trickleIntervalTicks, int tricklePerSpawn, int maxAliveAllFodder) {

    public FodderSettings {
        if (trickleIntervalTicks < 1) {
            throw new IllegalArgumentException("trickleIntervalTicks must be >= 1: " + trickleIntervalTicks);
        }
        if (tricklePerSpawn < 1) throw new IllegalArgumentException("tricklePerSpawn must be >= 1: " + tricklePerSpawn);
        if (maxAliveAllFodder < 1) {
            throw new IllegalArgumentException("maxAliveAllFodder must be >= 1: " + maxAliveAllFodder);
        }
    }
}
