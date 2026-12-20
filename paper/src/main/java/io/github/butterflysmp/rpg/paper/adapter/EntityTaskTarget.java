package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Binds a real Bukkit LivingEntity to the Bukkit-free {@link RepeatingTaskTarget} seam.
 *
 * Thin on purpose: the repeating-task lifecycle lives in RepeatingTask and ImmobilizeStatus,
 * which are tested against a fake target with no server. All that is left here -- "is the
 * entity still alive?", "schedule my next tick on its thread" and "say who a failed loop
 * belonged to" -- is boot-witnessed.
 */
public final class EntityTaskTarget implements RepeatingTaskTarget {

    private final LivingEntity entity;
    private final Scheduler scheduler;
    /**
     * Where a crashed loop is reported. <b>A {@code Logger} rather than an {@code AdapterContext}</b>,
     * and the reason is construction ORDER rather than taste: {@code PlayerHealthSystem} and
     * {@code MobNameplateManager} are built at {@code RpgPlugin} lines 430-431, <b>fourteen lines
     * before the AdapterContext exists</b>, while {@code getLogger()} is available throughout
     * {@code onEnable}. Threading the context would have meant reordering the plugin bootstrap to
     * fix a logging line.
     */
    private final Logger log;
    /** The server's tick, for the {@code LOOP stopped} line. {@code Bukkit::getCurrentTick} outside a unit test. */
    private final LongSupplier tick;

    public EntityTaskTarget(LivingEntity entity, Scheduler scheduler, Logger log) {
        this(entity, scheduler, log, Bukkit::getCurrentTick);
    }

    /** The unit tests' constructor: their own tick, since {@code Bukkit.getCurrentTick} needs a server. */
    EntityTaskTarget(LivingEntity entity, Scheduler scheduler, Logger log, LongSupplier tick) {
        this.entity = entity;
        this.scheduler = scheduler;
        this.log = log;
        this.tick = tick;
    }

    @Override public boolean isActive() {
        return entity.isValid() && !entity.isDead();
    }

    @Override public void scheduleTick(int delayTicks, Runnable run) {
        scheduler.onEntityLater(entity, run, delayTicks);
    }

    /**
     * Name the loop, name who it was for, and carry the stack trace.
     *
     * <p><b>SEVERE with the throwable attached</b>, not a {@code warning(message)}: the cause is the
     * only thing that says WHERE in the body it broke, and a loop dying silently for one player
     * among forty is precisely the failure that never gets reported by a human.
     *
     * <p><b>The entity is named by type AND uuid.</b> A player's name is the useful half and a mob
     * has none worth printing, so both are written and neither is assumed -- {@code getName()} on a
     * mob returns its type, which is still the right thing to see.
     *
     * <p><b>It reads the entity but does not TOUCH it</b>, which is what makes it safe here: this
     * runs on whatever thread the failing tick ran on, and on Folia that is the entity's own
     * thread, so even the reads are on-thread by construction rather than by luck.
     */
    @Override public void loopFailed(String loopName, RuntimeException cause) {
        log.log(Level.SEVERE,
                "repeating loop '" + loopName + "' threw and has been STOPPED for "
                        + entity.getName() + " (" + entity.getUniqueId() + "). Anything the loop"
                        + " owned is released by its onStop; a later start() can replace it.",
                cause);
    }

    /**
     * R5 (Ben's regeneration bug, 2026-12-19): a loop on an ONLINE player stopped because a step found him not alive or
     * not valid. One INFO line, always (not gated on a trace): the death screen writes one per loop as expected, and a
     * line with {@code dead=false} is the moment nobody has yet found by reading. A mob, or a player no longer online
     * (his quit), writes nothing. Reads only, on the step's own thread, like {@link #loopFailed}.
     */
    @Override public void stoppedInactive(String loopName) {
        if (!(entity instanceof Player player) || !player.isOnline()) return;
        log.info(stoppedLine(loopName, player.getName(), player.isDead(), player.isValid(), player.getHealth(),
                player.getGameMode().name().toLowerCase(Locale.ROOT), player.getWorld().getName(), tick.getAsLong()));
    }

    /** The {@code LOOP stopped} line, built from plain values. Pinned word for word by test. */
    static String stoppedLine(String loopName, String player, boolean dead, boolean valid, double health, String mode,
                              String world, long tick) {
        return String.format(Locale.ROOT, "LOOP stopped name=%s player=%s dead=%b valid=%b health=%.3f mode=%s world=%s"
                + " tick=%d", loopName, player, dead, valid, health, mode, world, tick);
    }
}
