package io.github.butterflysmp.rpg.core.hud;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who owns a player's action bar at tick t: the stats line, or a message HOLDING it until tick T.
 * Mining S1-c (the seat's mechanism rulings 1-3, 2026-11-14), for Ben's "Is it possible to have the
 * pickaxe message over ride the action bar for 1.5s".
 *
 * <p><b>The rule.</b> A hold started at tick {@code s} for {@code n} ticks owns the bar for
 * {@code s <= t < s + n}. The stats bar asks on each of its own beats ({@link #beat}): while a hold is
 * live the beat RE-SENDS the held message (so its time on screen never depends on how long a client
 * keeps an action bar up), and the first beat at or after {@code s + n} draws the stats line again and
 * reports the end, once. A newer hold REPLACES an older one. {@link #clear} ends a hold (quit). Nothing
 * is persisted: this is a map, lost on restart.
 *
 * <p><b>NAME THE QUANTITY:</b> ticks are SERVER ticks, integers. A hold of 30 is 1.5 s only at 20 TPS.
 *
 * <p><b>THREADING.</b> A player's entry is read and written by that player's own thread only: the
 * stats bar's per-player loop (the entity scheduler) and the input that starts a hold (a Bukkit event
 * for that player). On Paper both are the main thread. The map is concurrent and each write is a
 * single atomic operation ({@code put}, {@code remove(key, value)}), so entries of different players
 * may also be touched from different region threads (Folia) safely. The generic {@code M} is the
 * message, so core never sees an Adventure {@code Component}.
 */
public final class ActionBarHolds<M> {

    /**
     * One hold. {@code traced} says whether its end is logged (the dev trace was on for the player when
     * it started).
     */
    public record Hold<M>(M message, String reason, long start, long until, boolean traced, Countdown<M> countdown) {

        /** A hold whose text is fixed when it is sent: every notice but a cooldown line. */
        public Hold(M message, String reason, long start, long until, boolean traced) {
            this(message, reason, start, until, traced, null);
        }

        /** Is this a COOLDOWN LINE, whose text counts down ({@link CooldownLine}, L2)? */
        public boolean counts() {
            return countdown != null;
        }

        /**
         * Has this hold ended at tick {@code now}: its time is up, or (a cooldown line) the thing it counts down to is
         * ready. L2: "a cooldown line never shows a time for something ready".
         */
        public boolean endedAt(long now) {
            return now >= until || (countdown != null && countdown.remaining().applyAsLong(now) <= 0);
        }

        /** What the bar shows at tick {@code now}: the fixed message, or a cooldown line drawn from what remains then. */
        public M messageAt(long now) {
            return countdown == null ? message : countdown.render().apply(countdown.remaining().applyAsLong(now));
        }
    }

    /**
     * A COOLDOWN LINE'S LIVE TEXT (L2, 2026-12-12). {@code remaining} answers how many ticks remain AT a server tick, read
     * from the real thing each time (the cooldown tracker, a reload's stamped end), never extrapolated from the first
     * send; {@code render} draws the line for a number of ticks remaining.
     */
    public record Countdown<M>(java.util.function.LongUnaryOperator remaining, java.util.function.LongFunction<M> render) {
        public Countdown {
            java.util.Objects.requireNonNull(remaining);
            java.util.Objects.requireNonNull(render);
        }
    }

    /** What one beat of the stats bar does. */
    public sealed interface Beat<M> permits Beat.Stats, Beat.Held, Beat.Released {
        /** No hold: draw the stats line. */
        record Stats<M>() implements Beat<M> { }
        /**
         * A live hold: RE-SEND {@code message}, and do not draw the stats line. {@code message} is the hold's own for a
         * fixed notice, and a cooldown line's text drawn at this tick for one that counts.
         */
        record Held<M>(Hold<M> hold, M message) implements Beat<M> { }
        /** The first beat at or after the hold's end: draw the stats line, and report the end once. */
        record Released<M>(Hold<M> hold) implements Beat<M> { }
    }

    private final ConcurrentHashMap<UUID, Hold<M>> holds = new ConcurrentHashMap<>();

    /**
     * Starts this player's hold, REPLACING any older one. @param now the current server tick
     * @param ticks how long the message owns the bar; must be positive
     * @return the hold, whose {@code until} is {@code now + ticks}
     */
    public Hold<M> hold(UUID player, M message, String reason, long now, int ticks, boolean traced) {
        if (ticks <= 0) throw new IllegalArgumentException("a hold needs at least one tick, got " + ticks);
        Hold<M> hold = new Hold<>(message, reason, now, now + ticks, traced);
        holds.put(player, hold);
        return hold;
    }

    /**
     * Starts this player's COOLDOWN LINE (L2), REPLACING any older hold: it holds {@link CooldownLine#holdTicks} of what
     * remains at {@code now}, and its first text is drawn from that. @return the hold
     */
    public Hold<M> holdCountdown(UUID player, String reason, long now, Countdown<M> countdown, boolean traced) {
        long remaining = countdown.remaining().applyAsLong(now);
        Hold<M> hold = new Hold<>(countdown.render().apply(remaining), reason, now, now + CooldownLine.holdTicks(remaining),
                traced, countdown);
        holds.put(player, hold);
        return hold;
    }

    /** One beat of this player's stats bar at tick {@code now}. Releases an ended hold. */
    public Beat<M> beat(UUID player, long now) {
        Hold<M> hold = holds.get(player);
        if (hold == null) return new Beat.Stats<>();
        if (!hold.endedAt(now)) return new Beat.Held<>(hold, hold.messageAt(now));
        // Remove THIS hold only: a newer one that replaced it in between must survive.
        holds.remove(player, hold);
        return new Beat.Released<>(hold);
    }

    /**
     * ONE REFRESH OF A COOLDOWN LINE at tick {@code now}, every {@link CooldownLine#REFRESH_TICKS} while one holds the bar
     * (L2). Empty when this player's hold is not a cooldown line, or there is none: a fixed notice is the 10-tick beat's,
     * exactly as before, and the refresh neither re-sends nor releases it. Otherwise {@link Beat.Held} with the text drawn
     * now, or {@link Beat.Released} the first time it has ended (time up, or ready): the stats line is due at once.
     */
    public java.util.Optional<Beat<M>> refresh(UUID player, long now) {
        Hold<M> hold = holds.get(player);
        if (hold == null || !hold.counts()) return java.util.Optional.empty();
        if (!hold.endedAt(now)) return java.util.Optional.of(new Beat.Held<>(hold, hold.messageAt(now)));
        holds.remove(player, hold);
        return java.util.Optional.of(new Beat.Released<>(hold));
    }

    /**
     * Is a hold LIVE for this player at tick {@code now}: started, and {@code now < until}? Mining S2
     * (the seat's ruling 8): the DENIED sound plays only when a hold STARTS with none already live. A
     * hold whose end has passed is not live even before a beat has released it.
     */
    public boolean isLive(UUID player, long now) {
        Hold<M> hold = holds.get(player);
        return hold != null && !hold.endedAt(now);
    }

    /** Ends this player's hold (on quit). */
    public void clear(UUID player) {
        holds.remove(player);
    }

    /** The end line, logged by the stats bar when a traced hold is released. */
    public static String endLine(String player, Hold<?> hold, long tick) {
        return String.format(Locale.ROOT, "HUD hold-end player=%s reason=%s start=%d until=%d tick=%d",
                player, hold.reason(), hold.start(), hold.until(), tick);
    }
}
