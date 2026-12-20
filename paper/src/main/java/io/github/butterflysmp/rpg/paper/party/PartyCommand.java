package io.github.butterflysmp.rpg.paper.party;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.party.PartyBook.Outcome;
import io.github.butterflysmp.rpg.core.party.PartyWords;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * {@code /party}, ITS OWN TOP-LEVEL COMMAND (the seat's C, 2026-12-02; Ben: "Commands first, menu later"). Registered in
 * {@code RpgPlugin}'s one {@code LifecycleEvents.COMMANDS} handler, beside {@code /rpg}; its node
 * {@link Permissions#PARTY} is {@code default: true}. Every decision is the book's ({@link PartyBook}); this class only
 * resolves names, asks, and says what the book answered ({@link PartyWords}).
 *
 * <pre>
 *   /party                      the usage line
 *   /party create
 *   /party invite &lt;player&gt;     an ONLINE player (tab: online players but him)
 *   /party join &lt;leader&gt;       (tab: online players but him)
 *   /party leave
 *   /party disband
 *   /party kick &lt;player&gt;       a member by name, online or not (tab: his party's members but him)
 *   /party list                 his party's members, in order, with (leader) and (offline)
 * </pre>
 *
 * <p>Every form also answers to {@code /p}: an alias passed at the one registration point in {@code RpgPlugin}, not a
 * second tree (Ben, 2026-12-19). An invite from a player in no party makes him one: the book's one decision
 * ({@link PartyBook#invite}), asked once.
 */
public final class PartyCommand {

    private PartyCommand() {}

    public static LiteralCommandNode<CommandSourceStack> build(PartyService parties) {
        PartyBook book = parties.book();
        SuggestionProvider<CommandSourceStack> online = (ctx, b) -> {
            String me = ctx.getSource().getExecutor() instanceof Player p ? p.getName() : "";
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!p.getName().equals(me) && p.getName().toLowerCase().startsWith(b.getRemainingLowerCase())) {
                    b.suggest(p.getName());
                }
            }
            return b.buildFuture();
        };
        SuggestionProvider<CommandSourceStack> members = (ctx, b) -> {
            if (ctx.getSource().getExecutor() instanceof Player me) {
                book.partyOf(me.getUniqueId()).ifPresent(party -> party.members().stream()
                        .filter(m -> !m.equals(me.getUniqueId())).map(PartyService::name)
                        .filter(n -> n.toLowerCase().startsWith(b.getRemainingLowerCase())).forEach(b::suggest));
            }
            return b.buildFuture();
        };
        return Commands.literal("party")
                .requires(s -> s.getSender().hasPermission(Permissions.PARTY))
                .executes(ctx -> say(ctx, PartyWords.USAGE))
                .then(Commands.literal("create").executes(ctx -> as(ctx, me -> {
                    tell(me, PartyWords.create(book.create(me.getUniqueId()).outcome()));
                    return 1;
                })))
                .then(Commands.literal("invite").executes(ctx -> say(ctx, PartyWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(online)
                                .executes(ctx -> as(ctx, me -> invite(book, me, StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("join").executes(ctx -> say(ctx, PartyWords.USAGE))
                        .then(Commands.argument("leader", StringArgumentType.word()).suggests(online)
                                .executes(ctx -> as(ctx, me -> join(book, me, StringArgumentType.getString(ctx, "leader"))))))
                .then(Commands.literal("list").executes(ctx -> as(ctx, me -> list(book, me))))
                .then(Commands.literal("leave").executes(ctx -> as(ctx, me -> leave(book, me))))
                .then(Commands.literal("disband").executes(ctx -> as(ctx, me -> disband(book, me))))
                .then(Commands.literal("kick").executes(ctx -> say(ctx, PartyWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(members)
                                .executes(ctx -> as(ctx, me -> kick(book, me, StringArgumentType.getString(ctx, "player"))))))
                .build();
    }

    // ------------------------------------------------------------------------------------------------ the verbs

    private static int invite(PartyBook book, Player me, String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) return tell(me, PartyWords.playerNotFound(name));
        var r = book.invite(me.getUniqueId(), target.getUniqueId());
        for (PartyWords.Msg line : PartyWords.inviteLines(r.outcome(), target.getName())) tell(me, line);
        if (r.outcome() == Outcome.INVITED || r.outcome() == Outcome.CREATED_AND_INVITED) {
            tell(target, PartyWords.invitedTarget(me.getName()));
        }
        return 1;
    }

    /** His party as the book holds it, told to him alone; "not in a party" when he is in none. */
    private static int list(PartyBook book, Player me) {
        var members = book.partyOf(me.getUniqueId()).map(p -> p.members().stream()
                .map(m -> new PartyWords.Member(PartyService.name(m), m.equals(p.leader()), book.online(m))).toList());
        for (PartyWords.Msg line : PartyWords.list(members, PartyBook.MAX_SIZE)) tell(me, line);
        return 1;
    }

    private static int join(PartyBook book, Player me, String leaderName) {
        UUID leader = idOf(leaderName).orElse(null);
        if (leader == null) return tell(me, PartyWords.join(Outcome.NO_INVITE, leaderName));
        var r = book.join(me.getUniqueId(), leader);
        String shown = PartyService.name(leader);
        tell(me, PartyWords.join(r.outcome(), shown));
        if (r.outcome() == Outcome.JOINED) others(r, me.getUniqueId(), PartyWords.joinedOthers(me.getName()));
        return 1;
    }

    private static int leave(PartyBook book, Player me) {
        var r = book.leave(me.getUniqueId());
        tell(me, PartyWords.leave(r.outcome()));
        if (r.outcome() == Outcome.LEFT) others(r, me.getUniqueId(), PartyWords.leftOthers(me.getName()));
        return 1;
    }

    private static int disband(PartyBook book, Player me) {
        List<UUID> before = book.partyOf(me.getUniqueId()).map(PartyBook.Party::members).orElse(List.of());
        var r = book.disband(me.getUniqueId());
        if (r.outcome() == Outcome.DISBANDED) {
            for (UUID m : before) PartyService.tell(m, PartyWords.DISBANDED);   // him included, once
        } else {
            tell(me, PartyWords.disband(r.outcome()));
        }
        return 1;
    }

    private static int kick(PartyBook book, Player me, String name) {
        Optional<UUID> target = book.partyOf(me.getUniqueId()).flatMap(p -> p.members().stream()
                .filter(m -> PartyService.name(m).equalsIgnoreCase(name)).findFirst());
        // A name that is no member of his: the book answers "not the leader" first, as for any non-leader, else no such.
        var r = book.kick(me.getUniqueId(), target.orElse(new UUID(0, 0)));
        String shown = target.map(PartyService::name).orElse(name);
        tell(me, PartyWords.kick(r.outcome(), shown));
        if (r.outcome() == Outcome.KICKED) {
            PartyService.tell(target.get(), PartyWords.KICKED_TARGET);
            others(r, me.getUniqueId(), PartyWords.kickedOthers(shown));
        }
        return 1;
    }

    // ------------------------------------------------------------------------------------------------ plumbing

    /** A name to an id: an online player first, else one this server has seen (never a lookup off the server). */
    private static Optional<UUID> idOf(String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p != null) return Optional.of(p.getUniqueId());
        OfflinePlayer o = Bukkit.getOfflinePlayerIfCached(name);
        return o == null ? Optional.empty() : Optional.of(o.getUniqueId());
    }

    /** The party after the change, but the actor. */
    private static void others(PartyBook.Result r, UUID actor, PartyWords.Msg msg) {
        r.party().ifPresent(p -> p.members().stream().filter(m -> !m.equals(actor)).forEach(m -> PartyService.tell(m, msg)));
    }

    private static int as(CommandContext<CommandSourceStack> ctx, java.util.function.Function<Player, Integer> body) {
        if (!(ctx.getSource().getExecutor() instanceof Player me)) return say(ctx, PartyWords.PLAYERS_ONLY);
        return body.apply(me);
    }

    private static int say(CommandContext<CommandSourceStack> ctx, PartyWords.Msg msg) {
        ctx.getSource().getSender().sendMessage(PartyService.component(msg));
        return 1;
    }

    private static int tell(Player p, PartyWords.Msg msg) {
        p.sendMessage(PartyService.component(msg));
        return 1;
    }
}
