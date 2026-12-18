package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.build.LoadoutSlot;

/**
 * W4: THE TAKEOVER, asked at the top of the stone's cast (the seat's build brief, Solar Divergence part 2, 2026-12-15).
 * Ben: <i>"No left click doesn't do anything. This is to prevent players from being able to use other abilities during
 * the ultimate."</i>
 *
 * <p>While his window is open: LEFT is swallowed; the ultimate key is swallowed; a recast follow-up is swallowed (R7: it
 * never reaches the tracker, which is asked after this); RIGHT fires only when the window answers fire (R4). Every swallow
 * is silent. With no window open, everything passes to the stone as before.
 */
public final class WindowTakeover {

    private WindowTakeover() {}

    public enum Verdict { PASS, SWALLOW, FIRE }

    public static Verdict decide(boolean open, LoadoutSlot slot, boolean canFire) {
        if (!open) return Verdict.PASS;
        if (slot == LoadoutSlot.ACTIVE_2 && canFire) return Verdict.FIRE;
        return Verdict.SWALLOW;
    }
}
