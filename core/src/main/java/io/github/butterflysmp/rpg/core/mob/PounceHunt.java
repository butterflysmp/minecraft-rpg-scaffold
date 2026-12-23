package io.github.butterflysmp.rpg.core.mob;

/**
 * THE SKREEL PAIR'S HUNT (update 7, the seat's ruling R1, 2026-12-21). A pair never holds a vanilla target (step R8's
 * block stands); a dragon fight hands its pouncer a HUNT target instead, in memory, and this decides what that changes.
 *
 * <p>The cycle answers {@link PounceCycle.Step#STAND} for three reasons: it chose nobody inside its
 * {@code acquire_range}, the mount cannot act (no AI), or its target is inside the band. ONLY the first is replaced, and
 * only when the hunt target is live: then the mount walks toward it at the file's {@code path_speed}. The cycle is told
 * nothing about the hunt, so no wind-up, leap or stuck count can start from it; inside {@code acquire_range} the cycle
 * chooses as always. A pair outside any fight never has a hunt target, so every answer stays the cycle's.
 */
public final class PounceHunt {

    private PounceHunt() {}

    /**
     * Whether this tick the mount walks toward the hunt target instead of doing what the cycle said.
     *
     * @param step     the cycle's answer this tick
     * @param chose    whether the pair's own choice found a target inside its acquire range this tick
     * @param canAct   whether the mount has its AI (the cycle's own {@code canAct})
     * @param huntLive whether the pair holds a hunt target that is live
     */
    public static boolean walks(PounceCycle.Step step, boolean chose, boolean canAct, boolean huntLive) {
        return huntLive && canAct && !chose && step == PounceCycle.Step.STAND;
    }
}
