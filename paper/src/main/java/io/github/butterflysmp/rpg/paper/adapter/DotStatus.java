package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * A damage-over-time status that owns its own clock, holds a BURN POOL per victim, and credits its applier:
 * the store SCORCH and WITHER share.
 *
 * <h2>WHAT IS TRUE NOW: THE BURN POOL (Ben, 2026-12-20; the seat's R1 to R4)</h2>
 *
 * <p>Each victim has at most one pool in this store ({@link BurnPool}: the damage owed and the ticks left). An
 * application ADDS to it and sets the ticks left back to the window, and leaves the running clock alone (R3); each tick
 * of the clock pays {@code pool / ticks left}, the last tick paying all that is left (R2); the ticks are dealt with
 * Defense bypassed, inert, in the status's element, credited to the most recent applier, exactly as the old ticks were.
 * <b>DELETED with the pool:</b> the per-tick {@code min(rate x max, cap)}, the cap and its larger-cap-stands rule, the
 * stack gate, and Mana Burn's tick factor (Mana Burn now boosts what goes INTO the pool, at the accrual site). Every
 * section below that names a cap, a stack or a percent of max health is the HISTORY of the rule this replaced; the
 * clock, the refresh-does-not-restart rule, the map and the forget are unchanged and still true.
 *
 * HISTORY: A damage-over-time status that owns its own clock, caps its own damage, and credits its applier:
 * the store SCORCH and WITHER share.
 *
 * <h2>ONE STORE, CREATED TWICE -- AND THE SECOND INSTANCE IS THE NO-EXPLOSION GUARANTEE</h2>
 *
 * <p>WITHER-STATUS (the seat's WS1 ruling, 2026-09-30): <i>"one parameterised paper store, created
 * twice (scorch(), wither())"</i>. This was {@code ScorchStatus}, and everything below was written for
 * scorch; it is kept as the account because the clock, the refresh, the credit and the cap are exactly
 * what the two share. The parameters were a {@code DotRates} (deleted 2026-12-20: now the period alone) (the period, the per-tick rate, the cap
 * fraction, the window) and the task's name. {@code AdapterContext} holds the two instances.
 *
 * <p><b>Two instances is what keeps a withered mob from exploding (WS2).</b> Ignite asks
 * {@code scorch().isScorched}, and a wither application only ever touches {@code wither()}. Handing one
 * instance to both would make every withered death an Ignite -- which looks exactly like the Ignite
 * ruling working. {@code DotStatusTest} holds that.
 *
 * <p><b>What is NOT here: {@code depth}</b>, Ignite's chain counter. It is scorch's alone (the seat's S2
 * ruling), so it lives on {@link ScorchStatus}, which extends this. A field the wither instance carried
 * and nothing read would be the write-only shape {@code Scorch}'s javadoc refuses.
 *
 * <h2>WHAT FOLLOWS WAS WRITTEN FOR SCORCH, AND READS FOR WITHER WITH ITS NUMBERS</h2>
 *
 * Scorch: a stacking burn that owns its own clock, caps its own damage, and credits its applier.
 *
 * <p>{@link SoakedStatus}'s shape, deliberately reused rather than invented beside -- same
 * {@code Map<UUID, Active>}, same "refresh the whole timer, not a per-stack clock", same
 * {@link RepeatingTask}. Four divergences, each with a reason:
 *
 * <ol>
 *   <li><b>Period 20, not 1</b>, and the effect is IN the tick body rather than on stack change,
 *       because this is a DoT and not an attribute.
 *   <li><b>{@code Active} carries {@code cap} and {@code applierId}</b>, both overwritten by the most
 *       recent applier. Two operator rules point the same way -- the newest applier gets ignite kill
 *       credit, and each new stack refreshes the whole timer -- so this is one rule, not two.
 *   <li><b>Players are NOT skipped.</b> Soaked and Immobilize both {@code return} for a Player
 *       ({@code BukkitCombatant}'s Soaked arm) because a movement modifier fights client-side
 *       prediction. A DoT has no such problem, and the operator confirmed players can be scorched.
 *   <li><b>Bulk stacks in one call.</b> A 20-damage hit is ten stacks; {@code SoakedStatus.apply} adds
 *       exactly one per call, so ten calls would be ten map lookups for one hit. (Since the
 *       2026-09-09 ruling the count is read only as a gate and nothing accumulates it -- the bulk
 *       parameter survives because {@code Scorch.stacksFor} still answers "did this hit buy any?".)
 * </ol>
 *
 * <h2>THE CLOCK IS THE ONLY THING THAT BURNS</h2>
 *
 * <b>One rule, not two.</b> Every burn comes from the repeating task; neither arm of {@link #apply}
 * deals damage. A first application starts the clock, a refresh extends it, and the
 * clock does the rest.
 *
 * <p><b>THIS DELETED A SPECIAL CASE RATHER THAN ADDING ONE, AND THAT IS THE ARGUMENT FOR IT.</b> The
 * first application used to burn INLINE while a refresh did not -- and that asymmetry is exactly what
 * produced the nine-burn defect in scorch slice 1, where the refresh arm called {@code burnOnce}
 * because the first arm did. With both arms silent there is no asymmetry left to copy.
 *
 * <h2>THE ORDERING IS COUPLED TO THAT, AND THE PAIR MOVES TOGETHER</h2>
 *
 * The tick body BURNS THEN DECREMENTS. It used to decrement first, and that was correct <i>only
 * because</i> the inline burn had already consumed tick one. <b>Delete the inline burn and keep
 * decrement-first and the last period goes silent</b> -- a 120-tick scorch burns five times and says
 * nothing in its sixth second:
 *
 * <pre>
 *   decrement-then-check, no inline burn:  t=20..100 (5x), stops t=120   FIVE burns   WRONG
 *   burn-then-decrement,  no inline burn:  t=20..120 (6x), stops t=120   SIX burns    lifetime 120
 * </pre>
 *
 * <p><b>The class javadoc here previously said the opposite</b> -- that reversing those two lines
 * "restores {@code SoakedStatus}'s ordering and adds a full period to the lifetime" -- and it was
 * right under the old premise, where the inline burn existed. {@code ScorchStatusTest}'s lifetime row
 * was written to catch that flip as a DEFECT and therefore <b>reddened on this correct change</b>.
 *
 * > A TEST WRITTEN TO GUARD AN ORDERING MUST BE RE-DERIVED WHEN THE ORDERING'S PREMISE CHANGES. Its
 * > red is evidence about the premise, not about the code.
 *
 * It was re-derived from the new premise rather than nudged to green, and the schedule was MEASURED
 * by printing it, not predicted: {@code [20, 40, 60, 80, 100, 120]}.
 *
 * <h2>THE TICK COUNT AND THE LIFETIME ARE STILL TWO NUMBERS</h2>
 *
 * {@code ScorchStatusTest} asserts them separately, because a count alone cannot pin a lifetime. What
 * changed is only where the first burn lands: t=20 rather than t=0. The general rule is unchanged and
 * is the one {@code Scorch.damageTicksFor} (deleted 2026-12-20; now {@link BurnPool#ticksFor}) already stated -- a
 * scorch burns {@code ceil(duration / period)} times and lives that many whole periods.
 *
 * <p><b>There is therefore NO degenerate sub-period case to guard, which is worth stating because it
 * looks like there should be.</b> A duration under one period is not an exception: it is the
 * {@code n = 1} instance of the same rule, burning once at t=20 and living 20 ticks, exactly as a
 * 50-tick scorch burns three times and lives 60. Measured across 1, 19, 21, 41 and 50 ticks: burns
 * equals {@code damageTicksFor} at every one. <b>A refusal here would put back a special case this
 * change exists to remove.</b> (Sub-period durations are reachable only through the dev apply
 * command; no content authors one.)
 *
 *
 * <h2>REFRESH MUST NOT RESTART THE TASK</h2>
 *
 * {@link #apply} rewrites {@code remaining} and leaves the running task alone -- copied from
 * {@code SoakedStatus.java:57}, where it is load-bearing for a different reason and matters far more
 * here. <b>Restarting the task on refresh would re-phase a 20-tick clock, so a weapon hitting every 15
 * ticks would reset it forever and scorch would NEVER TICK AT ALL.</b> Total silent failure: the
 * window keeps refreshing, the burn shows, and no damage is ever dealt. Guarded by
 * {@code reApplyingFasterThanThePeriodStillTicks}.
 *
 * <h2>The map</h2>
 *
 * {@link ConcurrentHashMap} for {@code SoakedStatus}'s stated reason -- different entities apply from
 * different region threads -- and one of scorch's own: {@code isScorched} is read by
 * {@code RpgListeners.onEnvironmentalDamage} to suppress the fire tick, as well as written by the
 * entity scheduler. A single victim's entry is still only touched on that victim's own thread, since
 * under Folia the region owning the entity runs both its damage events and its entity scheduler, so
 * the read-modify-write in {@link #apply} is uncontended in practice.
 */
public class DotStatus {

    /** A live burn: its handle, its pool, and the newest applier's identity and element. */
    private static final class Active {
        RepeatingTask task;
        BurnPool pool;
        UUID applierId;
        /** The element whose damage most recently fed this burn, or null for a dev application. SAME rule as
         *  applierId -- newest wins -- so the burn is marked with whatever last fed it. */
        String element;

        Active(BurnPool pool, UUID applierId, String element) {
            this.pool = pool;
            this.applierId = applierId;
            this.element = element;
        }
    }

    private final Map<UUID, Active> active = new ConcurrentHashMap<>();

    /** This instance's clock: {@code Scorch.PERIOD_TICKS} (20) or {@code Wither.PERIOD_TICKS} (40). Fixed in code (R2). */
    private final int periodTicks;

    /** The task's name in a failure's log line ({@code RepeatingTask.start}): {@code scorch}, {@code wither}. */
    private final String taskName;

    /** The content status id this instance runs, for {@code DOTTICK} and {@code BURN add}: {@code scorch}, {@code withering}. */
    private final String statusId;

    /** Where every tick and every addition is reported ({@code DOTTICK}, the seat's S3; {@code BURN add}, R13). */
    private final DotTrace trace;

    /**
     * @param statusId the content id of the status this instance runs, resolved from the loaded
     *                 statuses by kind ({@code AdapterContext.statusIdOf}), so the trace names the id a
     *                 gate row quotes ({@code withering}), not the kind ({@code wither})
     */
    public DotStatus(int periodTicks, String taskName, String statusId, DotTrace trace) {
        if (periodTicks <= 0) throw new IllegalArgumentException("a DoT's period must be positive, was " + periodTicks);
        this.periodTicks = periodTicks;
        this.taskName = taskName;
        this.statusId = statusId;
        this.trace = trace;
    }

    /** No trace, and the task name as the status id: a store a test builds when the trace is not its subject. */
    public DotStatus(int periodTicks, String taskName) {
        this(periodTicks, taskName, taskName, DotTrace.NONE);
    }

    /** This store's clock, in server ticks. */
    public int periodTicks() {
        return periodTicks;
    }

    /**
     * ADD TO {@code id}'s POOL, starting the burn if it has none (R1, R3).
     *
     * <p>NOTHING BURNS HERE. Both arms are silent and the repeating task is the only source of damage -- see the class
     * javadoc for why. A refresh adds to the pool and sets the ticks left back to {@code ticks}, and DOES NOT restart the
     * task: the next tick comes at the existing cadence (today's rule, kept).
     *
     * @param dealt          the damage the share is taken of: the hit's after Defense, crit included, not clamped
     * @param effectiveShare the share, Mana Burn included (Scorch only): what goes in is {@code effectiveShare x dealt}
     * @param ticks          the window, in ticks of this store's clock ({@code duration / period}): ticks left is SET to it
     * @param applierId      who gets the kill credit; overwrites any previous applier
     * @return false when the addition is worth nothing ({@code dealt <= 0}, or no ticks): nothing is added, nothing is
     *         refreshed, no credit moves. True otherwise ({@link ScorchStatus} keeps its depth and stamp only then)
     */
    public boolean apply(UUID id, RepeatingTaskTarget target, ScorchSink sink,
                         double dealt, double effectiveShare, int ticks, UUID applierId, String element) {
        double added = BurnPool.added(effectiveShare, 0, dealt);
        // A hit that adds nothing applies nothing -- AND DOES NOT REFRESH AN EXISTING BURN, as the old stack gate did not.
        if (!(added > 0) || ticks <= 0) return false;

        Active a = active.get(id);
        if (a != null && a.task.isRunning()) {
            // R3: ADD, AND SET THE TICKS LEFT BACK TO THE WINDOW. The pool's damage owed only ever GROWS here, so the
            // old worry about a later application lowering a burn (the cap, 2026-11-22) has no subject any more.
            a.pool = a.pool.add(added, ticks);
            a.applierId = applierId;       // the most recent applier owns the credit...
            a.element = element;          // ...and the mark. One rule, not three.
            trace.add(new BurnAdd(sink.victimType(), statusId, dealt, effectiveShare, added, a.pool.pool(),
                    a.pool.ticksLeft(), applierId));
            // AND IT DOES NOT BURN, AND IT DOES NOT RESTART THE TASK. Restarting on refresh would re-phase the clock,
            // so a weapon hitting faster than the period would reset it forever and the burn would NEVER TICK AT ALL.
            // Guarded by ScorchStatusTest.reApplyingFasterThanThePeriodStillTicks.
            return true;
        }

        Active na = new Active(BurnPool.EMPTY.add(added, ticks), applierId, element);
        trace.add(new BurnAdd(sink.victimType(), statusId, dealt, effectiveShare, added, na.pool.pool(),
                na.pool.ticksLeft(), applierId));

        BooleanSupplier tick = () -> {
            // WATER PUTS OUT SCORCH (Y2): asked BEFORE the damage, so a doused tick deals none, and false stops the
            // task through RepeatingTask's normal path (onStop removes the entry and runs onEnded). Scorch's alone:
            // the default answers false, so wither never asks.
            if (dousedBeforeBurn(id, sink)) return false;
            burnOnce(id, na, sink);
            return !na.pool.spent();
        };
        // THE MAP ENTRY IS THE ONLY THING THIS LOOP OWNS. A crashed loop stops (RepeatingTask's isolation), onStop clears
        // the entry, and the next apply() starts a fresh one. onEnded is the subclass's hook, called only when THIS
        // entry is the one removed: a stale task stopping after forget-and-reapply must not end the new burn's state.
        na.task = RepeatingTask.start(target, periodTicks, taskName,
                tick, () -> { if (active.remove(id, na)) onEnded(id); });
        active.put(id, na);
        return true;
    }

    /**
     * Called when {@code id}'s DoT ends -- its window ran out, its loop stopped, or {@link #forget}
     * dropped it. A no-op here; {@link ScorchStatus} clears its scorch-only {@code depth} and stamp. May be called
     * twice for one ending (a forget that cancels a running task), so it must be idempotent.
     */
    protected void onEnded(UUID id) {}

    /**
     * Asked at each burn tick before its damage: true ends the burn there, dealing nothing (Y2). False here, so only a
     * store that overrides it (Scorch) is ever put out; Wither is unchanged (Y6: no other status).
     */
    protected boolean dousedBeforeBurn(UUID id, ScorchSink sink) {
        return false;
    }

    /**
     * One tick: pay {@code pool / ticks left} (the whole pool on the last tick), credited to the applier (R2).
     *
     * <p><b>THE POOL IS DEBITED BEFORE THE DAMAGE IS DEALT</b>, so a tick that kills leaves the pool the death handler
     * reads as what is still UNSPENT after it (Ignite's blast, R7) -- not this tick's share counted twice.
     */
    private void burnOnce(UUID id, Active a, ScorchSink sink) {
        double amount = a.pool.nextTick();
        a.pool = a.pool.afterTick();
        // DOTTICK BEFORE THE DAMAGE, so the tick that kills still has its line, ahead of the death it
        // causes (WS3-P reads "the killing tick names withering"). One line per tick, for every
        // instance of this store -- scorch and wither alike, which is the S3 ruling.
        trace.tick(new DotTick(id, sink.victimType(), statusId, a.applierId, amount, a.pool.pool(), a.pool.ticksLeft()));
        sink.deal(amount, a.applierId, a.element);
    }

    /**
     * True while {@code id} carries this DoT -- the only question anything asks about its presence.
     * {@link ScorchStatus#isScorched} is this, under scorch's name.
     *
     * <p>For scorch it is read from {@code RpgListeners.onEnvironmentalDamage} to suppress the
     * {@code FIRE_TICK} the status caused, and by Ignite. For wither it is read by the same handler to
     * suppress the vanilla WITHER potion's own damage (Q-W7 a), and by nothing else.
     */
    public boolean isActive(UUID id) {
        Active a = active.get(id);
        return a != null && a.task.isRunning();
    }

    /**
     * Who currently owns {@code id}'s DoT -- the most recent applier -- or null if it has none.
     * Ignite credits scorch's.
     */
    public UUID applier(UUID id) {
        Active a = active.get(id);
        return a != null && a.task.isRunning() ? a.applierId : null;
    }

    /**
     * THE UNSPENT POOL on {@code id}: what its burn still owes, 0 when it has none. Ignite's blast reads it on the death
     * frame, BEFORE the forget (R7). Read on the victim's own thread.
     */
    public double pool(UUID id) {
        Active a = active.get(id);
        return a != null && a.task.isRunning() ? a.pool.pool() : 0.0;
    }

    /** The ticks {@code id}'s burn has left, 0 when it has none. */
    public int ticksLeft(UUID id) {
        Active a = active.get(id);
        return a != null && a.task.isRunning() ? a.pool.ticksLeft() : 0;
    }

    /**
     * Drop {@code id}'s burn outright, pool and all.
     *
     * <p>Called on the same three occasions {@code DamageWindow.forget} is -- mob removal, player quit
     * and <b>player respawn</b> -- and the third is a correctness fix rather than a leak fix, for the
     * same reason: quit handling does not run on death and the entity-removal handler filters players
     * out, so without it a player who dies mid-burn respawns still scorched.
     *
     * @return whether a LIVE DoT was dropped. {@link WitherPotion} reads it: only a wither this store
     *         was running put the vanilla potion on, so only then is the potion ours to strip.
     */
    public boolean forget(UUID id) {
        boolean wasActive = isActive(id);
        Active a = active.remove(id);
        if (a != null && a.task != null) a.task.cancel();
        onEnded(id);
        return wasActive;
    }

    /** Number of victims holding burn state. The bounds check for tests. */
    public int trackedVictims() {
        return active.size();
    }
}
