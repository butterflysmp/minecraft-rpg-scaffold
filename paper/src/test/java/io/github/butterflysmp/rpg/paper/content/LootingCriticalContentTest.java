package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantValues;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LOOTING AND CRITICAL (the seat's brief of 2026-12-20, L1, L2, L5, L6 and L9), off the SHIPPED files, as the server loads
 * them. Ben, verbatim: "Add Looting Enchant into the Common enchant pool for weapons", "Each level should equal a Vanilla
 * level", and "Add a new enchant to melee weapons under common, critical - adds 5/10/15% crit chance".
 */
class LootingCriticalContentTest {

    private static final Path ENCHANTS = Path.of("src", "main", "resources", "content", "enchants");

    private static EnchantRegistry shipped() {
        return ManaNecklaceContentTest.shippedEnchants();
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    /** L1: Looting's numbers, read off the shipped file through the real loader. */
    @Test
    void lootingLoadsAsRuled() {
        EnchantDefinition d = shipped().find("looting").orElseThrow();
        assertEquals("Looting", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.LOOTING, d.effect());
        assertEquals(null, d.gearClass(), "a class LIST carries no single class");
        assertEquals(List.of(GearClass.MELEE, GearClass.RANGER, GearClass.MAGE, GearClass.SUMMONER), d.gearClasses());
        assertEquals(List.of(1, 2, 3), d.valueByLevel(), "each level is the vanilla level it writes");
        assertEquals("rabbit_foot", d.icon());   // SEAT PLACEHOLDER 2026-12-20
        assertFalse(d.isUniversal());
        assertTrue(d.element() == null && d.weapons().isEmpty() && d.armorSlot() == null && !d.guaranteed(),
                "a Common (normal) enchant: no element, no weapon, no armour slot");
    }

    /** L5: Critical's numbers. */
    @Test
    void criticalLoadsAsRuled() {
        EnchantDefinition d = shipped().find("critical").orElseThrow();
        assertEquals("Critical", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.CRIT_CHANCE, d.effect());
        assertEquals(GearClass.MELEE, d.gearClass());
        assertEquals(List.of(), d.gearClasses());
        assertEquals(List.of(5, 10, 15), d.valueByLevel(), "percentage POINTS of crit chance");
        assertEquals("lightning_rod", d.icon());   // SEAT PLACEHOLDER 2026-12-20
        assertTrue(d.element() == null && d.weapons().isEmpty() && d.armorSlot() == null && !d.guaranteed());
    }

    /**
     * L1, L5 and L9: the Common pool of every class, through production's roster. Looting is in every WEAPON class's and
     * no other's; Critical in melee's alone. The roster holds Looting once per class it names.
     */
    @Test
    void theCommonPools() {
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(shipped().all());
        assertEquals(4, roster.stream().filter(r -> r.enchantId().equals("looting")).count(), "one entry per class named");
        assertEquals(1, roster.stream().filter(r -> r.enchantId().equals("critical")).count());
        for (GearClass c : GearClass.values()) {
            List<String> normal = ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, c, roster));
            boolean weapon = c == GearClass.MELEE || c == GearClass.RANGER || c == GearClass.MAGE || c == GearClass.SUMMONER;
            assertEquals(weapon, normal.contains("looting"), c + " " + normal);
            assertEquals(c == GearClass.MELEE, normal.contains("critical"), c + " " + normal);
            assertFalse(ids(EnchantRoll.uniquePoolFor(java.util.Optional.of("kinetic"), EnchantRoll.Has.EVERY, c, roster))
                    .contains("looting"), "never the Elemental column");
        }
        // CONTROL: the same roster holds the class's other Common enchants, so the absences above are the class filter.
        assertTrue(ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, GearClass.ARMOR, roster)).contains("protection"));
    }

    /** The icons are placeholders, and no other shipped enchant file uses either. */
    @Test
    void eachIconIsUsedByNoOtherEnchant() throws IOException {
        List<String> others = new ArrayList<>();
        try (Stream<Path> files = Files.list(ENCHANTS)) {
            for (Path f : files.toList()) {
                String name = f.getFileName().toString();
                if (name.equals("looting.yml") || name.equals("critical.yml")) continue;
                others.add(Files.readString(f, StandardCharsets.UTF_8));
            }
        }
        assertTrue(others.size() >= 50, "CONTROL: the other enchant files were read, " + others.size());
        assertTrue(others.stream().anyMatch(t -> t.contains("icon: soul_torch")), "CONTROL: the needle finds a used icon");
        assertFalse(others.stream().anyMatch(t -> t.matches("(?s).*icon:\\s*rabbit_foot\\b.*")));
        assertFalse(others.stream().anyMatch(t -> t.matches("(?s).*icon:\\s*lightning_rod\\b.*")));
    }

    /** L6: the words. Looting's are a SEAT PLACEHOLDER, OPEN FOR BEN; Critical's are the existing crit-chance line. */
    @Test
    void theLines() {
        EnchantRegistry r = shipped();
        EnchantDefinition looting = r.find("looting").orElseThrow();
        EnchantDefinition critical = r.find("critical").orElseThrow();
        assertEquals("more drops from mobs, as vanilla's Looting I", EnchantEffectLine.bare(looting, 1, GearClass.MELEE));
        assertEquals("more drops from mobs, as vanilla's Looting II", EnchantEffectLine.bare(looting, 2, GearClass.RANGER));
        assertEquals("more drops from mobs, as vanilla's Looting III", EnchantEffectLine.bare(looting, 3, GearClass.SUMMONER));
        assertEquals("inert: Looting is carried by weapons, not on a piece of armor",
                EnchantEffectLine.bare(looting, 3, GearClass.ARMOR));
        assertEquals("+5% Crit Chance", EnchantEffectLine.bare(critical, 1, GearClass.MELEE));
        assertEquals("+10% Crit Chance", EnchantEffectLine.bare(critical, 2, GearClass.MELEE));
        assertEquals("+15% Crit Chance", EnchantEffectLine.bare(critical, 3, GearClass.MELEE));
    }

    /**
     * M5: Critical and Sharpened Glass both active on one Broken Bottle SUM (EnchantValues.totalFor adds every effective
     * crit_chance enchant), so 15 + 15 = 30 points, on a base of 0.15 (Crit.BASE_CHANCE): 45%. Pinned as the code is,
     * not changed.
     */
    @Test
    void criticalAndSharpenedGlassSum() {
        EnchantRegistry r = shipped();
        EnchantState both = EnchantState.empty()
                .addCandidate(0, "sharpened_glass").withLevel(0, 0, 3).withActive(0, 0)
                .addCandidate(1, "critical").withLevel(1, 0, 3).withActive(1, 0);
        EnchantState criticalAlone = EnchantState.empty().addCandidate(0, "critical").withLevel(0, 0, 2).withActive(0, 0);
        assertEquals(30.0, EnchantValues.totalFor(both, r, EnchantEffect.CRIT_CHANCE));
        assertEquals(10.0, EnchantValues.totalFor(criticalAlone, r, EnchantEffect.CRIT_CHANCE));
        assertEquals(0.0, EnchantValues.totalFor(EnchantState.empty().addCandidate(0, "critical").withLevel(0, 0, 3),
                r, EnchantEffect.CRIT_CHANCE), "an inactive Critical adds nothing");
    }
}
