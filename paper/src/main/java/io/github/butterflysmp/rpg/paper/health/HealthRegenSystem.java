package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.paper.adapter.OnlinePlayerTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Pays each player their passive health regeneration, on their own thread, once a second.
 *
 * <p>The mechanism Growth was missing. Max health could rise; nothing filled it, because the only
 * routes into custom HP were {@code /rpg heal} and {@code /rpg mobheal}. This is the passive one.
 *
 * <h2>Its own loop, not the reconcile loop, and that is a decision</h2>
 *
 * {@code PlayerHealthSystem}'s loop already visits every player four times a second, so folding this
 * into it would have cost nothing to write. It stays separate because that period's javadoc is
 * explicitly about how often EQUIPMENT is rescanned -- sharing it would couple regeneration speed to
 * gear-swap responsiveness, and a later tuning of either would silently retune the other.
 * {@link io.github.butterflysmp.rpg.paper.hud.StatsBarSystem} is its own poller for the same reason.
 *
 * <p>The period is 20 ticks and that number is load-bearing beyond cost: at one fire per second the
 * stat's value, the "HP/s" a stat sheet will print, and the amount paid per fire are all the SAME
 * NUMBER. There is no conversion factor for a display to drift against. {@code HealthRegen.healAmount}
 * takes the period and does the arithmetic anyway, so changing it stays correct -- it just stops
 * being free to explain.
 *
 * <h2>What is here and what is in core</h2>
 *
 * Everything except one Bukkit read. Whether to heal and how much are {@link HealthRegen}, where they
 * are pinned exactly by unit test. This class samples {@code getSaturation()} and hands the store the
 * number core computed.
 *
 * <p><b>It charges nothing, and food still gates the rate.</b> This loop was designed to add
 * exhaustion inside the saturation window, on the premise that cancelling vanilla's {@code SATIATED}
 * regen would also stop vanilla charging for it. Boot gate row 4 measured that premise on Paper
 * 26.1.2 and it is false -- saturation drained in roughly four to five seconds with our heal
 * cancelled and no charge of our own. Vanilla drains saturation regardless, so the fed/hungry two-tier
 * comes for free and a charge here would have doubled the drain. See {@code NEXT.md}.
 *
 * <h2>Lifecycle</h2>
 *
 * <b>The loop runs while he is ONLINE, and a death does not end it (corrected 2026-12-19, Ben's bug: "players don't
 * regenerate health at all").</b> Until then it ran on {@code EntityTaskTarget}, active while
 * {@code isValid() && !isDead()}, and this javadoc said it self-cancelled on the death screen and was restarted on
 * respawn. That was the mechanism of the bug: {@code RepeatingTask} stops FOR GOOD at the first step that finds its
 * target inactive, so ONE step landing on ONE tick where he was not alive, at any moment after his last join or
 * respawn, ended his regeneration until his next death or relog. The live server's log showed exactly that, and which
 * moment it was is NOT known. So it runs on {@link OnlinePlayerTaskTarget} instead, and ends only at his quit
 * ({@link #onQuit} cancels it) or if its body throws.
 *
 * <p><b>Amendment 1 (2026-12-19): only a DEAD player is unpaid, and every kind of unpaid or odd step is named.</b> The
 * server log carries seven lines since amendment 3 ({@link RegenLines}), each once per stretch:
 * <ul>
 *   <li>{@code REGEN idle} / {@code REGEN resumed}: he read dead; nothing paid, the store untouched. A death writes one
 *       pair.</li>
 *   <li>{@code REGEN untracked} / {@code REGEN tracked}: he read alive but not valid. He IS paid (the first version of
 *       this fix withheld pay here too, and a living player whose {@code valid} flag stayed false would have stopped
 *       regenerating with one log line as the only sign).</li>
 *   <li>{@code REGEN unpaid} / {@code REGEN paid} or {@code REGEN full}: he was alive and hurt and the step paid
 *       nothing (the store did not track him, or the rate gave nothing). A step at full health is not unpaid, and since
 *       amendment 3 it closes an open unpaid stretch with {@code REGEN full}; a store at zero opens none.</li>
 * </ul>
 * So a future freeze is named by exactly one of: {@code idle}, {@code untracked} (which pays, so it cannot freeze him
 * alone), {@code unpaid}, or NO line at all, which means the step itself never ran.
 *
 * <p>Two entry points call {@code start}: join and respawn. Since amendment 1 (N3) {@code start} ALWAYS cancels and
 * replaces any existing handle, running or not, because a handle can read running while its next step never comes
 * (see {@code start}). A join or a respawn therefore leaves exactly one fresh loop.
 */
public final class HealthRegenSystem {

    /**
     * How often regeneration is paid. One second: see the class javadoc for why this number and the
     * rate's unit are deliberately the same.
     *
     * <p>Also the cheapest cadence that stays smooth. Every paid window emits a {@code HealthChange},
     * which drives a {@code setHealth} write and a heart-bar render for that player -- so the cost of
     * halving this is doubling those, and the visible gain is nil, because the bar only moves a
     * perceptible amount every few HP.
     */
    static final int REGEN_PERIOD_TICKS = 20;

    private final Scheduler scheduler;
    /** Where a crashed repeating loop is reported (OnlinePlayerTaskTarget.loopFailed), and the seven REGEN lines. */
    private final java.util.logging.Logger log;
    private final CombatantStats stats;

    /**
     * The live loop per player, kept so a second start cannot stack a second regeneration on one
     * player. Not merely tidiness here, as it is for a display: two live loops would pay DOUBLE the
     * rate, silently and for the rest of the session, and the only symptom would be a number that
     * felt slightly wrong.
     */
    private final Map<UUID, TaskHandle> tasks = new ConcurrentHashMap<>();

    /** The server's tick, for the {@code REGEN} lines. */
    private final LongSupplier tick;

    public HealthRegenSystem(Scheduler scheduler, CombatantStats stats, java.util.logging.Logger log) {
        this(scheduler, stats, log, Bukkit::getCurrentTick);
    }

    /** The unit tests' constructor: their own tick, since {@code Bukkit.getCurrentTick} needs a server. */
    HealthRegenSystem(Scheduler scheduler, CombatantStats stats, java.util.logging.Logger log, LongSupplier tick) {
        this.log = log;
        this.scheduler = scheduler;
        this.stats = stats;
        this.tick = tick;
    }

    /** Players with a live regeneration handle. Bounded by the online count; the leak and doubling check. */
    int running() {
        return tasks.size();
    }

    /**
     * Each player's open stretches, kept per PLAYER rather than per loop so a respawn that replaces his loop (N3) does
     * not cut a stretch in half: the dead stretch a death opens is closed by the replacing loop's first step, and a
     * death still writes one {@code idle}/{@code resumed} pair. A join starts fresh; a quit drops it.
     */
    private final Map<UUID, Stretches> stretches = new ConcurrentHashMap<>();

    /** Three counters of consecutive steps; each is 0 when its stretch is closed. Touched only on his own thread. */
    private static final class Stretches {
        int idle;        // he read dead: unpaid by design (R3)
        int untracked;   // alive but not valid: paid, and named (N1)
        int unpaid;      // alive and hurt, and the step paid nothing (N2)
    }

    /** Start this player's regeneration on join, with fresh stretches. */
    public void onJoin(Player player) {
        stretches.put(player.getUniqueId(), new Stretches());
        start(player);
    }

    /**
     * After a death. Since amendment 1 (2026-12-19, N3) this REPLACES his loop rather than finding it running and doing
     * nothing: a handle can read running while its next step will never come, so the respawn is a door that always
     * leaves exactly one fresh loop. His stretches are kept, so the death's {@code idle} line still gets its
     * {@code resumed}.
     */
    public void onRespawn(Player player) {
        stretches.computeIfAbsent(player.getUniqueId(), k -> new Stretches());
        start(player);
    }

    /**
     * Drop the handle and the stretches on logout, so nothing leaks across sessions -- after a CLEAN quit. If the quit
     * handler threw above this call, the loop still stops itself at its next step (he is offline), but his three
     * stretch counters stay in the map until he rejoins, when {@link #onJoin} replaces them. They are NOT removed in the
     * loop's {@code onStop}: a respawn's replacement runs that {@code onStop}, and must keep the death's stretch.
     * (Amendment 3, 2026-12-19.)
     */
    public void onQuit(UUID playerId) {
        TaskHandle task = tasks.remove(playerId);
        if (task != null) task.cancel();
        stretches.remove(playerId);
    }

    /**
     * ALWAYS REPLACES (amendment 1, N3, 2026-12-19). Until then this returned early while an existing handle read
     * running. But a handle can read running while its next step never comes: {@code EntityScheduler.schedule} refuses
     * once his scheduler is retired and {@code PaperScheduler} drops the answer, and {@code healthRegen.onQuit} is the
     * last line of a long quit handler, so a throw above it leaves the old handle in the map. A rejoin then started
     * nothing. Now any existing handle, running or not, is cancelled and removed, and a new loop starts.
     *
     * <p><b>THE ORDER IS LOAD-BEARING.</b> The old loop's {@code onStop} is {@code tasks.remove(id)}, by id. So the old
     * handle is removed and cancelled FIRST, which runs that {@code onStop} while the map holds nothing for him, and
     * only then is the new handle put. A cancelled loop never runs {@code onStop} again ({@code RepeatingTask}'s
     * {@code stopped} guard), so no later step of it can remove the new handle.
     */
    private void start(Player player) {
        UUID id = player.getUniqueId();
        TaskHandle old = tasks.remove(id);
        if (old != null) old.cancel();
        Stretches stretch = stretches.computeIfAbsent(id, k -> new Stretches());

        OnlinePlayerTaskTarget target = new OnlinePlayerTaskTarget(player, scheduler, log);
        TaskHandle task = RepeatingTask.start(target, REGEN_PERIOD_TICKS, "health-regen", () -> {
            // R3, narrowed by amendment 1's N1 (2026-12-19): ONLY A DEAD PLAYER IS UNPAID. Pay nothing, read and write
            // nothing in the store, keep the loop. The first skipped step of a stretch says so.
            if (player.isDead()) {
                if (stretch.idle++ == 0) {
                    log.info(RegenLines.idle(player.getName(), true, player.isValid(), player.getHealth(),
                            player.getGameMode().name().toLowerCase(Locale.ROOT), player.getWorld().getName(),
                            tick.getAsLong()));
                }
                return true;
            }
            if (stretch.idle > 0) {
                log.info(RegenLines.resumed(player.getName(), stretch.idle, tick.getAsLong()));
                stretch.idle = 0;
            }

            // N1: ALIVE BUT NOT VALID IS STILL PAID. isValid() is isAlive() && valid, and a living player whose valid
            // flag stays false must still regenerate. The stretch is only named, once, and closed, once.
            if (!player.isValid()) {
                if (stretch.untracked++ == 0) {
                    log.info(RegenLines.untracked(player.getName(), player.getHealth(),
                            player.getGameMode().name().toLowerCase(Locale.ROOT), player.getWorld().getName(),
                            tick.getAsLong()));
                }
            } else if (stretch.untracked > 0) {
                log.info(RegenLines.tracked(player.getName(), stretch.untracked, tick.getAsLong()));
                stretch.untracked = 0;
            }

            // The tier gate, and the loop's only read of live player state. Vanilla owns the drain
            // that eventually flips this false; nothing here writes it.
            boolean saturated = player.getSaturation() > 0;

            // Not yet bootstrapped: skip rather than throw. current/max THROW for an untracked id, so the N2 line
            // prints zeros for them. Health registers synchronously in PlayerHealthSystem.onJoin, so this is the edge.
            if (!stats.tracks(id)) {
                if (stretch.unpaid++ == 0) {
                    log.info(RegenLines.unpaid(player.getName(), false, 0.0, 0.0, 0.0, saturated, tick.getAsLong()));
                }
                return true;
            }

            double rate = stats.healthRegenValue(id);
            double current = stats.current(id);
            double max = stats.max(id);
            // Amendment 3, N5: a store at ZERO is not "hurt and unpaid". He is dead by our store and the game's death
            // follows: PlayerHealthSystem.onChange queues the vanilla setHealth(0) on his scheduler, so one step can land
            // in that gap. Write nothing, open nothing. Pay is unchanged: healAmount already pays 0 at current <= 0.
            if (current <= 0) return true;
            double healed = HealthRegen.healAmount(rate, saturated, REGEN_PERIOD_TICKS, current, max);
            if (healed <= 0) {
                // N2: a hurt, living player paid nothing -- named once per stretch. At full health it is not unpaid.
                if (current < max) {
                    if (stretch.unpaid++ == 0) {
                        log.info(RegenLines.unpaid(player.getName(), true, rate, current, max, saturated,
                                tick.getAsLong()));
                    }
                } else if (stretch.unpaid > 0) {
                    // Amendment 3, N4 (the seat reversing its own ruling): a full-health step CLOSES an open unpaid
                    // stretch that ended by another route (a potion, a respawn's refill). Left open, the NEXT unpaid
                    // stretch for him would write nothing.
                    log.info(RegenLines.full(player.getName(), stretch.unpaid, tick.getAsLong()));
                    stretch.unpaid = 0;
                }
                return true;
            }
            if (stretch.unpaid > 0) {
                log.info(RegenLines.paid(player.getName(), stretch.unpaid, tick.getAsLong()));
                stretch.unpaid = 0;
            }

            // Through the ordinary heal seam, so the heart bar, the popup filter and every other
            // HealthChange consumer see regeneration exactly as they see any other heal. Self-dealt:
            // the player is both target and dealer, which is what a passive heal is.
            stats.heal(id, healed, id, true);
            return true; // never done: runs until the player quits (a death no longer ends it, 2026-12-19)
        }, () -> tasks.remove(id));

        // start() only SCHEDULES the first tick, so the new task cannot have stopped -- and its onStop cannot have run
        // this remove -- before we store the handle. The OLD handle was cancelled above, before this put (N3).
        tasks.put(id, task);
    }
}
