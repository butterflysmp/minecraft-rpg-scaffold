package io.github.butterflysmp.rpg.core.mob;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AREA ABILITIES SPARE PASSIVES (the seat's U1, 2026-11-29; Ben: "5. Yes"). The table's area arm, and the engine reaching
 * it with no per-ability flag.
 */
class SparePassivesTest {

    /**
     * THE CLASSIFICATION, WRITTEN OUT. A path moving between the two sets must be a deliberate edit of this list. The
     * three aimed paths and the status tick are the brief's; the rest select by where the body stands (CONE, DASH_LINE,
     * HOMING_PICK and CRYSTAL_SHOT are CC'S CALL, PLAN-undead-melee.md section 2).
     */
    private static final Set<PvpPath> AIMED = EnumSet.of(PvpPath.SWING, PvpPath.RAY, PvpPath.PROJECTILE,
            PvpPath.STATUS_TICK);

    @Test
    void everyPathIsClassified() {
        for (PvpPath p : PvpPath.values()) {
            assertEquals(!AIMED.contains(p), p.selectsByRadius(), p.name());
        }
    }

    @Test
    void theAreaArmSparesAPassiveMobAndOnlyThatCell() {
        for (PvpPath p : PvpPath.values()) {
            assertEquals(AIMED.contains(p), MobHostility.harms(Side.PLAYER, Side.MOB, false, true, false, p),
                    "PLAYER -> a PASSIVE mob on " + p);
            assertTrue(MobHostility.harms(Side.PLAYER, Side.MOB, false, false, false, p), "PLAYER -> a hostile mob on " + p);
            // passive changes no other cell
            for (Side attacker : Side.values()) {
                for (Side victim : Side.values()) {
                    if (attacker == Side.PLAYER && victim == Side.MOB) continue;
                    assertEquals(MobHostility.harms(attacker, victim, false, false, false, p),
                            MobHostility.harms(attacker, victim, false, true, false, p), attacker + " -> " + victim + " on " + p);
                }
            }
        }
        // the mob row, which names no path, is untouched by a passive victim
        assertEquals(MobHostility.harms(Side.MOB, Side.MOB, false, false, false, null),
                MobHostility.harms(Side.MOB, Side.MOB, false, true, false, null));
    }

    // --- the engine, through FakeWorld: no flag on the ability, only the table ---

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, CastSpec spec, EffectSpec... onHit) {
        AbilityDefinition def = new AbilityDefinition("test", "Test", "fire", 0, ResourceCost.FREE, spec, List.of(onHit));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), "test", FORWARD, Set.of("test")));
        new CastExecutor(world).execute(success);
    }

    /** U1's first row, offline: a burst hits the zombie beside the cow and not the cow. */
    @Test
    void aBurstSparesThePassiveBodyBesideAHitHostileOne() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        var cow = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        cow.passive = true;
        var zombie = new FakeWorld.Dummy(new Vec3(0, 0, 1));
        world.entities.add(caster);
        world.entities.add(cow);
        world.entities.add(zombie);

        cast(world, caster, new CastSpec.Self(), new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(10, "fire"))));

        assertEquals(90, zombie.health, 1e-9, "the hostile body inside the burst is hit");
        assertEquals(100, cow.health, 1e-9, "the passive body inside the burst is spared");
    }

    /** U1's second row, offline: an aimed swing lands on the same passive body ("he can still kill a cow"). */
    @Test
    void anAimedSwingStillLandsOnAPassiveBody() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        var cow = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        cow.passive = true;
        world.entities.add(caster);
        world.entities.add(cow);

        cast(world, caster, new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire"));

        assertEquals(88, cow.health, 1e-9);
    }
}
