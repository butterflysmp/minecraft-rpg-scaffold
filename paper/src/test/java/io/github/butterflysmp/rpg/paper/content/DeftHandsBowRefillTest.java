package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DEFT HANDS ON A BOW IS AUTHORED, NOT DERIVED (u8/e-bow-refill, B4; Ben, 2026-12-23: "Deft Hands on a bow: +1/2/3 arrows a
 * second."): {@code bow_refill_by_level}, beside the percent list a crossbow reads. Through the real loader: the shipped file
 * carries both lists, and a file with a missing, short or impossible one is refused, by the enchant's id and the key.
 */
public class DeftHandsBowRefillTest {

    /** The shipped Deft Hands, for the rows that need the real one. */
    public static EnchantDefinition shipped() {
        return ManaNecklaceContentTest.shippedEnchants().find("deft_hands").orElseThrow();
    }

    @Test
    void theShippedFileCarriesBensThreeAndTheCrossbowsThree() {
        assertEquals(EnchantEffect.RELOAD_TIME, shipped().effect());
        assertEquals(List.of(1, 2, 3), shipped().bowRefillByLevel(), "a bow: arrows a second");
        assertEquals(List.of(10, 20, 30), shipped().valueByLevel(), "a crossbow: percent of the reload, unchanged");
        for (EnchantDefinition e : ManaNecklaceContentTest.shippedEnchants().all()) {
            if (!e.id().equals("deft_hands")) assertEquals(List.of(), e.bowRefillByLevel(), e.id());
        }
    }

    private static String load(Path dir, String effect, String refillLine) throws IOException {
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { warnings.add(record.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        Files.writeString(dir.resolve("quick_hands.yml"), "display_name: \"Quick Hands\"\nmax_level: 3\neffect: " + effect
                + "\nclass: ranger\nvalue_by_level: [10, 20, 30]\n" + refillLine);
        warnings.clear();
        boolean loaded = new EnchantLoader(log).loadAll(dir.toFile()).find("quick_hands").isPresent();
        return loaded ? "loaded" : String.join("\n", warnings);
    }

    @Test
    void aReloadTimeEnchantWithoutAnHonestBowListIsRefusedByFileAndKey(@TempDir Path dir) throws IOException {
        assertEquals("loaded", load(dir, "reload_time", "bow_refill_by_level: [1, 2, 3]\n"), "the control");
        assertEquals("loaded", load(dir, "damage", ""), "the control: another effect needs none");
        for (String line : List.of("", "bow_refill_by_level: [1, 2]\n", "bow_refill_by_level: [0, 1, 2]\n",
                "bow_refill_by_level: [1, 2, 19]\n", "bow_refill_by_level: [1, 2.5, 3]\n", "bow_refill_by_level: 2\n",
                "bow_refill_by_level: [1, two, 3]\n")) {
            String said = load(dir, "reload_time", line);
            assertTrue(said.contains("quick_hands") && said.contains("bow_refill_by_level:"), "[" + line.trim() + "] said: " + said);
        }
        String said = load(dir, "damage", "bow_refill_by_level: [1, 2, 3]\n");
        assertTrue(said.contains("bow_refill_by_level:"), "on another effect it would do nothing: " + said);
    }
}
