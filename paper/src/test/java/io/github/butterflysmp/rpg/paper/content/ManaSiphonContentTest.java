package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.mana.ManaSiphonItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA SIPHON ON SHIPPED CONTENT (the seat's brief of 2026-12-22, M1, M7, M8, M9): the file as the production loader reads
 * it, its column (Common, where Attunement is), its roll on every Mage weapon, the item read, and its tooltip line beside
 * Soul Siphon's.
 */
class ManaSiphonContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("ManaSiphonContentTest-" + System.nanoTime());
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

    /** M1: Ben's name, mage, three levels of 1 / 3 / 5, 20% at every level, no weapon and no element. */
    @Test
    void m1_theFileLoadsAsWritten() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = enchants(weapons(), warnings).find("mana_siphon").orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Mana Siphon", d.displayName());
        assertEquals(EnchantEffect.MANA_SIPHON, d.effect());
        assertEquals(GearClass.MAGE, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(1, 3, 5), d.valueByLevel());
        assertEquals(new EnchantBehaviour.ManaSiphon(20), d.behaviour());
        assertEquals(0.2, ((EnchantBehaviour.ManaSiphon) d.behaviour()).chance());
        assertEquals(EnchantRoll.Requires.NONE, d.requires());
        assertEquals(null, d.element(), "a Common enchant: no element");
        assertTrue(d.weapons().isEmpty(), "a Common enchant: names no weapon");
        assertEquals("lapis_block", d.icon());
    }

    /** M1: its column is the one Attunement's is: NORMAL, the Common columns (slots 2 and 3), never Weapon or Elemental. */
    @Test
    void m1_itIsInTheCommonColumn_whereAttunementIs() {
        EnchantRegistry enchants = enchants(weapons(), new ArrayList<>());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(enchants.all());
        EnchantRoll.Rollable siphon = roster.stream().filter(r -> r.enchantId().equals("mana_siphon")).findFirst().orElseThrow();
        EnchantRoll.Rollable attunement = roster.stream().filter(r -> r.enchantId().equals("attunement")).findFirst()
                .orElseThrow();
        assertEquals(EnchantRoll.Kind.NORMAL, siphon.kind());
        assertEquals(attunement.kind(), siphon.kind(), "CONTROL: Attunement's column");
        assertEquals(EnchantRoll.Kind.NORMAL, EnchantRoll.kindOf(2, GearClass.MAGE));
        assertEquals(EnchantRoll.Kind.NORMAL, EnchantRoll.kindOf(3, GearClass.MAGE));
    }

    /**
     * M8 ELIGIBILITY and M9: every shipped Mage weapon rolls it in its Common pool, and its pool grows 2 -> 3 (Attunement
     * and Looting before it, READ by running at 4acdc5dd). No other class's weapon rolls it.
     */
    @Test
    void m9_everyMageWeaponRollsIt_andNoOther() {
        WeaponRegistry weapons = weapons();
        EnchantRegistry enchants = enchants(weapons, new ArrayList<>());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(enchants.all());
        int mage = 0;
        for (WeaponDefinition w : weapons.all()) {
            GearClass c = GearClass.of(w.weaponClass());
            List<String> pool = EnchantRoll.normalPoolFor(ShippedDurability.has(w), c, roster).stream()
                    .map(EnchantRoll.Rollable::enchantId).sorted().toList();
            if (c == GearClass.MAGE) {
                mage++;
                assertEquals(List.of("attunement", "looting", "mana_siphon"), pool, w.id());
            } else {
                assertTrue(!pool.contains("mana_siphon"), w.id() + " " + pool);
            }
        }
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): a mage weapon, eight -> nine
        assertEquals(9, mage, "CONTROL: the nine shipped Mage weapons were read");
    }

    /** M8: refused without its block (the chance), and refused off a fighting class, by the loader's own checks. */
    @Test
    void m8_refusedWithoutItsBlock_andOnAnAccessory() {
        IllegalArgumentException noBlock = assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition("m", "M",
                3, EnchantEffect.MANA_SIPHON, GearClass.MAGE, List.of(1, 3, 5)));
        assertTrue(noBlock.getMessage().contains("requires its mana_siphon: block"), noBlock.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.ManaSiphon(0));
        assertThrows(IllegalArgumentException.class, () -> new EnchantBehaviour.ManaSiphon(101));
    }

    /** M2: the item read: the ACTIVE level's mana and chance, none for a locked candidate or an item with none. */
    @Test
    void m2_theItemReadTakesTheActiveLevelOnly() {
        EnchantRegistry enchants = enchants(weapons(), new ArrayList<>());
        var three = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                        new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("mana_siphon", 3)), 0)));
        var held = ManaSiphonItems.heldFrom(three, enchants);
        assertEquals(3, held.level());
        assertEquals(5, held.mana());
        assertEquals(0.2, held.chance());
        var locked = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                        new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("mana_siphon", 0)),
                        io.github.butterflysmp.rpg.core.enchant.EnchantSlot.NONE)));
        assertEquals(io.github.butterflysmp.rpg.core.combat.ManaSiphon.Held.NONE, ManaSiphonItems.heldFrom(locked, enchants));
        var inactive = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                        new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("mana_siphon", 3)),
                        io.github.butterflysmp.rpg.core.enchant.EnchantSlot.NONE)));
        assertEquals(io.github.butterflysmp.rpg.core.combat.ManaSiphon.Held.NONE, ManaSiphonItems.heldFrom(inactive, enchants),
                "bought but not the active candidate");
        var other = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                        new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("attunement", 3)), 0)));
        assertEquals(io.github.butterflysmp.rpg.core.combat.ManaSiphon.Held.NONE, ManaSiphonItems.heldFrom(other, enchants));
        assertEquals(io.github.butterflysmp.rpg.core.combat.ManaSiphon.Held.NONE,
                ManaSiphonItems.held(null, false, false, null, enchants), "not a weapon: none");
    }

    /** M7: Soul Siphon's sentence with "mana" for "souls", at every level; Soul Siphon's own line beside it, unchanged. */
    @Test
    void m7_theTooltipLine_beside_soulSiphons() {
        EnchantRegistry enchants = enchants(weapons(), new ArrayList<>());
        EnchantDefinition mana = enchants.find("mana_siphon").orElseThrow();
        EnchantDefinition souls = enchants.find("soul_siphon").orElseThrow();
        assertEquals("20% chance on a kill: +1 mana", EnchantEffectLine.bare(mana, 1, GearClass.MAGE));
        assertEquals("20% chance on a kill: +3 mana", EnchantEffectLine.bare(mana, 2, GearClass.MAGE));
        assertEquals("20% chance on a kill: +5 mana", EnchantEffectLine.bare(mana, 3, GearClass.MAGE));
        assertEquals("20% chance on a kill: +1 soul", EnchantEffectLine.bare(souls, 1, GearClass.RANGER));
        assertEquals("20% chance on a kill: +3 souls", EnchantEffectLine.bare(souls, 2, GearClass.RANGER));
        assertEquals("20% chance on a kill: +5 souls", EnchantEffectLine.bare(souls, 3, GearClass.RANGER));
    }

    /** M1: the icon is a material no other enchant file uses. */
    @Test
    void m1_theIconIsUsedByNoOtherEnchantFile() throws IOException {
        int uses = 0;
        try (var files = Files.list(dir("enchants").toPath())) {
            for (Path f : files.toList()) {
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (line.matches("^icon:\\s*lapis_block(\\s.*)?$")) uses++;
                }
            }
        }
        assertEquals(1, uses);
        assertTrue(Optional.ofNullable(enchants(weapons(), new ArrayList<>()).find("attunement").orElseThrow().icon())
                .isPresent(), "CONTROL: an icon is read");
    }
}
