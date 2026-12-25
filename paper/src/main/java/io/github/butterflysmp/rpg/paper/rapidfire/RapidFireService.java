package io.github.butterflysmp.rpg.paper.rapidfire;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.ability.RapidFires;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * GUNSLINGER ON A LIVE PLAYER (update 8 piece l, 2026-12-24): it starts the run the Ability Stone hands it and takes it down when
 * it runs out, he dies, he quits or the server stops. Nothing else ends it: not a weapon swap, not a change of element or of
 * world. What a run DOES is core's ({@link RapidFire}); the draws ({@code PlumeDraw}, {@code SlingshotDraw}) and the shot's
 * cooldown ({@code WeaponFire}) ask {@link RapidFires} themselves. Everything here runs on his own thread.
 */
public final class RapidFireService {

    private final RapidFires fires;
    private final Scheduler scheduler;
    private final BiConsumer<Player, String> present;
    private final Consumer<String> log;
    private final LongSupplier clock;

    public RapidFireService(AdapterContext adapters) {
        this(adapters.rapidFires(), adapters.scheduler(), (player, visual) -> {
            Location at = player.getLocation();
            new PaperCombatWorld(at.getWorld(), adapters).present(new Vec3(at.getX(), at.getY() + 1.0, at.getZ()), visual);
        }, line -> adapters.log().info(line), Bukkit::getCurrentTick);
    }

    /** The parts, for a test with no server: how a visual is shown at him, where a line goes, and the server's tick. */
    RapidFireService(RapidFires fires, Scheduler scheduler, BiConsumer<Player, String> present, Consumer<String> log,
                     LongSupplier clock) {
        this.fires = fires;
        this.scheduler = scheduler;
        this.present = present;
        this.log = log;
        this.clock = clock;
    }

    /** The stone's accepted cast: charged and on cooldown already. */
    public void start(Player player, CastSpec.RapidFire spec) {
        UUID id = player.getUniqueId();
        RapidFire.State state = fires.start(id, spec);
        log.accept(RapidFire.startLine(player.getName(), state));
        if (spec.castVisual() != null) present.accept(player, spec.castVisual());
        scheduler.onEntityLater(player, () -> {
            if (fires.endIfStarted(id, state.startTick()).isEmpty()) return;   // already ended, or a later run's
            log.accept(RapidFire.endLine(player.getName(), clock.getAsLong(), "expired"));
            if (spec.endVisual() != null) present.accept(player, spec.endVisual());
        }, spec.durationTicks());
    }

    public void onDeath(UUID player) {
        end(player, "died");
    }

    public void onQuit(UUID player) {
        end(player, "quit");
    }

    public void onDisable() {
        fires.clear();
    }

    private void end(UUID player, String why) {
        fires.end(player).ifPresent(s -> log.accept(RapidFire.endLine(player.toString(), clock.getAsLong(), why)));
    }
}
