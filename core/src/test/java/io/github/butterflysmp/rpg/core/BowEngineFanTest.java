package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.*;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.DrawFan;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * T4 OF THE RANGER REWORK, THE ENGINE'S HALF (the seat's F4 (c), 2026-12-05): a release at a force lands the authored
 * damage x the force AND leaves at the authored speed x the force, end to end through
 * {@link CastExecutor#executeFan(AbilityService.CastResult.Success, double[], long, double)}. The force itself is
 * {@code BowForceTest}'s.
 *
 * <p>Two releases of one bolt at a target down the aim, at force 1 and at force 0.5. The two damages and the two launch
 * speeds are read and compared, so the score and the class bonus (equal in both) cannot pass the row by coincidence.
 */
class BowEngineFanTest {

    private static final Aim EYE_FORWARD = new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0));

    private static AbilityDefinition bolt() {
        return new AbilityDefinition("bow", "Bow", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.5, 0.0, 120, null, "arrow"),
                List.of(new EffectSpec.Damage(20, "kinetic")), List.of());
    }

    private record Released(double damageTaken, double launchSpeed) {}

    private static Released release(double force) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var target = new FakeWorld.Dummy(new Vec3(6, 1.62, 0));
        world.entities.add(caster);
        world.entities.add(target);
        AbilityDefinition def = bolt();
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), EYE_FORWARD, Set.of(def.id())));
        new CastExecutor(world, () -> { }).executeFan(success, DrawFan.offsetsFor(1), 0L, force);
        var marker = world.markersEverSpawned.get(0);
        double speed = world.markerVelocities.get(marker).get(0).length();
        world.advanceTicks(40);
        return new Released(100 - target.health, speed);
    }

    @Test
    void fullForceIsTheAuthoredShot() {
        Released full = release(CastExecutor.FULL_FORCE);
        assertEquals(2.5, full.launchSpeed(), 1e-9, "the authored speed");
        assertTrue(full.damageTaken() > 0, "the control: the bolt reaches the target at all: " + full);
    }

    @Test
    void halfForceIsHalfTheDamageAndHalfTheSpeed() {
        Released full = release(CastExecutor.FULL_FORCE);
        Released half = release(0.5);
        assertEquals(1.25, half.launchSpeed(), 1e-9, "speed x force");
        assertEquals(full.damageTaken() * 0.5, half.damageTaken(), 1e-9, "damage x force: " + full + " / " + half);
    }

    @Test
    void atForceScalesOnlyAProjectilesSpeed() {
        AbilityDefinition scaled = CastExecutor.atForce(bolt(), 0.25);
        CastSpec.Projectile p = assertInstanceOf(CastSpec.Projectile.class, scaled.cast());
        assertEquals(0.625, p.speed(), 1e-12);
        assertEquals(bolt().onHit(), scaled.onHit(), "the payload is untouched: damage rides the charge scale");
        AbilityDefinition ray = new AbilityDefinition("r", "R", "kinetic", 0, ResourceCost.FREE, new CastSpec.Ray(96),
                List.of(), List.of());
        assertSame(ray, CastExecutor.atForce(ray, 0.25), "a ray has no speed to scale");
    }
}
