package io.github.butterflysmp.rpg.paper.friend;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.core.friend.FriendBook;
import io.github.butterflysmp.rpg.core.friend.FriendBook.Outcome;
import io.github.butterflysmp.rpg.core.friend.FriendLookup;
import io.github.butterflysmp.rpg.core.friend.FriendLookup.Known;
import io.github.butterflysmp.rpg.core.friend.FriendWords;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * {@code /friend}, ITS OWN TOP-LEVEL COMMAND (the seat's brief K2, 2026-12-21; Ben: "/Friend add,list,remove,accept,deny",
 * "/f, limit of 50"). Built as {@code /party} is: registered in {@code RpgPlugin}'s one {@code LifecycleEvents.COMMANDS}
 * handler, its node {@link Permissions#FRIEND} {@code default: true}, and {@code /f} an alias passed at that one register
 * call, not a second tree. Every decision is the book's ({@link FriendBook}); this class resolves names, asks, and says
 * what the book answered ({@link FriendWords}). Players only. Brigadier runs a command on the main thread.
 *
 * <pre>
 *   /friend                    the usage line
 *   /friend add &lt;name&gt;        ask him (tab: online players who are not your friends)
 *   /friend accept &lt;name&gt;     (tab: who has asked you)
 *   /friend deny &lt;name&gt;       (tab: who has asked you)
 *   /friend remove &lt;name&gt;     (tab: your friends)
 *   /friend list               your friends, online first, then your waiting requests
 * </pre>
 */
public final class FriendCommand {

    private FriendCommand() {}

    public static LiteralCommandNode<CommandSourceStack> build(FriendService friends) {
        SuggestionProvider<CommandSourceStack> strangers = (ctx, b) -> {
            if (ctx.getSource().getExecutor() instanceof Player me) {
                FriendBook book = friends.book();
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!p.getUniqueId().equals(me.getUniqueId()) && !book.areFriends(me.getUniqueId(), p.getUniqueId())) {
                        suggest(b, p.getName());
                    }
                }
            }
            return b.buildFuture();
        };
        SuggestionProvider<CommandSourceStack> askers = (ctx, b) -> {
            if (ctx.getSource().getExecutor() instanceof Player me) {
                friends.book().incoming(me.getUniqueId()).forEach(id -> suggest(b, friends.displayName(id)));
            }
            return b.buildFuture();
        };
        SuggestionProvider<CommandSourceStack> mine = (ctx, b) -> {
            if (ctx.getSource().getExecutor() instanceof Player me) {
                friends.book().friendsOf(me.getUniqueId()).forEach(id -> suggest(b, friends.displayName(id)));
            }
            return b.buildFuture();
        };
        return Commands.literal("friend")
                .requires(s -> s.getSender().hasPermission(Permissions.FRIEND))
                .executes(ctx -> say(ctx, FriendWords.USAGE))
                .then(Commands.literal("add").executes(ctx -> say(ctx, FriendWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(strangers)
                                .executes(ctx -> as(ctx, me -> add(friends, me, StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("accept").executes(ctx -> say(ctx, FriendWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(askers)
                                .executes(ctx -> as(ctx, me -> accept(friends, me, StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("deny").executes(ctx -> say(ctx, FriendWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(askers)
                                .executes(ctx -> as(ctx, me -> deny(friends, me, StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("remove").executes(ctx -> say(ctx, FriendWords.USAGE))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(mine)
                                .executes(ctx -> as(ctx, me -> remove(friends, me, StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("list").executes(ctx -> as(ctx, me -> list(friends, me))))
                .build();
    }

    // ------------------------------------------------------------------------------------------------ the verbs

    private static int add(FriendService friends, Player me, String name) {
        Optional<Known> found = lookup(friends, name);
        if (found.isEmpty()) return tell(me, FriendWords.noSuchPlayer(name));
        Known target = found.get();
        FriendBook.Result r = friends.apply(b -> b.add(me.getUniqueId(), target.id()));
        tell(me, FriendWords.add(r.outcome(), target.name()));
        if (r.outcome() == Outcome.REQUESTED) FriendService.tell(target.id(), FriendWords.requestArrived(me.getName()));
        // K2: his add answered the other's waiting request, so the other is told as at an accept.
        if (r.outcome() == Outcome.ACCEPTED) FriendService.tell(target.id(), FriendWords.requestAccepted(me.getName()));
        return 1;
    }

    private static int accept(FriendService friends, Player me, String name) {
        Optional<Known> found = lookup(friends, name);
        if (found.isEmpty()) return tell(me, FriendWords.accept(Outcome.NO_REQUEST, name));
        Known from = found.get();
        FriendBook.Result r = friends.apply(b -> b.accept(me.getUniqueId(), from.id()));
        tell(me, FriendWords.accept(r.outcome(), from.name()));
        if (r.outcome() == Outcome.ACCEPTED) FriendService.tell(from.id(), FriendWords.requestAccepted(me.getName()));
        return 1;
    }

    /** K5: nobody is told he was denied (SEAT PLACEHOLDER 2026-12-21). */
    private static int deny(FriendService friends, Player me, String name) {
        Optional<Known> found = lookup(friends, name);
        if (found.isEmpty()) return tell(me, FriendWords.deny(Outcome.NO_REQUEST, name));
        FriendBook.Result r = friends.apply(b -> b.deny(me.getUniqueId(), found.get().id()));
        return tell(me, FriendWords.deny(r.outcome(), found.get().name()));
    }

    /** K5: nobody is told he was removed (SEAT PLACEHOLDER 2026-12-21). */
    private static int remove(FriendService friends, Player me, String name) {
        Optional<Known> found = lookup(friends, name);
        if (found.isEmpty()) return tell(me, FriendWords.remove(Outcome.NOT_FRIENDS, name));
        FriendBook.Result r = friends.apply(b -> b.remove(me.getUniqueId(), found.get().id()));
        return tell(me, FriendWords.remove(r.outcome(), found.get().name()));
    }

    /** His friends, each online (on this server right now) or offline, then his waiting requests; read from one book. */
    private static int list(FriendService friends, Player me) {
        FriendBook book = friends.book();
        UUID id = me.getUniqueId();
        List<FriendWords.Entry> entries = book.friendsOf(id).stream()
                .map(f -> new FriendWords.Entry(friends.displayName(f), Bukkit.getPlayer(f) != null)).toList();
        for (FriendWords.Msg line : FriendWords.list(entries, names(friends, book.incoming(id)),
                names(friends, book.outgoing(id)))) {
            tell(me, line);
        }
        return 1;
    }

    // ------------------------------------------------------------------------------------------------ plumbing

    /**
     * K4: an online player by exact name; else the book's last known names; else the server's cached player who has
     * played before. Never Bukkit's by-NAME offline lookup, which "may involve a blocking web request" (its javadoc, read
     * in the pinned paper-api 26.3.build.273 sources); FriendWiringTest holds that.
     */
    private static Optional<Known> lookup(FriendService friends, String name) {
        return FriendLookup.resolve(name,
                n -> Optional.ofNullable(Bukkit.getPlayerExact(n)).map(p -> new Known(p.getUniqueId(), p.getName())),
                friends.book(),
                n -> Optional.ofNullable(Bukkit.getOfflinePlayerIfCached(n)).filter(OfflinePlayer::hasPlayedBefore)
                        .map(o -> new Known(o.getUniqueId(), o.getName() != null ? o.getName() : n)));
    }

    private static List<String> names(FriendService friends, Collection<UUID> ids) {
        return ids.stream().map(friends::displayName).toList();
    }

    private static void suggest(com.mojang.brigadier.suggestion.SuggestionsBuilder b, String name) {
        if (name.toLowerCase().startsWith(b.getRemainingLowerCase())) b.suggest(name);
    }

    private static int as(CommandContext<CommandSourceStack> ctx, Function<Player, Integer> body) {
        if (!(ctx.getSource().getExecutor() instanceof Player me)) return say(ctx, FriendWords.PLAYERS_ONLY);
        return body.apply(me);
    }

    private static int say(CommandContext<CommandSourceStack> ctx, FriendWords.Msg msg) {
        ctx.getSource().getSender().sendMessage(FriendService.component(msg));
        return 1;
    }

    private static int tell(Player p, FriendWords.Msg msg) {
        p.sendMessage(FriendService.component(msg));
        return 1;
    }
}
