package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.weapon.GearScore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * WHO OWNS WHICH SUMMON BODY (D6, D7; the seat's 3b, 2026-11-24). Never saved: it lives in memory, and every body it
 * owns is removed at stop. One summon per owner per WEAPON ID until summon copies (Ben, 2026-12-20); since then one per
 * owner per ITEM ({@link #slot}: the weapon id and the casting item's hidden id), and one per set key as before. A body is "owned" exactly while its record is here: the
 * orphan sweep and the backstop remove any tagged body that is not.
 *
 * <p>Thread-safe by {@code synchronized}: a summon is placed on the caster's thread and removed on the body's.
 */
public final class SummonStore {

    /**
     * One live summon. {@code health} and {@code damage} are D3's: authored x score / 100, the score READ AT THE CAST and
     * fixed for the summon's life ({@link GearScore#scaledDamage}, the same formula a weapon's damage uses). Since the
     * summoner enchants (2026-12-08, E2 and T2) each is then multiplied ONCE by the percent its weapon carried at the cast
     * ({@link SummonEnchants}), and {@code enchants} keeps those percents beside the score and element (C2).
     */
    public record Summon(UUID owner, String weaponId, UUID body, String summonId, int score, double health,
                         double damage, double authoredDamage, String element,   // element: the WEAPON's (E1)
                         SummonEnchants.AtCast enchants, boolean canBeHurt, String itemId) {

        // SUMMON COPIES (2026-12-20): weaponId stays the KIND (every trace, the dismiss rule and the selftest read it);
        // itemId is the hidden id of the ITEM that cast it ("" for none: a set's summon, which no item casts).
        public Summon {
            if (enchants == null) throw new IllegalArgumentException("a summon's enchants are NONE or a value, never null");
            if (itemId == null) throw new IllegalArgumentException("a summon's item id is \"\" or a value, never null");
        }

        /** A summon no item cast (every summon before summon copies, and a set's): its item id is {@code ""}. */
        public Summon(UUID owner, String weaponId, UUID body, String summonId, int score, double health, double damage,
                      double authoredDamage, String element, SummonEnchants.AtCast enchants, boolean canBeHurt) {
            this(owner, weaponId, body, summonId, score, health, damage, authoredDamage, element, enchants, canBeHurt, "");
        }

        /** This summon, cast by the item with this id. */
        public Summon withItem(String item) {
            return new Summon(owner, weaponId, body, summonId, score, health, damage, authoredDamage, element, enchants,
                    canBeHurt, item);
        }

        /**
         * A summon that can be hurt: every weapon's summon (every summon before the Voidren set, 2026-12-19). Only a set
         * bonus entry that declares {@code can_be_hurt: false} makes one that cannot ({@link SetSummon#refusesHurt}).
         */
        public Summon(UUID owner, String weaponId, UUID body, String summonId, int score, double health, double damage,
                      double authoredDamage, String element, SummonEnchants.AtCast enchants) {
            this(owner, weaponId, body, summonId, score, health, damage, authoredDamage, element, enchants, true);
        }

        /** A summon cast with no enchants (every summon before 2026-12-08). */
        public Summon(UUID owner, String weaponId, UUID body, String summonId, int score, double health, double damage,
                      double authoredDamage, String element) {
            this(owner, weaponId, body, summonId, score, health, damage, authoredDamage, element, SummonEnchants.AtCast.NONE);
        }

        /** A cast from a weapon carrying no summoner enchant. */
        public static Summon cast(UUID owner, String weaponId, UUID body, SummonDefinition def, int score, String element) {
            return cast(owner, weaponId, body, def, score, element, SummonEnchants.AtCast.NONE);
        }

        /**
         * THE CAST (D3, and C2/E2/T2 since 2026-12-08): the score clamped, then each figure scaled by it, then multiplied
         * once by the weapon's summoner enchants as read at this cast.
         */
        public static Summon cast(UUID owner, String weaponId, UUID body, SummonDefinition def, int score, String element,
                                  SummonEnchants.AtCast enchants) {
            return cast(owner, weaponId, body, def, score, element, enchants, true);
        }

        /**
         * THE ONE SCALING, for a weapon's cast and a set's kept summon alike (the Voidren set's V4, 2026-12-19): a set keeps
         * its summon through this with {@link SummonEnchants.AtCast#NONE} (no enchant reaches it) and its entry's
         * {@code canBeHurt}.
         */
        public static Summon cast(UUID owner, String weaponId, UUID body, SummonDefinition def, int score, String element,
                                  SummonEnchants.AtCast enchants, boolean canBeHurt) {
            int used = GearScore.clamp(score);   // READ: scaledDamage clamps the score (MIN 100); keep the one used
            return new Summon(owner, weaponId, body, def.id(), used,
                    SummonEnchants.health(GearScore.scaledDamage(def.health(), used), enchants.thickSkin()),
                    SummonEnchants.damage(GearScore.scaledDamage(def.damage(), used), enchants.empower()),
                    def.damage(), element, enchants, canBeHurt);
        }
    }

    private final Map<UUID, Summon> byBody = new LinkedHashMap<>();
    /**
     * His bodies by SLOT ({@link #slot}), OLDEST PLACED FIRST: a {@code LinkedHashMap} keeps the order its keys went in,
     * and {@link #place} removes a slot's key before it puts it back, so a recast moves to the newest place.
     */
    private final Map<UUID, Map<String, UUID>> byOwner = new HashMap<>();

    /**
     * THE STORE KEY OF ONE SUMMON (summon copies, 2026-12-20): the weapon id alone when no item cast it (a set's key,
     * {@code armorset:<tier>}, exactly as before), else the weapon id and the item's id. A weapon id is never a set key and
     * holds no {@code #}, so no two kinds of key meet.
     */
    static String slot(String weaponId, String itemId) {
        return itemId.isEmpty() ? weaponId : weaponId + "#" + itemId;
    }

    private static String slot(Summon s) {
        return slot(s.weaponId(), s.itemId());
    }
    /** D5: a summon's DIRECTED target (set only by the left click), by body; gone with the body. */
    private final Map<UUID, UUID> directed = new HashMap<>();

    /** R3: the guard's HELD target and its tier (G7, 2026-11-26), by body, published by the goal each tick; gone with the body. */
    private final Map<UUID, SummonGuard.Held> current = new HashMap<>();

    /**
     * THE BITE CLOCK (the seat's B5, 2026-12-08): the tick of each body's last bite, ONE per body, shared by its own bites
     * and the saddle's (R10). Its period is the guard's {@code attack_cadence_ticks} (Ben: "2s same as the bone whistle's
     * cooldown while riding"). Gone with the body ({@link #forget}), so the map is bounded by the owned bodies.
     */
    private final Map<UUID, Long> lastBite = new HashMap<>();

    /**
     * THE LEAP CLOCK (the seat's L4, 2026-12-08): the tick of each body's last LAUNCH, ONE per body, still written by its own
     * leaps and the saddle's jump alike. Since W1 (2026-12-17, Ben: "Remove the cooldown on the jump while riding") only the
     * wolf's OWN leap waits on its period, the leap block's {@code cooldown_ticks}; the saddle's jump never does.
     */
    private final Map<UUID, Long> lastLeap = new HashMap<>();

    /**
     * THE BURST CLOCK (the seat's brief "K", K3, 2026-12-17; Ben: "Same numbers ridden or not, as the wolf's bite is"): the
     * tick each body's last burst BEGAN, ONE per body, the sentry goal's (until 2026-12-19 shared with the saddle's, now
     * gone). A burst may begin only {@code burst_every_ticks} after the last began. Until K3 this was the goal's
     * private {@code lastStart}. Gone with the body ({@link #forget}).
     */
    private final Map<UUID, Long> lastBurst = new HashMap<>();
    // 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B4 and B5): the saddle's burst is gone, so the goal's
    // bursts alone start this clock, ridden or not.

    /**
     * THE FIREBALL CLOCK (the seat's brief for the Blaze Lantern's polish, B5, 2026-12-19; Ben: "5 seconds, no mana"): the
     * tick each body last threw its ridden fireball, ONE per body, its OWN: it never reads or writes the burst clock above.
     * Gone with the body ({@link #forget}), so the map is bounded by the owned bodies.
     */
    private final Map<UUID, Long> lastFireball = new HashMap<>();

    /**
     * X4 AND X9 (the seat's brief of 2026-12-22): THE BLAZE TRAIN'S CLOCK, the tick each body's last train was CLICKED
     * (its cooldown runs from the click: SEAT PLACEHOLDER 2026-12-22), its own beside the fireball's; and each body's
     * RUNNING train, at most one ({@link SummonTrain.Run}). Both gone with the body ({@link #forget}) and at
     * {@link #removeAll}; a run also ends through {@link #trainEnded}, the one door every end goes through.
     */
    private final Map<UUID, Long> lastTrain = new HashMap<>();
    private final Map<UUID, SummonTrain.Run> trains = new HashMap<>();
    /** A1 (2026-12-22): a running train a removal dropped, until that removal takes it ({@link #takeDroppedTrain}). */
    private final Map<UUID, SummonTrain.Run> trainsDropped = new HashMap<>();

    /** L4: the bodies whose leap flight is running now (from the launch to its end). */
    private final Set<UUID> flights = new HashSet<>();

    /**
     * THE RIDES (the seat's R2, R5, R11, 2026-12-08): who rides which body, the ride's serial, and his keys' latest
     * snapshot, keyed by the RIDER. {@code riderOf} is the same pairs keyed by the body. Both go with the body
     * ({@link #forget}) and at his dismount and quit ({@link #dismounted}), so neither outlives a ride.
     */
    private final Map<UUID, Riding> rides = new HashMap<>();
    private final Map<UUID, UUID> riderOf = new HashMap<>();
    private long rideSerial;

    /** One ride: the body he is on, its serial (a new mount is a new serial), and his latest keys (R5). */
    public record Riding(UUID body, long serial, SummonRide.Input input) { }

    /**
     * R12: the reason OUR path is ejecting him, set just before the eject and taken by the dismount listener, which the
     * eject raises synchronously. The ejecting path takes whatever is left after, so nothing outlives the call.
     */
    private final Map<UUID, SummonRide.Dismount> ejecting = new HashMap<>();

    /** Every per-body entry of one body, dropped at once: the ONE place a body is forgotten, so no map can outlive it. */
    // ------------------------------------------------------------------------------------------------ the hive's bees

    /**
     * THE BEES ARE FREE (the Beehive's B4, 2026-12-22; Ben: "Hive takes the slot, bees are free"). A bee is OWNED (it is in
     * {@link #byBody}, so the bite clock, the order, the probe, the death hook and the backstop all work on it as on any
     * summon) but it is NEVER in {@link #byOwner}, the map {@link #live} and {@link #liveWeapons} read, so no cap counts
     * one, refuses for one or replaces one. These three maps say whose it is instead:
     * <ul>
     *   <li>{@code bees}: his bees, in the order they were placed;</li>
     *   <li>{@code hiveOf}: a bee to the hive that made it, while that hive stands (dropped at the hive's end);</li>
     *   <li>{@code lingerUntil}: a bee whose hive has ended, to the tick it leaves (B6).</li>
     * </ul>
     * {@code hives} is every hive standing, to its bees' linger in ticks (B6), so the end of a hive knows it.
     */
    private final Map<UUID, Set<UUID>> bees = new HashMap<>();
    private final Map<UUID, UUID> hiveOf = new HashMap<>();
    private final Map<UUID, Long> lingerUntil = new HashMap<>();
    private final Map<UUID, Integer> hives = new HashMap<>();
    private final Map<UUID, java.util.function.IntConsumer> releases = new HashMap<>();   // T2: a standing hive's release
    private final Map<UUID, UUID> hiveOrders = new HashMap<>();   // A4: an ended hive's order, until its release took it

    /** A hive was placed: it makes bees, which linger {@code lingerTicks} after it ends. Only an owned body. */
    public synchronized boolean markHive(UUID hive, int lingerTicks) {
        return markHive(hive, lingerTicks, null);
    }

    /**
     * T2 (u7/bg-territorial): the same, with what the hive does to RELEASE bees when it ends ({@code release} takes how
     * many; null releases none). The adapter's closure holds what a bee is made with; the store only keeps it until the
     * hive ends ({@link #releaseOf}, then {@link #hiveEnded} forgets it). A {@code java.util.function.IntConsumer} is a
     * plain-Java "take one int, return nothing" function, so core still names no server type.
     */
    public synchronized boolean markHive(UUID hive, int lingerTicks, java.util.function.IntConsumer release) {
        if (!byBody.containsKey(hive)) return false;
        hives.put(hive, lingerTicks);
        if (release != null) releases.put(hive, release);
        return true;
    }

    /** T2: what this standing hive does to release bees, read by the removal BEFORE {@link #hiveEnded} forgets it. */
    public synchronized Optional<java.util.function.IntConsumer> releaseOf(UUID hive) {
        return hives.containsKey(hive) ? Optional.ofNullable(releases.get(hive)) : Optional.empty();
    }

    /**
     * T3 (u7/bg-territorial): own a RELEASED bee, free of every slot, already lingering: its hive has ended, so it guards
     * no hive, follows him, and leaves at {@code until} (B6). False, and nothing owned, for a body already owned.
     */
    public synchronized boolean placeLingering(Summon bee, long until) {
        return placeLingering(bee, until, null);
    }

    /**
     * A4 (the seat's Beehive amendment 1, 2026-12-22): the same, and the released bee takes {@code order} (the hive's
     * left-click order as it ended, {@link #endedOrderOf}; null for none).
     */
    public synchronized boolean placeLingering(Summon bee, long until, UUID order) {
        if (byBody.containsKey(bee.body())) return false;
        byBody.put(bee.body(), bee);
        bees.computeIfAbsent(bee.owner(), k -> new LinkedHashSet<>()).add(bee.body());
        lingerUntil.put(bee.body(), until);
        if (order != null) directed.put(bee.body(), order);
        return true;
    }

    /**
     * A4: the left-click order that stood on this hive when the store let it go ({@link #remove} forgets every order of
     * the body), kept for its release; empty while it stands, for a hive with no order, and for any other body.
     */
    public synchronized Optional<UUID> endedOrderOf(UUID hive) {
        return Optional.ofNullable(hiveOrders.get(hive));
    }

    /** A4: the removal is done with this hive's order (its release, if any, has taken it). */
    public synchronized void forgetEndedOrder(UUID hive) {
        hiveOrders.remove(hive);
    }

    /** A bounded-map read for the tests: ended hives' orders still kept. */
    public synchronized int hiveOrders() {
        return hiveOrders.size();
    }

    public synchronized boolean isHive(UUID body) {
        return hives.containsKey(body);
    }

    /**
     * B1, B4: own a bee of this STANDING hive, free of every slot. It inherits the hive's order, if the hive has one (L1:
     * "bees produced later while the order lasts"). False, and nothing owned, when the hive is not standing.
     */
    public synchronized boolean placeFree(Summon bee, UUID hive) {
        if (!hives.containsKey(hive) || byBody.containsKey(bee.body())) return false;
        byBody.put(bee.body(), bee);
        bees.computeIfAbsent(bee.owner(), k -> new LinkedHashSet<>()).add(bee.body());
        hiveOf.put(bee.body(), hive);
        UUID order = directed.get(hive);
        if (order != null) directed.put(bee.body(), order);
        return true;
    }

    /** His living bees made by this weapon's copy (its hive standing or ended), oldest first. */
    public synchronized List<UUID> bees(UUID owner, String weaponId, String itemId) {
        Set<UUID> his = bees.get(owner);
        if (his == null) return List.of();
        List<UUID> out = new ArrayList<>();
        for (UUID b : his) {
            Summon s = byBody.get(b);
            if (s != null && s.weaponId().equals(weaponId) && s.itemId().equals(itemId)) out.add(b);
        }
        return List.copyOf(out);
    }

    /**
     * L1 (Ben: "Sends every bee at a mob"): the order goes to EVERY living bee of this copy's hive, and to the hive itself
     * when it stands ({@code hive} may be null), so a bee made while the order lasts takes it ({@link #placeFree}). Returns
     * how many bees took it; with none, nobody is ordered (the hive neither), and the click charges nothing.
     */
    public synchronized int directBees(UUID owner, String weaponId, String itemId, UUID hive, UUID target) {
        List<UUID> his = bees(owner, weaponId, itemId);
        if (his.isEmpty()) return 0;
        for (UUID b : his) directed.put(b, target);
        if (hive != null && hives.containsKey(hive)) directed.put(hive, target);
        return his.size();
    }

    /** The living bees of this hive, while it stands. */
    public synchronized List<UUID> beesOf(UUID hive) {
        List<UUID> out = new ArrayList<>();
        for (Map.Entry<UUID, UUID> e : hiveOf.entrySet()) if (e.getValue().equals(hive)) out.add(e.getKey());
        return List.copyOf(out);
    }

    /** The hive this bee guards, while it stands; empty once it has ended (or for any other body). */
    public synchronized Optional<UUID> hiveOf(UUID bee) {
        return Optional.ofNullable(hiveOf.get(bee));
    }

    /** B6: the tick this bee leaves, once its hive has ended; empty while it stands (or for any other body). */
    public synchronized java.util.OptionalLong lingerUntil(UUID bee) {
        Long t = lingerUntil.get(bee);
        return t == null ? java.util.OptionalLong.empty() : java.util.OptionalLong.of(t);
    }

    /**
     * B6, B7: THE HIVE ENDED (called by the removal, after the store let the hive go). Its bees stop guarding it. With
     * {@code linger} ({@link SummonHive#fate} said LINGER), each starts its timer, {@code now} + the hive's linger, and the
     * list is empty; without, the list is every bee, which the caller removes. A body that was no hive: empty, nothing done.
     */
    public synchronized List<UUID> hiveEnded(UUID hive, boolean linger, long now) {
        Integer ticks = hives.remove(hive);
        releases.remove(hive);   // T2: read already ({@link #releaseOf}), or never wanted
        if (ticks == null) return List.of();
        List<UUID> leave = new ArrayList<>();
        for (java.util.Iterator<Map.Entry<UUID, UUID>> it = hiveOf.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, UUID> e = it.next();
            if (!e.getValue().equals(hive)) continue;
            it.remove();
            if (linger) lingerUntil.put(e.getKey(), now + ticks); else leave.add(e.getKey());
        }
        return List.copyOf(leave);
    }

    /** Bounded-map reads for the tests: hives standing, bees owned, bees lingering. */
    public synchronized int hivesStanding() { return hives.size(); }

    public synchronized int beesOwned() {
        int n = 0;
        for (Set<UUID> s : bees.values()) n += s.size();
        return n;
    }

    public synchronized int beesLingering() { return lingerUntil.size(); }

    /** A bee left (any cause): every record of it as a bee goes. Its hive's record stays until the hive itself ends. */
    private void forgetBee(UUID body, UUID owner) {
        hiveOf.remove(body);
        lingerUntil.remove(body);
        Set<UUID> his = bees.get(owner);
        if (his != null) {
            his.remove(body);
            if (his.isEmpty()) bees.remove(owner);
        }
    }

    private void forget(UUID body) {
        UUID order = directed.remove(body);
        if (order != null && hives.containsKey(body)) hiveOrders.put(body, order);   // A4: a standing hive's order, kept
        current.remove(body);
        lastBite.remove(body);
        lastLeap.remove(body);
        lastBurst.remove(body);
        lastFireball.remove(body);
        lastTrain.remove(body);   // X9
        SummonTrain.Run dropped = trains.remove(body);
        if (dropped != null) trainsDropped.put(body, dropped);   // A1: handed to the removal, which writes its end
        flights.remove(body);
        UUID rider = riderOf.remove(body);
        if (rider != null) rides.remove(rider);
    }

    /**
     * B5: how many ticks remain before this body may bite again; 0 when it may. A body that never bit may bite now. The rule:
     * ready when {@code now - last >= cadence}, so a bite at 100 with cadence 40 allows the next at 140, not 139.
     */
    public synchronized long biteRemaining(UUID body, long now, int cadenceTicks) {
        Long last = lastBite.get(body);
        return last == null ? 0 : Math.max(0, last + cadenceTicks - now);
    }

    /** B5: this body bit at {@code now}. Only an owned body keeps a clock; false (and nothing kept) for any other. */
    public synchronized boolean bit(UUID body, long now) {
        if (!byBody.containsKey(body)) return false;
        lastBite.put(body, now);
        return true;
    }

    /** L4: ticks before this body may launch again; 0 when it may. Ready when {@code now - last >= cooldown}. */
    public synchronized long leapRemaining(UUID body, long now, int cooldownTicks) {
        Long last = lastLeap.get(body);
        return last == null ? 0 : Math.max(0, last + cooldownTicks - now);
    }

    /**
     * L4: this body launched at {@code now}; its flight is running. Only an owned body keeps a clock or a flight; false
     * (and nothing kept) for any other.
     */
    public synchronized boolean launched(UUID body, long now) {
        if (!byBody.containsKey(body)) return false;
        lastLeap.put(body, now);
        flights.add(body);
        return true;
    }

    /** L3: this body's flight ended (landed, time or removed). */
    public synchronized void landed(UUID body) {
        flights.remove(body);
    }

    /** L4 and L5: is this body's leap flight running? */
    public synchronized boolean inFlight(UUID body) {
        return flights.contains(body);
    }

    /** L4's bound, for its test: how many bodies have a leap clock. */
    public synchronized int leapClocks() {
        return lastLeap.size();
    }

    /** L4's bound, for its test: how many flights are running. */
    public synchronized int flightsRunning() {
        return flights.size();
    }

    /**
     * K3: the tick this body's last burst began (the sentry goal's; since 2026-12-19 no other kind of burst exists, the
     * saddle's being gone); {@link SummonSentry#NEVER} when it never burst, so the first
     * may begin at once. The goal hands this to {@link SummonSentry#burst} as its {@code lastStart}.
     */
    public synchronized long lastBurst(UUID body) {
        Long last = lastBurst.get(body);
        return last == null ? SummonSentry.NEVER : last;
    }

    // REMOVED 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): burstRemaining, which only the saddle's
    // burst asked. The goal reads the clock by lastBurst and SummonSentry.burst's own start rule, as before.

    /** K3: a burst began on this body at {@code now}. Only an owned body keeps a clock; false for any other. */
    public synchronized boolean burstBegan(UUID body, long now) {
        if (!byBody.containsKey(body)) return false;
        lastBurst.put(body, now);
        return true;
    }

    /**
     * B5: ticks before this body may throw its ridden fireball again; 0 when it may. A body that never threw may throw now.
     * Ready when {@code now - last >= cooldown}, so a throw at 1000 with cooldown 100 allows the next at 1100, not 1099.
     * Reads ONLY the fireball clock.
     */
    public synchronized long fireballRemaining(UUID body, long now, int cooldownTicks) {
        Long last = lastFireball.get(body);
        return last == null ? 0 : Math.max(0, last + cooldownTicks - now);
    }

    /** B5: this body threw its fireball at {@code now}. Only an owned body keeps a clock; false for any other. */
    public synchronized boolean fireballThrown(UUID body, long now) {
        if (!byBody.containsKey(body)) return false;
        lastFireball.put(body, now);
        return true;
    }

    /** X4: ticks before this body may start a Blaze Train again; 0 when it may. Ready when {@code now - click >= cooldown}. */
    public synchronized long trainRemaining(UUID body, long now, int cooldownTicks) {
        Long last = lastTrain.get(body);
        return last == null ? 0 : Math.max(0, last + cooldownTicks - now);
    }

    /** X4: a train began on this body at its run's click; its clock starts. Only an owned body keeps either; false for any other. */
    public synchronized boolean trainStarted(UUID body, SummonTrain.Run run) {
        if (!byBody.containsKey(body)) return false;
        lastTrain.put(body, run.clickTick());
        trains.put(body, run);
        return true;
    }

    /** X4: this body's running train, or none. */
    public synchronized Optional<SummonTrain.Run> train(UUID body) {
        return Optional.ofNullable(trains.get(body));
    }

    /** X7: the running train's next state; nothing when none is running (it ended first), so an end is never undone. */
    public synchronized boolean trainMoved(UUID body, SummonTrain.Run run) {
        if (!trains.containsKey(body)) return false;
        trains.put(body, run);
        return true;
    }

    /** X9: the running train ends, and is returned; empty when none was running. The clock stands. */
    public synchronized Optional<SummonTrain.Run> trainEnded(UUID body) {
        return Optional.ofNullable(trains.remove(body));
    }

    /**
     * A1: the run a removal dropped ({@link #forget}, {@link #removeAll}), taken ONCE by the removal that dropped it
     * ({@code SummonRemovals.discard}), so it writes its one train-end line with the removal's cause. A hand-off like
     * {@link #takeEjecting}: put by the store's removal, taken by the same call's discard, so nothing outlives the call.
     */
    public synchronized Optional<SummonTrain.Run> takeDroppedTrain(UUID body) {
        return Optional.ofNullable(trainsDropped.remove(body));
    }

    /** A1's bound, for its test: dropped runs not yet taken. */
    public synchronized int trainsDropped() {
        return trainsDropped.size();
    }

    /** X9's bounds, for its test: running trains, and train clocks. Never more than the owned bodies. */
    public synchronized int trainsRunning() {
        return trains.size();
    }

    public synchronized int trainClocks() {
        return lastTrain.size();
    }

    /** B5's bound, for its test: how many bodies have a fireball clock. Never more than the owned bodies. */
    public synchronized int fireballClocks() {
        return lastFireball.size();
    }

    /** K3's bound, for its test: how many bodies have a burst clock. Never more than the owned bodies. */
    public synchronized int burstClocks() {
        return lastBurst.size();
    }

    /** B5's bound, for its test: how many bodies have a bite clock. Never more than the owned bodies. */
    public synchronized int biteClocks() {
        return lastBite.size();
    }

    /** Own a body. If his summon of this SLOT (weapon and item) lived, it is no longer owned, and is handed back for removal. */
    public synchronized Optional<Summon> place(Summon s) {
        return place(s, Optional.empty());
    }

    /**
     * Own a body, replacing as {@link SummonCap#decide(String, String, List, OptionalInt)} ruled (summon copies,
     * 2026-12-20). The summon of the same slot, if it lived, is replaced as before. Otherwise {@code evict}, when present
     * and one of HIS bodies, is: the oldest summon of another copy of this weapon, which a full cap replaces. Either way
     * the one body replaced is no longer owned and is handed back for removal (cause REPLACE).
     */
    public synchronized Optional<Summon> place(Summon s, Optional<UUID> evict) {
        Map<String, UUID> his = byOwner.computeIfAbsent(s.owner(), k -> new LinkedHashMap<>());
        String key = slot(s);
        UUID replaced = his.remove(key);   // removed, then put: a recast is the newest placed
        his.put(key, s.body());
        byBody.put(s.body(), s);
        if (replaced == null && evict.isPresent() && !evict.get().equals(s.body())) {
            Summon other = byBody.get(evict.get());
            if (other != null && other.owner().equals(s.owner()) && his.remove(slot(other), evict.get())) {
                replaced = evict.get();
            }
        }
        if (replaced != null) forget(replaced);   // R3: the replaced body's order, current target and clocks go with it
        return replaced == null ? Optional.empty() : Optional.ofNullable(byBody.remove(replaced));
    }

    public synchronized boolean owns(UUID body) {
        return byBody.containsKey(body);
    }

    public synchronized Optional<Summon> of(UUID body) {
        return Optional.ofNullable(byBody.get(body));
    }

    /** The weapon ids (and set keys) whose summon of his is alive, each once however many copies cast one. */
    public synchronized Set<String> liveWeapons(UUID owner) {
        Map<String, UUID> his = byOwner.get(owner);
        if (his == null) return Set.of();
        Set<String> out = new TreeSet<>();
        for (UUID body : his.values()) {
            Summon s = byBody.get(body);
            if (s != null) out.add(s.weaponId());
        }
        return Set.copyOf(out);
    }

    /** His live summons, OLDEST PLACED FIRST: what {@link SummonCap#decide(String, String, List, OptionalInt)} counts. */
    public synchronized List<SummonCap.Live> live(UUID owner) {
        Map<String, UUID> his = byOwner.get(owner);
        if (his == null) return List.of();
        List<SummonCap.Live> out = new ArrayList<>();
        for (UUID body : his.values()) {
            Summon s = byBody.get(body);
            if (s != null) out.add(new SummonCap.Live(s.weaponId(), s.itemId(), body));
        }
        return List.copyOf(out);
    }

    /** Stop owning one body. */
    public synchronized Optional<Summon> remove(UUID body) {
        Summon s = byBody.remove(body);
        forget(body);   // R3
        if (s == null) return Optional.empty();
        forgetBee(body, s.owner());   // B4: a bee was never in byOwner; its bee records go here
        Map<String, UUID> his = byOwner.get(s.owner());
        if (his != null) {
            his.remove(slot(s), body);
            if (his.isEmpty()) byOwner.remove(s.owner());
        }
        return Optional.of(s);
    }

    /** Stop owning every body of his (his death, quit, world change). */
    public synchronized List<Summon> removeAllOf(UUID owner) {
        Map<String, UUID> his = byOwner.remove(owner);
        List<Summon> out = new ArrayList<>();
        if (his != null) for (UUID body : his.values()) {
            Summon s = byBody.remove(body);
            forget(body);   // R3
            if (s != null) out.add(s);
        }
        // B7: his bees go with him (they hold no slot, so they are not in his slot map above).
        Set<UUID> his2 = bees.remove(owner);
        if (his2 != null) for (UUID bee : his2) {
            Summon s = byBody.remove(bee);
            forget(bee);
            hiveOf.remove(bee);
            lingerUntil.remove(bee);
            if (s != null) out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ a hive's clock

    /** A6 (the Beehive's amendment 1, 2026-12-22): when a hive was cast, and how long it stands (read once, at the cast). */
    public record HiveClock(long cast, int lifeTicks) {}

    /** A6: hive body to its clock, from its start until its removal takes it. Hives only; no other summon has one. */
    private final Map<UUID, HiveClock> hiveClocks = new HashMap<>();

    /** A6: this owned hive's clock. Nothing for a body the store does not own. */
    public synchronized void clockHive(UUID hive, long cast, int lifeTicks) {
        if (byBody.containsKey(hive)) hiveClocks.put(hive, new HiveClock(cast, lifeTicks));
    }

    /**
     * A6: the removal TAKES the hive's clock (it is read once, and then gone), so a hive's end can tell a recast that came
     * after its time was up from one that came before. Empty for any other body.
     */
    public synchronized Optional<HiveClock> takeHiveClock(UUID body) {
        return Optional.ofNullable(hiveClocks.remove(body));
    }

    /** A bounded-map read for the tests. */
    public synchronized int hiveClocks() {
        return hiveClocks.size();
    }

    /** Stop owning every body (server stop). */
    public synchronized List<Summon> removeAll() {
        List<Summon> out = new ArrayList<>(byBody.values());
        byBody.clear();
        directed.clear();
        current.clear();   // R3
        lastBite.clear();
        lastLeap.clear();
        lastBurst.clear();
        lastFireball.clear();
        lastTrain.clear();   // X9
        trainsDropped.putAll(trains);   // A1: each handed to the stop's discard
        trains.clear();
        flights.clear();
        rides.clear();
        riderOf.clear();
        byOwner.clear();
        bees.clear();   // the Beehive: every bee is in byBody, so it is in out
        hiveOf.clear();
        lingerUntil.clear();
        hives.clear();
        releases.clear();
        hiveOrders.clear();   // A4
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the rides

    /**
     * R2: he got on this body. Only an owned body, only when neither he nor the body is already in a ride. Returns the
     * ride's serial, or empty when refused. {@code seed} is his keys at the mount (R3), read once.
     */
    public synchronized java.util.OptionalLong mounted(UUID body, UUID rider, SummonRide.Input seed) {
        if (!byBody.containsKey(body) || rides.containsKey(rider) || riderOf.containsKey(body)) {
            return java.util.OptionalLong.empty();
        }
        long serial = ++rideSerial;
        rides.put(rider, new Riding(body, serial, seed));
        riderOf.put(body, rider);
        return java.util.OptionalLong.of(serial);
    }

    /** Who rides this body, if anyone (R4: the goal yields while there is). */
    public synchronized Optional<UUID> riderOf(UUID body) {
        return Optional.ofNullable(riderOf.get(body));
    }

    /** His ride, if he is in one. */
    public synchronized Optional<Riding> riding(UUID rider) {
        return Optional.ofNullable(rides.get(rider));
    }

    /**
     * R5: his keys changed. Stored only while he rides; returns the snapshot it REPLACED (R9 reads the jump's edge from
     * it), or empty when he is in no ride and nothing was stored.
     */
    public synchronized Optional<SummonRide.Input> input(UUID rider, SummonRide.Input now) {
        Riding r = rides.get(rider);
        if (r == null) return Optional.empty();
        rides.put(rider, new Riding(r.body(), r.serial(), now));
        return Optional.of(r.input());
    }

    /** R11: he got off (or quit). His ride and its snapshot are dropped; returns the body he was on. */
    public synchronized Optional<UUID> dismounted(UUID rider) {
        Riding r = rides.remove(rider);
        if (r == null) return Optional.empty();
        riderOf.remove(r.body());
        return Optional.of(r.body());
    }

    /** The rides running now, for the bounded-map tests. */
    public synchronized int ridesRunning() {
        return rides.size();
    }

    /** R12: our path is about to eject him, for this reason. */
    public synchronized void ejecting(UUID rider, SummonRide.Dismount reason) {
        ejecting.put(rider, reason);
    }

    /**
     * K1 (c), summon/a-no-knock-off: is a path of ours ejecting him right now? READ, NOT TAKEN: the refusal guard asks this
     * before the dismount listener takes the reason.
     */
    public synchronized boolean isEjecting(UUID rider) {
        return ejecting.containsKey(rider);
    }

    /** R12: the reason our path set, taken (so it is read once), or empty when no path of ours is ejecting him. */
    public synchronized Optional<SummonRide.Dismount> takeEjecting(UUID rider) {
        return Optional.ofNullable(ejecting.remove(rider));
    }

    /** The ejects in progress, for the bounded-map tests. */
    public synchronized int ejectsPending() {
        return ejecting.size();
    }

    /** D5: the left click's order for this body's summon. Only an owned body takes one. */
    public synchronized boolean direct(UUID body, UUID target) {
        if (!byBody.containsKey(body)) return false;
        directed.put(body, target);
        return true;
    }

    public synchronized Optional<UUID> directed(UUID body) {
        return Optional.ofNullable(directed.get(body));
    }

    /** R3: the goal publishes the target the guard chose this tick (empty when none). Only an owned body keeps one. */
    public synchronized void setCurrent(UUID body, Optional<SummonGuard.Held> held) {
        if (held.isPresent() && byBody.containsKey(body)) current.put(body, held.get()); else current.remove(body);
    }

    public synchronized Optional<UUID> current(UUID body) {
        return Optional.ofNullable(current.get(body)).map(SummonGuard.Held::id);
    }

    /** G7: the tier the held target is held at, for the probe; empty when nothing is held. */
    public synchronized Optional<SummonGuard.Why> currentTier(UUID body) {
        return Optional.ofNullable(current.get(body)).map(SummonGuard.Held::tier);
    }

    /** F1: the order is cleared when its target is dead, gone or beyond the chase limit from him. */
    public synchronized void clearDirected(UUID body) {
        directed.remove(body);
    }

    /**
     * The owned body of HIS summon of this weapon id (or set key), if one lives; with several copies' summons alive, the
     * MOST RECENTLY PLACED (summon copies, 2026-12-20). The form the selftest's steps and a set's driver ask. A weapon's
     * left click asks {@link #bodyOf(UUID, String, String)}, by the item in his hand.
     */
    public synchronized Optional<UUID> bodyOf(UUID owner, String weaponId) {
        Map<String, UUID> his = byOwner.get(owner);
        if (his == null) return Optional.empty();
        UUID last = null;
        for (UUID body : his.values()) {
            Summon s = byBody.get(body);
            if (s != null && s.weaponId().equals(weaponId)) last = body;
        }
        return Optional.ofNullable(last);
    }

    /**
     * The owned body of the summon THIS ITEM cast (summon copies, C4: "Each copy commands, recasts and dismisses its own
     * summon"), if it lives. An item never stamped ({@code itemId} empty) owns no summon: empty, always.
     */
    public synchronized Optional<UUID> bodyOf(UUID owner, String weaponId, String itemId) {
        if (itemId.isEmpty()) return Optional.empty();
        Map<String, UUID> his = byOwner.get(owner);
        return his == null ? Optional.empty() : Optional.ofNullable(his.get(slot(weaponId, itemId)));
    }

    /**
     * The body in exactly this slot, if it lives: for a cast, its item's own summon; for a set ({@code itemId} empty), its
     * key's. The spawn asks it for R13's "recast from the saddle of the body it replaces".
     */
    public synchronized Optional<UUID> slotBody(UUID owner, String weaponId, String itemId) {
        Map<String, UUID> his = byOwner.get(owner);
        return his == null ? Optional.empty() : Optional.ofNullable(his.get(slot(weaponId, itemId)));
    }

    public synchronized List<Summon> all() {
        return List.copyOf(byBody.values());
    }

    /**
     * A SUMMON'S BLOW IN PROGRESS (the seat's S4, 2026-11-28): the victims a summon's hit is being applied to RIGHT NOW.
     * READ: a summon's hit credits its OWNER ({@code applyDamageAs(SUMMON, ..., owner, ...)}), so the kill it lands
     * reaches the death consumer as an ordinary player kill; the HealthChange carries no attacker side. The adapter marks
     * the victim for exactly the store call of a SUMMON-side hit ({@code BukkitCombatant.applyNow}, try/finally), and the
     * death chain runs synchronously inside that call, so the souls rule reads it at the death ("a kill by his summon does
     * not count", SEAT PLACEHOLDER 2026-11-28). A count per victim, so two nested blows cannot unmark each other.
     */
    private final Map<UUID, Integer> blows = new HashMap<>();

    /** A summon's hit on {@code victim} is being applied. Pair with {@link #blowEnded} in a finally. */
    public synchronized void blowStarted(UUID victim) {
        blows.merge(victim, 1, Integer::sum);
    }

    public synchronized void blowEnded(UUID victim) {
        blows.computeIfPresent(victim, (k, n) -> n <= 1 ? null : n - 1);
    }

    /** Is a summon's hit on {@code victim} being applied right now? */
    public synchronized boolean inSummonBlow(UUID victim) {
        return blows.containsKey(victim);
    }

}
