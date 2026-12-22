package io.github.butterflysmp.rpg.paper.waypoint;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.waypoint.ChannelBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Reserve;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.fight.FightWorlds;
import io.github.butterflysmp.rpg.paper.party.PartyService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * PYLONS AND THE RIFT, ON THE SERVER (the seat's brief "RIFTS AND PYLONS", W2, W3, W5 to W7, 2026-12-03, and its ruling
 * (b)). It owns the one {@link WaypointBook} and the one {@link ChannelBook}, ticks both every tick, and answers each
 * book change: the marker ({@link WaypointMarkers}, derived, never state), the notices to those allied with the owner,
 * and one trace line. Nothing about a waypoint is kept here: the book holds it all.
 *
 * <ul>
 *   <li><b>W2, placing:</b> where he stands, refused inside a fight world (the seat's ruling), any other world; his mana
 *       is set to 0 whatever it was (Ben: "All of the casters mana"; "You can place one with any amount", 0 included:
 *       OPEN FOR BEN). Travelling costs nothing.</li>
 *   <li><b>W3, the channel's end, in this order:</b> allowed is asked AGAIN and one use is HELD ({@link
 *       WaypointBook#reserve}); he is sent; the use is SPENT once he has arrived ({@link WaypointBook#confirm}), or
 *       RELEASED if sending him failed ({@link WaypointBook#release}). A pylon sends him by {@code teleportAsync} to its
 *       place, his facing kept; a Rift by the fight's own {@code enter} path ({@link RiftDoor}), so a refusal there
 *       spends nothing.</li>
 *   <li><b>Cancels from outside the book:</b> damage ({@link #onHealthChange}: every write to the store, whatever dealt
 *       it), death, a quit.</li>
 * </ul>
 *
 * <p><b>Threads.</b> Every caller is on the main thread on Paper (the global tick, the events, the commands, the menu
 * click). FOLIA DEBT: the channel step reads each player's location from the global tick.
 */
public final class WaypointService {

    /** Bound once at enable, read by the screen through {@code AdapterContext}. */
    public static final class Late {
        private volatile WaypointService to;

        public void bind(WaypointService service) {
            this.to = service;
        }

        public Optional<WaypointService> get() {
            return Optional.ofNullable(to);
        }
    }

    /**
     * THE FIGHT'S DOOR, for a Rift traveller (the seat's ruling (b)): the same path {@code /rpg fight enter} takes. Bound
     * by the fight at enable; until then a Rift's arrival is refused and spends nothing.
     */
    public interface RiftDoor {
        /** The question every call but the Eye pull's first-capable one passes (amendment 3, Q1): nothing changes for it. */
        java.util.function.BooleanSupplier ALWAYS = () -> true;

        /**
         * Sends him in by enter's own path; {@code done} is told exactly once, now or after the fight's preparation.
         * {@code mayStart} is asked on the tick a NEW arena would start (amendment 3, Q1); false refuses the start, and the
         * door then tells him nothing (the asker tells its own line).
         */
        void enter(Player player, boolean withDragon, java.util.function.BooleanSupplier mayStart, Consumer<Arrival> done);
    }

    /** What enter's path did with a Rift traveller. Enter's own lines are told to him by the door, never here. */
    public sealed interface Arrival {
        /** He is inside {@code instance}, whose way in is {@code at}. */
        record Entered(UUID instance, Location at) implements Arrival {}

        /** He was not taken in; {@code line} is enter's own refusal (for the trace). */
        record Refused(String line) implements Arrival {}
    }

    /** How long a channel line holds the action bar, ticks (the stats bar redraws every 10). */
    static final int BAR_HOLD_TICKS = 30;

    private final AdapterContext ctx;
    private final ResourcePool resources;
    private final BooleanSupplier tracing;
    private final WaypointBook book;
    private final ChannelBook channels;
    private final WaypointMarkers markers;
    private volatile RiftDoor riftDoor;

    public WaypointService(AdapterContext ctx, ResourcePool resources, BooleanSupplier tracing) {
        this.ctx = ctx;
        this.resources = resources;
        this.tracing = tracing;
        this.markers = new WaypointMarkers(ctx, this::trace);
        this.book = new WaypointBook(() -> Bukkit.getCurrentTick(), this::changed);
        this.channels = new ChannelBook(() -> Bukkit.getCurrentTick());
    }

    public WaypointBook book() {
        return book;
    }

    public ChannelBook channels() {
        return channels;
    }

    public WaypointMarkers markers() {
        return markers;
    }

    public void bindRiftDoor(RiftDoor door) {
        this.riftDoor = door;
    }

    /** Every waypoint {@code player} may use now: the Rift first, then pylons in the order placed (the screen's list). */
    public List<Waypoint> usableBy(Player player) {
        return book.usableBy(player.getUniqueId(), ctx.allegiance());
    }

    public static String ownerName(Waypoint w) {
        return PartyService.name(w.owner());
    }

    public static String name(Waypoint w) {
        return WaypointWords.name(w.kind(), ownerName(w));
    }

    // ------------------------------------------------------------------------------------------------ W2

    /** {@code /pylon place} and the screen's button. */
    public void place(Player player) {
        if (FightWorlds.isFightWorld(player.getWorld())) {
            tell(player, WaypointWords.NOT_IN_A_FIGHT_WORLD);
            return;
        }
        Location at = player.getLocation();
        UUID id = player.getUniqueId();
        double before = resources.current(id, ResourceCost.DEFAULT_RESOURCE);
        WaypointBook.Placed placed = book.placePylon(id, placeOf(at));
        resources.setCurrent(id, ResourceCost.DEFAULT_RESOURCE, 0.0);
        trace(String.format(Locale.ROOT, "PYLON placed player=%s id=%d mana_before=%.3f mana_after=%.3f replaced=%s",
                player.getName(), placed.now().id(), before, resources.current(id, ResourceCost.DEFAULT_RESOURCE),
                placed.replaced().map(w -> String.valueOf(w.id())).orElse("none")));
        tell(player, placed.replaced().isPresent() ? WaypointWords.REPLACED : WaypointWords.PLACED);
    }

    /** {@code /pylon remove} and the screen's button. */
    public void remove(Player player) {
        tell(player, book.removePylon(player.getUniqueId()) ? WaypointWords.REMOVED : WaypointWords.NO_PYLON);
    }

    // ------------------------------------------------------------------------------------------------ W3

    /** The screen's click: his channel to {@code waypointId} starts now, replacing any he had. False when refused. */
    public boolean startChannel(Player player, long waypointId) {
        if (FightWorlds.isFightWorld(player.getWorld())) {
            tell(player, WaypointWords.IN_A_FIGHT);
            return false;
        }
        Optional<Waypoint> w = book.find(waypointId);
        if (w.isEmpty()) {
            tell(player, WaypointWords.CANCELLED_GONE);
            return false;
        }
        if (!WaypointBook.mayUse(w.get(), player.getUniqueId(), ctx.allegiance())) {
            tell(player, WaypointWords.CANCELLED_NOT_ALLOWED);
            return false;
        }
        Location at = player.getLocation();
        Optional<ChannelBook.Channel> replaced = channels.start(player.getUniqueId(), waypointId, atOf(at));
        bar(player, WaypointWords.CHANNELING);
        trace(String.format(Locale.ROOT, "CHANNEL start player=%s waypoint=%d kind=%s at=%s %.3f %.3f %.3f replaced=%s"
                        + " tick=%d", player.getName(), waypointId, kindName(w.get()), at.getWorld().getName(), at.getX(),
                at.getY(), at.getZ(), replaced.map(c -> label(c.waypoint())).orElse("none"),
                Bukkit.getCurrentTick()));
        return true;
    }

    // ------------------------------------------------------------------------------------------------ his bed

    /**
     * HIS BED (Ben, 2026-12-19: "add the ability to teleport to your bed via the rifts and pylons menu"): where he would
     * respawn, or empty when he has no respawn point or it is in a fight world. A respawn anchor counts (SEAT PLACEHOLDER:
     * "your bed" is wherever he would respawn), as does a point set by {@code /spawnpoint}.
     *
     * <p>READ, the pinned jars ({@code CraftPlayer.getRespawnLocation(boolean)}): with {@code validate} false it reads only
     * the saved point (its block, no chunk loaded, nothing checked); with {@code validate} true it runs vanilla's
     * {@code findRespawnAndUseSpawnBlock(level, config, false)}: the chunk is loaded SYNCHRONOUSLY, the bed or charged
     * anchor must still stand, and the place returned is where he would stand up beside it, or nothing when it is broken
     * or blocked. The {@code false} there means no anchor charge is spent; nothing is said to him. The screen reads the
     * cheap form, and so does the click; the end of the channel reads the validating one (the brief's B6).
     *
     * @param validate load and check the bed (a synchronous chunk load): only at the channel's end
     */
    public Optional<Location> bedOf(Player player, boolean validate) {
        Location bed = player.getRespawnLocation(validate);
        if (bed == null || bed.getWorld() == null || FightWorlds.isFightWorld(bed.getWorld())) return Optional.empty();
        return Optional.of(bed);
    }

    /** The screen's read of his bed: the cheap one, no chunk loaded. */
    public Optional<Location> bedOf(Player player) {
        return bedOf(player, false);
    }

    /**
     * The screen's click on his bed: his channel to it starts now, replacing any he had. Refused inside a fight, as a
     * pylon's is, then when he has no bed. Free: no mana, no cooldown, no use (Ben: "Nothing: free, any time"). False when
     * refused.
     */
    public boolean startBedChannel(Player player) {
        if (FightWorlds.isFightWorld(player.getWorld())) {
            tell(player, WaypointWords.IN_A_FIGHT);
            return false;
        }
        if (bedOf(player).isEmpty()) {
            tell(player, WaypointWords.BED_GONE_AT_START);
            return false;
        }
        Location at = player.getLocation();
        Optional<ChannelBook.Channel> replaced = channels.start(player.getUniqueId(), ChannelBook.BED, atOf(at));
        bar(player, WaypointWords.CHANNELING);
        trace(String.format(Locale.ROOT, "CHANNEL start player=%s waypoint=bed kind=bed at=%s %.3f %.3f %.3f replaced=%s"
                        + " tick=%d", player.getName(), at.getWorld().getName(), at.getX(), at.getY(), at.getZ(),
                replaced.map(c -> label(c.waypoint())).orElse("none"), Bukkit.getCurrentTick()));
        return true;
    }

    /**
     * 300 ticks stood still, to his bed: the bed is read AGAIN, validated; gone, broken or blocked refuses him. Else he is
     * sent beside it, his facing kept, by the pylon's own send. The waypoint book is never touched: no use is held.
     */
    private void completeBed(Player p) {
        Optional<Location> bed = bedOf(p, true);
        if (bed.isEmpty()) {
            bar(p, WaypointWords.BED_GONE_AT_END);
            trace(String.format(Locale.ROOT, "CHANNEL refused player=%s waypoint=bed why=bed-gone tick=%d", p.getName(),
                    Bukkit.getCurrentTick()));
            return;
        }
        Location to = bed.get();
        trace(String.format(Locale.ROOT, "CHANNEL complete player=%s waypoint=bed kind=bed bed=%s %.3f %.3f %.3f tick=%d",
                p.getName(), to.getWorld().getName(), to.getX(), to.getY(), to.getZ(), Bukkit.getCurrentTick()));
        Location here = p.getLocation();
        Location dest = new Location(to.getWorld(), to.getX(), to.getY(), to.getZ(), here.getYaw(), here.getPitch());
        p.teleportAsync(dest).whenComplete((ok, err) -> ctx.scheduler().onEntity(p, () -> {
            if (err != null || !Boolean.TRUE.equals(ok)) {
                bar(p, WaypointWords.SEND_FAILED);
                trace(String.format(Locale.ROOT, "CHANNEL failed player=%s waypoint=bed why=%s tick=%d", p.getName(),
                        err != null ? "error" : "refused", Bukkit.getCurrentTick()));
                return;
            }
            bar(p, WaypointWords.teleportedTo(WaypointWords.BED_ARRIVAL));
            Location now = p.getLocation();
            trace(String.format(Locale.ROOT, "CHANNEL sent player=%s waypoint=bed to=%s %.3f %.3f %.3f tick=%d",
                    p.getName(), now.getWorld().getName(), now.getX(), now.getY(), now.getZ(), Bukkit.getCurrentTick()));
        }));
    }

    /** A channel's waypoint in a trace: its id, or {@code bed}. */
    static String label(long waypoint) {
        return waypoint == ChannelBook.BED ? "bed" : String.valueOf(waypoint);
    }

    /** Every tick: the book's clock, then each channel's step. */
    public void tick() {
        book.tick();
        for (UUID id : channels.channelling()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline()) {
                cancel(id, ChannelBook.Why.QUIT, null);
                continue;
            }
            Optional<ChannelBook.Channel> c = channels.of(id);
            if (c.isEmpty()) continue;
            // His bed is read at the click and at the end, never each tick (reading it may touch the world), and the book
            // is never asked about it: for a bed channel the waypoint is live and he is allowed.
            boolean bed = c.get().waypoint() == ChannelBook.BED;
            Optional<Waypoint> w = bed ? Optional.empty() : book.find(c.get().waypoint());
            boolean allowed = bed || (w.isPresent() && WaypointBook.mayUse(w.get(), id, ctx.allegiance()));
            ChannelBook.Step step = channels.step(id, atOf(p.getLocation()), bed || w.isPresent(), allowed);
            switch (step) {
                case ChannelBook.Step.Continue k -> {
                    if (k.announce()) bar(p, WaypointWords.countdown(k.secondsLeft()));
                }
                case ChannelBook.Step.Cancelled k -> cancelled(p, k.why(), k.waypoint());
                case ChannelBook.Step.Complete k -> {
                    if (k.waypoint() == ChannelBook.BED) completeBed(p);
                    else complete(p, k.waypoint());
                }
                case ChannelBook.Step.None k -> { }
            }
        }
    }

    /** Every write to the store: damage he takes ends his channel. */
    public void onHealthChange(HealthChange change) {
        if (change.kind() != HealthChange.Kind.DAMAGE || !change.targetIsPlayer() || change.amount() <= 0) return;
        if (channels.of(change.target()).isEmpty()) return;
        cancel(change.target(), ChannelBook.Why.DAMAGED, Bukkit.getPlayer(change.target()));
    }

    public void onDeath(Player player) {
        cancel(player.getUniqueId(), ChannelBook.Why.DIED, player);
    }

    public void onQuit(Player player) {
        cancel(player.getUniqueId(), ChannelBook.Why.QUIT, null);
    }

    private void cancel(UUID id, ChannelBook.Why why, Player tellTo) {
        channels.cancel(id).ifPresent(c -> {
            if (tellTo != null) cancelled(tellTo, why, c.waypoint());
            else trace(String.format(Locale.ROOT, "CHANNEL cancel player=%s waypoint=%s why=%s tick=%d",
                    PartyService.name(id), label(c.waypoint()), why, Bukkit.getCurrentTick()));
        });
    }

    private void cancelled(Player p, ChannelBook.Why why, long waypoint) {
        Msg line = WaypointWords.cancelled(why);
        if (line != null) bar(p, line);
        trace(String.format(Locale.ROOT, "CHANNEL cancel player=%s waypoint=%s why=%s tick=%d", p.getName(),
                label(waypoint), why, Bukkit.getCurrentTick()));
    }

    /** 300 ticks stood: allowed again and a use held, then he is sent; spent on arrival, released on a failure. */
    private void complete(Player p, long waypointId) {
        Reserve r = book.reserve(waypointId, p.getUniqueId(), ctx.allegiance());
        if (r instanceof Reserve.Refused refused) {
            bar(p, WaypointWords.refusedAtEnd(refused));
            trace(String.format(Locale.ROOT, "CHANNEL refused player=%s waypoint=%d why=%s tick=%d", p.getName(),
                    waypointId, refused.why(), Bukkit.getCurrentTick()));
            return;
        }
        Reserve.Held held = (Reserve.Held) r;
        Waypoint w = book.find(waypointId).orElseThrow();
        trace(String.format(Locale.ROOT, "CHANNEL complete player=%s waypoint=%d kind=%s held=1 tick=%d", p.getName(),
                waypointId, kindName(w), Bukkit.getCurrentTick()));
        if (w.kind() == Kind.RIFT) {
            completeRift(p, w, held);
            return;
        }
        Place to = w.place().orElseThrow();
        World world = Bukkit.getWorld(to.world());
        if (world == null) {
            failed(p, held, "world-gone");
            return;
        }
        Location here = p.getLocation();
        Location dest = new Location(world, to.x(), to.y(), to.z(), here.getYaw(), here.getPitch());
        String label = name(w);
        p.teleportAsync(dest).whenComplete((ok, err) -> ctx.scheduler().onEntity(p, () -> {
            if (err != null || !Boolean.TRUE.equals(ok)) {
                failed(p, held, err != null ? "error" : "refused");
                return;
            }
            book.confirm(held);
            bar(p, WaypointWords.teleportedTo(label));
            Location now = p.getLocation();
            trace(String.format(Locale.ROOT, "CHANNEL sent player=%s waypoint=%d to=%s %.3f %.3f %.3f tick=%d",
                    p.getName(), held.waypoint(), now.getWorld().getName(), now.getX(), now.getY(), now.getZ(),
                    Bukkit.getCurrentTick()));
        }));
    }

    /** The Rift: enter's own path; the use is spent only when it has taken him in. */
    private void completeRift(Player p, Waypoint w, Reserve.Held held) {
        RiftDoor door = riftDoor;
        if (door == null) {
            failed(p, held, "no-door");
            return;
        }
        String label = name(w);
        door.enter(p, w.withDragon(), RiftDoor.ALWAYS, arrival -> {
            switch (arrival) {
                case Arrival.Entered e -> {
                    bindArrival(w, e, p.getName(), "CHANNEL");
                    book.confirm(held);
                    bar(p, WaypointWords.teleportedTo(label));
                    trace(String.format(Locale.ROOT, "CHANNEL sent player=%s waypoint=%d to=%s %.3f %.3f %.3f"
                                    + " instance=%s tick=%d", p.getName(), held.waypoint(), e.at().getWorld().getName(),
                            e.at().getX(), e.at().getY(), e.at().getZ(), e.instance(), Bukkit.getCurrentTick()));
                }
                case Arrival.Refused f -> failed(p, held, "enter-refused line=\"" + f.line() + "\"");
            }
        });
    }

    /**
     * EVERY RIFT ARRIVAL'S BINDING, the channel's and the Eye's pull alike: the FIRST arrival binds the Rift to its
     * instance ({@code riftStarted}), which shrinks its window (R7, the seat's Eye brief, 2026-12-21: the closing tick
     * becomes that tick + {@link WaypointBook#RIFT_AFTER_START_TICKS}), logged always with the old and new closing tick;
     * the first-arrival listener (the Eye's R6) is then told. A later arrival into another instance is a loud mismatch.
     */
    private void bindArrival(Waypoint w, Arrival.Entered e, String player, String via) {
        Optional<Waypoint> now = book.find(w.id());
        if (now.isPresent() && now.get().instance().isEmpty()) {
            long from = now.get().closesAt();
            if (book.riftStarted(e.instance(), placeOf(e.at()))) {
                long to = book.find(w.id()).map(Waypoint::closesAt).orElse(-1L);
                logAlways("RIFT window id=" + w.id() + " from=" + from + " to=" + to + " first=" + player + " via="
                        + via + " tick=" + Bukkit.getCurrentTick());
                firstArrival.accept(w.id());
            }
        } else if (now.isPresent() && !now.get().instance().equals(Optional.of(e.instance()))) {
            ctx.log().warning(via + " rift instance mismatch waypoint=" + w.id() + " bound="
                    + now.get().instance().map(UUID::toString).orElse("none") + " entered=" + e.instance());
        }
    }

    /** Told a Rift's id at its first arrival (the Eye's R6); none until bound. */
    private volatile java.util.function.LongConsumer firstArrival = id -> { };

    public void bindFirstArrival(java.util.function.LongConsumer listener) {
        this.firstArrival = listener;
    }

    // ------------------------------------------------------------------------------------------------ the Eye (R3, R5)

    /**
     * The Eye's watch over its pull (the seat's Eye brief, amendment 2, P2-1 d and e, 2026-12-21).
     */
    public interface PullWatch {
        /**
         * Asked before EVERY door call that can become the Rift's first arrival: the pull's first, and each "next goes
         * first" after a refusal. False stops the pull and nobody else is sent; the watcher has removed the Rift, told and
         * logged.
         */
        boolean mayCallFirst();

        /** The pull ended with nobody arrived: the Rift was removed here at once, with no further line to anyone. */
        void nobodyArrived(long rift);

        /** Amendment 3, Q5: the pull found no Rift at all; it ends, as every other end of a pull does. */
        void noRift();

        /**
         * Amendment 4, R1: the pull's first arrival came in, but its Rift had been removed meanwhile, so no first arrival
         * was told; the pull ends here and nobody else is sent. {@code arrived} is who came in.
         */
        void riftGone(long rift, String arrived);

        /**
         * Amendment 3, Q1: passed with the pull's first-capable door call and asked by the fight on the tick that call
         * would START the arena. False refuses the start; the Refused arrival then reaches {@link #mayCallFirst} first.
         */
        boolean mayStart();
    }

    /**
     * R3 (the seat's Eye brief, 2026-12-21; amendment 2, P2-1 c): at the ready check's END the Rift opens for the holder
     * WITH the dragon, by the same book call the dev command makes. The caller has asked R2's questions; the book still
     * refuses a second Rift. Logged always.
     */
    public Optional<Waypoint> openEyeRift(Player holder) {
        Optional<Waypoint> r = book.openRift(holder.getUniqueId(), true);
        logAlways("RIFT open by=eye player=" + holder.getName() + " opened=" + r.isPresent() + " id="
                + r.map(w -> String.valueOf(w.id())).orElse("none") + " closes_at="
                + r.map(w -> String.valueOf(w.closesAt())).orElse("none") + " tick=" + Bukkit.getCurrentTick());
        return r;
    }

    /**
     * R5, THE PULL (Ben: "all party members that accept are pulled into the arena at the same time"): {@code group}, the
     * holder first, is sent through the fight's own door with NO channel, each spending one use as a channel's arrival
     * does (reserve, then confirm on arrival, release on a refusal).
     *
     * <p><b>TOGETHER, AND WHY THIS ORDER (READ, {@code FightFixtures.enterPath}).</b> With no arena running, the first
     * door call creates the END world and sets {@code preparing}; for the next 4 ticks every OTHER call is refused ("The
     * fight's world is being prepared"). So the first is sent alone, and every other is sent from inside the first's
     * arrival: {@code join} tells the door AFTER the arena is registered, so each later call joins it, all on that one
     * tick. Nothing about how an arena is started changed. If the first is refused, the next in line goes first.
     *
     * <p>A refused member is told the door's own line BY THE DOOR ({@code enterByRift} tells it), never again here.
     *
     * <p>Amendment 2: {@code watch} is asked before every door call that can become the first arrival (P2-1 d), and a pull
     * in which nobody arrived removes the Rift at once and tells {@code watch} (P2-1 e).
     */
    public void pull(List<Player> group, PullWatch watch) {
        Optional<Waypoint> r = book.rift();
        RiftDoor door = riftDoor;
        if (r.isEmpty() || door == null) {
            boolean removed = r.isPresent() && book.removeRift();
            logAlways("EYE pull refused why=" + (r.isEmpty() ? "no-rift" : "no-door") + " removed=" + removed + " tick="
                    + Bukkit.getCurrentTick());
            if (r.isPresent()) watch.nobodyArrived(r.get().id());
            else watch.noRift();
            return;
        }
        pullFirst(new java.util.ArrayDeque<>(group), r.get(), door, watch);
    }

    /**
     * Amendment 3, Q1: the GATE COMES FIRST, before the next is polled, so a first arrival refused because the holder was
     * lost at the start reaches the gate (which removes the Rift and tells R4's line) before "nobody arrived" can.
     */
    private void pullFirst(java.util.Deque<Player> waiting, Waypoint w, RiftDoor door, PullWatch watch) {
        if (!watch.mayCallFirst()) return;
        Player p = waiting.poll();
        if (p == null) {
            boolean removed = book.find(w.id()).isPresent() && book.removeRift();
            logAlways("EYE pull nobody-arrived rift=" + w.id() + " removed=" + removed + " tick=" + Bukkit.getCurrentTick());
            watch.nobodyArrived(w.id());
            return;
        }
        Reserve.Held held = reserveForPull(p, w);
        if (held == null) {
            pullFirst(waiting, w, door, watch);
            return;
        }
        List<Player> rest = List.copyOf(waiting);
        door.enter(p, w.withDragon(), watch::mayStart, arrival -> {
            switch (arrival) {
                case Arrival.Entered e -> {
                    // Amendment 4, R1: the Rift removed meanwhile (an op's command, or the selftest's clear, during an End
                    // world's 4 ticks): bindArrival finds no Rift and tells no first arrival, so the watch is told here,
                    // and the rest are not sent. Otherwise the same tick: the arena now runs, so each joins it.
                    boolean gone = book.find(w.id()).isEmpty();
                    arrivedByPull(p, w, held, e);
                    if (gone) watch.riftGone(w.id(), p.getName());
                    else for (Player q : rest) pullOne(q, w, door);
                }
                case Arrival.Refused f -> {
                    refusedByPull(p, held, f);
                    pullFirst(new java.util.ArrayDeque<>(rest), w, door, watch);
                }
            }
        });
    }

    private void pullOne(Player p, Waypoint w, RiftDoor door) {
        Reserve.Held held = reserveForPull(p, w);
        if (held == null) return;
        door.enter(p, w.withDragon(), RiftDoor.ALWAYS, arrival -> {
            switch (arrival) {
                case Arrival.Entered e -> arrivedByPull(p, w, held, e);
                case Arrival.Refused f -> refusedByPull(p, held, f);
            }
        });
    }

    /** A use held for him, or null (logged, and told as a channel's end is) when the Rift refuses him. */
    private Reserve.Held reserveForPull(Player p, Waypoint w) {
        if (!p.isOnline()) {
            logAlways("EYE pull refused player=" + p.getName() + " why=offline tick=" + Bukkit.getCurrentTick());
            return null;
        }
        Reserve r = book.reserve(w.id(), p.getUniqueId(), ctx.allegiance());
        if (r instanceof Reserve.Refused refused) {
            tell(p, WaypointWords.refusedAtEnd(refused));
            logAlways("EYE pull refused player=" + p.getName() + " why=" + refused.why() + " tick="
                    + Bukkit.getCurrentTick());
            return null;
        }
        return (Reserve.Held) r;
    }

    private void arrivedByPull(Player p, Waypoint w, Reserve.Held held, Arrival.Entered e) {
        bindArrival(w, e, p.getName(), "EYE");
        book.confirm(held);
        logAlways(String.format(Locale.ROOT, "EYE arrived player=%s rift=%d instance=%s tick=%d", p.getName(), w.id(),
                e.instance(), Bukkit.getCurrentTick()));
    }

    private void refusedByPull(Player p, Reserve.Held held, Arrival.Refused f) {
        book.release(held);
        logAlways("EYE refused player=" + p.getName() + " line=\"" + f.line() + "\" spent=no tick=" + Bukkit.getCurrentTick());
    }

    private void failed(Player p, Reserve.Held held, String why) {
        book.release(held);
        bar(p, WaypointWords.SEND_FAILED);
        trace(String.format(Locale.ROOT, "CHANNEL failed player=%s waypoint=%d why=%s spent=no tick=%d", p.getName(),
                held.waypoint(), why, Bukkit.getCurrentTick()));
    }

    // ------------------------------------------------------------------------------------------------ the Rift

    /**
     * The ruling's dev command ({@code /rpg fight rift [nodragon]}): a Rift for him, starting no instance and sending
     * nobody anywhere. ONE AT A TIME: refused while a Rift exists, or an arena fight is running or being prepared, or no
     * fight is loaded. Returns the reply (SEAT PLACEHOLDER wording), also logged.
     *
     * @param arenaBusy an arena fight is running or its world is being prepared
     * @param loaded    the fight file is loaded
     */
    public String openRift(Player owner, boolean withDragon, boolean arenaBusy, boolean loaded) {
        String line;
        if (!loaded) line = "No Dragon Fight is loaded (see the startup log); no Rift opened.";
        else if (arenaBusy) line = "A Dragon Fight is running or being prepared; no Rift opened.";
        else {
            Optional<Waypoint> r = book.openRift(owner.getUniqueId(), withDragon);
            line = r.map(w -> "Rift opened for " + owner.getName() + (withDragon ? ", with the dragon" : ", without the"
                    + " dragon") + ": " + WaypointBook.USES + " uses, " + WaypointBook.LIFE_TICKS / 1200 + " minutes."
                    + " The fight begins at the first arrival.")
                    .orElse("A Rift is already open; no Rift opened.");
        }
        logAlways("RIFT open player=" + owner.getName() + " dragon=" + withDragon + " reply=\"" + line + "\" tick="
                + Bukkit.getCurrentTick());
        return line;
    }

    /** {@code /rpg fight rift remove}: the Rift goes. A running fight is NOT ended by it (the ruling). */
    public String removeRift(Player by) {
        String line = book.removeRift() ? "Rift removed. A fight it began carries on." : "No Rift is open.";
        logAlways("RIFT remove player=" + by.getName() + " reply=\"" + line + "\" tick=" + Bukkit.getCurrentTick());
        return line;
    }

    /**
     * THE SELFTEST RUN'S RESTORE (GATE-pylons): no channel, pylon or Rift of his outlives a run. Waypoints are in memory,
     * so there is nothing to put back. Returns what it did, comma-joined in this order ({@code channel}, {@code pylon},
     * {@code rift}), or {@code none}.
     */
    public String clearFor(UUID player) {
        java.util.List<String> did = new java.util.ArrayList<>();
        channels.cancel(player).ifPresent(c -> {
            did.add("channel");
            trace(String.format(Locale.ROOT, "CHANNEL cancel player=%s waypoint=%s why=SELFTEST tick=%d",
                    PartyService.name(player), label(c.waypoint()), Bukkit.getCurrentTick()));
        });
        if (book.removePylon(player)) did.add("pylon");
        if (book.rift().filter(r -> r.owner().equals(player)).isPresent() && book.removeRift()) did.add("rift");
        return did.isEmpty() ? "none" : String.join(",", did);
    }

    /** A fight ended by any of its ends (the fight tells this). */
    public void instanceEnded(UUID instance) {
        book.instanceEnded(instance);
    }

    // ------------------------------------------------------------------------------------------------ W5, the markers

    /** A chunk loaded: each waypoint standing in it gets its marker back (a marker is never saved: READ-M1). */
    public void onChunkLoad(Chunk chunk) {
        String world = chunk.getWorld().getName();
        for (Waypoint w : book.all()) {
            w.place().filter(p -> p.world().equals(world) && ((int) Math.floor(p.x()) >> 4) == chunk.getX()
                    && ((int) Math.floor(p.z()) >> 4) == chunk.getZ()).ifPresent(p -> markers.ensureSoon(w));
        }
    }

    /** Enable: every tagged marker in every loaded world is an orphan (no waypoint outlives a restart). */
    public int sweepOrphans() {
        return markers.sweepAll();
    }

    // ------------------------------------------------------------------------------------------------ the book's changes

    private void changed(WaypointBook.Change c) {
        Waypoint w = c.waypoint();
        if (c.event().gone()) markers.remove(w.id());
        else if (c.event() == WaypointBook.Event.PLACED || c.event() == WaypointBook.Event.RIFT_STARTED) {
            markers.ensureSoon(w);
        }
        String owner = ownerName(w);
        switch (c.event()) {
            case PLACED -> notifyAllies(w, WaypointWords.deployed(owner));
            case WARN_FIRST -> { if (w.kind() == Kind.PYLON) notifyAllies(w, WaypointWords.expiresIn5(owner)); }
            case WARN_LAST -> { if (w.kind() == Kind.PYLON) notifyAllies(w, WaypointWords.expiresIn1(owner)); }
            case GONE_EXPIRED -> notifyAllies(w, WaypointWords.expired(w.kind(), owner));
            case GONE_USED_UP -> notifyAllies(w, WaypointWords.usedUp(w.kind(), owner));
            default -> { }
        }
        trace(traceLine(c, Bukkit.getCurrentTick(), owner));
    }

    /** Every online player allied with the owner, the owner included. */
    private void notifyAllies(Waypoint w, Msg msg) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (WaypointBook.mayUse(w, p.getUniqueId(), ctx.allegiance())) tell(p, msg);
        }
    }

    /**
     * One line per book change, by named fields: {@code WAYPOINT <event> id= kind= owner= at= uses= held= ticks_left=
     * instance= dragon= tick=}.
     */
    static String traceLine(WaypointBook.Change c, long tick, String owner) {
        Waypoint w = c.waypoint();
        String at = w.place().map(p -> String.format(Locale.ROOT, "%s %.3f %.3f %.3f", p.world(), p.x(), p.y(), p.z()))
                .orElse("none");
        return String.format(Locale.ROOT, "WAYPOINT %s id=%d kind=%s owner=%s at=%s uses=%d held=%d ticks_left=%d"
                        + " instance=%s dragon=%s tick=%d", c.event().name().toLowerCase(Locale.ROOT), w.id(), kindName(w),
                owner, at, w.usesLeft(), w.held(), w.ticksLeft(tick),
                w.instance().map(UUID::toString).orElse("none"), w.withDragon(), tick);
    }

    static String kindName(Waypoint w) {
        return w.kind().name().toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    static Place placeOf(Location at) {
        return new Place(at.getWorld().getName(), at.getX(), at.getY(), at.getZ(), at.getYaw());
    }

    static ChannelBook.At atOf(Location at) {
        return new ChannelBook.At(at.getWorld().getName(), at.getX(), at.getY(), at.getZ());
    }

    private void bar(Player p, Msg msg) {
        Component line = component(msg);
        ctx.notices().send(p, line, "waypoint", Bukkit.getCurrentTick(), BAR_HOLD_TICKS, false);   // held, and sent at once
        trace("CHANNEL bar player=" + p.getName() + " text=\"" + msg.text() + "\" tick=" + Bukkit.getCurrentTick());
    }

    public static void tell(Player p, Msg msg) {
        p.sendMessage(component(msg));
    }

    public static Component component(Msg msg) {
        NamedTextColor c = switch (msg.tone()) {
            case RED -> NamedTextColor.RED;
            case GREEN -> NamedTextColor.GREEN;
            case YELLOW -> NamedTextColor.YELLOW;
            case GOLD -> NamedTextColor.GOLD;
            case GRAY -> NamedTextColor.GRAY;
        };
        return Component.text(msg.text(), c);
    }

    void trace(String line) {
        if (tracing.getAsBoolean()) ctx.log().info(line);
    }

    /** A dev command's reply and the enable sweep: logged whether or not tracing is on. */
    void logAlways(String line) {
        ctx.log().info(line);
    }
}
