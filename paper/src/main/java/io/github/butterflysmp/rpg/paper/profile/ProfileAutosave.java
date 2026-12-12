package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * THE TIMED SAVE (the seat's S2 to S6, 2026-12-11; Ben: "Yes regular auto save is good."). One repeating task per
 * online player, on HIS entity scheduler, every {@link #PERIOD_TICKS}, the first {@link #PERIOD_TICKS} after his join,
 * ended by his quit. No global task.
 *
 * <p><b>Each run, in this order:</b> the server's save of his data and inventory ({@code Player.saveData()}, S3), then
 * our flush of his profile ({@code ProfileService.flush}, S1). So his inventory and our stores reach disk in the same
 * run, and a crash loses at most one period of either.
 *
 * <p><b>S3, READ in the pinned server ({@code paper-26.3.jar}, build 273):</b> {@code CraftPlayer.saveData()} calls
 * {@code PlayerDataStorage.save(Player)} on {@code playerList.playerIo} (offsets 0-14). That is the write
 * {@code PlayerList.save} makes for his data and inventory. {@code PlayerList.save} also writes his stats and
 * advancements, which this does not. It BLOCKS the calling thread: it serialises him ({@code saveWithoutId}), writes a
 * temp file with {@code NbtIo.writeCompressed}, and swaps it in with {@code Util.safeReplaceFile} (offsets 31-122),
 * all inline. It does not throw: an {@code Exception} is caught and logged by the server at WARN (offsets 153-164).
 * It writes nothing when spigot.yml's {@code disablePlayerDataSaving} is set (offsets 0-6).
 *
 * <p><b>S4:</b> a run that throws is logged once, at WARNING, with the player and the cause, and the timer carries on.
 * A failed DISK write arrives later, on the repository's thread, and the flush logs it ({@code ProfileService.flush}).
 *
 * <p><b>S6, never during a selftest:</b> while a selftest run is in progress ({@code SelfTestService.running()}: its
 * {@code active} run is set) a run does nothing, neither save. A run holds a player's profile in a staged state
 * (his health and mana HELD, {@code HealthArrivals.hold}) and his inventory staged on the pad, and neither may reach
 * disk by a timer. The timer stays armed and writes again at the first period after the run ends.
 *
 * <p><b>S7 is STOPPED:</b> no line is written by a run (see the PR). Every profile save already writes
 * {@code HEALTH SAVE} and {@code MANA SAVE} through the live fields, and a flush is a profile save.
 *
 * <p><b>Why its own target and not {@code EntityTaskTarget}:</b> that target is active while the entity
 * {@code isValid() && !isDead()}, so a repeating task on it stops for good at the player's first death. His timer must
 * run until his quit. READ in the pinned server: {@code Entity.setRemoved} skips {@code retireScheduler} for a
 * {@code ServerPlayer} (offsets 132-136); {@code PlayerList.remove} retires it at the quit (offset 303); and
 * {@code PlayerList.respawn} builds no new {@code ServerPlayer}. So his scheduler lives from join to quit, and the
 * target here is active while he is online.
 */
public final class ProfileAutosave {

    /** The seat's number (a mechanism, not a look): one minute at 20 TPS. */
    public static final int PERIOD_TICKS = 1200;

    private final BiFunction<UUID, String, CompletableFuture<Boolean>> flush;
    private final BooleanSupplier selftestRunning;
    private final Logger log;
    private final Scheduler scheduler;
    private final Map<UUID, TaskHandle> timers = new ConcurrentHashMap<>();

    /**
     * @param flush           {@code ProfileService::flush}
     * @param selftestRunning {@code SelfTestService.running}, asked at every run
     * @param scheduler       the plugin's {@code Scheduler}; null in a unit test, which passes its own target
     */
    public ProfileAutosave(BiFunction<UUID, String, CompletableFuture<Boolean>> flush, BooleanSupplier selftestRunning,
                           Logger log, Scheduler scheduler) {
        this.flush = flush;
        this.selftestRunning = selftestRunning;
        this.log = log;
        this.scheduler = scheduler;
    }

    /** The unit tests' constructor: no scheduler, every start passes its own target. */
    ProfileAutosave(BiFunction<UUID, String, CompletableFuture<Boolean>> flush, BooleanSupplier selftestRunning,
                    Logger log) {
        this(flush, selftestRunning, log, null);
    }

    /** At his join: his timer on his own entity scheduler, the server's save being his {@code saveData}. */
    public void start(Player player) {
        start(player.getUniqueId(), player.getName(), new OnlinePlayer(player, scheduler, log), player::saveData);
    }

    /** The body of {@link #start(Player)}, with the target and the server's save given: what the unit tests drive. */
    void start(UUID id, String name, RepeatingTaskTarget target, Runnable serverSave) {
        stop(id);   // never two timers for one player
        TaskHandle handle = RepeatingTask.start(target, PERIOD_TICKS, "profile-autosave", () -> {
            run(id, name, serverSave);
            return true;   // until his quit cancels it
        }, () -> { });
        timers.put(id, handle);
    }

    /** At his quit: his timer ends. Safe for a player with none. */
    public void stop(UUID id) {
        TaskHandle handle = timers.remove(id);
        if (handle != null) handle.cancel();
    }

    /** Players with a running timer. Bounded by the online count; the leak check. */
    public int running() {
        return timers.size();
    }

    private void run(UUID id, String name, Runnable serverSave) {
        if (selftestRunning.getAsBoolean()) return;   // S6: a run's staged state never reaches disk by the timer
        try {
            serverSave.run();          // S3: his data and inventory, the server's write
            flush.apply(id, name);     // S1: our stores; a failed disk write is logged by the flush itself
        } catch (RuntimeException failure) {
            log.log(Level.WARNING, "The timed save of " + name + " (" + id + ") failed; it runs again in "
                    + PERIOD_TICKS + " ticks", failure);
        }
    }

    /** His entity scheduler, active while he is ONLINE (a death does not end it; see the class javadoc). */
    private record OnlinePlayer(Player player, Scheduler scheduler, Logger log) implements RepeatingTaskTarget {
        @Override public boolean isActive() {
            return player.isOnline();
        }

        @Override public void scheduleTick(int delayTicks, Runnable run) {
            scheduler.onEntityLater(player, run, delayTicks);
        }

        @Override public void loopFailed(String loopName, RuntimeException cause) {
            log.log(Level.SEVERE, "repeating loop '" + loopName + "' threw and has been STOPPED for "
                    + player.getName() + " (" + player.getUniqueId() + ")", cause);
        }
    }
}
