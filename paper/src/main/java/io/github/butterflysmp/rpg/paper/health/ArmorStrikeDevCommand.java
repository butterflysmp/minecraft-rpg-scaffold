package io.github.butterflysmp.rpg.paper.health;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.OptionalLong;
import java.util.logging.Logger;

/**
 * {@code /rpg strike ready <ticks>} (the seat's brief: "staging the clock by a dev command is allowed, as W7 was for
 * pylons"): FOR STAGING, dev only. Op-only ({@link Permissions#DEV}) and refused off a dev server, as
 * {@code /rpg waypoint} is. Sets the CALLER's strike clock so the strike live at his last reconcile pass is ready in
 * {@code ticks}; it then fires on the first pass at or after that tick that finds a first target. The reply is also
 * logged, so a gate reads it by its named fields:
 * {@code STRIKEDEV ready n=<ticks> tier=<pieces> last=<tick> tick=<now>}, or {@code STRIKEDEV ready none tick=<now>} when
 * no strike is live (no clock to stage).
 */
public final class ArmorStrikeDevCommand {

    private ArmorStrikeDevCommand() {}

    public static LiteralCommandNode<CommandSourceStack> build(ArmorStrikeDriver driver, Logger log, boolean devServer) {
        return Commands.literal("strike")
                .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                .then(Commands.literal("ready").then(Commands.argument("ticks", IntegerArgumentType.integer(0, 6000))
                        .executes(ctx -> {
                            var sender = ctx.getSource().getSender();
                            if (!devServer) {
                                sender.sendMessage(Component.text("/rpg strike is dev-server only.", NamedTextColor.RED));
                                return 0;
                            }
                            if (!(ctx.getSource().getExecutor() instanceof Player p)) {
                                sender.sendMessage(Component.text("Run it as a player.", NamedTextColor.RED));
                                return 0;
                            }
                            int n = IntegerArgumentType.getInteger(ctx, "ticks");
                            OptionalLong last = driver.stage(p.getUniqueId(), n);
                            String line = last.isEmpty()
                                    ? "STRIKEDEV ready none tick=" + Bukkit.getCurrentTick()
                                    : "STRIKEDEV ready n=" + n + " tier=" + driver.tierOf(p.getUniqueId()).orElse(0)
                                    + " last=" + last.getAsLong() + " tick=" + Bukkit.getCurrentTick();
                            log.info(line);
                            sender.sendMessage(Component.text(line, NamedTextColor.GRAY));
                            return last.isPresent() ? 1 : 0;
                        })))
                .build();
    }
}
