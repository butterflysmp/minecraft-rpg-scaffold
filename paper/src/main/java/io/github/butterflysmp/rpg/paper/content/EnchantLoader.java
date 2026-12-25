package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.logging.Logger;

/**
 * Turns YAML into EnchantDefinition. The only class that knows the enchant schema: an id, a display
 * name, a maximum level, the MECHANISM it binds to, its class gate, and -- for a damage enchant --
 * its authored curve.
 *
 * <p>The {@code effect} and {@code class} keys are the behaviour fields Pass 1 deferred to Pass 2.
 * The rule they were deferred to protect is intact: content names a mechanism and parameterises it,
 * and still cannot define one. See {@link EnchantDefinition} for why a damage enchant's percentages
 * are authored while Unbreaking's curve is Java.
 *
 * An enchant's id is its filename minus .yml, as with the other content types. Fails soft: a
 * malformed file is logged, named, and skipped, and every other enchant still loads.
 *
 * <p>The ROSTER pass extends this additively -- a pool or weight field, and more files -- rather
 * than replacing it. That is the whole reason identity is content in Pass 1 despite the roster
 * being deferred: an in-Java identity would have cost that pass a migration through this one's code.
 */
public final class EnchantLoader {

    private final Logger log;
    /** U1: whether an element id names a LOADED element. An enchant's {@code element:} that does not is refused. */
    private final java.util.function.Predicate<String> elementExists;
    /** Whether this is a dev server: only then does a {@code dev_} enchant load (the dev-only example, 2026-11-23). */
    private final boolean dev;

    /**
     * @param elementExists whether an element id is loaded (elements load first, in {@code RpgPlugin})
     * @param dev           {@code SelfTestGuard.DEV_PROPERTY}, the one dev-server marker the loot's dev sources also read
     */
    public EnchantLoader(Logger log, java.util.function.Predicate<String> elementExists, boolean dev) {
        this(log, elementExists, id -> java.util.Optional.empty(), dev);
    }

    /**
     * W1 (2026-11-23): the class of a LOADED WEAPON by id, empty for an id that is not one. An enchant's {@code weapon:}
     * that does not name a loaded weapon is refused, and so is one whose {@code class:} could never match that weapon's.
     */
    private final java.util.function.Function<String, java.util.Optional<GearClass>> weaponClass;

    /**
     * D1 (2026-11-23): a loaded weapon's whole definition by id, so a granted trigger can be checked against the weapon's
     * own gestures and quiver. Empty from the class-only constructor, which therefore refuses every grant_trigger by name.
     */
    private java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.weapon.WeaponDefinition>>
            weaponDefinition = id -> java.util.Optional.empty();

    /**
     * THE LOADER THE SERVER USES (since D1): elements, and the WEAPONS themselves, from which each weapon's class is
     * read ({@code GearClass.of}) for W1 and its gestures and quiver for a granted trigger.
     */
    public static EnchantLoader withWeapons(Logger log, java.util.function.Predicate<String> elementExists,
            java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.weapon.WeaponDefinition>> weapons,
            boolean dev) {
        EnchantLoader loader = new EnchantLoader(log, elementExists,
                id -> weapons.apply(id).map(w -> GearClass.of(w.weaponClass())), dev);
        loader.weaponDefinition = weapons;
        return loader;
    }

    /**
     * THE TOOL ENCHANTS (the seat's R3, 2026-12-17): whether an id is a LOADED TOOL. Under {@code class: tool} an enchant's
     * {@code weapon:} names tools, never weapons ({@link #weapon}). Knows none until {@link #withTools}, so every loader
     * built without it refuses a tool id as it always did.
     */
    private java.util.function.Predicate<String> toolExists = id -> false;

    /**
     * Hands the loader the loaded TOOLS, so a first-column tool enchant (Silk Touch, Fortune) can name them. Returns this
     * loader. {@code RpgPlugin} loads the tools BEFORE the enchants for it (the seat's R3, 2026-12-17).
     */
    public EnchantLoader withTools(java.util.function.Predicate<String> toolExists) {
        this.toolExists = java.util.Objects.requireNonNull(toolExists);
        return this;
    }

    /**
     * @param weaponClass a loaded weapon's class by id, empty when the id is not a loaded weapon (weapons load first, in
     *                    {@code RpgPlugin}, since the columns were re-cut)
     */
    public EnchantLoader(Logger log, java.util.function.Predicate<String> elementExists,
                         java.util.function.Function<String, java.util.Optional<GearClass>> weaponClass, boolean dev) {
        this.log = log;
        this.elementExists = elementExists;
        this.weaponClass = weaponClass;
        this.dev = dev;
    }

    /**
     * Not a dev server, and NO element is known, so a file declaring {@code element:} is refused. The shape every test
     * that loads the NORMAL roster uses; {@code RpgPlugin} uses the three-argument form.
     */
    public EnchantLoader(Logger log) {
        this(log, id -> false, false);
    }

    /**
     * WHAT EVERY DEV-ONLY ENCHANT'S ID STARTS WITH (the seat's brief, 2026-11-23, "in the manner of loot/cascade.yml's
     * dev_sources"). A file named {@code dev_*.yml} loads ONLY on a dev server; on any other server it is not registered
     * at all, so it cannot roll, be granted, or be named. The prefix IS the marker: no real enchant may start with it,
     * because any file that does is dev-only by construction.
     */
    static final String DEV_PREFIX = "dev_";

    public EnchantRegistry loadAll(File enchantsDir) {
        EnchantRegistry registry = new EnchantRegistry();
        File[] files = enchantsDir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return registry;

        Arrays.sort(files); // deterministic load order across filesystems
        int skipped = 0;
        java.util.List<String> devOnly = new java.util.ArrayList<>();
        java.util.List<EnchantDefinition> parsed = new java.util.ArrayList<>();
        for (File f : files) {
            if (idOf(f).startsWith(DEV_PREFIX) && !dev) {
                devOnly.add(idOf(f));
                continue;
            }
            try {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(f);
                parsed.add(parse(idOf(f), yaml));
            } catch (RuntimeException ex) {
                skipped++;
                log.warning("Skipping malformed enchant '" + f.getName() + "': " + ex.getMessage());
            }
        }
        // G1 (2026-11-24): more guaranteed enchants for ONE weapon than the slot can show (MAX_CANDIDATES) is refused, by
        // name, for every one of them: a slot that guaranteed five could show only four, and which four is no rule anyone
        // wrote. A cross-file rule, so it is checked here, after every file is parsed and before any is registered.
        java.util.Map<String, java.util.List<String>> guaranteedByWeapon = new java.util.TreeMap<>();
        for (EnchantDefinition def : parsed) {
            if (!def.guaranteed()) continue;
            // B6 (2026-12-12): an enchant may name several weapons, and it is guaranteed in the slot of EACH.
            for (String w : def.weapons()) guaranteedByWeapon.computeIfAbsent(w, k -> new java.util.ArrayList<>()).add(def.id());
        }
        parsing:
        for (EnchantDefinition def : parsed) {
            for (String w : def.guaranteed() ? def.weapons() : java.util.List.<String>of()) {
                java.util.List<String> same = guaranteedByWeapon.get(w);
                if (same.size() > io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES) {
                    skipped++;
                    log.warning("Skipping malformed enchant '" + def.id() + ".yml': weapon '" + w + "' has "
                            + same.size() + " guaranteed enchants " + same + "; its slot shows at most "
                            + io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES);
                    continue parsing;
                }
            }
            registry.register(def);
        }
        if (skipped > 0) {
            log.warning(skipped + " enchant file(s) were skipped. The server is still running, "
                    + "but that enchant will render as its raw id and cannot be granted.");
        }
        // INFO, not a warning, and not the word the R0c scan searches for: on a real server this is the expected case.
        if (!devOnly.isEmpty()) {
            log.info("Dev-only enchants not loaded (not a dev server): " + devOnly);
        }
        return registry;
    }

    /** The id is the filename: unbreaking.yml -> unbreaking. */
    private static String idOf(File f) {
        String name = f.getName();
        return name.substring(0, name.length() - ".yml".length());
    }

    private EnchantDefinition parse(String id, ConfigurationSection s) {
        // L1 (2026-12-20): class: may be a LIST of classes. A list of one reads as that one class; a list of two or more is
        // carried as the record's class list, with no single class (the record holds which effects may name one).
        java.util.List<GearClass> classList = classList(s, id, effect(s.getString("effect"), id));
        GearClass gearClass = classList.size() == 1 ? classList.get(0)
                : classList.isEmpty() ? gearClass(s.getString("class"), id, effect(s.getString("effect"), id)) : null;
        if (classList.size() == 1) classList = java.util.List.of();
        String element = element(s.getString("element"), id);
        java.util.List<String> weapons = weapons(s, id, gearClass);
        // A behaviour names one weapon (the record refuses more); the behaviour block reads that one, or none.
        String weapon = weapons.size() == 1 ? weapons.get(0) : null;
        // Both element: and weapon: is refused by the RECORD (EnchantDefinition), by name: one place owns that rule.
        EnchantDefinition def = new EnchantDefinition(id, s.getString("display_name", id), s.getInt("max_level", 1),
                effect(s.getString("effect"), id),
                gearClass,
                // getIntegerList returns an EMPTY list for an absent key, never null. A durability
                // enchant therefore lands on the empty list the record requires of it, and a damage
                // enchant with the key forgotten is refused by the record rather than here -- one
                // place owns the schema rules, and it is the record.
                s.getIntegerList("value_by_level"),
                // Cosmetic, so it DEFAULTS rather than throwing -- a display typo must not drop a
                // working enchant, which is what skipping the file would do. A name that does not
                // resolve to a Material is caught at boot by ContentValidator, which can reach the
                // Bukkit registry that this loader deliberately cannot.
                s.getString("icon", EnchantDefinition.DEFAULT_ICON),
                requires(s.getString("requires"), id),
                element, weapons, behaviour(s, id, weapon), guaranteed(s, id),
                armorSlot(s.getString("armor_slot"), id), abilityDescription(s, id), rollable(s, id), classList,
                bowRefill(s, id));
        if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.SUMMON_FIREBALL) {
            summonFireballWeapon(id, def.weapons().get(0));   // the record has held it to exactly one weapon
        }
        if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.SUMMON_TRAIN) {   // X12 (2026-12-22)
            summonTrainWeapon(id, def.weapons().get(0));   // the record has held it to exactly one weapon
        }
        if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.SUMMON_SWARM) {   // S1 (u7/bf-swarm)
            summonSwarmWeapon(id, def.weapons().get(0));   // the record has held it to exactly one weapon
        }
        if (def.effect() == io.github.butterflysmp.rpg.core.enchant.EnchantEffect.SUMMON_TERRITORIAL) {   // T1 (u7/bg-territorial)
            summonTerritorialWeapon(id, def.weapons().get(0));   // the record has held it to exactly one weapon
        }
        return def;
    }

    /**
     * TERRITORIAL'S WEAPON, refused by name (u7/bg-territorial, T1), in {@link #summonSwarmWeapon}'s form. NAME THE
     * QUANTITY: BEES released when a hive ends, which only a hive that authors {@code bees:} makes. Only
     * {@code TerritorialContentTest} reaches the refusing arms.
     */
    private void summonTerritorialWeapon(String id, String weaponId) {
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' summon_territorial: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its summon cannot be checked"));
        if (weapon.summonId().isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_territorial: weapon '" + weaponId
                    + "' casts no summon, so there is no hive to release bees from");
        }
        boolean bees = weapon.summon().map(s -> s.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Hive h
                && h.bees().isPresent()).orElse(true);
        if (!bees) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_territorial: weapon '" + weaponId + "''s summon '"
                    + weapon.summonId().get() + "' is no hive that makes bees, so there are no bees to release");
        }
    }

    /**
     * SWARM'S WEAPON, refused by name (u7/bf-swarm, S1), in {@link #summonTrainWeapon}'s form. NAME THE QUANTITY: the
     * seconds a hive stands, which only a summon of kind {@code hive} has. Only {@code SwarmContentTest} reaches the
     * refusing arms.
     */
    private void summonSwarmWeapon(String id, String weaponId) {
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' summon_swarm: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its summon cannot be checked"));
        if (weapon.summonId().isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_swarm: weapon '" + weaponId
                    + "' casts no summon, so there is no hive to lengthen");
        }
        boolean hive = weapon.summon().map(s -> s.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Hive)
                .orElse(true);
        if (!hive) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_swarm: weapon '" + weaponId + "''s summon '"
                    + weapon.summonId().get() + "' is no hive, so there is no hive to lengthen");
        }
    }

    /**
     * FIREBALL'S WEAPON, refused by name (the seat's brief of 2026-12-22, W9; NAME THE QUANTITY): the quantity is the ridden
     * fireball's damage, and only a summon whose ride authors {@code fireball:} has one. So the weapon must be one this
     * loader can see, must cast a summon, and, when the summon is resolved (the server's load always resolves it:
     * {@code WeaponLoader.resolving}, which refuses a weapon naming a summon no file defines), that summon's ride must
     * author a fireball. A weapon loaded by a form that does not resolve summons (tests only) cannot be asked about its
     * ride, and is accepted on its cast alone. Only {@code FireballEnchantContentTest} reaches the refusing arms.
     */
    private void summonFireballWeapon(String id, String weaponId) {
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' summon_fireball: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its summon cannot be checked"));
        if (weapon.summonId().isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_fireball: weapon '" + weaponId
                    + "' casts no summon, so there is no ridden fireball to deal its damage");
        }
        boolean throwsOne = weapon.summon().map(s -> s.ride().flatMap(
                io.github.butterflysmp.rpg.core.summon.SummonDefinition.Ride::fireball).isPresent()).orElse(true);
        if (!throwsOne) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_fireball: weapon '" + weaponId + "''s summon '"
                    + weapon.summonId().get() + "' authors no ride.fireball, so there is no ridden fireball to deal its"
                    + " damage");
        }
    }

    /**
     * BLAZE TRAIN'S WEAPON, refused by name (X12, 2026-12-22), in {@link #summonFireballWeapon}'s form: the quantity is the
     * ridden dash's touch damage, and only a summon whose ride authors {@code train:} dashes. Only
     * {@code BlazeTrainContentTest} reaches the refusing arms.
     */
    private void summonTrainWeapon(String id, String weaponId) {
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' summon_train: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its summon cannot be checked"));
        if (weapon.summonId().isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_train: weapon '" + weaponId
                    + "' casts no summon, so there is no ridden dash to deal its damage");
        }
        boolean dashes = weapon.summon().map(s -> s.ride().flatMap(
                io.github.butterflysmp.rpg.core.summon.SummonDefinition.Ride::train).isPresent()).orElse(true);
        if (!dashes) {
            throw new IllegalArgumentException("enchant '" + id + "' summon_train: weapon '" + weaponId + "''s summon '"
                    + weapon.summonId().get() + "' authors no ride.train, so there is no ridden dash to deal its damage");
        }
    }

    /**
     * {@code bow_refill_by_level:} (u8/e-bow-refill, B4, 2026-12-23), refused by name. A {@code reload_time} enchant MUST
     * author it: it rolls on bows ({@code requires: reload}), and without it would do nothing there. A list of whole numbers
     * only: {@code getIntegerList} drops an entry it cannot read, which would refuse the file for a count nobody wrote.
     * The record holds the rest (one value a level, each 1 to {@code MOST_BOW_REFILL}, no other effect).
     */
    private static java.util.List<Integer> bowRefill(ConfigurationSection s, String id) {
        if (!s.contains("bow_refill_by_level")) {
            if (effect(s.getString("effect"), id) != io.github.butterflysmp.rpg.core.enchant.EnchantEffect.RELOAD_TIME) {
                return java.util.List.of();
            }
            throw new IllegalArgumentException("enchant '" + id + "' has effect: reload_time and no bow_refill_by_level:;"
                    + " a bow has no reload, so it must say how many arrows a second each level adds to the quiver's refill");
        }
        java.util.List<?> raw = s.getList("bow_refill_by_level");
        if (raw == null || raw.isEmpty() || !raw.stream().allMatch(v -> v instanceof Integer)) {
            throw new IllegalArgumentException("enchant '" + id + "' declares bow_refill_by_level: "
                    + s.get("bow_refill_by_level") + "; it must be a list of whole numbers, one a level");
        }
        return s.getIntegerList("bow_refill_by_level");
    }

    /**
     * {@code rollable: false} or absent (true), 2026-12-20 (Ben, of Chronos and Expanded Quiver: "On second thought, remove
     * them from being rolable entirely for now."). False keeps the enchant out of every roll pool; it still loads, names,
     * renders and acts. A MECHANICAL key, refused by name when it is not a YAML boolean, as {@link #guaranteed}; the record
     * refuses it beside {@code guaranteed: true}, {@code weapon:}, {@code element:} and {@code armor_slot:}.
     */
    private static boolean rollable(ConfigurationSection s, String id) {
        if (!s.contains("rollable")) return true;
        if (!s.isBoolean("rollable")) {
            throw new IllegalArgumentException("enchant '" + id + "' declares rollable: '" + s.get("rollable")
                    + "'; it must be true or false");
        }
        return s.getBoolean("rollable");
    }

    /**
     * {@code class:} AS A YAML LIST (the seat's brief of 2026-12-20, L1, the way {@code weapon:} takes one id or a list):
     * empty when {@code class:} is a scalar (read by {@link #gearClass} as before). Each entry is a class by the same parser
     * as the scalar, refused BY NAME when it is not one: {@code universal} inside a list (universal is every class, so it
     * is written alone), an unknown name, a non-string, and an empty list. {@code accessory} by {@link #gearClass}'s own
     * refusal.
     */
    private static java.util.List<GearClass> classList(ConfigurationSection s, String id, EnchantEffect effect) {
        if (!s.isList("class")) return java.util.List.of();
        java.util.List<?> raw = s.getList("class");
        if (raw == null || raw.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares class: [] with no class in it");
        }
        java.util.List<GearClass> out = new java.util.ArrayList<>(raw.size());
        for (Object entry : raw) {
            if (!(entry instanceof String text)) {
                throw new IllegalArgumentException("enchant '" + id + "' declares class: entry '" + entry
                        + "', which is not a class name");
            }
            if (UNIVERSAL.equalsIgnoreCase(text.trim())) {
                throw new IllegalArgumentException("enchant '" + id + "' declares universal inside a class list; universal"
                        + " is every class, so it is written alone");
            }
            out.add(gearClass(text.trim(), id, effect));
        }
        return out;
    }

    /**
     * T7 (true tooltips, 2026-11-26): {@code ability_description:}, the prose a behaviour enchant shows in place of the
     * ability it changes. A YAML list; a scalar is refused by name rather than read as nothing. Its D1 tokens are checked
     * by NAME here: whether the changed ability's cast has the quantity is checked where both are loaded
     * ({@code TrueTooltipsContentTest}), because this loader cannot see the weapon's cast.
     */
    private static java.util.List<String> abilityDescription(ConfigurationSection s, String id) {
        if (s.isString("ability_description")) {
            throw new IllegalArgumentException("enchant '" + id + "' ability_description: must be a YAML list (one '- '"
                    + " item per line), not a single string");
        }
        java.util.List<String> lines = s.getStringList("ability_description");
        try {
            io.github.butterflysmp.rpg.core.weapon.DescriptionTokens.validate(lines,
                    new io.github.butterflysmp.rpg.core.ability.CastSpec.Volley(1, 2, 1,
                            new io.github.butterflysmp.rpg.core.ability.CastSpec.Ray(1)));   // a cast with a count: names only
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("enchant '" + id + "' ability_description: " + e.getMessage());
        }
        return lines;
    }

    /**
     * G1 (2026-11-24): {@code guaranteed: true} or absent (false). A MECHANICAL key, so anything but a YAML boolean is
     * refused by name: {@code guaranteed: yes-please} must not quietly read as false. The record refuses it on an enchant
     * that names no weapon.
     */
    private static boolean guaranteed(ConfigurationSection s, String id) {
        if (!s.contains("guaranteed")) return false;
        if (!s.isBoolean("guaranteed")) {
            throw new IllegalArgumentException("enchant '" + id + "' declares guaranteed: '" + s.get("guaranteed")
                    + "'; it must be true or false");
        }
        return s.getBoolean("guaranteed");
    }

    /**
     * {@code cluster_bombs:}'s {@code needs_sight} (Ben, 2026-12-20: "Yes, walls block it"): {@code true} or absent (the
     * burst default, false). A MECHANICAL key, refused by name when it is not a YAML boolean, as {@link #guaranteed}.
     */
    private static boolean needsSight(ConfigurationSection b, String id, String block) {
        if (!b.contains("needs_sight")) {
            return io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Burst.DEFAULT_NEEDS_SIGHT;
        }
        if (!b.isBoolean("needs_sight")) {
            throw new IllegalArgumentException("enchant '" + id + "' " + block + ": needs_sight: '" + b.get("needs_sight")
                    + "'; it must be true or false");
        }
        return b.getBoolean("needs_sight");
    }

    /**
     * THE BEHAVIOUR BLOCK (the seat's B1, 2026-11-23), read for the effect that names it: today {@code shockwave:}. The
     * record ({@code EnchantDefinition.requireBehaviour}) refuses a behavioural effect without its block, a stat effect
     * with one, and levels that disagree with {@code max_level}; this method refuses a block whose own keys are missing
     * or malformed, BY THE KEY'S NAME (a misspelt key must never fall back to a default and act at a number nobody
     * wrote). The block's shape:
     *
     * <pre>
     * shockwave:
     *   hits: 3                       # hits on ONE target within the window
     *   window_ticks: 60
     *   cooldown_ticks: 5             # per player
     *   damage_by_level: [10, 15, 20] # one per level
     *   radius_by_level: [3, 4, 5]    # blocks, one per level
     *   element: kinetic              # the damage's element
     *   visual: tremor_wave           # optional: presented once at the origin
     * </pre>
     */
    private io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour(ConfigurationSection s, String id, String weapon) {
        java.util.List<String> present = new java.util.ArrayList<>();
        for (String key : BEHAVIOUR_BLOCKS) if (s.contains(key)) present.add(key);
        if (present.isEmpty()) return null;
        if (present.size() > 1) {
            throw new IllegalArgumentException("enchant '" + id + "' declares " + present + "; one behaviour block at most");
        }
        String name = present.get(0);
        ConfigurationSection b = s.getConfigurationSection(name);
        if (b == null) throw new IllegalArgumentException("enchant '" + id + "': " + name + ": must be a block of keys");
        if (name.equals("grant_trigger")) return grantTrigger(b, id, weapon);
        if (name.equals("cast_tune")) return castTune(b, id, weapon);
        // scorch_boost (Mana Burn, 2026-11-24): percent_by_level, one per level, each above 0. No weapon: the stamp is
        // the hit's, whatever weapon carrying it made it; eligibility is the file's element and class.
        if (name.equals("scorch_boost")) {
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ScorchBoost(
                        requiredDoubles(b, "percent_by_level", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' scorch_boost: " + ex.getMessage(), ex);
            }
        }
        // hit_chain (Wildfire, 2026-11-24): window_ticks, cap_percent, step_percent_by_level; its weapon is the enchant's
        // own weapon:, which must be one this loader can see. No element: the chain multiplies the weapon's own hit.
        if (name.equals("hit_chain")) {
            if (weapon == null) {
                throw new IllegalArgumentException("enchant '" + id + "' hit_chain: chains one weapon's hits, so the"
                        + " enchant must declare weapon: <id>");
            }
            if (weaponDefinition.apply(weapon).isEmpty()) {
                throw new IllegalArgumentException("enchant '" + id + "' hit_chain: weapon '" + weapon
                        + "' is not a weapon this loader can see");
            }
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.HitChain(weapon,
                        requiredInt(b, "window_ticks", id), requiredDouble(b, "cap_percent", id),
                        requiredDoubles(b, "step_percent_by_level", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' hit_chain: " + ex.getMessage(), ex);
            }
        }
        // drumming_beat (the Bone Club's, 2026-11-26, M3): gap_ticks, step_percent_by_level, and the two sounds (M7, optional
        // Minecraft sound keys); its weapon is the enchant's own weapon:, which must be one this loader can see. No element:
        // it changes the weapon's own hit's crit chance.
        if (name.equals("drumming_beat")) {
            if (weapon == null) {
                throw new IllegalArgumentException("enchant '" + id + "' drumming_beat: counts one weapon's hits, so the"
                        + " enchant must declare weapon: <id>");
            }
            if (weaponDefinition.apply(weapon).isEmpty()) {
                throw new IllegalArgumentException("enchant '" + id + "' drumming_beat: weapon '" + weapon
                        + "' is not a weapon this loader can see");
            }
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.DrummingBeat(weapon,
                        requiredInt(b, "gap_ticks", id), requiredDoubles(b, "step_percent_by_level", id),
                        b.getString("beat_sound"), b.getString("reset_sound"));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' drumming_beat: " + ex.getMessage(), ex);
            }
        }
        // void_pull (Voidpiercer, the Whisper of the Void's; the seat's brief R1, 2026-12-18): reach_by_level and
        // every_by_level, one each per level (EnchantDefinition.requireBehaviour holds both to max_level); its weapon is the
        // enchant's own weapon:, which must be one this loader can see AND whose own on_hit authors the void pull the levels
        // replace (NAME THE QUANTITY: a weapon with no pull has no reach and no N for a level to move).
        if (name.equals("void_pull")) {
            if (weapon == null) {
                throw new IllegalArgumentException("enchant '" + id + "' void_pull: changes one weapon's void pull, so the"
                        + " enchant must declare weapon: <id>");
            }
            io.github.butterflysmp.rpg.core.weapon.WeaponDefinition w = weaponDefinition.apply(weapon).orElseThrow(() ->
                    new IllegalArgumentException("enchant '" + id + "' void_pull: weapon '" + weapon
                            + "' is not a weapon this loader can see"));
            boolean authors = w.triggers().stream().anyMatch(t ->
                    io.github.butterflysmp.rpg.core.enchant.VoidPulls.authored(t.ability().onHit()).isPresent());
            if (!authors) {
                throw new IllegalArgumentException("enchant '" + id + "' void_pull: weapon '" + weapon
                        + "' authors no void_pull in its on_hit, so there is no pull for a level to change");
            }
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.VoidPull(weapon,
                        requiredDoubles(b, "reach_by_level", id), requiredInts(b, "every_by_level", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' void_pull: " + ex.getMessage(), ex);
            }
        }
        // soul_siphon (the seat's brief of 2026-12-20, F2): chance_percent REQUIRED, named when missing, validated by the
        // record (above 0, at most 100). The extra souls are the file's value_by_level, as Radiant Pulse's heal is.
        if (name.equals("soul_siphon")) {
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.SoulSiphon(
                        requiredDouble(b, "chance_percent", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' soul_siphon: " + ex.getMessage(), ex);
            }
        }
        // mana_siphon (the seat's brief of 2026-12-22, M1): soul_siphon's block for the mana pool, chance_percent REQUIRED,
        // named when missing, validated by the record. The mana is the file's value_by_level.
        if (name.equals("mana_siphon")) {
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ManaSiphon(
                        requiredDouble(b, "chance_percent", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' mana_siphon: " + ex.getMessage(), ex);
            }
        }
        // haze (the seat's brief of 2026-12-23, H1): damage_percent REQUIRED, named when missing, validated by the record
        // (above 0). The ticks of invisibility are the file's value_by_level.
        if (name.equals("haze")) {
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Haze(
                        requiredDouble(b, "damage_percent", id));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' haze: " + ex.getMessage(), ex);
            }
        }
        // radiant_pulse (the Healing Tome's, the seat's T1, 2026-12-01): radius and interval_ticks REQUIRED and validated by
        // the record (radius > 0, interval >= 1), named here when missing; the look optional, each particle a real one. No
        // element and no weapon: it sits on an accessory. Its heal is the file's value_by_level.
        if (name.equals("radiant_pulse")) {
            String particle = b.getString("particle");
            String heart = b.getString("heart_particle");
            for (String p : new String[] {particle, heart}) {
                if (p != null && !p.isBlank() && !AccessoryLoader.isParticle(p)) {
                    throw new IllegalArgumentException("enchant '" + id + "' radiant_pulse: unknown particle '" + p + "'");
                }
            }
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.RadiantPulse(
                        requiredDouble(b, "radius", id), requiredInt(b, "interval_ticks", id), particle,
                        b.getInt("particle_count", 0), heart, b.getString("sound"));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' radiant_pulse: " + ex.getMessage(), ex);
            }
        }
        // blink (the Blink Tome's, the seat's B1, 2026-12-01): every number REQUIRED and named when missing, validated by
        // the record; the look optional, the particle a real one. No element, no weapon: it sits on an accessory. Its
        // charges are the file's value_by_level.
        if (name.equals("blink")) {
            String particle = b.getString("particle");
            if (particle != null && !particle.isBlank() && !AccessoryLoader.isParticle(particle)) {
                throw new IllegalArgumentException("enchant '" + id + "' blink: unknown particle '" + particle + "'");
            }
            try {
                return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Blink(
                        requiredDouble(b, "trigger_radius", id), requiredDouble(b, "range", id),
                        requiredDouble(b, "clear_radius", id), requiredInt(b, "invisibility_ticks", id),
                        requiredInt(b, "recharge_ticks", id), particle, b.getInt("particle_count", 0), b.getString("sound"));
            } catch (IllegalArgumentException ex) {
                throw ex.getMessage().startsWith("enchant '") ? ex
                        : new IllegalArgumentException("enchant '" + id + "' blink: " + ex.getMessage(), ex);
            }
        }
        String element = requiredString(b, "element", id);
        if (!elementExists.test(element)) {
            throw new IllegalArgumentException("enchant '" + id + "' " + name + ": element '" + element
                    + "' is not a loaded element");
        }
        try {
            return switch (name) {
                case "shockwave" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shockwave(
                        requiredInt(b, "hits", id), requiredInt(b, "window_ticks", id), requiredInt(b, "cooldown_ticks", id),
                        requiredDoubles(b, "damage_by_level", id), requiredDoubles(b, "radius_by_level", id),
                        element, b.getString("visual"));
                // airburst: travel_blocks, count, angle_degrees, speed, burst_travel_blocks, damage_by_level, element, and
                // an OPTIONAL homing block for the bursts (Ben, 2026-11-23: "seek as well"): lerp, activation_blocks,
                // search_radius, all three required when it is present (as a projectile's, AbilitySchema.parseHoming),
                // judged by CastSpec.Homing. Absent: straight bursts, as before.
                case "airburst" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst(
                        requiredDouble(b, "travel_blocks", id), requiredInt(b, "count", id),
                        requiredDouble(b, "angle_degrees", id), requiredDouble(b, "speed", id),
                        requiredDouble(b, "burst_travel_blocks", id), requiredDoubles(b, "damage_by_level", id), element,
                        burstHoming(b.getConfigurationSection("homing"), id));
                // shatter (Shatter Caps, 2026-11-24): travel_blocks, speed, item (optional: the stone's look),
                // damage_by_level, element. Its weapon is the enchant's own weapon:, whose right click must be a
                // projectile WITH a spread (the stone replaces the spread, and the split relaunches it).
                case "shatter" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shatter(
                        shatterWeapon(id, weapon), requiredDouble(b, "travel_blocks", id), requiredDouble(b, "speed", id),
                        b.getString("item"), requiredDoubles(b, "damage_by_level", id), element);
                // focused_beam (Focused Beam, 2026-11-24): range, damage_by_level, element. Its weapon is the enchant's
                // own weapon:, whose right click must be a VOLLEY OF RAYS (the beam replaces the volley's shots with one of
                // its own ray, read from the weapon at run time).
                case "focused_beam" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.FocusedBeam(
                        focusedBeamWeapon(id, weapon), requiredDouble(b, "range", id),
                        requiredDoubles(b, "damage_by_level", id), element);
                // cluster_bombs (Cluster Bombs, F9, 2026-11-26): damage_by_level, element, radius, item (optional: the big
                // chunk's look), split_count, split_distance, split_fuse_ticks, split_lift. Its weapon is the enchant's own
                // weapon:, whose right click must be a FUSED projectile (the big chunk is thrown on its flight and fuse).
                case "cluster_bombs" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ClusterBombs(
                        clusterWeapon(id, weapon), requiredDoubles(b, "damage_by_level", id), element,
                        requiredDouble(b, "radius", id), b.getString("item"), requiredInt(b, "split_count", id),
                        requiredDouble(b, "split_distance", id), requiredInt(b, "split_fuse_ticks", id),
                        requiredDouble(b, "split_lift", id), needsSight(b, id, name));
                // fragmentation (Fragmentation, the seat's brief of 2026-12-21): damage_by_level, element, radius,
                // needs_sight (optional, as cluster_bombs'), visual (optional: played at each mob a fragment hits). Its weapon
                // is the enchant's own weapon:, whose right click must be a projectile that lands a literal damage on a mob
                // (NAME THE QUANTITY: a weapon with no such crystal has nothing to split).
                case "fragmentation" -> new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Fragmentation(
                        fragmentationWeapon(id, weapon), requiredDoubles(b, "damage_by_level", id), element,
                        requiredDouble(b, "radius", id), needsSight(b, id, name), b.getString("visual"));
                default -> throw new IllegalStateException("unreachable: " + name);
            };
        } catch (IllegalArgumentException ex) {
            throw ex.getMessage().startsWith("enchant '") ? ex
                    : new IllegalArgumentException("enchant '" + id + "' " + name + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * THE GRANTED TRIGGER (Lapis Crystal's D1, 2026-11-23). The block is an {@code input} and an {@code ability:} in the
     * SAME grammar a weapon's trigger uses ({@code AbilitySchema}): name, description, cooldown_ticks, cost, on_cast, cast,
     * on_hit. Its id is {@code <enchant id>/<input>} (its own cooldown); its element is the weapon's. Refused by name:
     * an enchant that is not weapon-specific; a weapon this loader cannot see; an input that is not left_click or
     * right_click; a weapon that already binds that gesture; a weapon that uses rounds (a magazine's left click is its reload
     * and its right click its shot; a bow's right click is its draw, and its left click does nothing).
     *
     * <pre>
     * grant_trigger:
     *   input: left_click
     *   ability:
     *     name: "Lapis Crystal"
     *     cooldown_ticks: 600
     *     cost: { resource: mana, amount: 30 }
     *     cast: { type: ... }
     * </pre>
     */
    private io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour grantTrigger(ConfigurationSection b, String id,
                                                                                   String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: is granted to one weapon, so the"
                    + " enchant must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' grant_trigger: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its gestures cannot be checked"));
        String input = requiredString(b, "input", id);
        if (!GRANTABLE_INPUTS.contains(input)) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: input '" + input + "' must be one of "
                    + GRANTABLE_INPUTS);
        }
        if (weapon.trigger(input).isPresent()) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: weapon '" + weaponId
                    + "' already binds " + input);
        }
        // Q3 (2026-12-07): "uses a store at all". A magazine's left click is its reload; a bow's does nothing, on Ben's word
        // (2026-12-23: "Left-click does nothing on a bow."), so a bow is refused too, in its own words.
        if (weapon.usesRounds()) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: weapon '" + weaponId
                    + (weapon.hasReload() ? "' has a quiver (left click is its reload), so no trigger may be granted to it"
                            : "' is a bow (its shot is its draw, and its left click does nothing), so no trigger may be granted to it"));
        }
        ConfigurationSection a = b.getConfigurationSection("ability");
        if (a == null) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: is missing its ability: block");
        }
        if (!a.isInt("cooldown_ticks")) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: ability is missing a whole-number"
                    + " 'cooldown_ticks'");
        }
        io.github.butterflysmp.rpg.core.ability.AbilityDefinition ability = new io.github.butterflysmp.rpg.core.ability.AbilityDefinition(
                id + "/" + input,
                a.getString("name", id),
                weapon.element(),
                a.getInt("cooldown_ticks"),
                AbilitySchema.parseCost(a.getConfigurationSection("cost")),
                AbilitySchema.parseCast(a.getConfigurationSection("cast")),
                AbilitySchema.parseEffects(a.getMapList("on_hit")),
                a.getStringList("description"),
                AbilitySchema.parseCastVisuals(a.getMapList("on_cast")));
        // A TIMED WINDOW IS THE ABILITY STONE'S (W1, 2026-12-15): a granted trigger is a weapon's, so it may not cast one.
        if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Window) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: a 'type: window' cast is opened only by"
                    + " the Ability Stone");
        }
        // A DECOY IS THE ABILITY STONE'S TOO (Levitate, update 7, 2026-12-21): its body is started after the stone's cast.
        if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Decoy) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: a 'type: decoy' cast is cast only by"
                    + " the Ability Stone");
        }
        // A RAPID FIRE IS THE ABILITY STONE'S TOO (Gunslinger, 2026-12-24).
        if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.RapidFire) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: a 'type: rapid_fire' cast is cast only by"
                    + " the Ability Stone");
        }
        // K7 (the seat's amendment 1, 2026-12-18): a granted trigger is a click, never a held Shift, so it may not launch a
        // pounce (WeaponDefinition refuses one off 'sneak_charge' for a weapon's own triggers; a granted one is not seen there).
        if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Pounce) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: a 'type: pounce' cast belongs only"
                    + " under a melee weapon's 'sneak_charge' trigger");
        }
        // D3: an orb's shot must name a LOADED element, by name, as every behaviour's element must.
        if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Orb orb && orb.shot() != null
                && !elementExists.test(orb.shot().element())) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: the orb's shot element '"
                    + orb.shot().element() + "' is not a loaded element");
        }
        try {   // D1: the granted ability's own description, against its own cast
            io.github.butterflysmp.rpg.core.weapon.DescriptionTokens.validate(ability.description(), ability.cast());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("enchant '" + id + "' grant_trigger: ability description: " + e.getMessage());
        }
        return new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger(weaponId, input, ability);
    }

    /**
     * THE CAST TUNE (the seat's G4, 2026-11-24): the one seam for a numeric change to the weapon's OWN right click. The
     * block:
     *
     * <pre>
     * cast_tune:
     *   quantity: damage              # damage | range | shots | windup | cooldown | spread_count
     *   value_by_level: [4, 8, 12]    # one per level; damage and range ADD, shots SETS, windup SUBTRACTS (ticks);
     *                                 # cooldown SUBTRACTS (ticks); spread_count ADDS bodies to a projectile spread
     * </pre>
     *
     * Refused BY NAME (ruling H's spirit: a tune must never advertise a number the cast cannot receive): an enchant that
     * is not weapon-specific; a weapon this loader cannot see; a weapon with no right click; a quantity that is not one of
     * the four; a quantity the right click does not HAVE (damage: no literal damage in its on_hit; range: neither a ray nor
     * a volley of rays; shots and windup: not a volley); a value the record refuses (a shot count below 1, a fraction of a
     * tick); and any level that would make the cast itself invalid, found by BUILDING the tuned cast for every level here
     * (a wind-up below 0, a warning flash at or after the shortened wind-up: {@code CastSpec.Volley}'s own refusals). The
     * level count against {@code max_level} is the record's.
     */
    private io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour castTune(ConfigurationSection b, String id,
                                                                               String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' cast_tune: tunes one weapon's cast, so the enchant"
                    + " must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' cast_tune: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its cast cannot be checked"));
        io.github.butterflysmp.rpg.core.ability.AbilityDefinition cast = weapon.trigger("right_click")
                .map(t -> t.ability())
                .orElseThrow(() -> new IllegalArgumentException("enchant '" + id + "' cast_tune: weapon '" + weaponId
                        + "' has no right click to tune"));
        String raw = requiredString(b, "quantity", id);
        io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune.Quantity quantity;
        try {
            quantity = io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune.Quantity.valueOf(
                    raw.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("enchant '" + id + "' cast_tune: quantity '" + raw
                    + "' must be one of damage, range, shots, windup, cooldown, spread_count");
        }
        io.github.butterflysmp.rpg.core.ability.CastSpec spec = cast.cast();
        boolean has = switch (quantity) {
            case DAMAGE -> cast.onHit().stream()
                    .anyMatch(e -> e instanceof io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage);
            case RANGE -> spec instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Ray
                    || (spec instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Volley v
                        && v.of() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Ray);
            case SHOTS, WINDUP -> spec instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Volley;
            // F7 (2026-11-26): a cooldown tune needs a cooldown to cut; never to 0, refused below where every level is built.
            case COOLDOWN -> cast.cooldownTicks() > 0;
            // RAPID GROWTH (the seat's G1 and G7, 2026-12-22): a spread count to add to, on a projectile; refused by name otherwise.
            case SPREAD_COUNT -> spec instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p && p.spread() != null;
        };
        if (!has) {
            throw new IllegalArgumentException("enchant '" + id + "' cast_tune: weapon '" + weaponId + "''s right click has"
                    + " no " + raw + " to tune");
        }
        io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune tune;
        try {
            tune = new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune(weaponId, quantity,
                    requiredDoubles(b, "value_by_level", id));
            for (int level = 1; level <= tune.levels(); level++) {
                io.github.butterflysmp.rpg.core.ability.CastTunes.tune(cast, java.util.List.of(
                        new io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour(id, level, tune)));
            }
        } catch (IllegalArgumentException ex) {
            throw ex.getMessage().startsWith("enchant '") ? ex
                    : new IllegalArgumentException("enchant '" + id + "' cast_tune: " + ex.getMessage(), ex);
        }
        return tune;
    }

    /** The gestures an enchant may grant (D1). */
    static final java.util.List<String> GRANTABLE_INPUTS = java.util.List.of("left_click", "right_click");

    /** Every behaviour block a file may declare, one at most (B1). */
    private static final java.util.List<String> BEHAVIOUR_BLOCKS = java.util.List.of("shockwave", "airburst", "shatter",
            "focused_beam", "grant_trigger", "cast_tune", "hit_chain", "scorch_boost", "cluster_bombs", "drumming_beat",
            "radiant_pulse", "blink", "void_pull", "soul_siphon", "fragmentation",
            "mana_siphon", "haze");

    /**
     * FRAGMENTATION'S WEAPON, refused by name (the seat's brief of 2026-12-21): weapon-specific, a weapon this loader can
     * see, and that weapon's right click a PROJECTILE that is neither fused nor bursting (those never strike a mob with a
     * hit of their own; {@code CastExecutor.launchOne} is where the split is wired) whose on_hit lands a literal damage (the
     * fragment's damage is that damage with its amount replaced) and authors no void pull (whose impact wraps the same
     * hit).
     */
    private String fragmentationWeapon(String id, String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' fragmentation: splits one weapon's crystal, so the"
                    + " enchant must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' fragmentation: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its shot cannot be checked"));
        boolean splits = weapon.trigger("right_click").map(t -> {
            io.github.butterflysmp.rpg.core.ability.AbilityDefinition a = t.ability();
            return a.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p
                    && !p.fused() && p.burst() == null
                    && a.onHit().stream().anyMatch(e -> e instanceof io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage)
                    && io.github.butterflysmp.rpg.core.enchant.VoidPulls.authored(a.onHit()).isEmpty();
        }).orElse(false);
        if (!splits) {
            throw new IllegalArgumentException("enchant '" + id + "' fragmentation: weapon '" + weaponId + "''s right"
                    + " click is not a projectile that lands a literal damage, so there is nothing to split");
        }
        return weaponId;
    }

    /**
     * FOCUSED BEAM'S WEAPON, refused by name (the seat's brief of 2026-11-24): the enchant must be weapon-specific, its
     * weapon one this loader can see, and that weapon's right click a VOLLEY whose inner cast is a RAY: the beam replaces
     * the volley's shots with one of that ray, so a weapon without one has nothing to focus.
     */
    private String focusedBeamWeapon(String id, String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' focused_beam: replaces one weapon's volley, so the"
                    + " enchant must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' focused_beam: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its volley cannot be checked"));
        boolean rayVolley = weapon.trigger("right_click")
                .map(t -> t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Volley v
                        && v.of() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Ray)
                .orElse(false);
        if (!rayVolley) {
            throw new IllegalArgumentException("enchant '" + id + "' focused_beam: weapon '" + weaponId + "''s right click is"
                    + " not a volley of rays, so there is nothing to focus");
        }
        return weaponId;
    }

    /**
     * SHATTER'S WEAPON, refused by name (the seat's brief of 2026-11-24): the enchant must be weapon-specific, its weapon
     * one this loader can see, and that weapon's right click a projectile WITH a spread: the stone replaces the spread,
     * and the split relaunches the weapon's own cast, so a weapon without one has nothing to shatter into.
     */
    private String shatterWeapon(String id, String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' shatter: replaces one weapon's spread, so the enchant"
                    + " must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' shatter: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its shot cannot be checked"));
        boolean spreadShot = weapon.trigger("right_click")
                .map(t -> t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p
                        && p.spread() != null)
                .orElse(false);
        if (!spreadShot) {
            throw new IllegalArgumentException("enchant '" + id + "' shatter: weapon '" + weaponId + "''s right click is"
                    + " not a projectile with a spread, so there is nothing to shatter into");
        }
        return weaponId;
    }

    /**
     * CLUSTER BOMBS' WEAPON, refused by name (F9, 2026-11-26): weapon-specific, a weapon this loader can see, and that
     * weapon's right click a FUSED projectile: the big chunk flies and goes off on its flight and fuse, and its split
     * relaunches the weapon's own chunk, so a weapon without one has nothing to cluster.
     */
    private String clusterWeapon(String id, String weaponId) {
        if (weaponId == null) {
            throw new IllegalArgumentException("enchant '" + id + "' cluster_bombs: replaces one weapon's throw, so the"
                    + " enchant must declare weapon: <id>");
        }
        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition weapon = weaponDefinition.apply(weaponId).orElseThrow(() ->
                new IllegalArgumentException("enchant '" + id + "' cluster_bombs: weapon '" + weaponId
                        + "' is not a weapon this loader can see, so its throw cannot be checked"));
        boolean fused = weapon.trigger("right_click")
                .map(t -> t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p
                        && p.fused())
                .orElse(false);
        if (!fused) {
            throw new IllegalArgumentException("enchant '" + id + "' cluster_bombs: weapon '" + weaponId + "''s right"
                    + " click is not a fused projectile, so there is nothing to cluster");
        }
        return weaponId;
    }

    /** The airburst's bursts' homing block, or null when the file declares none. */
    private static io.github.butterflysmp.rpg.core.ability.CastSpec.Homing burstHoming(ConfigurationSection h, String id) {
        if (h == null) return null;
        return new io.github.butterflysmp.rpg.core.ability.CastSpec.Homing(requiredDouble(h, "lerp", id),
                requiredDouble(h, "activation_blocks", id), requiredDouble(h, "search_radius", id));
    }

    private static int requiredInt(ConfigurationSection b, String key, String id) {
        if (!b.isInt(key)) {
            throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": is missing a whole-number '"
                    + key + "'");
        }
        return b.getInt(key);
    }

    private static double requiredDouble(ConfigurationSection b, String key, String id) {
        if (!(b.get(key) instanceof Number n)) {
            throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": is missing the number '"
                    + key + "'");
        }
        return n.doubleValue();
    }

    private static java.util.List<Double> requiredDoubles(ConfigurationSection b, String key, String id) {
        if (!b.isList(key)) {
            throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": is missing the list '" + key
                    + "' (one value per level)");
        }
        java.util.List<Double> out = new java.util.ArrayList<>();
        for (Object o : b.getList(key)) {
            if (!(o instanceof Number n)) {
                throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": '" + key + "' holds '" + o
                        + "', which is not a number");
            }
            out.add(n.doubleValue());
        }
        return out;
    }

    /** A list of WHOLE numbers, one per level (R1's every_by_level): a fraction is refused by name, never truncated. */
    private static java.util.List<Integer> requiredInts(ConfigurationSection b, String key, String id) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (double d : requiredDoubles(b, key, id)) {
            if (d != Math.rint(d) || Math.abs(d) > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": '" + key + "' holds " + d
                        + ", which is not a whole number");
            }
            out.add((int) d);
        }
        return out;
    }

    private static String requiredString(ConfigurationSection b, String key, String id) {
        String v = b.getString(key);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException("enchant '" + id + "' " + b.getName() + ": is missing '" + key + "'");
        }
        return v.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * W1: absent is not weapon-specific; present makes the enchant WEAPON-SPECIFIC to that one weapon, and must name a
     * LOADED WEAPON (not a shield, armour piece or accessory: only a weapon has a weapon slot worth filling; since
     * 2026-12-17, R3, a {@code class: tool} enchant names LOADED TOOLS instead, see {@link #withTools}). Refused
     * by name otherwise, and refused when the enchant's {@code class:} names a class other than that weapon's, because
     * such an enchant could never roll (the weapon pool applies the class filter, as the unique pool does).
     */
    /**
     * E1 (the seat, 2026-11-25): {@code armor_slot: head|chest|legs|feet}, or absent. A MECHANICAL key: an unknown slot
     * is refused by name rather than read as absent, so a typo never ships a piece-specific enchant that rolls nowhere.
     * The record refuses it with weapon:, with element:, and on any class but armor.
     */
    private io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot(String raw, String id) {
        if (raw == null) return null;
        io.github.butterflysmp.rpg.core.weapon.ArmorSlot slot = io.github.butterflysmp.rpg.core.weapon.ArmorSlot.fromName(raw.trim());
        if (slot == null) {
            throw new IllegalArgumentException("enchant '" + id + "' declares armor_slot: '" + raw
                    + "'; expected head, chest, legs or feet");
        }
        return slot;
    }

    /**
     * {@code weapon:}, ONE ID OR A LIST OF THEM (the seat's B6, 2026-12-12: Heavy Shots belongs to the Crossbow and the
     * Gilded Crossbow). A scalar reads exactly as it did before, so every shipped enchant loads unchanged. Each id is held
     * to {@link #weapon}'s rules, by name. Absent is none; an empty list is refused, as a blank scalar is.
     */
    private java.util.List<String> weapons(ConfigurationSection s, String id, GearClass gearClass) {
        if (!s.contains("weapon")) return java.util.List.of();
        if (!s.isList("weapon")) {
            String one = weapon(s.getString("weapon"), id, gearClass);
            return one == null ? java.util.List.of() : java.util.List.of(one);
        }
        java.util.List<?> raw = s.getList("weapon");
        if (raw == null || raw.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares weapon: [] with no weapon in it; leave it out"
                    + " unless it belongs to a weapon");
        }
        java.util.List<String> out = new java.util.ArrayList<>(raw.size());
        for (Object entry : raw) {
            if (!(entry instanceof String text)) {
                throw new IllegalArgumentException("enchant '" + id + "' declares weapon: entry '" + entry
                        + "', which is not a weapon id");
            }
            out.add(weapon(text, id, gearClass));
        }
        return out;
    }

    private String weapon(String raw, String id, GearClass gearClass) {
        if (raw == null) return null;
        String weapon = raw.trim().toLowerCase(java.util.Locale.ROOT);
        java.util.Optional<GearClass> cls = weapon.isEmpty() ? java.util.Optional.empty() : weaponClass.apply(weapon);
        // THE TOOL ENCHANTS (the seat's R3, 2026-12-17): under class: tool, weapon: names a LOADED TOOL and nothing else;
        // under any other class, a tool id is refused by name (only class: tool can roll on a tool). No new key.
        if (gearClass == GearClass.TOOL) {
            if (!weapon.isEmpty() && toolExists.test(weapon)) return weapon;
            if (cls.isPresent()) {
                throw new IllegalArgumentException("enchant '" + id + "' declares weapon: " + weapon + ", which is a weapon,"
                        + " and class: tool; a tool enchant names tools");
            }
            throw new IllegalArgumentException("enchant '" + id + "' declares weapon: '" + raw
                    + "', which is not a loaded tool");
        }
        if (cls.isEmpty() && !weapon.isEmpty() && toolExists.test(weapon)) {
            throw new IllegalArgumentException("enchant '" + id + "' declares weapon: " + weapon + ", which is a tool, and"
                    + " class: " + (gearClass == null ? "universal" : gearClass.name().toLowerCase(java.util.Locale.ROOT))
                    + "; only class: tool may name a tool");
        }
        if (cls.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares weapon: '" + raw
                    + "', which is not a loaded weapon");
        }
        if (gearClass != null && gearClass != cls.get()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares weapon: " + weapon + " (class "
                    + cls.get().name().toLowerCase(java.util.Locale.ROOT) + ") and class: "
                    + gearClass.name().toLowerCase(java.util.Locale.ROOT) + "; it could never roll");
        }
        return weapon;
    }

    /**
     * U1: absent is a NORMAL enchant; present makes it UNIQUE to gear of that element, and must name a LOADED element.
     * Refused by name otherwise: a misspelt element would make a unique enchant that no gear can ever roll, silently.
     */
    private String element(String raw, String id) {
        if (raw == null) return null;
        String element = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (element.isEmpty() || !elementExists.test(element)) {
            throw new IllegalArgumentException("enchant '" + id + "' declares element: '" + raw
                    + "', which is not a loaded element");
        }
        return element;
    }

    /**
     * THE QUANTITY THE ENCHANT NEEDS THE HELD WEAPON TO HAVE (the seat's ruling H, 2026-11-22): absent is none;
     * {@code reload} (reload_ticks above 0, or a bow, whose quiver refills itself: 2026-12-23) or {@code quiver} (quiver_size above 0); since then {@code wielder_hit} (K),
     * {@code ride} (S2) and {@code durability} (U1, 2026-12-11: the item's material has a maximum durability above 0,
     * on ANY kind of gear). A MECHANICAL GATE, so an unknown value
     * is REFUSED by name, never defaulted: a misspelt requirement that fell back to none would roll the enchant onto the
     * weapons it was written to keep it off.
     */
    static io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires(String raw, String id) {
        if (raw == null) return io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.NONE;
        return switch (raw.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "reload" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.RELOAD;
            case "quiver" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.QUIVER;
            case "wielder_hit" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.WIELDER_HIT;
            case "ride" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.RIDE;   // S2, Soul Bond, 2026-12-08
            case "durability" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.DURABILITY;   // U1, Unbreaking, 2026-12-11
            case "mining_loot" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.MINING_LOOT;   // F1, Fortune, 2026-12-21
            case "direct_summon" -> io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.DIRECT_SUMMON;   // M5, Mark, 2026-12-21
            default -> throw new IllegalArgumentException("enchant '" + id + "' declares requires: '" + raw
                    + "'; it must be reload, quiver, wielder_hit, ride, durability, mining_loot or direct_summon, or absent");
        };
    }

    /**
     * The mechanism this enchant binds to. REQUIRED, and never defaulted.
     *
     * A default would have to be {@code durability}, which would silently turn a damage enchant
     * whose {@code effect:} line was misspelled into an Unbreaking that grants no damage and skips
     * wear instead -- working, wrong, and invisible. The same reasoning makes {@code class} required
     * on a weapon.
     */
    private static EnchantEffect effect(String raw, String id) {
        if (raw == null) {
            throw new IllegalArgumentException("enchant '" + id + "' is missing required 'effect'"
                    + " (one of " + Arrays.toString(EnchantEffect.values()) + ")");
        }
        EnchantEffect parsed = EnchantEffect.fromName(raw);
        if (parsed == null) {
            throw new IllegalArgumentException("Unknown effect '" + raw + "' in enchant '" + id
                    + "'; expected one of " + Arrays.toString(EnchantEffect.values()));
        }
        return parsed;
    }

    /**
     * The class gate. REQUIRED, and {@code universal} is spelled out rather than being what you get
     * by leaving the line off -- an absent gate on a damage enchant is exactly the mistake that
     * would make Sharpness boost every weapon in the game, and it must not be reachable by
     * forgetting something.
     *
     * <p>Returns null for {@code universal}, which is the no-gate value {@code DamageEnchants}
     * expects. Every other name goes through {@link GearClass#fromName}, so the enchant and the
     * weapon it sits on are parsed by ONE function and cannot disagree about what "ranger" means.
     * Note the token is {@code ranger}, matching the enum and every weapon yml; "Ranged" is only the
     * tooltip's label for it.
     */
    private static GearClass gearClass(String raw, String id, EnchantEffect effect) {
        if (raw == null) {
            throw new IllegalArgumentException("enchant '" + id + "' is missing required 'class'"
                    + " (universal, or one of " + Arrays.toString(GearClass.values()) + ")");
        }
        if (UNIVERSAL.equalsIgnoreCase(raw)) return null;
        GearClass parsed = GearClass.fromName(raw);
        if (parsed == null) {
            throw new IllegalArgumentException("Unknown class '" + raw + "' in enchant '" + id
                    + "'; expected " + UNIVERSAL + " or one of "
                    + Arrays.toString(GearClass.values()));
        }
        // Ruling A4, EXPLICIT. GearClass.ACCESSORY exists so exhaustive switches must answer for
        // accessories, and fromName therefore parses `class: accessory`. Every effect's gate in
        // EnchantDefinition is an allowlist and would refuse it anyway -- in a gate's words, for a
        // gate's reason. This says the true one: accessories take no part in enchanting.
        // EnchantLoaderTest asserts THIS text, which is the only reading deleting this line reddens.
        // G1 (the seat, 2026-11-30): the ONE exception is an effect that declares itself an ACCESSORY BEHAVIOUR
        // (EnchantEffect.accessoryBehaviour, One of Us alone): class: accessory is what keeps it out of every pool.
        if (parsed == GearClass.ACCESSORY && (effect == null || !effect.accessoryBehaviour())) {
            throw new IllegalArgumentException("enchant '" + id + "': " + AccessoryRefusals.ENCHANT_CLASS);
        }
        return parsed;
    }

    /** The content token for "no class gate". Not a {@link GearClass} constant, by design. */
    private static final String UNIVERSAL = "universal";
}
