package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetValues;
import io.github.butterflysmp.rpg.core.enchant.CandidateCascade;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.hud.StatsSheet;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.SplittableRandom;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CHRONOS (the seat's T1, T2, T6, T7, T9, 2026-11-28; Ben: "Decreases weapon and ability cooldowns by 10/20/30% (This
 * does not include ultimate abilities)", "Chronos will be Chestplate only"). The shipped file, the gate, the slot-0 pools,
 * the chestplate's tooltip, the effect suffix and the sheet's line.
 */
class ChronosTest {

    private static final Logger LOG = Logger.getLogger("ChronosTest");

    private static EnchantRegistry shipped() {
        EnchantRegistry r = RecoveryTest.shipped();
        assertTrue(r.find("chronos").isPresent(), "the shipped file loads");
        return r;
    }

    private static List<ArmorDefinition> armor() {
        return new ArrayList<>(new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor")).all());
    }

    private static ArmorDefinition piece(String id) {
        return armor().stream().filter(a -> a.id().equals(id)).findFirst().orElseThrow();
    }

    /** T1: every field of the shipped file. */
    @Test
    void theShippedFile_isAnUnrollableArmorEnchantOfTenTwentyThirty() {   // "..._isAChestSlot..." until 2026-12-20
        EnchantDefinition d = shipped().find("chronos").orElseThrow();
        assertEquals("Chronos", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.COOLDOWN_REDUCTION, d.effect());
        assertEquals(GearClass.ARMOR, d.gearClass());
        assertEquals(List.of(10, 20, 30), d.valueByLevel(), "BEN: percent");
        // RESTATED 2026-12-20 (update 6; Ben: "remove them from being rolable entirely for now"): no armor_slot (was
        // CHEST, Ben's "Chestplate only"), and not rollable. Its effect and numbers are unchanged.
        org.junit.jupiter.api.Assertions.assertNull(d.armorSlot());
        assertFalse(d.rollable());
        assertEquals("clock", d.icon(), "SEAT PLACEHOLDER 2026-11-28");
        assertFalse(d.guaranteed(), "not needed: a one-candidate pool always offers it (T1's READ)");
        assertFalse(d.isUnique());
        assertFalse(d.isBehavioural());
    }

    /** T2: COOLDOWN_REDUCTION is ARMOR_ONLY. Universal, mage and shield are refused; armor (and armor on the chest) loads. */
    @Test
    void cooldownReduction_isHeldToArmor(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws java.io.IOException {
        String body = "display_name: \"C\"\nmax_level: 3\neffect: cooldown_reduction\nvalue_by_level: [10, 20, 30]\n";
        java.util.logging.Logger quiet = Logger.getLogger("ChronosTest-quiet-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        var weapons = new io.github.butterflysmp.rpg.paper.content.WeaponLoader(quiet)
                .loadAll(new File("src/main/resources/content/weapons"));
        for (String yaml : List.of(body + "class: universal\n", body + "class: mage\n", body + "class: shield\n")) {
            java.nio.file.Path one = java.nio.file.Files.createTempDirectory(dir, "bad");
            java.nio.file.Files.writeString(one.resolve("c.yml"), yaml);
            assertEquals(0, io.github.butterflysmp.rpg.paper.content.EnchantLoader.withWeapons(quiet, x -> true, weapons::find,
                    false).loadAll(one.toFile()).all().size(), "refused: " + yaml.replace('\n', '|'));
        }
        for (String yaml : List.of(body + "class: armor\n", body + "class: armor\narmor_slot: chest\n")) {
            java.nio.file.Path one = java.nio.file.Files.createTempDirectory(dir, "good");
            java.nio.file.Files.writeString(one.resolve("c.yml"), yaml);
            assertEquals(1, io.github.butterflysmp.rpg.paper.content.EnchantLoader.withWeapons(quiet, x -> true, weapons::find,
                    false).loadAll(one.toFile()).all().size(), "the control loads: " + yaml.replace('\n', '|'));
        }
    }

    /**
     * T1: slot 0 of EVERY chestplate offers Chronos and nothing else; slot 0 of every other piece offers nothing (the
     * control); no normal or unique pool holds it.
     */
    @Test
    void theSlotZeroPools_holdNeitherChronosNorExpandedQuiver() {   // "..._chestplatesOnly" until 2026-12-20
        EnchantRegistry r = shipped();
        var roster = EnchantRollItems.roster(r.all());
        int chests = 0;
        int others = 0;
        for (ArmorDefinition a : armor()) {
            // RESTATED 2026-12-20 (update 6; Ben: "Armor's First and Second column become common enchants as well" and
            // "remove them from being rolable entirely for now"): slot 0 of every piece is the Common pool now, and holds
            // neither chronos nor expanded_quiver. Until then every chestplate's slot 0 was exactly [chronos].
            List<String> zero = EnchantRoll.poolForSlot(0, EnchantRollItems.slotZeroKey(a), a.gearElement(),
                    new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                    .map(EnchantRoll.Rollable::enchantId).toList();
            assertFalse(zero.contains("chronos") || zero.contains("expanded_quiver"), a.id() + ": " + zero);
            assertTrue(zero.contains("protection"), "the control: slot 0 has its pool: " + a.id());
            if (a.slot() == ArmorSlot.CHEST) chests++; else others++;
            assertFalse(EnchantRoll.normalPoolFor(new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster).stream()
                    .anyMatch(x -> x.enchantId().equals("chronos")), "never a normal");
        }
        assertEquals(10, chests, "nine tiers of chestplate and the elytra, a chest piece (RESTATED 2026-12-19: + the elytra, 9 -> 10; RESTATED 2026-12-19: + voidren, 8 -> 9; 2026-12-03: + wither_rot)");
        assertEquals(27, others);   // RESTATED 2026-12-19: + the three non-chest voidren pieces (24 -> 27); 2026-12-03: + the three non-chest wither_rot pieces
    }

    /**
     * T1's READ, EXECUTED through the shipped cascade and the roll itself: a one-candidate slot-0 pool offers its one
     * candidate on EVERY roll (the cascade's last tier is chance 1.0). 500 rolls of an iron chestplate: Chronos in slot 0
     * 500 times; of an iron helmet: slot 0 empty 500 times.
     */
    @Test
    void fiveHundredRolls_noChestplateOffersIt_everyHelmetsSlotZeroIsCommon() {   // "..._everyChestplateOffersIt_noHelmetDoes" until 2026-12-20
        EnchantRegistry r = shipped();
        var roster = EnchantRollItems.roster(r.all());
        CandidateCascade cascade = new io.github.butterflysmp.rpg.paper.content.EnchantCandidatesLoader(LOG)
                .load(new File("src/main/resources/content/enchant_candidates.yml"));   // the SHIPPED cascade, by its own loader
        SplittableRandom random = new SplittableRandom(20261128L);
        int chest = 0;
        int helmet = 0;
        for (int i = 0; i < 500; i++) {
            EnchantState c = EnchantRoll.roll(EnchantRollItems.slotZeroKey(piece("iron_chestplate")), java.util.Optional.empty(),
                    new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster, cascade, random::nextDouble);
            // RESTATED 2026-12-20 (update 6): chronos is in no column now, and a helmet's slot 0 is never empty (the
            // Common pool of seven, and the shipped cascade's last tier is chance 1.0). Until then: chronos 500, empty 500.
            if (c.slots().stream().anyMatch(sl -> sl.candidates().stream().anyMatch(x -> x.enchantId().equals("chronos")))) chest++;
            EnchantState h = EnchantRoll.roll(EnchantRollItems.slotZeroKey(piece("iron_helmet")), java.util.Optional.empty(),
                    new EnchantRoll.Has(false, false, false, false, true), GearClass.ARMOR, roster, cascade, random::nextDouble);
            if (!h.slots().getFirst().candidates().isEmpty()) helmet++;
        }
        assertEquals(0, chest, "no chestplate offers chronos in any column");
        assertEquals(500, helmet, "every helmet's slot 0 offers the Common pool");
    }

    private static List<String> lore(ArmorDefinition a, EnchantState s, EnchantRegistry r) {
        return TrueTooltipsConsistencyTest.plain(ArmorItems.statLore(a, s, r, OptionalInt.of(100)));
    }

    /** T7: the chestplate's stat block gains ONE line under Defense, "Cooldown Reduction: N%", aqua; bare, none. */
    @Test
    void theChestplatesStatLine() {
        EnchantRegistry r = shipped();
        ArmorDefinition chest = piece("iron_chestplate");
        List<String> bare = lore(chest, EnchantState.empty(), r);
        assertTrue(bare.stream().noneMatch(l -> l.startsWith("Cooldown Reduction")), bare.toString());
        for (int level = 1; level <= 3; level++) {
            List<String> with = lore(chest, TrueTooltipsConsistencyTest.activeAt("chronos", level), r);
            List<String> expected = new ArrayList<>(bare);
            int defense = bare.indexOf(bare.stream().filter(l -> l.startsWith("Defense: ")).findFirst().orElseThrow());
            expected.add(defense + 1, "Cooldown Reduction: " + (10 * level) + "%");
            assertEquals(expected, with, "level " + level);
        }
        Component line = ArmorItems.statLore(chest, TrueTooltipsConsistencyTest.activeAt("chronos", 3), r, OptionalInt.of(100))
                .stream().filter(c -> TrueTooltipsConsistencyTest.plain(List.of(c)).getFirst().startsWith("Cooldown"))
                .findFirst().orElseThrow();
        assertEquals(StatsSheet.COOLDOWN_COLOR, ((TextComponent) line.children().getLast()).color());
    }

    /** T7: the enchant line's suffix, "(-30% Cooldowns)"; inert off armor. */
    @Test
    void theEffectSuffix() {
        EnchantDefinition d = shipped().find("chronos").orElseThrow();
        assertEquals(" (-10% Cooldowns)", EnchantEffectLine.of(d, 1, GearClass.ARMOR));
        assertEquals(" (-20% Cooldowns)", EnchantEffectLine.of(d, 2, GearClass.ARMOR));
        assertEquals(" (-30% Cooldowns)", EnchantEffectLine.of(d, 3, GearClass.ARMOR));
        assertTrue(EnchantEffectLine.of(d, 3, GearClass.MAGE).contains("inert"));
    }

    private static List<String> sheet(double percent) {
        return StatsSheet.build(StatsSheetValues.builder()
                        .maxHealth(100).healthRegenPerSecond(HealthRegen.BASE_PER_SECOND).maxMana(100)
                        .manaRegenPerSecond(ManaRegen.perSecond(100.0 / (100 * 20))).defense(0)
                        .damage(HitDamage.hitBase(0, 0, 0)).critChance(Crit.BASE_CHANCE).critDamageBonus(Crit.BASE_DAMAGE)
                        .cooldownReduction(percent).build())
                .stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    /**
     * T6: the sheet's line, ONLY above 0 (CC'S CALL), after Crit Damage: "Cooldown Reduction: 30%" as the line prints it
     * (the label is longer than the column, so it is not padded). Clamped at 90. Bare: the nine lines of today.
     */
    @Test
    void theSheetsLine() {
        assertEquals(9, sheet(0).size(), "bare: the header and the eight, as today");
        List<String> s = sheet(30);
        assertEquals(10, s.size());
        assertEquals("  Crit Damage  2.00x", s.get(8));
        assertEquals("  Cooldown Reduction30%", s.get(9), "label() leaves an over-wide label unpadded");
        assertEquals("  Cooldown Reduction90%", sheet(120).get(9), "clamped where it is read");
        assertEquals(9, sheet(-10).size(), "a negative reads as none");
    }
}
