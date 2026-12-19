package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.anvil.RepairTable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * {@code content/repair.yml}: which items repair which gear in the anvil screen (Ben, 2026-12-19: "Yes, add repair";
 * "The item's own material"). Read ONCE at enable, beside {@code durability.yml}, into core's immutable
 * {@link RepairTable}, which {@code RpgPlugin} hands to the anvil through the {@code AdapterContext}, the way the
 * durability table reaches the mints.
 *
 * <p><b>STRICT.</b> The two keys {@code families} and {@code items} and no other; a family's name ends in {@code _*}, an
 * item row's has no {@code *}; every row lists at least one item, each a lower-case id that {@code isItem} accepts (on a
 * server, a real item of this Minecraft version), none twice in a row; no name twice in the file, in any spelling the
 * YAML parser reads as one key; two families may not overlap. The table's own constructor holds the shape rules; this
 * class holds the file's.
 *
 * <p><b>A REFUSED SERVER FILE FALLS BACK TO THE JAR'S OWN COPY</b>, exactly as {@code DurabilityLoader} does (the seat's
 * amendment 2 to that loader, 2026-12-19, A2): one SEVERE {@code Refusing content/repair.yml} line saying why, then the
 * jar's own resource through the same rules. Only a refused JAR copy throws, a build defect that {@code RepairLoaderTest}
 * reads on every build. The builder's call to follow that ruling here rather than to rule a second policy for a sibling
 * table; stated in the PR.
 */
public final class RepairLoader {

    private final Logger log;
    private final Predicate<String> isItem;

    /**
     * @param isItem is this lower-case id a material of this Minecraft version? {@code RpgPlugin} passes
     *               {@code Material.matchMaterial(id) != null}, {@code SmithingLoader}'s predicate, and the test passes the
     *               same ({@code Material.isItem()} reads a registry and throws without a server, EXECUTED)
     */
    public RepairLoader(Logger log, Predicate<String> isItem) {
        this.log = log;
        this.isItem = isItem;
    }

    /** Thrown inside this class only: one refusal, by its reason. */
    private static final class Refused extends Exception {
        final String why;

        Refused(String why) {
            super(why, null, false, false);
            this.why = why;
        }
    }

    /** The server's {@code file} first; if absent or refused, {@code jarCopy}'s. Throws only when the jar's copy is refused too. */
    public RepairTable load(File file, Supplier<InputStream> jarCopy) {
        String why;
        try {
            if (!file.isFile()) throw new Refused("the file is absent");
            String text;
            try {
                text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new Refused("it cannot be read: " + e.getMessage());
            }
            RepairTable table = parse(text);
            log.info(loadedLine("Loaded repair:", table));
            return table;
        } catch (Refused r) {
            why = r.why;
        }
        log.severe("Refusing content/repair.yml: " + why
                + ". The repair materials built into this jar are used instead, until the file is fixed.");
        try (InputStream in = jarCopy.get()) {
            if (in == null) throw new Refused("the jar holds no copy");
            RepairTable table = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            log.info(loadedLine("Loaded repair from the jar's own copy:", table));
            return table;
        } catch (Refused r) {
            throw refuseJar(r.why);
        } catch (IOException e) {
            throw refuseJar("it cannot be read: " + e.getMessage());
        }
    }

    private static String loadedLine(String head, RepairTable table) {
        return head + " " + table.families().size() + " families, " + table.items().size() + " items, "
                + table.allMaterials().size() + " materials";
    }

    private RepairTable parse(String text) throws Refused {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (InvalidConfigurationException e) {
            throw new Refused("it does not parse: " + e.getMessage());
        }
        // A NAME TWICE, asked of the PARSER ITSELF, as DurabilityLoader does (its amendment 2, A3): Bukkit's load keeps the
        // last of a repeated key without a word, so getKeys cannot see it.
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
        Set<String> top = yaml.getKeys(false);
        for (String key : top) {
            if (!key.equals("families") && !key.equals("items")) {
                throw new Refused("unknown key '" + key + "'; the only keys are 'families' and 'items'");
            }
        }
        if (!yaml.isConfigurationSection("families")) throw new Refused("'families' is missing or is not a list of rows");
        if (!yaml.isConfigurationSection("items")) throw new Refused("'items' is missing or is not a list of rows");

        Map<String, List<String>> families = rows(yaml.getConfigurationSection("families"), true);
        Map<String, List<String>> items = rows(yaml.getConfigurationSection("items"), false);
        try {
            return new RepairTable(families, items);
        } catch (IllegalArgumentException e) {
            throw new Refused(e.getMessage());
        }
    }

    private Map<String, List<String>> rows(ConfigurationSection section, boolean family) throws Refused {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (String name : section.getKeys(false)) {
            String key;
            if (family) {
                if (!name.endsWith("_*")) throw new Refused("the family '" + name + "' must end in '_*' (as in iron_*)");
                key = name.substring(0, name.length() - 1);
            } else {
                if (name.contains("*")) throw new Refused("the item row '" + name + "' names one base item; a family goes under 'families'");
                key = name;
            }
            if (key.contains("*")) throw new Refused("'" + name + "' holds a '*' that is not its last character");
            Object raw = section.get(name);
            if (!(raw instanceof List<?> list)) {
                throw new Refused("'" + name + "' must be a list of items, as [iron_ingot]; got: " + raw);
            }
            List<String> with = new ArrayList<>();
            for (Object o : list) {
                if (!(o instanceof String item)) throw new Refused("'" + name + "' lists '" + o + "', which is not an item id");
                if (!isItem.test(item)) throw new Refused("'" + name + "' lists '" + item + "', which is not an item");
                with.add(item);
            }
            out.put(key, with);
        }
        return out;
    }

    private IllegalStateException refuseJar(String why) {
        String message = "Refusing the jar's own content/repair.yml: " + why
                + ". The anvil's repair materials come from it and there is no other, so the plugin does not enable.";
        log.severe(message);
        return new IllegalStateException(message);
    }
}
