package io.github.butterflysmp.rpg.paper.party;

import io.github.butterflysmp.rpg.core.hud.Sidebar;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.party.PartyWords;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.hud.SidebarService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/**
 * THE PARTY BOOK'S PAPER SIDE (the seat's P-1 to P-6 and C, 2026-12-02): it owns the one {@link PartyBook}, feeds it the
 * server's tick and its quits and joins, and answers each change (P-6): the touched players' sidebars at once (S3), the
 * promotion and offline-removal notices, and one trace line. Nothing about a party is kept here: the book holds it all.
 *
 * <p><b>Notices from the listener only:</b> a promotion (by a leave or an offline removal) and an offline removal are
 * told to the party HERE, never by the command, so each is said once whatever caused it. A command's own replies and its
 * "to the others" lines are the command's ({@link PartyCommand}).
 *
 * <p>FOLIA DEBT: the sidebar view reads another member's health off the store from his reader's thread, and names off
 * {@code Bukkit}; correct on Paper today, where every caller is on the main thread.
 */
public final class PartyService {

    private final AdapterContext ctx;
    private final SidebarService sidebar;
    private final BooleanSupplier tracing;
    private final PartyBook book;

    public PartyService(AdapterContext ctx, SidebarService sidebar, BooleanSupplier tracing) {
        this.ctx = ctx;
        this.sidebar = sidebar;
        this.tracing = tracing;
        // CC'S CALL: the random is ThreadLocalRandom (a promotion is not reproducible across runs; a test stages it).
        this.book = new PartyBook(() -> Bukkit.getCurrentTick(), n -> ThreadLocalRandom.current().nextInt(n), this::changed);
    }

    public PartyBook book() {
        return book;
    }

    /** Every tick: invites expire on read; offline members are removed at exactly 6000 (P-5). */
    public void tick() {
        book.tick();
    }

    /**
     * The party glow (update 7, 2026-12-21): the book's SECOND consumer, after the sidebar's call, which is unchanged
     * ({@link #changed}); and the login and quit it needs beside the book's own changes. Until bound, nothing.
     */
    private volatile PartyGlowService glow;

    public void bindGlow(PartyGlowService glow) {
        this.glow = java.util.Objects.requireNonNull(glow);
    }

    public void joined(Player player) {
        book.rejoin(player.getUniqueId());
        PartyGlowService g = glow;
        if (g != null) g.join(player);   // after the rejoin: his CAME_BACK has already lit his party
    }

    public void quit(Player player) {
        book.quit(player.getUniqueId());
        PartyGlowService g = glow;
        if (g != null) g.quit(player.getUniqueId());   // after the quit: his WENT_OFFLINE has already ended his pairs
    }

    /** A name for a member, online or not; his id when the server has never seen him named. */
    public static String name(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) return p.getName();
        OfflinePlayer o = Bukkit.getOfflinePlayer(id);
        return o.getName() != null ? o.getName() : id.toString();
    }

    /** S1's party section for this player: his members in join order, or empty when he is in none. */
    public Optional<List<Sidebar.Member>> sidebarView(Player viewer) {
        return book.partyOf(viewer.getUniqueId()).map(p -> {
            List<Sidebar.Member> out = new ArrayList<>();
            for (UUID m : p.members()) {
                Player online = Bukkit.getPlayer(m);
                boolean on = online != null && book.online(m);
                boolean tracked = on && ctx.stats().tracks(m);
                out.add(new Sidebar.Member(name(m), m.equals(p.leader()), on,
                        tracked ? ctx.stats().current(m) : 0, tracked ? ctx.stats().max(m) : 0));
            }
            return out;
        });
    }

    /** Send a party message to one player, if online. */
    public static void tell(UUID id, PartyWords.Msg msg) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) p.sendMessage(component(msg));
    }

    public static Component component(PartyWords.Msg msg) {
        NamedTextColor c = switch (msg.tone()) {
            case RED -> NamedTextColor.RED;
            case GREEN -> NamedTextColor.GREEN;
            case YELLOW -> NamedTextColor.YELLOW;
            case GOLD -> NamedTextColor.GOLD;
        };
        return Component.text(msg.text(), c);
    }

    private void changed(PartyBook.Change c) {
        for (UUID id : c.touched()) sidebar.refreshSoon(id);
        List<UUID> after = c.after().map(PartyBook.Party::members).orElse(List.of());
        if (c.kind() == PartyBook.Kind.REMOVED_OFFLINE) {
            for (UUID m : after) tell(m, PartyWords.removedOffline(name(c.subject())));
        }
        c.promoted().ifPresent(p -> {
            for (UUID m : after) tell(m, PartyWords.promoted(name(p)));
        });
        if (tracing.getAsBoolean()) ctx.log().info(traceLine(c, Bukkit.getCurrentTick(), PartyService::name));
        PartyGlowService g = glow;
        if (g != null) g.partyChanged(c);   // the second consumer: who glows for whom, at once
    }

    /** One line per change, by named fields: {@code PARTY <kind> party= subject= leader= members=[..] promoted= tick=}. */
    static String traceLine(PartyBook.Change c, int tick, java.util.function.Function<UUID, String> name) {
        String leader = c.after().map(p -> name.apply(p.leader())).orElse("none");
        String members = c.after().map(p -> p.members().stream().map(name)
                .collect(Collectors.joining(",", "[", "]"))).orElse("[]");
        return "PARTY " + c.kind().name().toLowerCase(java.util.Locale.ROOT) + " party=" + c.partyId() + " subject="
                + name.apply(c.subject()) + " leader=" + leader + " members=" + members + " promoted="
                + c.promoted().map(name).orElse("none") + " tick=" + tick;
    }
}
