package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.Rarity;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * F11 (2026-12-18): WHICH LOOT SOURCES NAME AN ITEM, read two ways from the SHIPPED {@code content/loot/}: the cascade as
 * {@link LootLoader} loads it on a DEV server (so the dev sources are counted too), and every non-comment line of every
 * loot file that names it. The restated "joins exactly the dragon's source" pins use both.
 */
final class ShippedLootPools {

    private ShippedLootPools() {}

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    /** Each weapon and accessory id and its file's {@code rarity:} (absent: common), as LootLoaderTest's dev row reads it. */
    private static Map<String, Rarity> rarities() {
        Map<String, Rarity> real = new HashMap<>();
        for (String kind : List.of("weapons", "accessories")) {
            try (Stream<Path> files = Files.list(CONTENT.resolve(kind))) {
                for (Path f : files.toList()) {
                    String id = f.getFileName().toString().replace(".yml", "");
                    String r = Files.readAllLines(f).stream().filter(l -> l.startsWith("rarity:")).findFirst()
                            .map(l -> l.substring("rarity:".length()).replaceAll("#.*", "").trim()).orElse("common");
                    real.put(id, Rarity.fromName(r));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return real;
    }

    /** The shipped cascade files as {@link LootLoader} loads them, on a dev server or not, logging to {@code log}. */
    static Map<String, LootContent> load(boolean dev, Logger log) {
        Map<String, Rarity> real = rarities();
        Map<String, LootContent> loot = new LootLoader(log, id -> Optional.ofNullable(real.get(id)), dev)
                .loadAll(CONTENT.resolve("loot").toFile());
        if (!loot.containsKey("cascade")) throw new AssertionError("the shipped cascade did not load: the walk is blind");
        return loot;
    }

    /** Every loaded source (dev ones included) whose pools name {@code item}, in file and source order. */
    static List<String> sourcesNaming(String item) {
        Logger quiet = Logger.getAnonymousLogger();
        quiet.setUseParentHandlers(false);
        Map<String, LootContent> loot = load(true, quiet);
        List<String> out = new ArrayList<>();
        for (LootContent c : loot.values()) {
            c.sources().forEach((id, s) -> {
                if (s.pools().values().stream().anyMatch(p -> p.contains(item))) out.add(id);
            });
        }
        return out;
    }

    /** Every non-comment line, in every {@code .yml} under {@code content/<dir>/}, that contains {@code item}. */
    static List<String> nonCommentLinesNaming(String dir, String item) {
        List<String> out = new ArrayList<>();
        Path root = CONTENT.resolve(dir);
        if (!Files.isDirectory(root)) throw new AssertionError("no " + root + ": the walk is blind");
        int read = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                read++;
                for (String l : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    if (!l.trim().startsWith("#") && l.replaceAll("#.*", "").contains(item)) out.add(l.trim());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (read == 0) throw new AssertionError("the walk read no file under " + root);
        return out;
    }
}
