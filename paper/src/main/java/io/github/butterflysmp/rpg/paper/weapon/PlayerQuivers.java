package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
import io.github.butterflysmp.rpg.core.weapon.QuiverRefill;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;

/**
 * EVERY ONLINE PLAYER'S QUIVER (the seat's Q5 to Q9, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the
 * player"). One per server, held by {@code AdapterContext} as the orb and summon stores are. <b>No Bukkit</b>: a plain map
 * of core {@link PlayerQuiver} values, so it is unit-tested without a server, and the threading rule is the map's
 * ({@code ConcurrentHashMap}); every caller is on the player's own thread.
 *
 * <h2>SEEDED FROM HIS PROFILE, LAZILY, UNCLAMPED (Q6)</h2>
 *
 * <p>His count is seeded at the first {@link #read} after his profile has loaded, from {@code PlayerProfile.quiver()},
 * and is NOT clamped to his capacity there: {@link #refill} clamps it, once his gear has been read. Until his profile has
 * loaded he has no quiver here ({@link #read} is empty), and every caller treats that as "not ready": nothing fires, nothing
 * refills, the field shows nothing. The souls service seeds the same way and for the same reason: the profile loads off the
 * main thread, and the join tick is before it.
 *
 * <h2>IT REFILLS ITSELF, AND NEVER HOLDS MORE THAN ITS SIZE (u8/e-bow-refill, 2026-12-23)</h2>
 *
 * <p>Ben: <i>"Bows no longer reload." "The quiver refills itself: 2 arrows a second." "The quiver never holds more than its
 * size."</i> {@link #refill} is that pass, one call a tick for each online player ({@code QuiverRefillSystem}), and the
 * arithmetic is core's ({@code QuiverRefill}). HIS CAPACITY IS ONLY BELIEVED WHEN IT IS READY ({@link #readyCapacity}):
 * from a join or a respawn until the first gear reconcile it reads the bare base, and nothing is clamped or refilled then
 * ({@link PlayerQuiver}'s header is the account).
 *
 * <h2>SAVED AT A QUIT, AT A STOP, AND AT THE TIMED SAVE (Q5, Q6; S1 of 2026-12-11)</h2>
 *
 * <p>{@link #onQuit} and {@link #saveAll} put the count into his cached profile, which the profile's own save then writes.
 * Both run BEFORE the profile saves ({@code RpgListeners}' quit, {@code RpgPlugin}'s disable). {@link #pull} does the same
 * for the timed save ({@code ProfileService.flush}, every 1200 ticks), and forgets nothing. The credit towards his next
 * arrow is never saved, and nothing refills while he is offline (SEAT PLACEHOLDER 2026-12-23). So three callers put his
 * count into his profile, and no others:
 * <ul>
 *   <li>the quit and the stop: {@code PlayerQuiverWiringTest.nothingButTheQuitAndTheStopSavesIt_andADeathTouchesNothing}
 *       (which scans for those two calls only), and {@code PlayerQuiversTest.aQuitPutsHisCountInHisProfileBeforeItSaves},
 *       {@code PlayerQuiversTest.aStopSavesEveryone};</li>
 *   <li>the timed pull: {@code PlayerQuiverWiringTest.theTimedPullIsCalledOnlyInThePluginsFlushBinding},
 *       {@code ProfileFlushTest.aFlushThenACrashReadsBackHisExperienceSoulsQuiverHealthAndMana},
 *       {@code ProfileFlushTest.aFlushForgetsNeitherHisSoulsNorHisQuiver}.</li>
 * </ul>
 * A DEATH CHANGES NOTHING: no death or respawn handler touches his quiver (the first test above).
 */
public final class PlayerQuivers {

    /** Where his saved count comes from and goes to: his profile, bound at enable ({@code RpgPlugin}). */
    public interface Profiles {
        /** His saved count, or empty while his profile has not loaded. */
        OptionalInt saved(UUID id);

        /** Put his count into his cached profile (no disk write). */
        void store(UUID id, int count);

        /** THE BINDING: his {@code PlayerProfile.quiver()} and {@code ProfileService.setQuiver}. RpgPlugin's, and the tests'. */
        static Profiles over(io.github.butterflysmp.rpg.paper.profile.ProfileService profiles) {
            return new Profiles() {
                @Override public OptionalInt saved(UUID id) {
                    return profiles.profile(id).map(p -> OptionalInt.of(p.quiver())).orElse(OptionalInt.empty());
                }
                @Override public void store(UUID id, int count) {
                    profiles.setQuiver(id, count);
                }
            };
        }
    }

    private static final Profiles UNBOUND = new Profiles() {
        @Override public OptionalInt saved(UUID id) { return OptionalInt.empty(); }
        @Override public void store(UUID id, int count) { }
    };

    private final Map<UUID, PlayerQuiver> live = new ConcurrentHashMap<>();
    private final ToDoubleFunction<UUID> flatStat;
    private final ToDoubleFunction<UUID> percentStat;
    private final Predicate<UUID> sizeReady;
    private final Consumer<String> log;
    private final BooleanSupplier trace;
    private volatile Profiles profiles = UNBOUND;

    /**
     * @param flatStat    his flat quiver-size stat, in arrows ({@code CombatantStats.quiverSizeBonusValue})
     * @param percentStat his percent quiver-size stat ({@code CombatantStats.quiverSizePercentValue})
     * @param log         where the {@code QUIVER} trace lines go
     * @param trace       {@code /rpg mobtrace}'s switch, read at each line (QUIVER refill and QUIVER clamp only; the seed and
     *                    save lines, once a join and once a quit, are always written: they are the gate's witness)
     * @param sizeReady   whether those two stats have been read from his gear since his last register
     *                    ({@code CombatantStats.quiverSizeReady})
     */
    public PlayerQuivers(ToDoubleFunction<UUID> flatStat, ToDoubleFunction<UUID> percentStat, Predicate<UUID> sizeReady,
                         Consumer<String> log, BooleanSupplier trace) {
        this.flatStat = flatStat;
        this.percentStat = percentStat;
        this.sizeReady = sizeReady;
        this.log = log;
        this.trace = trace;
    }

    /** Bind his profile (once, at enable). Until bound, nobody is seeded. */
    public void bind(Profiles profiles) {
        this.profiles = profiles;
    }

    /** HIS CAPACITY (Q4): {@code PlayerQuiver.capacity} of his two quiver stats. Read at every decision, never cached. */
    public int capacity(UUID id) {
        return PlayerQuiver.capacity(flatStat.applyAsDouble(id), percentStat.applyAsDouble(id));
    }

    /** {@link #capacity}, or EMPTY while it is not to be believed (B5a): what every clamp and the refill take. */
    public OptionalInt readyCapacity(UUID id) {
        return sizeReady.test(id) ? OptionalInt.of(capacity(id)) : OptionalInt.empty();
    }

    /** THE ONE READ (Q8): seeds him if his profile has loaded, and returns his quiver. Empty while it has not. */
    public Optional<PlayerQuiver> read(UUID id, String name, long now) {
        PlayerQuiver held = live.get(id);
        if (held != null) return Optional.of(held);
        OptionalInt saved = profiles.saved(id);
        if (saved.isEmpty()) return Optional.empty();
        PlayerQuiver seeded = PlayerQuiver.of(saved.getAsInt());
        PlayerQuiver raced = live.putIfAbsent(id, seeded);
        if (raced != null) return Optional.of(raced);
        // A2.4 (the seat, 2026-12-23): until his gear has been read, his capacity is not his (B5a), so the line says so.
        OptionalInt ready = readyCapacity(id);
        log.accept("QUIVER seed player=" + name + " saved=" + saved.getAsInt() + " count=" + seeded.count()
                + " capacity=" + (ready.isPresent() ? String.valueOf(ready.getAsInt()) : "not-ready") + " tick=" + now);
        return Optional.of(seeded);
    }

    /**
     * A WRITE (a spend, {@code /rpg rounds}): applied to the value {@link #read} returns. False when he has no quiver here
     * yet (his profile has not loaded): nothing is written.
     */
    public boolean write(UUID id, String name, long now, UnaryOperator<PlayerQuiver> change) {
        Optional<PlayerQuiver> held = read(id, name, now);
        if (held.isEmpty()) return false;
        live.put(id, change.apply(held.get()));
        return true;
    }

    /**
     * ONE TICK OF HIS REFILL ({@link QuiverRefill#tick}). Seeds him if it can. {@code drawing} and {@code rate} read his
     * hands, so they are asked only when he has room for an arrow: a full quiver costs two map reads and a comparison.
     *
     * @param drawing whether he is drawing one of our bows this tick
     * @param rate    his arrows a second
     * @return what it did to his count, so the caller redraws only on a change
     */
    public QuiverRefill.Change refill(UUID id, String name, long now, BooleanSupplier drawing, IntSupplier rate) {
        Optional<PlayerQuiver> held = read(id, name, now);
        OptionalInt capacity = readyCapacity(id);
        if (held.isEmpty() || capacity.isEmpty()) return QuiverRefill.Change.NONE;
        PlayerQuiver before = held.get();
        boolean room = before.count() < capacity.getAsInt();
        boolean paused = room && drawing.getAsBoolean();
        int perSecond = room && !paused ? rate.getAsInt() : QuiverRefill.rate(0);   // unused by the arithmetic when not adding
        PlayerQuiver after = before.tick(capacity, paused, perSecond);
        if (after != before) live.put(id, after);
        if (after.count() < before.count()) {
            line("QUIVER clamp player=" + name + " from=" + before.count() + " to=" + after.count() + " tick=" + now);
            return QuiverRefill.Change.CLAMPED;
        }
        if (after.count() == before.count()) return QuiverRefill.Change.NONE;
        line("QUIVER refill player=" + name + " count=" + after.count() + " capacity=" + capacity.getAsInt() + " rate="
                + perSecond + " tick=" + now);
        return QuiverRefill.Change.GAINED;
    }

    /** Whether he has a quiver here (seeded this session). */
    public boolean seeded(UUID id) {
        return live.containsKey(id);
    }

    /**
     * A QUIT (Q6): the count put into his cached profile, and he is forgotten. Before the profile saves. Nothing is stored
     * for a player never seeded: his saved count is then untouched.
     */
    public void onQuit(UUID id, String name) {
        PlayerQuiver quiver = live.remove(id);
        if (quiver == null) return;
        store(id, name, quiver, "quit");
    }

    /**
     * THE TIMED SAVE'S PULL (the seat's S1, 2026-12-11; bound as {@code ProfileService.bindFlushPulls}): his count into his
     * cached profile. He is NOT forgotten and his live quiver is untouched. No {@code QUIVER save} line: that line is a
     * quit's and a stop's, the gate's witness, and a timer would write it once a minute per player.
     */
    public void pull(UUID id) {
        PlayerQuiver quiver = live.get(id);
        if (quiver != null) profiles.store(id, quiver.count());
    }

    /** A STOP (Q6): every seeded player's count put into his cached profile. Before the save. */
    public void saveAll() {
        for (UUID id : Set.copyOf(live.keySet())) {
            PlayerQuiver quiver = live.get(id);
            if (quiver != null) store(id, id.toString(), quiver, "stop");
        }
    }

    private void store(UUID id, String name, PlayerQuiver quiver, String why) {
        profiles.store(id, quiver.count());
        log.accept("QUIVER save player=" + name + " at=" + why + " count=" + quiver.count() + " saved=" + quiver.count());
    }

    private void line(String text) {
        if (trace.getAsBoolean()) log.accept(text);
    }
}
