package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * {@code content/durability.yml}: every durable item's maximum durability, by its rarity (Ben, 2026-12-19: "We need to do
 * a Durability Balance across all items", and his six numbers). Read ONCE at enable, beside {@code world_damage.yml}, into
 * core's immutable {@link DurabilityTable}, which {@code RpgPlugin} hands to the mints through the {@code AdapterContext}.
 *
 * <p><b>STRICT, AND A REFUSAL IS FATAL.</b> Every rarity exactly once, each a whole number of at least
 * {@link DurabilityTable#MIN_MAXIMUM}, no other key, and the file present. Anything else throws
 * {@link IllegalStateException} naming why, after a SEVERE {@code Refusing content/durability.yml} line, and the plugin
 * does not enable. There is no fallback maximum: a mint with no table would have to invent one, and none was ruled
 * (the builder's call, 2026-12-19, open for the seat).
 */
public final class DurabilityLoader {

    private final Logger log;

    public DurabilityLoader(Logger log) {
        this.log = log;
    }

    public DurabilityTable load(File file) {
        if (!file.isFile()) throw refuse("the file is absent");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
            // A KEY NAMED TWICE, read off the text: EXECUTED (DurabilityLoaderTest.aRarityTwiceIsRefused), Bukkit's YAML
            // load accepts a repeated top-level key without a word and keeps the last, so getKeys cannot see it.
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (String line : java.nio.file.Files.readAllLines(file.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                if (line.isEmpty() || Character.isWhitespace(line.charAt(0)) || line.startsWith("#")) continue;
                int colon = line.indexOf(':');
                if (colon <= 0) continue;
                String key = line.substring(0, colon).trim();
                if (!seen.add(key)) throw refuse("'" + key + "' is named twice");
            }
        } catch (IOException | InvalidConfigurationException e) {
            throw refuse("it does not parse: " + e.getMessage());
        }
        Map<Rarity, Integer> byRarity = new EnumMap<>(Rarity.class);
        for (String key : yaml.getKeys(false)) {
            Rarity rarity = Rarity.fromName(key);
            if (rarity == null || !key.equals(rarity.name().toLowerCase(Locale.ROOT))) {
                throw refuse("unknown key '" + key + "'; the only keys are the six rarities, in lower case");
            }
            if (byRarity.containsKey(rarity)) throw refuse("'" + key + "' is named twice");
            Object raw = yaml.get(key);
            if (!(raw instanceof Integer max)) {
                throw refuse("'" + key + "' is '" + raw + "'; it must be a whole number of at least "
                        + DurabilityTable.MIN_MAXIMUM);
            }
            byRarity.put(rarity, max);
        }
        DurabilityTable table;
        try {
            table = new DurabilityTable(byRarity);
        } catch (IllegalArgumentException e) {
            throw refuse(e.getMessage());
        }
        StringBuilder line = new StringBuilder("Loaded durability:");
        for (Rarity r : Rarity.values()) {
            line.append(' ').append(r.name().toLowerCase(Locale.ROOT)).append(' ').append(table.maximumOf(r));
        }
        log.info(line.toString());
        return table;
    }

    private IllegalStateException refuse(String why) {
        String message = "Refusing content/durability.yml: " + why
                + ". Every durable item's maximum comes from it, so the plugin does not enable.";
        log.severe(message);
        return new IllegalStateException(message);
    }
}
