package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.Douse;
import io.github.butterflysmp.rpg.core.combat.DouseLine;
import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTaskTarget;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Scorch: the shared {@link DotStatus} on {@link Scorch#PERIOD_TICKS}' clock, plus what only scorch has -- Ignite's
 * chain {@code depth}, Mana Burn's stored percent, and the douse. Since 2026-12-20 the store holds a BURN POOL
 * (see {@link DotStatus}); everything here about the clock, the refresh and the credit is unchanged.
 *
 * <p><b>Why a subclass (the seat's S2 ruling, 2026-09-30: {@code depth} stays SCORCH-ONLY).</b> The
 * store is shared with Wither, and Wither has no Ignite. On the shared store {@code depth} would be a
 * field the wither instance carried and nothing read -- the write-only shape {@code Scorch}'s javadoc
 * refuses (<i>"a write-only field is worse than a deleted one"</i>). Here it exists only on the instance
 * Ignite reads. The clock, the refresh, the pool and the credit are {@link DotStatus}'s, and its javadoc
 * is the account of them.
 *
 * <p><b>The depth's lifetime is the burn's.</b> It is set on a fresh application, raised on a refresh,
 * read only while the burn is live ({@link #depth}), and dropped in {@link #onEnded} -- the hook the
 * shared store calls when this victim's burn ends or is forgotten.
 */
public final class ScorchStatus extends DotStatus {

    /** Ignite-chain depth per scorched victim. DEEPEST wins -- NOT newest. See {@link #apply}. */
    private final Map<UUID, Integer> depths = new ConcurrentHashMap<>();

    /** Where the douse lines go (Y7, E1). */
    private final DouseTrace douseTrace;

    public ScorchStatus() {
        super(Scorch.PERIOD_TICKS, "scorch");
        this.douseTrace = DouseTrace.NONE;
    }

    /** The content status id and the {@code DOTTICK} trace (see {@link DotStatus}), with no douse trace. */
    public ScorchStatus(String statusId, DotTrace trace) {
        this(statusId, trace, DouseTrace.NONE);
    }

    /** Production's: as above, and the {@code SCORCH doused / refused} and {@code IGNITE refused} trace. */
    public ScorchStatus(String statusId, DotTrace trace, DouseTrace douseTrace) {
        super(Scorch.PERIOD_TICKS, "scorch", statusId, trace);
        this.douseTrace = douseTrace;
    }

    /**
     * Apply scorch to {@code id}, or refresh the whole timer if already scorched, recording the
     * ignite-chain {@code depth} of whatever applied it. Everything but the depth is
     * {@link DotStatus#apply}'s.
     *
     * @param depth the ignite-chain depth of the blast that scorched this mob, or 0 if no blast did
     * @param hit   the accrual of the hit that applied it: its Mana Burn percent and its hand-on decide the stamp the
     *              scorch stores ({@link HitAccrual#storedStampAfter}, R8). THE ONE PLACE A STAMP IS DECIDED. A hit that
     *              adds nothing applies nothing and changes no stamp.
     */
    public boolean apply(UUID id, RepeatingTaskTarget target, ScorchSink sink,
                         double dealt, double effectiveShare, int ticks, UUID applierId,
                         String element, int depth, HitAccrual hit) {
        boolean wasScorched = isScorched(id);
        double existing = stamp(id);
        if (!apply(id, target, sink, dealt, effectiveShare, ticks, applierId, element)) return false;
        stamps.put(id, hit.storedStampAfter(wasScorched ? existing : 0.0));
        if (!wasScorched) {
            depths.put(id, depth);
            return true;
        }
        // DEEPEST WINS, AND THIS IS THE ONE FIELD THAT IS NOT NEWEST-WINS.
        //
        // applierId and element (and the cap, until 2026-12-20) are PRESENTATION AND CREDIT facts, where the most recent
        // applier is the right answer. depth is a SAFETY COUNTER, where the deepest reading is --
        // and newest-wins here would silently defeat the chain limit, because THE BURN WINDOW
        // DECOUPLES DEPTH FROM ELAPSED TIME and a later blast is therefore not a deeper blast:
        //
        //   A scorched at depth 1, high HP, SURVIVES; burns out and dies at t=7 -> detonates t=8.
        //   Meanwhile a fast branch runs 2 -> 3, scorching D at DEPTH 3 by t=4.
        //   At t=8 A's depth-2 blast reaches D. Newest-wins drops D from 3 to 2, so D detonates
        //   at 3 instead of 4 and the frontier advances again.
        //
        // Repeat that with a pack of staggered survivors and the link count from the original
        // root is bounded by the MOB POPULATION rather than by MAX_CHAIN_DEPTH -- which is the
        // spawner scenario the recruitment ruling was bounded to avoid, arriving by the back door.
        //
        // "Extend, never shorten" is already this codebase's rule for the same reason: see
        // BukkitCombatant's two setFireTicks sites and the note on `remaining` in DotStatus.apply.
        //
        // THE COST, NAMED: a player re-lighting a depth-3 mob with a fire weapon no longer
        // restarts its chain, because a weapon hit is depth 0 and max ignores it. That is the
        // correct trade -- under newest-wins that same swing re-roots the wave AT WEAPON SPEED,
        // and no gate row could reach it.
        depths.merge(id, depth, Math::max);
        return true;
    }

    /**
     * WATER PUTS OUT SCORCH, AT THE APPLICATION (the seat's Y3, SEAT PLACEHOLDER 2026-11-27): a body that is wet at
     * that moment gains no Scorch. It writes {@code SCORCH refused} and returns false, so its caller sets no flame
     * (A4). The HIT's own damage is untouched: this is reached only after it landed. Every application reaches this
     * overload -- the two longer ones call it -- so no route to Scorch skips the refusal.
     *
     * <p>An application that would have added nothing anyway is not "refused" and writes nothing.
     * A body already scorched and now wet is refused here too, and its live burn is doused at its next burn tick.
     */
    @Override public boolean apply(UUID id, RepeatingTaskTarget target, ScorchSink sink,
                                   double dealt, double effectiveShare, int ticks, UUID applierId, String element) {
        if (BurnPool.added(effectiveShare, 0, dealt) > 0 && ticks > 0) {
            Optional<Douse.Cause> wet = sink.wet();
            if (wet.isPresent()) {
                douseTrace.line(new DouseLine(DouseLine.Event.REFUSED, sink.victimType(), id, wet.get()));
                return false;
            }
        }
        return super.apply(id, target, sink, dealt, effectiveShare, ticks, applierId, element);
    }

    /**
     * WATER PUTS OUT SCORCH, AT THE BURN TICK (Y2), before its damage: a wet body is doused, that tick deals none,
     * the burn ends, and the flame it set is cleared (A4). {@code SCORCH doused cause=<water|rain>}.
     */
    @Override protected boolean dousedBeforeBurn(UUID id, ScorchSink sink) {
        Optional<Douse.Cause> wet = sink.wet();
        if (wet.isEmpty()) return false;
        sink.clearFlame();
        douseTrace.line(new DouseLine(DouseLine.Event.DOUSED, sink.victimType(), id, wet.get()));
        return true;
    }

    /**
     * WATER PUTS OUT SCORCH, AT A SPLASH (Ben's D; Y1, E2): a moment, not a state. A live Scorch on {@code id} ends
     * here, its flame is cleared and {@code SCORCH doused cause=splash} is written; nothing is left behind, so a
     * later fire hit scorches it again. False, and no line, when it was not scorched.
     */
    public boolean douse(UUID id, ScorchSink sink, Douse.Cause cause) {
        if (!isScorched(id)) return false;
        forget(id);
        sink.clearFlame();
        douseTrace.line(new DouseLine(DouseLine.Event.DOUSED, sink.victimType(), id, cause));
        return true;
    }

    /**
     * E1's line: a death that would have ignited, by either clause, and did not because the body was wet. Written here
     * because the douse trace is this store's; the decision is {@code Douse.atDeath}'s, at the two Ignite sites.
     */
    public void igniteRefused(UUID id, String victimType, Douse.Cause cause) {
        douseTrace.line(new DouseLine(DouseLine.Event.IGNITE_REFUSED, victimType, id, cause));
    }

    /**
     * MANA BURN'S STAMP per scorched victim (F1, the seat's ruling of 2026-11-24 on PR F), in percent. NEWEST WINS, like
     * the credit and unlike {@code depth}: the seat accepted that the stamp follows the credit, so an unenchanted hit on
     * a stamped scorch clears it, and a Mana Burn hit on a plain one stamps it. SINCE THE BURN POOL (2026-12-20) it is
     * read for ONE thing, the blast's minimum (R7); Mana Burn's boost on the burn itself is applied where a hit adds to
     * the pool. And a blast's hit HANDS ON the dead mob's percent to a survivor that has none (R8).
     */
    private final Map<UUID, Double> stamps = new ConcurrentHashMap<>();

    /** The stamp, in percent, of {@code id}'s scorch: 0 when it is not scorched or its newest applier carried none. */
    public double stamp(UUID id) {
        return isActive(id) ? stamps.getOrDefault(id, 0.0) : 0.0;
    }

    /**
     * True while {@code id} is scorched -- the question Ignite asks, and the one
     * {@code RpgListeners.onEnvironmentalDamage} asks to suppress the {@code FIRE_TICK} this status
     * caused: the burn stays visible, the damage comes from our clock. Without that gate a scorched
     * target takes our burn PLUS vanilla's rerouted fire ticks -- a double-dip on a schedule we
     * do not own.
     */
    public boolean isScorched(UUID id) {
        return isActive(id);
    }

    /**
     * The ignite-chain depth of the blast that scorched {@code id}, or 0 if no blast did.
     *
     * <p><b>READ ON THE DEATH FRAME, ALONGSIDE {@link #applier}, AND NEVER AT DETONATION.</b> The
     * once-ness guard forgets this entry the instant the death handler has what it needs, so a read
     * taken later returns 0 -- and 0 means "a player caused this", so <b>every link would detonate at
     * depth 1 and the chain limit would never engage.</b> That failure presents as an unbounded
     * cascade, i.e. exactly as "the limit doesn't work", with nothing pointing at the read order.
     *
     * <p>It has no unit witness: it is a paper-side ordering, the same class as the guard itself.
     * {@code GATE-ignite.md}'s cap row is the only thing that can see it.
     */
    public int depth(UUID id) {
        return isActive(id) ? depths.getOrDefault(id, 0) : 0;
    }

    // --- R6: A FIRE HIT THAT KILLS ADDS ITS SHARE BEFORE THE BLAST IS PRICED (the seat's R6, 2026-12-20) ---------------
    //
    // THE ORDER OF EVENTS, READ: BukkitCombatant.applyNow calls ctx.stats().damage(...), and the death chain runs INSIDE
    // that call (seam -> MobDeathSystem -> setHealth(0) -> EntityDeathEvent -> RpgListeners.onEntityDeath), before
    // applyNow reaches its accrual code. So the death handler cannot see the killing hit's damage. The mechanism: a fire
    // hit MARKS its victim for exactly that store call; a scorched mob that dies inside a marked call has its pool,
    // applier, depth and stamp captured and forgotten by the death handler as always, but HELD here instead of blasted;
    // applyNow then takes the hold, adds the killing hit's share, prices the blast and detonates it, once. Nothing else
    // reads the mark or the hold, and both are cleared when the store call ends, whatever happened.

    /** What a scorched mob carried when it died inside a fire hit (R6): the blast is priced from it by that hit. */
    public record Held(UUID applier, int depth, double stamp, double pool) {}

    private final java.util.Set<UUID> fireBlows = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Held> held = new ConcurrentHashMap<>();

    /** A fire hit on {@code id} is about to reach the health store (R6). */
    public void fireBlowStarted(UUID id) {
        fireBlows.add(id);
    }

    /** True while a fire hit on {@code id} is inside its store call: a death now is that hit's to blast (R6). */
    public boolean inFireBlow(UUID id) {
        return fireBlows.contains(id);
    }

    /** The death handler's capture, handed to the fire hit that killed (R6). */
    public void hold(UUID id, Held h) {
        held.put(id, h);
    }

    /** The fire hit's store call returned: its hold, if its victim died inside it, or null. Clears the mark. */
    public Held fireBlowEnded(UUID id) {
        fireBlows.remove(id);
        return held.remove(id);
    }

    /** The burn ended or was forgotten: its depth and its stamp go with it. */
    @Override protected void onEnded(UUID id) {
        depths.remove(id);
        stamps.remove(id);
    }
}
