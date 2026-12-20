package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.entity.Player;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * "This player, while he is ONLINE": a {@link RepeatingTaskTarget} on his own entity scheduler whose loop a death does
 * not end. Only his quit does, or the loop's own body. (Ben's regeneration bug, 2026-12-19, R1.)
 *
 * <p><b>Why not {@link EntityTaskTarget}:</b> that target is active while {@code isValid() && !isDead()}, and
 * {@code RepeatingTask} stops FOR GOOD at the first step that finds it inactive. One step landing on one tick where the
 * player is not alive, at any moment, ends the loop until something restarts it. A loop that must run for the whole
 * session (his regeneration, his timed save) runs here instead, and its body decides what to do on a tick when he is
 * dead.
 *
 * <p><b>READ in the pinned server ({@code paper-26.3.jar}):</b> {@code Entity.setRemoved} skips
 * {@code retireScheduler} for a {@code ServerPlayer} (offsets 133-136); {@code PlayerList.remove} retires it at the
 * quit (offset 303); and {@code PlayerList.respawn} builds no new {@code ServerPlayer}. So his scheduler lives from
 * join to quit. {@code CraftPlayer.isOnline()} is {@code server.getPlayer(getUniqueId()) != null} (offsets 0-19).
 *
 * <p><b>THE SAME SHAPE AS {@code ProfileAutosave}'s private {@code OnlinePlayer}, and that one is NOT moved here</b>:
 * {@code ProfileAutosaveWiringTest} pins its constructor call as text, so the brief's pre-ruled fallback applies and
 * the two copies stand side by side. The {@code loopFailed} text is the same word for word.
 */
public final class OnlinePlayerTaskTarget implements RepeatingTaskTarget {

    private final Player player;
    private final Scheduler scheduler;
    private final Logger log;

    public OnlinePlayerTaskTarget(Player player, Scheduler scheduler, Logger log) {
        this.player = player;
        this.scheduler = scheduler;
        this.log = log;
    }

    /** Active while he is online. A death, the death screen and a respawn all leave it active. */
    @Override public boolean isActive() {
        return player.isOnline();
    }

    @Override public void scheduleTick(int delayTicks, Runnable run) {
        scheduler.onEntityLater(player, run, delayTicks);
    }

    /** The same SEVERE line, with the cause, that {@code ProfileAutosave}'s target writes. */
    @Override public void loopFailed(String loopName, RuntimeException cause) {
        log.log(Level.SEVERE, "repeating loop '" + loopName + "' threw and has been STOPPED for "
                + player.getName() + " (" + player.getUniqueId() + ")", cause);
    }
}
