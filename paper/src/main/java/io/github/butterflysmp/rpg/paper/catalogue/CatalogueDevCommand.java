package io.github.butterflysmp.rpg.paper.catalogue;

import com.mojang.brigadier.context.CommandContext;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.storage.PlayerDiscoveries;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/**
 * {@code /rpg catalogue list | clear | add <id>} (the seat's brief K5, 2026-12-03): STAGING a player's discoveries for a
 * gate. Op only, and on a dev server only, as {@code /rpg souls} and {@code /rpg mining} are (CC'S CALL: {@code clear}
 * wipes a player's progress). Acts on the player who runs it, as the other staging commands do.
 *
 * <p>Each reply is one line by named fields, so a gate reads it as the command's REPLY:
 * <ul>
 *   <li>{@code CATALOGUE list count=<n> ids=<a,b,...>}</li>
 *   <li>{@code CATALOGUE clear was=<n> now=0}</li>
 *   <li>{@code CATALOGUE add id=<id> new=<true|false> count=<n>}, or {@code CATALOGUE add refused id=<id> reason=not-listed}</li>
 *   <li>{@code CATALOGUE unavailable reason=<not-bound|not-loaded>} when there is nothing to act on</li>
 * </ul>
 */
public final class CatalogueDevCommand {

    private CatalogueDevCommand() {}

    public static int list(CommandContext<CommandSourceStack> ctx, AdapterContext adapters) {
        return asPlayer(ctx, adapters, (player, catalogue, held) -> {
            reply(player, listLine(held.ids()));
            return 1;
        });
    }

    public static int clear(CommandContext<CommandSourceStack> ctx, AdapterContext adapters) {
        return asPlayer(ctx, adapters, (player, catalogue, held) -> {
            catalogue.discoveries().replace(player.getUniqueId(), List.of(), ok -> { });
            reply(player, "CATALOGUE clear was=" + held.size() + " now="
                    + catalogue.discoveries().discoveries(player.getUniqueId()).map(PlayerDiscoveries::size).orElse(-1));
            return 1;
        });
    }

    public static int add(CommandContext<CommandSourceStack> ctx, AdapterContext adapters, String id) {
        return asPlayer(ctx, adapters, (player, catalogue, held) -> {
            if (!catalogue.isListed(id)) {
                reply(player, "CATALOGUE add refused id=" + id + " reason=not-listed");
                return 0;
            }
            boolean fresh = catalogue.addByDev(player.getUniqueId(), player.getName(), id);
            reply(player, "CATALOGUE add id=" + id + " new=" + fresh + " count="
                    + catalogue.discoveries().discoveries(player.getUniqueId()).map(PlayerDiscoveries::size).orElse(-1));
            return 1;
        });
    }

    /** The list reply: count and ids, sorted (the record keeps them sorted). */
    static String listLine(List<String> ids) {
        return "CATALOGUE list count=" + ids.size() + " ids=" + String.join(",", ids);
    }

    private interface Action {
        int run(Player player, Catalogue catalogue, PlayerDiscoveries held);
    }

    private static int asPlayer(CommandContext<CommandSourceStack> ctx, AdapterContext adapters, Action action) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        Optional<Catalogue> catalogue = adapters.catalogue().get();
        if (catalogue.isEmpty()) {
            reply(player, "CATALOGUE unavailable reason=not-bound");
            return 0;
        }
        Optional<PlayerDiscoveries> held = catalogue.get().discoveries().discoveries(player.getUniqueId());
        if (held.isEmpty()) {
            reply(player, "CATALOGUE unavailable reason=not-loaded");
            return 0;
        }
        return action.run(player, catalogue.get(), held.get());
    }

    private static void reply(Player player, String line) {
        player.sendMessage(Component.text(line, NamedTextColor.GRAY));
    }
}
