package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ARCANE BATTERY ON SHIPPED CONTENT (the seat's brief of 2026-12-21, A1, A5, A6): the file as the production loader reads
 * it, its roll on the three summoner weapons (each casts a summon from mana), the summoner gate, and its tooltip line at
 * the item's gear score.
 */
class ArcaneBatteryContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final List<String> SUMMONER_WEAPONS = List.of("blaze_lantern", "bone_whistle", "mini_golem_seeds");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("ArcaneBatteryContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static File dir(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(quiet(new ArrayList<>())).loadAll(dir("weapons"));
    }

    private static EnchantRegistry enchants(WeaponRegistry weapons, List<String> warnings) {
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false).loadAll(dir("enchants"));
    }

    private static String line(EnchantDefinition d, int level, GearClass held, int score) {
        return EnchantEffectLine.bare(d, level, held, id -> Optional.empty(), RangerType.BOW, score);
    }

    @Test
    void a1_theFileLoadsAsWritten() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = enchants(weapons(), warnings).find("arcane_battery")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Arcane Battery", d.displayName());
        assertEquals(EnchantEffect.SUMMON_BATTERY, d.effect());
        assertEquals(GearClass.SUMMONER, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(2, 4, 6), d.valueByLevel());
        assertEquals(EnchantRoll.Requires.NONE, d.requires());
        assertEquals(null, d.element(), "a Common enchant: no element");
        assertTrue(d.weapons().isEmpty(), "a Common enchant: names no weapon");
    }

    /** A5: each summoner weapon casts a summon paid in mana, and rolls Arcane Battery in its Common pool. */
    @Test
    void a5_theThreeSummonerWeaponsCastFromMana_andRollIt() {
        WeaponRegistry weapons = weapons();
        EnchantRegistry enchants = enchants(weapons, new ArrayList<>());
        for (String id : SUMMONER_WEAPONS) {
            WeaponDefinition w = weapons.find(id).orElseThrow();
            assertEquals(GearClass.SUMMONER, GearClass.of(w.weaponClass()), id);
            assertTrue(w.triggers().stream().anyMatch(t -> t.ability().cast() instanceof CastSpec.Summon
                    && "mana".equals(t.ability().cost().resourceId()) && t.ability().cost().amount() > 0),
                    id + ": a summon cast paid in mana");
            List<String> pool = EnchantRoll.normalPoolFor(EnchantRollItems.has(w, x -> false, false), GearClass.SUMMONER,
                    EnchantRollItems.roster(enchants.all())).stream().map(EnchantRoll.Rollable::enchantId).toList();
            assertTrue(pool.contains("arcane_battery"), id + " " + pool);
        }
    }

    /** A5: the summoner gate refuses it on every other class. */
    @Test
    void a5_theLoaderRefusesItOffTheSummonerClass() {
        new EnchantDefinition("b", "B", 3, EnchantEffect.SUMMON_BATTERY, GearClass.SUMMONER, List.of(2, 4, 6));   // admitted
        for (GearClass other : GearClass.values()) {
            if (other == GearClass.SUMMONER) continue;
            assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition("b", "B", 3,
                    EnchantEffect.SUMMON_BATTERY, other, List.of(2, 4, 6)), "" + other);
        }
    }

    /** A6: the line is the HP per mana at the item's score (GearScore.scaledDamage, clamped), and inert off its class. */
    @Test
    void a6_theTooltipLine_atTheItemsScore() {
        EnchantDefinition d = enchants(weapons(), new ArrayList<>()).find("arcane_battery").orElseThrow();
        assertEquals("Mana gained at max Mana heals your summon 2 HP per Mana", line(d, 1, GearClass.SUMMONER, 100));
        assertEquals("Mana gained at max Mana heals your summon 4 HP per Mana", line(d, 2, GearClass.SUMMONER, 100));
        assertEquals("Mana gained at max Mana heals your summon 6 HP per Mana", line(d, 3, GearClass.SUMMONER, 100));
        assertEquals("Mana gained at max Mana heals your summon 7 HP per Mana", line(d, 1, GearClass.SUMMONER, 350));
        assertEquals("Mana gained at max Mana heals your summon 21 HP per Mana", line(d, 3, GearClass.SUMMONER, 350));
        assertEquals("Mana gained at max Mana heals your summon 2.5 HP per Mana", line(d, 1, GearClass.SUMMONER, 125));
        assertEquals("Mana gained at max Mana heals your summon 2 HP per Mana", line(d, 1, GearClass.SUMMONER, 40),
                "a score under 100 is clamped, as the heal's is");
        assertEquals("Mana gained at max Mana heals your summon 2 HP per Mana", EnchantEffectLine.bare(d, 1,
                GearClass.SUMMONER), "with no item: score 100");
        assertTrue(line(d, 1, GearClass.MELEE, 350).startsWith("inert: "), line(d, 1, GearClass.MELEE, 350));
        assertFalse(line(d, 1, GearClass.MELEE, 350).contains("HP"));
    }
}
