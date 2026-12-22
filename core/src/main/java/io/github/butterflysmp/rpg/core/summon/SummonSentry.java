package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * THE SENTRY, decided purely (the Blaze Lantern brief's M3 to M5, the seat, 2026-12-01; addendum 1). The sibling of
 * {@link SummonGuard}: the guard's rules are untouched, and nothing here names a blaze. Asked by the summon's goal on the
 * ticks its goal runs, which is EVERY OTHER server tick (READ, addendum 1: a Paper goal is ticked only when
 * {@code (tickCount + id) % 2 == 0}), so every rule is TIME-BASED against {@code now}, never a count of calls.
 *
 * <p>Ben, verbatim: <i>"it shoots a three round burst at the nearest target"</i>, <i>"it changes targets but doesn't chase
 * the target down"</i>, <i>"if it loses line of sight of it's current target for more than a second it should switch
 * targets"</i>, <i>"If there is a target within 12 blocks it should prefer that target(s) over anything outside that
 * range"</i>.
 *
 * <p><b>ELIGIBLE</b> (the brief's M3; every distance FROM THE BLAZE, a seat placeholder, open for Ben): alive; a body a
 * summon's hit may harm ({@code harms(SUMMON, side)}: a mob, never a player or a summon); NOT passive by the one rule
 * ({@code CombatSides.passive}: a non-hostile kind not targeting a player, so never an animal or a villager unless it
 * targets a player); within {@code range}; and in the Blaze's sight THIS tick. It need not be targeting him.
 *
 * <p><b>ACQUIRE</b> (nothing held): the directed mob if eligible, else the NEAREST eligible (ties by id, so the pick never
 * depends on the server's scan order: CC'S CALL).
 *
 * <p><b>HOLD</b>: kept until the first of dead, gone, beyond range, unseen for MORE than {@code lostSightTicks} (dropped at
 * the first decision with {@code now - lastSeen > 20}: on the goal's alternate ticks that is lastSeen + 22, addendum 1), a
 * directed order naming another mob, or (when the held mob is NOT directed and is beyond the prefer radius) an eligible
 * mob inside the prefer radius. A DIRECTED target is kept against the prefer rule and ends only by dead, gone, range or
 * sight (the seat's reading, open for Ben). An order it cannot shoot is dropped once, with its reason. A body dropped for
 * sight cannot be taken again until the Blaze sees it: that is the sight clause of ELIGIBLE, so it needs no state of its
 * own (tested).
 */
public final class SummonSentry {

    private SummonSentry() {}

    /** One body the server read near the Blaze, on the Blaze's thread. {@code inSight}: the Blaze's eye sees its eye now. */
    public record Candidate(UUID id, MobHostility.Side side, Vec3 position, boolean alive, boolean passive,
                            boolean inSight) {}

    /** The target held, whether it was ordered by his left click, and the last tick the Blaze saw it. */
    public record Held(UUID id, boolean directed, long lastSeen) {}

    /** Why a held target or an order was let go. PASSIVE and SIDE are an ORDER's only (a held one was eligible). */
    public enum Reason {
        DEAD, GONE, RANGE, SIGHT, PASSIVE, SIDE;

        public String token() { return name().toLowerCase(Locale.ROOT); }
    }

    /** What changed this tick. {@code DIRECTED}: the mob already held is now his order (no switch). */
    public enum Change { NONE, ACQUIRED, SWITCHED, DIRECTED, DROPPED }

    /**
     * The tick's answer. {@code dropped}: why the held target was let go this tick; {@code orderDropped}: why his order was
     * refused this tick (once: the caller forgets it, {@code clearDirected}); {@code via}: {@code nearest},
     * {@code directed} or {@code nearer} for an acquisition or a switch; {@code teleport}: beyond the snap-back of him;
     * {@code droppedSeen}: the tick the target let go this tick was LAST SEEN (GATE-blaze-lantern BL5 reads a sight drop
     * as {@code tick - dropped_seen = 22} on the trace, 2026-12-01), empty when nothing was let go.
     */
    public record Decision(Optional<Held> held, Change change, Optional<Reason> dropped, Optional<Reason> orderDropped,
                           Optional<String> via, boolean clearDirected, boolean teleport,
                           java.util.OptionalLong droppedSeen) {

        public Optional<UUID> target() { return held.map(Held::id); }

        /** Something to trace: a change, a drop, or a refused order. One line per such tick (the brief's M3). */
        public boolean traced() {
            return change != Change.NONE || dropped.isPresent() || orderDropped.isPresent();
        }

        /** {@code dropped:<r>}, {@code order_dropped:<r>}, {@code acquired:<via>}, {@code switched:<via>}, {@code directed}. */
        public String reason() {
            List<String> parts = new ArrayList<>();
            dropped.ifPresent(r -> parts.add("dropped:" + r.token()));
            orderDropped.ifPresent(r -> parts.add("order_dropped:" + r.token()));
            switch (change) {
                case ACQUIRED -> parts.add("acquired:" + via.orElse("none"));
                case SWITCHED -> parts.add("switched:" + via.orElse("none"));
                case DIRECTED -> parts.add("directed");
                case NONE, DROPPED -> { }
            }
            return parts.isEmpty() ? "none" : String.join(",", parts);
        }
    }

    public static Decision decide(SummonDefinition.Sentry def, Vec3 him, Vec3 summonAt, Optional<UUID> directed,
                                  Optional<Held> held, List<Candidate> candidates, long now) {
        Decision d = choose(def, him, summonAt, directed, held, candidates, now);
        if (d.dropped().isEmpty() || held.isEmpty()) return d;
        return new Decision(d.held(), d.change(), d.dropped(), d.orderDropped(), d.via(), d.clearDirected(), d.teleport(),
                java.util.OptionalLong.of(held.get().lastSeen()));
    }

    private static Decision choose(SummonDefinition.Sentry def, Vec3 him, Vec3 summonAt, Optional<UUID> directed,
                                   Optional<Held> held, List<Candidate> candidates, long now) {
        // 1. The held target: dropped, or kept with its sight clock brought up to now.
        Optional<Reason> dropped = Optional.empty();
        Optional<Held> kept = Optional.empty();
        if (held.isPresent()) {
            Held h = held.get();
            Optional<Candidate> c = find(h.id(), candidates);
            if (c.isEmpty()) dropped = Optional.of(Reason.GONE);
            else if (!c.get().alive()) dropped = Optional.of(Reason.DEAD);
            else if (distance(summonAt, c.get().position()) > def.range()) dropped = Optional.of(Reason.RANGE);
            else if (c.get().inSight()) kept = Optional.of(new Held(h.id(), h.directed(), now));
            else if (now - h.lastSeen() > def.lostSightTicks()) dropped = Optional.of(Reason.SIGHT);
            else kept = Optional.of(h);
        }
        boolean clearDirected = false;
        Optional<Reason> orderDropped = Optional.empty();

        // 2. His order.
        if (directed.isPresent()) {
            UUID d = directed.get();
            if (kept.isPresent() && kept.get().id().equals(d)) {
                if (!kept.get().directed()) {
                    Held next = new Held(d, true, kept.get().lastSeen());
                    return finish(def, him, summonAt, Optional.of(next), Change.DIRECTED, dropped, orderDropped,
                            Optional.empty(), false);
                }
            } else if (held.isPresent() && held.get().id().equals(d) && dropped.isPresent()) {
                clearDirected = true;   // the order ends with its target; the drop says why
            } else {
                Optional<Reason> refused = refusal(def, summonAt, find(d, candidates));
                if (refused.isPresent()) {
                    clearDirected = true;
                    orderDropped = refused;
                } else {
                    Held next = new Held(d, true, now);
                    Change change = kept.isPresent() ? Change.SWITCHED : Change.ACQUIRED;
                    return finish(def, him, summonAt, Optional.of(next), change, dropped, orderDropped,
                            Optional.of("directed"), false);
                }
            }
        }

        // 3. A held mob he did not order, beyond the prefer radius, gives way to an eligible mob inside it.
        if (kept.isPresent()) {
            Held h = kept.get();
            if (!h.directed() && distance(summonAt, find(h.id(), candidates).orElseThrow().position()) > def.preferRadius()) {
                Optional<Candidate> nearer = nearest(summonAt, candidates.stream()
                        .filter(c -> !c.id().equals(h.id()) && eligible(def, summonAt, c)
                                && distance(summonAt, c.position()) <= def.preferRadius()).toList());
                if (nearer.isPresent()) {
                    return finish(def, him, summonAt, Optional.of(new Held(nearer.get().id(), false, now)), Change.SWITCHED,
                            dropped, orderDropped, Optional.of("nearer"), clearDirected);
                }
            }
            return finish(def, him, summonAt, kept, Change.NONE, dropped, orderDropped, Optional.empty(), clearDirected);
        }

        // 4. Nothing held: the nearest eligible.
        Optional<Candidate> pick = nearest(summonAt, candidates.stream().filter(c -> eligible(def, summonAt, c)).toList());
        if (pick.isPresent()) {
            return finish(def, him, summonAt, Optional.of(new Held(pick.get().id(), false, now)), Change.ACQUIRED, dropped,
                    orderDropped, Optional.of("nearest"), clearDirected);
        }
        return finish(def, him, summonAt, Optional.empty(), dropped.isPresent() ? Change.DROPPED : Change.NONE, dropped,
                orderDropped, Optional.empty(), clearDirected);
    }

    private static Decision finish(SummonDefinition.Sentry def, Vec3 him, Vec3 summonAt, Optional<Held> held, Change change,
                                   Optional<Reason> dropped, Optional<Reason> orderDropped, Optional<String> via,
                                   boolean clearDirected) {
        // M4: beyond the snap-back of HIM it teleports, target or not (the sentry never chases, so a target is no reason
        // to stay away). Strictly beyond: at exactly teleportBack it stays.
        boolean teleport = distance(summonAt, him) > def.teleportBack();
        return new Decision(held, change, dropped, orderDropped, via, clearDirected, teleport, java.util.OptionalLong.empty());
    }

    /** Why an order on this body cannot be shot now; empty when it can. In the order the brief lists them. */
    static Optional<Reason> refusal(SummonDefinition.Sentry def, Vec3 summonAt, Optional<Candidate> c) {
        if (c.isEmpty()) return Optional.of(Reason.GONE);
        Candidate x = c.get();
        if (!x.alive()) return Optional.of(Reason.DEAD);
        if (!MobHostility.summonHarms(x.side(), x.passive())) return Optional.of(Reason.SIDE);
        if (x.passive()) return Optional.of(Reason.PASSIVE);
        if (distance(summonAt, x.position()) > def.range()) return Optional.of(Reason.RANGE);
        if (!x.inSight()) return Optional.of(Reason.SIGHT);
        return Optional.empty();
    }

    static boolean eligible(SummonDefinition.Sentry def, Vec3 summonAt, Candidate c) {
        return refusal(def, summonAt, Optional.of(c)).isEmpty();
    }

    private static Optional<Candidate> find(UUID id, List<Candidate> cs) {
        return cs.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    private static Optional<Candidate> nearest(Vec3 from, List<Candidate> cs) {
        return cs.stream().min(Comparator.<Candidate>comparingDouble(c -> distance(from, c.position()))
                .thenComparing(Candidate::id));
    }

    static double distance(Vec3 a, Vec3 b) {
        return Math.sqrt(a.distanceSquared(b));
    }

    // ------------------------------------------------------------------------------------------------ the burst (M5)

    /** A burst in progress: whom it fires at, the tick of its FIRST shot, and how many have left. */
    public record Burst(UUID target, long start, int fired) {}

    /**
     * The burst's answer this tick. {@code fire}: the shot number to fire now (1-based), or empty; {@code burst}: the burst
     * still running after this tick; {@code lastStart}: the tick of the latest burst's first shot (the next may start
     * {@code burstEveryTicks} after it); {@code ended}: a burst cut short this tick, its unfired shots fired at nobody.
     */
    public record BurstStep(Optional<Integer> fire, Optional<Burst> burst, long lastStart, Optional<Burst> ended) {}

    /** Before any burst: so long ago that the first may start at once. */
    public static final long NEVER = Long.MIN_VALUE / 4;

    /**
     * M5, TIME-BASED (addendum 1). With a burst running: if the decision no longer holds its target (dead, gone, dropped
     * or switched), it ENDS, and no further shot is fired at anyone; else shot {@code k + 1} fires at the first decision at
     * or after {@code start + k * shotGapTicks}. With none running: a held target IN SIGHT and {@code now - lastStart >=
     * burstEveryTicks} starts one, its first shot now. Shot 2 and 3 do not ask for sight (the brief names only dead, gone
     * or dropped), so a bolt fired at a mob that ducked behind a wall meets the wall.
     */
    public static BurstStep burst(SummonDefinition.Sentry def, Optional<Burst> running, long lastStart,
                                  Optional<UUID> heldTarget, boolean heldInSight, long now) {
        return burst(def, running, lastStart, heldTarget, heldInSight, now, false);
    }

    /**
     * X8 (the seat's brief of 2026-12-22; Ben: "While in the dash, the blaze's main attack gets put on hold"): the same,
     * {@code onHold} true during a Blaze Train's DASH ({@link SummonTrain#burstOnHold}): a running burst ENDS (its unfired
     * shots fired at nobody, as a dropped target's) and none fires. THE CLOCK RUNS ON THROUGH THE DASH: a burst the rule
     * above would START now is swallowed, its start taken (so {@code lastStart} moves to now) and nothing fired. So the
     * burst "resumes on its ordinary clock afterwards and does not fire a saved-up burst at once" (the brief): the next
     * burst is at most {@code burst_every_ticks} after the last swallowed start, never at the dash's end because it was
     * due. (SEAT PLACEHOLDER 2026-12-22 for "ordinary clock".) Off hold it is the rule above, unchanged.
     */
    public static BurstStep burst(SummonDefinition.Sentry def, Optional<Burst> running, long lastStart,
                                  Optional<UUID> heldTarget, boolean heldInSight, long now, boolean onHold) {
        if (onHold) {
            long swallowed = burst(def, Optional.empty(), lastStart, heldTarget, heldInSight, now, false).lastStart();
            return new BurstStep(Optional.empty(), Optional.empty(), swallowed, running);
        }
        if (running.isPresent()) {
            Burst b = running.get();
            if (heldTarget.isEmpty() || !heldTarget.get().equals(b.target())) {
                return new BurstStep(Optional.empty(), Optional.empty(), lastStart, Optional.of(b));
            }
            if (now >= b.start() + (long) b.fired() * def.shotGapTicks()) {
                int n = b.fired() + 1;
                Optional<Burst> next = n >= def.shots() ? Optional.empty() : Optional.of(new Burst(b.target(), b.start(), n));
                return new BurstStep(Optional.of(n), next, lastStart, Optional.empty());
            }
            return new BurstStep(Optional.empty(), running, lastStart, Optional.empty());
        }
        if (heldTarget.isPresent() && heldInSight && now - lastStart >= def.burstEveryTicks()) {
            Optional<Burst> next = def.shots() > 1 ? Optional.of(new Burst(heldTarget.get(), now, 1)) : Optional.empty();
            return new BurstStep(Optional.of(1), next, now, Optional.empty());
        }
        return new BurstStep(Optional.empty(), Optional.empty(), lastStart, Optional.empty());
    }

    // ------------------------------------------------------------------------------------------------ the bolt's look (B3)

    /**
     * B3 (the seat's brief for the Blaze Lantern's polish, 2026-12-19; Ben: "add a small fireball visual that follows the
     * particles"): WHAT A SUMMON'S BOLT LOOKS LIKE IN FLIGHT. Its trail always; and, when the sentry authors a bolt body, an
     * ITEM carried at that scale, which {@code ProjectileFlight} draws as an item display ({@code spawnDisplayMarker}). No
     * bolt body: the trail alone, exactly the look every bolt had before ({@code new Look(trail, null)}).
     */
    public static ProjectileFlight.Look boltLook(String trail, java.util.Optional<SummonDefinition.BoltBody> body) {
        return body.map(b -> new ProjectileFlight.Look(trail, b.item(), null, b.scale()))
                .orElseGet(() -> new ProjectileFlight.Look(trail, null));
    }

    // ------------------------------------------------------------------------------------------------ his look (K2, B5)
    // REMOVED 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): saddleShotTicks, the saddle burst's
    // schedule (0, 4, 8 for the shipped blaze). The saddle burst is replaced by the ridden fireball; look and saddleAim
    // below aim the fireball now.

    /**
     * K2: HIS LOOK, a unit vector from his yaw and pitch in degrees, by the same arithmetic as Bukkit's
     * {@code Location#getDirection} (the Mark's ray reads that): {@code y = -sin(pitch)}, the level part {@code cos(pitch)}
     * split as {@code x = -cos(pitch) sin(yaw)}, {@code z = cos(pitch) cos(yaw)}. Straight up or down the level part is
     * {@code cos(+-90 degrees)}, a tiny number and never a division, so it is never NaN (executed in its test).
     */
    public static Vec3 look(double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double level = Math.cos(pitch);
        return new Vec3(-level * Math.sin(yaw), -Math.sin(pitch), level * Math.cos(yaw));
    }

    /**
     * K2: where one saddle bolt flew: from the blaze's eye along HIS look at that bolt's tick, {@code range} blocks out.
     * Since B5 (2026-12-19) it aims the ridden fireball, along his look at the click's tick, its {@code range} out.
     */
    public static Vec3 saddleAim(Vec3 from, double yawDegrees, double pitchDegrees, double range) {
        return from.add(look(yawDegrees, pitchDegrees).scale(range));
    }

    // ------------------------------------------------------------------------------------------------ the hover (M4)

    /**
     * CC'S CALL: how hard it steers toward its hover point: a {@code HOVER_GAIN} fraction of the gap a tick, never more than
     * {@code hoverSpeed}. Alternative: a content key. Kept in Java because it shapes the approach, not a rule Ben states.
     */
    public static final double HOVER_GAIN = 0.5;

    /**
     * M4: ITS ONE PLACE. {@code hoverStandoff} beside him, level, on the side the Blaze already is (so it does not cross
     * through him to reach a fixed side; due east of him when it is right above him), {@code hoverHeight} above his feet.
     * Target or no target: it never chases.
     */
    public static Vec3 hoverPoint(SummonDefinition.Sentry def, Vec3 him, Vec3 summonAt) {
        double dx = summonAt.x() - him.x();
        double dz = summonAt.z() - him.z();
        double flat = Math.hypot(dx, dz);
        if (flat < 1e-6) {
            dx = 1;
            dz = 0;
            flat = 1;
        }
        return new Vec3(him.x() + dx / flat * def.hoverStandoff(), him.y() + def.hoverHeight(),
                him.z() + dz / flat * def.hoverStandoff());
    }

    /** The velocity the goal sets this decision: toward the hover point, {@code min(hoverSpeed, HOVER_GAIN x gap)}. */
    public static Vec3 hoverVelocity(SummonDefinition.Sentry def, Vec3 him, Vec3 summonAt) {
        Vec3 gap = hoverPoint(def, him, summonAt).subtract(summonAt);
        double len = gap.length();
        if (len < 1e-9) return Vec3.ZERO;
        return gap.scale(Math.min(def.hoverSpeed(), HOVER_GAIN * len) / len);
    }
}
