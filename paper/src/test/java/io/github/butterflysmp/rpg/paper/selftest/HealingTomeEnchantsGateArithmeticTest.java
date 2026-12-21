package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HEALING TOME'S ENCHANT ROWS (PLAN-healing-tome-enchants.md section 6), every figure they predict EXECUTED (S-1):
 * the held line as the instrument prints it, the one wound to Ben through the store, and the max-raise staging that hurts
 * him without a wound. Written with the plan, 2026-12-01, before any gate branch exists.
 */
class HealingTomeEnchantsGateArithmeticTest {

    private static final UUID BEN = UUID.nameUUIDFromBytes("ben".getBytes());

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** HE1: the HELD line's name and lore at mint, through the instrument's own formatter over the mint's own builders. */
    @Test
    void he1_theHeldLine_atMint() {
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("healing_tome");
        String name = SelfTestLines.styled(WeaponItems.displayName(tome.displayName(), tome.rarity()));
        List<String> lore = new ArrayList<>();
        for (Component c : AccessoryLore.build(tome, GuaranteedEnchant.minted(tome.enchants()),
                ManaNecklaceContentTestAccess.shippedEnchants())) {
            lore.add(SelfTestLines.styled(c));
        }
        assertEquals("\"Healing Tome\" [blue]", name);
        // The frozen gate row predicted the lines before the seat's T1 to T4 and O3 (2026-12-12): the block's lines gold,
        // the modifiers' own lines, "Mage class accessory" and "Rare Accessory". The gate is not edited; the code now prints:
        assertEquals("[\"Radiant Pulse I\" [yellow]; \"\" []; \"Radiant Pulse Passive\" [gold, yellow]; "
                + "\"Heals allies within 8 blocks for 10.\" [gray]; \"Cooldown: 12.0s\" [dark_gray]; \"\" []; "
                + "\"Rare Artifact\" [blue]]", "[" + String.join("; ", lore) + "]");   // 2026-12-20, Artifacts: was "Rare Mage Tome"
    }

    /** His store at level L, full: base 100 plus the level's max (no other source: armour off, slots cleared). */
    private static CombatantStats at(int level, List<HealthChange> changes) {
        CombatantStats stats = new CombatantStats(changes::add);
        stats.register(BEN, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileMaxModifiers(BEN, LevelBonus.at(level).sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_HEALTH));
        stats.heal(BEN, 1_000_000, BEN, true);
        return stats;
    }

    /**
     * THE SAFETY SUM (S-1): the ONE wound to Ben in the whole command, HE4's {@code /rpg damage 15}
     * ({@code RpgCommand.damageSelf} calls {@code CombatantStats.damage(id, W, id, true)}, READ: he is the dealer, no score,
     * attack attribute or difficulty term; his defence is 0 with the armour off), executed through the store.
     */
    @Test
    void theOneWound_andTheSafetySum() {
        List<HealthChange> changes = new ArrayList<>();
        CombatantStats stats = at(1, changes);
        stats.damage(BEN, 15, BEN, true);
        HealthChange hurt = changes.getLast();
        assertEquals(HealthChange.Kind.DAMAGE, hurt.kind());
        assertEquals("before=15.000 after=15.000", "before=" + f(hurt.beforeDefense()) + " after=" + f(hurt.amount()));
        assertEquals("85.000/100.000", f(stats.current(BEN)) + "/" + f(stats.max(BEN)));
        assertEquals("15.000", f(hurt.amount()), "THE SUM FOR THE WHOLE COMMAND, at or under 20.000");
    }

    /**
     * HE5 and HE6 hurt him by RAISING HIS MAX, never by a wound (zero damage): the store keeps current health when max rises
     * (HealthState). The levels used carry no level regen (below 10), so only the base 0.2/s at saturation 0 moves him.
     */
    @Test
    void theMaxRaises_hurtHimWithNoWound() {
        assertEquals(0.0, LevelBonus.at(9).healthRegenPerSecond(), "no level regen at 9");
        assertEquals(0.0, LevelBonus.at(5).healthRegenPerSecond(), "nor at 5");
        for (int[] row : new int[][] {{5, 20}, {9, 40}}) {
            List<HealthChange> changes = new ArrayList<>();
            CombatantStats stats = at(1, changes);
            int before = changes.size();
            // FROZEN 2026-12-20: the level's max as this gate was run, under the old rule (+5 a level-up: 20 at 5, 40 at 9);
            // the live rule (Ben, 2026-12-20, "Steps of +1") gives 20 and 42.
            stats.reconcileMaxModifiers(BEN, java.util.Map.of(LevelBonus.SOURCE, (double) row[1]));
            assertEquals("100.000/" + f(100 + row[1]), f(stats.current(BEN)) + "/" + f(stats.max(BEN)), "level " + row[0]);
            assertTrue(changes.subList(before, changes.size()).stream().noneMatch(c -> c.kind() == HealthChange.Kind.DAMAGE),
                    "a max raise is no wound");
        }
        // The drift before a pulse: at most 12 payments of the unsaturated base in one 240-tick interval.
        assertEquals(0.2, HealthRegen.healAmount(HealthRegen.BASE_PER_SECOND, false, 20, 100.0, 140.0));
        assertEquals("2.400", f(12 * 0.2));
    }
}
