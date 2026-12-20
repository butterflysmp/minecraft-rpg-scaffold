package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.core.progression.LevelWords;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Holds the profile of every player currently on this server, and pushes it back
 * to the repository when they leave.
 *
 * Every callback in here runs on the repository's I/O thread. NOTHING here may
 * touch the Bukkit API -- that is the same rule as the PacketEvents contract,
 * for the same reason. (setCell is the one method called FROM the command
 * thread instead; it still touches no Bukkit API, so the rule holds either way.)
 *
 * A player is keyed to the *future* of their profile, not the profile itself,
 * because a player can quit before the load completes. Chaining the save onto
 * the load future means a fast rejoin cannot race, and a failed load can never
 * be mistaken for "no data" and overwrite a good file with a fresh profile.
 */
public final class ProfileService {

    private final PlayerRepository repository;
    private final Logger log;
    private final LongSupplier clock;
    private final Map<UUID, CompletableFuture<PlayerProfile>> profiles = new ConcurrentHashMap<>();
    /** H1: see {@link #bindLiveFields}. Volatile: bound once in onEnable, read on every save. */
    private volatile Function<UUID, UnaryOperator<PlayerProfile>> liveFields = id -> UnaryOperator.identity();
    /** S1: see {@link #bindFlushPulls}. Volatile, bound once in onEnable; nothing is pulled until bound. */
    private volatile Consumer<UUID> pullSouls = id -> { };
    private volatile Consumer<UUID> pullQuiver = id -> { };

    public ProfileService(PlayerRepository repository, Logger log, LongSupplier clock) {
        this.repository = repository;
        this.log = log;
        this.clock = clock;
    }

    public void onJoin(UUID playerId) {
        CompletableFuture<PlayerProfile> loading = repository.load(playerId)
                .thenApply(found -> found.orElseGet(() -> PlayerProfile.fresh(playerId)));

        loading.exceptionally(error -> {
            // A corrupt file, or one from a newer server. Leave it alone: the
            // player has no profile this session, and quit() will not save over it.
            log.log(Level.SEVERE, "Failed to load profile for " + playerId
                    + "; their data will not be touched this session", error);
            return null;
        });
        // H3 (2026-12-03): ONE LINE when the load succeeds, with the health his file held, so a reading can place his
        // restore after it. On the I/O thread: a log call, no Bukkit, so no tick (the log's own time orders it).
        loading.thenAccept(profile -> log.info("PROFILE LOADED player=" + playerId + " health="
                + (profile.savedHealth().isPresent()
                        ? io.github.butterflysmp.rpg.core.combat.stat.HealthArrival.fmt(profile.savedHealth().getAsDouble())
                        : "none")));

        profiles.put(playerId, loading);
    }

    public void onQuit(UUID playerId) {
        CompletableFuture<PlayerProfile> loading = profiles.remove(playerId);
        if (loading == null) return;

        // H1: his live fields CAPTURED NOW, on the quit's own thread, though the save may run later on the I/O thread.
        UnaryOperator<PlayerProfile> live = live(playerId);
        loading.thenCompose(profile -> repository.save(live.apply(profile).withLastSeen(clock.getAsLong())))
                .exceptionally(error -> {
                    log.log(Level.SEVERE, "Failed to save profile for " + playerId, error);
                    return null;
                });
    }

    /**
     * S1 (the seat's brief, 2026-12-11; Ben: "Yes regular auto save is good."): PERSIST ONE ONLINE PLAYER'S PROFILE AND
     * KEEP HIS CACHE ENTRY. The timed save's write ({@code ProfileAutosave}); nothing else calls it.
     *
     * <p><b>What it writes is what his quit would write.</b> First his live souls and his quiver are pulled into the
     * cache by the calls his quit makes ({@link #bindFlushPulls}: {@code SoulsService.pull}, {@code PlayerQuivers.pull},
     * which store as {@code onQuit} does but forget nothing). Then the cached profile with his live fields applied
     * ({@link #bindLiveFields}: his health and mana, read at this moment) and stamped last-seen, as {@link #onQuit}
     * stamps it. That profile goes back into the cache, so he plays on from what was written, and to the repository.
     *
     * <p><b>S4, a failed write:</b> logged once, at WARNING, with his name, his id and the cause; the answer is false
     * and his cache entry is kept. Nothing is retried here: the next timer run writes again.
     *
     * <h2>S5, THE THREADS (READ in this repo, 2026-12-11)</h2>
     * <ul>
     *   <li><b>The cache</b> is a {@code ConcurrentHashMap} of futures (the {@code profiles} field), but every writer
     *       of one player's entry reads it and then puts it, without a lock ({@link #update}, {@link #setSouls},
     *       {@link #setQuiver}, {@link #addLifetimeXp}, and this). Two writers of one player on two threads could lose
     *       one write. Today every writer is on the server thread: commands, events, his quit.</li>
     *   <li><b>The live fields</b> ({@code HealthArrivals.liveFields}) read his health store and resource pool on the
     *       calling thread, "the value is read NOW". <b>The pulls</b> read the souls pool and the quiver map on the
     *       calling thread, and {@code PlayerQuivers} states that every caller is on the player's own thread.</li>
     *   <li><b>The disk write</b> runs on the repository's executor ({@code FilePlayerRepository.save},
     *       {@code CompletableFuture.runAsync(..., io)}), so this call does not wait for the disk.</li>
     * </ul>
     * <b>The contract: call it on the thread that owns this player, never from an async task or a packet thread.</b>
     * His entity scheduler is that thread. On Paper it is the server thread (READ, the pinned server:
     * {@code MinecraftServer.tickChildren} runs {@code EntityScheduler.executeTick}, offset 81), the same thread as
     * every other writer above, so the flush is safe from it.
     *
     * @return true once written; false if his profile is not loaded, could not be read, is not tracked, or the write
     *         failed (logged)
     */
    public CompletableFuture<Boolean> flush(UUID playerId, String name) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return CompletableFuture.completedFuture(false);
        }
        pullSouls.accept(playerId);    // his live souls into the cache, as his quit's SoulsService.onQuit does
        pullQuiver.accept(playerId);   // his quiver into the cache, settled in full, as his quit's PlayerQuivers.onQuit does
        PlayerProfile current = profiles.get(playerId).getNow(null);   // re-read: the pulls replaced the entry
        if (current == null) return CompletableFuture.completedFuture(false);

        PlayerProfile written = live(playerId).apply(current).withLastSeen(clock.getAsLong());
        profiles.put(playerId, CompletableFuture.completedFuture(written));   // KEPT: he plays on
        return repository.save(written).handle((ok, error) -> {
            if (error == null) return true;
            Throwable cause = error instanceof java.util.concurrent.CompletionException && error.getCause() != null
                    ? error.getCause() : error;
            log.log(Level.WARNING, "Failed to flush the profile of " + name + " (" + playerId
                    + "); kept in memory, and the next timed save writes it again", cause);
            return false;
        });
    }

    /**
     * S1: what {@link #flush} pulls into the cache before it writes: his live souls ({@code SoulsService.pull}) and his
     * quiver ({@code PlayerQuivers.pull}). Bound once by {@code RpgPlugin}, beside {@link #bindLiveFields}; a pull
     * left unbound pulls nothing, so the binding is held by a wiring test.
     */
    public void bindFlushPulls(Consumer<UUID> souls, Consumer<UUID> quiver) {
        this.pullSouls = souls;
        this.pullQuiver = quiver;
    }

    /**
     * Run something once this player's load has SETTLED -- succeeded or failed -- and never before.
     *
     * <h2>WHY THIS EXISTS: {@link #profile} CANNOT BE ASKED AT JOIN TIME</h2>
     *
     * Every other caller reads {@code profile()} from a COMMAND, which a player types seconds after
     * joining, so the load has long since finished. <b>The Nexus is the first consumer that runs on
     * the join tick itself</b>, twelve lines after {@code onJoin} starts the disk read -- where
     * {@code profile()} returns empty essentially always, and a caller that treats that as "no
     * preference" silently gets the default for every player on every join.
     *
     * <p>That is not a corner case; it is the DEFAULT outcome of the obvious code. So the obvious
     * code is not available, and this is the alternative.
     *
     * <h2>EMPTY MEANS "NO STORED PREFERENCE, PERMANENTLY", NOT "NOT YET"</h2>
     *
     * <b>This is the whole point of settling.</b> {@code profile()}'s empty collapses three
     * situations -- never tracked, still loading, failed -- and a caller cannot tell the transient
     * one from the permanent ones. Here the transient case is gone by construction: the action does
     * not run until the future completes. What is left is permanent for this session, so a caller
     * may treat empty as a final answer and use its default.
     *
     * <p><b>A fresh player is NOT an empty case</b>, which is worth stating because it is the one
     * people assume. {@code onJoin} maps a missing file to {@link PlayerProfile#fresh}, so someone
     * with no saved data arrives here as a PRESENT profile carrying defaults. Empty here means the
     * file was unreadable, or the player is not tracked at all.
     *
     * <p><b>THREADING: the action runs on the repository's I/O thread</b> -- or on the calling
     * thread, if the load already finished. Either way the class rule applies and this method
     * cannot relax it: <b>the action must not touch the Bukkit API.</b> A caller that needs to
     * (the Nexus does -- it writes an inventory) must hop with
     * {@code Scheduler.onEntity} inside its own action, and check the player is still online,
     * because a load can settle after they have left.
     */
    public void whenSettled(UUID playerId, Consumer<Optional<PlayerProfile>> action) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null) {
            // Never tracked, or already quit. Settled by definition, and the answer is "nothing".
            action.accept(Optional.empty());
            return;
        }
        loading.whenComplete((profile, error) ->
                action.accept(error == null ? Optional.ofNullable(profile) : Optional.empty()));
    }

    /**
     * WHY a read or a write was refused -- the distinction {@link #profile} throws away.
     *
     * <h2>TWO OF THESE ARE THE SAME EMPTY OPTIONAL AND THE PLAYER MUST BE TOLD DIFFERENT THINGS</h2>
     *
     * {@code profile()} answers {@code Optional.empty()} for three situations and every caller has
     * had to guess which; they all guessed <b>LOADING</b>, and say <i>"try again in a moment"</i>.
     *
     * <p><b>For {@link #UNREADABLE} that sentence is a lie.</b> The load already finished and
     * failed. Nothing will ever complete, so "in a moment" never arrives, and the player retries
     * until they give up and report it as the feature being broken. It is the difference between
     * <i>wait</i> and <i>this will not work today</i>, and only this type can carry it.
     *
     * <p><b>Note what is NOT here: a fresh player.</b> {@link #onJoin} maps a missing file to
     * {@link PlayerProfile#fresh}, so someone with no saved data is {@link #READY} carrying
     * defaults. "No file" is not a failure and never reaches these arms.
     */
    public enum Availability {
        /** Loaded, present, writable. */
        READY,
        /** The disk read is still in flight. TRANSIENT -- retrying genuinely works. */
        LOADING,
        /** The read finished and failed: corrupt, or from a newer server. PERMANENT this session. */
        UNREADABLE,
        /** Not tracked at all -- never joined, or already quit. */
        UNTRACKED
    }

    /**
     * What every surface says while a profile is still on its way.
     *
     * <p>ONE constant because FOUR command sites and the settings screen say it. It was four copies
     * of a literal before the settings screen would have made a fifth.
     */
    public static final String STILL_LOADING = "Your profile is still loading -- try again in a moment.";

    /**
     * What every surface says when the profile cannot be read at all.
     *
     * <p><b>It deliberately does NOT say "try again".</b> This is the permanent arm: the read
     * finished and failed, so a retry is the one thing that cannot help. It names the consequence
     * the player can act on -- their settings will not stick -- and rejoining is the only thing
     * that re-attempts the read.
     */
    public static final String UNREADABLE_PROFILE =
            "Your profile could not be read, so changes cannot be saved. Try rejoining.";

    /**
     * Why a read or write would be refused right now, without performing one.
     *
     * <p>The three refusal arms are the same triple {@link #profile} and {@link #setCell} guard with;
     * this returns WHICH rather than collapsing them.
     */
    public Availability availability(UUID playerId) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null) return Availability.UNTRACKED;
        if (!loading.isDone()) return Availability.LOADING;
        if (loading.isCompletedExceptionally()) return Availability.UNREADABLE;
        return loading.getNow(null) == null ? Availability.UNREADABLE : Availability.READY;
    }

    /**
     * Move this player's Nexus star to a different hotbar slot, and persist it.
     *
     * <h2>THE SECOND WRITER, AND IT IS THE FIRST ONE A MENU DRIVES</h2>
     *
     * Modelled on what is now {@link #setCell} (then {@code setKit}), deliberately, down to the guard and the cache replacement: the
     * cached future is swapped so the very next read -- which is {@code NexusSlots.lockedSlotOf},
     * a few lines later on the click -- sees the new slot rather than the old one.
     *
     * <p><b>UNVALIDATED HERE.</b> The hotbar bound lives at {@code NexusSlots.validSlotOr} and the
     * caller applies it; this class knows nothing about inventories, the same way
     * {@code PlayerProfile.withNexusSlot} does not.
     *
     * <p>Touches no Bukkit API, per the class rule. <b>Re-placing the star is the caller's job</b>,
     * on the caller's thread, after this returns -- exactly as minting weapons is
     * the command's job after {@code setCell} (it was {@code applyKit} minting weapons after {@code setKit}, before kits were removed).
     *
     * @return false if the profile is not loaded or could not be read. <b>The caller must say WHICH
     *         using {@link #availability}</b> -- "try again in a moment" is wrong for the
     *         unreadable arm and that is the whole reason that enum exists.
     */
    public boolean setNexusSlot(UUID playerId, int slot) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return false;
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;

        PlayerProfile updated = live(playerId).apply(current.withNexusSlot(slot));
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        repository.save(updated).exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to persist Nexus slot change for " + playerId, error);
            return null;
        });
        return true;
    }

    /**
     * Add earned XP to a player's lifetime total, and say whether that crossed a level boundary.
     *
     * <p>Called from the {@code PlayerExpChangeEvent} handler in {@code RpgListeners}, on the main
     * thread, once per orb picked up. Touches no Bukkit API, like everything else here.
     *
     * <h2>*** THIS IS THE ONLY WRITER OF {@code lifetimeXp}, AND IT ONLY EVER ADDS. ***</h2>
     *
     * The monotonicity {@code PlayerLevel} relies on is a property of this method, not of the
     * record -- {@code PlayerProfile.withLifetimeXp} would happily take a smaller number.
     * <b>A negative or zero amount is ignored</b> rather than refused: {@code setAmount(-1)} from
     * another plugin is a thing that can happen, and losing progression to it is worse than
     * dropping it on the floor.
     *
     * <h2>WHEN IT WRITES TO DISK, AND THE COST OF THE ANSWER</h2>
     *
     * <b>Every gain updates the cache; only a LEVEL CHANGE writes to disk.</b>
     *
     * <p>{@link #setNexusSlot} writes through on every call and is right to -- it is a deliberate,
     * rare choice. <b>This fires once per orb</b>, so the same policy would be a file write per orb
     * per player, which is the shape of thing this project is told to treat as a forty-player
     * problem rather than a one-player one.
     *
     * <p>The cache is persisted by {@link #onQuit} and {@link #saveAllAndClear}, exactly as
     * {@code lastSeenEpochMillis} always has been, and since 2026-12-11 by {@link #flush}, the timed
     * save every 1200 ticks. <b>The accepted cost, said out loud: a server that dies without running
     * any of those loses whatever has been earned since the last level-up.</b> With the timer, that is
     * at most his last 1200 ticks, unless a selftest run held the timer off.
     *
     * <p><b>THE BOUND IS ONE RUNG OF THE CURVE, AND NEAR THE CAP THAT IS NOT SMALL.</b> An earlier
     * draft of this sentence said <i>"bounded by one level, never by a whole session"</i>, and the
     * second half is <b>false</b>: rung 98 is <b>400,000 XP</b>, which can span several sessions of
     * play. <b>The write-on-level-change bounds the loss in LEVELS, not in TIME</b>, and the two
     * diverge exactly where a player has the most to lose.
     *
     * <p>It is still the right trade against a file write per orb per player -- but the cost is
     * stated honestly so the next person can re-rule it rather than inheriting a comfortable
     * number.
     *
     * @return the new lifetime total, or empty if the profile is not loaded or could not be read.
     *         <b>Empty is not an error the caller should report</b>: an orb picked up during the
     *         join-tick load window is a normal event, and the alternative is a chat line nobody
     *         can act on.
     */
    public OptionalLong addLifetimeXp(UUID playerId, long amount) {
        if (amount <= 0) return OptionalLong.empty();

        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return OptionalLong.empty();
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return OptionalLong.empty();

        long before = current.lifetimeXp();
        long after = PlayerLevel.plus(before, amount);

        PlayerProfile updated = current.withLifetimeXp(after);
        boolean levelled = PlayerLevel.levelFor(before) != PlayerLevel.levelFor(after);
        if (levelled) updated = live(playerId).apply(updated);   // H1: a write-through carries his live fields
        profiles.put(playerId, CompletableFuture.completedFuture(updated));

        if (levelled) {
            repository.save(updated).exceptionally(error -> {
                log.log(Level.SEVERE, "Failed to persist level-up for " + playerId, error);
                return null;
            });
        }
        // THE LEVEL-UP ANNOUNCEMENT (Ben, 2026-12-19): ONE per gain, the EFFECTIVE level before against after, carrying
        // the final level. After the cache and the save, so a listener that throws cannot cost the gain. Called on this
        // method's own thread: the PlayerExpChangeEvent handler's, the server thread.
        java.util.OptionalInt up = LevelWords.announcedLevel(before, after);
        if (up.isPresent()) levelUps.levelledUp(playerId, PlayerLevel.effectiveLevel(before), up.getAsInt());
        return OptionalLong.of(after);
    }

    /**
     * Told when a gain raises a player's EFFECTIVE level ({@link LevelWords#announcedLevel}). Bound once by
     * {@code RpgPlugin} to {@code LevelUpAnnouncer}; nothing is told until bound. {@link #setLifetimeXp} never tells it:
     * an operator setting a level is not a player levelling up (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
     */
    @FunctionalInterface
    public interface LevelUps {
        /** Runs on the thread that called {@link #addLifetimeXp}. */
        void levelledUp(UUID playerId, int fromEffectiveLevel, int toEffectiveLevel);
    }

    /** Volatile: bound once in onEnable, read on every gain. */
    private volatile LevelUps levelUps = (id, from, to) -> { };

    /** {@link LevelUps}: bound once by {@code RpgPlugin}, beside {@link #bindLiveFields}. */
    public void bindLevelUps(LevelUps levelUps) {
        this.levelUps = java.util.Objects.requireNonNull(levelUps);
    }

    /**
     * Set a player's lifetime XP to an absolute value. <b>Operator tooling only.</b>
     *
     * <h2>*** THIS IS THE ONE PLACE THE MONOTONIC INVARIANT CAN BE BROKEN, AND IT IS DELIBERATE ***</h2>
     *
     * {@code PlayerLevel} states that lifetime XP never decreases, and every other writer obeys it:
     * {@link #addLifetimeXp} only adds, the enchant table and the grindstone cannot reach the field
     * at all, and {@code PlayerExpChangeEvent} only ever carries an earned amount.
     * <b>{@code /rpg playerxp set} can lower it, on purpose.</b>
     *
     * <p><b>Read that as an OPERATOR EXCEPTION, not as the invariant being false.</b> The rule is
     * what the GAME does; this is a hand on the dial. A reader who finds the invariant asserted in
     * {@code PlayerLevel} and contradicted here has found this sentence, which is the point --
     * without it the natural move is to "fix" one of the two, and either fix is wrong.
     *
     * <p><b>Writes through on every call</b>, unlike {@link #addLifetimeXp}. A command is rare and
     * deliberate, which is exactly {@link #setNexusSlot}'s argument; and an operator staging a gate
     * row wants the value on disk before they do anything else with it.
     *
     * <p>Negative input is floored at zero -- below zero is not a lower level, it is the same
     * level 1 with a number that reads as corrupt to the next person who opens the file.
     *
     * @return false if the profile is not loaded or could not be read, so the command can say so.
     */
    public boolean setLifetimeXp(UUID playerId, long lifetimeXp) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return false;
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;

        PlayerProfile updated = live(playerId).apply(current.withLifetimeXp(Math.max(0L, lifetimeXp)));
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        repository.save(updated).exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to persist lifetime XP change for " + playerId, error);
            return null;
        });
        return true;
    }

    /**
     * Switch a player's Nexus star on or off, and persist it.
     *
     * <p><b>SINCE S9 (2026-12-06) NOTHING READS WHAT THIS WRITES.</b> The Nexus is always on: the Settings toggle that
     * called this is gone, and the {@code starEnabled} field is kept in the file and ignored. Its one caller in main is
     * the selftest's {@code STAR_FIELD} staging, which writes {@code false} so a gate can show that a stored off is
     * read as on. It stays a write-through setter, so {@code ProfileServiceHealthTest} keeps counting it.
     *
     * <p><b>Writes through on every call</b>, like {@link #setNexusSlot} and for its reason: a
     * setting is rare and deliberate, and the value must be on disk before the player quits or the
     * star comes back on their next join.
     *
     * <p><b>It takes a PRIMITIVE and never writes {@code null} back.</b> The null on
     * {@code PlayerProfile.starEnabledOrNull} is a fact about a FILE that has never carried the
     * key; it is not a state anyone chooses, and letting a caller set one would reintroduce the
     * ambiguity the boxed component exists to resolve.
     *
     * @return false if the profile is not loaded or could not be read, so the caller can say which.
     */
    /**
     * Record that this player's ender chest has been copied into the vault.
     *
     * <h2>*** THE STAMP IS WRITTEN AFTER THE ITEMS, NEVER BEFORE, AND THE ORDER IS THE WHOLE
     * GUARANTEE ***</h2>
     *
     * The caller ({@code NexusVaultMenu}) writes the vault page first and only calls this if that
     * write was ACCEPTED. Reverse the two and a crash in between leaves a player stamped as migrated
     * with an empty page 1 -- their chest is still full, and <b>nothing will ever copy it again</b>,
     * because the flag says it already happened. Items they can see in no container.
     *
     * <p>The opposite order is survivable and is the one chosen: items copied, stamp not written,
     * so the next open copies again -- into cells that are now OCCUPIED, which
     * {@code VaultMigrationPlan} skips. The failure repeats harmlessly instead of hiding.
     *
     * <p>Same shape as {@link #setNexusSlot}: cache first, then the save, and a failed save logs
     * rather than throwing. <b>A failed stamp write is the survivable direction</b> -- it re-runs a
     * skip-everything migration on the next open.
     *
     * @return false if the profile is not loaded, in which case nothing was cached or written.
     */
    public boolean setVaultMigrated(UUID playerId) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return false;
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;

        PlayerProfile updated = live(playerId).apply(current.withVaultMigrated(true));
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        repository.save(updated).exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to persist the vault migration stamp for " + playerId
                    + "; their ender chest was copied and the migration will run again next time,"
                    + " skipping the cells it already filled", error);
            return null;
        });
        return true;
    }

    public boolean setStarEnabled(UUID playerId, boolean enabled) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return false;
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;

        PlayerProfile updated = live(playerId).apply(current.withStarEnabled(enabled));
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        repository.save(updated).exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to persist Nexus star toggle for " + playerId, error);
            return null;
        });
        return true;
    }

    /**
     * Switch the Ability Stone on or off (PLAN-build-system.md section 2.5). {@link #setStarEnabled}'s
     * contract exactly: refused (false) while the profile is loading, unreadable or untracked;
     * otherwise the cached profile is replaced and written through.
     */
    public boolean setStoneEnabled(UUID playerId, boolean enabled) {
        return update(playerId, current -> current.withStoneEnabled(enabled), "Ability Stone toggle");
    }

    /**
     * Move the Ability Stone. Unvalidated here, for {@link #setNexusSlot}'s reason: the caller
     * ({@code NexusSlotPickerMenu}) asks {@code LockedSlots} first, and the effective slot is
     * re-derived through it on every read, so a hand-edited value cannot land the stone off the hotbar.
     */
    public boolean setStoneSlot(UUID playerId, int slot) {
        return update(playerId, current -> current.withStoneSlot(slot), "Ability Stone slot change");
    }

    /**
     * THE READ OF max_summons (the Summoner slice, PR 1, 2026-11-24): the profile's base (absent = 1, Ben's default) plus
     * every active gear grant, through {@code MaxSummons.effective}. <b>No gear grants it in this slice</b>, so the grants
     * are empty here; the first piece that grants it adds its read at this one place.
     *
     * <p><b>UNKNOWN IS EMPTY, NOT A NUMBER</b> (loading, unreadable or untracked). The opposite of {@link #starEnabled}'s
     * lean, and for the opposite reason: reading unknown as 1 would let a cast through on a profile that may hold 0, and
     * reading it as 0 would print the cap's refusal for a reason that is not the cap. The cast (a later PR) says which.
     */
    public java.util.OptionalInt maxSummons(UUID playerId, java.util.List<Integer> gearGrants) {
        // B6 (PLAN-armor-sets.md, 2026-11-25): the first gear that grants it is the copper set, and its read is the
        // CALLER's (the cast and /rpg maxsummons, each with the player in hand): ArmorSetItems.contributions(...)
        // .summonGrants(). This one place still does the sum.
        return profile(playerId)
                .map(p -> java.util.OptionalInt.of(io.github.butterflysmp.rpg.core.summon.MaxSummons.effective(
                        p.maxSummonsOrNull(), gearGrants)))
                .orElse(java.util.OptionalInt.empty());
    }

    /**
     * The dev override of max_summons's base ({@code /rpg maxsummons}): a value, or {@code null} to clear it back to
     * the default. {@link #setStarEnabled}'s contract: refused (false) while the profile is loading, unreadable or
     * untracked; otherwise written through.
     */
    public boolean setMaxSummonsBase(UUID playerId, Integer baseOrNull) {
        return update(playerId, current -> current.withMaxSummonsBase(baseOrNull), "max_summons override");
    }

    /** Is this player's Ability Stone switched on? Unknown reads as ON, {@link #starEnabled}'s rule and reason. */
    public boolean stoneEnabled(UUID playerId) {
        return profile(playerId).map(PlayerProfile::stoneEnabled).orElse(true);
    }

    /**
     * Save where this player goes back to when he leaves a fight's own world (the F8 brief, section 4 c; C5: through
     * {@code PlayerRepository}, never a file of the fight's own). {@link #setStarEnabled}'s contract: refused (false)
     * while the profile is loading, unreadable or untracked, and the fight refuses entry then.
     */
    public boolean setFightReturn(UUID playerId, io.github.butterflysmp.rpg.storage.FightReturn back) {
        return update(playerId, current -> current.withFightReturn(back), "fight return");
    }

    /** He has been returned: clear the pending return. */
    public boolean clearFightReturn(UUID playerId) {
        return update(playerId, PlayerProfile::withoutFightReturn, "fight return clear");
    }

    /** The pending fight return, if the profile is loaded and has one. */
    public Optional<io.github.butterflysmp.rpg.storage.FightReturn> fightReturn(UUID playerId) {
        return profile(playerId).flatMap(PlayerProfile::fightReturn);
    }

    /**
     * He has been told his element was reset (Update 6, K2, 2026-12-20; {@code ElementResetNotice}): clear the pending
     * notice and write it through, so the next login does not tell him again. {@link #setFightReturn}'s contract.
     */
    public boolean clearElementReset(UUID playerId) {
        return update(playerId, PlayerProfile::withoutElementReset, "element reset notice clear");
    }

    /** The shared body of the two stone setters: the same shape as every setter above, written once. */
    private boolean update(UUID playerId, java.util.function.UnaryOperator<PlayerProfile> change, String what) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return false;
        }
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;

        PlayerProfile updated = live(playerId).apply(change.apply(current));
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        repository.save(updated).exceptionally(error -> {
            log.log(Level.SEVERE, "Failed to persist " + what + " for " + playerId, error);
            return null;
        });
        return true;
    }

    /**
     * Put his CURRENT SOULS into the cached profile (the seat's S5, 2026-11-28). <b>CACHE ONLY, NO DISK WRITE</b>, by
     * {@link #addLifetimeXp}'s discipline and for its reason: a gain comes once per kill, and a file write per kill per
     * player is the forty-player shape this project refuses. The cache reaches the disk with the next save of this
     * profile: {@link #onQuit}, {@link #saveAllAndClear}, any write-through setter (a cell pick, a level-up), or, since
     * 2026-12-11, {@link #flush}, the timed save every 1200 ticks.
     * <b>The accepted cost: a server that dies without running any of those loses the souls changed since the last save
     * of his profile.</b>
     *
     * @return false if the profile is not loaded or could not be read; nothing is cached then.
     */
    public boolean setSouls(UUID playerId, int souls) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) return false;
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;
        if (current.souls() == Math.max(0, souls)) return true;
        profiles.put(playerId, CompletableFuture.completedFuture(current.withSouls(souls)));
        return true;
    }

    /**
     * Put the ARROWS IN HIS QUIVER into the cached profile (the seat's Q5, 2026-12-07). {@link #setSouls}' twin: CACHE
     * ONLY, NO DISK WRITE. Its callers are {@code PlayerQuivers.onQuit} and {@code PlayerQuivers.saveAll}, which run
     * before {@link #onQuit} and {@link #saveAllAndClear} write the profile; a running reload has been settled into the
     * count by then.
     *
     * @return false if the profile is not loaded or could not be read; nothing is cached then.
     */
    public boolean setQuiver(UUID playerId, int arrows) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) return false;
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;
        profiles.put(playerId, CompletableFuture.completedFuture(current.withQuiver(arrows)));
        return true;
    }

    /**
     * Put his SAVED HEALTH into the cached profile (the seat's H1, 2026-12-03): a value, or empty for "none saved" (the
     * next join is at full). <b>CACHE ONLY, NO DISK WRITE</b>, {@link #setSouls}' discipline. Its callers are the
     * respawn (empty: a respawn is at full) and the selftest's hold; the live value reaches every save through
     * {@link #bindLiveFields}.
     *
     * @return false if the profile is not loaded or could not be read; nothing is cached then.
     */
    public boolean setSavedHealth(UUID playerId, java.util.OptionalDouble health) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) return false;
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;
        PlayerProfile updated = health.isPresent() ? current.withSavedHealth(health.getAsDouble()) : current.withoutSavedHealth();
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        return true;
    }

    /**
     * Put his SAVED MANA into the cached profile (the seat's M6, 2026-12-05): a value, or empty for "none saved" (the next
     * join is at full). {@link #setSavedHealth}'s twin, CACHE ONLY. Its callers are the respawn (empty) and the selftest's
     * hold; the live value reaches every save through {@link #bindLiveFields}.
     *
     * @return false if the profile is not loaded or could not be read; nothing is cached then.
     */
    public boolean setSavedMana(UUID playerId, java.util.OptionalDouble mana) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) return false;
        PlayerProfile current = loading.getNow(null);
        if (current == null) return false;
        PlayerProfile updated = mana.isPresent() ? current.withSavedMana(mana.getAsDouble()) : current.withoutSavedMana();
        profiles.put(playerId, CompletableFuture.completedFuture(updated));
        return true;
    }

    /**
     * H1: WHAT EVERY SAVE OF A LIVE PLAYER'S PROFILE CARRIES THAT THE CACHE DOES NOT (his current health, from
     * {@code HealthArrivals.liveFields}). Asked ON THE CALLER'S THREAD at each save point, and the operator it returns
     * holds the values read at that moment, so a save that runs later on the I/O thread reads nothing live. The save
     * points, READ: {@link #onQuit}, {@link #saveAllAndClear}, and every write-through setter. Identity until bound.
     */
    public void bindLiveFields(Function<UUID, UnaryOperator<PlayerProfile>> liveFields) {
        this.liveFields = liveFields;
    }

    private UnaryOperator<PlayerProfile> live(UUID playerId) {
        return liveFields.apply(playerId);
    }

    /** The profile, if it has finished loading and did not fail. */
    public Optional<PlayerProfile> profile(UUID playerId) {
        CompletableFuture<PlayerProfile> loading = profiles.get(playerId);
        if (loading == null || !loading.isDone() || loading.isCompletedExceptionally()) {
            return Optional.empty();
        }
        return Optional.ofNullable(loading.getNow(null));
    }

    /**
     * Pick a (class, element) cell and persist it. <b>Nothing is granted</b>: the kit's weapons and
     * unlocked abilities are gone (PLAN-build-system.md section 2.1, ruling 6), and
     * {@link PlayerProfile#withCell} writes the retired {@code unlockedAbilities} empty.
     *
     * Called on the command thread (not the I/O thread), so it reads the cached profile
     * synchronously the way {@link #profile(UUID)} does. Touches no Bukkit API.
     *
     * @return false if the profile is not loaded yet or failed to load -- the caller
     *         should tell the player to try again rather than silently doing nothing.
     */
    public boolean setCell(UUID playerId, String classId, String elementId) {
        return update(playerId, current -> current.withCell(classId, elementId), "cell change");
    }

    public int trackedPlayers() {
        return profiles.size();
    }

    /**
     * Flush everyone still online. Called from onDisable, where the server is
     * shutting down and PlayerQuitEvent is not guaranteed to fire for everyone.
     */
    public CompletableFuture<Void> saveAllAndClear() {
        CompletableFuture<?>[] pending = profiles.keySet().stream()
                .toList().stream()
                .map(id -> {
                    CompletableFuture<PlayerProfile> loading = profiles.remove(id);
                    if (loading == null) return CompletableFuture.completedFuture(null);
                    UnaryOperator<PlayerProfile> live = live(id);   // H1: captured now, as onQuit does
                    return loading
                            .thenCompose(p -> repository.save(live.apply(p).withLastSeen(clock.getAsLong())))
                            .exceptionally(error -> {
                                log.log(Level.SEVERE, "Failed to save profile for " + id
                                        + " during shutdown", error);
                                return null;
                            });
                })
                .toArray(CompletableFuture[]::new);

        return CompletableFuture.allOf(pending);
    }
}
