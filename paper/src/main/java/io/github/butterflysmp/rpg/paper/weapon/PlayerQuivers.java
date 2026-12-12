package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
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
 * and is NOT clamped to his capacity: the next WRITE clamps (Q9). Until his profile has loaded he has no quiver here
 * ({@link #read} is empty), and every caller treats that as "not ready": nothing fires, nothing reloads, the field shows
 * nothing. The souls service seeds the same way and for the same reason: the profile loads off the main thread, and the
 * join tick is before it.
 *
 * <h2>SAVED AT A QUIT, AT A STOP, AND AT THE TIMED SAVE (Q5, Q6; S1 of 2026-12-11)</h2>
 *
 * <p>{@link #onQuit} and {@link #saveAll} settle a running reload IN FULL into the count and put the count into his
 * cached profile, which the profile's own save then writes. Both run BEFORE the profile saves ({@code RpgListeners}'
 * quit, {@code RpgPlugin}'s disable). {@link #pull} does the same for the timed save ({@code ProfileService.flush},
 * every 1200 ticks), and forgets nothing. A running reload is never saved. So three callers put his count into his
 * profile, and no others:
 * <ul>
 *   <li>the quit and the stop: {@code PlayerQuiverWiringTest.nothingButTheQuitAndTheStopSavesIt_andADeathTouchesNothing}
 *       (which scans for those two calls only), and {@code PlayerQuiversTest.aQuitSettlesARunningReloadInFullBeforeTheProfileSaves},
 *       {@code PlayerQuiversTest.aStopSavesEveryoneSettled};</li>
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

    /** What a read found: his quiver after it, and whether a matured reload completed on this read. */
    public record Reading(PlayerQuiver quiver, boolean completed) {}

    private static final Profiles UNBOUND = new Profiles() {
        @Override public OptionalInt saved(UUID id) { return OptionalInt.empty(); }
        @Override public void store(UUID id, int count) { }
    };

    private final Map<UUID, PlayerQuiver> live = new ConcurrentHashMap<>();
    private final ToDoubleFunction<UUID> flatStat;
    private final ToDoubleFunction<UUID> percentStat;
    private final Consumer<String> log;
    private final BooleanSupplier trace;
    private volatile Profiles profiles = UNBOUND;

    /**
     * @param flatStat    his flat quiver-size stat, in arrows ({@code CombatantStats.quiverSizeBonusValue})
     * @param percentStat his percent quiver-size stat ({@code CombatantStats.quiverSizePercentValue})
     * @param log         where the {@code QUIVER} trace lines go
     * @param trace       {@code /rpg mobtrace}'s switch, read at each line (QUIVER reloaded only; the seed and save lines, once a
     *                    join and once a quit, are always written: they are the gate's witness)
     */
    public PlayerQuivers(ToDoubleFunction<UUID> flatStat, ToDoubleFunction<UUID> percentStat, Consumer<String> log,
                         BooleanSupplier trace) {
        this.flatStat = flatStat;
        this.percentStat = percentStat;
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

    /**
     * THE ONE READ (Q8): seeds him if his profile has loaded, settles a matured reload (a write, clamped), keeps the
     * result, and returns it. Empty while his profile has not loaded.
     */
    public Optional<Reading> read(UUID id, String name, long now) {
        PlayerQuiver before = live.get(id);
        if (before == null) {
            OptionalInt saved = profiles.saved(id);
            if (saved.isEmpty()) return Optional.empty();
            PlayerQuiver seeded = PlayerQuiver.of(saved.getAsInt());
            PlayerQuiver raced = live.putIfAbsent(id, seeded);
            before = raced == null ? seeded : raced;
            if (raced == null) log.accept("QUIVER seed player=" + name + " saved=" + saved.getAsInt() + " count="
                    + seeded.count() + " capacity=" + capacity(id) + " tick=" + now);
        }
        int capacity = capacity(id);
        PlayerQuiver after = before.read(now, capacity);
        boolean completed = after != before;
        if (completed) {
            live.put(id, after);
            line("QUIVER reloaded player=" + name + " count=" + after.count() + " capacity=" + capacity + " tick=" + now);
        }
        return Optional.of(new Reading(after, completed));
    }

    /**
     * A WRITE (a spend, a reload's begin, {@code /rpg rounds}): applied to the value {@link #read} returns, so a matured
     * reload settles first. False when he has no quiver here yet (his profile has not loaded): nothing is written.
     */
    public boolean write(UUID id, String name, long now, UnaryOperator<PlayerQuiver> change) {
        Optional<Reading> reading = read(id, name, now);
        if (reading.isEmpty()) return false;
        live.put(id, change.apply(reading.get().quiver()));
        return true;
    }

    /**
     * His quiver AS HELD, unsettled and unseeded: for {@code QuiverReloadCue} alone, which compares its scheduled
     * deadline to the running reload's at that deadline, where a settling read would already have cleared it. Never for
     * a decision: decisions take {@link #read}.
     */
    public Optional<PlayerQuiver> peek(UUID id) {
        return Optional.ofNullable(live.get(id));
    }

    /** Whether he has a quiver here (seeded this session). */
    public boolean seeded(UUID id) {
        return live.containsKey(id);
    }

    /**
     * A QUIT (Q6): a running reload settled IN FULL, the count put into his cached profile, and he is forgotten. Before
     * the profile saves. Nothing is stored for a player never seeded: his saved count is then untouched.
     */
    public void onQuit(UUID id, String name) {
        PlayerQuiver quiver = live.remove(id);
        if (quiver == null) return;
        store(id, name, quiver, "quit");
    }

    /**
     * THE TIMED SAVE'S PULL (the seat's S1, 2026-12-11; bound as {@code ProfileService.bindFlushPulls}): his count,
     * a running reload settled IN FULL, into his cached profile, by {@link #onQuit}'s settle and store. He is NOT
     * forgotten and his live quiver is untouched: a running reload keeps running. No {@code QUIVER save} line: that
     * line is a quit's and a stop's, the gate's witness, and a timer would write it once a minute per player.
     */
    public void pull(UUID id) {
        PlayerQuiver quiver = live.get(id);
        if (quiver != null) profiles.store(id, quiver.settleInFull().count());
    }

    /** A STOP (Q6): every seeded player's quiver settled in full and put into his cached profile. Before the save. */
    public void saveAll() {
        for (UUID id : Set.copyOf(live.keySet())) {
            PlayerQuiver quiver = live.get(id);
            if (quiver != null) store(id, id.toString(), quiver, "stop");
        }
    }

    private void store(UUID id, String name, PlayerQuiver quiver, String why) {
        PlayerQuiver settled = quiver.settleInFull();
        profiles.store(id, settled.count());
        log.accept("QUIVER save player=" + name + " at=" + why + " count=" + quiver.count() + " pending=" + quiver.pending()
                + " saved=" + settled.count());
    }

    private void line(String text) {
        if (trace.getAsBoolean()) log.accept(text);
    }
}
