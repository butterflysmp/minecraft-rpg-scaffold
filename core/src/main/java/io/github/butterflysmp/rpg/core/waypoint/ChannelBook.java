package io.github.butterflysmp.rpg.core.waypoint;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * THE CHANNEL (the seat's W3, 2026-12-03; Ben: "6. yes" to the old game's stand-still): ONE for both kinds of waypoint,
 * pure and time-based. Started from the screen; {@link #CHANNEL_TICKS} long; he must stand still.
 *
 * <ul>
 *   <li><b>CANCELLED</b> by moving more than {@link #MOVE_LIMIT_BLOCKS} from where he started (turning his head is not
 *       moving: only the position is read), by the waypoint going, by his no longer being allowed ({@link #step}); and by
 *       damage, death and quitting, which the paper side reports through {@link #cancel}.</li>
 *   <li><b>ONE channel per player</b>: starting another replaces it.</li>
 *   <li><b>AT THE END</b> it says {@link Step.Complete}; what follows (allowed asked again, a use held, he is sent) is
 *       {@link WaypointBook#reserve} and the paper side's.</li>
 * </ul>
 *
 * <p>Ticks are read off the injected clock, so a step's elapsed time is {@code now - startedAt} whatever ran between.
 * Every method is {@code synchronized}.
 */
public final class ChannelBook {

    /** The old game's 15 seconds (Ben: "6. yes"). */
    public static final int CHANNEL_TICKS = 300;

    /** SEAT PLACEHOLDER: the farthest he may be from where he started, blocks, in any direction. */
    public static final double MOVE_LIMIT_BLOCKS = 0.5;

    /** How often the countdown is said, ticks. */
    public static final int ANNOUNCE_EVERY_TICKS = 20;

    /**
     * HIS BED (Ben, 2026-12-19: "add the ability to teleport to your bed via the rifts and pylons menu"): a channel to his
     * bed is an ordinary channel whose waypoint is this id. The same wait, move limit and countdown as a pylon's. Negative,
     * so no waypoint can have it: {@link WaypointBook} issues ids from 1 upward ({@code nextId}, its only issuer).
     */
    public static final long BED = -1L;

    /** Why a channel ended without sending him. */
    public enum Why { MOVED, DAMAGED, DIED, QUIT, GONE, NOT_ALLOWED }

    /** Where he stands: the world's name and blocks. */
    public record At(String world, double x, double y, double z) {}

    /** One channel: whose, to which waypoint, from where, since when. */
    public record Channel(UUID player, long waypoint, At from, long startedAt) {}

    /** One step's answer. */
    public sealed interface Step {
        /** Still channelling: the whole seconds left, and whether this tick says them. */
        record Continue(int secondsLeft, boolean announce) implements Step {}

        record Cancelled(Why why, long waypoint) implements Step {}

        /** 300 ticks stood still: send him (after asking again). The channel is over. */
        record Complete(long waypoint) implements Step {}

        /** He has no channel. */
        record None() implements Step {}

        None NONE = new None();
    }

    private final LongSupplier now;
    private final Map<UUID, Channel> channels = new HashMap<>();

    public ChannelBook(LongSupplier now) {
        this.now = now;
    }

    /** His channel to {@code waypoint} from {@code from}, starting now; the one he had is returned, replaced. */
    public synchronized Optional<Channel> start(UUID player, long waypoint, At from) {
        return Optional.ofNullable(channels.put(player, new Channel(player, waypoint, from, now.getAsLong())));
    }

    public synchronized Optional<Channel> of(UUID player) {
        return Optional.ofNullable(channels.get(player));
    }

    /** Damage, death or a quit (or the paper side's own reason): his channel ends, and is returned. */
    public synchronized Optional<Channel> cancel(UUID player) {
        return Optional.ofNullable(channels.remove(player));
    }

    public synchronized java.util.Set<UUID> channelling() {
        return java.util.Set.copyOf(channels.keySet());
    }

    /**
     * One tick of his channel. In this order: the waypoint gone; his no longer being allowed; moved (another world, or
     * more than {@link #MOVE_LIMIT_BLOCKS} away); 300 ticks done; else the seconds left.
     *
     * @param waypointLive whether his waypoint still exists
     * @param allowed      whether he may still use it
     */
    public synchronized Step step(UUID player, At at, boolean waypointLive, boolean allowed) {
        Channel c = channels.get(player);
        if (c == null) return Step.NONE;
        if (!waypointLive) return end(c, Why.GONE);
        if (!allowed) return end(c, Why.NOT_ALLOWED);
        if (moved(c.from(), at)) return end(c, Why.MOVED);
        long elapsed = now.getAsLong() - c.startedAt();
        if (elapsed >= CHANNEL_TICKS) {
            channels.remove(player);
            return new Step.Complete(c.waypoint());
        }
        int secondsLeft = (int) ((CHANNEL_TICKS - elapsed + ANNOUNCE_EVERY_TICKS - 1) / ANNOUNCE_EVERY_TICKS);
        return new Step.Continue(secondsLeft, elapsed > 0 && elapsed % ANNOUNCE_EVERY_TICKS == 0);
    }

    static boolean moved(At from, At at) {
        if (!from.world().equals(at.world())) return true;
        double dx = at.x() - from.x(), dy = at.y() - from.y(), dz = at.z() - from.z();
        return dx * dx + dy * dy + dz * dz > MOVE_LIMIT_BLOCKS * MOVE_LIMIT_BLOCKS;
    }

    private Step end(Channel c, Why why) {
        channels.remove(c.player());
        return new Step.Cancelled(why, c.waypoint());
    }
}
