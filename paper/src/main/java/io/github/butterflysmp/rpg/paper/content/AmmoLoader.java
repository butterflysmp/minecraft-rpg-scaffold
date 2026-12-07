package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Loads {@code content/ammo/<id>.yml}: the Slingshot's ammunition (S2, the seat's brief, 2026-12-06). The id is the
 * filename. Adding an ammunition is a new file and no code.
 *
 * <pre>
 *   material: gold_nugget          one vanilla item; OR
 *   materials: [red_dye, ...]      several sharing one entry (the sixteen dyes)
 *   rarity: common                 the tooltip's "&lt;Rarity&gt; Ammo"
 *   damage: 12                     added to the slingshot's base; 0 is no damage event at all
 *   power: 0.75                    a fraction of the plain Bow's full-force speed (Ben's "+75% Power")
 *   crit_chance: 0.10              optional; added to this shot's crit chance only
 *   effect: hatch_chicken          optional; an AmmoEffect token
 *   off_hand_only: true            optional; never picked from his storage
 *   effect_text: "Can Dye Sheep"   optional; the effect's sentence on the tooltip, in Ben's words (A1, 2026-12-07)
 * </pre>
 *
 * <p>A bad file is SKIPPED BY NAME with a WARN line, and the rest load, as every loader here does: an unknown key, a
 * missing number, an unknown rarity or effect, a material that names no item, a material another file already claims.
 * The rules on the values themselves are {@link AmmoDefinition}'s, their one home. One {@code Loaded} line counts the
 * entries and the items they cover.
 */
public final class AmmoLoader {

    /** Every key an ammunition file may author; any other is refused by name, never ignored. */
    static final Set<String> KEYS = Set.of("material", "materials", "rarity", "damage", "power", "crit_chance", "effect",
            "off_hand_only", "effect_text");

    private final Logger log;
    private final Predicate<String> itemMaterial;

    /**
     * @param itemMaterial does this (upper-case) name resolve to an ITEM material. Passed in as {@link FragmentLoader}'s
     *                     is, because resolving a Material initialises the server's registries.
     */
    public AmmoLoader(Logger log, Predicate<String> itemMaterial) {
        this.log = log;
        this.itemMaterial = itemMaterial;
    }

    public AmmoRegistry loadAll(File ammoDir) {
        File[] files = ammoDir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null || files.length == 0) {
            log.warning("No ammunition found under " + ammoDir + "; a slingshot will find nothing to shoot.");
            return AmmoRegistry.empty();
        }
        Arrays.sort(files); // deterministic load order across filesystems
        List<AmmoDefinition> loaded = new ArrayList<>();
        int skipped = 0;
        for (File f : files) {
            String id = f.getName().substring(0, f.getName().length() - ".yml".length());
            try {
                AmmoDefinition a = parse(id, YamlConfiguration.loadConfiguration(f), itemMaterial);
                List<AmmoDefinition> with = new ArrayList<>(loaded);
                with.add(a);
                AmmoRegistry.of(with);   // refuses a material another file already claims, naming both
                loaded.add(a);
            } catch (RuntimeException ex) {
                skipped++;
                log.warning("Skipping ammo '" + f.getName() + "': " + ex.getMessage());
            }
        }
        AmmoRegistry registry = AmmoRegistry.of(loaded);
        int items = loaded.stream().mapToInt(a -> a.materials().size()).sum();
        log.info("Loaded " + registry.size() + " ammo type(s) covering " + items + " item(s)"
                + (skipped > 0 ? "; " + skipped + " skipped" : ""));
        return registry;
    }

    static AmmoDefinition parse(String id, ConfigurationSection s, Predicate<String> itemMaterial) {
        for (String key : s.getKeys(false)) {
            if (!KEYS.contains(key)) {
                throw new IllegalArgumentException("unknown key '" + key + "'; an ammo file may author " + KEYS.stream().sorted().toList());
            }
        }
        List<String> materials;
        if (s.contains("material") == s.contains("materials")) {
            throw new IllegalArgumentException("declare exactly one of 'material' (one item) or 'materials' (a list)");
        }
        materials = s.contains("material") ? List.of(String.valueOf(s.getString("material"))) : s.getStringList("materials");
        for (String m : materials) {
            String bare = m.trim().toLowerCase(Locale.ROOT).replaceFirst("^minecraft:", "");
            if (!itemMaterial.test(bare.toUpperCase(Locale.ROOT))) {
                throw new IllegalArgumentException("material '" + m + "' names no item");
            }
        }
        Rarity rarity = Rarity.fromName(s.getString("rarity"));
        if (rarity == null) throw new IllegalArgumentException("rarity '" + s.getString("rarity") + "' is not a rarity");
        double damage = number(s, "damage");
        double power = number(s, "power");
        double crit = s.contains("crit_chance") ? number(s, "crit_chance") : 0.0;
        Optional<AmmoEffect> effect = Optional.empty();
        if (s.contains("effect")) {
            AmmoEffect parsed = AmmoEffect.fromName(s.getString("effect"));
            if (parsed == null) {
                throw new IllegalArgumentException("effect '" + s.getString("effect") + "' is not one of "
                        + Arrays.stream(AmmoEffect.values()).map(AmmoEffect::token).toList());
            }
            effect = Optional.of(parsed);
        }
        if (s.contains("off_hand_only") && !s.isBoolean("off_hand_only")) {
            throw new IllegalArgumentException("off_hand_only must be true or false, got: " + s.get("off_hand_only"));
        }
        Optional<String> effectText = Optional.empty();
        if (s.contains("effect_text")) {
            if (!s.isString("effect_text")) {
                throw new IllegalArgumentException("effect_text must be text, got: " + s.get("effect_text"));
            }
            effectText = Optional.of(s.getString("effect_text"));
        }
        return new AmmoDefinition(id, materials, rarity, damage, power, crit, effect, s.getBoolean("off_hand_only", false),
                effectText);
    }

    private static double number(ConfigurationSection s, String key) {
        if (!s.isDouble(key) && !s.isInt(key)) {
            throw new IllegalArgumentException("'" + key + "' must be a number, got: " + s.get(key));
        }
        return s.getDouble(key);
    }
}
