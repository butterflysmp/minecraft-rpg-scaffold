package io.github.butterflysmp.rpg.core;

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
import io.github.butterflysmp.rpg.core.fight.DamageGate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A HOMING SHOT PASSES OVER A BODY THAT CANNOT BE HURT NOW (update 7, 2026-12-21; Ben: "Homing weapons should not
 * target the mage while it is immortal", and "Yes, skip both": the dragon too). The fixture holds a REAL
 * {@link DamageGate}, the class the server's gate is, so the pick is asked the gate's own decision.
 *
 * <p>The staging is {@code ProjectileHomingTest}'s player row's: the refused body NEARER (z -3) and the valid mob
 * further (z +9), on opposite sides of the line, so the answer is a SIGN. Registered FIRST and SECOND, because fixture
 * order decides whether a broken loop can be seen. The control row ({@link #theSameBodyUnrefusedIsChased}) shows the
 * staging CAN pick the nearer body, so the skip rows are not measuring their own geometry.
 */
class HomingSkipsRefusedBodyTest {

    private static final double SPEED = 2.5;
    private static final int LIFETIME = 120;
    private static final double GRAVITY = 0.05;
    private static final CastSpec.Homing HOMING = new CastSpec.Homing(0.65, 15.0, 10.0);
    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static final Vec3 NEAR = new Vec3(25, 0, -3);
    private static final Vec3 FAR = new Vec3(30, 0, 9);

    private static List<Vec3> fly(FakeWorld world) {
        var def = new AbilityDefinition("plume", "Plume", "void", 0, ResourceCost.FREE,
                new CastSpec.Projectile(SPEED, GRAVITY, LIFETIME, null, null, HOMING),
                List.of(new EffectSpec.Damage(12, "void")));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(new FakeWorld.Dummy(Vec3.ZERO).snapshot(), "plume", FORWARD, Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(LIFETIME + 5);
        return List.copyOf(world.castRayFrom);
    }

    /** Guard {@code body} on the world's gate with a rule answering {@code damageable}. */
    private static void guard(FakeWorld world, FakeWorld.Dummy body, AtomicBoolean damageable) {
        world.gate.guard(body.id(), new DamageGate.Rule() {
            @Override public boolean damageable() { return damageable.get(); }
            @Override public void refused(double amount, String source) {}
        });
    }

    private static double finalZ(List<Vec3> path) {
        return path.get(path.size() - 1).z();
    }

    @Test
    void aRefusedBodyNearerAndRegisteredFirstIsPassedOver() {
        var world = new FakeWorld();
        var mage = new FakeWorld.Dummy(NEAR);
        world.entities.add(mage);                          // NEARER, and first
        world.entities.add(new FakeWorld.Dummy(FAR));
        guard(world, mage, new AtomicBoolean(false));
        double z = finalZ(fly(world));
        assertTrue(z > 0, "the shot must chase the hurtable mob at +z, not the refused one at -z; it ended at z=" + z);
    }

    @Test
    void aRefusedBodyNearerAndRegisteredSecondIsPassedOver() {
        var world = new FakeWorld();
        var mage = new FakeWorld.Dummy(NEAR);
        world.entities.add(new FakeWorld.Dummy(FAR));
        world.entities.add(mage);                          // NEARER, and second
        guard(world, mage, new AtomicBoolean(false));
        double z = finalZ(fly(world));
        assertTrue(z > 0, "the shot must chase the hurtable mob at +z, not the refused one at -z; it ended at z=" + z);
    }

    /** The control: the same staging with the near body hurtable (guarded and damageable, or unguarded) goes to -z. */
    @Test
    void theSameBodyUnrefusedIsChased() {
        var guarded = new FakeWorld();
        var mage = new FakeWorld.Dummy(NEAR);
        guarded.entities.add(mage);
        guarded.entities.add(new FakeWorld.Dummy(FAR));
        guard(guarded, mage, new AtomicBoolean(true));
        double z = finalZ(fly(guarded));
        assertTrue(z < 0, "a guarded body the gate would let a hit through is chased; it ended at z=" + z);

        var outside = new FakeWorld();
        outside.entities.add(new FakeWorld.Dummy(NEAR));   // no fight guards it
        outside.entities.add(new FakeWorld.Dummy(FAR));
        double zo = finalZ(fly(outside));
        assertTrue(zo < 0, "a body outside any fight is never skipped by this rule; it ended at z=" + zo);
    }

    /** A refused body alone gives no target: the shot flies exactly as with nobody there. */
    @Test
    void aRefusedBodyAloneGivesNoTarget() {
        var empty = new FakeWorld();
        List<Vec3> none = fly(empty);

        var world = new FakeWorld();
        var mage = new FakeWorld.Dummy(NEAR);
        world.entities.add(mage);
        guard(world, mage, new AtomicBoolean(false));
        assertEquals(none, fly(world), "a refused body alone must leave the shot's path exactly as no body does");
    }
}
