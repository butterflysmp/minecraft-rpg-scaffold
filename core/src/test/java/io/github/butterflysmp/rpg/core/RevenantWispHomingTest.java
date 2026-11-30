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
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE REVENANT REPEATER'S WISP (the seat's R4, 2026-11-29; Ben: "a wisp like homing shot that have a moderate speed",
 * the placeholders "That's fine"): speed 1.25 a tick (half the Plume's 2.5), gravity 0, 26 ticks, so 26 x 1.25 = 32.5
 * blocks of flight (ProjectileFlight traces one segment per tick, elapsed 0 to 25, and expires after the 26th); a seek of
 * 6 blocks round the wisp; a turn rate, CC'S CALL, the smallest of a tried set that reaches a body 6 blocks off the aim
 * line at 16 blocks out.
 *
 * <p><b>THE SEEK IS A BOX ON THE SERVER, NOT A SPHERE</b> (READ: {@code PaperCombatWorld.combatantsNear} is
 * {@code World#getNearbyEntities(center, r, r, r)}, and {@code ProjectileFlight.nearestMob} cuts no sphere). So every row
 * here runs {@code FakeWorld.boxSearch}, the server's shape: a body 6 off the line is inside the box's face. On the server
 * the box also meets the body's own box (half-width 0.3), so the server reaches 6.3 off the line; this fixture compares
 * centres and reaches 6.0. The fixture is the stricter of the two. Bodies stand at the wisp's height (y 0), as
 * {@code CrystalShardCatchAngleTest}'s do; on the server the wisp leaves his eye 1.62 above a zombie's feet and steers at
 * the feet (INFERRED to reach the box: the box is 1.95 tall). SINCE H1 (2026-11-29) it steers at the middle of the body;
 * these bodies carry no height, so their aim point is still their feet and this grid is unchanged by H1. The same grid in
 * the server's geometry, under the new aim, is {@code HomingAimPointTest}'s, and reads the same band.
 */
class RevenantWispHomingTest {

    static final double SPEED = 1.25;
    static final int LIFETIME = 26;
    static final double SEEK = 6.0;
    /**
     * CC'S CALL, 2026-11-29, from the grid {@link #theTurnRateReachesEveryBodyInsideTheSeekAndNoneOutside} prints: at 0.30
     * and below a body 6 off at 16 out is missed; at 0.35 the wisp ORBITS (hits and misses interleave off the line, the
     * catch is no band); from 0.40 every offset 0 to 6 is reached at 8, 12, 16, 20 and 24 out, and none at 6.5 or 7. 0.45
     * is one step clear of that edge, and the turn the Living Lantern and the Crystal Shard Staff already ship (seat
     * placeholders there). Mirrored in revenant_repeater.yml; Ben tunes it at the boot.
     */
    static final double LERP = 0.45;
    static final double[] TRIED = {0.2, 0.25, 0.3, 0.35, 0.4, 0.45, 0.5, 0.65, 1.0};

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    /** One shot down +x; each body's health afterwards (100 untouched). */
    static double[] shoot(double lerp, FakeWorld.Dummy... bodies) {
        var world = new FakeWorld();
        world.boxSearch = true;
        world.hitRadius = 0.3;
        for (var b : bodies) world.entities.add(b);
        var def = new AbilityDefinition("wisp", "Wisp", "undead", 0, ResourceCost.FREE,
                new CastSpec.Projectile(SPEED, 0.0, LIFETIME, null, null, new CastSpec.Homing(lerp, 0.0, SEEK)),
                List.of(new EffectSpec.Damage(38, "undead")));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(new FakeWorld.Dummy(Vec3.ZERO).snapshot(), def.id(), FORWARD, Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(LIFETIME + 5);
        double[] out = new double[bodies.length];
        for (int i = 0; i < bodies.length; i++) out[i] = bodies[i].health;
        return out;
    }

    static boolean hits(double lerp, double x, double z) {
        return shoot(lerp, new FakeWorld.Dummy(new Vec3(x, 0, z)))[0] < 100;
    }

    private static final double[] OUT = {8, 12, 16, 20, 24};

    /** One row of the grid: per distance out, '#' hit and '.' missed, for offsets 0, 0.5 .. 7 off the line. */
    private static String row(double lerp) {
        StringBuilder b = new StringBuilder();
        for (double x : OUT) {
            b.append(" x").append((int) x).append('[');
            for (double z = 0; z <= 7; z += 0.5) b.append(hits(lerp, x, z) ? '#' : '.');
            b.append(']');
        }
        return b.toString();
    }

    /**
     * The seat's target (a body 6 off at 16 out is reached), and the chosen rate's WHOLE catch: one band, offsets 0 to 6
     * at every distance, none at 6.5 or 7. The grid for every tried rate is printed, so the choice is a reading.
     */
    @Test
    void theTurnRateReachesEveryBodyInsideTheSeekAndNoneOutside() {
        for (double l : TRIED) System.out.println(String.format(Locale.ROOT, "WISP-GRID lerp %.2f:", l) + row(l));
        assertTrue(hits(LERP, 16, 6), "the seat's target: 6 off at 16 out");
        String band = "[#############..]";   // 0 .. 6 hit (13 cells), 6.5 and 7 missed
        String chosen = row(LERP);
        for (double x : OUT) assertTrue(chosen.contains(" x" + (int) x + band), "one band at " + x + " out:" + chosen);
        assertFalse(hits(0.30, 16, 6), "CONTROL: a weaker turn misses the target, so the turn is what reaches it");
        assertFalse(row(0.35).contains(" x16" + band), "CONTROL: 0.35 is the orbiting edge, no band");
    }

    /** Unsteered, the same body is missed: the homing is what reaches it. */
    @Test
    void withoutTheSeek_theBodyOffTheLineIsMissed() {
        var world = new FakeWorld();
        world.hitRadius = 0.3;
        var body = new FakeWorld.Dummy(new Vec3(16, 0, 6));
        world.entities.add(body);
        var def = new AbilityDefinition("straight", "Straight", "undead", 0, ResourceCost.FREE,
                new CastSpec.Projectile(SPEED, 0.0, LIFETIME, null, null, null), List.of(new EffectSpec.Damage(38, "undead")));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        new CastExecutor(world).execute(assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(new FakeWorld.Dummy(Vec3.ZERO).snapshot(), def.id(), FORWARD, Set.of(def.id()))));
        world.advanceTicks(LIFETIME + 5);
        assertEquals(100.0, body.health);
    }

    /**
     * THE GATE'S GEOMETRY, executed (GATE-revenant-repeater RR4): a zombie at (16, 4) is reached; one at (16, 9), outside
     * the box (9 > 6.3 on the server, 9 > 6 here), is not; a PASSIVE cow at (6, -3), inside the box from the muzzle on,
     * is never chosen, and the zombie at (16, 4) is reached past it; the reach's far end, 32.5 blocks, dead ahead.
     */
    @Test
    void theGatesBodies() {
        assertTrue(hits(LERP, 16, 4), "inside the seek");
        assertFalse(hits(LERP, 16, 9), "outside the seek");
        var cow = new FakeWorld.Dummy(new Vec3(6, 0, -3));
        cow.passive = true;
        var zombie = new FakeWorld.Dummy(new Vec3(16, 0, 4));
        double[] after = shoot(LERP, cow, zombie);
        assertEquals(100.0, after[0], "the passive cow, nearer and inside the box first, is not chosen");
        assertTrue(after[1] < 100, "the zombie past it is reached");
        var cowAlone = new FakeWorld.Dummy(new Vec3(6, 0, -3));
        cowAlone.passive = false;
        assertTrue(shoot(LERP, cowAlone)[0] < 100, "CONTROL: the same body NOT passive is chosen and hit");
        assertTrue(hits(LERP, 32.4, 0), "the flight's far end: 26 segments of 1.25 reach 32.5");
        assertFalse(hits(LERP, 33.5, 0), "past it, nothing");
    }
}
