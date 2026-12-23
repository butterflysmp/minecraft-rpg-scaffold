package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Ability resources -- mana, and whatever else content asks for -- keyed by
 * (owner, resourceId). Shaped like CooldownTracker on purpose: a tick supplier
 * rather than Bukkit, so it can be tested with a fake clock.
 *
 * Regeneration is LAZY. Nothing ticks; the current value is computed on read
 * from the amount last written and how many ticks have passed since. That means
 * no repeating task, no per-player scheduler entry, and no drift -- a pool that
 * nobody reads costs nothing.
 *
 * Thread-safe, for the same reason CooldownTracker is: under Folia two players
 * in different regions cast on different threads at the same instant. Consumption
 * is a single atomic compute, so two concurrent casts cannot both spend the last
 * 40 mana.
 *
 * Bounded: clear(owner) drops the owner's pools. Call it when a player leaves.
 *
 * <h2>The ceiling is PER OWNER as of Armor Slice 2b</h2>
 *
 * It was a single {@code final double} shared by every player, which was right for exactly as long
 * as nothing could raise a maximum. Mana Bank can, so the ceiling arrives as a {@link MaxResolver}
 * and every read asks it for the owner in hand. See that interface for why it is a function rather
 * than a second map this class owns -- the short version is that {@link #clear} means REFILL, so a
 * map here would have had {@code /rpg mana refill} strip a player's enchant.
 *
 * <p>There were FOUR reads of the old constant, not three: {@link #current}'s absent-owner branch,
 * {@link #regenerated}'s ceiling, {@link #tryConsume}'s never-satisfiable guard, and a duplicate of
 * the first INSIDE {@code tryConsume}'s {@code compute} lambda. That last one is why
 * {@code tryConsume} resolves the ceiling ONCE at the top and passes the local down.
 *
 * <p><b>Though not for the reason first written here.</b> That claimed a resolve inside the
 * {@code compute} lambda would break {@code concurrentSpendsCannotOverdrawThePool}. It does not --
 * measured, with the resolve moved in: every pool test stayed green. The reasons it stays OUT are
 * that a resolver is a LIVE read of a player's stats, so two reads straddling a gear change make
 * "the guard passed, then the spend refused" reachable -- which reports on screen as "needs 110, you
 * have 130" -- and that {@code ConcurrentHashMap} forbids a mapping function from touching the map
 * it is computing on, which arbitrary caller code cannot promise. What actually holds it is
 * {@code tryConsumeAsksEACHResolverEXACTLYONCESoTheGuardAndTheSpendCannotDISAGREE}, which counts the
 * calls, because the arity is the observable part and the deadlock story was not.
 *
 * <h2>The SLOPE is per owner as of Stats Slice 2</h2>
 *
 * The same lift, one field over: {@code regenPerTick} became a {@link RegenResolver}. It had exactly
 * ONE read -- {@link #regenerated} -- against the ceiling's four, and no accessor at all, so nothing
 * downstream had to migrate.
 *
 * <p><b>The rate is where this class stops resembling {@code HealthRegen}, and the difference is the
 * whole reason Slice 2 needed a decision rather than a copy.</b> Health regeneration is EAGER: a loop
 * pays {@code rate x dt} every second, so changing the rate only affects future payments. This pool is
 * LAZY-INTEGRATED: {@link #regenerated} computes {@code amount + elapsed * rate}, so changing the rate
 * RE-PRICES ticks that have already elapsed. At the shipped base rate a player empty for twelve
 * seconds has accrued 20 mana; equipping a rate-doubler would make the very next read say 40. That is
 * the same free-on-equip defect {@link #setCurrent} exists to prevent for the ceiling, so the caller
 * pins on a rate change exactly as it pins on a ceiling change -- see {@code ManaTransition}.
 */
public final class ResourcePool {

    /** Amount as of a tick. Everything between then and now is regeneration. */
    private record Entry(double amount, long asOfTick) {}

    private final LongSupplier currentTick;
    private final MaxResolver max;
    private final RegenResolver regen;
    private final java.util.function.ToLongFunction<String> idleTicks;
    private final Map<UUID, Map<String, Entry>> pools = new ConcurrentHashMap<>();

    /**
     * Both the ceiling and the SLOPE are per owner -- the shape as of Stats Slice 2. No resource waits before it
     * regenerates (an idle delay of 0 for every id), which is every pool built before Strength.
     */
    public ResourcePool(LongSupplier currentTick, MaxResolver max, RegenResolver regen) {
        this(currentTick, max, regen, resourceId -> NO_IDLE);
    }

    /**
     * THE IDLE DELAY (the seat's ST2, 2026-12-08; BEN: "It only regens if you haven't attacked for 5 seconds or more"):
     * per RESOURCE, in ticks, counted from the entry's last write. Nothing regenerates until it has passed; then the
     * rate applies to the ticks after it ({@link #valueAt}). A fixed rule of the resource, never of the owner, so it is a
     * function of the id alone. Mana and souls answer {@link #NO_IDLE}, and at 0 the arithmetic is the old one exactly
     * ({@code max(0, elapsed - 0) == elapsed}).
     */
    public ResourcePool(LongSupplier currentTick, MaxResolver max, RegenResolver regen,
                        java.util.function.ToLongFunction<String> idleTicks) {
        if (max == null) throw new IllegalArgumentException("a max resolver is required");
        if (regen == null) throw new IllegalArgumentException("a regen resolver is required");
        if (idleTicks == null) throw new IllegalArgumentException("an idle-delay function is required");
        this.currentTick = currentTick;
        this.max = max;
        this.regen = regen;
        this.idleTicks = idleTicks;
    }

    /** A resource that starts regenerating the tick after it is written: every resource but Strength. */
    public static final long NO_IDLE = 0L;

    /**
     * A per-owner ceiling with one rate for everyone -- the Slice 2b shape.
     *
     * <p>Kept so the two resolver-form construction sites that predate Stats Slice 2
     * ({@code ResourcePoolMaxResolverTest}, {@code ManaBankTest}) stay byte-identical across this
     * lift, for the same reason the constant-ceiling constructor below was kept across 2b's.
     */
    public ResourcePool(LongSupplier currentTick, MaxResolver max, double regenPerTick) {
        this(currentTick, max, RegenResolver.fixed(requireNonNegative(regenPerTick)));
    }

    /**
     * One ceiling and one rate for every owner -- the pre-2b shape, kept because it is still the
     * right one for a pool with no per-player stat behind it.
     *
     * <p>Every test in the tree constructs through this or the overload above, which is deliberate:
     * leaving those constructions byte-identical is what makes each resolver change provably
     * behaviour-preserving.
     */
    public ResourcePool(LongSupplier currentTick, double max, double regenPerTick) {
        this(currentTick, MaxResolver.fixed(requirePositive(max)), regenPerTick);
    }

    private static double requirePositive(double max) {
        if (max <= 0) throw new IllegalArgumentException("max must be positive");
        return max;
    }

    /**
     * The rate guard, moved here from the resolver constructor by Stats Slice 2.
     *
     * <p>It used to sit on the shared path, where every construction passed a {@code double}. With a
     * {@link RegenResolver} there is no number there to check -- a resolver can return anything at any
     * time -- so the check lives on the only path that still takes a constant. A negative rate would
     * make {@code regenerated} DRAIN the pool as ticks passed, which is why it is guarded at all.
     */
    private static double requireNonNegative(double regenPerTick) {
        if (regenPerTick < 0) throw new IllegalArgumentException("regenPerTick must not be negative");
        return regenPerTick;
    }

    /**
     * The ceiling for this owner's resource.
     *
     * <p>Takes an owner and a resource where it used to take nothing. Both callers of the old
     * no-arg version were displays -- the action bar and the refill message -- and both were showing
     * every player the same number.
     */
    public double max(UUID owner, String resourceId) {
        return max.maxFor(owner, resourceId);
    }

    /**
     * The per-tick regeneration rate for this owner's resource.
     *
     * <p>Added by Stats Slice 2 as the sibling of {@link #max}, so a display composes {@code base +
     * bonus} in one place rather than re-deriving it. There was no such accessor before, because
     * before the rate was a constant nothing needed to ask about.
     */
    public double regen(UUID owner, String resourceId) {
        return regen.regenFor(owner, resourceId);
    }

    /**
     * An owner nobody has charged anything to is full.
     *
     * <p>The ceiling is resolved unconditionally because the absent branch RETURNS it. The rate is
     * resolved only on the other branch, because that branch is the only one that uses it -- and this
     * is the hot read: {@code StatsBarSystem} calls this twice a second for every online player, most
     * often on the absent path. Asking a resolver for a number nobody will use is the sort of cost
     * that is invisible at one player and measurable at forty.
     */
    public double current(UUID owner, String resourceId) {
        Map<String, Entry> owned = pools.get(owner);
        Entry entry = owned == null ? null : owned.get(resourceId);
        double ceiling = max.maxFor(owner, resourceId);
        return entry == null ? absentValue(resourceId, ceiling) : regenerated(entry, ceiling, regen.regenFor(owner, resourceId), idleTicks.applyAsLong(resourceId));
    }

    /**
     * Write {@code amount} as this owner's current value, clamped to their ceiling.
     *
     * <h2>This is the max-change transition, and it exists to make both directions STATED</h2>
     *
     * Called by the reconcile loop when a max-mana modifier actually changes, with the value read
     * BEFORE the change. It is one mechanism serving two rules:
     *
     * <ul>
     *   <li><b>Max ROSE</b> -- the pre-change amount is pinned, so the ceiling moves and the amount
     *       does not. HEADROOM, never a free top-up. Without this an owner with NO entry would read
     *       the new ceiling instantly (absent means full), so equipping a Mana Bank piece would be
     *       free mana for a player who had never cast and headroom for one who had -- the same
     *       enchant behaving two ways depending on state nobody can see.
     *   <li><b>Max FELL</b> -- the clamp is the {@code Math.min} below, at the point of writing.
     *       {@link #regenerated} would have produced the same number on the next read, and that is
     *       the point: emergent from a {@code Math.min} in the regen path, a refactor there drops
     *       the unequip clamp with no test naming it. Here it is a decision.
     * </ul>
     *
     * <p>Writes nothing when {@code amount} is not finite or negative -- a caller with no reading to
     * pin should not be able to zero someone's pool through this door.
     */
    public void setCurrent(UUID owner, String resourceId, double amount) {
        if (!Double.isFinite(amount) || amount < 0) return;
        double clamped = Math.min(max.maxFor(owner, resourceId), amount);
        pools.computeIfAbsent(owner, id -> new ConcurrentHashMap<>())
                .put(resourceId, new Entry(clamped, currentTick.getAsLong()));
    }

    /**
     * The regenerated value of one entry against a ceiling and a rate already resolved by the caller.
     *
     * <p>Takes BOTH rather than reading either, and for the same reason: {@code tryConsume} calls this
     * from inside a {@code compute} lambda, where a fresh resolver call would re-enter a map under a
     * bin lock and would be arbitrary caller code running inside a mapping function.
     *
     * <p>The rate joined the ceiling here in Stats Slice 2. Note this method is where mana differs
     * from health regeneration in the one way that mattered: it INTEGRATES over {@code elapsed}, so a
     * rate that changed mid-window re-prices ticks that have already passed. That is why a mana-regen
     * modifier change has to pin the current value, while a health-regen one does not.
     */
    private double regenerated(Entry entry, double ceiling, double regenPerTick, long idle) {
        return valueAt(entry.amount(), entry.asOfTick(), currentTick.getAsLong(), ceiling, regenPerTick,
                idle);
    }

    /**
     * THE ONE REGENERATION FORMULA, pure (the seat's ST2, 2026-12-08): the value written at {@code asOfTick} as read at
     * {@code now}. Up to and including {@code asOfTick + idle} it is {@code amount}; after that it rises by
     * {@code ratePerTick} for each tick past the idle delay, capped at {@code ceiling}:
     * {@code min(ceiling, amount + max(0, now - asOfTick - idle) x ratePerTick)}.
     *
     * <p>For Strength (BEN: "It only regens if you haven't attacked for 5 seconds or more. After it starts regening, it
     * takes 5 seconds to fully fill from 0.") the idle is 100 ticks and the rate is max/100 a tick. With {@code idle 0}
     * (mana, souls) it is the formula this class always used.
     */
    public static double valueAt(double amount, long asOfTick, long now, double ceiling, double ratePerTick, long idle) {
        long regenerating = Math.max(0, now - asOfTick - idle);
        return Math.min(ceiling, amount + regenerating * ratePerTick);
    }

    /**
     * THE ATTACK STAMP (the seat's ST3, 2026-12-08): re-write this owner's CURRENT value at this tick, as one atomic
     * step, so whatever idle delay the resource has starts again from now. Nothing is spent and nothing is gained: the
     * value after equals the value before. An owner with no entry is written at what an absent entry reads (full, for
     * Strength). Returns that value.
     */
    public double restamp(UUID owner, String resourceId) {
        double ceiling = max.maxFor(owner, resourceId);
        double ratePerTick = regen.regenFor(owner, resourceId);
        long idle = idleTicks.applyAsLong(resourceId);   // ST2: resolved once, outside compute, as the rate is
        Map<String, Entry> owned = pools.computeIfAbsent(owner, id -> new ConcurrentHashMap<>());
        double[] seen = {0};
        owned.compute(resourceId, (id, entry) -> {
            double now = entry == null ? absentValue(resourceId, ceiling) : regenerated(entry, ceiling, ratePerTick, idle);
            seen[0] = now;
            return new Entry(now, currentTick.getAsLong());
        });
        return seen[0];
    }

    /**
     * Spend {@code amount} if it is available. All-or-nothing: on failure not a
     * drop is taken, so a caller that reports "not enough mana" has not
     * quietly drained the player.
     *
     * @return true if the full amount was consumed
     */
    public boolean tryConsume(UUID owner, String resourceId, double amount) {
        if (amount <= 0) return true;            // a free ability always casts

        // ONCE, and before the compute below. Two of the four old reads of the ceiling were in this
        // method -- the guard here and the absent-entry fallback inside the lambda -- and resolving
        // it separately in each would both duplicate the work and put a map read inside a mapping
        // function. It is also a correctness point: the guard and the spend must agree about the
        // ceiling, or "the guard passed but the spend refused" becomes reachable.
        double ceiling = max.maxFor(owner, resourceId);
        if (amount > ceiling) return false;      // never satisfiable FOR THIS OWNER; do not wait forever

        // The rate, ONCE, and unconditionally -- unlike current(), which resolves it only on the
        // branch that uses it. This method cannot know whether the entry is absent until it is inside
        // compute(), and peeking with a get() first would break the atomicity the compute is here for.
        // So it pays one possibly-unused resolve to keep the spend a single atomic step.
        double ratePerTick = regen.regenFor(owner, resourceId);
        long idle = idleTicks.applyAsLong(resourceId);   // ST2: resolved once, outside compute, as the rate is

        Map<String, Entry> owned = pools.computeIfAbsent(owner, id -> new ConcurrentHashMap<>());

        // compute() applies the function atomically for this key, so the
        // read-modify-write below cannot interleave with another caster. A plain
        // get/put here lets 4-6 of 16 concurrent 40-mana casts through a pool
        // that fits 2 -- verified, not theoretical.
        boolean[] consumed = {false};
        owned.compute(resourceId, (id, entry) -> {
            double available = entry == null ? absentValue(resourceId, ceiling) : regenerated(entry, ceiling, ratePerTick, idle);
            if (available < amount) {
                return entry; // untouched; null stays absent, which reads as full (as EMPTY for souls)
            }
            consumed[0] = true;
            return new Entry(available - amount, currentTick.getAsLong());
        });
        return consumed[0];
    }

    /**
     * SPEND EVERYTHING (the seat's U3, 2026-11-29; a cost of {@code all}, Harvester). Takes this owner's whole current
     * amount of the resource in ONE atomic step (the same {@code compute} {@link #tryConsume} uses, so two casts on two
     * threads cannot both read the same amount) and returns the amount taken. Holding none (or nothing positive and
     * finite) nothing is written and 0 is returned: the caller refuses the cast. An absent entry reads as
     * {@link #absentValue} does, so a mana pool never charged would give its full ceiling and souls give 0.
     */
    public double consumeAll(UUID owner, String resourceId) {
        double ceiling = max.maxFor(owner, resourceId);
        double ratePerTick = regen.regenFor(owner, resourceId);
        long idle = idleTicks.applyAsLong(resourceId);   // ST2: resolved once, outside compute, as the rate is
        Map<String, Entry> owned = pools.computeIfAbsent(owner, id -> new ConcurrentHashMap<>());
        double[] taken = {0};
        owned.compute(resourceId, (id, entry) -> {
            double available = entry == null ? absentValue(resourceId, ceiling) : regenerated(entry, ceiling, ratePerTick, idle);
            if (!(available > 0) || Double.isInfinite(available)) return entry;   // nothing to take: untouched
            taken[0] = available;
            return new Entry(0, currentTick.getAsLong());
        });
        return taken[0];
    }

    /**
     * WHAT AN OWNER WITH NO ENTRY READS (the seat's S1, 2026-11-28). Mana's absent owner is FULL (the pool stores a spent
     * amount, so dropping the entry is a refill). <b>A resource that {@link #startsEmpty} reads 0</b>: a player's souls
     * start at 0, and "absent" is 0, never the max. The two reads of an absent entry ({@link #current} and
     * {@link #tryConsume}'s) both come here, so "starts full" is not representable for souls by any route.
     */
    private static double absentValue(String resourceId, double ceiling) {
        return startsEmpty(resourceId) ? 0.0 : ceiling;
    }

    /**
     * Does this resource start EMPTY rather than full? True for {@link ResourceCost#SOULS} and nothing else. A fixed rule,
     * not a constructor option, so no construction of the pool can make souls start full (S1).
     */
    public static boolean startsEmpty(String resourceId) {
        return ResourceCost.SOULS.equals(resourceId);
    }

    /** What {@link #gain} or {@link #clampToCeiling} did: the value before and after. */
    public record Change(double before, double after) {}

    /**
     * Add {@code amount} to this owner's resource, capped at their ceiling, as one atomic step (two kills on two threads
     * cannot both read the same "before"). At the ceiling, or a ceiling of 0, nothing moves: {@code after == before}.
     * A non-positive or non-finite amount moves nothing. The souls gain (S4) is its one caller.
     */
    public Change gain(UUID owner, String resourceId, double amount) {
        double ceiling = max.maxFor(owner, resourceId);
        double ratePerTick = regen.regenFor(owner, resourceId);
        long idle = idleTicks.applyAsLong(resourceId);   // ST2: resolved once, outside compute, as the rate is
        Map<String, Entry> owned = pools.computeIfAbsent(owner, id -> new ConcurrentHashMap<>());
        double[] seen = new double[2];
        owned.compute(resourceId, (id, entry) -> {
            double before = entry == null ? absentValue(resourceId, ceiling) : regenerated(entry, ceiling, ratePerTick, idle);
            double after = Double.isFinite(amount) && amount > 0 ? Math.max(before, Math.min(ceiling, before + amount)) : before;
            seen[0] = before;
            seen[1] = after;
            if (after == before) return entry;   // nothing moved: an absent entry stays absent
            return new Entry(after, currentTick.getAsLong());
        });
        return new Change(seen[0], seen[1]);
    }

    /**
     * WHAT THE CEILING THREW AWAY (Arcane Battery, the seat's brief of 2026-12-21, A3): the regeneration
     * {@link #valueAt} capped and discarded between {@code from} and now, for this owner's resource, from the pool's
     * own figures (the entry, the ceiling, the rate and the idle delay, each resolved once here as the spend does).
     *
     * <p>Counted from the entry's own stamp when that is later than {@code from}: a spend, a refill or a
     * {@code ManaTransition} pin restarts the count, so a stamp inside the stretch loses at most what was discarded
     * before it in that stretch. An owner with no entry reads his absent value throughout (full mana, empty souls).
     * Reads only: nothing is written.
     */
    public double discardedSince(UUID owner, String resourceId, long from) {
        double ceiling = max.maxFor(owner, resourceId);
        double ratePerTick = regen.regenFor(owner, resourceId);
        long idle = idleTicks.applyAsLong(resourceId);
        Map<String, Entry> owned = pools.get(owner);
        Entry entry = owned == null ? null : owned.get(resourceId);
        if (entry == null) entry = new Entry(absentValue(resourceId, ceiling), from);
        return discarded(entry.amount(), entry.asOfTick(), from, currentTick.getAsLong(), ceiling, ratePerTick, idle);
    }

    /**
     * The pure form of {@link #discardedSince}: the overflow {@link #valueAt} caps away at {@code now}, less the overflow
     * at the later of {@code from} and the entry's stamp. Never negative; 0 for an empty stretch. An amount stored above
     * a ceiling that has since fallen is not counted: the clamp is not regeneration, and it is in both terms.
     */
    public static double discarded(double amount, long asOfTick, long from, long now, double ceiling, double ratePerTick,
                                   long idle) {
        long start = Math.max(from, asOfTick);
        if (now <= start) return 0.0;
        return Math.max(0.0, overflow(amount, asOfTick, now, ceiling, ratePerTick, idle)
                - overflow(amount, asOfTick, start, ceiling, ratePerTick, idle));
    }

    private static double overflow(double amount, long asOfTick, long at, double ceiling, double ratePerTick, long idle) {
        long regenerating = Math.max(0, at - asOfTick - idle);
        return Math.max(0.0, amount + regenerating * ratePerTick - ceiling);
    }

    /**
     * The amount last WRITTEN for this owner's resource, with no regeneration and NO CEILING applied; empty when there
     * is no entry. For souls (rate 0) it is his souls whatever the ceiling reads this tick, which is what the save reads
     * ({@code SoulsService}): on quit and on respawn the stats can be cleared or fresh for a pass, so {@link #current}
     * reads {@code min(0, stored)} = 0, and saving THAT would erase souls he still has.
     */
    public java.util.OptionalDouble stored(UUID owner, String resourceId) {
        Map<String, Entry> owned = pools.get(owner);
        Entry entry = owned == null ? null : owned.get(resourceId);
        return entry == null ? java.util.OptionalDouble.empty() : java.util.OptionalDouble.of(entry.amount());
    }

    /**
     * THE MAX-FELL CLAMP, WRITTEN (the seat's S2, 2026-11-28): if the STORED amount is above the owner's ceiling now,
     * write the ceiling, once, and say so; otherwise touch nothing. Compared against the stored amount, not the read,
     * because the read is already {@code min(ceiling, stored)} and cannot show that a clamp is owed. Atomic.
     */
    public java.util.Optional<Change> clampToCeiling(UUID owner, String resourceId) {
        double ceiling = max.maxFor(owner, resourceId);
        Map<String, Entry> owned = pools.get(owner);
        if (owned == null) return java.util.Optional.empty();
        double[] seen = {Double.NaN, Double.NaN};
        owned.computeIfPresent(resourceId, (id, entry) -> {
            if (entry.amount() <= ceiling) return entry;
            seen[0] = entry.amount();
            seen[1] = ceiling;
            return new Entry(ceiling, currentTick.getAsLong());
        });
        return Double.isNaN(seen[0]) ? java.util.Optional.empty() : java.util.Optional.of(new Change(seen[0], seen[1]));
    }

    /**
     * Drop ONE resource for this owner. {@code /rpg mana refill} uses it for mana alone (S1): the all-resources
     * {@link #clear(UUID)} would now also EMPTY his souls, because souls start empty.
     */
    public void clear(UUID owner, String resourceId) {
        Map<String, Entry> owned = pools.get(owner);
        if (owned != null) owned.remove(resourceId);
    }

    /**
     * Drop every pool for this owner. O(1). Safe for an unknown owner.
     *
     * <p>This IS a refill, not merely cleanup: an owner with no entry reads as full, because the
     * pool stores a spent amount and a tick to regenerate from rather than a current value. It drops
     * pools and nothing else -- the ceiling lives behind a {@link MaxResolver} the pool does not
     * own, so a refill cannot strip a player's Mana Bank.
     *
     * <p><b>For souls it EMPTIES, not refills</b> ({@link #startsEmpty}): the quit handler calls this only after his
     * souls are written to his profile ({@code SoulsService.onQuit}), and {@code /rpg mana refill} clears mana alone.
     */
    public void clear(UUID owner) {
        pools.remove(owner);
    }

    /** Number of owners holding resource state. Bounds check for tests. */
    public int trackedOwners() {
        return pools.size();
    }
}
