package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * {@code content/summons/<id>.yml} (D2, the seat's 3a, 2026-11-24): the ONLY class that knows the summon schema.
 *
 * <pre>
 *   entity: wolf                  # a living entity type, by its key
 *   name: "{owner}'s Wolf"        # what floats over it; {owner} is his name
 *   health: 100                   # authored; x gear score / 100 at the cast
 *   damage: 20                    # authored; x gear score / 100 at the cast
 *   guard_radius: 8               # BEN
 *   trigger_radius: 30            # BEN
 *   give_up_range: 72             # BEN, 2026-11-26: from the owner to the target
 *   teleport_back: 48             # SEAT PLACEHOLDER
 *   attack_cadence_ticks: 20      # SEAT PLACEHOLDER
 *   damaged_window_ticks: 100     # SEAT PLACEHOLDER
 * </pre>
 *
 * <p>REFUSED, the file named and skipped: an unknown entity, an `element:` key (E1: the hit is the WEAPON's element), a non-positive health or damage, and a missing D4
 * number (every one of the six is required: no default is invented). The entity check is injected so a
 * test can run without a server's registries.
 *
 * <p><b>THE KIND (the Blaze Lantern brief's M2, the seat, 2026-12-01).</b> {@code kind:} is {@code guard} (the default:
 * absent is a guard, so the wolf's file is unchanged) or {@code sentry}. A sentry declares {@link #SENTRY_REQUIRED}
 * instead of the guard's numbers, none defaulted, and each kind REFUSES a key only the other kind declares, so a
 * misplaced number is named rather than silently ignored ({@code teleport_back} belongs to both). {@code scale:} is
 * optional for either (absent: the body's own size).
 *
 * <p><b>A THIRD KIND, {@code vanguard} (the Mini Golem Seeds brief's G2, 2026-12-01)</b>, declares
 * {@link #VANGUARD_REQUIRED} and, all together or not at all, its bolt ({@link #VANGUARD_BOLT} and
 * {@link #VANGUARD_VISUALS}); {@link #KNOCK_BACK} is optional. A key some other kind declares and this kind does not is
 * refused by name, naming every kind that does declare it ({@link #foreign}).
 *
 * <pre>
 *   kind: sentry
 *   entity: blaze
 *   name: "{owner}'s Blaze"
 *   health: 160                   # authored; x gear score / 100 at the cast
 *   damage: 30                    # PER SHOT; x gear score / 100 at the cast
 *   scale: 1.0                    # 0.5 until 2026-12-19 (Ben: "Increase the blaze Lanterns blaze size to normal")
 *   burst_shots: 3                # and burst_every_ticks, shot_gap_ticks, lost_sight_ticks, prefer_radius, range,
 *   ...                           # bolt_speed, follow_radius, hover_height, hover_standoff, hover_speed,
 *                                 # teleport_back, bolt_trail, shot_visual; optionally bolt_item and bolt_scale (B3), and
 *                                 # a ride with fly and, optionally, fireball (B5)
 * </pre>
 */
public final class SummonLoader {

    /** The D4 numbers a GUARD file must declare (health and damage too, which every kind declares). */
    static final List<String> REQUIRED = List.of("health", "damage", "guard_radius", "trigger_radius", "give_up_range",
            "teleport_back", "attack_cadence_ticks", "damaged_window_ticks");

    /** The numbers a SENTRY file must declare (M2), and its two visual ids. */
    static final List<String> SENTRY_REQUIRED = List.of("health", "damage", "burst_shots", "burst_every_ticks",
            "shot_gap_ticks", "lost_sight_ticks", "prefer_radius", "range", "bolt_speed", "follow_radius", "hover_height",
            "hover_standoff", "hover_speed", "teleport_back");

    static final List<String> SENTRY_VISUALS = List.of("bolt_trail", "shot_visual");

    /**
     * B3 (the seat's brief for the Blaze Lantern's polish, 2026-12-19): a SENTRY's optional bolt body, BOTH OR NEITHER:
     * {@code bolt_item} an item id, {@code bolt_scale} a number more than 0 ({@link SummonDefinition.BoltBody}). One
     * without the other is refused by name. Another kind declaring either is refused as foreign ({@link #foreign}).
     */
    static final List<String> SENTRY_BOLT_BODY = List.of("bolt_item", "bolt_scale");

    /**
     * B5 (2026-12-19): a SENTRY's ride's optional {@code ride.fireball} block and its keys, EVERY ONE REQUIRED when the block
     * is present (no default is invented): four numbers (five until 2026-12-22, when damage left for the Fireball enchant, W2) ({@code cooldown_ticks} a whole number of ticks, at least 1; the
     * rest more than 0), the item id, and three visual ids. A guard's ride refuses the block by name.
     */
    static final String FIREBALL_KEY = "fireball";

    static final List<String> FIREBALL_NUMBERS = List.of("radius", "cooldown_ticks", "speed", "range",
            "body_scale");

    /** W2 (2026-12-22): the key that LEFT the block; refused by name, since it is no longer read (fireball.yml prices it). */
    static final String FIREBALL_DAMAGE_GONE = "damage";

    static final List<String> FIREBALL_NAMES = List.of("item", "trail", "cast_visual", "burst_visual");

    /**
     * X2 (2026-12-22): a SENTRY's ride's optional {@code ride.train} block (the Blaze Train), EVERY KEY REQUIRED when the
     * block is present (no default is invented): five numbers ({@code charge_ticks}, {@code dash_ticks} and
     * {@code cooldown_ticks} whole ticks, at least 1; {@code speed} and {@code touch_radius} more than 0) and two visual
     * ids. It authors no damage: Blaze Train's enchant prices it. A guard's ride refuses the block by name.
     */
    static final String TRAIN_KEY = "train";

    static final List<String> TRAIN_NUMBERS = List.of("charge_ticks", "dash_ticks", "speed", "cooldown_ticks", "touch_radius");

    static final List<String> TRAIN_TICKS = List.of("charge_ticks", "dash_ticks", "cooldown_ticks");

    static final List<String> TRAIN_NAMES = List.of("charge_visual", "dash_visual");

    /**
     * A GUARD's OPTIONAL BLOCKS (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF", 2026-12-08): each is a section, read only
     * when present. They are a guard's own keys, so a vanguard file that declares one is refused by name ({@link #foreign}),
     * and so is a sentry file, except for {@code ride} (the seat's brief "J", J1, 2026-12-17: a sentry's ride, which must
     * carry {@link #FLY_KEYS}). A guard with none behaves exactly as before.
     */
    static final List<String> GUARD_BLOCKS = List.of("bite", "leap", "ride");

    /** The bite block's keys (B1), each required when the block is present: no default is invented. */
    static final List<String> BITE_KEYS = List.of("reach", "arc_degrees", "vertical", "visual");

    /** The leap block's keys (L1), each required when the block is present: no default is invented. */
    static final List<String> LEAP_KEYS = List.of("distance", "launch_up", "auto_min", "auto_max", "auto_land_short",
            "auto_max_rise", "cooldown_ticks", "visual");

    /** The ride block's keys (R1), each required when the block is present: no default is invented. */
    static final List<String> RIDE_KEYS = List.of("speed", "step_height", "notice_ticks");

    /**
     * K2 (summon/a-no-knock-off, 2026-12-15): the ride's ONE optional key, a boolean. Not authored, he can be knocked off
     * (today's behaviour), so no other summon's file changes. CC'S CALL, the name.
     */
    static final String KNOCK_OFF_KEY = "can_be_knocked_off";

    /**
     * J1 (the seat's brief "J", 2026-12-17): a SENTRY's ride's required sub-block, {@code ride.fly}, and its two keys, both
     * required, both numbers more than 0 ({@link SummonDefinition.Fly}). A guard's ride refuses the block by name.
     */
    static final String FLY_KEY = "fly";

    static final List<String> FLY_KEYS = List.of("rise", "sink");

    /** The keys only a guard declares: refused in a sentry file. */
    static final List<String> GUARD_ONLY = List.of("guard_radius", "trigger_radius", "give_up_range",
            "attack_cadence_ticks", "damaged_window_ticks");

    /** The keys only a sentry declares: refused in a guard file. */
    static final List<String> SENTRY_ONLY = List.of("burst_shots", "burst_every_ticks", "shot_gap_ticks",
            "lost_sight_ticks", "prefer_radius", "range", "bolt_speed", "follow_radius", "hover_height", "hover_standoff",
            "hover_speed", "bolt_trail", "shot_visual");

    /**
     * The numbers a VANGUARD file must declare (the Mini Golem Seeds brief's G2). Each is required: no default is invented.
     * {@code guard_radius}, {@code give_up_range}, {@code damaged_window_ticks} and {@code teleport_back} are a guard's keys
     * too.
     */
    static final List<String> VANGUARD_REQUIRED = List.of("health", "damage", "guard_radius", "melee_radius",
            "melee_leave_radius", "screen_distance", "threat_radius", "melee_cadence_ticks", "give_up_range", "teleport_back",
            "damaged_window_ticks", "knock_up");

    /**
     * A VANGUARD's BOLT, WHOLE OR ABSENT (the Overgrown Totem's brief, 2026-12-23, K1; until then required): these four
     * numbers and the two visual ids of {@link #VANGUARD_VISUALS}. A file with none is a vanguard that throws nothing; one
     * with some is refused, naming the first key it lacks. {@code bolt_speed}, {@code bolt_trail} and {@code shot_visual} are
     * a sentry's keys too.
     */
    static final List<String> VANGUARD_BOLT = List.of("bolt_range", "bolt_speed", "bolt_every_ticks", "bolt_fraction");

    static final List<String> VANGUARD_VISUALS = List.of("bolt_trail", "shot_visual");

    /** K2 (2026-12-23): a VANGUARD's optional push away on its melee hit, a number more than 0; absent, there is none. */
    static final String KNOCK_BACK = "knock_back";

    /**
     * The numbers a WATCHER file must declare (the seat's brief R2, 2026-12-18: the Voidren Eye), and its two visual ids.
     * Each is required: no default is invented. {@code teleport_back} is every other kind's key too, {@code range} a
     * sentry's, {@code damaged_window_ticks} a guard's and a vanguard's. A watcher declares no {@code ride}: a {@code ride:}
     * block in its file is refused by name ({@link #foreign}), so it can never be mounted.
     */
    static final List<String> WATCHER_REQUIRED = List.of("health", "damage", "orbit_radius", "orbit_height",
            "orbit_period_ticks", "orbit_speed", "teleport_back", "range", "beam_every_ticks", "damaged_window_ticks",
            "push_horizontal", "push_lift");

    static final List<String> WATCHER_VISUALS = List.of("beam_visual", "beam_sound");

    /**
     * THE HIVE (the Beehive, the seat's brief of 2026-12-22): the numbers a HIVE file must declare, and its one block id.
     * Each is required: no default is invented. A hive declares NO {@code damage}: it deals none, so the key is refused as
     * foreign ({@link #foreign}), and the definition carries 0. {@code life_ticks} and {@code lure_period_ticks} are whole
     * ticks (the {@code _ticks} rule above).
     */
    static final List<String> HIVE_REQUIRED = List.of("health", "life_ticks", "lure_radius", "lure_period_ticks",
            "ground_drop");

    static final List<String> HIVE_NAMES = List.of("look_block");

    /**
     * R2 (the seat's ruling on R2's STOP, 2026-12-18): {@code silent}, optional for EVERY kind, true or false; absent is
     * false. True, the body is spawned silent ({@code SummonService.spawn}). No kind owns it, so it is never foreign.
     */
    static final String SILENT_KEY = "silent";

    /**
     * THE HIVE'S BEES (u7/be-bees, 2026-12-22, B1 to B9): a hive's optional {@code bees} block. Absent, the hive makes none.
     * Present, it must declare every one of {@link #BEES_REQUIRED} and a {@code bee} block, which is read as a GUARD
     * summon file is (the same keys, the same refusals) under the id {@code <hive id>_bee}; a bee may declare no ride,
     * bite or leap (B9, {@code SummonDefinition.Bees}). Its bee is not a summon of its own: the registry holds the hive.
     */
    static final String HIVE_BEES = "bees";
    static final List<String> BEES_REQUIRED = List.of("every_ticks", "guard_radius", "hover_radius", "linger_ticks");

    private java.util.Optional<SummonDefinition.Bees> bees(String id, ConfigurationSection s) {
        if (!s.contains(HIVE_BEES)) return java.util.Optional.empty();
        ConfigurationSection b = s.getConfigurationSection(HIVE_BEES);
        if (b == null) throw new IllegalArgumentException("'" + HIVE_BEES + "' must be a block");
        for (String key : BEES_REQUIRED) {
            if (!b.isInt(key) && !b.isDouble(key)) {
                throw new IllegalArgumentException("bees '" + key + "' is missing or not a number; it has no default");
            }
            if (key.endsWith("_ticks") && !b.isInt(key)) {
                throw new IllegalArgumentException("bees '" + key + "' must be a whole number of ticks, was " + b.get(key));
            }
        }
        for (String key : b.getKeys(false)) {
            if (!BEES_REQUIRED.contains(key) && !key.equals("bee")) {
                throw new IllegalArgumentException("bees declares '" + key + "', which a hive's bees block does not have");
            }
        }
        ConfigurationSection bee = b.getConfigurationSection("bee");
        if (bee == null) throw new IllegalArgumentException("bees declares no 'bee' block");
        if (!bee.getString("kind", "guard").equals("guard")) {
            throw new IllegalArgumentException("a hive's bee must be a guard");
        }
        SummonDefinition beeDef = parse(id + "_bee", bee);
        // A5 (the Beehive's amendment 1, 2026-12-22): SummonBees hatches a vanilla Bee whatever the file says, so the file
        // may say nothing else.
        if (!"bee".equals(bee.getString("entity"))) {
            throw new IllegalArgumentException("a hive's bee declares entity: " + bee.getString("entity")
                    + "; a hive hatches bees only (entity: bee)");
        }
        return java.util.Optional.of(new SummonDefinition.Bees(beeDef, b.getInt("every_ticks"), b.getDouble("guard_radius"),
                b.getDouble("hover_radius"), b.getInt("linger_ticks")));
    }

    /** Every key each kind declares (its numbers and its visuals), in the order the kinds are named. */
    private static final java.util.Map<String, java.util.Set<String>> OWN = new java.util.LinkedHashMap<>();
    static {
        java.util.Set<String> guard = new java.util.HashSet<>(REQUIRED);
        guard.addAll(GUARD_BLOCKS);
        OWN.put("guard", java.util.Set.copyOf(guard));
        java.util.Set<String> sentry = new java.util.HashSet<>(SENTRY_REQUIRED);
        sentry.addAll(SENTRY_VISUALS);
        sentry.add("ride");   // J1 (2026-12-17): a sentry may declare a ride, which must fly
        sentry.addAll(SENTRY_BOLT_BODY);   // B3 (2026-12-19): and a bolt body
        OWN.put("sentry", java.util.Set.copyOf(sentry));
        java.util.Set<String> vanguard = new java.util.HashSet<>(VANGUARD_REQUIRED);
        vanguard.addAll(VANGUARD_BOLT);
        vanguard.addAll(VANGUARD_VISUALS);
        vanguard.add(KNOCK_BACK);
        OWN.put("vanguard", java.util.Set.copyOf(vanguard));
        java.util.Set<String> watcher = new java.util.HashSet<>(WATCHER_REQUIRED);
        watcher.addAll(WATCHER_VISUALS);
        OWN.put("watcher", java.util.Set.copyOf(watcher));
        java.util.Set<String> hive = new java.util.HashSet<>(HIVE_REQUIRED);   // the Beehive (2026-12-22)
        hive.addAll(HIVE_NAMES);
        hive.add(HIVE_BEES);   // u7/be-bees: its optional bees block
        OWN.put("hive", java.util.Set.copyOf(hive));
    }

    /**
     * A key some OTHER kind declares and this kind does not: refused, naming every kind that does declare it (so a key
     * a guard and a vanguard share reads "which only a guard or a vanguard has"). Empty when the key is not foreign.
     */
    static java.util.Optional<String> foreign(String kind, String key) {
        if (OWN.get(kind).contains(key)) return java.util.Optional.empty();
        List<String> owners = OWN.entrySet().stream().filter(e -> e.getValue().contains(key)).map(e -> "a " + e.getKey())
                .toList();
        return owners.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of("declares '" + key + "', which only "
                + String.join(" or ", owners) + " has; this summon is a " + kind);
    }

    private final Logger log;
    private final Predicate<String> knownEntity;

    public SummonLoader(Logger log, Predicate<String> knownEntity) {
        this.log = log;
        this.knownEntity = knownEntity;
    }

    /** Every summon in the directory. A directory that does not exist is no summons (none ship in 3a). */
    public SummonRegistry loadAll(File dir) {
        SummonRegistry registry = new SummonRegistry();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return registry;
        Arrays.sort(files);
        int skipped = 0;
        for (File f : files) {
            try {
                registry.register(parse(f.getName().substring(0, f.getName().length() - 4),
                        YamlConfiguration.loadConfiguration(f)));
            } catch (RuntimeException ex) {
                skipped++;
                log.warning("Skipping summon '" + f.getName() + "': " + ex.getMessage());
            }
        }
        if (skipped > 0) log.warning(skipped + " summon file(s) were skipped; those summons are not loaded.");
        return registry;
    }

    SummonDefinition parse(String id, ConfigurationSection s) {
        String kind = s.getString("kind", "guard");
        List<String> required = switch (kind) {
            case "guard" -> REQUIRED;
            case "sentry" -> SENTRY_REQUIRED;
            case "vanguard" -> VANGUARD_REQUIRED;
            case "watcher" -> WATCHER_REQUIRED;
            case "hive" -> HIVE_REQUIRED;   // the Beehive (2026-12-22)
            default -> throw new IllegalArgumentException("unknown kind '" + kind
                    + "'; a summon is a guard, a sentry, a vanguard, a watcher or a hive");
        };
        boolean sentry = kind.equals("sentry");
        for (String key : required) {
            if (!s.isInt(key) && !s.isDouble(key)) {
                throw new IllegalArgumentException("'" + key + "' is missing or not a number; it has no default");
            }
            if (key.endsWith("_ticks") && !s.isInt(key)) {
                throw new IllegalArgumentException("'" + key + "' must be a whole number of ticks, was " + s.get(key));
            }
            if (key.equals("burst_shots") && !s.isInt(key)) {
                throw new IllegalArgumentException("'" + key + "' must be a whole number of shots, was " + s.get(key));
            }
        }
        for (String key : s.getKeys(false)) {
            java.util.Optional<String> refused = foreign(kind, key);
            if (refused.isPresent()) throw new IllegalArgumentException(refused.get());
        }
        String entity = s.getString("entity");
        if (entity == null || !knownEntity.test(entity)) {
            throw new IllegalArgumentException("unknown entity '" + entity + "'");
        }
        if (s.contains("element")) {
            throw new IllegalArgumentException("declares an element; a summon hits in its WEAPON's element (E1)");
        }
        OptionalDouble scale = OptionalDouble.empty();
        if (s.contains("scale")) {
            if (!s.isInt("scale") && !s.isDouble("scale")) {
                throw new IllegalArgumentException("'scale' is not a number, was " + s.get("scale"));
            }
            scale = OptionalDouble.of(s.getDouble("scale"));
        }
        if (s.contains(SILENT_KEY) && !s.isBoolean(SILENT_KEY)) {
            throw new IllegalArgumentException("'" + SILENT_KEY + "' must be true or false, was " + s.get(SILENT_KEY));
        }
        boolean silent = s.getBoolean(SILENT_KEY, false);
        if (kind.equals("guard")) {
            return new SummonDefinition(id, entity, s.getString("name", id), s.getDouble("health"), s.getDouble("damage"),
                    scale, new SummonDefinition.Guard(s.getDouble("guard_radius"), s.getDouble("trigger_radius"),
                    s.getDouble("give_up_range"), s.getDouble("teleport_back"), s.getInt("attack_cadence_ticks"),
                    s.getInt("damaged_window_ticks"), bite(s), leap(s), ride(s, false)), silent);
        }
        if (kind.equals("hive")) {   // the Beehive (2026-12-22)
            for (String key : HIVE_NAMES) {
                if (!s.isString(key)) throw new IllegalArgumentException("'" + key + "' is missing; it names a block");
            }
            return new SummonDefinition(id, entity, s.getString("name", id), s.getDouble("health"), 0.0, scale,
                    new SummonDefinition.Hive(s.getInt("life_ticks"), s.getDouble("lure_radius"),
                            s.getInt("lure_period_ticks"), s.getDouble("ground_drop"), s.getString("look_block"),
                            bees(id, s)), silent);
        }
        if (kind.equals("watcher")) {
            for (String key : WATCHER_VISUALS) {
                if (!s.isString(key)) throw new IllegalArgumentException("'" + key + "' is missing; it names a visual");
            }
            return new SummonDefinition(id, entity, s.getString("name", id), s.getDouble("health"), s.getDouble("damage"),
                    scale, new SummonDefinition.Watcher(s.getDouble("orbit_radius"), s.getDouble("orbit_height"),
                    s.getInt("orbit_period_ticks"), s.getDouble("orbit_speed"), s.getDouble("teleport_back"),
                    s.getDouble("range"), s.getInt("beam_every_ticks"), s.getInt("damaged_window_ticks"),
                    s.getDouble("push_horizontal"), s.getDouble("push_lift"), s.getString("beam_visual"),
                    s.getString("beam_sound")), silent);
        }
        if (!sentry) {
            return new SummonDefinition(id, entity, s.getString("name", id), s.getDouble("health"), s.getDouble("damage"),
                    scale, new SummonDefinition.Vanguard(s.getDouble("guard_radius"), s.getDouble("melee_radius"),
                    s.getDouble("melee_leave_radius"), s.getDouble("screen_distance"), s.getDouble("threat_radius"),
                    vanguardBolt(s), s.getInt("melee_cadence_ticks"), s.getDouble("give_up_range"),
                    s.getDouble("teleport_back"), s.getInt("damaged_window_ticks"), s.getDouble("knock_up"),
                    knockBack(s)), silent);
        }
        for (String key : SENTRY_VISUALS) {
            if (!s.isString(key)) throw new IllegalArgumentException("'" + key + "' is missing; it names a visual");
        }
        return new SummonDefinition(id, entity, s.getString("name", id), s.getDouble("health"), s.getDouble("damage"),
                scale, new SummonDefinition.Sentry(s.getInt("burst_shots"), s.getInt("burst_every_ticks"),
                s.getInt("shot_gap_ticks"), s.getInt("lost_sight_ticks"), s.getDouble("prefer_radius"),
                s.getDouble("range"), s.getDouble("bolt_speed"), s.getDouble("follow_radius"),
                s.getDouble("hover_height"), s.getDouble("hover_standoff"), s.getDouble("hover_speed"),
                s.getDouble("teleport_back"), s.getString("bolt_trail"), s.getString("shot_visual"), ride(s, true),
                boltBody(s)), silent);
    }

    /**
     * K1 (2026-12-23): a vanguard's bolt, whole, or none ({@link #VANGUARD_BOLT}). Some of it is refused by key.
     *
     * <p>A KEY WITH NO VALUE ({@code bolt_range:}, {@code ~} or {@code null}) IS A KEY THAT IS NOT THERE: the YAML reader drops
     * it, so {@code contains} says no (EXECUTED, SummonLoaderVanguardOptionsTest, 2026-12-24). All six blank load as no bolt,
     * and a blank {@code knock_back:} as no push, with no log line; a blank one among written ones is refused as missing.
     * ACCEPTED BY THE SEAT, as for a weapon's {@code ammo:}.
     */
    static java.util.Optional<SummonDefinition.VanguardBolt> vanguardBolt(ConfigurationSection s) {
        List<String> group = new java.util.ArrayList<>(VANGUARD_BOLT);
        group.addAll(VANGUARD_VISUALS);
        if (group.stream().noneMatch(s::contains)) return java.util.Optional.empty();
        String whole = "; a vanguard declares every one of " + group + ", or none";
        for (String key : VANGUARD_BOLT) {
            if (!s.isInt(key) && !s.isDouble(key)) {
                throw new IllegalArgumentException("'" + key + "' is missing or not a number" + whole);
            }
        }
        if (!s.isInt("bolt_every_ticks")) {
            throw new IllegalArgumentException("'bolt_every_ticks' must be a whole number of ticks, was " + s.get("bolt_every_ticks"));
        }
        for (String key : VANGUARD_VISUALS) {
            if (!s.isString(key)) throw new IllegalArgumentException("'" + key + "' is missing; it names a visual" + whole);
        }
        return java.util.Optional.of(new SummonDefinition.VanguardBolt(s.getDouble("bolt_range"), s.getDouble("bolt_speed"),
                s.getInt("bolt_every_ticks"), s.getDouble("bolt_fraction"), s.getString("bolt_trail"), s.getString("shot_visual")));
    }

    /** K2 (2026-12-23): a vanguard's optional {@link #KNOCK_BACK}. More than 0 is {@link SummonDefinition}'s check. */
    static OptionalDouble knockBack(ConfigurationSection s) {
        if (!s.contains(KNOCK_BACK)) return OptionalDouble.empty();
        if (!s.isInt(KNOCK_BACK) && !s.isDouble(KNOCK_BACK)) {
            throw new IllegalArgumentException("'" + KNOCK_BACK + "' is not a number, was " + s.get(KNOCK_BACK));
        }
        return OptionalDouble.of(s.getDouble(KNOCK_BACK));
    }

    /**
     * B3 (2026-12-19): a sentry's optional bolt body, {@link #SENTRY_BOLT_BODY}, both or neither. {@code bolt_item} must be
     * text (an item id; an unknown one is drawn as {@code spawnDisplayMarker}'s fallback, warned once), {@code bolt_scale} a
     * number; the range checks are {@link SummonDefinition.BoltBody}'s.
     */
    static java.util.Optional<SummonDefinition.BoltBody> boltBody(ConfigurationSection s) {
        boolean item = s.contains("bolt_item"), scale = s.contains("bolt_scale");
        if (!item && !scale) return java.util.Optional.empty();
        if (!item) throw new IllegalArgumentException("'bolt_scale' is declared without 'bolt_item'; a bolt body declares both");
        if (!scale) throw new IllegalArgumentException("'bolt_item' is declared without 'bolt_scale'; a bolt body declares both");
        if (!s.isString("bolt_item")) {
            throw new IllegalArgumentException("'bolt_item' must name an item, was " + s.get("bolt_item"));
        }
        if (!s.isInt("bolt_scale") && !s.isDouble("bolt_scale")) {
            throw new IllegalArgumentException("'bolt_scale' is not a number, was " + s.get("bolt_scale"));
        }
        return java.util.Optional.of(new SummonDefinition.BoltBody(s.getString("bolt_item"), s.getDouble("bolt_scale")));
    }

    /**
     * B1 (2026-12-08): the guard's optional {@code bite:} section, or none. Present, it must be a section declaring every
     * one of {@link #BITE_KEYS}: {@code reach}, {@code arc_degrees} and {@code vertical} numbers (W2, the seat's
     * amendment 2, 2026-12-08: {@code vertical} is required, with no default), {@code visual} a visual id. The range checks
     * are {@link SummonDefinition.Bite}'s, so a bad number is refused with its message and the file skipped.
     *
     * <p>A key it does not declare is REFUSED by name, CC'S CALL: the bite has no damage and no cooldown of its own (the
     * summon's damage, the guard's {@code attack_cadence_ticks}), and a {@code damage:} or {@code cooldown_ticks:} written
     * here would otherwise be read as working while doing nothing. Alternative: ignore unknown keys, as the top level does
     * not.
     */
    static java.util.Optional<SummonDefinition.Bite> bite(ConfigurationSection s) {
        if (!s.contains("bite")) return java.util.Optional.empty();
        ConfigurationSection b = s.getConfigurationSection("bite");
        if (b == null) throw new IllegalArgumentException("'bite' must be a section of " + BITE_KEYS);
        for (String key : b.getKeys(false)) {
            if (!BITE_KEYS.contains(key)) {
                throw new IllegalArgumentException("'bite." + key + "' is not a bite key; the bite declares only "
                        + BITE_KEYS + " (its damage is the summon's, its cooldown attack_cadence_ticks)");
            }
        }
        for (String key : List.of("reach", "arc_degrees", "vertical")) {
            if (!b.isInt(key) && !b.isDouble(key)) {
                throw new IllegalArgumentException("'bite." + key + "' is missing or not a number; it has no default");
            }
        }
        if (!b.isString("visual")) throw new IllegalArgumentException("'bite.visual' is missing; it names a visual");
        return java.util.Optional.of(new SummonDefinition.Bite(b.getDouble("reach"), b.getDouble("arc_degrees"),
                b.getDouble("vertical"), b.getString("visual")));
    }

    /**
     * L1 (2026-12-08): the guard's optional {@code leap:} section, or none. Present, it must be a section declaring every
     * one of {@link #LEAP_KEYS}: the six distances and speeds numbers, {@code cooldown_ticks} a whole number, {@code visual}
     * a visual id. The range and order checks are {@link SummonDefinition.Leap}'s. A key it does not declare is refused by
     * name, as the bite's (CC'S CALL, the same reason: the leap deals no damage, and a {@code damage:} would read as
     * working).
     */
    static java.util.Optional<SummonDefinition.Leap> leap(ConfigurationSection s) {
        if (!s.contains("leap")) return java.util.Optional.empty();
        ConfigurationSection l = s.getConfigurationSection("leap");
        if (l == null) throw new IllegalArgumentException("'leap' must be a section of " + LEAP_KEYS);
        for (String key : l.getKeys(false)) {
            if (!LEAP_KEYS.contains(key)) {
                throw new IllegalArgumentException("'leap." + key + "' is not a leap key; the leap declares only " + LEAP_KEYS);
            }
        }
        for (String key : LEAP_KEYS) {
            if (key.equals("visual")) continue;
            if (!l.isInt(key) && !l.isDouble(key)) {
                throw new IllegalArgumentException("'leap." + key + "' is missing or not a number; it has no default");
            }
        }
        if (!l.isInt("cooldown_ticks")) {
            throw new IllegalArgumentException("'leap.cooldown_ticks' must be a whole number of ticks, was "
                    + l.get("cooldown_ticks"));
        }
        if (!l.isString("visual")) throw new IllegalArgumentException("'leap.visual' is missing; it names a visual");
        return java.util.Optional.of(new SummonDefinition.Leap(l.getDouble("distance"), l.getDouble("launch_up"),
                l.getDouble("auto_min"), l.getDouble("auto_max"), l.getDouble("auto_land_short"),
                l.getDouble("auto_max_rise"), l.getInt("cooldown_ticks"), l.getString("visual")));
    }
    /**
     * R1 (2026-12-08): the guard's optional {@code ride:} section, or none. Present, it must be a section declaring every one
     * of {@link #RIDE_KEYS}: {@code speed} and {@code step_height} numbers, {@code notice_ticks} a whole number. The range
     * checks are {@link SummonDefinition.Ride}'s. A key it does not declare is refused by name, as the bite's and the leap's
     * (CC'S CALL, the same reason: a misspelt key would read as working).
     *
     * <p>J1 (the seat's brief "J", 2026-12-17): {@code flies} is true for a SENTRY's ride, which must declare
     * {@code fly:} with {@link #FLY_KEYS}; a GUARD's ride ({@code flies} false) refuses {@code fly:} by name.
     */
    static java.util.Optional<SummonDefinition.Ride> ride(ConfigurationSection s, boolean flies) {
        if (!s.contains("ride")) return java.util.Optional.empty();
        ConfigurationSection r = s.getConfigurationSection("ride");
        if (r == null) throw new IllegalArgumentException("'ride' must be a section of " + RIDE_KEYS);
        if (!flies && r.contains(FLY_KEY)) {
            throw new IllegalArgumentException("'ride." + FLY_KEY + "' is a sentry's; a guard's ride does not fly");
        }
        if (!flies && r.contains(FIREBALL_KEY)) {   // B5 (2026-12-19)
            throw new IllegalArgumentException("'ride." + FIREBALL_KEY + "' is a sentry's; a guard's ride throws none");
        }
        if (!flies && r.contains(TRAIN_KEY)) {   // X2 (2026-12-22)
            throw new IllegalArgumentException("'ride." + TRAIN_KEY + "' is a sentry's; a guard's ride dashes none");
        }
        for (String key : r.getKeys(false)) {
            if (flies && (FLY_KEY.equals(key) || FIREBALL_KEY.equals(key) || TRAIN_KEY.equals(key))) continue;   // + train, X2
            if (!RIDE_KEYS.contains(key) && !KNOCK_OFF_KEY.equals(key)) {
                // K12 (2026-12-17): a sentry's ride also declares fly, so its refusal names it; a guard's reads as before.
                // B5 (2026-12-19): and, optionally, a fireball.
                throw new IllegalArgumentException("'ride." + key + "' is not a ride key; the ride declares only " + RIDE_KEYS
                        + (flies ? ", " + FLY_KEY : "") + " and, optionally, " + KNOCK_OFF_KEY
                        + (flies ? " and " + FIREBALL_KEY + " and " + TRAIN_KEY : ""));   // + train, X2 (2026-12-22)
            }
        }
        if (r.contains(KNOCK_OFF_KEY) && !r.isBoolean(KNOCK_OFF_KEY)) {
            throw new IllegalArgumentException("'ride." + KNOCK_OFF_KEY + "' must be true or false, was " + r.get(KNOCK_OFF_KEY));
        }
        for (String key : RIDE_KEYS) {
            if (!r.isInt(key) && !r.isDouble(key)) {
                throw new IllegalArgumentException("'ride." + key + "' is missing or not a number; it has no default");
            }
        }
        if (!r.isInt("notice_ticks")) {
            throw new IllegalArgumentException("'ride.notice_ticks' must be a whole number of ticks, was "
                    + r.get("notice_ticks"));
        }
        return java.util.Optional.of(new SummonDefinition.Ride(r.getDouble("speed"), r.getDouble("step_height"),
                r.getInt("notice_ticks"), r.getBoolean(KNOCK_OFF_KEY, true),
                flies ? java.util.Optional.of(fly(r)) : java.util.Optional.empty(), fireball(r), train(r)));
    }

    /**
     * B5 (2026-12-19): a sentry's optional {@code ride.fireball}, or none. Present, a section declaring every one of
     * {@link #FIREBALL_NUMBERS} and {@link #FIREBALL_NAMES} and nothing else; each refusal names its key. The range checks
     * are {@link SummonDefinition.Fireball}'s, so a bad number is refused with its message and the file skipped. The three
     * visual ids are checked against the shipped visual files, as every summon visual is, by the content tests, not here
     * ({@code BlazeLanternContentTest.theFireballsVisualsExist_asShippedVisualFiles}); the item id by
     * {@code BlazeLanternContentTest.bothFireChargesResolveToARealItem_byTheMarkersOwnLookup}.
     */
    static java.util.Optional<SummonDefinition.Fireball> fireball(ConfigurationSection r) {
        if (!r.contains(FIREBALL_KEY)) return java.util.Optional.empty();
        ConfigurationSection f = r.getConfigurationSection(FIREBALL_KEY);
        if (f == null) {
            throw new IllegalArgumentException("'ride." + FIREBALL_KEY + "' must be a section of " + FIREBALL_NUMBERS
                    + " and " + FIREBALL_NAMES);
        }
        for (String key : f.getKeys(false)) {
            if (FIREBALL_DAMAGE_GONE.equals(key)) {
                throw new IllegalArgumentException("'ride.fireball.damage' is no longer read: since 2026-12-22 the fireball's"
                        + " damage is the Fireball enchant's value at its level (content/enchants/fireball.yml); remove the key");
            }
            if (!FIREBALL_NUMBERS.contains(key) && !FIREBALL_NAMES.contains(key)) {
                throw new IllegalArgumentException("'ride.fireball." + key + "' is not a fireball key; the fireball declares"
                        + " only " + FIREBALL_NUMBERS + " and " + FIREBALL_NAMES);
            }
        }
        for (String key : FIREBALL_NUMBERS) {
            if (!f.isInt(key) && !f.isDouble(key)) {
                throw new IllegalArgumentException("'ride.fireball." + key + "' is missing or not a number; it has no default");
            }
        }
        if (!f.isInt("cooldown_ticks")) {
            throw new IllegalArgumentException("'ride.fireball.cooldown_ticks' must be a whole number of ticks, was "
                    + f.get("cooldown_ticks"));
        }
        for (String key : FIREBALL_NAMES) {
            if (!f.isString(key)) {
                throw new IllegalArgumentException("'ride.fireball." + key + "' is missing; it names "
                        + (key.equals("item") ? "an item" : "a visual"));
            }
        }
        return java.util.Optional.of(new SummonDefinition.Fireball(f.getDouble("radius"),
                f.getInt("cooldown_ticks"), f.getDouble("speed"), f.getDouble("range"), f.getString("item"),
                f.getDouble("body_scale"), f.getString("trail"), f.getString("cast_visual"), f.getString("burst_visual")));
    }

    /**
     * X2 (2026-12-22): a sentry's optional {@code ride.train}, or none, in the fireball's form: a section declaring every one
     * of {@link #TRAIN_NUMBERS} and {@link #TRAIN_NAMES} and nothing else, each refusal naming its key; a {@code damage:}
     * key is refused by name (the enchant prices the touch). The range checks are {@link SummonDefinition.Train}'s.
     */
    static java.util.Optional<SummonDefinition.Train> train(ConfigurationSection r) {
        if (!r.contains(TRAIN_KEY)) return java.util.Optional.empty();
        ConfigurationSection t = r.getConfigurationSection(TRAIN_KEY);
        if (t == null) {
            throw new IllegalArgumentException("'ride." + TRAIN_KEY + "' must be a section of " + TRAIN_NUMBERS + " and "
                    + TRAIN_NAMES);
        }
        for (String key : t.getKeys(false)) {
            if ("damage".equals(key)) {
                throw new IllegalArgumentException("'ride.train.damage' is not read: a touch deals its summon_train"
                        + " enchant's value at its level; remove the key");
            }
            if (!TRAIN_NUMBERS.contains(key) && !TRAIN_NAMES.contains(key)) {
                throw new IllegalArgumentException("'ride.train." + key + "' is not a train key; the train declares only "
                        + TRAIN_NUMBERS + " and " + TRAIN_NAMES);
            }
        }
        for (String key : TRAIN_NUMBERS) {
            if (!t.isInt(key) && !t.isDouble(key)) {
                throw new IllegalArgumentException("'ride.train." + key + "' is missing or not a number; it has no default");
            }
        }
        for (String key : TRAIN_TICKS) {
            if (!t.isInt(key)) {
                throw new IllegalArgumentException("'ride.train." + key + "' must be a whole number of ticks, was " + t.get(key));
            }
        }
        for (String key : TRAIN_NAMES) {
            if (!t.isString(key)) throw new IllegalArgumentException("'ride.train." + key + "' is missing; it names a visual");
        }
        return java.util.Optional.of(new SummonDefinition.Train(t.getInt("charge_ticks"), t.getInt("dash_ticks"),
                t.getDouble("speed"), t.getInt("cooldown_ticks"), t.getDouble("touch_radius"), t.getString("charge_visual"),
                t.getString("dash_visual")));
    }

    /**
     * J1: a sentry's {@code ride.fly}, required, a section of exactly {@link #FLY_KEYS}, both numbers. Unknown keys are
     * refused by name, as in every block here; the range checks are {@link SummonDefinition.Fly}'s.
     */
    private static SummonDefinition.Fly fly(ConfigurationSection r) {
        if (!r.contains(FLY_KEY)) {
            throw new IllegalArgumentException("'ride." + FLY_KEY + "' is missing; a sentry's ride flies and declares "
                    + FLY_KEYS);
        }
        ConfigurationSection f = r.getConfigurationSection(FLY_KEY);
        if (f == null) throw new IllegalArgumentException("'ride." + FLY_KEY + "' must be a section of " + FLY_KEYS);
        for (String key : f.getKeys(false)) {
            if (!FLY_KEYS.contains(key)) {
                throw new IllegalArgumentException("'ride.fly." + key + "' is not a fly key; the fly declares only "
                        + FLY_KEYS);
            }
        }
        for (String key : FLY_KEYS) {
            if (!f.isInt(key) && !f.isDouble(key)) {
                throw new IllegalArgumentException("'ride.fly." + key + "' is missing or not a number; it has no default");
            }
        }
        return new SummonDefinition.Fly(f.getDouble("rise"), f.getDouble("sink"));
    }
}
