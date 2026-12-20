package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SetSummon;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.ArmorSummon;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VOIDREN SET AS SHIPPED (the seat's brief V1 to V3, 2026-12-19), executed on content/armor/voidren.yml and the real
 * loaders, with the summon and element registries the plugin hands the armour loader.
 */
class VoidrenSetContentTest {

    private static final String[] SLOT_NOUNS = {"Helmet", "Chestplate", "Leggings", "Boots"};
    private static final double[] DEFENSE = {14, 18, 12, 10};   // BEN: Wither Rot's, helmet / chestplate / leggings / boots

    private static File content(String name) {
        return new File("src/main/resources/content", name);
    }

    private static SummonRegistry summons() {
        return new SummonLoader(WitherRotContentTest.quiet(), id -> true).loadAll(content("summons"));
    }

    private static ElementRegistry elements() {
        return new ElementLoader(WitherRotContentTest.quiet()).loadAll(content("elements"));
    }

    /** The plugin's own wiring: the armour loader asks the loaded summons and elements. */
    private static ArmorRegistry armor(Logger log) {
        SummonRegistry s = summons();
        ElementRegistry e = elements();
        return new ArmorLoader(log, id -> s.find(id).isPresent(), id -> e.find(id).isPresent()).loadAll(content("armor"));
    }

    @Test
    void fourRarePiecesOnDiamond_withBensDefense_noFlavorNoCraftResult() {
        ArmorRegistry r = armor(WitherRotContentTest.quiet());
        String[] materials = {"diamond_helmet", "diamond_chestplate", "diamond_leggings", "diamond_boots"};
        for (ArmorSlot slot : ArmorSlot.values()) {
            int i = slot.ordinal();
            String id = "voidren_" + SLOT_NOUNS[i].toLowerCase(java.util.Locale.ROOT);
            ArmorDefinition p = r.find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
            assertEquals(Rarity.RARE, p.rarity(), id + ": BEN, Rare");
            assertEquals(materials[i], p.material(), id + ": BEN, on diamond pieces");
            assertEquals(slot, p.slot());
            assertEquals(DEFENSE[i], p.defense(), 0.0, id + ": BEN, Defense");
            assertEquals("Voidren " + SLOT_NOUNS[i], p.displayName(), id + ": SEAT PLACEHOLDER name");
            assertEquals(List.of(), p.flavor(), id + ": no flavor (a flair line is Ben's alone)");
            assertEquals(Optional.empty(), p.craftResult(), id + ": command only, nothing mints it");
            assertEquals(Optional.of("voidren"), p.set());
        }
        // an UNTAGGED diamond piece is still plain diamond: diamond.yml keeps the materials as its ids
        assertEquals(Optional.of("diamond"), r.find("diamond_helmet").orElseThrow().set());
    }

    @Test
    void theBonusIsAt4Pieces_namingASummonThatShips_inVoid_thatCannotBeHurt() {
        ArmorDefinition helmet = armor(WitherRotContentTest.quiet()).find("voidren_helmet").orElseThrow();
        assertEquals(1, helmet.setBonus().size());
        ArmorSetBonus b = helmet.setBonus().get(0);
        assertEquals(ArmorSetBonus.Type.SUMMON, b.type());
        assertEquals(4, b.pieces(), "BEN: whenever all four pieces are worn");
        ArmorSummon terms = b.summon().orElseThrow();
        assertEquals("voidren_eye_guardian", terms.summonId());
        assertTrue(summons().find(terms.summonId()).isPresent(), "the summon it names ships");
        assertEquals("void", terms.element());
        assertFalse(terms.canBeHurt(), "BEN: Cannot be hurt");
        assertEquals("Voidren Eye: beams mobs attacking you", terms.description(), "SEAT PLACEHOLDER line");
        assertEquals("Voidren Eye: beams mobs attacking you", ArmorLoreLines.setBonusLine(b), "V3: the tooltip line");
        assertEquals("Set Bonus (4 pieces):", ArmorLoreLines.setBonusHeader(b.pieces()));
    }

    /** The source file: no flavor key, no craft_result, no trim key; the loader read it cleanly (no warning). */
    @Test
    void theFileAuthorsNoFlavorNoCraftResult_andLoadsWithNoWarning() throws IOException {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(content("armor/voidren.yml"));
        assertFalse(y.contains("flavor"), "no flavor: key");
        for (String slot : List.of("head", "chest", "legs", "feet")) {
            assertFalse(y.contains("pieces." + slot + ".craft_result"), slot);
            assertTrue(y.contains("pieces." + slot + ".id"), slot + " names its own id");
        }
        List<String> warnings = new java.util.ArrayList<>();
        Logger log = Logger.getLogger("VoidrenSetContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        armor(log);
        assertEquals(List.of(), warnings, "every shipped armour tier loads with the real registries");
        assertTrue(Files.readString(Path.of("src/main/resources/content/armor/voidren.yml"), StandardCharsets.UTF_8)
                .contains("type: summon"), "control: the needle matches the file");
    }

    /** V4: the set's body is never offered a mount: the summon it keeps has no ride block, so the verdict is EMPTY. */
    @Test
    void theKeptSummonIsNeverOfferedAMount() {
        var def = summons().find("voidren_eye_guardian").orElseThrow();
        assertTrue(def.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Watcher, "control: a watcher");
        assertEquals(Optional.empty(), io.github.butterflysmp.rpg.core.summon.SummonRide.rideOf(def));
        assertEquals(Optional.empty(), io.github.butterflysmp.rpg.core.summon.SummonRide.verdict(
                io.github.butterflysmp.rpg.core.summon.SummonRide.rideOf(def),
                new io.github.butterflysmp.rpg.core.summon.SummonRide.Ask(true, true, false, false, false, true, false)),
                "no ride block: no verdict, no line, no mount");
    }

    /** V4: no shipped weapon id can equal a set key (no weapon file's id carries the prefix, or a ':' at all). */
    @Test
    void noShippedWeaponIdIsASetKey() {
        WeaponRegistry weapons = new WeaponLoader(WitherRotContentTest.quiet()).loadAll(content("weapons"));
        assertTrue(weapons.all().size() > 20, "control: the weapons were loaded (" + weapons.all().size() + ")");
        for (WeaponDefinition w : weapons.all()) {
            assertFalse(SetSummon.isSetKey(w.id()), w.id());
            assertFalse(w.id().contains(":"), w.id());
        }
        assertTrue(weapons.find("voidren_eye").isEmpty(), "the weapon is deleted (2026-12-19, the next piece), and the set key never was its id");
        assertFalse(SetSummon.key("voidren").equals("voidren_eye"));
    }
}
