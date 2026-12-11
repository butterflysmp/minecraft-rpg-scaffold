package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.MeleeKnockback;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * K1, THE SEAT'S RULING ON FR3 (2026-12-09): a knockback landed by a vanilla-driven melee hit
 * ({@code CastExecutor.landBasicMelee}) pushes along the LEVEL direction from the attacker's feet to the victim's feet;
 * when the two coincide on the level, along the attacker's facing on the level; never along a zero vector. Nothing else
 * moves: the detonation's position stays the victim's, and every other knockback keeps position minus origin.
 *
 * <p><b>REWRITTEN 2026-12-09.</b> Until this date the file held one test, {@code aMeleeKnockbackGetsAZeroDirection},
 * which pinned the zero direction as the evidence for the FR3 STOP and said it was the test that would change when the
 * seat ruled. The seat ruled (K1), and its first test below is that test rewritten to the new rule.
 */
class MeleeKnockbackDirectionTest {

    private static AbilityDefinition meleeHit() {
        return new AbilityDefinition("bone_club/x", "X", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Melee(3.0, 120.0),
                List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(2.5),
                        new EffectSpec.Visual("fracture_mark")));
    }

    private static FakeWorld.Dummy victimAt(FakeWorld world, Vec3 at) {
        var victim = new FakeWorld.Dummy(at);
        victim.maxHealth = 1000;
        victim.health = 1000;
        world.entities.add(victim);
        return victim;
    }

    private static void swing(FakeWorld world, FakeWorld.Dummy caster, FakeWorld.Dummy victim) {
        new CastExecutor(world).landBasicMelee(meleeHit(), caster.snapshot(), new Combatant(victim.snapshot(), victim),
                AttackCharge.FULL_CHARGE);
    }

    private static void assertVec(Vec3 expected, Vec3 actual, String why) {
        assertEquals(expected.x(), actual.x(), 1e-12, why + " (x)");
        assertEquals(expected.y(), actual.y(), 1e-12, why + " (y)");
        assertEquals(expected.z(), actual.z(), 1e-12, why + " (z)");
    }

    /**
     * Was {@code aMeleeKnockbackGetsAZeroDirection} (2026-12-08), rewritten to K1 on 2026-12-09. The attacker FACES
     * (-1, 0, 0) and the victim stands at (3, 1.62, 4), so the three candidate answers differ: the old rule gives zero,
     * a facing-based rule (-1, 0, 0), a rule that kept the height (3, 1.62, 4)/|..|; K1 gives (0.6, 0, 0.8).
     */
    @Test
    void aMeleeKnockbackPushesFromTheAttackersFeetToTheVictimsOnTheLevel() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.attackDamage = 44;
        caster.facing = new Vec3(-1, 0, 0);
        world.entities.add(caster);
        var victim = victimAt(world, new Vec3(3, 1.62, 4));

        swing(world, caster, victim);

        assertEquals(956.0, victim.health, 1e-9, "control: the hit landed, so the knockback arm was reached");
        assertEquals(1, victim.knockbackCalls, "one push");
        assertEquals(2.5, victim.lastKnockbackStrength, "at the authored strength");
        assertVec(new Vec3(0.6, 0, 0.8), victim.lastKnockbackDir, "attacker's feet to victim's feet, on the level");
        assertEquals(List.of(new Vec3(3, 1.62, 4)), world.presentedAt,
                "the visual still lands at the VICTIM's position: only the knockback's direction moved");
    }

    /**
     * The feet coincide on the level (the victim directly below, as a jump attack can put it). The attacker looks DOWN
     * and to the south-east, (3, -5, 4): on the level that is (0.6, 0, 0.8).
     */
    @Test
    void whenTheFeetCoincideOnTheLevelItIsTheAttackersLevelFacing() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(5, 3, 7));
        caster.attackDamage = 44;
        caster.facing = new Vec3(3, -5, 4);
        world.entities.add(caster);
        var victim = victimAt(world, new Vec3(5, 1, 7));

        swing(world, caster, victim);

        assertEquals(956.0, victim.health, 1e-9, "control: the hit landed");
        assertVec(new Vec3(0.6, 0, 0.8), victim.lastKnockbackDir, "the attacker's facing, on the level");
    }

    /**
     * THE ARM NO PRODUCTION AIM REACHES, CAUSED: feet coincident AND a look straight down with no right vector (the
     * test-only two-argument {@link Aim}; production's {@code ViewAim} right is never zero). And no aim at all.
     */
    @Test
    void theLastResortIsNeverZero() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(5, 3, 7));
        caster.attackDamage = 44;
        caster.facing = new Vec3(0, -1, 0);
        world.entities.add(caster);
        var victim = victimAt(world, new Vec3(5, 1, 7));

        swing(world, caster, victim);

        assertVec(new Vec3(0, 0, 1), victim.lastKnockbackDir, "yaw 0, +Z: a direction, never zero");
        assertVec(new Vec3(0, 0, 1), MeleeKnockback.direction(Vec3.ZERO, Vec3.ZERO, Optional.empty()),
                "no aim at all: the same last resort");
    }

    /**
     * THE CONTROL THAT GOES RED IF THE RULE LEAKS: a projectile's knockback keeps position minus the impact point. The
     * bolt flies from (0, 0.5, 0) along +X into a victim whose feet are at (1, 0, 0), so position minus impact has a
     * DOWNWARD part; the melee rule, leaked, would give the level (1, 0, 0). {@code surfaceHits} makes the fake report
     * the point ON the ray where it meets the body, as the server's trace does; its default reports the body's own
     * position, which would make this control a zero by construction.
     */
    @Test
    void aProjectilesKnockbackKeepsPositionMinusTheImpactPoint() {
        var world = new FakeWorld();
        world.surfaceHits = true;
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        var victim = victimAt(world, new Vec3(1, 0, 0));
        var bolt = new AbilityDefinition("kb_bolt", "Bolt", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(1.2, 0.0, 100),
                List.of(new EffectSpec.Damage(4, "kinetic"), new EffectSpec.Knockback(1.0),
                        new EffectSpec.Visual("bolt_impact")));
        var registry = new AbilityRegistry();
        registry.register(bolt);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1.0));

        var result = service.cast(caster.snapshot(), "kb_bolt", new Aim(new Vec3(0, 0.5, 0), new Vec3(1, 0, 0)),
                Set.of("kb_bolt"));
        new CastExecutor(world).execute(assertInstanceOf(AbilityService.CastResult.Success.class, result));
        world.advanceTicks(20);

        assertEquals(996.0, victim.health, 1e-9, "control: the bolt struck the victim");
        assertEquals(1, world.presentedAt.size(), "one impact, whose point the visual records");
        Vec3 impact = world.presentedAt.get(0);
        assertVec(new Vec3(1, 0, 0).subtract(impact), victim.lastKnockbackDir, "position minus the impact point");
        assertNotEquals(0.0, victim.lastKnockbackDir.y(), "with the downward part the level melee rule would drop");
    }
}
