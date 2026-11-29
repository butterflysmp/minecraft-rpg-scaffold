package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.AccrualRule;
import io.github.butterflysmp.rpg.core.combat.Aim;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HUNGER (the seat's U4, 2026-11-29). BEN: "Gain 1 soul for every mob with less max health than the caster in a 8 block
 * range"; "Make it half of their max health so it can only be done twice"; "40 Mana"; "40 second cooldown".
 *
 * <p>Staged values never collide: his max 100, bodies' max 40 / 60 / 100 / 140, their healths 40 / 60 / 100 / 140, his
 * souls max 20, a cast at tick 0.
 */
class HungerTest {

    static final CastSpec.Devour SPEC = new CastSpec.Devour(8.0, 0.5, 1, "undead", null);

    static AbilityDefinition hunger() {
        return new AbilityDefinition("hunger", "Hunger", "undead", 800, new ResourceCost("mana", 40), SPEC, List.of());
    }

    private static final class Rig {
        final FakeWorld world = new FakeWorld();
        final FakeWorld.Dummy caster = new FakeWorld.Dummy(Vec3.ZERO);

        Rig() {
            caster.player = true;
            caster.maxHealth = 100;
            world.entities.add(caster);
        }

        FakeWorld.Dummy body(double x, double z, double max) {
            var d = new FakeWorld.Dummy(new Vec3(x, 0, z));
            d.maxHealth = max;
            d.health = max;
            world.entities.add(d);
            return d;
        }

        void cast() {
            new CastExecutor(world).execute(new AbilityService.CastResult.Success(hunger(), caster.snapshot(),
                    new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), false));
        }

        double souls() {
            return world.souls.current(caster.snapshot().id(), ResourceCost.SOULS);
        }
    }

    @Test
    void aWeakerBodyLosesHalfItsMax_andHeGainsOne() {
        Rig r = new Rig();
        var zombie = r.body(3, 0, 40);
        r.cast();
        assertEquals(20, zombie.health, 1e-9, "half of ITS max, 40 -> 20");
        assertEquals(1.0, r.souls());
        assertEquals(1, zombie.damageCalls);
    }

    @Test
    void theTakeIsFlat_noCrit_noDefence_noAccrual_creditedToHim() {
        Rig r = new Rig();
        r.caster.critMultiplier = 2.0;           // a rolled crit on the caster: Hunger reads none of it
        r.caster.enchantDamagePercent = 50;      // nor his enchants
        r.caster.triggerScore = 300;             // nor his score
        var zombie = r.body(3, 0, 60);
        r.cast();
        assertEquals(30, zombie.health, 1e-9, "exactly half of 60, nothing scaled");
        assertFalse(zombie.lastDamageWasCrit, "no crit");
        assertTrue(zombie.lastDamageBypassedDefense, "no defence");
        assertEquals(AccrualRule.INERT, zombie.lastDamageAccrual, "no accrual");
        assertEquals("undead", zombie.lastDamageElement);
        assertEquals(r.caster.snapshot().id(), zombie.lastDamageSource, "credited to him: a kill is his");
    }

    @Test
    void theSecondCastKillsIt() {
        Rig r = new Rig();
        var zombie = r.body(3, 0, 40);
        r.cast();
        r.cast();
        assertTrue(zombie.health <= 0, "40 -> 20 -> 0: \"so it can only be done twice\"; health " + zombie.health);
        assertEquals(2.0, r.souls(), "one soul each cast (a kill's own soul is the engine's gain, not Hunger's)");
    }

    @Test
    void aBodyAtOrAboveHisMaxIsUntouched_andGivesNothing() {
        Rig r = new Rig();
        var equal = r.body(2, 0, 100);
        var above = r.body(0, 2, 140);
        r.cast();
        assertEquals(100, equal.health, 1e-9, "strictly less: equal is untouched");
        assertEquals(140, above.health, 1e-9);
        assertEquals(0.0, r.souls());
        assertEquals(List.of("HUNGER cast player=Dummy casterMax=100 selected=0 gained=0 tick=0"), r.world.namedLines);
    }

    @Test
    void passiveBodiesPlayersSummonsAndBodiesOutOfReachAreSpared() {
        Rig r = new Rig();
        var cow = r.body(2, 0, 10);
        cow.passive = true;
        var player = r.body(-2, 0, 10);
        player.player = true;
        var summon = r.body(0, -2, 10);
        summon.summon = true;
        var far = r.body(8.1, 0, 10);
        var corner = r.body(6, 6, 10);   // 8.49 from his feet
        r.world.boxSearch = true;
        r.cast();
        for (var d : List.of(cow, player, summon, far, corner)) assertEquals(10, d.health, 1e-9);
        assertEquals(0.0, r.souls());
    }

    @Test
    void atAFullBarTheDamageStillLands_andTheGainIsCapped() {
        Rig r = new Rig();
        r.world.soulsMax = 2;
        var a = r.body(1, 0, 40);
        var b = r.body(2, 0, 50);
        var c = r.body(3, 0, 60);
        r.cast();
        assertEquals(20, a.health, 1e-9);
        assertEquals(25, b.health, 1e-9);
        assertEquals(30, c.health, 1e-9, "the third body is still halved at his full bar");
        assertEquals(2.0, r.souls(), "capped at his max of 2");
        assertEquals(List.of("1 0.0 1.0", "1 1.0 2.0", "1 2.0 2.0"), r.world.grants, "one grant a body, nearest first");
    }

    @Test
    void theLines_soulBeforeTakeForEachBody_thenTheCast() {
        Rig r = new Rig();
        r.body(3, 0, 40);   // entities index 1
        r.body(5, 0, 60);   // entities index 2
        r.cast();
        assertEquals(List.of(
                "HUNGER soul player=Dummy victim=body1 before=0 after=1 tick=0",
                "HUNGER take victim=body1 max=40 amount=20 crit=none defense=bypassed tick=0",
                "HUNGER soul player=Dummy victim=body2 before=1 after=2 tick=0",
                "HUNGER take victim=body2 max=60 amount=30 crit=none defense=bypassed tick=0",
                "HUNGER cast player=Dummy casterMax=100 selected=2 gained=2 tick=0"), r.world.namedLines);
    }

    @Test
    void anUntrackedMaxIsNeverWeaker() {
        assertFalse(CastSpec.Devour.weaker(Double.NaN, 100), "an untracked body (NaN) is not selected");
        assertFalse(CastSpec.Devour.weaker(40, Double.NaN), "nor by an untracked caster");
        assertTrue(CastSpec.Devour.weaker(99.9, 100));
        assertFalse(CastSpec.Devour.weaker(100, 100));
    }
}
