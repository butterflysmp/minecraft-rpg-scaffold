package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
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
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1 and E2 (the seat, 2026-12-07; Ben: Expanded Quiver moves to leggings, +6/12/18): the shipped enchant, its gate, its
 * line, the capacities it buys, and the pools it is in, read off the shipped content.
 */
class ExpandedQuiverLeggingsTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    @TempDir
    Path dir;

    private static Logger into(List<String> lines) {
        Logger log = Logger.getLogger("ExpandedQuiverLeggingsTest-" + System.nanoTime());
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
        return enchants(CONTENT.resolve("enchants").toFile(), new ArrayList<>()).find("expanded_quiver").orElseThrow();
    }

    /** E1: class armor, armor_slot legs, [6, 12, 18], no requires. */
    @Test
    void itIsALeggingsEnchantOfSixTwelveEighteenWithNoRequires() {
        EnchantDefinition eq = shipped();
        assertEquals(EnchantEffect.QUIVER_SIZE, eq.effect());
        assertEquals(GearClass.ARMOR, eq.gearClass());
        // RESTATED 2026-12-20 (update 6; Ben: "remove them from being rolable entirely for now"): no armor_slot (was LEGS),
        // and not rollable. Its effect, numbers and class are unchanged.
        org.junit.jupiter.api.Assertions.assertNull(eq.armorSlot());
        assertFalse(eq.rollable());
        assertEquals(List.of(6.0, 12.0, 18.0), eq.valueByLevel().stream().map(n -> n.doubleValue()).toList());
        assertEquals(EnchantRoll.Requires.NONE, eq.requires());
        assertEquals(3, eq.maxLevel());
    }

    /** E2: his quiver at I/II/III with no other quiver gear: 30, 36, 42 (24 + 6/12/18 through QuiverSize.resolve). */
    @Test
    void hisQuiverIsThirtyThirtySixFortyTwo() {
        EnchantDefinition eq = shipped();
        List<Integer> capacities = new ArrayList<>();
        for (double v : eq.valueByLevel()) capacities.add(PlayerQuiver.capacity(v, 0));
        assertEquals(List.of(30, 36, 42), capacities);
        assertEquals(24, PlayerQuiver.capacity(0, 0), "the control: none");
    }

    /** E2: the line on the leggings reads "+6 Quiver Arrows" (and "+12", "+18"): his quiver, whatever store is in hand. */
    @Test
    void theLineIsPlusSixQuiverArrows() {
        EnchantDefinition eq = shipped();
        assertEquals("+6 Quiver Arrows", EnchantEffectLine.bare(eq, 1, GearClass.ARMOR));
        assertEquals("+12 Quiver Arrows", EnchantEffectLine.bare(eq, 2, GearClass.ARMOR));
        assertEquals("+18 Quiver Arrows", EnchantEffectLine.bare(eq, 3, GearClass.ARMOR));
        assertEquals("+18 Quiver Arrows", EnchantEffectLine.bare(eq, 3, GearClass.ARMOR, id -> java.util.Optional.empty(),
                io.github.butterflysmp.rpg.core.weapon.RangerType.CROSSBOW), "never 'Magazine Rounds'");
        assertTrue(EnchantEffectLine.bare(eq, 1, GearClass.RANGER).startsWith("inert"), "the control: off armor");
    }

    /**
     * E1, the seat's pin: EVERY LEGGINGS SLOT-0 POOL IS EXACTLY [expanded_quiver], and NO WEAPON'S POOL, in any of its four
     * slots, holds it.
     */
    /*
     * RESTATED 2026-12-20 (update 6; Ben: "On second thought, remove them from being rolable entirely for now."): NO
     * column of any armour piece holds it now, leggings included. Until then every leggings slot 0 was exactly
     * [expanded_quiver]; the test was named everyLeggingsSlotZeroIsExactlyExpandedQuiver_andNoWeaponPoolHoldsIt.
     */
    @Test
    void noArmourColumnHoldsItAnyMore_andNoWeaponPoolHoldsIt() {
        var roster = EnchantRollItems.roster(enchants(CONTENT.resolve("enchants").toFile(), new ArrayList<>()).all());
        var armor = new ArmorLoader(into(new ArrayList<>())).loadAll(CONTENT.resolve("armor").toFile());
        int leggings = 0;
        for (ArmorDefinition piece : armor.all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                List<String> pool = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(piece), piece.gearElement(),
                        new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                        .map(EnchantRoll.Rollable::enchantId).toList();
                assertFalse(pool.contains("expanded_quiver"), piece.id() + " slot " + slot);
                assertTrue(pool.contains("protection"), "the control: the column has its pool: " + piece.id());
            }
            if (piece.slot() == ArmorSlot.LEGS) leggings++;
        }
        assertTrue(leggings >= 8, "the control: the shipped leggings were asked (" + leggings + ")");
        int asked = 0;
        for (WeaponDefinition w : weapons().all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                var pool = EnchantRoll.poolForSlot(slot, w.id(), w.gearElement(), ShippedDurability.has(w),
                        GearClass.of(w.weaponClass()), roster);
                assertFalse(pool.stream().anyMatch(r -> r.enchantId().equals("expanded_quiver")), w.id() + " slot " + slot);
                asked++;
            }
        }
        assertTrue(asked > 100, "the control: every weapon's four pools were asked (" + asked + ")");
    }

    /**
     * READ (the seat's E1 asks it, 2026-12-07): A WEAPON ALREADY CARRYING EXPANDED QUIVER. Nothing strips it (no path but
     * a dev {@code /rpg} subcommand clears an item's enchants), so the item keeps it at its level. Its tooltip line is the
     * inert line below, on every ranger weapon; it grants nothing, because the scanner reads the leggings alone
     * ({@code ExpandedQuiverModifierItemsTest.itReadsTheLeggingsAndNothingElse}) and a crossbow's magazine reads no player
     * quiver stat ({@code PlayerQuiverWiringTest.onlyHisQuiverReadsTheQuiverStats}).
     */
    @Test
    void read_aWeaponAlreadyCarryingItShowsAnInertLine() {
        EnchantDefinition eq = shipped();
        for (int level = 1; level <= 3; level++) {
            assertEquals("inert: an Armor enchant on a Ranged weapon", EnchantEffectLine.bare(eq, level, GearClass.RANGER));
        }
    }

    /** E1: QUIVER_SIZE is ARMOR_ONLY; the old shape (class: ranger) is refused, and the shipped file is the control. */
    @Test
    void theOldRangerShapeIsRefused() throws IOException {
        Files.writeString(dir.resolve("old_quiver.yml"), "display_name: \"Old Quiver\"\nmax_level: 3\neffect: quiver_size\n"
                + "class: ranger\nvalue_by_level: [1, 2, 3]\n", StandardCharsets.UTF_8);
        Files.copy(CONTENT.resolve("enchants").resolve("expanded_quiver.yml"), dir.resolve("expanded_quiver.yml"));
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(dir.toFile(), warnings);
        assertTrue(r.find("old_quiver").isEmpty(), "refused");
        assertTrue(r.find("expanded_quiver").isPresent(), "the control: the shipped shape loads " + warnings);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("old_quiver") && w.contains("must be class: armor")),
                warnings.toString());
    }
}
