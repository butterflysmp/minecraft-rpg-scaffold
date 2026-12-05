package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.*;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * N4 OF THE RANGER REWORK (the seat, 2026-12-05): an authored drag makes our arrow fly vanilla's arc. Our REAL flight
 * ({@code CastExecutor} through {@code ProjectileFlight}, on the fake world) against vanilla's own per-tick rule, READ on
 * 26.3 ({@code AbstractArrow.tick}: move, then {@code applyInertia(getAirDrag())} with {@code 0.99f}, then
 * {@code applyGravity} with {@code 0.05d}), at 10, 20 and 40 ticks, for the bow (3.0) and the crossbow (3.15).
 *
 * <p>The one difference is the constant's WIDTH: vanilla's {@code 0.99f} widened to a double is 0.9900000095367432, ours
 * is the double 0.99. The table's tolerance is that rounding, executed, not assumed.
 */
class DragFlightTest {

    private static final Aim EYE_EAST = new Aim(new Vec3(0, 100, 0), new Vec3(1, 0, 0));

    /** Our flight: the launch velocity of each tick, as the flight hands it to the platform. */
    private static List<Vec3> ours(double speed, double drag) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        AbilityDefinition def = new AbilityDefinition("w", "W", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(speed, 0.05, 120, null, "arrow", null, null, null, 0, null, 0.0, null, drag),
                List.of(new EffectSpec.Damage(1, "kinetic")), List.of());
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), EYE_EAST, Set.of(def.id())));
        new CastExecutor(world, () -> { }).execute(success);
        world.advanceTicks(45);
        return world.markerVelocities.get(world.markersEverSpawned.get(0));
    }

    /** The displacement after {@code ticks} ticks: the sum of the first {@code ticks} per-tick velocities. */
    private static double[] travelled(List<Vec3> velocities, int ticks) {
        double x = 0, y = 0;
        for (int i = 0; i < ticks; i++) {
            x += velocities.get(i).x();
            y += velocities.get(i).y();
        }
        return new double[]{x, y};
    }

    /** Vanilla's arrow, by its own rule (READ): move by v, then v *= k, then v.y -= 0.05. Vanilla's k is (double) 0.99f. */
    private static double[] vanilla(double speed, int ticks, double k) {
        double vx = speed, vy = 0, x = 0, y = 0;
        for (int i = 0; i < ticks; i++) {
            x += vx;
            y += vy;
            vx *= k;
            vy *= k;
            vy -= 0.05;
        }
        return new double[]{x, y};
    }

    @Test
    void theBowAndTheCrossbowFlyVanillasArcToItsRounding() {
        for (double speed : new double[]{3.0, 3.15}) {
            List<Vec3> v = ours(speed, 0.99);
            assertTrue(v.size() >= 40, "the bolt flew 40 ticks: " + v.size());
            for (int t : new int[]{10, 20, 40}) {
                double[] o = travelled(v, t);
                // (1) THE ORDER: vanilla's rule with OUR constant is our flight, to the last bits a sum of 40 can keep.
                double[] same = vanilla(speed, t, 0.99);
                assertEquals(same[0], o[0], 1e-9, "x at " + t + " ticks, speed " + speed + ": the rule's order");
                assertEquals(same[1], o[1], 1e-9, "y at " + t + " ticks, speed " + speed + ": the rule's order");
                // (2) THE ROUNDING: against vanilla's own 0.99f, EXECUTED (jshell, 2026-12-05): x short by 1.22e-6, 4.82e-6,
                // 1.74e-5 at 10, 20, 40 ticks (speed 3.0; 1.28e-6, 5.06e-6, 1.82e-5 at 3.15); y within 3.93e-6.
                double[] w = vanilla(speed, t, (double) 0.99f);
                assertEquals(w[0], o[0], 2e-5, "x at " + t + " ticks, speed " + speed + ": 0.99f's width only");
                assertEquals(w[1], o[1], 5e-6, "y at " + t + " ticks, speed " + speed + ": 0.99f's width only");
            }
        }
    }

    @Test
    void noDragIsTheFlightBeforeIt() {
        // The control and T8: drag absent is exactly the old flight, a straight-line x and a gravity-only y.
        List<Vec3> v = ours(3.0, ProjectileFlight.NO_DRAG);
        double[] at20 = travelled(v, 20);
        assertEquals(60.0, at20[0], 0.0, "no drag: 3 blocks every tick, exactly");
        assertEquals(-9.5, at20[1], 1e-12, "gravity alone: -0.05 x (0 + 1 + ... + 19)");
        // And drag is what moved it: the dragged flight is shorter, by vanilla's 9.8% at 20 ticks.
        assertTrue(travelled(ours(3.0, 0.99), 20)[0] < 55.0);
    }

    @Test
    void aDragOutsideItsRangeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Projectile(3.0, 0.05, 120, null, "arrow", null,
                null, null, 0, null, 0.0, null, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Projectile(3.0, 0.05, 120, null, "arrow", null,
                null, null, 0, null, 0.0, null, -0.1));
    }
}
