package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.party.Allegiance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * THE WAYPOINT BOOK (the seat's W1, 2026-12-03, and its ruling (b) on the Rift): every pylon and the one Rift, pure, on
 * an injected tick clock. Ben: "The basic concept of pylons remains the same, a teleport point in the world"; "Rifts
 * still abide by the same rules".
 *
 * <ul>
 *   <li><b>A PYLON</b> is owned by the player who placed it. ONE per player: placing again replaces it. It closes
 *       {@link #LIFE_TICKS} after placing (Ben: "20 Minutes") and has {@link #USES} uses (Ben: "uses 6 max").</li>
 *   <li><b>THE RIFT</b> is owned by the player it was opened for. ONE at a time. It opens with NO instance and NO place
 *       (the seat's ruling (b)): the first arrival starts the Dragon Fight and {@link #riftStarted} binds that instance and
 *       its way in, once. It closes {@link #LIFE_TICKS} after its OPENING (the pylon's rule; Ben's "after the fight
 *       begins" is OPEN FOR BEN), has {@link #USES} uses (Ben: "At most 6 per fight"), and goes when its instance ends
 *       ({@link #instanceEnded}). A Rift closing or emptying never ends a fight: the book knows nothing of fights.</li>
 *   <li><b>WHO MAY USE ONE</b> ({@link #mayUse}): its owner, and whoever is allied with him AT THE MOMENT OF USE, by the
 *       {@link Allegiance} port. Nothing is stored against a party (Ben: "The party simply dictates who shares which
 *       pylons"), so a leave, a kick or a disband removes nothing.</li>
 *   <li><b>A USE IS HELD, THEN SPENT OR RELEASED</b> ({@link #reserve}, {@link #confirm}, {@link #release}): held at the
 *       end of a channel, before he is sent; spent once he has arrived; given back if sending him fails. A held use is
 *       not available to anyone else, so with one use left and two travellers the second is refused and keeps nothing
 *       spent (W3).</li>
 *   <li>A waypoint with no uses left, or at or past its closing tick, is GONE. Every change tells the one listener. In
 *       memory only: a restart forgets them all.</li>
 * </ul>
 *
 * <p><b>Threads.</b> Every method is {@code synchronized}; the paper side calls it from the main thread.
 */
public final class WaypointBook {

    /** Ben: "20 Minutes". */
    public static final long LIFE_TICKS = 24000;

    /**
     * R7 (the seat's Eye brief, 2026-12-21). Ben: "20 minutes until the first person enters then it becomes 2 minutes". At
     * a Rift's first arrival its closing tick becomes that tick + this.
     */
    public static final long RIFT_AFTER_START_TICKS = 2400;

    /** Ben: "uses 6 max", and for the Rift "At most 6 per fight". */
    public static final int USES = 6;

    /** The old game's "expires in 5 minutes": this many ticks before the closing tick. */
    public static final long WARN_FIRST_TICKS = 6000;

    /** The old game's "expires in 1 minute". */
    public static final long WARN_LAST_TICKS = 1200;

    public enum Kind { PYLON, RIFT }

    /**
     * A place in a world: the world's name as the server knows it, blocks, and the FIXED FACING of the marker that stands
     * there (degrees, the server's yaw convention). Ben, 2026-12-03: the frame does not turn with the viewer ("that's not
     * how ravenguards works"). The yaw is set ONCE, at the placing (a pylon: the placer's yaw, exact) or at the arrival (the
     * Rift: the arrival's), and carried by the book through every change; nothing reads it again from a player.
     */
    public record Place(String world, double x, double y, double z, float yaw) {

        /** A place given no facing: yaw 0, facing south. */
        public Place(String world, double x, double y, double z) {
            this(world, x, y, z, 0f);
        }
    }

    /**
     * One waypoint, immutable; the book replaces it on every change.
     *
     * @param place      where it sends a traveller: a pylon's always; a Rift's once its instance has started
     * @param usesLeft   uses not yet SPENT (held ones included)
     * @param held       uses held by travellers being sent right now
     * @param withDragon a Rift's fight is started with its dragon (the dev command's choice); false for a pylon
     * @param instance   a Rift's fight, once its first arrival started it
     */
    public record Waypoint(long id, Kind kind, UUID owner, Optional<Place> place, long openedAt, long closesAt,
                           int usesLeft, int held, boolean withDragon, Optional<UUID> instance) {

        /** Uses nobody holds. */
        public int available() {
            return usesLeft - held;
        }

        public long ticksLeft(long now) {
            return Math.max(0, closesAt - now);
        }

        Waypoint withUses(int uses, int heldNow) {
            return new Waypoint(id, kind, owner, place, openedAt, closesAt, uses, heldNow, withDragon, instance);
        }

        Waypoint closingAt(long tick) {
            return new Waypoint(id, kind, owner, place, openedAt, tick, usesLeft, held, withDragon, instance);
        }
    }

    /** What changed, for the listener. Every {@code GONE_*} removes the waypoint. */
    public enum Event {
        PLACED, RIFT_OPENED, RIFT_STARTED, SPENT, STAGED, WARN_FIRST, WARN_LAST,
        GONE_REPLACED, GONE_REMOVED, GONE_USED_UP, GONE_EXPIRED, GONE_INSTANCE_ENDED;

        public boolean gone() {
            return name().startsWith("GONE_");
        }
    }

    /** One change: what happened, and the waypoint as it stands after it (as it was, for a GONE). */
    public record Change(Event event, Waypoint waypoint) {}

    /** A placing: the new pylon, and the one it replaced. */
    public record Placed(Waypoint now, Optional<Waypoint> replaced) {}

    /** The answer to {@link #reserve}. */
    public sealed interface Reserve {
        /** A use is held for this traveller: {@link #confirm} it once he is sent, or {@link #release} it. */
        record Held(long waypoint, UUID traveller) implements Reserve {}

        /** Refused: the waypoint is gone. */
        Refused GONE = new Refused("gone");
        /** Refused: he is not its owner nor allied with him now. */
        Refused NOT_ALLOWED = new Refused("not-allowed");
        /** Refused: every use left is held by someone else. */
        Refused NO_USES = new Refused("no-uses");

        record Refused(String why) implements Reserve {}
    }

    private final LongSupplier now;
    private final Consumer<Change> listener;
    private final Map<Long, Waypoint> waypoints = new LinkedHashMap<>();
    private long nextId = 1;

    /**
     * @param now      the server's tick counter
     * @param listener told of every change
     */
    public WaypointBook(LongSupplier now, Consumer<Change> listener) {
        this.now = now;
        this.listener = listener;
    }

    // ------------------------------------------------------------------------------------------------ reads

    public synchronized List<Waypoint> all() {
        return List.copyOf(waypoints.values());
    }

    public synchronized Optional<Waypoint> find(long id) {
        return Optional.ofNullable(waypoints.get(id));
    }

    public synchronized Optional<Waypoint> pylonOf(UUID owner) {
        return waypoints.values().stream().filter(w -> w.kind() == Kind.PYLON && w.owner().equals(owner)).findFirst();
    }

    public synchronized Optional<Waypoint> rift() {
        return waypoints.values().stream().filter(w -> w.kind() == Kind.RIFT).findFirst();
    }

    /** Its owner, or allied with its owner by {@code allegiance} now. */
    public static boolean mayUse(Waypoint w, UUID user, Allegiance allegiance) {
        return w.owner().equals(user) || allegiance.allied(w.owner(), user);
    }

    /** Every waypoint {@code user} may use now: the Rift first, then pylons in the order placed. */
    public synchronized List<Waypoint> usableBy(UUID user, Allegiance allegiance) {
        List<Waypoint> out = new ArrayList<>();
        for (Waypoint w : waypoints.values()) if (mayUse(w, user, allegiance)) out.add(w);
        out.sort(Comparator.comparing((Waypoint w) -> w.kind() == Kind.RIFT ? 0 : 1).thenComparingLong(Waypoint::id));
        return out;
    }

    // ------------------------------------------------------------------------------------------------ pylons

    /** W2: his pylon at {@code place}, replacing the one he had. */
    public synchronized Placed placePylon(UUID owner, Place place) {
        Optional<Waypoint> old = pylonOf(owner);
        old.ifPresent(o -> gone(o, Event.GONE_REPLACED));
        long t = now.getAsLong();
        Waypoint w = new Waypoint(nextId++, Kind.PYLON, owner, Optional.of(place), t, t + LIFE_TICKS, USES, 0, false,
                Optional.empty());
        waypoints.put(w.id(), w);
        listener.accept(new Change(Event.PLACED, w));
        return new Placed(w, old);
    }

    /** His pylon removed; false when he has none. */
    public synchronized boolean removePylon(UUID owner) {
        Optional<Waypoint> w = pylonOf(owner);
        w.ifPresent(x -> gone(x, Event.GONE_REMOVED));
        return w.isPresent();
    }

    // ------------------------------------------------------------------------------------------------ the Rift

    /** The ruling's dev command: a Rift for {@code owner}, no instance, no place; empty when one exists already. */
    public synchronized Optional<Waypoint> openRift(UUID owner, boolean withDragon) {
        if (rift().isPresent()) return Optional.empty();
        long t = now.getAsLong();
        Waypoint w = new Waypoint(nextId++, Kind.RIFT, owner, Optional.empty(), t, t + LIFE_TICKS, USES, 0, withDragon,
                Optional.empty());
        waypoints.put(w.id(), w);
        listener.accept(new Change(Event.RIFT_OPENED, w));
        return Optional.of(w);
    }

    public synchronized boolean removeRift() {
        Optional<Waypoint> w = rift();
        w.ifPresent(x -> gone(x, Event.GONE_REMOVED));
        return w.isPresent();
    }

    /**
     * The first arrival started {@code instance}, whose way in is {@code place}. Bound once; false otherwise.
     *
     * <p>R7 (the seat's Eye brief, 2026-12-21): its closing tick becomes NOW + {@link #RIFT_AFTER_START_TICKS}, for
     * every Rift, the dev command's included. The clock fires a warning only on its exact tick ({@link #tick}), so the
     * move has two effects (amendment 2, P2-6; no behaviour changed):
     * <ul>
     *   <li>An EARLY first arrival (more than 5 minutes left) moves the closing tick earlier, past the 5-minute
     *       warning's tick: that warning is SKIPPED, never sent. The 1-minute warning falls on its new tick.</li>
     *   <li>A first arrival with UNDER A MINUTE left moves the closing tick LATER, so the 1-minute warning, already fired,
     *       fires A SECOND TIME at its new tick ({@code WaypointBookTest}). The service tells players a PYLON's warnings
     *       only, so for a Rift the second one is a trace line only.</li>
     * </ul>
     */
    public synchronized boolean riftStarted(UUID instance, Place place) {
        Optional<Waypoint> r = rift();
        if (r.isEmpty() || r.get().instance().isPresent()) return false;
        Waypoint w = r.get();
        long closes = now.getAsLong() + RIFT_AFTER_START_TICKS;
        Waypoint bound = new Waypoint(w.id(), w.kind(), w.owner(), Optional.of(place), w.openedAt(), closes,
                w.usesLeft(), w.held(), w.withDragon(), Optional.of(instance));
        waypoints.put(w.id(), bound);
        listener.accept(new Change(Event.RIFT_STARTED, bound));
        return true;
    }

    /** A fight ended by any of its ends: the Rift bound to it goes. No Rift is bound before its first arrival. */
    public synchronized void instanceEnded(UUID instance) {
        rift().filter(r -> r.instance().equals(Optional.of(instance))).ifPresent(r -> gone(r, Event.GONE_INSTANCE_ENDED));
    }

    // ------------------------------------------------------------------------------------------------ uses

    /** W3's end: allowed is asked AGAIN, then one use is held for him, or he is refused and holds nothing. */
    public synchronized Reserve reserve(long id, UUID traveller, Allegiance allegiance) {
        Waypoint w = waypoints.get(id);
        if (w == null) return Reserve.GONE;
        if (!mayUse(w, traveller, allegiance)) return Reserve.NOT_ALLOWED;
        if (w.available() <= 0) return Reserve.NO_USES;
        waypoints.put(id, w.withUses(w.usesLeft(), w.held() + 1));
        return new Reserve.Held(id, traveller);
    }

    /** He was sent: the held use is spent; the last one takes the waypoint. Nothing, if it went meanwhile. */
    public synchronized void confirm(Reserve.Held held) {
        Waypoint w = waypoints.get(held.waypoint());
        if (w == null) return;
        Waypoint spent = w.withUses(w.usesLeft() - 1, Math.max(0, w.held() - 1));
        waypoints.put(w.id(), spent);
        listener.accept(new Change(Event.SPENT, spent));
        if (spent.usesLeft() <= 0) gone(spent, Event.GONE_USED_UP);
    }

    /** Sending him failed: the held use comes back. */
    public synchronized void release(Reserve.Held held) {
        Waypoint w = waypoints.get(held.waypoint());
        if (w == null) return;
        waypoints.put(w.id(), w.withUses(w.usesLeft(), Math.max(0, w.held() - 1)));
    }

    // ------------------------------------------------------------------------------------------------ the clock

    /** Every tick: each waypoint at or past its closing tick goes; the two notices fall on their exact ticks. */
    public synchronized void tick() {
        long t = now.getAsLong();
        for (Waypoint w : List.copyOf(waypoints.values())) {
            long left = w.closesAt() - t;
            if (left <= 0) gone(w, Event.GONE_EXPIRED);
            else if (left == WARN_FIRST_TICKS) listener.accept(new Change(Event.WARN_FIRST, w));
            else if (left == WARN_LAST_TICKS) listener.accept(new Change(Event.WARN_LAST, w));
        }
    }

    // ------------------------------------------------------------------------------------------------ W7 staging

    /** Dev: its uses left set to {@code uses} (0 takes it). False when there is no such waypoint. */
    public synchronized boolean setUses(long id, int uses) {
        Waypoint w = waypoints.get(id);
        if (w == null) return false;
        Waypoint staged = w.withUses(Math.max(0, uses), Math.min(w.held(), Math.max(0, uses)));
        waypoints.put(id, staged);
        if (staged.usesLeft() <= 0) gone(staged, Event.GONE_USED_UP);
        else listener.accept(new Change(Event.STAGED, staged));
        return true;
    }

    /** Dev: it closes {@code ticks} from now. False when there is no such waypoint. */
    public synchronized boolean setTicksLeft(long id, long ticks) {
        Waypoint w = waypoints.get(id);
        if (w == null) return false;
        Waypoint staged = w.closingAt(now.getAsLong() + Math.max(0, ticks));
        waypoints.put(id, staged);
        listener.accept(new Change(Event.STAGED, staged));
        return true;
    }

    // ------------------------------------------------------------------------------------------------ internals

    private void gone(Waypoint w, Event why) {
        waypoints.remove(w.id());
        listener.accept(new Change(why, w));
    }
}
