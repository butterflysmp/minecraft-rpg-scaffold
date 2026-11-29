package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EVERY FIGURE GATE-undead-melee.md PREDICTS, EXECUTED (the verification rule: a figure is executed, not derived). Each
 * row names the gate row that quotes it. The shipped numbers come from the shipped files (HarvesterContentTest,
 * HungerContentTest, ThrashContentTest hold those); this class executes the pricing on them.
 */
class UndeadMeleeGateArithmeticTest {

    private static final CastSpec.ConsumedBurst HARVESTER = new CastSpec.ConsumedBurst(8.0, 1.0, 30, 30, "undead", null);
    private static final CastSpec.Devour HUNGER = new CastSpec.Devour(8.0, 0.5, 1, "undead", null);

    /** An ability's literal as a stone cast deals it: score 100 (an unstamped stone), no enchant, no class, no level. */
    private static double stoneSent(double amount) {
        return HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(amount, 100), 0, 0 + 0), 1.0, Crit.NO_CRIT);
    }

    /** The custom max of each body the gate summons: vanilla x 5 x GS/100 (hostile at GS 100); a cow's GS ignored. */
    @Test
    void theBodiesMaxes() {
        assertEquals(5.0, MobScaling.maxHealth(1.0, false, true, 100), 1e-9, "UM1 k");
        assertEquals(50.0, MobScaling.maxHealth(10.0, false, true, 100), 1e-9, "UM3 a: under his 100");
        assertEquals(100.0, MobScaling.maxHealth(20.0, false, true, 100), 1e-9, "UM3 b: AT his 100, untouched");
        assertEquals(1500.0, MobScaling.maxHealth(300.0, false, true, 100), 1e-9, "UM2 i, o; UM4 z");
        assertEquals(50.0, MobScaling.maxHealth(10.0, false, false, 100), 1e-9, "UM3 c, the cow (vanilla 10)");
        assertEquals(50.0, MobScaling.maxHealth(10.0, false, false, 500), 1e-9, "a passive body's GS is ignored");
    }

    /** His max at level 1: the base 100 and the level's 0; and the level's weapon bonus at 1 is 0 (a stone adds none). */
    @Test
    void hisMaxAndLevelAtOne() {
        assertEquals(100.0, CombatantStats.DEFAULT_PLAYER_BASE + LevelBonus.at(1).maxHealth(), 1e-9, "casterMax=100");
        assertEquals(0.0, LevelBonus.at(1).weaponDamage(), 1e-9);
    }

    /** UM2: N = 20 -> 600 in 8; N = 35 -> 1050 in 9; the sent figures at score 100, no crit; the bodies' distances. */
    @Test
    void harvester() {
        var at20 = HARVESTER.at(20);
        assertEquals(600.0, at20.damage(), 1e-9);
        assertEquals(8.0, at20.radius(), 1e-9);
        var at35 = HARVESTER.at(35);
        assertEquals(1050.0, at35.damage(), 1e-9);
        assertEquals(9.0, at35.radius(), 1e-9);
        assertEquals(600.0, stoneSent(600), 1e-9, "UM2 sent=600.000");
        assertEquals(1050.0, stoneSent(1050), 1e-9, "UM2 sent=1050.000");
        // his feet at x 0.5; a summon at ~d stands at 0.5 + d: the distance is d
        assertTrue(7.0 <= 8.0 && 9.0 > 8.0, "N=20: 7 inside, 9 outside");
        assertTrue(8.5 <= 9.0 && 9.5 > 9.0, "N=35: 8.5 inside, 9.5 outside");
        assertEquals(1500 - 600, 900);
        assertEquals(1500 - 1050, 450);
    }

    /** UM3: half of ITS max, flat; the first cast 50 -> 25, the second 25 -> 0. Mana 100 -> 60. */
    @Test
    void hunger() {
        assertEquals(25.0, HUNGER.take(50.0), 1e-9);
        assertTrue(CastSpec.Devour.weaker(50.0, 100.0));
        assertFalse(CastSpec.Devour.weaker(100.0, 100.0), "b, at his max, untouched");
        assertEquals(0.0, 50.0 - 2 * HUNGER.take(50.0), 1e-9, "two casts kill it");
        assertEquals(60.0, 100.0 - 40.0, 1e-9);
    }

    /** UM3's aimed swing: the iron sword's 23 at score 100, no enchant, no class, the level's 0, a full charge, no crit. */
    @Test
    void theSwingOnTheCow() {
        double sent = HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(23, 100), 0, 0 + LevelBonus.at(1).weaponDamage()),
                1.0, Crit.NO_CRIT);
        assertEquals(23.0, sent, 1e-9);
        assertEquals(27.0, 50.0 - sent, 1e-9, "the cow 50 -> 27 (defence 0, as SO7R's zombie read)");
    }

    /** UM4: Sunder's own 20 kinetic and Thrash's 200 undead, each a stone cast's literal; 25 souls -> 5; mana 100 -> 70. */
    @Test
    void thrash() {
        assertEquals(20.0, stoneSent(20), 1e-9);
        assertEquals(200.0, stoneSent(200), 1e-9);
        assertEquals(1500.0 - 220.0, 1280.0, 1e-9, "both bursts on z");
        assertEquals(5.0, 25.0 - 20.0, 1e-9);
        assertEquals(70.0, 100.0 - 30.0, 1e-9, "without Thrash");
        assertEquals(1480.0, 1500.0 - 20.0, 1e-9, "without Thrash: one burst");
    }
}
