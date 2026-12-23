package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MARK ON SHIPPED CONTENT (the seat's brief of 2026-12-21, M1, M5, M6): the file as the production loader reads it, its
 * roll gate on the three summoner weapons and on a FIXTURE summoner weapon with no {@code direct_summon} trigger, the
 * loader's refusal of the effect without its requires:, and its tooltip line.
 */
class MarkContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final List<String> SUMMONER_WEAPONS = List.of("blaze_lantern", "bone_whistle", "mini_golem_seeds");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("MarkContentTest-" + System.nanoTime());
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

    private static List<String> normal(WeaponDefinition w, EnchantRegistry enchants) {
        return EnchantRoll.normalPoolFor(EnchantRollItems.has(w, id -> false, false), GearClass.SUMMONER,
                        EnchantRollItems.roster(enchants.all()))
                .stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    @Test
    void m1_theFileLoadsAsWritten() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = enchants(weapons(), warnings).find("mark").orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Mark", d.displayName());
        assertEquals(EnchantEffect.SUMMON_MARK, d.effect());
        assertEquals(GearClass.SUMMONER, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(10, 20, 30), d.valueByLevel());
        assertEquals(EnchantRoll.Requires.DIRECT_SUMMON, d.requires());
        assertEquals(null, d.element(), "a Common enchant: no element");
        assertTrue(d.weapons().isEmpty(), "a Common enchant: names no weapon");
    }

    /** M5: all three summoner weapons cast a summon and order it, and roll Mark in their Common pool. */
    @Test
    void m5_theThreeSummonerWeaponsHaveADirectedSummon_andRollIt() {
        WeaponRegistry weapons = weapons();
        EnchantRegistry enchants = enchants(weapons, new ArrayList<>());
        for (String id : SUMMONER_WEAPONS) {
            WeaponDefinition w = weapons.find(id).orElseThrow();
            assertTrue(w.hasDirectedSummon(), id);
            assertTrue(EnchantRollItems.has(w, x -> false, false).directSummon(), id);
            assertTrue(normal(w, enchants).contains("mark"), id + " " + normal(w, enchants));
        }
        // CONTROL: a weapon that is not a summoner's has no directed summon.
        assertFalse(weapons.find("boltor").orElseThrow().hasDirectedSummon());
    }

    /**
     * M5, THE FIXTURE: the Bone Whistle's own file with its left click (the {@code direct_summon}) taken out. It still casts
     * its wolf, so it is a summoner weapon with every other Common enchant, and Mark is NOT in its pool.
     */
    @Test
    void m5_aSummonerWeaponWithNoDirectSummonNeverRollsMark(@TempDir Path tmp) throws IOException {
        String whistle = Files.readString(dir("weapons").toPath().resolve("bone_whistle.yml"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int left = whistle.indexOf("  left_click:");
        assertTrue(left > 0, "control: the whistle's file has its left click");
        String fixture = whistle.substring(0, left).replace("id: bone_whistle", "id: whistle_no_order");
        assertFalse(fixture.contains("direct_summon"), "the fixture has no direct_summon");
        assertTrue(fixture.contains("type: summon"), "and still casts its summon");
        Files.writeString(tmp.resolve("whistle_no_order.yml"), fixture, StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        WeaponDefinition w = new WeaponLoader(quiet(warnings)).loadAll(tmp.toFile()).find("whistle_no_order")
                .orElseThrow(() -> new AssertionError("the fixture loads: " + warnings));
        assertFalse(w.hasDirectedSummon());
        EnchantRegistry enchants = enchants(weapons(), new ArrayList<>());
        List<String> pool = normal(w, enchants);
        assertFalse(pool.contains("mark"), "" + pool);
        assertTrue(pool.contains("empower") && pool.contains("thick_skin"), "control: its other Common enchants: " + pool);
        // and the shipped whistle, the same file with its left click, does roll it
        assertTrue(normal(weapons().find("bone_whistle").orElseThrow(), enchants).contains("mark"));
    }

    /** M5: the effect is refused without requires: direct_summon, and off the summoner class, by name. */
    @Test
    void m5_theLoaderRefusesMarkWithoutItsRequirement_andOffClass() {
        var noRequires = assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition("m", "M", 3,
                EnchantEffect.SUMMON_MARK, GearClass.SUMMONER, List.of(10, 20, 30)));
        assertEquals("enchant 'm' has effect: summon_mark and requires: none; its mark is the summon's order, so it must"
                + " declare requires: direct_summon", noRequires.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition("m", "M", 3, EnchantEffect.SUMMON_MARK,
                GearClass.SUMMONER, List.of(10, 20, 30), null, EnchantRoll.Requires.RIDE));
        new EnchantDefinition("m", "M", 3, EnchantEffect.SUMMON_MARK, GearClass.SUMMONER, List.of(10, 20, 30), null,
                EnchantRoll.Requires.DIRECT_SUMMON);   // admitted
        for (GearClass other : GearClass.values()) {
            if (other == GearClass.SUMMONER) continue;
            assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition("m", "M", 3, EnchantEffect.SUMMON_MARK,
                    other, List.of(10, 20, 30), null, EnchantRoll.Requires.DIRECT_SUMMON), "" + other);
        }
    }

    /** M6: the line, at each level, and the inert form off its class. */
    @Test
    void m6_theTooltipLine() {
        EnchantDefinition d = enchants(weapons(), new ArrayList<>()).find("mark").orElseThrow();
        assertEquals("+10% Summon Damage to the marked target", EnchantEffectLine.bare(d, 1, GearClass.SUMMONER));
        assertEquals("+20% Summon Damage to the marked target", EnchantEffectLine.bare(d, 2, GearClass.SUMMONER));
        assertEquals("+30% Summon Damage to the marked target", EnchantEffectLine.bare(d, 3, GearClass.SUMMONER));
        assertTrue(EnchantEffectLine.bare(d, 1, GearClass.MELEE).startsWith("inert: "),
                EnchantEffectLine.bare(d, 1, GearClass.MELEE));
    }
}
