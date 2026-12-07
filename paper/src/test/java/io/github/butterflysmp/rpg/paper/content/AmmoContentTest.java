package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S2 ON THE SHIPPED CONTENT (the seat's brief, 2026-12-06): the eight entries Ben named, exactly, with his numbers; the
 * Loaded line that counts them; and the loader's refusals, each CAUSED with a file that is valid but for one thing.
 */
class AmmoContentTest {

    private static final File SHIPPED = new File("src/main/resources/content/ammo");

    private static final List<String> DYES = List.of("white_dye", "orange_dye", "magenta_dye", "light_blue_dye",
            "yellow_dye", "lime_dye", "pink_dye", "gray_dye", "light_gray_dye", "cyan_dye", "purple_dye", "blue_dye",
            "brown_dye", "green_dye", "red_dye", "black_dye");

    /** The items the shipped files name, and two more for the refusals; a fake, since Material needs a server. */
    private static final Predicate<String> ITEMS = name -> {
        List<String> known = new ArrayList<>(List.of("gold_nugget", "copper_nugget", "iron_nugget", "egg", "snowball",
                "amethyst_shard", "flint", "stick"));
        known.addAll(DYES);
        return known.stream().map(s -> s.toUpperCase(java.util.Locale.ROOT)).toList().contains(name);
    };

    private static List<String> lines = new ArrayList<>();

    private static Logger logger() {
        lines = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private record Row(String id, double damage, double power, double crit, AmmoEffect effect, boolean offHandOnly) {}

    @Test
    void theShippedEntriesAreBensEightExactly() {
        AmmoRegistry registry = new AmmoLoader(logger(), ITEMS).loadAll(SHIPPED);
        assertEquals(List.of("INFO Loaded 8 ammo type(s) covering 23 item(s)"), lines, "seven single items and 16 dyes");
        // Ben, 2026-12-06, verbatim figures: "1. Gold Nugget: +75% Power; +12 Damage" ... "8. Flint: +200% Power; +4 Damage".
        List<Row> expected = List.of(
                new Row("amethyst_shard", 9, 1.25, 0.10, null, false),
                new Row("copper_nugget", 6, 1.00, 0, null, false),
                new Row("dye", 0, 1.00, 0, AmmoEffect.DYE_SHEEP, true),
                new Row("egg", 3, 1.50, 0, AmmoEffect.HATCH_CHICKEN, false),
                new Row("flint", 4, 2.00, 0, null, false),
                new Row("gold_nugget", 12, 0.75, 0, null, false),
                new Row("iron_nugget", 8, 1.00, 0, null, false),
                new Row("snowball", 4, 1.50, 0, null, false));
        List<Row> read = registry.all().stream().map(a -> new Row(a.id(), a.damage(), a.power(), a.critChance(),
                a.effect().orElse(null), a.offHandOnly())).toList();
        assertEquals(expected, read);
        for (AmmoDefinition a : registry.all()) assertEquals(Rarity.COMMON, a.rarity(), a.id() + ": \"Everything is common for now\"");
        assertEquals(DYES, registry.forMaterial("red_dye").orElseThrow().materials());
        for (String single : List.of("gold_nugget", "copper_nugget", "iron_nugget", "egg", "snowball", "amethyst_shard", "flint")) {
            assertEquals(List.of(single), registry.forMaterial(single).orElseThrow().materials(), single);
        }
    }

    // ------------------------------------------------------------------ the refusals, each caused

    private static String refusal(String yaml) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.loadFromString(yaml);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return assertThrows(IllegalArgumentException.class, () -> AmmoLoader.parse("x", y, ITEMS)).getMessage();
    }

    private static final String GOOD = "material: flint\nrarity: common\ndamage: 4\npower: 2.0\n";

    @Test
    void theControlParses() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(GOOD);
        AmmoDefinition a = AmmoLoader.parse("x", y, ITEMS);
        assertEquals(Optional.empty(), a.effect());
        assertEquals(0.0, a.critChance());
    }

    @Test
    void eachMalformedFileIsRefusedByName() {
        assertTrue(refusal(GOOD + "speed: 3\n").contains("unknown key 'speed'"));
        assertTrue(refusal(GOOD.replace("material: flint", "material: obsidian_shard")).contains("material 'obsidian_shard' names no item"));
        assertTrue(refusal(GOOD + "materials: [stick]\n").contains("declare exactly one of 'material'"));
        assertTrue(refusal(GOOD.replace("rarity: common", "rarity: shiny")).contains("rarity 'shiny' is not a rarity"));
        assertTrue(refusal(GOOD.replace("damage: 4", "damage: lots")).contains("'damage' must be a number"));
        assertTrue(refusal(GOOD.replace("power: 2.0\n", "")).contains("'power' must be a number"));
        assertTrue(refusal(GOOD + "effect: explode\n").contains("effect 'explode' is not one of"));
        assertTrue(refusal(GOOD + "off_hand_only: maybe\n").contains("off_hand_only must be true or false"));
        assertTrue(refusal(GOOD.replace("power: 2.0", "power: 0")).contains("power must be > 0"), "the record's rule, reached");
    }

    /** A file claiming a material an earlier file claims is skipped by name; the rest load, and the count says so. */
    @Test
    void aSecondClaimOnOneMaterialIsSkippedByName(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("a_flint.yml"), GOOD, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("b_flint_again.yml"), GOOD, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("c_stick.yml"), GOOD.replace("flint", "stick"), StandardCharsets.UTF_8);
        AmmoRegistry registry = new AmmoLoader(logger(), ITEMS).loadAll(dir.toFile());
        assertEquals(2, registry.size());
        assertEquals(List.of(
                "WARNING Skipping ammo 'b_flint_again.yml': ammo material 'flint' is claimed by both 'a_flint' and 'b_flint_again'",
                "INFO Loaded 2 ammo type(s) covering 2 item(s); 1 skipped"), lines);
    }

    /** Discovery fails loudly when it finds nothing (verification.md). */
    @Test
    void anEmptyFolderSaysSo(@TempDir Path dir) {
        AmmoRegistry registry = new AmmoLoader(logger(), ITEMS).loadAll(dir.toFile());
        assertEquals(0, registry.size());
        assertTrue(lines.size() == 1 && lines.get(0).startsWith("WARNING No ammunition found under"), lines.toString());
    }

    /** The key list the loader accepts is the schema in its javadoc, no more. */
    @Test
    void theKeysAreTheSchema() {
        assertEquals(Set.of("material", "materials", "rarity", "damage", "power", "crit_chance", "effect", "off_hand_only",
                "effect_text"), AmmoLoader.KEYS);
    }
}
