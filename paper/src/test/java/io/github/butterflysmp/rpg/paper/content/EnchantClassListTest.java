package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.GearClass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
 * {@code class:} AS A LIST (the seat's brief of 2026-12-20, L1, for Looting): the smallest extension, the way
 * {@code weapon:} takes one id or a list. Each rule is fed its bad input and the refusal is read BY ITS TEXT; a good file
 * beside each is the control that the loader ran.
 */
class EnchantClassListTest {

    private static final String GOOD = "display_name: \"Good\"\nmax_level: 3\neffect: looting\nclass: [melee, ranger]\n"
            + "value_by_level: [1, 2, 3]\n";

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { into.add(record.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    /** Loads GOOD and one file holding {@code body}; returns the registry, the warnings in {@code warnings}. */
    private static EnchantRegistry load(Path dir, String body, List<String> warnings) throws IOException {
        Files.writeString(dir.resolve("good.yml"), GOOD);
        Files.writeString(dir.resolve("bad.yml"), body);
        return new EnchantLoader(capturing(warnings)).loadAll(dir.toFile());
    }

    private static String looting(String classValue) {
        return "display_name: \"Bad\"\nmax_level: 3\neffect: looting\nclass: " + classValue + "\nvalue_by_level: [1, 2, 3]\n";
    }

    private static void refused(Path dir, String body, String needle) throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, body, warnings);
        assertTrue(r.find("good").isPresent(), "CONTROL: the good file loaded beside it");
        assertTrue(r.find("bad").isEmpty(), "refused: " + body);
        assertTrue(warnings.stream().anyMatch(w -> w.contains(needle)), "the refusal names it (" + needle + "): " + warnings);
    }

    @Test
    void aListOfClassesLoadsAsThatList(@TempDir Path dir) throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, looting("[mage, summoner, melee]"), warnings);
        assertEquals(List.of(), warnings);
        EnchantDefinition d = r.find("bad").orElseThrow();
        assertEquals(null, d.gearClass());
        assertEquals(List.of(GearClass.MAGE, GearClass.SUMMONER, GearClass.MELEE), d.gearClasses());
        assertTrue(d.allows(GearClass.MAGE) && d.allows(GearClass.MELEE) && !d.allows(GearClass.RANGER)
                && !d.allows(GearClass.ARMOR), "allows reads the list");
    }

    @Test
    void aListOfOneIsThatOneClass(@TempDir Path dir) throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(dir, looting("[ranger]"), warnings).find("bad").orElseThrow();
        assertEquals(GearClass.RANGER, d.gearClass());
        assertEquals(List.of(), d.gearClasses());
        assertTrue(d.allows(GearClass.RANGER) && !d.allows(GearClass.MELEE));
    }

    @Test
    void aScalarClassIsUnchanged(@TempDir Path dir) throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(dir, looting("mage"), warnings).find("bad").orElseThrow();
        assertEquals(GearClass.MAGE, d.gearClass());
        assertEquals(List.of(), d.gearClasses());
    }

    @Test
    void eachBadListIsRefusedByName(@TempDir Path dir) throws IOException {
        refused(dir, looting("[]"), "class: [] with no class in it");
        refused(dir, looting("[melee, universal]"), "universal inside a class list");
        refused(dir, looting("[melee, warrior]"), "warrior");
        refused(dir, looting("[melee, melee]"), "names a class twice");
        refused(dir, looting("[melee, armor]"), "must name weapon classes");
        refused(dir, looting("universal"), "must name weapon classes");
        // Only Looting may name several classes: every other effect gates its value on one class.
        refused(dir, "display_name: \"Bad\"\nmax_level: 3\neffect: damage\nclass: [melee, ranger]\nvalue_by_level: [5, 10, 15]\n",
                // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y1): + SCORCH_BOOST, in the EnumSet's declaration order; it read "[LOOTING]".
                "and a class list; only [SCORCH_BOOST, LOOTING] may name several classes");
    }

    /**
     * {@code rollable: false} BESIDE A CLASS LIST IS ALLOWED, ON PURPOSE (2026-12-20, when the armour line's {@code rollable}
     * met this one). The record refuses {@code rollable: false} beside the keys that only place an enchant in a pool
     * ({@code weapon:}, {@code element:}, {@code armor_slot:}, {@code guaranteed:}). {@code class:} is not one of them: a
     * scalar class sits beside {@code rollable: false} in shipped Chronos, and a class list also says which weapons carry
     * the effect ({@code allows}). So it loads, keeps its list, and the roster holds it in NO pool.
     */
    @Test
    void notRollableBesideAClassListLoadsAndRollsNowhere(@TempDir Path dir) throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(dir, looting("[melee, ranger]") + "rollable: false\n", warnings);
        assertEquals(List.of(), warnings);
        EnchantDefinition d = r.find("bad").orElseThrow();
        assertTrue(!d.rollable() && d.allows(GearClass.RANGER) && !d.allows(GearClass.MAGE));
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(r.all());
        assertEquals(0, roster.stream().filter(x -> x.enchantId().equals("bad")).count(), "in no pool");
        assertEquals(2, roster.stream().filter(x -> x.enchantId().equals("good")).count(), "CONTROL: the rollable list, once per class");
    }

    @Test
    void aLootingCurvePastVanillasMaximumIsRefused(@TempDir Path dir) throws IOException {
        refused(dir, "display_name: \"Bad\"\nmax_level: 3\neffect: looting\nclass: [melee, ranger]\nvalue_by_level: [1, 2, 4]\n",
                "4");
    }
}
