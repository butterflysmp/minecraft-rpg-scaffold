package io.github.butterflysmp.rpg.core.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * THE PENDING CLEARS OF AN ABILITY HIT'S ANGER (the seat's P2, 2026-11-30), pure bookkeeping, so the rule is a unit row.
 * Paper's {@code AbilityAnger} writes the brain memory and schedules; this decides.
 *
 * <p>An ability hit on a piglin or brute records {@code ANGRY_AT} = the attacking player through the API, which writes it
 * WITHOUT an expiry (READ: {@code CraftLivingEntity.setMemory} calls {@code Brain.setMemory(type, value)}). So we end it
 * ourselves, {@link #VANILLA_ANGER_DURATION_TICKS} after the LAST such hit, each new hit restarting the count.
 *
 * <ul>
 *   <li><b>ONE pending clear per mob, replaced, never stacked.</b> {@link #record} replaces the mob's entry and gives it a
 *       new generation. The scheduler offers no cancel (READ: every {@code Scheduler} method returns {@code void}), so a
 *       replaced entry's task still runs, finds its generation stale in {@link #expire}, and does nothing.</li>
 *   <li><b>Clear only if it still names him</b> ({@link #shouldClear}): vanilla, or another player's hit, may have
 *       rewritten {@code ANGRY_AT} meanwhile; then it is left alone.</li>
 *   <li>{@link #drop} and {@link #drainAll} for a mob that died or was removed, a chunk or world that unloaded, and the
 *       plugin's disable (P3).</li>
 * </ul>
 */
public final class AngerLedger {

    /**
     * VANILLA'S anger length, in ticks. READ (javap -constants, 26.1.2 build 74): {@code PiglinAi.ANGER_DURATION = 600} and
     * {@code PiglinBruteAi.ANGER_DURATION = 600}, each the expiry {@code setAngerTarget} writes with
     * {@code setMemoryWithExpiry(ANGRY_AT, ..., 600L)}. Both are private to the server, so this is the one place the
     * number is written here; it names where it is from.
     */
    public static final int VANILLA_ANGER_DURATION_TICKS = 600;

    /** One mob's pending clear: whom it names, the tick it ends, and its generation. */
    public record Pending(UUID player, long untilTick, long generation) {}

    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    private final AtomicLong generations = new AtomicLong();

    /** A hit at {@code nowTick}: the mob's entry becomes this one (replacing any), ending at now + the vanilla length. */
    public Pending record(UUID mob, UUID player, long nowTick) {
        Pending p = new Pending(player, nowTick + VANILLA_ANGER_DURATION_TICKS, generations.incrementAndGet());
        pending.put(mob, p);
        return p;
    }

    /**
     * A scheduled clear for {@code generation} has come due: the entry, removed, when it is still that generation; empty
     * when a later hit replaced it (stale) or it was already dropped.
     */
    public Optional<Pending> expire(UUID mob, long generation) {
        Pending[] out = new Pending[1];
        pending.computeIfPresent(mob, (k, p) -> {
            if (p.generation() != generation) return p;
            out[0] = p;
            return null;
        });
        return Optional.ofNullable(out[0]);
    }

    /** The mob's entry, removed (it died, was removed, or its chunk unloaded); empty when it had none. */
    public Optional<Pending> drop(UUID mob) {
        return Optional.ofNullable(pending.remove(mob));
    }

    /** Every entry, removed (the plugin's disable, or a world's unload filtered by the caller). */
    public List<Map.Entry<UUID, Pending>> drainAll() {
        List<Map.Entry<UUID, Pending>> out = new ArrayList<>();
        for (UUID mob : List.copyOf(pending.keySet())) {
            Pending p = pending.remove(mob);
            if (p != null) out.add(Map.entry(mob, p));
        }
        return out;
    }

    /** The entry for {@code mob}, unchanged. */
    public Optional<Pending> peek(UUID mob) {
        return Optional.ofNullable(pending.get(mob));
    }

    /** How many mobs have a pending clear. */
    public int size() {
        return pending.size();
    }

    /** Clear the memory only if it still names the player our hit wrote (P2). */
    public static boolean shouldClear(UUID currentAngryAt, UUID ours) {
        return currentAngryAt != null && currentAngryAt.equals(ours);
    }
}
