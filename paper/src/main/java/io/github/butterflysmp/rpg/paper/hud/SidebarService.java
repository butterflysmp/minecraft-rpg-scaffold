package io.github.butterflysmp.rpg.paper.hud;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import io.github.butterflysmp.rpg.core.hud.Sidebar;
import io.github.butterflysmp.rpg.core.hud.SidebarDiff;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreItems;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * THE SIDEBAR, SHOWN PER PLAYER BY PACKETS (the seat's S2 and S3, 2026-12-02). {@link Sidebar#lines} decides every line;
 * this class reads the inputs on his thread, sends only what changed, and keeps nothing but what he was last sent.
 *
 * <h2>WHY PACKETS, AND NOT HIS OWN BUKKIT SCOREBOARD (S2, CC'S CALL)</h2>
 * <ul>
 *   <li>READ, the pinned server jar: {@code CraftScoreboardManager.setPlayerBoard} sends a
 *       {@code ClientboundSetPlayerTeamPacket.createRemovePacket} for EVERY team of his old board. So giving him his own
 *       board takes the main scoreboard's teams off his client, among them {@code MobShooter}'s shot team (collision rule
 *       NEVER, the Phalanx shot's C4).</li>
 *   <li>READ, the 26.1.2 client jar: {@code EntitySelector.pushableBy} reads {@code Entity.getTeam()} and its collision
 *       rule. INFERRED: his client, no longer knowing the team, would push him off a shot carrier (his own movement is
 *       client-side), the defect C4 closed.</li>
 *   <li>So the sidebar is sent by PacketEvents (an objective, its display slot, its scores) while he stays on the MAIN
 *       scoreboard: every team effect is untouched, because no team packet is sent. No NMS. CLAUDE.md invariant 4 names
 *       "custom UI" as a reason to reach for packets. The alternative, his own board with every main team mirrored into
 *       it, would have to follow every later team change and was not taken.</li>
 * </ul>
 *
 * <h2>THE CLIENT'S RULES, READ (the 26.1.2 client jar)</h2>
 * <ul>
 *   <li>{@code ClientPacketListener.handleAddObjective}: a CREATE calls {@code Scoreboard.addObjective} with NO existence
 *       check, and {@code addObjective} throws {@code IllegalArgumentException} on a name it already has. A REMOVE of a
 *       name it does not have is skipped ({@code getObjective} null). So {@link #join} sends REMOVE then CREATE: safe on a
 *       fresh connection and after a plugin reload while he was online.</li>
 *   <li>Its {@code scoreboard} is a final field of the connection's listener, so it survives a respawn and a world change:
 *       nothing is re-sent for either.</li>
 *   <li>{@code Gui.displayScoreboardSidebar} shows at most 15 scores, sorted by score: line {@code i} is score
 *       {@code 15 - i} (see {@link Sidebar#MAX_LINES}).</li>
 * </ul>
 * UNVERIFIED: a server command that puts a main-board objective in the sidebar slot would replace ours on his screen
 * until his next join; nothing in this plugin does that.
 */
public final class SidebarService {

    /** The objective's name: not on the main board (nothing registers it), never shown (the title is). */
    static final String OBJECTIVE = "rpg_sidebar";

    /** The display slot's id for the sidebar (vanilla's DisplaySlot.SIDEBAR). */
    static final int SIDEBAR_SLOT = 1;

    /** S3: how often every player's lines are recomputed. SEAT PLACEHOLDER. */
    public static final long PERIOD_TICKS = 20;

    /** Line {@code i}'s score holder: a fixed name per row, never starting with '#' (the client hides those). */
    static String holder(int i) {
        return String.format(Locale.ROOT, "rpg_sb_%02d", i);
    }

    /** Line {@code i}'s score: higher is higher on the sidebar. */
    static int score(int i) {
        return Sidebar.MAX_LINES - i;
    }

    private final AdapterContext ctx;
    private final ProfileService profiles;
    private final WeaponRegistry weapons;
    private final BooleanSupplier tracing;
    private final Clock clock;
    private final Map<UUID, List<Sidebar.Line>> sent = new ConcurrentHashMap<>();
    private volatile Function<Player, Optional<List<Sidebar.Member>>> party = p -> Optional.empty();

    public SidebarService(AdapterContext ctx, ProfileService profiles, WeaponRegistry weapons, BooleanSupplier tracing,
                          Clock clock) {
        this.ctx = ctx;
        this.profiles = profiles;
        this.weapons = weapons;
        this.tracing = tracing;
        this.clock = clock;
    }

    /** P5 binds the party book's view: his members in join order, or empty. Read on HIS thread. */
    public void bindParty(Function<Player, Optional<List<Sidebar.Member>>> party) {
        this.party = party;
    }

    /** What he was last sent, in order, or empty: the selftest's reading verb, and a test's. */
    public Optional<List<Sidebar.Line>> lastSent(UUID player) {
        return Optional.ofNullable(sent.get(player));
    }

    /** At join, on his thread: the objective made (REMOVE then CREATE, above), put in the sidebar, then his lines. */
    public void join(Player player) {
        sent.remove(player.getUniqueId());
        send(player, new WrapperPlayServerScoreboardObjective(OBJECTIVE,
                WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE, Component.empty(), null));
        send(player, new WrapperPlayServerScoreboardObjective(OBJECTIVE,
                WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE, component(List.of(Sidebar.TITLE)),
                WrapperPlayServerScoreboardObjective.RenderType.INTEGER, ScoreFormat.blankScore()));
        send(player, new WrapperPlayServerDisplayScoreboard(SIDEBAR_SLOT, OBJECTIVE));
        sent.put(player.getUniqueId(), List.of());
        refresh(player);
    }

    /** At quit: nothing of his is kept (the client is gone; no packet). */
    public void quit(Player player) {
        sent.remove(player.getUniqueId());
    }

    /** Every {@link #PERIOD_TICKS}: each online player's lines, on his own thread. */
    public void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) ctx.scheduler().onEntity(p, () -> refresh(p));
    }

    /** At once (S3: a party change), on his own thread. */
    public void refreshSoon(UUID playerId) {
        Player p = Bukkit.getPlayer(playerId);
        if (p != null) ctx.scheduler().onEntity(p, () -> refresh(p));
    }

    /**
     * Recompute his lines and send each one that differs from what he was last sent; a line no longer there is reset.
     * On HIS thread. Nothing before {@link #join} (no objective), and nothing until his profile has loaded.
     */
    void refresh(Player player) {
        UUID id = player.getUniqueId();
        List<Sidebar.Line> before = sent.get(id);
        if (before == null || !player.isOnline()) return;
        var profile = profiles.profile(id);
        if (profile.isEmpty()) return;
        List<Sidebar.Line> now = Sidebar.lines(new Sidebar.Input(clock, profile.get().lifetimeXp(),
                GearScoreItems.averageOf(player, ctx.keys(), weapons, ctx.armor()), vanillaXp(player), party.apply(player)));
        List<Integer> changed = SidebarDiff.changed(before, now);
        List<Integer> removed = SidebarDiff.removed(before, now);
        if (changed.isEmpty() && removed.isEmpty()) return;
        for (int i : changed) {
            send(player, new WrapperPlayServerUpdateScore(holder(i), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                    OBJECTIVE, score(i), component(now.get(i).spans()), ScoreFormat.blankScore()));
        }
        for (int i : removed) send(player, new WrapperPlayServerResetScore(holder(i), OBJECTIVE));
        sent.put(id, now);
        if (tracing.getAsBoolean()) {
            ctx.log().info(SidebarDiff.traceLine(player.getName(), now.size(), changed, removed, Bukkit.getCurrentTick()));
        }
    }

    /**
     * "XP: his vanilla XP total" (S1), IN POINTS FROM THE TWO NUMBERS ON HIS SCREEN: {@code XpCurve.totalPoints(level,
     * bar)}, the anvil's wallet reading (READ, {@code AnvilMenu.decide}: "{@code Player.getTotalExperience()} is never the
     * input: it does not track spends and drifts from what the client displays"; GATE-tools' carried state read
     * {@code XpLevel 98} beside {@code XpTotal 6152}). CC'S CALL, 2026-12-02 (GATE-parties): the first draft read
     * {@code getTotalExperience()}, which would show him a figure his XP bar contradicts. Alternative: that field.
     */
    static int vanillaXp(Player player) {
        return io.github.butterflysmp.rpg.core.xp.XpCurve.totalPoints(player.getLevel(), player.getExp());
    }

    private static void send(Player player, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

    /** The spans as one component: each span its named colour, bold where it says, never italic. */
    static Component component(List<Sidebar.Span> spans) {
        Component out = Component.empty().decoration(TextDecoration.ITALIC, false);
        for (Sidebar.Span s : spans) {
            NamedTextColor colour = NamedTextColor.NAMES.value(s.colour().name().toLowerCase(Locale.ROOT));
            out = out.append(Component.text(s.text(), colour).decoration(TextDecoration.BOLD, s.bold()));
        }
        return out;
    }
}
