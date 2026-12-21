package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.hud.StatsBarText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RECOVERY (the seat's R1 to R5, 2026-11-28; Ben: "The same as mana battery but for health regen"). The shipped file as
 * loaded, the gate that holds HEALTH_REGEN to armor, what a piece grants, its tooltip lines, and armor's six normals.
 * {@link ManaBatteryTest}'s rows, for the other regen stat.
 */
class RecoveryTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    @TempDir
    Path dir;

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("RecoveryTest-" + System.nanoTime());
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
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false).loadAll(enchantDir);
    }

    static EnchantRegistry shipped() {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(Path.of("src", "main", "resources", "content", "enchants").toFile(), warnings);
        assertTrue(r.find("recovery").isPresent(), "the shipped file loads: " + warnings);
        return r;
    }

    private static ArmorDefinition piece(String id) {
        return new ArmorLoader(quiet(new ArrayList<>())).loadAll(new File("src/main/resources/content/armor"))
                .find(id).orElseThrow();
    }

    /** R1: every field of the shipped file, as the loader reads it. */
    @Test
    void theShippedFile_isAnArmorNormalEnchantOfOneTwoThree() {
        EnchantDefinition d = shipped().find("recovery").orElseThrow();
        assertEquals("Recovery", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.HEALTH_REGEN, d.effect());
        assertEquals(GearClass.ARMOR, d.gearClass());
        assertEquals(List.of(1, 2, 3), d.valueByLevel(), "in health per FIVE SECONDS");
        assertEquals("glistering_melon_slice", d.icon(), "SEAT PLACEHOLDER 2026-11-28");
        assertEquals(null, d.armorSlot(), "no armor_slot: a NORMAL slot of every piece");
        assertFalse(d.isUnique());
        assertFalse(d.isWeaponSpecific());
        assertFalse(d.guaranteed());
        assertFalse(d.isBehavioural());
    }

    /** R2: HEALTH_REGEN is ARMOR_ONLY. Universal, a fighting class and shield are refused; armor loads (the control). */
    @Test
    void healthRegen_isHeldToArmor() throws IOException {
        String body = "display_name: \"R\"\nmax_level: 3\neffect: health_regen\nvalue_by_level: [1, 2, 3]\n";
        String[] bad = {body + "class: universal\n", body + "class: mage\n", body + "class: shield\n",
                "display_name: \"R\"\nmax_level: 3\neffect: health_regen\nclass: armor\n"};
        for (String yaml : bad) {
            Path one = Files.createTempDirectory(dir, "bad");
            Files.writeString(one.resolve("r.yml"), yaml, StandardCharsets.UTF_8);
            List<String> warnings = new ArrayList<>();
            assertEquals(0, enchants(one.toFile(), warnings).all().size(), "refused: " + yaml.replace('\n', '|'));
            assertTrue(warnings.stream().anyMatch(w -> w.contains("Skipping malformed enchant")), warnings.toString());
        }
        Path good = Files.createTempDirectory(dir, "good");
        Files.writeString(good.resolve("r.yml"), body + "class: armor\n", StandardCharsets.UTF_8);
        assertEquals(1, enchants(good.toFile(), new ArrayList<>()).all().size(), "the control: armor loads");
        // Mutation: HEALTH_REGEN -> Gate.MAIN_HAND_ONLY -> universal and mage load -> reddens.
    }

    /** R2: a piece grants its level's value, by EFFECT; Mana Battery and Recovery do not cross. */
    @Test
    void aPieceGrantsItsLevelsValue_andTheTwoRegenEnchantsDoNotCross() {
        EnchantRegistry r = shipped();
        for (int level = 1; level <= 3; level++) {
            EnchantState state = TrueTooltipsConsistencyTest.activeAt("recovery", level);
            assertEquals(level, EnchantValues.totalFor(state, r, EnchantEffect.HEALTH_REGEN), 0.0, "level " + level);
            assertEquals(0.0, EnchantValues.totalFor(state, r, EnchantEffect.MANA_REGEN), 0.0, "never Mana Battery's");
        }
        EnchantState battery = TrueTooltipsConsistencyTest.activeAt("mana_battery", 3);
        assertEquals(0.0, EnchantValues.totalFor(battery, r, EnchantEffect.HEALTH_REGEN), 0.0, "and Mana Battery no health");
    }

    private static List<String> lore(ArmorDefinition a, EnchantState s, EnchantRegistry r, int score) {
        return TrueTooltipsConsistencyTest.plain(ArmorItems.statLore(a, s, r, OptionalInt.of(score)));
    }

    /**
     * R4: the stat block gains ONE line under Defense, "Health Regen: +N/5s", in the health colour; bare, none. Wording a SEAT
     * PLACEHOLDER 2026-11-28. On a leather piece the set's own "+2 Health Regen/5s" line is untouched (a different line).
     */
    @Test
    void theTooltip_addsOneHealthRegenLine() {
        EnchantRegistry r = shipped();
        for (String id : List.of("iron_helmet", "leather_chestplate")) {
            ArmorDefinition a = piece(id);
            List<String> bare = lore(a, EnchantState.empty(), r, 100);
            assertTrue(bare.stream().noneMatch(l -> l.startsWith("Health Regen:")), bare.toString());
            for (int level = 1; level <= 3; level++) {
                List<String> with = lore(a, TrueTooltipsConsistencyTest.activeAt("recovery", level), r, 100);
                List<String> expected = new ArrayList<>(bare);
                int defense = bare.indexOf(bare.stream().filter(l -> l.startsWith("Defense: ")).findFirst().orElseThrow());
                expected.add(defense + 1, "Health Regen: +" + level + "/5s");
                assertEquals(expected, with, id + " level " + level + ": bare plus one line under Defense");
            }
        }
        List<Component> rich = ArmorItems.statLore(piece("iron_helmet"), TrueTooltipsConsistencyTest.activeAt("recovery", 3), r,
                OptionalInt.of(100));
        Component line = rich.stream().filter(c -> TrueTooltipsConsistencyTest.plain(List.of(c)).getFirst()
                .startsWith("Health Regen:")).findFirst().orElseThrow();
        assertEquals(StatsBarText.HEALTH_COLOR, ((TextComponent) line.children().getLast()).color(), "the value, health red");
    }

    /** R4: with Mana Battery on the same piece, both lines, Mana Battery's first (CC'S CALL: the order the record adds them). */
    @Test
    void withManaBatteryOnTheSamePiece_bothLinesShow() {
        EnchantRegistry r = shipped();
        EnchantState both = EnchantState.empty().addCandidate(0, "mana_battery").withLevel(0, 0, 3).withActive(0, 0)
                .addCandidate(1, "recovery").withLevel(1, 0, 2).withActive(1, 0);
        List<String> l = lore(piece("iron_helmet"), both, r, 100);
        int mana = l.indexOf("Mana Regen: +3/5s");
        int health = l.indexOf("Health Regen: +2/5s");
        assertTrue(mana > 0 && health == mana + 1, l.toString());
    }

    /** R4: the effect suffix (the enchant table, /rpg enchant show), "(+N Health Regen/5s)"; inert off armor. */
    @Test
    void theEffectSuffix_readsPlusNHealthRegen() {
        EnchantDefinition d = shipped().find("recovery").orElseThrow();
        assertEquals(" (+1 Health Regen/5s)", EnchantEffectLine.of(d, 1, GearClass.ARMOR));
        assertEquals(" (+2 Health Regen/5s)", EnchantEffectLine.of(d, 2, GearClass.ARMOR));
        assertEquals(" (+3 Health Regen/5s)", EnchantEffectLine.of(d, 3, GearClass.ARMOR));
        assertTrue(EnchantEffectLine.of(d, 3, GearClass.MAGE).contains("inert"), "the control: off armor it says inert");
        assertEquals("Health Regen", ArmorLoreLines.HEALTH_REGEN_LABEL);
    }

    /** R5: armor's normal pool is SIX, recovery among them (SEVEN since soul_bank, S6 2026-11-28); slots 0 and 1 as they are. */
    @Test
    void armorsNormalPool_isTheShippedSeven_onEveryPiece() {
        EnchantRegistry r = shipped();
        var roster = EnchantRollItems.roster(r.all());
        var armor = new ArmorLoader(quiet(new ArrayList<>())).loadAll(new File("src/main/resources/content/armor"));
        int checked = 0;
        for (ArmorDefinition a : armor.all()) {
            assertEquals(List.of("growth", "mana_bank", "mana_battery", "mending", "protection", "recovery", "soul_bank", "unbreaking"),   // 2026-12-20 (Mending, update 6): + mending, under a durable Has (requires: durability, as Unbreaking; only the elytra of the armour is durable)
                    EnchantRoll.normalPoolFor(new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                            .map(EnchantRoll.Rollable::enchantId).toList(), a.id() + ", in roster (file-name) order");
            assertEquals(List.of(), EnchantRoll.uniquePoolFor(a.gearElement(), new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR,
                    roster), a.id() + ": slot 1");
            checked++;
        }
        assertEquals(37, checked, "the control: every shipped piece was asked (RESTATED 2026-12-19: + the elytra, 36 -> 37; RESTATED 2026-12-19: + voidren, 32 -> 36; 2026-12-03: + wither_rot)");
        for (GearClass weapon : List.of(GearClass.MELEE, GearClass.MAGE, GearClass.RANGER, GearClass.SUMMONER, GearClass.SHIELD)) {
            assertFalse(EnchantRoll.normalPoolFor(EnchantRoll.Has.NOTHING, weapon, roster).stream()
                    .anyMatch(x -> x.enchantId().equals("recovery")), "never in a " + weapon + " pool");
        }
    }
}
