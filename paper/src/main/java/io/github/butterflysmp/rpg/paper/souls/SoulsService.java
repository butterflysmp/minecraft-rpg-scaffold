package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.souls.SoulGain;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
import io.github.butterflysmp.rpg.core.souls.SoulSiphon;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.core.souls.SoulsTransition;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * SOULS, PER PLAYER, ON THIS SERVER (the seat's S1 to S5 and S10, 2026-11-28). Touches no Bukkit API, so it is a unit
 * row: every caller hands it ids, names and the maps the reconcile loop built.
 *
 * <h2>WHERE HIS SOULS LIVE, AND WHEN THEY ARE WRITTEN (S5, CC'S CALL)</h2>
 *
 * <ul>
 *   <li><b>LIVE: the pool</b> ({@code ResourcePool}, id {@code "souls"}), so a cost naming souls is spent by the same
 *       {@code tryConsume} mana is (S9), and the bar reads the same number.</li>
 *   <li><b>STORED: his profile</b> ({@code PlayerProfile.souls}, through {@code PlayerRepository}), the nearest of the
 *       three per-player stores: it already holds his element and his lifetime XP, and its save discipline for a
 *       per-kill number is lifetime XP's. Every change ({@link #onKill}, a clamp, {@link #set}) puts the new value in the
 *       profile CACHE at once ({@code ProfileService.setSouls}, no disk write); {@link #onQuit} and {@link #saveAll} put
 *       it there again from the pool (catching any spend) just before the profile's own save on quit and at stop.</li>
 *   <li><b>A crash</b> between saves loses the souls changed since the last save of his profile (a quit, a stop, a cell
 *       pick, a level-up, any write-through setter).</li>
 * </ul>
 *
 * <h2>SEEDING: THE POOL IS FILLED FROM THE PROFILE ONCE, AFTER BOTH ARE KNOWN</h2>
 *
 * At join the pool has no souls entry (it reads 0) and the profile is still loading. {@link #reconcile} seeds the pool
 * from the profile on the FIRST pass after the profile has loaded, AFTER that pass has reconciled his max (his element
 * and his worn Soul Bank), so the stored value meets the real ceiling, never a ceiling of 0 that a not-yet-reconciled
 * pass would read. Until then he is UNSEEDED: a kill gains nothing (traced), and {@link #onQuit} writes NOTHING back,
 * so a profile that loaded late, or never (unreadable), is never overwritten with a 0 it did not hold.
 */
public final class SoulsService {

    private final CombatantStats stats;
    private final ResourcePool pool;
    private final ProfileService profiles;
    private final Consumer<String> log;
    private final BooleanSupplier trace;
    private final LongSupplier tick;
    private final Set<UUID> seeded = ConcurrentHashMap.newKeySet();
    /**
     * SOUL SIPHON (the seat's brief of 2026-12-20, F4): each player's main-hand Soul Siphon as of the last pass, kept by
     * {@link #siphon} beside the harvesting stat that pass reconciled, read by {@link #onKill}. Immutable values in a
     * concurrent map: the pass writes on the player's thread, the kill reads on the mob's. Absent is none.
     */
    private final Map<UUID, SoulSiphon.Held> siphons = new ConcurrentHashMap<>();
    /** Soul Siphon's one draw a counted kill, in [0, 1). Injected so a test can pin the boundary. */
    private final DoubleSupplier draw;

    public SoulsService(CombatantStats stats, ResourcePool pool, ProfileService profiles, Consumer<String> log,
                        BooleanSupplier trace, LongSupplier tick) {
        this(stats, pool, profiles, log, trace, tick, () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble());
    }

    /** With Soul Siphon's draw supplied (a test's fixed value; production's is {@code ThreadLocalRandom}, per thread). */
    public SoulsService(CombatantStats stats, ResourcePool pool, ProfileService profiles, Consumer<String> log,
                        BooleanSupplier trace, LongSupplier tick, DoubleSupplier draw) {
        this.draw = draw;
        this.stats = stats;
        this.pool = pool;
        this.profiles = profiles;
        this.log = log;
        this.trace = trace;
        this.tick = tick;
    }

    /**
     * ONE PASS of the reconcile loop for his souls: both stats converged (S2, S3), the max-fell clamp written and traced,
     * then, if he is not yet seeded and his profile has loaded, the seed.
     *
     * @param desiredMax       every worn Soul Bank piece merged with the slotted fragments' MAX_SOULS (U2)
     * @param desiredHarvesting the main hand's weapon ({@code HeldWeaponSouls.sources}) merged with the fragments'
     *                          SOUL_HARVESTING (U2)
     */
    public void reconcile(UUID id, String name, Map<String, Double> desiredMax, Map<String, Double> desiredHarvesting) {
        Optional<SoulsTransition.Clamp> clamp = SoulsTransition.reconcile(stats, pool, id, desiredMax, desiredHarvesting);
        if (!seeded.contains(id)) {
            seed(id, name);
            return;
        }
        clamp.ifPresent(c -> {
            if (trace.getAsBoolean()) log.accept(Souls.clampLine(name, c.before(), c.after(), c.max(), tick.getAsLong()));
            store(id);
        });
    }

    /** The seed: the stored value into the pool, clamped to the max this pass reconciled; traced as a clamp if it was. */
    private void seed(UUID id, String name) {
        Optional<PlayerProfile> profile = profiles.profile(id);
        if (profile.isEmpty()) return;
        int stored = profile.get().souls();
        double max = pool.max(id, Souls.RESOURCE);
        pool.setCurrent(id, Souls.RESOURCE, stored);   // setCurrent clamps to the ceiling
        seeded.add(id);
        double now = current(id);
        if (stored > now && trace.getAsBoolean()) {
            log.accept(Souls.clampLine(name, stored, now, max, tick.getAsLong()));
        }
        if (stored > now) store(id);
    }

    /**
     * S4: a kill the engine credited to {@code killer}, after the victim rules passed (not a player, not a summon), with
     * his soul harvesting READ AT THE DEATH. Traced every time (a refusal reads {@code after == before}). An unseeded
     * player gains nothing: the seed would overwrite it.
     */
    public SoulGain.Result onKill(UUID killer, String killerName, String victim, double harvesting) {
        // SOUL SIPHON (F3): only a kill SoulKillRule judged COUNTS reaches here (SoulKills returns before it on any other
        // verdict), so the roll is asked with COUNTS. One draw when his main hand had it active last pass; its line first.
        // AMENDMENT 1, A1 (the seat, 2026-12-20): only a SEEDED killer rolls. An unseeded one's gain is refused, so a
        // paid=true line there would log a pay that never reached his pool: no draw, no siphon line, extra 0.
        SoulGain.Result r;
        if (seeded.contains(killer)) {
            java.util.Optional<SoulSiphon.Roll> siphon = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS,
                    siphons.getOrDefault(killer, SoulSiphon.Held.NONE), draw);
            if (siphon.isPresent() && trace.getAsBoolean()) log.accept(Souls.siphonLine(killerName, siphon.get(), tick.getAsLong()));
            int extra = siphon.map(SoulSiphon.Roll::extra).orElse(0);
            r = SoulGain.apply(pool, killer, harvesting, extra);
        } else {
            r = new SoulGain.Result(current(killer), current(killer), pool.max(killer, Souls.RESOURCE));
        }
        if (trace.getAsBoolean()) {
            log.accept(Souls.gainLine(killerName, victim, harvesting, r.before(), r.after(), r.max(), tick.getAsLong()));
        }
        if (r.gained()) store(killer);
        return r;
    }

    /**
     * U4 (the seat, 2026-11-29; Hunger): {@code amount} souls to him, capped at his max, with NO harvesting check, by the
     * same gain and store a kill takes ({@link #onKill}'s, without its line: the caller traces). An unseeded player gains
     * nothing (the seed would overwrite it).
     */
    public io.github.butterflysmp.rpg.core.combat.ResourcePool.Change grant(UUID id, int amount) {
        if (!seeded.contains(id)) {
            return new io.github.butterflysmp.rpg.core.combat.ResourcePool.Change(current(id), current(id));
        }
        io.github.butterflysmp.rpg.core.combat.ResourcePool.Change g = pool.gain(id, Souls.RESOURCE, amount);
        if (g.after() > g.before()) store(id);
        return g;
    }

    /**
     * S10, dev: set his souls to {@code n}, clamped to 0..max, and store it. Seeds him if the profile has loaded and he
     * was not yet seeded (a set before the first pass is a set, not a value the seed then overwrites).
     *
     * @return the souls he now has, or -1 if his profile is not loaded (nothing written)
     */
    public int set(UUID id, int n) {
        if (profiles.profile(id).isEmpty()) return -1;
        seeded.add(id);
        pool.setCurrent(id, Souls.RESOURCE, Math.max(0, n));
        store(id);
        return (int) Souls.whole(current(id));
    }

    /**
     * The selftest's restore (S5): his captured souls back. Written to the profile cache and the pool, and he is marked
     * UNSEEDED, so the next pass of the loop seeds the pool from it against the max his RESTORED armor gives (the armor
     * comes back in the same restore, before the loop has reconciled it). Returns what was written to the cache.
     */
    public boolean restore(UUID id, int souls) {
        boolean cached = profiles.setSouls(id, souls);
        seeded.remove(id);
        pool.clear(id, Souls.RESOURCE);
        return cached;
    }

    /** His souls as the bar reads them (0 when absent). */
    public double current(UUID id) {
        return pool.current(id, Souls.RESOURCE);
    }

    public double max(UUID id) {
        return pool.max(id, Souls.RESOURCE);
    }

    public double harvesting(UUID id) {
        return stats.soulHarvestingValue(id);
    }

    public boolean isSeeded(UUID id) {
        return seeded.contains(id);
    }

    /**
     * The value to capture for the selftest snapshot: his STORED souls (the pool's stored amount when seeded, else the
     * profile's), so a capture taken in a pass where the max reads 0 does not capture 0.
     */
    public int capture(UUID id) {
        if (seeded.contains(id)) return storedOrZero(id);
        return profiles.profile(id).map(PlayerProfile::souls).orElse(0);
    }

    /**
     * Quit (S5): his souls from the pool into the profile cache, BEFORE the pool is cleared and the profile saved, and
     * only if he was seeded (an unseeded player's profile still holds the right value). Then forgotten.
     */
    public void onQuit(UUID id) {
        siphons.remove(id);
        if (seeded.remove(id)) profiles.setSouls(id, storedOrZero(id));
    }

    /**
     * SOUL SIPHON (F4): his main hand's Soul Siphon, read by the reconcile loop in the SAME pass, off the SAME item, as
     * the harvesting it hands {@link #reconcile}. None removes the entry.
     */
    public void siphon(UUID id, SoulSiphon.Held held) {
        if (held == null || !held.active()) siphons.remove(id); else siphons.put(id, held);
    }

    /** What {@link #siphon} last kept for him: none when absent. */
    public SoulSiphon.Held siphonOf(UUID id) {
        return siphons.getOrDefault(id, SoulSiphon.Held.NONE);
    }

    /**
     * The timed save's pull (the seat's S1, 2026-12-11; bound as {@code ProfileService.bindFlushPulls}): his souls from
     * the pool into the profile cache by {@link #onQuit}'s call, on {@link #onQuit}'s condition (seeded), and he is NOT
     * forgotten: he plays on. Reaches a value no store followed, a cast's spend of souls from the pool.
     */
    public void pull(UUID id) {
        if (seeded.contains(id)) profiles.setSouls(id, storedOrZero(id));
    }

    /** Server stop (S5): every seeded player's souls into the cache, before {@code ProfileService.saveAllAndClear}. */
    public void saveAll() {
        for (UUID id : Set.copyOf(seeded)) profiles.setSouls(id, storedOrZero(id));
    }

    /** The cache gets the STORED amount, never the clamped read (see {@code ResourcePool.stored}). */
    private void store(UUID id) {
        profiles.setSouls(id, storedOrZero(id));
    }

    private int storedOrZero(UUID id) {
        return (int) Souls.whole(pool.stored(id, Souls.RESOURCE).orElse(0.0));
    }
}
