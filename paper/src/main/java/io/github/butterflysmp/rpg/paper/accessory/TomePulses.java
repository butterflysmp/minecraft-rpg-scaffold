package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions.EnchantedSlot;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * RADIANT PULSE'S CLOCK AND ITS WIRING (the Healing Tome reworked into enchants, the seat's T2 to T5, 2026-12-01). The
 * decision is core's ({@link RadiantPulse#decide}); the terms are {@link RadiantPulseTerms}'s, read from ONE worn item's
 * levels; this class decides WHEN, gathers who is near on the wearer's thread, and applies each heal on its target's
 * thread.
 *
 * <h2>When it runs: exactly while a worn item's Radiant Pulse is active (the tome's H3, kept)</h2>
 *
 * {@code PlayerHealthSystem}'s reconcile pass reads the player's accessories ONCE and hands this the contributing slots'
 * behaviour-enchant levels ({@link #reconcile}). Nothing here reads a slot. At each pulse the pulse asks the SAME function
 * again ({@code contributions}), so a pulse due between an unequip and the next pass does not fire, and the levels are
 * the ones the item holds at that moment (T2).
 *
 * <h2>The clock: the tome's timer rule, KEPT (T5)</h2>
 *
 * <ul>
 *   <li><b>The anchor</b> is the reconcile pass that first sees the pulse active (an equip, a login, a class change to
 *       mage, a respawn); it lands up to 4 ticks after the act ({@code PlayerHealthSystem}'s 5-tick period).
 *   <li><b>A step every interval from the anchor</b>, the first one interval out ({@link RepeatingTask#start}), WHETHER OR
 *       NOT anyone is hurt. A step that finds no hurt ally heals nobody and writes nothing; so the first heal after someone
 *       is hurt comes at the next step, 1 to interval ticks later. The clock never waits for a wound and never restarts
 *       on one.
 *   <li><b>It stops at once</b> when the pass or the step sees it inactive, on quit ({@link #onQuit}), and on death (an
 *       {@link EntityTaskTarget} is inactive while dead). A later start is a new task, one interval out.
 *   <li><b>A CHANGED INTERVAL (Pulsar raised, another tome worn) applies from the step AFTER the one already due</b> (CC'S
 *       CALL, T5): the step that reads a new interval pulses at its own tick as scheduled, then ends its task and starts
 *       one at the new interval in the same tick. So the next step is exactly the new interval after that pulse: no step
 *       is doubled (one task at a time) and none is skipped (the replacement is armed in the tick the old one ended).
 * </ul>
 *
 * <h2>The heal (T4)</h2>
 *
 * Through {@link CombatantStats#heal}, the engine's one heal path, which already holds a SUMMON's health beside a
 * player's (READ: {@code SummonService.spawn} bootstraps the body's health in the same store, and its damage goes through
 * {@code stats.damage}), with the WEARER as the dealer. The wearer is healed inline (this is his thread); every other body
 * on its own thread through {@code scheduler.onEntity}. Each application re-reads the target: dead, untracked, or (for a
 * summon) no longer owned is skipped, and the amount is never more than it misses then. No mana. Chronos never touches the
 * interval.
 *
 * <p><b>A summon is a body the summon store OWNS</b> ({@link SummonStore#owns}): every owner in it is a player, because a
 * summon is placed only by a player's cast ({@code SummonService.cast}). A tagged body the store no longer owns is an
 * orphan awaiting the sweep and is treated as a mob.
 */
public final class TomePulses {

    private final Scheduler scheduler;
    private final CombatantStats stats;
    private final SummonStore summons;
    private final Function<String, Optional<EnchantDefinition>> enchants;
    private final Logger log;
    private final BooleanSupplier trace;
    private final IntSupplier tick;
    /** The pulse-time re-check: {@code PlayerHealthSystem}'s own reading of a player's accessories. */
    private final Function<UUID, AccessoryContributions> contributions;

    private record Running(TaskHandle task, String accessoryId, int intervalTicks) {}

    private final Map<UUID, Running> running = new ConcurrentHashMap<>();

    public TomePulses(Scheduler scheduler, CombatantStats stats, SummonStore summons,
                      Function<String, Optional<EnchantDefinition>> enchants, Logger log, BooleanSupplier trace,
                      IntSupplier tick, Function<UUID, AccessoryContributions> contributions) {
        this.scheduler = scheduler;
        this.stats = stats;
        this.summons = summons;
        this.enchants = enchants;
        this.log = log;
        this.trace = trace;
        this.tick = tick;
        this.contributions = contributions;
        // A5 until bound: NO PARTY, him and his own summons (a summon is its owner, through the store this already holds).
        this.allegiance = (a, b) -> {
            if (a == null || b == null) return false;
            UUID x = summons.of(a).map(SummonStore.Summon::owner).orElse(a);
            UUID y = summons.of(b).map(SummonStore.Summon::owner).orElse(b);
            return x.equals(y);
        };
    }

    /** A5 (the seat, 2026-12-02): who the pulse may heal. {@code RpgPlugin} binds the one party-aware port at enable. */
    private volatile io.github.butterflysmp.rpg.core.party.Allegiance allegiance;

    public void bindAllegiance(io.github.butterflysmp.rpg.core.party.Allegiance allegiance) {
        this.allegiance = java.util.Objects.requireNonNull(allegiance);
    }

    /** One worn item's active Radiant Pulse: its slot, its accessory, and its resolved terms. */
    record Found(int slot, String accessoryId, RadiantPulseTerms.Resolved pulse) {}

    /** The first contributing item whose Radiant Pulse is active, if any, read from that item's own levels (T2). */
    static Optional<Found> pulseOf(List<EnchantedSlot> slots, Function<String, Optional<EnchantDefinition>> enchants) {
        for (EnchantedSlot s : slots) {
            Optional<RadiantPulseTerms.Resolved> r = RadiantPulseTerms.of(s.levelsById(), enchants);
            if (r.isPresent()) return Optional.of(new Found(s.slot(), s.accessoryId(), r.get()));
        }
        return Optional.empty();
    }

    /**
     * Called by the reconcile pass, on the player's thread, with what its one reading found. Starts his clock when a pulse
     * is active and none runs; stops it when none is active.
     */
    public void reconcile(Player player, List<EnchantedSlot> slots) {
        UUID id = player.getUniqueId();
        Optional<Found> pulse = pulseOf(slots, enchants);
        Running current = running.get(id);
        if (pulse.isEmpty() || player.isDead()) {
            if (current != null) stop(id, "inactive");
            return;
        }
        if (current != null && current.task().isRunning()) return;
        start(player, pulse.get());
    }

    /** Quit: stop his clock and forget it. */
    public void onQuit(UUID id) {
        stop(id, "quit");
    }

    /** Is a pulse clock running for this player? For the selftest's probes and the wiring test. */
    public boolean runs(UUID id) {
        Running r = running.get(id);
        return r != null && r.task().isRunning();
    }

    private void stop(UUID id, String why) {
        Running r = running.remove(id);
        if (r == null) return;
        r.task().cancel();
        if (trace.getAsBoolean()) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            log.info(stopLine(p == null ? id.toString() : p.getName(), why, tick.getAsInt()));
        }
    }

    private void start(Player player, Found found) {
        UUID id = player.getUniqueId();
        int interval = found.pulse().terms().intervalTicks();
        EntityTaskTarget target = new EntityTaskTarget(player, scheduler, log);
        Running[] self = new Running[1];
        Found[] restartWith = new Found[1];
        TaskHandle task = RepeatingTask.start(target, interval, "tome-pulse", () -> {
            // THE PULSE-TIME RE-CHECK, through the reconcile's own function: inactive now is no pulse, and the end.
            Optional<Found> still = pulseOf(contributions.apply(id).enchantedSlots(), enchants);
            if (still.isEmpty()) return false;
            pulse(player, still.get());
            // T5: a changed interval applies from the NEXT step; this one has just pulsed on time.
            if (still.get().pulse().terms().intervalTicks() != interval) {
                restartWith[0] = still.get();
                return false;
            }
            return true;
        }, () -> {
            // The task ended ITSELF (the re-check found it inactive, he died, or the interval changed): logged here. A stop()
            // already removed its entry before cancelling, so this remove fails and that stop is logged once, by stop().
            if (running.remove(id, self[0])) {
                if (trace.getAsBoolean()) {
                    log.info(stopLine(player.getName(), restartWith[0] != null ? "interval" : "ended", tick.getAsInt()));
                }
                if (restartWith[0] != null) start(player, restartWith[0]);
            }
        });
        self[0] = new Running(task, found.accessoryId(), interval);
        running.put(id, self[0]);
        if (trace.getAsBoolean()) {
            log.info(startLine(player.getName(), found.accessoryId(), found.slot(), interval, tick.getAsInt()));
        }
    }

    // ---- T5's trace (under /rpg mobtrace) ----

    static String startLine(String player, String accessory, int slot, int interval, int tick) {
        return "PULSE start player=" + player + " accessory=" + accessory + " slot=" + slot + " interval=" + interval
                + " tick=" + tick;
    }

    static String stopLine(String player, String reason, int tick) {
        return "PULSE stop player=" + player + " reason=" + reason + " tick=" + tick;
    }

    /** Written once per step that heals someone; a step with no hurt ally writes nothing. */
    static String fireLine(String player, RadiantPulse.Terms t, int healed, int tick) {
        return "PULSE fire player=" + player + " interval=" + t.intervalTicks() + " ally=" + t.allyHeal() + " self="
                + t.selfHeal() + " healed=" + healed + " tick=" + tick;
    }

    /** One line per body healed, read at the heal on the body's own thread. */
    static String healLine(String target, RadiantPulse.HealKind kind, double amount, double before, double after, int tick) {
        return String.format(Locale.ROOT, "PULSE heal target=%s kind=%s amount=%.3f before=%.3f after=%.3f tick=%d", target,
                kind.token(), amount, before, after, tick);
    }

    /** One step, on the wearer's thread. */
    private void pulse(Player wearer, Found found) {
        UUID wearerId = wearer.getUniqueId();
        RadiantPulse.Terms terms = found.pulse().terms();
        EnchantBehaviour.RadiantPulse spec = found.pulse().spec();
        Location feet = wearer.getLocation();
        String world = wearer.getWorld().getName();
        List<RadiantPulse.Candidate> nearby = new ArrayList<>();
        Map<UUID, LivingEntity> bodies = new HashMap<>();
        nearby.add(candidate(wearer));
        bodies.put(wearerId, wearer);
        double r = spec.radius();
        for (Entity e : wearer.getWorld().getNearbyEntities(feet, r, r, r)) {
            if (!(e instanceof LivingEntity living) || e.getUniqueId().equals(wearerId)) continue;
            nearby.add(candidate(living));
            bodies.put(living.getUniqueId(), living);
        }
        RadiantPulse.Decision d = RadiantPulse.decide(terms, r, wearerId, world, vec(feet), allegiance, nearby);
        if (!d.fires()) return;   // nobody hurt: no heal, no line
        if (trace.getAsBoolean()) log.info(fireLine(wearer.getName(), terms, d.heals().size(), tick.getAsInt()));
        for (RadiantPulse.Heal h : d.heals()) {
            LivingEntity body = bodies.get(h.id());
            if (body == null) continue;
            if (body == wearer) {
                apply(body, wearerId, h, spec);   // his own thread: now
            } else {
                scheduler.onEntity(body, () -> apply(body, wearerId, h, spec));   // the body's own thread
            }
        }
    }

    /** Heal one body, on its own thread: re-read, never past max, never the dead, never an orphaned summon; then the look. */
    private void apply(LivingEntity target, UUID wearerId, RadiantPulse.Heal h, EnchantBehaviour.RadiantPulse spec) {
        UUID id = target.getUniqueId();
        if (!target.isValid() || target.isDead() || !stats.tracks(id)) return;
        if (h.kind() == RadiantPulse.HealKind.SUMMON && !summons.owns(id)) return;
        double before = stats.current(id);
        if (before <= 0) return;
        double amount = Math.min(h.amount(), stats.max(id) - before);
        if (amount <= 0) return;
        stats.heal(id, amount, wearerId, true);
        double after = stats.current(id);
        if (trace.getAsBoolean()) log.info(healLine(target.getName(), h.kind(), amount, before, after, tick.getAsInt()));
        feedback(target, spec);
    }

    /**
     * The look on each body healed (H9, SEAT PLACEHOLDER 2026-11-26, the old game's; declared now in radiant_pulse.yml's
     * block): the particles and one heart on the body, and the sound to a healed PLAYER only (a summon hears nothing; CC'S
     * CALL). Logged under trace so a gate can read that it fired.
     */
    private void feedback(LivingEntity target, EnchantBehaviour.RadiantPulse spec) {
        Location at = target.getLocation().add(0, 1.0, 0);
        if (spec.particle() != null) {
            target.getWorld().spawnParticle(particle(spec.particle()), at, spec.particleCount(), 0.4, 0.5, 0.4, 0.0, null, true);
        }
        if (spec.heartParticle() != null) {
            target.getWorld().spawnParticle(particle(spec.heartParticle()), at.clone().add(0, 1.2, 0), 1, 0, 0, 0, 0.0, null, true);
        }
        boolean sound = spec.sound() != null && target instanceof Player;
        if (sound) ((Player) target).playSound(target.getLocation(), spec.sound(), 0.6f, 1.2f);
        if (trace.getAsBoolean()) {
            log.info("PULSE look target=" + target.getName() + " particle=" + spec.particle() + "x" + spec.particleCount()
                    + " heart=" + spec.heartParticle() + " sound=" + (sound ? spec.sound() : "none"));
        }
    }

    private static Particle particle(String name) {
        return Particle.valueOf(name.toUpperCase(Locale.ROOT));   // checked at load (EnchantLoader)
    }

    /** One body as the decision sees it. Health is the store's, as the stats sheet reads it; untracked is not alive. */
    private RadiantPulse.Candidate candidate(LivingEntity e) {
        UUID id = e.getUniqueId();
        boolean tracked = stats.tracks(id);
        boolean spectator = e instanceof Player p && p.getGameMode() == GameMode.SPECTATOR;
        return new RadiantPulse.Candidate(id, e.getName(), kindOf(e), e.getWorld().getName(), vec(e.getLocation()),
                tracked && e.isValid() && !e.isDead(), spectator,
                tracked ? stats.current(id) : 0.0, tracked ? stats.max(id) : 0.0);
    }

    private RadiantPulse.Kind kindOf(LivingEntity e) {
        if (e instanceof Player) return RadiantPulse.Kind.PLAYER;
        if (e instanceof ArmorStand) return RadiantPulse.Kind.ARMOR_STAND;
        if (summons.owns(e.getUniqueId())) return RadiantPulse.Kind.SUMMON;
        return RadiantPulse.Kind.MOB;
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
