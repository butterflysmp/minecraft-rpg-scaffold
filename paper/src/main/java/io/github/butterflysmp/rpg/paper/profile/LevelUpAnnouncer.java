package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.core.progression.LevelWords;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * A LEVEL-UP, TOLD TO THE WHOLE SERVER (Ben, 2026-12-19: "a global level up message anytime they leveled up").
 * {@link ProfileService#addLifetimeXp} reports it here, once per gain that raises the EFFECTIVE level, with the final
 * level. Three things follow, in order: the line to every online player and the console, by the server's own broadcast
 * of a {@code Component} ({@code Server.broadcast(Component)}, which sends to every holder of
 * {@code bukkit.broadcast.user}); the level-up sound to the levelling player ONLY; and one {@code LEVELUP} trace line.
 *
 * <p><b>THE THREAD.</b> {@code addLifetimeXp}'s one caller in main is {@code RpgListeners.onPlayerExpChange}, a
 * synchronous {@code PlayerExpChangeEvent} handler: the server thread, so no hop is made. A level set by
 * {@code /rpg playerxp} or the selftest's restore goes through {@code setLifetimeXp}, which never reaches this class.
 */
public final class LevelUpAnnouncer implements ProfileService.LevelUps {

    /** {@code Sound.ENTITY_PLAYER_LEVELUP}'s key, READ in the pinned api's bytecode: its ldc sits beside the putstatic. */
    public static final String SOUND = "entity.player.levelup";
    public static final float VOLUME = 1.0f;
    public static final float PITCH = 1.0f;

    /** What the announcement touches on the server; {@link #bukkit()} in play, a recorder in tests. */
    public interface Server {
        /** The levelling player's name, if he is online. */
        Optional<String> nameOf(UUID playerId);

        /** To every online player and the console. */
        void broadcast(Component line);

        /** To this one player only. */
        void playLevelUpSound(UUID playerId);
    }

    private final Server server;
    private final Consumer<String> log;
    private final LongSupplier tick;

    public LevelUpAnnouncer(Server server, Consumer<String> log, LongSupplier tick) {
        this.server = server;
        this.log = log;
        this.tick = tick;
    }

    @Override
    public void levelledUp(UUID playerId, int fromEffectiveLevel, int toEffectiveLevel) {
        // He picked up the orb that levelled him on this tick, so he is online; an id with no online player has no name
        // to announce and is not announced.
        Optional<String> name = server.nameOf(playerId);
        if (name.isEmpty()) return;
        server.broadcast(LevelChat.levelUpLine(name.get(), toEffectiveLevel));
        server.playLevelUpSound(playerId);
        log.accept(LevelWords.traceLine(name.get(), fromEffectiveLevel, toEffectiveLevel, tick.getAsLong()));
    }

    /** The server's own doors: {@code Bukkit.broadcast(Component)}, and {@code Player#playSound} to him alone. */
    public static Server bukkit() {
        return new Server() {
            @Override
            public Optional<String> nameOf(UUID playerId) {
                return Optional.ofNullable(Bukkit.getPlayer(playerId)).map(Player::getName);
            }

            @Override
            public void broadcast(Component line) {
                Bukkit.broadcast(line);
            }

            @Override
            public void playLevelUpSound(UUID playerId) {
                Player player = Bukkit.getPlayer(playerId);
                // Player#playSound, not World#playSound: he hears it, nobody else does (BrokenNotice's door).
                if (player != null) player.playSound(player.getLocation(), SOUND, VOLUME, PITCH);
            }
        };
    }
}
