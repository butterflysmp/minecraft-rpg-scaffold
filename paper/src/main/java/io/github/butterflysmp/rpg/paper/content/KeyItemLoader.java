package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Loads {@code content/keys/<id>.yml}: the KEY ITEMS (the seat's Eye brief, E1, 2026-12-21). The id is the filename. The
 * shipped file's header says the shape.
 *
 * <p>A bad file is SKIPPED BY NAME with a WARN line, and the rest load, as every loader here does: a key it does not read
 * (a {@code flavor:} above all: flair lines are Ben's alone, and a key item has none), an unknown rarity, a material that
 * names no item, an id a gear item already holds. One {@code Loaded} line names the ids. A fight no fight file loaded is
 * NOT a refusal: the key loads with one WARNING (the seat's amendment 2, P1-1, 2026-12-21), so drops.yml, which names it,
 * still loads.
 *
 * <p>LOADED AFTER THE FIGHTS (to know what to warn about) AND EVERY GEAR KIND, because it asks both (RpgPlugin), and
 * BEFORE the world drops, whose rules may name a key item.
 */
public final class KeyItemLoader {

    /** Every key a key item file may author; any other is refused by name, never ignored. */
    static final Set<String> KEYS = Set.of("name", "rarity", "material", "opens_fight");

    private final Logger log;
    private final Predicate<String> itemMaterial;
    private final Predicate<String> fightLoaded;
    private final Predicate<String> gearIdTaken;

    /**
     * @param itemMaterial does this upper-case name resolve to an ITEM material (resolving one needs a server)
     * @param fightLoaded  is this a loaded fight's id
     * @param gearIdTaken  does a weapon, shield, armour piece, tool or accessory already hold this id
     */
    public KeyItemLoader(Logger log, Predicate<String> itemMaterial, Predicate<String> fightLoaded,
                         Predicate<String> gearIdTaken) {
        this.log = log;
        this.itemMaterial = itemMaterial;
        this.fightLoaded = fightLoaded;
        this.gearIdTaken = gearIdTaken;
    }

    public KeyItemRegistry loadAll(File dir) {
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null || files.length == 0) {
            log.warning("No key item found under " + dir + "; the Eye of Enderman does not exist on this server.");
            return KeyItemRegistry.empty();
        }
        Arrays.sort(files);   // deterministic load order across filesystems
        List<KeyItemDefinition> loaded = new ArrayList<>();
        for (File f : files) {
            String id = f.getName().substring(0, f.getName().length() - ".yml".length());
            try {
                loaded.add(parse(id, YamlConfiguration.loadConfiguration(f)));
            } catch (RuntimeException ex) {
                log.warning("Skipping key item '" + f.getName() + "': " + ex.getMessage());
            }
        }
        KeyItemRegistry registry = KeyItemRegistry.of(loaded);
        log.info("Loaded " + registry.size() + " key item(s) " + loaded.stream().map(KeyItemDefinition::id).toList());
        return registry;
    }

    KeyItemDefinition parse(String id, ConfigurationSection s) {
        for (String key : s.getKeys(false)) {
            if (!KEYS.contains(key)) {
                throw new IllegalArgumentException("unknown key '" + key + "'; a key item file may author "
                        + KEYS.stream().sorted().toList());
            }
        }
        if (gearIdTaken.test(id)) throw new IllegalArgumentException("the id '" + id + "' is already a gear item's");
        String rarityName = s.getString("rarity");
        Rarity rarity = Rarity.fromName(rarityName);
        if (rarityName != null && rarity == null) {
            throw new IllegalArgumentException("rarity '" + rarityName + "' is not a rarity");
        }
        String material = s.getString("material");
        if (material != null) {
            material = material.trim().toLowerCase(Locale.ROOT).replaceFirst("^minecraft:", "");
            if (!itemMaterial.test(material.toUpperCase(Locale.ROOT))) {
                throw new IllegalArgumentException("material '" + s.getString("material") + "' names no item");
            }
        }
        // The record refuses a missing name, rarity, material or fight, naming the key.
        KeyItemDefinition def = new KeyItemDefinition(id, s.getString("name"), rarity, material, s.getString("opens_fight"));
        // A FIGHT NOT LOADED IS A WARNING, NEVER A REFUSAL (the seat's amendment 2, P1-1, 2026-12-21): drops.yml names the
        // key, and WorldDropLoader refuses a file whole for an item that does not ship, so refusing the key here would take
        // every world-drop rule with it. The key loads, and says so once.
        if (!fightLoaded.test(def.opensFight())) {
            log.warning("Key item '" + id + ".yml' opens fight '" + def.opensFight() + "', which is not loaded: the item"
                    + " still loads and drops, and its prompt answers \"No Dragon Fight is loaded.\"");
        }
        return def;
    }
}
