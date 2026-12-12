package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M1 and M3 (the seat, 2026-12-07; Ben: Extended Mag, crossbow-only, "25/50/75%"): the shipped enchant, its gate, its line,
 * and the set of weapons it rolls on, pinned both ways against the set that authors a magazine.
 */
class ExtendedMagContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    @TempDir
    Path dir;

    private static Logger into(List<String> lines) {
        Logger log = Logger.getLogger("ExtendedMagContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(into(new ArrayList<>())).loadAll(CONTENT.resolve("weapons").toFile());
    }

    private static EnchantRegistry enchants(File enchantDir, List<String> warnings) {
        return EnchantLoader.withWeapons(into(warnings), ELEMENTS::contains, weapons()::find, false).loadAll(enchantDir);
    }

    private static EnchantDefinition shipped() {
        return enchants(CONTENT.resolve("enchants").toFile(), new ArrayList<>()).find("extended_mag").orElseThrow();
    }

    /** M1: "Extended Mag", max 3, class ranger, requires quiver, [25, 50, 75], the new magazine_size effect. */
    @Test
    void itIsARangerEnchantOfTwentyFiveFiftySeventyFive() {
        EnchantDefinition em = shipped();
        assertEquals("Extended Mag", em.displayName());
        assertEquals(EnchantEffect.MAGAZINE_SIZE, em.effect());
        assertEquals(GearClass.RANGER, em.gearClass());
        assertEquals(EnchantRoll.Requires.QUIVER, em.requires());
        assertEquals(3, em.maxLevel());
        assertEquals(List.of(25.0, 50.0, 75.0), em.valueByLevel().stream().map(n -> n.doubleValue()).toList());
    }

    /** M1: the line, "+25% Magazine Size" (wording SEAT PLACEHOLDER 2026-12-07). */
    @Test
    void theLineIsPlusTwentyFivePercentMagazineSize() {
        EnchantDefinition em = shipped();
        assertEquals("+25% Magazine Size", EnchantEffectLine.bare(em, 1, GearClass.RANGER));
        assertEquals("+50% Magazine Size", EnchantEffectLine.bare(em, 2, GearClass.RANGER));
        assertEquals("+75% Magazine Size", EnchantEffectLine.bare(em, 3, GearClass.RANGER));
        assertTrue(EnchantEffectLine.bare(em, 1, GearClass.MELEE).startsWith("inert"), "the control: off a ranger weapon");
    }

    /**
     * M3, the seat's pin, BOTH WAYS: every weapon whose pool (any of its four slots) holds extended_mag is a ranger_type
     * crossbow with a quiver_size, and every such crossbow's pool holds it. Named: never the Revenant Repeater, the
     * Slingshot or a bow.
     */
    @Test
    void itRollsOnExactlyTheCrossbowsThatAuthorAMagazine() {
        var roster = EnchantRollItems.roster(enchants(CONTENT.resolve("enchants").toFile(), new ArrayList<>()).all());
        TreeSet<String> rolls = new TreeSet<>();
        TreeSet<String> magazines = new TreeSet<>();
        for (WeaponDefinition w : weapons().all()) {
            boolean in = false;
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                in |= EnchantRoll.poolForSlot(slot, w.id(), w.gearElement(), ShippedDurability.has(w),
                        GearClass.of(w.weaponClass()), roster).stream().anyMatch(r -> r.enchantId().equals("extended_mag"));
            }
            if (in) rolls.add(w.id());
            if (w.ranger().map(r -> r.type() == RangerType.CROSSBOW).orElse(false) && w.quiverSize() > 0) magazines.add(w.id());
        }
        assertEquals(magazines, rolls);
        assertEquals(new TreeSet<>(List.of("boltor", "breacher", "crossbow", "dragons_breath", "gilded_crossbow", "locust")), rolls,
                "the six shipped crossbows with a magazine (RESTATED 2026-12-12, B7: five -> six, + gilded_crossbow)");
        for (String never : List.of("revenant_repeater", "slingshot", "bow", "short_bow", "withered_shortbow", "dragons_plume")) {
            assertFalse(rolls.contains(never), never);
        }
    }

    /** M1: magazine_size is RANGER_ONLY; universal is refused, and the shipped file is the control. */
    @Test
    void universalIsRefused() throws IOException {
        Files.writeString(dir.resolve("any_mag.yml"), "display_name: \"Any Mag\"\nmax_level: 3\neffect: magazine_size\n"
                + "class: universal\nvalue_by_level: [25, 50, 75]\n", StandardCharsets.UTF_8);
        Files.copy(CONTENT.resolve("enchants").resolve("extended_mag.yml"), dir.resolve("extended_mag.yml"));
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(dir.toFile(), warnings);
        assertTrue(r.find("any_mag").isEmpty(), "refused");
        assertTrue(r.find("extended_mag").isPresent(), "the control: the shipped shape loads " + warnings);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("any_mag") && w.contains("must be class: ranger")),
                warnings.toString());
    }
}
