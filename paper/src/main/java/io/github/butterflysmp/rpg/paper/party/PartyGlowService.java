package io.github.butterflysmp.rpg.paper.party;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.party.PartyGlow;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.OnlinePlayerTaskTarget;
import io.github.butterflysmp.rpg.paper.packet.PartyGlowHolder;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * PARTY MEMBERS GLOW FOR THEIR TEAMMATES, GREEN, ORANGE OR RED BY HEALTH (update 7, 2026-12-21). Ben: <i>"The old repo
 * party system party members had glowing for teammates and the color of the glow changed based on how much health they
 * had. I want that"</i>. {@link PartyGlow} decides; this class sends, on the MAIN thread, and keeps per player only what
 * each viewer was last sent (keyed by id, cleared at his quit; nothing saved).
 *
 * <h2>HOW, PER VIEWER (the seat's G2 to G4; READ, see the PR)</h2>
 * <ul>
 *   <li><b>The glow</b> is the glowing bit of the teammate's shared flags byte, ADDED to the copy one viewer is sent
 *       ({@code PartyGlowListener}, on the Netty thread, from {@link PartyGlowHolder}). The server-side flag is never
 *       set. The Bukkit API has no per-viewer glow (READ, paper-api {@code Player}, {@code Entity}).</li>
 *   <li><b>The colour</b> is a CLIENT-ONLY team per teammate, sent only to that viewer (the client colours an outline
 *       by {@code Entity.getTeamColor}, READ, client {@code EntityRenderer}). It is never on the server's scoreboard.
 *       Its options change nothing else for him: name tag ALWAYS and collision ALWAYS (READ: a team with those, for a
 *       viewer not on it, collides and shows the name as no team does, but for two vanilla cases named in the PR),
 *       options ALL (vanilla's default; they concern only members of the team, and the viewer is never one), no prefix,
 *       no suffix. <b>The team's colour also colours his name</b> over his head and in the viewer's tab list (READ,
 *       client {@code PlayerTeam.applyColor}): the old game's side effect, kept because the client cannot colour one
 *       without the other.</li>
 *   <li><b>A fresh flags byte</b> is sent to the viewer, from the target's own state, when a pair begins or ends, and one
 *       tick after the viewer starts tracking the target (a teammate coming into view, respawning or changing world),
 *       because the server omits the byte from a spawn when all its flags are at their default.</li>
 * </ul>
 *
 * <h2>WHEN (G5; the seat's amendment R1, R2 and R6)</h2>
 * <ul>
 *   <li>At once: every party change ({@link #partyChanged}, the second consumer of {@code PartyService.changed}), a
 *       login and a quit (the same changes, plus {@link #join} and {@link #quit}), a respawn ({@link #respawned}) and a
 *       world change ({@link #changedWorld}).</li>
 *   <li>At once, on the next global tick: a HEARD health change that moves a member's bucket ({@link #onHealth}, a
 *       {@code HealthListener} in the store's composite). A change inside its bucket sends nothing.</li>
 *   <li>Otherwise within {@link #PERIOD_TICKS}: a colour change no listener heard (the store's {@code register} at a
 *       join or a respawn emits no change, READ {@code CombatantStats.register}) is caught by the per-player fallback
 *       reconcile, the brief's pre-ruled fallback.</li>
 * </ul>
 *
 * <p><b>A target already on a team the viewer's client knows does not glow for that viewer</b> (R4): asked of the
 * viewer's own Bukkit scoreboard ({@code Scoreboard.getEntryTeam}) at every reconcile. UNCOVERED: a player put on such a
 * team BETWEEN two reconciles keeps our team on that viewer's client until the next one.
 *
 * <p>FOLIA DEBT: {@link #reconcile} reads every member's state and sends to every viewer from one thread; correct on
 * Paper, where that thread is the main thread.
 */
public final class PartyGlowService {

    /** The fallback reconcile's period, per player. SEAT PLACEHOLDER 2026-12-21 (Ben gave no number). */
    public static final int PERIOD_TICKS = 20;

    private final AdapterContext ctx;
    private final PartyBook book;
    private final PartyGlowHolder holder;
    private final BooleanSupplier tracing;

    /**
     * Main thread: what the service DECIDED each viewer should be shown, viewer -> target -> colour, published to the
     * packet listener before the sends that carry it out (a send that failed is not undone here). Replaced whole.
     */
    private Map<UUID, Map<UUID, PartyGlow.Colour>> shown = Map.of();
    /** Main thread: each member's colour at the last reconcile, for the bucket trace line and the fallback. */
    private final Map<UUID, PartyGlow.Colour> lastColour = new ConcurrentHashMap<>();
    /** Any thread: the last colour a health change was heard at, so a change inside its bucket schedules nothing. */
    private final Map<UUID, PartyGlow.Colour> heard = new ConcurrentHashMap<>();
    /** The fallback loop per online player. */
    private final Map<UUID, TaskHandle> loops = new ConcurrentHashMap<>();

    public PartyGlowService(AdapterContext ctx, PartyBook book, PartyGlowHolder holder, BooleanSupplier tracing) {
        this.ctx = ctx;
        this.book = book;
        this.holder = holder;
        this.tracing = tracing;
    }

    // ------------------------------------------------------------------------------------------------ the hooks

    /** G5 (a): a party change, any kind. Called on the thread that made it (the main thread on Paper). */
    public void partyChanged(PartyBook.Change c) {
        reconcile(c.kind().name().toLowerCase(Locale.ROOT));
    }

    /** G5 (b): a login. His fallback loop starts; his party's glow came with the book's CAME_BACK change. */
    public void join(Player player) {
        UUID id = player.getUniqueId();
        TaskHandle old = loops.remove(id);
        if (old != null) old.cancel();
        loops.put(id, RepeatingTask.start(new OnlinePlayerTaskTarget(player, ctx.scheduler(), ctx.log()), PERIOD_TICKS,
                "party-glow", () -> {
                    if (moved(id)) reconcile("reconcile");
                    return true;
                }, () -> loops.remove(id)));
    }

    /**
     * G5 (b), G7: a quit, AFTER the book's WENT_OFFLINE change (which has already ended every pair he was in, as viewer
     * and as target, if he is a member). Everything kept about him goes.
     */
    public void quit(UUID id) {
        TaskHandle loop = loops.remove(id);
        if (loop != null) loop.cancel();
        heard.remove(id);
        lastColour.remove(id);
        if (shown.containsKey(id) || shown.values().stream().anyMatch(m -> m.containsKey(id))) reconcile("quit");
    }

    /**
     * R1: a respawn. Paper's {@code PlayerPostRespawnEvent} fires after {@code ServerLevel.addRespawnedPlayer} (READ,
     * {@code PlayerList.respawn}, offsets 558 and 858), so his new body is in the world. His heard colour is forgotten
     * (the store's register reset his health without telling the listener) and one reconcile runs.
     */
    public void respawned(Player player) {
        heard.remove(player.getUniqueId());
        reconcile("respawn");
    }

    /**
     * R1: a world change. {@code PlayerChangedWorldEvent} is made after {@code ServerLevel.addDuringTeleport} (READ,
     * {@code ServerPlayer.teleport}, offsets 542 and 647). As {@link #respawned}.
     */
    public void changedWorld(Player player) {
        heard.remove(player.getUniqueId());
        reconcile("world");
    }

    /**
     * G5 (c), R2: every health change, on whatever thread made it. The colour is RECORDED for every player first, so the
     * record never goes stale while he is in no party; only a member's bucket moving schedules a reconcile.
     */
    public void onHealth(HealthChange change) {
        if (!change.targetIsPlayer()) return;
        UUID id = change.target();
        PartyGlow.Colour now = PartyGlow.colour(change.newCurrent(), change.max());
        PartyGlow.Colour was = heard.put(id, now);
        if (PartyGlow.bucketMoved(was, now, book.partyOf(id).isPresent())) ctx.scheduler().onGlobal(() -> reconcile("health"));
    }

    /**
     * R3 (b): at plugin disable, every pair shown is stopped (the whole-team REMOVE and the plain byte), so a client that
     * stays connected across a disable and an enable is never sent a CREATE for a team it still holds. Called from
     * {@code RpgPlugin.onDisable}; PacketEvents loads BEFORE this plugin ({@code paper-plugin.yml}) and so is disabled
     * after it (INFERRED from Paper's reverse disable order; mining's shutdown sends its packets at the same point). If
     * PacketEvents is already terminated nothing is sent, and that is said in the log.
     */
    public void onDisable() {
        for (TaskHandle loop : loops.values()) loop.cancel();
        loops.clear();
        Map<UUID, Map<UUID, PartyGlow.Colour>> was = shown;
        shown = Map.of();
        holder.publish(Map.of());
        if (was.isEmpty()) return;
        if (PacketEvents.getAPI() == null || PacketEvents.getAPI().isTerminated()) {
            ctx.log().warning("PARTYGLOW disable: PacketEvents is already terminated; " + was.size()
                    + " viewer(s) keep their glow teams until they log in again");
            return;
        }
        Failures failures = new Failures();
        was.forEach((v, targets) -> {
            Player viewer = Bukkit.getPlayer(v);
            if (viewer == null) return;
            for (UUID t : targets.keySet()) stopPair(viewer, t, failures);
        });
        failures.report("disable");
    }

    /**
     * G5 (d): the viewer begins to track the target (he comes into view, respawns or changes world). Paper calls this
     * BEFORE the spawn is sent (READ, {@code ChunkMap$TrackedEntity.updatePlayer}), so the byte goes one tick later.
     */
    public void tracked(Player viewer, Player target) {
        if (!shown.getOrDefault(viewer.getUniqueId(), Map.of()).containsKey(target.getUniqueId())) return;
        ctx.scheduler().onEntityLater(viewer, () -> {
            if (!target.isOnline() || !viewer.isOnline()) return;
            if (!shown.getOrDefault(viewer.getUniqueId(), Map.of()).containsKey(target.getUniqueId())) return;
            Failures failures = new Failures();
            sendFlags(viewer, target, true, failures);
            failures.report("tracked");
        }, 1);
    }

    // ------------------------------------------------------------------------------------------------ the reconcile

    /** Has this member's colour left the one last reconciled? (The fallback's question.) */
    private boolean moved(UUID id) {
        if (book.partyOf(id).isEmpty()) return false;
        return colourOf(id) != lastColour.get(id);
    }

    private PartyGlow.Colour colourOf(UUID id) {
        // An untracked player has no maximum: GREEN, as a maximum of 0 reads (G1).
        return ctx.stats().tracks(id) ? PartyGlow.colour(ctx.stats().current(id), ctx.stats().max(id)) : PartyGlow.Colour.GREEN;
    }

    private double fractionOf(UUID id) {
        return ctx.stats().tracks(id) ? PartyGlow.fraction(ctx.stats().current(id), ctx.stats().max(id)) : 1.0;
    }

    /**
     * Recompute who sees whom and in what colour, publish the packet listener's snapshot FIRST, then send the difference:
     * a team and a lit byte for a pair that begins, a team removal and a plain byte for one that ends (G5 e), a team
     * update for a colour that moved. Main thread.
     */
    void reconcile(String why) {
        Map<UUID, Player> online = new HashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) if (book.online(p.getUniqueId())) online.put(p.getUniqueId(), p);
        Map<UUID, PartyGlow.Colour> colours = new HashMap<>();
        for (UUID id : online.keySet()) {
            if (book.partyOf(id).isEmpty()) continue;
            PartyGlow.Colour c = colourOf(id);
            colours.put(id, c);
            PartyGlow.Colour was = lastColour.put(id, c);
            if (was != null && was != c && tracing.getAsBoolean()) {
                ctx.log().info(bucketLine(PartyService.name(id), was, c, fractionOf(id), Bukkit.getCurrentTick()));
            }
        }
        // R4: is the target's name on a team of the VIEWER's own scoreboard (the main one: SidebarService never gives him
        // another)? Asked only of a pair that otherwise qualifies (sees() checks the party first).
        java.util.function.BiPredicate<UUID, UUID> onATeam = (v, t) -> onATeam(online.get(v), online.get(t));
        Map<UUID, Map<UUID, PartyGlow.Colour>> after = PartyGlow.view(online.keySet(), online::containsKey,
                book::sameParty, onATeam, colours::get);
        PartyGlow.Plan plan = PartyGlow.plan(shown, after);
        shown = after;
        Map<UUID, Set<Integer>> ids = new HashMap<>();
        after.forEach((v, targets) -> {
            Set<Integer> his = new HashSet<>();
            for (UUID t : targets.keySet()) his.add(online.get(t).getEntityId());
            ids.put(v, his);
        });
        holder.publish(ids);

        // R3 (a): every send is guarded; one that throws is counted and the rest of the reconcile goes on.
        Failures failures = new Failures();
        for (PartyGlow.Pair p : plan.stop()) {
            Player viewer = Bukkit.getPlayer(p.viewer());
            if (viewer != null) stopPair(viewer, p.target(), failures);
            boolean team = PartyGlow.blockedByTeam(p.viewer(), p.target(), online::containsKey, book::sameParty, onATeam);
            trace("stop", p, team ? "on-a-team" : why);
        }
        for (PartyGlow.Pair p : plan.start()) {
            Player viewer = online.get(p.viewer());
            Player target = online.get(p.target());
            guarded(viewer, "team create for " + target.getName(), failures, () -> send(viewer,
                    team(WrapperPlayServerTeams.TeamMode.CREATE, p.target(), p.colour(), List.of(target.getName()))));
            sendFlags(viewer, target, true, failures);
            trace("start", p, why);
        }
        for (PartyGlow.Pair p : plan.recolour()) {
            Player viewer = online.get(p.viewer());
            guarded(viewer, "team update for " + PartyService.name(p.target()), failures, () -> send(viewer,
                    team(WrapperPlayServerTeams.TeamMode.UPDATE, p.target(), p.colour(), List.of())));
        }
        failures.report(why);
    }

    /** R4: the target's name is on a team the viewer's Bukkit scoreboard holds (READ, paper-api {@code Scoreboard}). */
    private static boolean onATeam(Player viewer, Player target) {
        return viewer != null && target != null && viewer.getScoreboard().getEntryTeam(target.getName()) != null;
    }

    /** A pair that ends: the whole-team removal, then the plain byte if the target is still here. Each guarded. */
    private void stopPair(Player viewer, UUID target, Failures failures) {
        guarded(viewer, "team remove for " + PartyService.name(target), failures, () -> send(viewer, removeTeam(target)));
        Player t = Bukkit.getPlayer(target);
        if (t != null) sendFlags(viewer, t, false, failures);
    }

    /** R3 (a): one send; a throw is counted, never thrown on. */
    private static void guarded(Player viewer, String what, Failures failures, Runnable send) {
        try {
            send.run();
        } catch (RuntimeException e) {
            failures.add(viewer.getName(), what, e);
        }
    }

    /** R3 (a): the failed sends of one reconcile, logged at WARNING ONCE with the first viewer and what it was. */
    private final class Failures {
        private int count;
        private String first;
        private RuntimeException cause;

        void add(String viewer, String what, RuntimeException e) {
            if (count++ == 0) {
                first = "viewer=" + viewer + " sending=" + what;
                cause = e;
            }
        }

        void report(String why) {
            if (count == 0) return;
            ctx.log().log(java.util.logging.Level.WARNING, "PARTYGLOW " + count + " send(s) failed in one reconcile why="
                    + why + "; the first: " + first, cause);
        }
    }

    private void trace(String verb, PartyGlow.Pair p, String why) {
        if (!tracing.getAsBoolean()) return;
        ctx.log().info(pairLine(verb, PartyService.name(p.viewer()), PartyService.name(p.target()), why, p.colour(),
                Bukkit.getCurrentTick()));
    }

    // ------------------------------------------------------------------------------------------------ the packets

    /** The client-only team of one target, on one viewer's client. Never registered on any server scoreboard. */
    static String teamName(UUID target) {
        return "rpg_glow_" + target.toString().replace("-", "");
    }

    static NamedTextColor named(PartyGlow.Colour c) {
        // "switch ->" picks one value per case; the compiler checks every colour is covered.
        return switch (c) {
            case GREEN -> NamedTextColor.GREEN;
            case GOLD -> NamedTextColor.GOLD;
            case RED -> NamedTextColor.RED;
        };
    }

    private static WrapperPlayServerTeams team(WrapperPlayServerTeams.TeamMode mode, UUID target, PartyGlow.Colour colour,
                                               List<String> entries) {
        WrapperPlayServerTeams.ScoreBoardTeamInfo info = new WrapperPlayServerTeams.ScoreBoardTeamInfo(
                Component.empty(), Component.empty(), Component.empty(),
                WrapperPlayServerTeams.NameTagVisibility.ALWAYS, WrapperPlayServerTeams.CollisionRule.ALWAYS,
                named(colour), WrapperPlayServerTeams.OptionData.ALL);
        return new WrapperPlayServerTeams(teamName(target), mode, info, entries);
    }

    /** A removal of the whole team: never a REMOVE_ENTITIES, which the client throws on for an entry not on it (READ). */
    private static WrapperPlayServerTeams removeTeam(UUID target) {
        return new WrapperPlayServerTeams(teamName(target), WrapperPlayServerTeams.TeamMode.REMOVE, Optional.empty(),
                List.of());
    }

    /**
     * The target's shared flags byte as the server holds it (READ, {@code Entity.baseTick} and {@code CraftEntity}: each
     * getter below reads the same state the server's byte is set from), with our glowing bit added or not. A real
     * glow (a spectral arrow) is in {@code isGlowing()} and so stays, either way (G3).
     */
    static byte flags(Player t, boolean ours) {
        int b = 0;
        if (t.getVisualFire().toBooleanOrElse(t.getFireTicks() > 0)) b |= PartyGlow.ON_FIRE;
        if (t.isSneaking()) b |= PartyGlow.SNEAKING;
        if (t.isSprinting()) b |= PartyGlow.SPRINTING;
        if (t.isSwimming()) b |= PartyGlow.SWIMMING;
        if (t.isInvisible()) b |= PartyGlow.INVISIBLE;
        if (t.isGlowing()) b |= PartyGlow.GLOWING;
        if (t.isGliding()) b |= PartyGlow.GLIDING;
        return ours ? PartyGlow.withGlow((byte) b) : (byte) b;
    }

    private static void sendFlags(Player viewer, Player target, boolean ours, Failures failures) {
        guarded(viewer, (ours ? "lit" : "plain") + " flags for " + target.getName(), failures, () -> {
            List<EntityData<?>> data = new ArrayList<>(1);
            data.add(new EntityData<>(PartyGlow.FLAGS_INDEX, EntityDataTypes.BYTE, flags(target, ours)));
            send(viewer, new WrapperPlayServerEntityMetadata(target.getEntityId(), data));
        });
    }

    private static void send(Player viewer, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
    }

    // ------------------------------------------------------------------------------------------------ G8, the lines

    /** {@code PARTYGLOW <start|stop> viewer= target= why= colour= tick=}. */
    static String pairLine(String verb, String viewer, String target, String why, PartyGlow.Colour colour, int tick) {
        return "PARTYGLOW " + verb + " viewer=" + viewer + " target=" + target + " why=" + why + " colour="
                + colour.name().toLowerCase(Locale.ROOT) + " tick=" + tick;
    }

    /** {@code PARTYGLOW bucket target= from= to= fraction= tick=}. */
    static String bucketLine(String target, PartyGlow.Colour from, PartyGlow.Colour to, double fraction, int tick) {
        return "PARTYGLOW bucket target=" + target + " from=" + from.name().toLowerCase(Locale.ROOT) + " to="
                + to.name().toLowerCase(Locale.ROOT) + " fraction=" + String.format(Locale.ROOT, "%.4f", fraction)
                + " tick=" + tick;
    }
}
