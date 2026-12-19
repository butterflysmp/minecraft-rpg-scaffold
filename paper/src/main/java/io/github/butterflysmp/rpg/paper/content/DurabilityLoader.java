package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * {@code content/durability.yml}: every durable item's maximum durability, by its rarity (Ben, 2026-12-19: "We need to do
 * a Durability Balance across all items", and his six numbers). Read ONCE at enable, beside {@code world_damage.yml}, into
 * core's immutable {@link DurabilityTable}, which {@code RpgPlugin} hands to the mints through the {@code AdapterContext}.
 *
 * <p><b>STRICT.</b> Every rarity exactly once, each a whole number of at least {@link DurabilityTable#MIN_MAXIMUM}, no
 * other key, and the file present. A rarity named twice is refused in any spelling the parser reads as the same key
 * ({@code common:} beside {@code "common":}), because the check is the YAML parser's own (see {@link #parse}).
 *
 * <p><b>A REFUSED SERVER FILE FALLS BACK TO THE JAR'S OWN COPY (the seat's amendment 2, 2026-12-19, A2).</b> The server's
 * file is read first. Absent, or refused for any reason above, it is named in ONE SEVERE {@code Refusing
 * content/durability.yml} line that says why and that the numbers built into this jar are used instead, and the jar's own
 * {@code content/durability.yml} (the resource, never the data folder) is read through the SAME strict rules. A typo on a
 * live server so leaves the plugin running with the jar's numbers, rather than off and every item of ours unprotected.
 * <b>There is never "no table":</b> without one every held item would be re-numbered to its material's maximum at the
 * next join, and back again when the file is fixed. Only a refused JAR copy throws {@link IllegalStateException}: that is
 * a build defect, and {@code DurabilityLoaderTest} reads the shipped file through these rules on every build. (Until this
 * amendment any refusal threw here and the plugin did not enable: the builder's call, overturned.)
 */
public final class DurabilityLoader {

    private final Logger log;

    public DurabilityLoader(Logger log) {
        this.log = log;
    }

    /** Thrown inside this class only: one refusal, by its reason. */
    private static final class Refused extends Exception {
        final String why;

        Refused(String why) {
            super(why, null, false, false);
            this.why = why;
        }
    }

    /**
     * The server's {@code file} first; if absent or refused, {@code jarCopy}'s (the jar's own resource, opened here and
     * closed here; a null stream is a jar that holds no copy). Throws only when the jar's copy is refused too.
     */
    public DurabilityTable load(File file, Supplier<InputStream> jarCopy) {
        String why;
        try {
            if (!file.isFile()) throw new Refused("the file is absent");
            String text;
            try {
                text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new Refused("it cannot be read: " + e.getMessage());
            }
            DurabilityTable table = parse(text);
            log.info(loadedLine("Loaded durability:", table));
            return table;
        } catch (Refused r) {
            why = r.why;
        }
        log.severe("Refusing content/durability.yml: " + why
                + ". The numbers built into this jar are used instead, until the file is fixed.");
        try (InputStream in = jarCopy.get()) {
            if (in == null) throw new Refused("the jar holds no copy");
            DurabilityTable table = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            log.info(loadedLine("Loaded durability from the jar's own copy:", table));
            return table;
        } catch (Refused r) {
            throw refuseJar(r.why);
        } catch (IOException e) {
            throw refuseJar("it cannot be read: " + e.getMessage());
        }
    }

    private static String loadedLine(String head, DurabilityTable table) {
        StringBuilder line = new StringBuilder(head);
        for (Rarity r : Rarity.values()) {
            line.append(' ').append(r.name().toLowerCase(Locale.ROOT)).append(' ').append(table.maximumOf(r));
        }
        return line.toString();
    }

    private DurabilityTable parse(String text) throws Refused {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (InvalidConfigurationException e) {
            throw new Refused("it does not parse: " + e.getMessage());
        }
        // A KEY NAMED TWICE, asked of the PARSER ITSELF (amendment 2, A3). Bukkit's load keeps the last of a repeated key
        // without a word (EXECUTED, DurabilityLoaderTest.aRarityTwiceIsRefused), so getKeys cannot see it. Until A3 this
        // was a scan of the text's lines, which did not see "common": beside common: although the parser reads both as one
        // key. SnakeYAML (the parser under YamlConfiguration, on the server's classpath) constructs the keys itself with
        // duplicates refused, so every spelling it reads as the same key (quoted, plain, escaped, a ? key, a flow map) is
        // one key here too.
        org.yaml.snakeyaml.LoaderOptions options = new org.yaml.snakeyaml.LoaderOptions();
        options.setAllowDuplicateKeys(false);
        try {
            new org.yaml.snakeyaml.Yaml(new org.yaml.snakeyaml.constructor.SafeConstructor(options)).load(text);
        } catch (org.yaml.snakeyaml.constructor.DuplicateKeyException e) {
            String problem = String.valueOf(e.getProblem());
            String prefix = "found duplicate key ";
            String key = problem.startsWith(prefix) ? problem.substring(prefix.length()) : problem;
            throw new Refused("'" + key + "' is named twice");
        } catch (org.yaml.snakeyaml.error.YAMLException e) {
            throw new Refused("it does not parse: " + e.getMessage());
        }
        Map<Rarity, Integer> byRarity = new EnumMap<>(Rarity.class);
        for (String key : yaml.getKeys(false)) {
            Rarity rarity = Rarity.fromName(key);
            if (rarity == null || !key.equals(rarity.name().toLowerCase(Locale.ROOT))) {
                throw new Refused("unknown key '" + key + "'; the only keys are the six rarities, in lower case");
            }
            if (byRarity.containsKey(rarity)) throw new Refused("'" + key + "' is named twice");
            Object raw = yaml.get(key);
            if (!(raw instanceof Integer max)) {
                throw new Refused("'" + key + "' is '" + raw + "'; it must be a whole number of at least "
                        + DurabilityTable.MIN_MAXIMUM);
            }
            byRarity.put(rarity, max);
        }
        try {
            return new DurabilityTable(byRarity);
        } catch (IllegalArgumentException e) {
            throw new Refused(e.getMessage());
        }
    }

    private IllegalStateException refuseJar(String why) {
        String message = "Refusing the jar's own content/durability.yml: " + why
                + ". Every durable item's maximum comes from it and there is no other, so the plugin does not enable.";
        log.severe(message);
        return new IllegalStateException(message);
    }
}
