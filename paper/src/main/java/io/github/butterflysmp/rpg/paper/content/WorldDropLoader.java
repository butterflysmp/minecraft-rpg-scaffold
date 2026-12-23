package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.loot.WorldDropKind;
import io.github.butterflysmp.rpg.core.loot.WorldDropRule;
import io.github.butterflysmp.rpg.core.loot.WorldDrops;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * THE WORLD DROPS' CONTENT (the seat's loot brief, W1, 2026-12-15): every {@code *.yml} in {@code content/loot/world/},
 * each a {@code rules:} list (the shipped file's header says the shape). It lives one folder below the cascade's files
 * so {@link LootLoader}, which reads {@code content/loot/*.yml} only, never sees it, and the cascade is not changed.
 *
 * <p><b>A FILE IS REFUSED WHOLE, BY NAME AND REASON,</b> for: an item id that does not ship; a dev item (checked first,
 * so it is named as one on every kind of server); a chance not above 0 or above 1; a mob type or a chest table key the
 * server does not know; a source kind it does not know; and <b>a key it does not read</b>, at the top or in a rule
 * (#556's Q6: the cascade's loader ignores unknown keys silently; this one must not).
 */
public final class WorldDropLoader {

    /** The keys a file may hold. */
    static final Set<String> FILE_KEYS = Set.of("rules");
    /** The keys a rule may hold. */
    static final Set<String> RULE_KEYS = Set.of("source", "applies_to", "item", "chance", "ruled");

    private final Logger log;
    private final Predicate<String> itemShips;
    private final Predicate<String> devItem;
    private final Predicate<String> mobTypeKnown;
    private final Predicate<String> chestTableKnown;

    /**
     * @param itemShips       an id names a loaded weapon, shield, armour piece, tool or accessory, or (E3, the seat's Eye
     *                        brief, 2026-12-21) a loaded KEY ITEM, the Eye of Enderman; a key item rolls nothing
     *                        gear-only ({@code WorldDropMint.mintKeyFor})
     * @param devItem         an id is a dev item slated for deletion ({@code AccessoryLoader.devItems})
     * @param mobTypeKnown    a name is a vanilla mob type the server knows (a living type, not a player)
     * @param chestTableKnown a key names a loot table {@code minecraft:chests/<key>} the server knows
     */
    public WorldDropLoader(Logger log, Predicate<String> itemShips, Predicate<String> devItem,
                           Predicate<String> mobTypeKnown, Predicate<String> chestTableKnown) {
        this.log = log;
        this.itemShips = itemShips;
        this.devItem = devItem;
        this.mobTypeKnown = mobTypeKnown;
        this.chestTableKnown = chestTableKnown;
    }

    /** Every file's rules, in file order. A refused file contributes none. A folder with no file says so. */
    public List<WorldDropRule> loadAll(File dir) {
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null || files.length == 0) {
            log.warning("No world drop file under " + dir.getPath() + ": NO world drops are loaded");
            return List.of();
        }
        Arrays.sort(files);
        List<WorldDropRule> all = new ArrayList<>();
        for (File f : files) {
            String id = f.getName().substring(0, f.getName().length() - ".yml".length());
            try {
                List<WorldDropRule> rules = parse(YamlConfiguration.loadConfiguration(f));
                all.addAll(rules);
                log.info(loadedLine(id, rules));
            } catch (RuntimeException ex) {
                log.warning("Refusing world drops '" + id + "' in " + f.getName() + ": " + ex.getMessage());
            }
        }
        return List.copyOf(all);
    }

    static String loadedLine(String id, List<WorldDropRule> rules) {
        List<String> sources = WorldDrops.sources(rules);
        return "Loaded world drops '" + id + "': " + rules.size() + " rules for " + sources.size() + " sources " + sources;
    }

    List<WorldDropRule> parse(ConfigurationSection root) {
        for (String key : root.getKeys(false)) {
            if (!FILE_KEYS.contains(key)) {
                throw new IllegalArgumentException("unknown key '" + key + "', expected only " + FILE_KEYS);
            }
        }
        if (!root.isList("rules")) throw new IllegalArgumentException("needs 'rules:', a list");
        List<Map<?, ?>> raw = root.getMapList("rules");
        List<WorldDropRule> out = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) out.add(rule(i + 1, raw.get(i)));
        return List.copyOf(out);
    }

    private WorldDropRule rule(int n, Map<?, ?> m) {
        String where = "rule " + n;
        for (Object key : m.keySet()) {
            if (!RULE_KEYS.contains(String.valueOf(key))) {
                throw new IllegalArgumentException(where + " has an unknown key '" + key + "', expected only "
                        + RULE_KEYS.stream().sorted().toList());
            }
        }
        Object src = m.get("source");
        WorldDropKind kind = src == null ? null : WorldDropKind.fromName(src.toString());
        if (kind == null) {
            throw new IllegalArgumentException(where + " has an unknown source '" + src + "', expected one of "
                    + Arrays.stream(WorldDropKind.values()).map(WorldDropKind::key).toList());
        }
        Object itemRaw = m.get("item");
        if (itemRaw == null) throw new IllegalArgumentException(where + " needs an 'item:'");
        String item = itemRaw.toString();
        where = where + " (" + item + ")";
        if (devItem.test(item)) {
            throw new IllegalArgumentException(where + " names '" + item + "', a dev item slated for deletion: no loot"
                    + " may name one (the seat's D3, 2026-11-30)");
        }
        if (!itemShips.test(item)) throw new IllegalArgumentException(where + " names an unknown item '" + item + "'");
        Object c = m.get("chance");
        if (!(c instanceof Number num)) throw new IllegalArgumentException(where + " needs a number 'chance:'");
        Object ruled = m.get("ruled");
        if (ruled == null || ruled.toString().isBlank()) {
            throw new IllegalArgumentException(where + " needs 'ruled:', who ruled it, dated, in their words");
        }
        List<String> on = on(where, kind, m.get("applies_to"));
        try {
            return new WorldDropRule(kind, on, item, num.doubleValue());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(where + ": " + ex.getMessage());
        }
    }

    private List<String> on(String where, WorldDropKind kind, Object raw) {
        if (raw == null) return List.of();   // a barter's; WorldDropRule refuses it for the other kinds
        if (!(raw instanceof List<?> list)) throw new IllegalArgumentException(where + " 'applies_to:' must be a list");
        List<String> out = new ArrayList<>();
        for (Object o : list) {
            String key = String.valueOf(o);
            if (kind == WorldDropKind.MOB_DEATH && !mobTypeKnown.test(key)) {
                throw new IllegalArgumentException(where + " names a mob type the server does not know: '" + key + "'");
            }
            if (kind == WorldDropKind.CHEST && !chestTableKnown.test(key)) {
                throw new IllegalArgumentException(where + " names a chest table the server does not know: "
                        + "'minecraft:chests/" + key + "'");
            }
            out.add(key);
        }
        return out;
    }
}
