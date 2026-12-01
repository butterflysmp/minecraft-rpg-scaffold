package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-healing-tome.md's every predicted number, EXECUTED through the real functions (S-1: nothing derived). The wound is
 * {@code /rpg damage <W>}: {@code RpgCommand.damageSelf} calls {@code CombatantStats.damage(id, W, id, true)} (READ), so the
 * dealer is HE, there is no score, attack attribute or difficulty term, and the only other term is his defence.
 *
 * <p><b>FOUR ROWS RETIRED 2026-12-01</b> (the Healing Tome reworked into enchants, the seat's T6): the pulse at every regen
 * count (TP1 to TP3), HT6's control pulse, TP8's held line and TP4/TP9's sheet lines executed the per-level pulse, its
 * behaviour block and its wording, all DELETED. Their predictions describe the code at the gate's own head (GATE-healing-tome.md,
 * frozen) and stay true of that head. What is left is the two rows that still hold of the code: the
 * level's terms and the wounds' SAFETY sum. The new pulse's numbers are {@code RadiantPulseTest} and
 * {@code HealingTomeEnchantsTest}.
 */
class HealingTomeGateArithmeticTest {

    private static final UUID BEN = UUID.nameUUIDFromBytes("ben".getBytes());
    private static final double REGEN = 0.2;   // staged: base 0.2/s, level bonus 0 below 10, armour off, slots cleared

    /** His store at level L, full, as the row stages it: base 100 + the level's max (no other source). */
    private static CombatantStats at(int level, List<HealthChange> changes) {
        CombatantStats stats = new CombatantStats(changes::add);
        stats.register(BEN, CombatantStats.DEFAULT_PLAYER_BASE, true);
        LevelBonus bonus = LevelBonus.at(level);
        stats.reconcileMaxModifiers(BEN, bonus.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_HEALTH));
        stats.heal(BEN, 1_000_000, BEN, true);
        return stats;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    @Test
    void theLevelsTerms() {
        assertEquals(5.0, LevelBonus.at(2).maxHealth());
        assertEquals(10.0, LevelBonus.at(3).maxHealth());
        for (int l : new int[] {2, 3}) {
            assertEquals(0.0, LevelBonus.at(l).defense(), "no level defence at " + l);
            assertEquals(0.0, LevelBonus.at(l).healthRegenPerSecond(), "no level regen at " + l);
        }
        assertEquals(REGEN, HealthRegen.BASE_PER_SECOND);
        // One unsaturated payment (saturation 0), a 20-tick window: exactly the rate.
        assertEquals(0.2, HealthRegen.healAmount(REGEN, false, 20, 98.0, 105.0));
    }

    /** S-1: each row's wound, through the store, at the staged level and defence 0. The SAFETY sum. */
    @Test
    void theWounds_andTheSafetySum() {
        record Wound(String row, int level, int w, String hurt, String hp) {}
        List<Wound> wounds = List.of(
                new Wound("TP1", 2, 7, "before=7.000 after=7.000", "98.000/105.000"),
                new Wound("TP2", 3, 8, "before=8.000 after=8.000", "102.000/110.000"),
                new Wound("TP3", 3, 2, "before=2.000 after=2.000", "108.000/110.000"),
                new Wound("TP4", 2, 2, "before=2.000 after=2.000", "103.000/105.000"));
        double sum = 0;
        for (Wound w : wounds) {
            List<HealthChange> changes = new ArrayList<>();
            CombatantStats stats = at(w.level(), changes);
            stats.damage(BEN, w.w(), BEN, true);
            HealthChange hurt = changes.getLast();
            assertEquals(HealthChange.Kind.DAMAGE, hurt.kind());
            assertEquals(w.hurt(), "before=" + f(hurt.beforeDefense()) + " after=" + f(hurt.amount()), w.row());
            assertEquals(w.hp(), f(stats.current(BEN)) + "/" + f(stats.max(BEN)), w.row());
            assertTrue(stats.current(BEN) >= stats.max(BEN) / 2, w.row() + ": never below half his staged max");
            sum += hurt.amount();
        }
        assertEquals("19.000", f(sum), "THE SUM FOR THE WHOLE COMMAND (the lower gates' 0.000 each), at or under 20.000");
        assertTrue(sum <= 20.0);
    }
}
