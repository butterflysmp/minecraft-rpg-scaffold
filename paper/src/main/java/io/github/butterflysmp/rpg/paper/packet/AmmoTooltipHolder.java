package io.github.butterflysmp.rpg.paper.packet;

/**
 * THE ONE VOLATILE REFERENCE A PACKET THREAD READS THE AMMO TOOLTIP THROUGH (the seat's threading ruling and A2,
 * 2026-12-07). {@link #publish} is called on the MAIN thread with a snapshot it has finished building; a packet
 * listener calls {@link #current} on a Netty thread and gets either the old snapshot or the new one, whole, never a
 * half-built one. Nothing here locks, and a published snapshot is never changed: a reload publishes another.
 */
public final class AmmoTooltipHolder {

    private volatile AmmoTooltipSnapshot current = AmmoTooltipSnapshot.EMPTY;

    /** Main thread only: replace the snapshot. */
    public void publish(AmmoTooltipSnapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("publish a snapshot, never null");
        this.current = snapshot;
    }

    /** Any thread: the snapshot as last published. */
    public AmmoTooltipSnapshot current() {
        return current;
    }
}
