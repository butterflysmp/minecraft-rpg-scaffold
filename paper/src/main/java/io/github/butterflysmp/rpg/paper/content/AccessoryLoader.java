package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.AccessoryBehaviour;
import io.github.butterflysmp.rpg.core.accessory.AccessoryNegatives;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * {@code content/accessories/<id>.yml} -> {@link AccessoryDefinition}. One file per accessory, the id
 * is the filename. The {@code ShieldLoader} shape: sorted, per file, a bad file logged by name and
 * skipped.
 *
 * <pre>
 * display_name: "&lt;gold&gt;Fletcher's Quiver&lt;/gold&gt;"
 * rarity: rare
 * material: shulker_shell        # one of AccessoryDefinition.MATERIALS
 * slot: class                    # universal | class
 * class: ranger                  # class items only: melee | ranger | mage
 * type: quiver                   # class items only: gauntlet | quiver | scroll
 * modifiers:
 *   class_damage: 3
 *   crit_chance: 0.05
 *   health_regen: -0.04          # a drawback -- see AccessoryNegatives
 * flavor:
 *   - "..."
 * dev_item: true                 # optional: a dev item slated for deletion (D1, 2026-11-30); dev servers only
 * </pre>
 *
 * <h2>What this adds to the definition's own refusals</h2>
 *
 * <ul>
 *   <li><b>Every key under {@code modifiers} must be a known stat</b> -- an unknown one refuses the
 *       file rather than being ignored, because an ignored modifier is a tooltip line that is simply
 *       missing, with nothing to say why.
 *   <li><b>Negatives</b>, through {@link AccessoryNegatives} (ruling Q7). They are checked here and
 *       not in the record because one bound needs the max-mana base, which this is handed.
 *   <li><b>An id another gear kind already holds is REFUSED</b>, not warned about. The other four
 *       kinds only warn on a collision, and {@code /rpg give} takes the first match, so a colliding
 *       accessory would be unmintable while looking loaded. A new kind should not inherit that.
 * </ul>
 */
public final class AccessoryLoader {

    /** The stats an accessory may NOT carry: the souls pair, fragments only (U2, 2026-11-29). */
    static final java.util.Set<AccessoryStat> ACCESSORY_REFUSED =
            java.util.EnumSet.of(AccessoryStat.MAX_SOULS, AccessoryStat.SOUL_HARVESTING);

    private final Logger log;
    private final double maxManaBase;

    /**
     * @param maxManaBase the base mana pool, for the max-mana drawback bound. {@code RpgPlugin} owns
     *                    the number and passes it, rather than core keeping a second copy.
     */
    public AccessoryLoader(Logger log, double maxManaBase) {
        this(log, maxManaBase, enchantId -> java.util.Optional.empty());
    }

    /**
     * @param enchants the LOADED enchants, by id (the seat's E1/E2, 2026-11-30): an accessory's {@code enchants:} entry must
     *                 name one, at a {@code starts_at} no higher than its {@code max_level}, whose effect may sit on an
     *                 accessory ({@code EnchantEffect.wearerStat}). The two-argument form loads none, so any declared
     *                 enchant is refused there.
     */
    public AccessoryLoader(Logger log, double maxManaBase,
                           java.util.function.Function<String, java.util.Optional<EnchantDefinition>> enchants) {
        this(log, maxManaBase, enchants, true);
    }

    /**
     * @param devServer {@code SelfTestGuard.DEV_PROPERTY}, read ONCE in {@code RpgPlugin}: the one dev-server marker the dev
     *                  enchants and the loot's dev sources also take (the seat's D2, 2026-11-30). Off a dev server an
     *                  accessory declaring {@code dev_item: true} is parsed but NOT registered, and one INFO line names
     *                  every such id. The shorter constructors pass {@code true}: they are the tests' shape, which load
     *                  every shipped file; {@code RpgPlugin} is the one caller that passes the marker.
     */
    public AccessoryLoader(Logger log, double maxManaBase,
                           java.util.function.Function<String, java.util.Optional<EnchantDefinition>> enchants,
                           boolean devServer) {
        this.log = log;
        this.maxManaBase = maxManaBase;
        this.enchants = enchants;
        this.devServer = devServer;
    }

    private final java.util.function.Function<String, java.util.Optional<EnchantDefinition>> enchants;
    private final boolean devServer;
    /** Every id whose file declared {@code dev_item: true} at the last {@link #loadAll}, registered or not. */
    private final java.util.Set<String> devItems = new java.util.TreeSet<>();

    /**
     * The ids the last {@link #loadAll} read as dev items (D3): on a dev server they are loaded, off one they are not, and
     * the loot loader refuses any table naming one BY NAME either way, which a registry lookup alone cannot do off a dev
     * server (there the id is simply unknown).
     */
    public java.util.Set<String> devItems() {
        return java.util.Collections.unmodifiableSet(devItems);
    }

    /**
     * The optional {@code enchants:} list (E1; several since M1): each entry {@code id} and {@code starts_at}, in column
     * order. More entries than the table has columns ({@code EnchantRoll.SLOTS}, M1) skips the registry checks, so the
     * definition's own refusal is the one the boot log names; the definition also refuses an id twice, and a first entry
     * that does not start or a later one that does (M2, quoting Ben).
     */
    java.util.List<io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant> parseEnchants(String id, ConfigurationSection s) {
        if (!s.contains("enchants")) return java.util.List.of();
        if (!s.isList("enchants")) {
            throw new IllegalArgumentException("accessory '" + id + "' has 'enchants:' that is not a list of"
                    + " { id, starts_at } entries");
        }
        java.util.List<io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant> out = new java.util.ArrayList<>();
        for (Map<?, ?> entry : s.getMapList("enchants")) {
            Object enchantId = entry.get("id");
            Object startsAt = entry.get("starts_at");
            if (!(enchantId instanceof String name) || name.isBlank()) {
                throw new IllegalArgumentException("accessory '" + id + "' has an enchants entry with no id: " + entry);
            }
            if (!(startsAt instanceof Integer level)) {
                throw new IllegalArgumentException("accessory '" + id + "' enchant '" + name
                        + "' has starts_at " + startsAt + "; it must be a whole number");
            }
            try {
                out.add(new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant(name.trim(), level));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("accessory '" + id + "': " + ex.getMessage());
            }
        }
        if (out.size() > io.github.butterflysmp.rpg.core.enchant.EnchantRoll.SLOTS) return out;
        for (io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant declared : out) {
            EnchantDefinition def = enchants.apply(declared.enchantId()).orElseThrow(() -> new IllegalArgumentException(
                    "accessory '" + id + "' declares enchant '" + declared.enchantId() + "', which is not a loaded enchant"));
            if (declared.startsAt() > def.maxLevel()) {
                throw new IllegalArgumentException("accessory '" + id + "' starts enchant '" + declared.enchantId()
                        + "' at " + declared.startsAt() + ", above its max_level " + def.maxLevel());
            }
            if (!def.effect().onAccessory()) {   // E2, and G1: a wearer stat or an accessory behaviour
                throw new IllegalArgumentException("accessory '" + id + "' declares enchant '" + declared.enchantId()
                        + "', whose effect " + def.effect().name().toLowerCase(java.util.Locale.ROOT) + " may not sit on an"
                        + " accessory: only a plain stat of the wearer (EnchantEffect.wearerStat, the seat's E2) or an accessory behaviour"
                        + " (EnchantEffect.accessoryBehaviour, G1) may");
            }
        }
        // T2 (the seat, 2026-12-01): a MODIFIER (EnchantEffect.modifies) does nothing by itself, so the accessory must declare
        // an enchant with the effect it modifies. Read off the effect, never a list of ids.
        java.util.Set<io.github.butterflysmp.rpg.core.enchant.EnchantEffect> declaredEffects =
                java.util.EnumSet.noneOf(io.github.butterflysmp.rpg.core.enchant.EnchantEffect.class);
        for (io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant declared : out) {
            declaredEffects.add(enchants.apply(declared.enchantId()).orElseThrow().effect());
        }
        for (io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant declared : out) {
            io.github.butterflysmp.rpg.core.enchant.EnchantEffect effect = enchants.apply(declared.enchantId()).orElseThrow().effect();
            if (effect.modifies() != null && !declaredEffects.contains(effect.modifies())) {
                String behaviour = effect.modifies().name().toLowerCase(java.util.Locale.ROOT);
                throw new IllegalArgumentException("accessory '" + id + "' declares enchant '" + declared.enchantId()
                        + "', which modifies " + behaviour + ", but no enchant with effect " + behaviour
                        + "; a modifier does nothing by itself");
            }
        }
        // T3: every column at its top level must still give a pulse of 1 tick or more (refused, never floored).
        java.util.Map<String, Integer> top = new java.util.LinkedHashMap<>();
        for (io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant declared : out) {
            top.put(declared.enchantId(), enchants.apply(declared.enchantId()).orElseThrow().maxLevel());
        }
        try {
            io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms.of(top, enchants);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("accessory '" + id + "' at every column's top level: " + ex.getMessage());
        }
        return out;
    }

    /**
     * @param takenByAnotherKind true for an id a weapon, shield, armour piece or tool already holds
     */
    public AccessoryRegistry loadAll(File dir, Predicate<String> takenByAnotherKind) {
        AccessoryRegistry registry = new AccessoryRegistry();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return registry;

        Arrays.sort(files); // deterministic load order across filesystems
        int skipped = 0;
        devItems.clear();
        java.util.List<String> devOnly = new java.util.ArrayList<>();
        for (File f : files) {
            try {
                String id = idOf(f);
                if (takenByAnotherKind.test(id)) {
                    throw new IllegalArgumentException("id '" + id + "' is already a weapon, shield,"
                            + " armour piece or tool; /rpg give would mint that instead. Rename the"
                            + " accessory -- ids are unique across all five gear kinds");
                }
                AccessoryDefinition def = parse(id, YamlConfiguration.loadConfiguration(f));
                // D2: parsed first (a malformed dev file is still named as malformed), then held back off a dev server.
                if (def.devItem()) {
                    devItems.add(id);
                    if (!devServer) {
                        devOnly.add(id);
                        continue;
                    }
                }
                registry.register(def);
            } catch (RuntimeException ex) {
                skipped++;
                log.warning("Skipping malformed accessory '" + f.getName() + "': " + ex.getMessage());
            }
        }
        if (skipped > 0) {
            log.warning(skipped + " accessory file(s) were skipped. The server is still running, "
                    + "but those accessories are not loaded.");
        }
        // D2: the dev enchants' line, in their shape: INFO, not a warning, because on a real server this is the expected case.
        if (!devOnly.isEmpty()) {
            log.info("Dev-only accessories not loaded (not a dev server): " + devOnly);
        }
        return registry;
    }

    private static String idOf(File f) {
        String name = f.getName();
        return name.substring(0, name.length() - ".yml".length());
    }

    private AccessoryDefinition parse(String id, ConfigurationSection s) {
        String displayName = s.getString("display_name", id);
        Rarity rarity = Rarity.fromName(s.getString("rarity", "common"));
        if (rarity == null) {
            throw new IllegalArgumentException("accessory '" + id + "' has unknown rarity '"
                    + s.getString("rarity") + "'");
        }

        String slotToken = s.getString("slot");
        AccessorySlotKind slot = AccessorySlotKind.fromName(slotToken);
        if (slot == null) {
            throw new IllegalArgumentException("accessory '" + id + "' has slot '" + slotToken
                    + "'; expected universal or class");
        }

        WeaponClass accessoryClass = null;
        String classToken = s.getString("class");
        if (classToken != null) {
            accessoryClass = weaponClass(classToken);
            if (accessoryClass == null) {
                throw new IllegalArgumentException("accessory '" + id + "' has unknown class '"
                        + classToken + "'; expected one of " + Arrays.stream(WeaponClass.values()).map(c -> c.name().toLowerCase(java.util.Locale.ROOT)).toList());
            }
        }

        AccessoryType type = null;
        String typeToken = s.getString("type");
        if (typeToken != null) {
            type = AccessoryType.fromName(typeToken);
            if (type == null) {
                throw new IllegalArgumentException("accessory '" + id + "' has unknown type '"
                        + typeToken + "'; expected one of " + Arrays.stream(AccessoryType.values()).map(AccessoryType::token).toList());
            }
        }

        Map<AccessoryStat, Double> modifiers = new EnumMap<>(AccessoryStat.class);
        ConfigurationSection section = s.getConfigurationSection("modifiers");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                AccessoryStat stat = AccessoryStat.fromName(key);
                if (stat == null) {
                    throw new IllegalArgumentException("accessory '" + id + "' modifies unknown stat '"
                            + key + "'; an accessory may modify only " + Arrays.stream(AccessoryStat.values())
                            .filter(st -> !ACCESSORY_REFUSED.contains(st))
                            .map(AccessoryStat::token).toList());
                }
                if (ACCESSORY_REFUSED.contains(stat)) {
                    throw new IllegalArgumentException("accessory '" + id + "' modifies " + stat.token()
                            + ", which only a fragment may carry (no reconcile merges an accessory's souls; the seat's U2)");
                }
                if (!section.isDouble(key) && !section.isInt(key)) {
                    throw new IllegalArgumentException("accessory '" + id + "' modifier '" + key
                            + "' is not a number: " + section.get(key));
                }
                double amount = section.getDouble(key);
                String refusal = AccessoryNegatives.refusal(stat, amount, maxManaBase);
                if (refusal != null) {
                    throw new IllegalArgumentException("accessory '" + id + "': " + refusal);
                }
                modifiers.put(stat, amount);
            }
        }

        if (s.isString("flavor")) {
            log.warning("Accessory '" + id + "' has a scalar 'flavor:'; it must be a YAML list "
                    + "(one '- ' item per line). Ignoring it.");
        }

        // D1 (the seat, 2026-11-30): the dev mark, declared in the file. Absent is false; anything but a boolean refuses the
        // file by name, since a mark that silently read as false would put a dev item in front of players.
        if (s.contains("dev_item") && !s.isBoolean("dev_item")) {
            throw new IllegalArgumentException("accessory '" + id + "' has dev_item: " + s.get("dev_item")
                    + "; it must be true or false");
        }

        return new AccessoryDefinition(id, displayName, rarity, s.getString("material"), slot,
                accessoryClass, type, modifiers, s.getStringList("flavor"), parseBehaviour(id, s), parseEnchants(id, s),
                s.getBoolean("dev_item", false));
    }

    /**
     * The optional {@code behaviour:} block (the seat's H1, 2026-11-26): ONE behaviour, its type and parameters. Absent is
     * null. A malformed block refuses the file by name, as a bad modifier does. One type since 2026-12-01: {@code blink}
     * ({@link #parseBlink}). {@code healing_pulse} was deleted when the Healing Tome's Radiant Pulse became an enchant
     * (the seat's T6), and a file still naming it is refused as an unknown type.
     */
    static AccessoryBehaviour parseBehaviour(String id, ConfigurationSection s) {
        ConfigurationSection b = s.getConfigurationSection("behaviour");
        if (b == null) return null;
        String typeToken = b.getString("type");
        String type = typeToken == null ? "" : typeToken.trim().toLowerCase(java.util.Locale.ROOT);
        if (type.equals("blink")) return parseBlink(id, b);
        throw new IllegalArgumentException("accessory '" + id + "' has unknown behaviour type '" + typeToken
                + "'; expected blink");
    }

    /**
     * {@code type: blink} (the Blink Tome, the seat's K1, 2026-11-26). Every number required; the feedback optional.
     *
     * <pre>
     * behaviour:
     *   type: blink
     *   name: "Blink"
     *   trigger_radius: 5
     *   range: 16
     *   clear_radius: 5
     *   invisibility_ticks: 160
     *   cooldown_ticks: 1200
     *   particle: poof              # optional feedback at both ends
     *   particle_count: 12
     *   sound: entity.enderman.teleport
     * </pre>
     */
    static AccessoryBehaviour parseBlink(String id, ConfigurationSection b) {
        String particle = b.getString("particle");
        if (particle != null && !particle.isBlank() && !isParticle(particle)) {
            throw new IllegalArgumentException("accessory '" + id + "' blink has unknown particle '" + particle + "'");
        }
        try {
            return new AccessoryBehaviour.Blink(b.getString("name"), number(id, b, "blink", "trigger_radius"),
                    number(id, b, "blink", "range"), number(id, b, "blink", "clear_radius"),
                    wholeTicks(id, b, "invisibility_ticks"), wholeTicks(id, b, "cooldown_ticks"),
                    particle, b.getInt("particle_count", 0), b.getString("sound"));
        } catch (IllegalArgumentException ex) {
            if (ex.getMessage() != null && ex.getMessage().startsWith("accessory '")) throw ex;
            throw new IllegalArgumentException("accessory '" + id + "': " + ex.getMessage());
        }
    }

    /** A tick count must be a whole number: 160.5 ticks is a typo, not a duration. */
    private static int wholeTicks(String id, ConfigurationSection b, String key) {
        if (!b.isInt(key)) {
            throw new IllegalArgumentException("accessory '" + id + "' blink " + key + " is not a whole number of ticks: "
                    + b.get(key));
        }
        return b.getInt(key);
    }

    private static double number(String id, ConfigurationSection b, String type, String key) {
        if (!b.isDouble(key) && !b.isInt(key)) {
            throw new IllegalArgumentException("accessory '" + id + "' " + type + " " + key + " is not a number: "
                    + b.get(key));
        }
        return b.getDouble(key);
    }

    /** A Bukkit particle by its name, as {@code MobLoader} resolves one. */
    static boolean isParticle(String name) {
        try {
            org.bukkit.Particle.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT));
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static WeaponClass weaponClass(String token) {
        for (WeaponClass c : WeaponClass.values()) {
            if (c.name().equalsIgnoreCase(token.trim())) return c;
        }
        return null;
    }
}
