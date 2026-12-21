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
 * SOUL BANK (the seat's S6, 2026-11-28; Ben: "3. Yes"). The shipped file as loaded, the gate that holds MAX_SOULS to armor,
 * what a piece grants (flat: the gear score nowhere), its tooltip line and suffix, and armor's seven normals.
 * {@link RecoveryTest}'s rows, for the second resource.
 */
class SoulBankTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    @TempDir
    Path dir;

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("SoulBankTest-" + System.nanoTime());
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
        assertTrue(r.find("soul_bank").isPresent(), "the shipped file loads: " + warnings);
        return r;
    }

    private static ArmorDefinition piece(String id) {
        return new ArmorLoader(quiet(new ArrayList<>())).loadAll(new File("src/main/resources/content/armor"))
                .find(id).orElseThrow();
    }

    /** S6: every field of the shipped file, as the loader reads it. */
    @Test
    void theShippedFile_isAnArmorNormalEnchantOfTenTwentyThirty() {
        EnchantDefinition d = shipped().find("soul_bank").orElseThrow();
        assertEquals("Soul Bank", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.MAX_SOULS, d.effect());
        assertEquals(GearClass.ARMOR, d.gearClass());
        assertEquals(List.of(10, 20, 30), d.valueByLevel(), "BEN: +10 / 20 / 30 max souls");
        assertEquals("soul_lantern", d.icon(), "SEAT PLACEHOLDER 2026-11-28");
        assertEquals(null, d.armorSlot(), "no armor_slot: a NORMAL slot of every piece, as Mana Bank");
        assertFalse(d.isUnique());
        assertFalse(d.isWeaponSpecific());
        assertFalse(d.guaranteed());
        assertFalse(d.isBehavioural());
    }

    /** S6: MAX_SOULS is ARMOR_ONLY. Universal, a fighting class and shield are refused; armor loads (the control). */
    @Test
    void maxSouls_isHeldToArmor() throws IOException {
        String body = "display_name: \"S\"\nmax_level: 3\neffect: max_souls\nvalue_by_level: [10, 20, 30]\n";
        String[] bad = {body + "class: universal\n", body + "class: melee\n", body + "class: shield\n",
                "display_name: \"S\"\nmax_level: 3\neffect: max_souls\nclass: armor\n"};
        for (String yaml : bad) {
            Path one = Files.createTempDirectory(dir, "bad");
            Files.writeString(one.resolve("s.yml"), yaml, StandardCharsets.UTF_8);
            List<String> warnings = new ArrayList<>();
            assertEquals(0, enchants(one.toFile(), warnings).all().size(), "refused: " + yaml.replace('\n', '|'));
            assertTrue(warnings.stream().anyMatch(w -> w.contains("Skipping malformed enchant")), warnings.toString());
        }
        Path good = Files.createTempDirectory(dir, "good");
        Files.writeString(good.resolve("s.yml"), body + "class: armor\n", StandardCharsets.UTF_8);
        assertEquals(1, enchants(good.toFile(), new ArrayList<>()).all().size(), "the control: armor loads");
    }

    /** S6: a piece grants its level's value, by EFFECT; Mana Bank and Soul Bank do not cross. */
    @Test
    void aPieceGrantsItsLevelsValue_andMaxManaAndMaxSoulsDoNotCross() {
        EnchantRegistry r = shipped();
        int[] values = {10, 20, 30};
        for (int level = 1; level <= 3; level++) {
            EnchantState state = TrueTooltipsConsistencyTest.activeAt("soul_bank", level);
            assertEquals(values[level - 1], EnchantValues.totalFor(state, r, EnchantEffect.MAX_SOULS), 0.0, "level " + level);
            assertEquals(0.0, EnchantValues.totalFor(state, r, EnchantEffect.MAX_MANA), 0.0, "never Mana Bank's");
        }
        assertEquals(0.0, EnchantValues.totalFor(TrueTooltipsConsistencyTest.activeAt("mana_bank", 3), r,
                EnchantEffect.MAX_SOULS), 0.0, "and Mana Bank no souls");
    }

    private static List<String> lore(ArmorDefinition a, EnchantState s, EnchantRegistry r, int score) {
        return TrueTooltipsConsistencyTest.plain(ArmorItems.statLore(a, s, r, OptionalInt.of(score)));
    }

    /**
     * S6: the stat block gains ONE line, "Max Souls: +N", in the souls colour; bare, none; and the gear score does not move
     * it (the same +30 at 100 and at 500). Wording and colour SEAT PLACEHOLDERS 2026-11-28.
     */
    @Test
    void theTooltip_addsOneMaxSoulsLine_flatAtEveryScore() {
        EnchantRegistry r = shipped();
        ArmorDefinition a = piece("iron_helmet");
        int[] values = {10, 20, 30};
        for (int score : new int[] {100, 500}) {
            List<String> bare = lore(a, EnchantState.empty(), r, score);
            assertTrue(bare.stream().noneMatch(l -> l.startsWith("Max Souls:")), bare.toString());
            for (int level = 1; level <= 3; level++) {
                List<String> with = lore(a, TrueTooltipsConsistencyTest.activeAt("soul_bank", level), r, score);
                List<String> expected = new ArrayList<>(bare);
                int defense = bare.indexOf(bare.stream().filter(l -> l.startsWith("Defense: ")).findFirst().orElseThrow());
                expected.add(defense + 1, "Max Souls: +" + values[level - 1]);
                assertEquals(expected, with, "score " + score + " level " + level + ": bare plus one line under Defense");
            }
        }
        List<Component> rich = ArmorItems.statLore(a, TrueTooltipsConsistencyTest.activeAt("soul_bank", 3), r,
                OptionalInt.of(100));
        Component line = rich.stream().filter(c -> TrueTooltipsConsistencyTest.plain(List.of(c)).getFirst()
                .startsWith("Max Souls:")).findFirst().orElseThrow();
        assertEquals(StatsBarText.SOULS_COLOR, ((TextComponent) line.children().getLast()).color(), "the value, souls green");
    }

    /** S6: the effect suffix (item hover, the enchant table, /rpg enchant show), "(+N Max Souls)"; inert off armor. */
    @Test
    void theEffectSuffix_readsPlusNMaxSouls() {
        EnchantDefinition d = shipped().find("soul_bank").orElseThrow();
        assertEquals(" (+10 Max Souls)", EnchantEffectLine.of(d, 1, GearClass.ARMOR));
        assertEquals(" (+20 Max Souls)", EnchantEffectLine.of(d, 2, GearClass.ARMOR));
        assertEquals(" (+30 Max Souls)", EnchantEffectLine.of(d, 3, GearClass.ARMOR));
        assertTrue(EnchantEffectLine.of(d, 3, GearClass.MELEE).contains("inert"), "the control: off armor it says inert");
        assertEquals("Max Souls", ArmorLoreLines.MAX_SOULS_LABEL);
    }

    /** S6: armor's normal pool is SEVEN, soul_bank among them; never in a weapon's pool. */
    @Test
    void armorsNormalPool_isSeven_soulBankAmongThem_andNoWeaponOffersIt() {
        EnchantRegistry r = shipped();
        var roster = EnchantRollItems.roster(r.all());
        assertEquals(List.of("growth", "mana_bank", "mana_battery", "mending", "protection", "recovery", "soul_bank", "unbreaking"),   // 2026-12-20 (Mending, update 6): + mending, under a durable Has (requires: durability, as Unbreaking; only the elytra of the armour is durable)
                EnchantRoll.normalPoolFor(new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                        .map(EnchantRoll.Rollable::enchantId).toList());
        for (GearClass weapon : List.of(GearClass.MELEE, GearClass.MAGE, GearClass.RANGER, GearClass.SUMMONER, GearClass.SHIELD)) {
            assertFalse(EnchantRoll.normalPoolFor(EnchantRoll.Has.NOTHING, weapon, roster).stream()
                    .anyMatch(x -> x.enchantId().equals("soul_bank")), "never in a " + weapon + " pool");
        }
    }
}
