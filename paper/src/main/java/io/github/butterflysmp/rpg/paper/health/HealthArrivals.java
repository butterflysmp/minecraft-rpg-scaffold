package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ManaArrival;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.ArrivalWindow;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.UnaryOperator;

/**
 * A PLAYER LOGS IN WITH THE HEALTH HE LOGGED OUT WITH; RESPAWN AND FIRST LOGIN ARE FULL (the seat's H1, H3 and H6,
 * 2026-12-03; BEN: "B, what you log out with"). Touches no Bukkit API, so it is a unit row; {@code PlayerHealthSystem}
 * drives it from the join, the respawn, the store's changes and the reconcile loop.
 *
 * <h2>ONE STATE PER PLAYER, AND WHAT EACH SAVES</h2>
 *
 * <ul>
 *   <li><b>PENDING</b> (from the register at a join or a respawn to his restore): the window is open
 *       ({@link ArrivalWindow}). A save carries the CACHED value, which is what his file held (a join) or none (a
 *       respawn: {@link #begin} clears it), never the 100 the register gave him before his max was known.</li>
 *   <li><b>LIVE</b> (from the restore): a save carries his current health, or none if he is at 0.</li>
 *   <li><b>HELD</b> (a selftest run, {@link #hold} to {@link #release}): a save carries the CACHED value, his health at
 *       the run's start, so no mid-run wound reaches his file, even through a stop or a quit before the run's delayed
 *       health write.</li>
 * </ul>
 *
 * A player in no state (not joined, quit, a mob) leaves every save as it was.
 *
 * <h2>AND HIS MANA, ON THE SAME CLOCK (the seat's M1 to M6, 2026-12-05)</h2>
 *
 * BEN, 2026-12-04: <i>"A but when you respawn I want mana and health to be full."</i> Given the pool, this class restores
 * his mana in the same {@link #afterPass} as his health ({@code ManaArrival.resolve}: his saved mana at a join, FULL at
 * a respawn or with none saved, against his real max) and saves it under the same three states (LIVE his current mana,
 * PENDING and HELD the cached value). One window, one condition: never a second clock.
 *
 * <h2>THE RESTORE: ONCE PER JOIN AND ONCE PER RESPAWN</h2>
 *
 * {@link #afterPass} runs at the end of each reconcile pass. It restores only when the caller says the pass had his
 * profile, accessories and build behind it ({@code loaded}, read at the START of that pass), and then closes the window,
 * so no later pass in that life restores again. If the profile never loads he stays PENDING for the session: nothing is
 * restored, nothing live is saved, and {@code ProfileService}'s own failure line is the record.
 */
public final class HealthArrivals {

    private enum State { PENDING, LIVE, HELD }

    private static final String MANA = ResourceCost.DEFAULT_RESOURCE;

    private final CombatantStats stats;
    private final ProfileService profiles;
    private final Consumer<String> log;
    private final LongSupplier tick;
    private final Map<UUID, ArrivalWindow> windows = new ConcurrentHashMap<>();
    private final Map<UUID, State> states = new ConcurrentHashMap<>();
    /** The state a HOLD replaced, put back by {@link #release}. */
    private final Map<UUID, State> beforeHold = new ConcurrentHashMap<>();

    /**
     * LOGIN MANA (the seat's M1 to M6, 2026-12-05; BEN: "A but when you respawn I want mana and health to be full"): his
     * mana rides THIS class's one window, one condition and three states, so it cannot be restored on a different pass
     * from his health or saved under a different state. Null in the health-only shape below.
     */
    private final ResourcePool pool;
    /** His mana just after the register, per pending restore: the window's first reading ({@code ManaArrival.net}). */
    private final Map<UUID, Double> manaAtRegister = new ConcurrentHashMap<>();

    /** The production shape: health AND mana ({@code RpgPlugin}). */
    public HealthArrivals(CombatantStats stats, ProfileService profiles, Consumer<String> log, LongSupplier tick,
                          ResourcePool pool) {
        this.stats = stats;
        this.profiles = profiles;
        this.log = log;
        this.tick = tick;
        this.pool = pool;
    }

    /**
     * The health-only shape, as #433 shipped it. Kept so {@code HealthArrivalsTest} runs byte-identical across the mana
     * change, which is what shows health's behaviour and lines did not move ({@code ResourcePool}'s old constructors were
     * kept for the same proof). Nothing in production builds it.
     */
    public HealthArrivals(CombatantStats stats, ProfileService profiles, Consumer<String> log, LongSupplier tick) {
        this(stats, profiles, log, tick, null);
    }

    /**
     * Called right after the register, at a join or a respawn: opens his window. A RESPAWN also clears the cached saved
     * value, so a quit before the restore saves none and the next join is at full, never a value from before his death.
     */
    public void begin(UUID id, HealthArrival.Cause cause) {
        windows.put(id, new ArrivalWindow(cause, stats.current(id)));
        states.put(id, State.PENDING);
        beforeHold.remove(id);
        if (cause == HealthArrival.Cause.RESPAWN) profiles.setSavedHealth(id, OptionalDouble.empty());
        if (pool == null) return;
        // M3, M5: his mana's first reading, against the register's ceiling (his max-mana stat was just reset with it).
        manaAtRegister.put(id, pool.current(id, MANA));
        if (cause == HealthArrival.Cause.RESPAWN) profiles.setSavedMana(id, OptionalDouble.empty());
    }

    /** Every change the store emits: carried into his window if one is open, ignored otherwise (mobs, a live player). */
    public void observe(HealthChange change) {
        ArrivalWindow window = windows.get(change.target());
        if (window != null) window.observe(change);
    }

    /**
     * The end of one reconcile pass. Restores him if his window is open and {@code loaded} (his profile, accessories and
     * build were loaded when the pass began), and writes the ONE line ({@link HealthArrival#line}).
     *
     * @return the result, or empty when nothing was restored this pass
     */
    public OptionalDouble afterPass(UUID id, String name, boolean loaded) {
        if (!loaded) return OptionalDouble.empty();
        ArrivalWindow window = windows.get(id);
        if (window == null) return OptionalDouble.empty();
        Optional<PlayerProfile> profile = profiles.profile(id);
        if (profile.isEmpty()) return OptionalDouble.empty();
        OptionalDouble target = window.cause() == HealthArrival.Cause.JOIN
                ? profile.get().savedHealth()
                : OptionalDouble.empty();
        double max = stats.max(id);
        double result = HealthArrival.resolve(target, max, window);
        windows.remove(id);
        states.put(id, State.LIVE);
        if (!window.died()) stats.restoreCurrent(id, result);
        log.accept(HealthArrival.line(name, window.cause(), target, max, window.net(), result, tick.getAsLong()));
        if (pool != null) restoreMana(id, name, window.cause(), profile.get());
        return OptionalDouble.of(result);
    }

    /**
     * M1 to M5: his mana, in the SAME pass and by the same condition as his health, AFTER that pass's
     * {@code ManaTransition} (so {@code max} is his real ceiling: base, Mana Bank, accessories, fragments). Restored even
     * if he died in the window: a respawn follows, and fills him (M3). Writes the ONE {@code MANA ARRIVAL} line.
     */
    private void restoreMana(UUID id, String name, HealthArrival.Cause cause, PlayerProfile profile) {
        OptionalDouble target = cause == HealthArrival.Cause.JOIN ? profile.savedMana() : OptionalDouble.empty();
        double max = pool.max(id, MANA);
        double now = pool.current(id, MANA);
        Double registered = manaAtRegister.remove(id);
        double from = registered == null ? now : registered;
        double result = ManaArrival.resolve(target, max, from, now);
        pool.setCurrent(id, MANA, result);
        log.accept(ManaArrival.line(name, cause, target, max, ManaArrival.net(from, now, max), result, tick.getAsLong()));
    }

    /**
     * What a save of his profile carries (bound as {@code ProfileService.bindLiveFields}). Asked on the saving thread;
     * the value is read NOW and the operator holds it.
     */
    public UnaryOperator<PlayerProfile> liveFields(UUID id) {
        State state = states.get(id);
        if (state == null) return UnaryOperator.identity();
        UnaryOperator<PlayerProfile> health = healthFields(id, state);
        if (pool == null) return health;
        UnaryOperator<PlayerProfile> mana = manaFields(id, state);
        return p -> mana.apply(health.apply(p));
    }

    /**
     * M6: his mana in a save, in the SAME state as his health. LIVE writes his current mana, 0 included (0 is a value);
     * a man at 0 HEALTH writes NONE (a quit while dead: his death is a respawn owed, and a respawn is full, M3). Any other
     * state keeps the cached value. ONE {@code MANA SAVE} line, after the {@code HEALTH SAVE} line.
     */
    private UnaryOperator<PlayerProfile> manaFields(UUID id, State state) {
        boolean tracked = stats.tracks(id);
        String current = tracked ? HealthArrival.fmt(pool.current(id, MANA)) : "untracked";
        if (state != State.LIVE || !tracked) {
            log.accept(manaSaveLine(id, state, current, "kept"));
            return UnaryOperator.identity();
        }
        if (!(stats.current(id) > 0.0)) {
            log.accept(manaSaveLine(id, state, current, "none"));
            return PlayerProfile::withoutSavedMana;
        }
        double now = pool.current(id, MANA);
        log.accept(manaSaveLine(id, state, HealthArrival.fmt(now), HealthArrival.fmt(now)));
        return p -> p.withSavedMana(now);
    }

    /**
     * ONE LINE PER SAVE of a tracked player's profile, the twin of {@code HEALTH SAVE} and AFTER it:
     * {@code MANA SAVE player=<uuid> state=<live|pending|held> current=<the pool's|untracked> writes=<v|none|kept>
     * tick=<t>}. A line of its own, not fields on {@code HEALTH SAVE}: GATE-login-health (frozen) binds that line whole.
     */
    private String manaSaveLine(UUID id, State state, String current, String writes) {
        return "MANA SAVE player=" + id + " state=" + state.name().toLowerCase(java.util.Locale.ROOT)
                + " current=" + current + " writes=" + writes + " tick=" + tick.getAsLong();
    }

    /** His health in a save: the body {@link #liveFields} had before mana, unchanged. */
    private UnaryOperator<PlayerProfile> healthFields(UUID id, State state) {
        boolean tracked = stats.tracks(id);
        if (state != State.LIVE || !tracked) {
            log.accept(saveLine(id, state, tracked ? HealthArrival.fmt(stats.current(id)) : "untracked", "kept"));
            return UnaryOperator.identity();
        }
        double now = stats.current(id);
        log.accept(saveLine(id, state, HealthArrival.fmt(now), now > 0.0 ? HealthArrival.fmt(now) : "none"));
        // At 0 (he quit dead) this stores ABSENT: PlayerProfile.withSavedHealth stores no key for 0, and that one rule is
        // the only one (a second "now > 0" test here was measured redundant by mutation and removed).
        return p -> p.withSavedHealth(now);
    }

    /**
     * ONE LINE PER SAVE of a tracked player's profile, by named fields:
     * {@code HEALTH SAVE player=<uuid> state=<live|pending|held> current=<the store's|untracked> writes=<v|none|kept>
     * tick=<t>}. {@code kept} means the save carries the cached value unchanged. The uuid, not the name: a save point
     * holds only the id.
     */
    private String saveLine(UUID id, State state, String current, String writes) {
        return "HEALTH SAVE player=" + id + " state=" + state.name().toLowerCase(java.util.Locale.ROOT)
                + " current=" + current + " writes=" + writes + " tick=" + tick.getAsLong();
    }

    /**
     * H6: a selftest run starts. His saved health is frozen at {@code health} (his live value at the run's start). Only
     * from LIVE: before his restore the store holds the register's 100, which is not his health, and the cache already
     * holds the right value.
     */
    public void hold(UUID id, double health) {
        if (pool != null) {
            throw new IllegalStateException("mana is carried: hold(id, health, mana), or a run's spend reaches his file");
        }
        holdBoth(id, health, Double.NaN);
    }

    /**
     * H6 and M6: a selftest run starts. His saved health AND his saved mana are frozen at their values at the run's start
     * ({@code mana}: the snapshot's). Only from LIVE, for health's reason.
     */
    public void hold(UUID id, double health, double mana) {
        holdBoth(id, health, mana);
    }

    private void holdBoth(UUID id, double health, double mana) {
        if (states.get(id) != State.LIVE) return;
        State was = State.LIVE;
        profiles.setSavedHealth(id, health > 0.0 ? OptionalDouble.of(health) : OptionalDouble.empty());
        if (pool != null) profiles.setSavedMana(id, OptionalDouble.of(mana));
        beforeHold.put(id, was);
        states.put(id, State.HELD);
    }

    /** H6: the run's restore has written his health back to the store. The state the hold replaced returns. */
    public void release(UUID id) {
        State was = beforeHold.remove(id);
        if (was != null && states.get(id) == State.HELD) states.put(id, was);
    }

    /** His quit, AFTER {@code ProfileService.onQuit} has captured his live fields. */
    public void forget(UUID id) {
        windows.remove(id);
        states.remove(id);
        beforeHold.remove(id);
        manaAtRegister.remove(id);
    }
}
