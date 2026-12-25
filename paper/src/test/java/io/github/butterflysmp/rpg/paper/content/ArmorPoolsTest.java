package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1-E3 (the seat, 2026-11-25), THE FOUR COLUMNS ON ARMOR.
 *
 * <p><b>READ, what armor did BEFORE this PR under {@code SLOTS = 4}:</b> slot 0 rolled by the piece's own id, which no
 * {@code weapon:} can name (the loader accepts only loaded weapons), so it was always empty; slot 1 by the piece's element,
 * which armor has none of, so always empty; slots 2 and 3 from {@code growth, mana_bank, protection, unbreaking}
 * ({@code UniqueSlotContentTest.MASTER_POOLS}). Both empty columns already showed the weapon's empty-column markers. So
 * what this PR changes is only slot 0's KEY (the armor slot's pool, so a piece-specific enchant has somewhere to be) and
 * the {@code armor_slot:} declaration; E2's "both start empty" holds because none ships.
 *
 * <p>E3, pinned for every shipped armor piece: slot 0 none, slot 1 none, normal the four (five since 2026-11-27: + mana_battery).
 */
class ArmorPoolsTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    @TempDir
    Path dir;

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("ArmorPoolsTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static EnchantRegistry enchants(File enchantDir, List<String> warnings) {
        var weapons = new WeaponLoader(quiet(new ArrayList<>()))
                .loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile());
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false).withTools(ShippedTools.ids()).loadAll(enchantDir);
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    @Test
    void everyShippedArmorPiecesFourColumnsAreTheOneCommonPool() {   // "...HasTwoEmptyColumnsAndTheFiveNormals" until 2026-12-20
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(Path.of("src", "main", "resources", "content", "enchants").toFile(), warnings);
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, r.all().size(), "2026-12-22 (Territorial, update 7): + territorial, RESTATED 62 -> 63; 2026-12-22 (Swarm, update 7): + swarm, RESTATED 61 -> 62; 2026-12-22 (Mana Siphon, update 7): + mana_siphon, RESTATED 58 -> 59; 2026-12-22 (Blaze Train, update 7): + blaze_train, RESTATED 59 -> 60; 2026-12-22 (Fireball, update 7): + fireball, RESTATED 58 -> 59; 2026-12-21 (Arcane Battery, update 7): + arcane_battery, RESTATED 57 -> 58; 2026-12-21 (Mark, update 7): + mark, RESTATED 56 -> 57; 2026-12-21 (Smelting Touch, update 7): + smelting_touch, RESTATED 55 -> 56; 2026-12-21 (Fragmentation, update 7): + fragmentation, RESTATED 54 -> 55; 2026-12-20 (Mending, update 6): + mending, RESTATED 53 -> 54; 2026-12-20 (Looting and Critical, update 6): + looting, + critical, RESTATED 51 -> 53; 2026-12-20 (Soul Siphon, update 6): + soul_siphon, RESTATED 50 -> 51; 2026-12-18 (R1): + voidpiercer, 50 (RESTATED: 49 -> 50; ls content/enchants/*.yml | wc -l = 50); 2026-12-17: + silk_touch, + fortune, + efficiency, 49 (RESTATED: 46 -> 49; ls content/enchants/*.yml | wc -l = 49); 2026-12-14: + lunge, 46 (RESTATED: 45 -> 46; ls content/enchants/*.yml | wc -l = 46); 2026-12-12 (P1): + piercing, 45 (RESTATED: 44 -> 45; ls content/enchants/*.yml | wc -l); 2026-12-12: + heavy_shots, 44 (RESTATED, B7: 43 -> 44; ls content/enchants/*.yml | wc -l); 2026-12-08: + soul_bond, 43 (ls content/enchants/*.yml | wc -l); 2026-12-08: + empower, + thick_skin, 42 (ls content/enchants/*.yml | wc -l); 2026-12-07: + extended_mag, 40 (ls content/enchants/*.yml | wc -l); 2026-12-01: + blink, + mirage, + blink_range, 39 (ls content/enchants/*.yml | wc -l); 2026-12-01: + radiant_pulse, + pulsar, + overflow, + refund, 36 (ls content/enchants/*.yml | wc -l); 2026-11-30: + one_of_us, 32 (ls content/enchants/*.yml | wc -l); 2026-11-28: + soul_bank, 31 (ls content/enchants/*.yml | wc -l); 2026-11-28: + chronos, 30 (ls content/enchants/*.yml | wc -l); 2026-11-28: + recovery, 29 (ls content/enchants/*.yml | wc -l); 2026-11-27: + mana_battery, 28 (ls content/enchants/*.yml | wc -l); 2026-11-26: + fast_and_fungal, + cluster_bombs, + drumming_beat, 27 (ls content/enchants/*.yml | wc -l; 26 at 921c953c, 24 at fcfbefbb); CONTROL: the 24 shipped enchants loaded (2026-11-25: + sharpened_glass, 23 at 9a6ed020): " + warnings);
        var roster = EnchantRollItems.roster(r.all());
        var armor = new ArmorLoader(quiet(new ArrayList<>())).loadAll(new File("src/main/resources/content/armor"));
        int checked = 0;
        // RESTATED 2026-12-20 (update 6; Ben: "Armor's First and Second column become common enchants as well", and of
        // Chronos and Expanded Quiver, "remove them from being rolable entirely for now"): EVERY COLUMN OF EVERY SHIPPED
        // PIECE, the elytra included, is the one normal pool below. Until then slot 0 was the armor-slot pool (chronos on a
        // chestplate, expanded_quiver on leggings) and slot 1 the (always empty) element pool.
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Make every weapon and armor item that uses durability
        // unbreakable. This does not include tools and the elytra", "Remove unbreaking from the pool of common enchants for
        // non tools"): every piece worn by hits has no durability and loses unbreaking; the elytra keeps both.
        List<String> common = List.of("growth", "mana_bank", "mana_battery", "protection", "recovery", "soul_bank");
        // 2026-12-20 (Mending, update 6; Ben, of the elytra: "Unbreaking and Mending"): + mending, which requires durability.
        List<String> elytra = List.of("growth", "mana_bank", "mana_battery", "mending", "protection", "recovery", "soul_bank", "unbreaking");
        java.util.Map<ArmorSlot, Integer> bySlot = new java.util.EnumMap<>(ArmorSlot.class);
        for (ArmorDefinition piece : armor.all()) {
            var has = ShippedDurability.has(piece);
            boolean glide = piece.wear() == ArmorDefinition.Wear.GLIDE;
            assertEquals(glide, has.durability(), piece.id() + ": only the elytra keeps durability, so only it offers unbreaking");
            for (int column = 0; column < EnchantRoll.SLOTS; column++) {
                assertEquals(glide ? elytra : common, ids(EnchantRoll.poolForSlot(column, EnchantRollItems.slotZeroKey(piece), piece.gearElement(),
                        has, GearClass.ARMOR, roster)), piece.id() + " column " + column);
            }
            bySlot.merge(piece.slot(), 1, Integer::sum);
            checked++;
        }
        assertEquals(37, checked, "the control: every shipped piece was asked (RESTATED 2026-12-19: + the elytra, 36 -> 37; RESTATED 2026-12-19: + voidren, 32 -> 36; 2026-12-03: + wither_rot)");
        assertEquals(java.util.Map.of(ArmorSlot.HEAD, 9, ArmorSlot.CHEST, 10, ArmorSlot.LEGS, 9, ArmorSlot.FEET, 9), bySlot,
                "the control: head, chest (the elytra among them), legs and feet were each asked");
    }

    /**
     * B2 (2026-12-20; Ben: "On second thought, remove them from being rolable entirely for now."): NEITHER CHRONOS NOR
     * EXPANDED QUIVER IS IN ANY POOL OF ANY SHIPPED GEAR, in any column. Both still load (their effects stay).
     */
    @Test
    void neitherChronosNorExpandedQuiverIsInAnyPoolOfAnyShippedGear() {
        EnchantRegistry r = enchants(Path.of("src", "main", "resources", "content", "enchants").toFile(), new ArrayList<>());
        assertTrue(r.find("chronos").isPresent() && r.find("expanded_quiver").isPresent(), "both still load");
        assertTrue(!r.find("chronos").orElseThrow().rollable() && !r.find("expanded_quiver").orElseThrow().rollable());
        var roster = EnchantRollItems.roster(r.all());
        assertTrue(roster.stream().anyMatch(x -> x.enchantId().equals("protection")), "the control: the roster is not empty");
        var gear = new ArrayList<io.github.butterflysmp.rpg.core.weapon.GearDefinition>();
        gear.addAll(new ArmorLoader(quiet(new ArrayList<>())).loadAll(new File("src/main/resources/content/armor")).all());
        gear.addAll(new WeaponLoader(quiet(new ArrayList<>()))
                .loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile()).all());
        gear.addAll(new ShieldLoader(quiet(new ArrayList<>()))
                .loadAll(Path.of("src", "main", "resources", "content", "shields").toFile()).all());
        int asked = 0;
        for (var g : gear) {
            var cls = io.github.butterflysmp.rpg.paper.weapon.GearItems.gearClassOf(g);
            for (int column = 0; column < EnchantRoll.SLOTS; column++) {
                List<String> pool = ids(EnchantRoll.poolForSlot(column, EnchantRollItems.slotZeroKey(g), g.gearElement(),
                        EnchantRoll.Has.EVERY, cls, roster));
                assertTrue(!pool.contains("chronos") && !pool.contains("expanded_quiver"), g.id() + " column " + column + ": " + pool);
                asked++;
            }
        }
        // READ off this test's first run, 2026-12-20: 83 pieces of gear (37 armour, the weapons, the shields) x 4 columns.
        // RESTATED 2026-12-22 (+ beehive): 84 pieces x 4 = 336, READ off this run.
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 336 -> 340, READ off this run
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 340 -> 344, READ off this run
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 344 -> 348, READ off this run
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 348 -> 352, READ off this run
        assertEquals(352, asked, "the control: every shipped weapon, shield and armour piece's four pools were asked");
        // Mutation: drop the roster's rollable filter -> chronos is a normal armour enchant again (it has no armor_slot) ->
        // reddens on the first armour piece.
    }

    /**
     * B2's key (2026-12-20): {@code rollable: false} loads beside {@code class: armor} alone, and is refused, by name, beside
     * every key that places an enchant in a pool, and when it is not a boolean. Only this test exercises those arms.
     */
    @Test
    void theLoaderRefusesRollableFalseBesideAPoolKeyOrAsANonBoolean() throws IOException {
        String stat = "display_name: \"V\"\nmax_level: 3\neffect: defense\nvalue_by_level: [1, 2, 3]\n";
        String[][] bad = {
                {stat + "class: armor\nrollable: false\narmor_slot: head\n", "armor_slot"},
                {stat + "class: armor\nrollable: false\nelement: fire\n", "element"},
                {stat + "class: armor\nrollable: maybe\n", "true or false"},
                {"display_name: \"V\"\nmax_level: 3\neffect: damage\nvalue_by_level: [1, 2, 3]\nclass: melee\nrollable: false\n"
                        + "weapon: iron_sword\n", "weapon"},
                {"display_name: \"V\"\nmax_level: 3\neffect: damage\nvalue_by_level: [1, 2, 3]\nclass: melee\nrollable: false\n"
                        + "weapon: iron_sword\nguaranteed: true\n", "guaranteed"},
        };
        for (String[] row : bad) {
            Path one = Files.createTempDirectory(dir, "bad");
            Files.writeString(one.resolve("v.yml"), row[0], StandardCharsets.UTF_8);
            List<String> warnings = new ArrayList<>();
            assertEquals(0, enchants(one.toFile(), warnings).all().size(), "refused: " + row[0].replace('\n', '|'));
            assertTrue(warnings.stream().anyMatch(w -> w.contains("Skipping malformed enchant") && w.contains("rollable")
                    && w.contains(row[1])), row[1] + ": " + warnings);
        }
        // POSITIVE CONTROL: rollable: false alone loads, and is in no pool; rollable: true is every enchant before it.
        Path good = Files.createTempDirectory(dir, "good");
        Files.writeString(good.resolve("v.yml"), stat + "class: armor\nrollable: false\n", StandardCharsets.UTF_8);
        Files.writeString(good.resolve("w.yml"), stat + "class: armor\nrollable: true\n", StandardCharsets.UTF_8);
        EnchantRegistry r = enchants(good.toFile(), new ArrayList<>());
        assertEquals(2, r.all().size());
        assertEquals(List.of("w"), ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, GearClass.ARMOR,
                EnchantRollItems.roster(r.all()))));
    }

    private void write(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
    }

    private static final String BODY = "display_name: \"Visor\"\nmax_level: 3\neffect: defense\nvalue_by_level: [1, 2, 3]\n";

    @Test
    void anArmorSlotEnchantLandsInSlotZeroOfThatSlotsPiecesOnly() throws IOException {
        write("visor.yml", BODY + "class: armor\narmor_slot: head\n");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(dir.toFile(), warnings);
        assertEquals(1, r.all().size(), "it loads: " + warnings);
        var roster = EnchantRollItems.roster(r.all());
        for (ArmorSlot slot : ArmorSlot.values()) {
            List<String> pool = ids(EnchantRoll.weaponPoolFor(EnchantRoll.armorSlotPool(slot), new EnchantRoll.Has(false, false, false, false, true),
                    GearClass.ARMOR, roster));
            assertEquals(slot == ArmorSlot.HEAD ? List.of("visor") : List.of(), pool, slot.name());
        }
        assertEquals(List.of(), ids(EnchantRoll.normalPoolFor(new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster)),
                "and never in a normal slot");
        // Mutation: drop the roster's armor_slot mapping (pass definition.weapon()) -> it rolls as NORMAL -> reddens.
    }

    @Test
    void theLoaderRefusesArmorSlotWithWeaponElementOrANonArmorClassOrAnUnknownSlot() throws IOException {
        String[] bad = {
                BODY + "class: armor\narmor_slot: helmet\n",                       // unknown slot
                BODY + "class: universal\narmor_slot: head\n",                     // not armor
                "display_name: \"V\"\nmax_level: 3\neffect: damage\nvalue_by_level: [1, 2, 3]\nclass: melee\n"
                        + "armor_slot: head\n",                                     // a fighting class
                BODY + "class: armor\narmor_slot: head\nelement: fire\n",          // with element:
                BODY + "class: armor\narmor_slot: head\nweapon: boltor\n",          // with weapon: (see below)
        };
        for (String yaml : bad) {
            Path one = Files.createTempDirectory(dir, "bad");
            Files.writeString(one.resolve("v.yml"), yaml, StandardCharsets.UTF_8);
            List<String> warnings = new ArrayList<>();
            assertEquals(0, enchants(one.toFile(), warnings).all().size(), "refused: " + yaml.replace('\n', '|'));
            assertTrue(warnings.stream().anyMatch(w -> w.contains("Skipping malformed enchant")), warnings.toString());
        }
        // POSITIVE CONTROL: the good one beside them loads.
        Path good = Files.createTempDirectory(dir, "good");
        Files.writeString(good.resolve("v.yml"), BODY + "class: armor\narmor_slot: head\n", StandardCharsets.UTF_8);
        assertEquals(1, enchants(good.toFile(), new ArrayList<>()).all().size());
    }

    /**
     * THE armor_slot + weapon ARM IS UNREACHABLE FROM CONTENT, and this is its only exercise. Through the loader,
     * {@code weapon:}'s own check refuses first: a weapon's class is never armor, so {@code class: armor} + a weapon is
     * already "it could never roll", and any other class trips the armor-class arm. The record arm guards a direct caller.
     */
    @Test
    void theRecordRefusesArmorSlotWithAWeapon() {
        var thrown = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new EnchantDefinition("v", "V", 3, io.github.butterflysmp.rpg.core.enchant.EnchantEffect.DEFENSE,
                        GearClass.ARMOR, List.of(1, 2, 3), "iron_helmet", EnchantRoll.Requires.NONE, null, "boltor", null,
                        false, ArmorSlot.HEAD));
        assertTrue(thrown.getMessage().contains("armor_slot") && thrown.getMessage().contains("weapon"), thrown.getMessage());
        // Mutation: drop the record's armor_slot + weapon arm -> nothing thrown -> reddens.
    }
}
