package io.github.butterflysmp.rpg.paper.waypoint;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.function.BiConsumer;

/**
 * {@code /pylon place | remove} (the seat's W6, 2026-12-03): the screen's two buttons as a command, through the SAME
 * service methods the buttons call. Everyone ({@link Permissions#PYLON}, {@code default: true}). Bare {@code /pylon}
 * says its usage.
 */
public final class PylonCommand {

    private PylonCommand() {}

    public static LiteralCommandNode<CommandSourceStack> build(WaypointService service) {
        return Commands.literal("pylon")
                .requires(source -> source.getSender().hasPermission(Permissions.PYLON))
                .executes(ctx -> as(ctx, (p, s) -> WaypointService.tell(p, WaypointWords.USAGE), service))
                .then(Commands.literal("place").executes(ctx -> as(ctx, (p, s) -> s.place(p), service)))
                .then(Commands.literal("remove").executes(ctx -> as(ctx, (p, s) -> s.remove(p), service)))
                .build();
    }

    private static int as(CommandContext<CommandSourceStack> ctx, BiConsumer<Player, WaypointService> act,
                          WaypointService service) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        act.accept(player, service);
        return 1;
    }
}
