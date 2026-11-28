package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-recovery-chronos's predictions, EXECUTED rather than written by hand (the seat's rules: S-1 for the one wound, never
 * predict floating point): the two tooltips whole, the effect suffixes, the sheet's figures, RC3's wound and payments
 * through the real store, and every refusal reply's text through the engine's own format.
 */
class RecoveryChronosGateArithmeticTest {

    private static final UUID BEN = new UUID(0, 42);

    private static List<String> tooltip(String piece, EnchantState state, EnchantRegistry r) {
        ArmorDefinition a = new ArmorLoader(Logger.getLogger("t")).loadAll(new File("src/main/resources/content/armor"))
                .find(piece).orElseThrow();
        return TrueTooltipsConsistencyTest.plain(EnchantLore.applied(ArmorItems.statLore(a, state, r, OptionalInt.of(100)),
                EnchantLore.lines(state, r)));
    }

    private static String f3(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** RC1 and CH1: the two lores, whole, as ArmorItems.applyLore composes them (score 100, the enchant at III, active). */
    @Test
    void rc1AndCh1_theTwoTooltipsWhole() {
        EnchantRegistry r = RecoveryTest.shipped();
        List<String> out = List.of(
                "iron_helmet " + tooltip("iron_helmet", TrueTooltipsConsistencyTest.activeAt("recovery", 3), r),
                "iron_chestplate " + tooltip("iron_chestplate", TrueTooltipsConsistencyTest.activeAt("chronos", 3), r));
        out.forEach(l -> System.out.println("RCCH TOOLTIP " + l));
        assertEquals(List.of(
                "iron_helmet [Recovery III, , Gear Score: 100, Defense: 10, Health Regen: +3/5s, , Set Bonus (4 pieces):,"
                        + " +100 Max Health, , Honest plate. It has no opinion about who wears it., , Common Helmet]",
                "iron_chestplate [Chronos III, , Gear Score: 100, Defense: 16, Cooldown Reduction: 30%, , Set Bonus (4 pieces):,"
                        + " +100 Max Health, , Honest plate. It has no opinion about who wears it., , Common Chestplate]"), out);
        assertEquals(" (+3 Health Regen/5s)", EnchantEffectLine.of(r.find("recovery").orElseThrow(), 3, GearClass.ARMOR));
        assertEquals(" (-30% Cooldowns)", EnchantEffectLine.of(r.find("chronos").orElseThrow(), 3, GearClass.ARMOR));
    }

    /**
     * RC2, RC4, RC5: the sheet's Health Regen line at the base 0.2/s (level 1: no level regen, EXECUTED), each figure the
     * baseline plus the worn sum. If the row's own baseline reads another rate b, every figure is b's line plus the same sum.
     */
    @Test
    void theSheetsFigures() {
        assertEquals(0.0, LevelBonus.at(1).healthRegenPerSecond(), "level 1 adds no regen");
        double b = HealthRegen.BASE_PER_SECOND;
        double leather = new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2).engineValue();
        List<String> got = List.of(
                StatsSheetLines.perFiveSeconds(b),                                    // bare
                StatsSheetLines.perFiveSeconds(b + piece(3)),                         // RC2: III
                StatsSheetLines.perFiveSeconds(b + piece(1)),                         // RC4: I
                StatsSheetLines.perFiveSeconds(b + piece(2)),                         // RC4: II
                StatsSheetLines.perFiveSeconds(b + piece(3) + piece(2)),              // RC5: III + II
                StatsSheetLines.perFiveSeconds(b + piece(3) + piece(2) + leather),    // RC5: + the leather set
                StatsSheetLines.perFiveSeconds(b + piece(3) + piece(2)));             // RC5: the set off
        System.out.println("RC SHEET " + got);
        assertEquals(List.of("1.00/5s", "4.00/5s", "2.00/5s", "3.00/5s", "6.00/5s", "8.00/5s", "6.00/5s"), got);
    }

    private static double piece(int level) {
        return HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(level));
    }

    /** His store at level L, full: base 100 + the level's max (HealingTomeGateArithmeticTest's own staging). */
    private static CombatantStats at(int level, List<HealthChange> changes) {
        CombatantStats stats = new CombatantStats(changes::add);
        stats.register(BEN, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileMaxModifiers(BEN, LevelBonus.at(level).sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_HEALTH));
        stats.heal(BEN, 1_000_000, BEN, true);
        return stats;
    }

    private static double pay(CombatantStats stats, double rate) {
        double paid = HealthRegen.healAmount(rate, false, 20, stats.current(BEN), stats.max(BEN));
        if (paid > 0) stats.heal(BEN, paid, BEN, true);
        return paid;
    }

    /**
     * RC3, S-1: THE WOUND, through the store, at level 2 and defence 0 (nothing worn): HURT before=8.000 after=8.000, his
     * health 97.000/105.000, at least half his max. Then the payments, unsaturated (x1), through HealthRegen.healAmount and
     * the store's heal: worn (0.2 + 0.6 = 0.8/s) five payments in 100 ticks, 4.000; off (0.2/s) five, 1.000. Run at every
     * count the two 10-tick settles allow (0 or 1 payment each, at either rate): he never reaches his max, so no payment is
     * capped. THE SAFETY SUM: this gate 8.000; the -3 gates 0.000 each; 8.000 in all.
     */
    @Test
    void rc3_theWound_thePayments_andTheSafetySum() {
        assertEquals(0.0, LevelBonus.at(2).defense(), "no level defence at 2");
        assertEquals(0.0, LevelBonus.at(2).healthRegenPerSecond(), "no level regen at 2");
        List<HealthChange> changes = new ArrayList<>();
        CombatantStats stats = at(2, changes);
        assertEquals("105.000", f3(stats.max(BEN)));
        stats.damage(BEN, 8, BEN, true);
        HealthChange hurt = changes.getLast();
        assertEquals(HealthChange.Kind.DAMAGE, hurt.kind());
        assertEquals("before=8.000 after=8.000", "before=" + f3(hurt.beforeDefense()) + " after=" + f3(hurt.amount()));
        assertEquals("97.000/105.000", f3(stats.current(BEN)) + "/" + f3(stats.max(BEN)));
        assertTrue(stats.current(BEN) >= stats.max(BEN) / 2);

        double worn = HealthRegen.BASE_PER_SECOND + piece(3);
        double off = HealthRegen.BASE_PER_SECOND;
        assertEquals("0.800", f3(worn));
        List<String> seen = new ArrayList<>();
        for (double settle1 : new double[] {0, off, worn}) {
            for (double settle2 : new double[] {0, off, worn}) {
                CombatantStats s = at(2, new ArrayList<>());
                s.damage(BEN, 8, BEN, true);
                if (settle1 > 0) pay(s, settle1);
                double a = s.current(BEN);
                double gainWorn = 0;
                for (int i = 0; i < 5; i++) gainWorn += pay(s, worn);
                if (settle2 > 0) pay(s, settle2);
                double bRead = s.current(BEN);
                double gainOff = 0;
                for (int i = 0; i < 5; i++) gainOff += pay(s, off);
                assertEquals(f3(gainOff), f3(s.current(BEN) - bRead), "B + 100 less B is the five payments off");
                assertEquals("4.000", f3(gainWorn));
                assertEquals("1.000", f3(gainOff));
                assertTrue(s.current(BEN) < s.max(BEN), "never capped: " + f3(s.current(BEN)));
                seen.add(f3(a) + "->" + f3(a + gainWorn) + " " + f3(bRead) + "->" + f3(s.current(BEN)));
            }
        }
        System.out.println("RC3 READINGS A->A+100 B->B+100 " + seen);
        assertEquals("0.800", f3(HealthRegen.healAmount(worn, false, 20, 97.0, 105.0)), "each worn payment");
        assertEquals("0.200", f3(HealthRegen.healAmount(off, false, 20, 97.0, 105.0)), "each payment off");
        double sum = hurt.amount();
        assertEquals("8.000", f3(sum), "THE SUM FOR THE WHOLE COMMAND (smolder-3 0.000, solar-flare-3 0.000)");
        assertTrue(sum <= 20.0);
    }

    /** CH2 to CH8: the starts, and every refusal reply's text, through the engine's own format (RpgListeners). */
    @Test
    void theStartsAndTheReplies() {
        List<String> got = new ArrayList<>();
        for (int[] r : new int[][] {{140, 30, 20}, {140, 0, 20}, {80, 30, 20}, {140, 30, 40}, {140, 0, 40}}) {
            int ticks = CooldownReduction.start(r[0], r[1], CooldownReduction.Kind.WEAPON).ticks();
            got.add(ticks + " " + "On cooldown for %.1fs".formatted((ticks - r[2]) / 20.0));
        }
        System.out.println("CH REPLIES " + got);
        assertEquals(List.of("98 On cooldown for 3.9s", "140 On cooldown for 6.0s", "56 On cooldown for 1.8s",
                "98 On cooldown for 2.9s", "140 On cooldown for 5.0s"), got);
        assertEquals(List.of(126, 112), List.of(CooldownReduction.start(140, 10, CooldownReduction.Kind.WEAPON).ticks(),
                CooldownReduction.start(140, 20, CooldownReduction.Kind.WEAPON).ticks()), "CH3");
        assertEquals(70, CooldownReduction.start(100, 30, CooldownReduction.Kind.ACTIVE).ticks(), "CH5");
        assertEquals(" -- ready in 2.5s", " -- ready in %.1fs".formatted((70 - 20) / 20.0), "CH5's action bar, StoneNotice's format");
        assertEquals("COOLDOWN start player=Ben key=smolder base=6000 reduction=0 ticks=6000 kind=ultimate tick=0",
                CooldownReduction.start(6000, 30, CooldownReduction.Kind.ULTIMATE).line("Ben", "smolder", 0), "CH6");
    }
}
