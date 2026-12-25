package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.DamageEnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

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
 * PIERCING, THE ENCHANT (the seat's P1, P2 and P8, 2026-12-12; Ben: "Gilded &amp; Regular Crossbow (Weapon Slot) :
 * Piercing - Pierces 1/2/3 times"), read off the SHIPPED content through the loaders the server uses. The flight itself is
 * core's {@code ProjectilePierceTest}.
 */
class PiercingContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger into(List<String> lines) {
        Logger log = Logger.getLogger("PiercingContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry registry = new WeaponLoader(into(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        assertTrue(warnings.stream().noneMatch(w -> w.contains("Skipping")), "every shipped weapon loads: " + warnings);
        return registry;
    }

    private static EnchantRegistry enchants(List<String> warnings, Path folder) {
        return EnchantLoader.withWeapons(into(warnings), ELEMENTS::contains, weapons()::find, false)
                .loadAll(folder.toFile());
    }

    /** TrueTooltipsConsistencyTest.activeAt's shape: the enchant in slot 0, at this level, active. */
    private static EnchantState activeAt(String enchantId, int level) {
        return EnchantState.empty().addCandidate(0, enchantId).withLevel(0, 0, level).withActive(0, 0);
    }

    private static EnchantDefinition piercing() {
        List<String> warnings = new ArrayList<>();
        return enchants(warnings, CONTENT.resolve("enchants")).find("piercing")
                .orElseThrow(() -> new AssertionError("piercing did not load: " + warnings));
    }

    /** P1: the file, as loaded. */
    @Test
    void p1_piercingIsAThreeLevelPierceOfBothCrossbows() {
        EnchantDefinition p = piercing();
        assertEquals("Piercing", p.displayName());
        assertEquals(3, p.maxLevel());
        assertEquals(List.of(1, 2, 3), p.valueByLevel(), "BEN: \"Pierces 1/2/3 times\"");
        assertEquals(EnchantEffect.PIERCE, p.effect());
        assertEquals(GearClass.RANGER, p.gearClass());
        assertEquals(List.of("crossbow", "gilded_crossbow"), p.weapons());
        assertFalse(p.guaranteed(), "not guaranteed");
        assertTrue(p.isWeaponSpecific(), "a weapon-slot enchant");
        assertFalse(p.isBehavioural(), "a stat, read at the shot: a behaviour may name only one weapon (B6)");
    }

    /** P1: the table line, by level (SEAT PLACEHOLDER wording). */
    @Test
    void p1_theTableLineReadsPiercesNTimes() {
        EnchantDefinition p = piercing();
        assertEquals("pierces 1 time", EnchantEffectLine.bare(p, 1, GearClass.RANGER));
        assertEquals("pierces 2 times", EnchantEffectLine.bare(p, 2, GearClass.RANGER));
        assertEquals("pierces 3 times", EnchantEffectLine.bare(p, 3, GearClass.RANGER));
    }

    /**
     * P1: THE WEAPON SLOT HOLDS ONE ENCHANT, so a crossbow carries Heavy Shots or Piercing, never both. Both crossbows'
     * slot-0 pools, executed through the roll's own pool function; one roll fills slot 0 with ONE of them.
     */
    @Test
    void p1_bothCrossbowsWeaponSlotOffersHeavyShotsOrPiercing() {
        var roster = EnchantRollItems.roster(enchants(new ArrayList<>(), CONTENT.resolve("enchants")).all());
        for (String id : List.of("crossbow", "gilded_crossbow")) {
            WeaponDefinition w = weapons().find(id).orElseThrow();
            List<String> pool = EnchantRoll.poolForSlot(EnchantRoll.WEAPON_SLOT, EnchantRollItems.slotZeroKey(w),
                    w.gearElement(), ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                    .stream().map(r -> r.enchantId()).sorted().toList();
            System.out.println("P1 SLOT0 " + id + " " + pool);
            assertEquals(List.of("heavy_shots", "piercing"), pool, id + "'s weapon slot");
        }
    }

    /** P8: no weapon but the two crossbows can carry it, in any slot. */
    @Test
    void p8_piercingRollsOnExactlyTheTwoCrossbowsInTheWeaponSlot() {
        var roster = EnchantRollItems.roster(enchants(new ArrayList<>(), CONTENT.resolve("enchants")).all());
        TreeSet<String> rolls = new TreeSet<>();
        int asked = 0;
        for (WeaponDefinition w : weapons().all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                asked++;
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().anyMatch(r -> r.enchantId().equals("piercing"));
                if (in) {
                    assertEquals(EnchantRoll.WEAPON_SLOT, slot, w.id() + " offers it outside the weapon slot");
                    rolls.add(w.id());
                }
            }
        }
        assertEquals(new TreeSet<>(List.of("crossbow", "gilded_crossbow")), rolls);
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46, ls content/weapons/*.yml | wc -l = 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47, ls content/weapons/*.yml | wc -l = 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48, ls content/weapons/*.yml | wc -l = 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49, ls content/weapons/*.yml | wc -l = 49
        assertEquals(49 * EnchantRoll.SLOTS, asked, "CONTROL: every shipped weapon's every slot was asked");   // RESTATED 2026-12-22: + beehive: 44 -> 45, ls content/weapons/*.yml | wc -l = 45. RESTATED 2026-12-19: - voidren_eye, deleted: 45 -> 44, ls content/weapons/*.yml | wc -l = 44. RESTATED 2026-12-18 (K1: + skreel_spear): 44 -> 45, ls content/weapons/*.yml | wc -l = 45. 2026-12-18 (R2): + voidren_eye (RESTATED: 43 -> 44, ls content/weapons/*.yml | wc -l = 44); 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 42 -> 43, ls content/weapons/*.yml | wc -l = 43); 2026-12-14: + the seven spears (RESTATED: 35 -> 42, ls content/weapons/*.yml | wc -l = 42)
    }

    /** P2 and P8: the count the server reads at the shot (PaperCombatWorld.piercesOf) is the level's, on a named weapon only. */
    @Test
    void p2_theCountReadAtTheShotIsTheLevelsOnANamedWeaponOnly() {
        EnchantRegistry registry = enchants(new ArrayList<>(), CONTENT.resolve("enchants"));
        for (int level = 1; level <= 3; level++) {
            EnchantState state = activeAt("piercing", level);
            assertEquals(level, DamageEnchantItems.piercesOn(state, "crossbow", registry), "crossbow at " + level);
            assertEquals(level, DamageEnchantItems.piercesOn(state, "gilded_crossbow", registry), "gilded at " + level);
            assertEquals(0, DamageEnchantItems.piercesOn(state, "bow", registry), "not a weapon it names");
        }
        assertEquals(0, DamageEnchantItems.piercesOn(EnchantState.empty(), "crossbow", registry), "none carried");
        assertEquals(0, DamageEnchantItems.piercesOn(activeAt("heavy_shots", 3), "crossbow",
                registry), "Heavy Shots is not a pierce");
    }

    /** P1: a pierce that names no weapon could never pierce anything, and is refused by name. Only this row reaches it. */
    @Test
    void p1_aPierceNamingNoWeaponIsRefused() throws IOException {
        Path dir = Files.createTempDirectory("piercing-refused");
        Files.writeString(dir.resolve("loose_pierce.yml"), String.join("\n",
                "display_name: \"Loose Pierce\"", "max_level: 1", "effect: pierce", "class: ranger",
                "value_by_level: [1]", ""), StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        EnchantRegistry registry = enchants(warnings, dir);
        assertTrue(registry.find("loose_pierce").isEmpty(), "not loaded");
        assertTrue(warnings.stream().anyMatch(w -> w.contains("has effect: pierce and names no weapon:")), warnings.toString());
    }
}
