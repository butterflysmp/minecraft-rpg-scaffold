package io.github.butterflysmp.rpg.paper.waypoint;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * {@code /rpg waypoint list | probe | uses <pylon|rift> <n> | ticks <pylon|rift> <n>} (the seat's W7, 2026-12-03): FOR
 * STAGING, dev only. Op-only ({@link Permissions#DEV}) and refused off a dev server, as {@code /rpg fight} is.
 * {@code pylon} is the caller's own; {@code rift} is the one Rift. Every reply is also logged, so a gate reads it by its
 * named fields.
 */
public final class WaypointDevCommand {

    private WaypointDevCommand() {}

    public static LiteralCommandNode<CommandSourceStack> build(WaypointService service, ResourcePool resources,
                                                               boolean devServer) {
        return Commands.literal("waypoint")
                .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                .then(Commands.literal("list").executes(ctx -> reply(ctx, devServer, service, p -> list(service))))
                .then(Commands.literal("probe").executes(ctx -> reply(ctx, devServer, service,
                        p -> probe(service, resources, p))))
                .then(stage("uses", service, devServer, true))
                .then(stage("ticks", service, devServer, false))
                .build();
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> stage(
            String verb, WaypointService service, boolean devServer, boolean uses) {
        var root = Commands.literal(verb);
        for (String which : new String[]{"pylon", "rift"}) {
            root.then(Commands.literal(which).then(Commands.argument("n", IntegerArgumentType.integer(0, 1_000_000))
                    .executes(ctx -> reply(ctx, devServer, service, p -> {
                        Optional<Waypoint> w = which.equals("rift") ? service.book().rift()
                                : service.book().pylonOf(p.getUniqueId());
                        if (w.isEmpty()) return "WAYPOINTDEV " + verb + " " + which + " none";
                        int n = IntegerArgumentType.getInteger(ctx, "n");
                        boolean done = uses ? service.book().setUses(w.get().id(), n)
                                : service.book().setTicksLeft(w.get().id(), n);
                        return "WAYPOINTDEV " + verb + " " + which + " id=" + w.get().id() + " n=" + n + " done=" + done
                                + " tick=" + Bukkit.getCurrentTick();
                    }))));
        }
        return root;
    }

    /** Every waypoint, one line each. */
    static String list(WaypointService service) {
        StringBuilder out = new StringBuilder("WAYPOINTS count=").append(service.book().all().size());
        long now = Bukkit.getCurrentTick();
        for (Waypoint w : service.book().all()) {
            out.append(" | id=").append(w.id()).append(" kind=").append(WaypointService.kindName(w))
                    .append(" owner=").append(WaypointService.ownerName(w))
                    .append(" uses=").append(w.usesLeft()).append(" ticks_left=").append(w.ticksLeft(now))
                    .append(" instance=").append(w.instance().map(UUID::toString).orElse("none"));
        }
        return out.toString();
    }

    /**
     * One line of named fields, read off the book, the world and the store: his pylon, its marker's frames and names in
     * its world, every tagged frame anywhere, the Rift, his channel and his mana.
     */
    static String probe(WaypointService service, ResourcePool resources, Player p) {
        long now = Bukkit.getCurrentTick();
        Optional<Waypoint> pylon = service.book().pylonOf(p.getUniqueId());
        int[] counts = pylon.flatMap(Waypoint::place).map(pl -> {
            World w = Bukkit.getWorld(pl.world());
            return w == null ? new int[]{0, 0} : service.markers().countInWorld(pylon.get().id(), w);
        }).orElse(new int[]{0, 0});
        Optional<Waypoint> rift = service.book().rift();
        int[] riftCounts = rift.flatMap(Waypoint::place).map(pl -> {
            World w = Bukkit.getWorld(pl.world());
            return w == null ? new int[]{0, 0} : service.markers().countInWorld(rift.get().id(), w);
        }).orElse(new int[]{0, 0});
        return String.format(Locale.ROOT, "WAYPOINTPROBE player=%s pylon=%s uses=%s ticks_left=%s at=%s frames=%d"
                        + " labels=%d frames_all=%d rift=%s rift_uses=%s rift_instance=%s rift_dragon=%s rift_at=%s"
                        + " rift_frames=%d rift_labels=%d channel=%s mana=%.3f tick=%d", p.getName(),
                pylon.map(w -> String.valueOf(w.id())).orElse("none"),
                pylon.map(w -> String.valueOf(w.usesLeft())).orElse("none"),
                pylon.map(w -> String.valueOf(w.ticksLeft(now))).orElse("none"),
                pylon.flatMap(Waypoint::place).map(pl -> String.format(Locale.ROOT, "%s %.3f %.3f %.3f", pl.world(),
                        pl.x(), pl.y(), pl.z())).orElse("none"),
                counts[0], counts[1], service.markers().framesEverywhere(),
                rift.map(w -> String.valueOf(w.id())).orElse("none"),
                rift.map(w -> String.valueOf(w.usesLeft())).orElse("none"),
                rift.flatMap(Waypoint::instance).map(UUID::toString).orElse("none"),
                rift.map(w -> String.valueOf(w.withDragon())).orElse("none"),
                rift.flatMap(Waypoint::place).map(pl -> String.format(Locale.ROOT, "%s %.3f %.3f %.3f", pl.world(),
                        pl.x(), pl.y(), pl.z())).orElse("none"),
                riftCounts[0], riftCounts[1],
                service.channels().of(p.getUniqueId()).map(c -> String.valueOf(c.waypoint())).orElse("none"),
                resources.current(p.getUniqueId(), ResourceCost.DEFAULT_RESOURCE), now);
    }

    private static int reply(CommandContext<CommandSourceStack> ctx, boolean devServer, WaypointService service,
                             Function<Player, String> action) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        if (!devServer) {
            player.sendMessage(Component.text("Waypoint staging runs only on a dev server (-Drpg.dev=true).",
                    NamedTextColor.RED));
            return 0;
        }
        String line = action.apply(player);
        player.sendMessage(Component.text(line, NamedTextColor.GRAY));
        service.logAlways(line);
        return 1;
    }
}
