package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.weapon.GearScore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * THE BLAZE TRAIN, THE PURE HALF (the seat's brief of 2026-12-22, X3 to X9; Ben: "Blaze Train - Left Click while riding to
 * Charge up a dash for 2s and dash the direction you're looking very fast dealing 25/40/55 damage to anything the blaze
 * touches 16s cooldown. (While in the dash, the blaze's main attack gets put on hold) The dash should last 4 seconds";
 * his answers "10 blocks a second" and "Steer freely, each mob once"). Paper reads the world and acts
 * ({@code SummonRides}, {@code SummonTrains}); every decision is here.
 *
 * <p><b>THE SEQUENCE (X4).</b> His ridden left click on a blaze whose cast carried Blaze Train ({@link #click}), off its
 * cooldown and idle, starts a {@link Run} at the click ({@link #start}): the CHARGE for {@code charge_ticks}, then the DASH
 * for {@code dash_ticks}, then DONE ({@link #phase}). The cooldown runs from the CLICK (SEAT PLACEHOLDER 2026-12-22).
 *
 * <p><b>THE DASH (X6, X7).</b> The body flies at {@code speed} blocks a second along his FULL look, re-read every tick
 * ({@link #dashVelocity}); each tick every mob within {@code touch_radius} of the segment the body moved that tick, that
 * this run has not struck, is touched once ({@link #touched}), for {@link #damage}.
 *
 * <p><b>THE HOLD (X8).</b> During the DASH only, the sentry's burst fires nothing ({@link #burstOnHold}, read by
 * {@code SummonSentry.burst}'s hold argument).
 */
public final class SummonTrain {

    private SummonTrain() {}

    /**
     * X4: a ridden left click's answer. PASS: he does not ride this body, or its ride authors no train (the click goes on to
     * the fireball's, and so to the Mark). NOT_CARRIED: the cast carried no Blaze Train (paper passes it on, so the
     * fireball's own answer decides it). BUSY: a charge or a dash is running (consumed). REFUSED: on its cooldown (consumed,
     * one line). START: the charge begins.
     */
    public enum Click { PASS, NOT_CARRIED, BUSY, REFUSED, START }

    public static Click click(boolean ridesThisBody, Optional<SummonDefinition.Train> train, boolean carried,
                              boolean running, long remaining) {
        if (!ridesThisBody || train.isEmpty()) return Click.PASS;
        if (!carried) return Click.NOT_CARRIED;
        if (running) return Click.BUSY;
        if (remaining > 0) return Click.REFUSED;
        return Click.START;
    }

    /** X4: where a run is at a tick. */
    public enum Phase { CHARGE, DASH, DONE }

    /**
     * ONE RUN, from the click to its end: the click's tick, its two lengths (copied from the summon file at the click), the
     * mobs it has struck, whether its dash has begun (so the dash's start is traced once), and where the body was at the
     * last tick the dash looked (its next segment's start; null before the dash). An immutable value: the store replaces it.
     */
    public record Run(long clickTick, int chargeTicks, int dashTicks, Set<UUID> struck, boolean dashBegun, Vec3 last) {
        public Run {
            struck = Set.copyOf(struck);
        }

        /** This run with its dash begun at {@code at}. */
        public Run dashFrom(Vec3 at) {
            return new Run(clickTick, chargeTicks, dashTicks, struck, true, at);
        }

        /** This run after a tick of the dash: the body now at {@code at}, and {@code newly} struck. */
        public Run moved(Vec3 at, Collection<UUID> newly) {
            Set<UUID> all = new HashSet<>(struck);
            all.addAll(newly);
            return new Run(clickTick, chargeTicks, dashTicks, all, dashBegun, at);
        }
    }

    /** X4: a run that starts at the click, nothing struck. */
    public static Run start(long now, SummonDefinition.Train train) {
        return new Run(now, train.chargeTicks(), train.dashTicks(), Set.of(), false, null);
    }

    /** X4: the CHARGE until {@code charge_ticks} after the click, then the DASH for {@code dash_ticks}, then DONE. */
    public static Phase phase(Run run, long now) {
        long dashAt = run.clickTick() + run.chargeTicks();
        if (now < dashAt) return Phase.CHARGE;
        if (now < dashAt + run.dashTicks()) return Phase.DASH;
        return Phase.DONE;
    }

    /** X8: the burst is on hold while a run is in its DASH, and at no other time. */
    public static boolean burstOnHold(Optional<Run> run, long now) {
        return run.isPresent() && phase(run.get(), now) == Phase.DASH;
    }

    /**
     * A1 (the seat's amendment 1, 2026-12-22): a run a REMOVAL dropped (death, kill, dismiss, recast, his death, quit or world
     * change, server stop) writes one train-end line when it was still CHARGING or DASHING; a DONE one (its tick had not yet
     * ended it) and an absent one write none.
     */
    public static boolean writesOnRemoval(Optional<Run> dropped, long now) {
        return dropped.isPresent() && phase(dropped.get(), now) != Phase.DONE;
    }

    /**
     * A2 (the seat's amendment 1, 2026-12-22): a dismount that ended a run in its DASH stops the body dead, y included; at
     * any other time (no run, a charge, a done run) the dismount keeps the body's vertical speed, as before.
     */
    public static boolean stopsDead(Optional<Run> ended, long now) {
        return ended.isPresent() && phase(ended.get(), now) == Phase.DASH;
    }

    /** X6: one tick of the dash, blocks a tick: his look ({@link SummonSentry#look}, the fireball's) x speed / 20. */
    public static Vec3 dashVelocity(double yawDegrees, double pitchDegrees, double speedPerSecond) {
        return SummonSentry.look(yawDegrees, pitchDegrees).scale(speedPerSecond / SummonRide.TICKS_PER_SECOND);
    }

    /** X7: how far {@code p} is from the segment {@code a} to {@code b} (the nearest point on it, ends included). */
    public static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSquared();
        double t = len2 < 1e-12 ? 0.0 : Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / len2));
        Vec3 nearest = a.add(ab.scale(t));
        return Math.sqrt(p.distanceSquared(nearest));
    }

    /**
     * X7, WHO ONE TICK TOUCHES: each body in {@code near} within {@code radius} of the segment {@code from} to {@code to}
     * (its feet, as the player dash's line measures), that this run has not struck ({@code struck}), and that a summon's
     * hit may harm by the fireball's own rules ({@link SummonFireball#mayHit}: never its own body, a player, a summon or a
     * passive body). In {@code near}'s order, each once. Consecutive ticks share their ends, so no gap opens at speed.
     */
    public static List<Combatant> touched(Vec3 from, Vec3 to, double radius, Collection<Combatant> near, UUID bodyId,
                                          Set<UUID> struck) {
        List<Combatant> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>(struck);
        for (Combatant c : near) {
            if (!SummonFireball.mayHit(c, bodyId)) continue;
            if (distanceToSegment(c.state().position(), from, to) > radius) continue;
            if (!seen.add(c.id())) continue;
            out.add(c);
        }
        return out;
    }

    /**
     * X7, HOW MUCH ONE TOUCH DEALS: Blaze Train's value at its level, read at the cast ({@link SummonEnchants.AtCast#train}),
     * scaled as the fireball is ({@link SummonFireball#damage}): x the cast score / 100, x the cast's Empower. Mark's
     * percent is added on the ordered mob by the caller ({@code SummonMarks.sent}), as on every summon hit.
     */
    public static double damage(SummonStore.Summon summon) {
        return SummonEnchants.damage(GearScore.scaledDamage(summon.enchants().train(), summon.score()),
                summon.enchants().empower());
    }
}
