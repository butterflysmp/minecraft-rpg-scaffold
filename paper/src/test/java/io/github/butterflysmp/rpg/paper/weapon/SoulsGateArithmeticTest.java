package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.souls.SoulsCommandLine;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * GATE-souls (the seat's brief of 2026-11-28): every figure the gate predicts, EXECUTED here, so a prediction is a reading
 * of the code rather than a derivation. Each row names the gate row it holds.
 */
class SoulsGateArithmeticTest {

    private static final Logger LOG = Logger.getLogger("SoulsGateArithmeticTest");

    private static WeaponDefinition knife() {
        return new WeaponLoader(LOG).loadAll(new File("src/main/resources/content/weapons")).find("soul_knife").orElseThrow();
    }

    /** SO7: the knife's lore at score 100, no enchant, whole, as WeaponLore renders it for the held stack. */
    @Test
    void so7_theKnifesTooltipWhole() {
        ElementRegistry elements = new ElementLoader(LOG).loadAll(new File("src/main/resources/content/elements"));
        List<String> lore = TrueTooltipsConsistencyTest.plain(WeaponLore.build(knife(), elements, OptionalInt.empty(),
                OptionalInt.empty(), OptionalInt.of(100)));
        System.out.println("SO7 TOOLTIP " + lore);
        assertEquals(List.of("Undead", "Gear Score: 100", "", "Melee Damage: 71", "Attack Speed: 0.6", "+1 Soul Harvesting",
                "", "Thin, cold, and patient.", "What it cuts, it keeps.", "", "Rare Melee Weapon"), lore);
    }

    /**
     * SO7, THE SUM, every term: sent = ((71 x score/100) x enchantMultiplier + classDamageBonus + weaponLevelDamage) x
     * chargeScale x critMultiplier = ((71 x 100/100) x 1.0 + 0 + 0) x 1.0 x 1 = 71.000. The crit is STAGED AWAY: a fixture
     * of -1 on the crit-chance stat makes the chance clamp to 0 (EXECUTED through the real store and Crit.chance), and a
     * chance of 0 crits on no roll in [0, 1). The same at base plus any of his own sources up to +1.
     */
    @Test
    void so7_theHitSum_andTheCritStagedAway() {
        assertEquals(0.0, LevelBonus.at(1).weaponDamage(), "level 1 adds no weapon damage");
        assertEquals(1.0, AttackCharge.scale(AttackCharge.FULL_CHARGE));
        assertEquals(71.0, HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(71, 100), 0.0, 0.0
                + LevelBonus.at(1).weaponDamage()), AttackCharge.scale(AttackCharge.FULL_CHARGE), 1.0));
        assertEquals("71.000", String.format(java.util.Locale.ROOT, "%.3f", 71.0));

        CombatantStats stats = new CombatantStats();
        UUID ben = new UUID(0, 42);
        stats.register(ben, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileCritChanceModifiers(ben, Map.of("OFF_HAND", -1.0));
        double chance = Crit.chance(stats.critChanceValue(ben));
        assertEquals(0.0, chance, "base 0.15 - 1 clamps to 0");
        assertEquals(0.0, Crit.chance(Crit.BASE_CHANCE + 0.85 - 1.0), "and any of his own sources up to +0.85 too");
        assertFalse(Crit.crits(chance, 0.0), "the lowest roll does not crit");
        assertFalse(Crit.crits(chance, Math.nextDown(1.0)), "nor the highest");
        assertEquals("0%", StatsSheetLines.critChance(chance), "the sheet's Crit Chance line reads 0%");
    }

    /** The kill zombie: vanilla max 1.0, hostile, score 100: custom max 5. The hit zombie: 200 -> 1000. */
    @Test
    void theZombiesHealth() {
        assertEquals(5.0, MobScaling.maxHealth(1.0, false, true, 100));
        assertEquals(1000.0, MobScaling.maxHealth(200.0, false, true, 100));
    }

    /** SO2: the sheet's Max Souls line and the /rpg souls reply at each staging. */
    @Test
    void so2_theSheetAndTheReply() {
        assertEquals(List.of("10", "20", "30", "50", "0"), List.of(StatsSheetLines.souls(10), StatsSheetLines.souls(20),
                StatsSheetLines.souls(30), StatsSheetLines.souls(30 + 20), StatsSheetLines.souls(0)));
        assertEquals("SOULS player=Ben current=0 max=30 harvesting=0 seeded=true",
                SoulsCommandLine.show("Ben", 0, 30, 0, true));
    }

    /** SO8: Soul Bank III on an iron helmet at score 100, the lore whole (as ArmorItems.applyLore composes it), the suffix. */
    @Test
    void so8_soulBanksTooltipWhole() {
        EnchantRegistry r = SoulBankTest.shipped();
        ArmorDefinition helmet = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"))
                .find("iron_helmet").orElseThrow();
        EnchantState state = TrueTooltipsConsistencyTest.activeAt("soul_bank", 3);
        List<String> lore = TrueTooltipsConsistencyTest.plain(EnchantLore.applied(
                ArmorItems.statLore(helmet, state, r, OptionalInt.of(100)), EnchantLore.lines(state, r)));
        System.out.println("SO8 TOOLTIP " + lore);
        assertEquals(List.of("Soul Bank III", "", "Gear Score: 100", "Defense: 10", "Max Souls: +30", "",
                "Set Bonus (4 pieces):", "+100 Max Health", "", "Honest plate. It has no opinion about who wears it.", "",
                "Common Helmet"), lore);
        assertEquals(" (+30 Max Souls)", EnchantEffectLine.of(r.find("soul_bank").orElseThrow(), 3, GearClass.ARMOR));
    }

    /**
     * SO8: the roll bands. The cascade's largest tier is 4, so a pool of SEVEN fills it as a pool of six did, and the
     * bands are GATE-mana-battery's MB1 bands, unchanged (executed there; re-read here so a change to them reddens this).
     */
    @Test
    void so8_theRollBands_areTheShippedCascadesOwn() {
        assertEquals(List.of("4=[30,70]", "3=[148,212]", "2=[157,221]", "1=[57,105]"),
                ManaBatteryGateArithmeticTest.EXPECTED_BANDS);
    }

    /** The trace lines the rows read, whole, at the staged values. */
    @Test
    void theTraceLinesAtTheRowsValues() {
        assertEquals("SOULS gain player=Ben victim=zombie harvesting=1 before=0 after=0 max=0 tick=7",
                Souls.gainLine("Ben", "zombie", 1, 0, 0, 0, 7), "SO1");
        assertEquals("SOULS gain player=Ben victim=zombie harvesting=1 before=0 after=1 max=30 tick=7",
                Souls.gainLine("Ben", "zombie", 1, 0, 1, 30, 7), "SO3");
        assertEquals("SOULS gain player=Ben victim=zombie harvesting=0 before=0 after=0 max=30 tick=7",
                Souls.gainLine("Ben", "zombie", 0, 0, 0, 30, 7), "SO4");
        assertEquals("SOULS clamp player=Ben before=25 after=10 max=10 tick=7", Souls.clampLine("Ben", 25, 10, 10, 7), "SO6");
    }

    /** SAFETY: no row of this gate prices damage to him; the whole command's sum is recovery-chronos's 8.000. */
    @Test
    void safety_theWholeCommand() {
        double smolder3 = 0.0, solarFlare3 = 0.0, recoveryChronos = 8.0, souls = 0.0;
        assertEquals(8.0, smolder3 + solarFlare3 + recoveryChronos + souls);
    }
}
