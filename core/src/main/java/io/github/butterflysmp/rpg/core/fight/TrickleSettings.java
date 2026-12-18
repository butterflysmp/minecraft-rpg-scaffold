package io.github.butterflysmp.rpg.core.fight;

/**
 * F10 PART 1: THE ENDERMEN'S TRICKLE (the seat's brief W1, 2026-12-18, M1). Ben, 2026-11-19: "Endermen should spawn
 * frequently throughout the fight". From the fight's start, every {@code intervalTicks}, {@code perSpawn} fodder
 * bodies, while fewer than {@code maxAlive} of the trickle's own are alive. Its cap is its own: the trickle's bodies
 * are not wave bodies, and neither cap holds the other.
 *
 * <p>All three numbers are SEAT PLACEHOLDERS of 2026-12-18 ({@code intervalTicks} 100, {@code perSpawn} 1,
 * {@code maxAlive} 8); Ben has not set them.
 *
 * @param intervalTicks ticks between spawns, at least 1; the first is {@code intervalTicks} after the fight starts
 * @param perSpawn      fodder bodies per spawn, at least 1
 * @param maxAlive      the most of the trickle's own alive at once, at least 1
 */
public record TrickleSettings(long intervalTicks, int perSpawn, int maxAlive) {

    public TrickleSettings {
        if (intervalTicks < 1) throw new IllegalArgumentException("intervalTicks must be >= 1: " + intervalTicks);
        if (perSpawn < 1) throw new IllegalArgumentException("perSpawn must be >= 1: " + perSpawn);
        if (maxAlive < 1) throw new IllegalArgumentException("maxAlive must be >= 1: " + maxAlive);
    }
}
